"""Persistent per-device idempotency records for chat requests."""
from __future__ import annotations

import base64
import hashlib
import json
import os
import time
import uuid
from contextlib import closing

from Crypto.Cipher import AES
from Crypto.Random import get_random_bytes

from app.database import connect_database

# SSE heartbeats refresh active leases every 15 seconds; two minutes lets a
# restarted backend recover abandoned requests promptly without stealing live streams.
PROCESSING_LEASE_SECONDS = 2 * 60


def _encrypt_response(content: str, secret: str) -> str:
    if not secret:
        raise ValueError("SUPERIA_CHAT_IDEMPOTENCY_KEY is required")
    nonce = get_random_bytes(12)
    key = hashlib.sha256(secret.encode("utf-8")).digest()
    cipher = AES.new(key, AES.MODE_GCM, nonce=nonce, mac_len=16)
    ciphertext, tag = cipher.encrypt_and_digest(content.encode("utf-8"))
    return base64.urlsafe_b64encode(nonce + ciphertext + tag).decode("ascii")


def _decrypt_response(value: str, secret: str) -> str:
    packed = base64.urlsafe_b64decode(value.encode("ascii"))
    if len(packed) < 28:
        raise ValueError("Encrypted chat response is truncated")
    nonce, ciphertext, tag = packed[:12], packed[12:-16], packed[-16:]
    key = hashlib.sha256(secret.encode("utf-8")).digest()
    cipher = AES.new(key, AES.MODE_GCM, nonce=nonce, mac_len=16)
    return cipher.decrypt_and_verify(ciphertext, tag).decode("utf-8")


def _connect(database_url: str):
    return connect_database(database_url)


def initialize_chat_request_store(database_url: str) -> None:
    with closing(_connect(database_url)) as connection:
        connection.execute(
            """
            CREATE TABLE IF NOT EXISTS chat_requests (
                device_id TEXT NOT NULL,
                request_id TEXT NOT NULL,
                payload_hash TEXT NOT NULL,
                status TEXT NOT NULL,
                response_text TEXT,
                lease_token TEXT,
                model TEXT,
                provider TEXT,
                created_at BIGINT NOT NULL,
                updated_at BIGINT NOT NULL,
                PRIMARY KEY (device_id, request_id)
            )
            """
        )
        # Migrate existing databases without invalidating stored encrypted responses.
        if connection.dialect == "postgres":
            connection.execute("ALTER TABLE chat_requests ADD COLUMN IF NOT EXISTS lease_token TEXT")
        else:
            columns = {row["name"] for row in connection.execute("PRAGMA table_info(chat_requests)").fetchall()}
            if "lease_token" not in columns:
                connection.execute("ALTER TABLE chat_requests ADD COLUMN lease_token TEXT")
        connection.commit()


def request_payload_hash(messages: list[dict], model: str | None) -> str:
    canonical = json.dumps(
        {"messages": messages, "model": model},
        ensure_ascii=False,
        sort_keys=True,
        separators=(",", ":"),
    )
    return hashlib.sha256(canonical.encode("utf-8")).hexdigest()


def claim_chat_request(
    database_url: str,
    device_id: str,
    request_id: str,
    payload_hash: str,
    encryption_secret: str,
) -> dict[str, object]:
    """Claim a request with a unique fencing token or replay a completed response."""
    # Schema/migrations are applied by admin readiness, never on each chat request.
    now = int(time.time())
    lease_token = str(uuid.uuid4())
    with closing(_connect(database_url)) as connection:
        inserted = connection.execute(
            """
            INSERT INTO chat_requests
                (device_id, request_id, payload_hash, status, response_text, lease_token,
                 model, provider, created_at, updated_at)
            VALUES (?, ?, ?, 'processing', NULL, ?, NULL, NULL, ?, ?)
            ON CONFLICT (device_id, request_id) DO NOTHING
            """,
            (device_id, request_id, payload_hash, lease_token, now, now),
        )
        if inserted.rowcount == 1:
            connection.commit()
            return {"state": "claimed", "lease_token": lease_token}

        row = connection.execute(
            """
            SELECT payload_hash, status, response_text, model, provider, updated_at
            FROM chat_requests WHERE device_id = ? AND request_id = ?
            """,
            (device_id, request_id),
        ).fetchone()

        if row["payload_hash"] != payload_hash:
            connection.commit()
            return {"state": "conflict"}

        if row["status"] == "completed":
            connection.commit()
            return {
                "state": "completed",
                "content": _decrypt_response(row["response_text"] or "", encryption_secret),
                "model": row["model"] or "unknown",
                "provider": row["provider"] or "free-only-router",
            }

        if row["status"] == "processing":
            if now - int(row["updated_at"]) <= PROCESSING_LEASE_SECONDS:
                connection.commit()
                return {"state": "processing"}
            cursor = connection.execute(
                """
                UPDATE chat_requests SET updated_at = ?, lease_token = ?
                WHERE device_id = ? AND request_id = ? AND status = 'processing'
                  AND updated_at = ?
                """,
                (now, lease_token, device_id, request_id, int(row["updated_at"])),
            )
            connection.commit()
            return {"state": "claimed", "lease_token": lease_token} if cursor.rowcount == 1 else {"state": "processing"}

        cursor = connection.execute(
            """
            UPDATE chat_requests
            SET status = 'processing', response_text = NULL, model = NULL,
                provider = NULL, updated_at = ?, lease_token = ?
            WHERE device_id = ? AND request_id = ? AND status = 'failed'
            """,
            (now, lease_token, device_id, request_id),
        )
        connection.commit()
        return {"state": "claimed", "lease_token": lease_token} if cursor.rowcount == 1 else {"state": "processing"}


def refresh_chat_request_lease(
    database_url: str,
    device_id: str,
    request_id: str,
    lease_token: str,
) -> bool:
    """Refresh only the lease owned by this exact stream attempt."""
    with closing(_connect(database_url)) as connection:
        cursor = connection.execute(
            """
            UPDATE chat_requests SET updated_at = ?
            WHERE device_id = ? AND request_id = ? AND status = 'processing'
              AND lease_token = ?
            """,
            (int(time.time()), device_id, request_id, lease_token),
        )
        connection.commit()
        return cursor.rowcount == 1


def complete_chat_request(
    database_url: str,
    device_id: str,
    request_id: str,
    content: str,
    model: str,
    provider: str,
    encryption_secret: str,
    lease_token: str,
) -> bool:
    encrypted_response = _encrypt_response(content, encryption_secret)
    with closing(_connect(database_url)) as connection:
        cursor = connection.execute(
            """
            UPDATE chat_requests
            SET status = 'completed', response_text = ?, model = ?,
                provider = ?, updated_at = ?
            WHERE device_id = ? AND request_id = ? AND status = 'processing'
              AND lease_token = ?
            """,
            (encrypted_response, model, provider, int(time.time()), device_id, request_id, lease_token),
        )
        connection.commit()
        return cursor.rowcount == 1


def fail_chat_request(database_url: str, device_id: str, request_id: str, lease_token: str) -> bool:
    with closing(_connect(database_url)) as connection:
        cursor = connection.execute(
            """
            UPDATE chat_requests SET status = 'failed', updated_at = ?
            WHERE device_id = ? AND request_id = ? AND status = 'processing'
              AND lease_token = ?
            """,
            (int(time.time()), device_id, request_id, lease_token),
        )
        connection.commit()
        return cursor.rowcount == 1
