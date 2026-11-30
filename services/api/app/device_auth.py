import hashlib
import secrets
import time
import uuid
from contextlib import closing
from pathlib import Path

from app.database import connect_database

DEVICE_TOKEN_TTL_SECONDS = 90 * 24 * 60 * 60


def _connect(database_path: str):
    if database_path.startswith(("postgresql://", "postgres://", "postgresql+psycopg://")):
        return connect_database(database_path)
    path = Path(database_path)
    path.parent.mkdir(parents=True, exist_ok=True)
    return connect_database(str(path))


def initialize_auth_store(database_path: str) -> None:
    with closing(_connect(database_path)) as connection:
        connection.execute(
            """
            CREATE TABLE IF NOT EXISTS device_tokens (
                token_hash TEXT PRIMARY KEY,
                device_id TEXT NOT NULL UNIQUE,
                device_name TEXT NOT NULL,
                created_at BIGINT NOT NULL,
                expires_at BIGINT NOT NULL,
                revoked_at INTEGER
            )
            """
        )
        connection.commit()


def issue_device_token(database_path: str, device_name: str) -> dict[str, object]:
    initialize_auth_store(database_path)
    token = secrets.token_urlsafe(32)
    device_id = str(uuid.uuid4())
    now = int(time.time())
    expires_at = now + DEVICE_TOKEN_TTL_SECONDS
    token_hash = hashlib.sha256(token.encode("utf-8")).hexdigest()
    with closing(_connect(database_path)) as connection:
        connection.execute(
            """
            INSERT INTO device_tokens
                (token_hash, device_id, device_name, created_at, expires_at, revoked_at)
            VALUES (?, ?, ?, ?, ?, NULL)
            """,
            (token_hash, device_id, device_name.strip(), now, expires_at),
        )
        connection.commit()
    return {
        "access_token": token,
        "device_id": device_id,
        "expires_at": expires_at,
        "token_type": "Bearer",
    }


def validate_device_token(database_path: str, token: str) -> bool:
    if not token:
        return False
    # Auth schema is provisioned by pairing/admin setup, never by request-time validation.
    token_hash = hashlib.sha256(token.encode("utf-8")).hexdigest()
    now = int(time.time())
    with closing(_connect(database_path)) as connection:
        row = connection.execute(
            "SELECT expires_at, revoked_at FROM device_tokens WHERE token_hash = ?",
            (token_hash,),
        ).fetchone()
    return bool(row and row["revoked_at"] is None and row["expires_at"] > now)


def revoke_device_token(database_path: str, device_id: str) -> bool:
    initialize_auth_store(database_path)
    with closing(_connect(database_path)) as connection:
        cursor = connection.execute(
            """
            UPDATE device_tokens SET revoked_at = ?
            WHERE device_id = ? AND revoked_at IS NULL
            """,
            (int(time.time()), device_id),
        )
        connection.commit()
        return cursor.rowcount == 1



def rotate_device_token(database_path: str, device_id: str, current_token: str) -> dict[str, object] | None:
    """Replace the active token for one device; the previous token stops working immediately."""
    initialize_auth_store(database_path)
    if not current_token:
        return None
    current_hash = hashlib.sha256(current_token.encode("utf-8")).hexdigest()
    token = secrets.token_urlsafe(32)
    token_hash = hashlib.sha256(token.encode("utf-8")).hexdigest()
    now = int(time.time())
    expires_at = now + DEVICE_TOKEN_TTL_SECONDS
    with closing(_connect(database_path)) as connection:
        cursor = connection.execute(
            """
            UPDATE device_tokens
            SET token_hash = ?, created_at = ?, expires_at = ?
            WHERE device_id = ? AND token_hash = ? AND revoked_at IS NULL AND expires_at > ?
            """,
            (token_hash, now, expires_at, device_id, current_hash, now),
        )
        connection.commit()
        if cursor.rowcount != 1:
            return None
    return {
        "access_token": token,
        "device_id": device_id,
        "expires_at": expires_at,
        "token_type": "Bearer",
    }

def device_id_for_token(database_path: str, token: str) -> str | None:
    """Return the authenticated device ID without exposing token hashes."""
    if not token:
        return None
    # Auth schema is provisioned by pairing/admin setup, never by request-time validation.
    token_hash = hashlib.sha256(token.encode("utf-8")).hexdigest()
    now = int(time.time())
    with closing(_connect(database_path)) as connection:
        row = connection.execute(
            "SELECT device_id FROM device_tokens WHERE token_hash = ? AND revoked_at IS NULL AND expires_at > ?",
            (token_hash, now),
        ).fetchone()
    return str(row["device_id"]) if row else None
