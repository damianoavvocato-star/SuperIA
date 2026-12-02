"""Encrypted per-device provider credential vault.

Secrets are encrypted with AES-256-GCM before persistence. The raw provider key
is returned only to the caller that performs an authenticated provider request.
"""
from __future__ import annotations

import base64
import os
import re
import time
from contextlib import closing

from Crypto.Cipher import AES

from app.database import connect_database

_PROVIDER_ID = "openrouter"
_KEY_ENV = "SUPERIA_PROVIDER_VAULT_KEY"
_KEY_PATTERN = re.compile(r"^[0-9a-fA-F]{64}$")
_MAX_SECRET_LENGTH = 512


class CredentialVaultError(RuntimeError):
    """Credential vault is unavailable or stored data failed authentication."""


def _master_key() -> bytes:
    value = os.environ.get(_KEY_ENV, "").strip()
    if not _KEY_PATTERN.fullmatch(value):
        raise CredentialVaultError(
            f"{_KEY_ENV} must be configured as exactly 64 hexadecimal characters."
        )
    return bytes.fromhex(value)


def _aad(device_id: str, provider_id: str) -> bytes:
    return f"SuperIA/provider-credential/v1/{device_id}/{provider_id}".encode("utf-8")


def _validate_identity(device_id: str, provider_id: str) -> None:
    if not isinstance(device_id, str) or not device_id or len(device_id) > 128:
        raise ValueError("Device identity is invalid.")
    if provider_id != _PROVIDER_ID:
        raise ValueError("Provider is not supported by this credential vault.")


def _validate_secret(secret: str) -> None:
    if (
        not isinstance(secret, str)
        or not secret.startswith("sk-or-v1-")
        or len(secret) > _MAX_SECRET_LENGTH
        or any(character.isspace() for character in secret)
    ):
        raise ValueError("OpenRouter credential format is invalid.")


def initialize_provider_credential_store(database_url: str) -> None:
    """Create the credential table during an explicit provisioning operation."""
    with closing(connect_database(database_url)) as connection:
        connection.execute(
            """
            CREATE TABLE IF NOT EXISTS provider_credentials (
                device_id TEXT NOT NULL,
                provider_id TEXT NOT NULL,
                encrypted_secret TEXT NOT NULL,
                nonce TEXT NOT NULL,
                auth_tag TEXT NOT NULL,
                created_at BIGINT NOT NULL,
                updated_at BIGINT NOT NULL,
                PRIMARY KEY (device_id, provider_id)
            )
            """
        )
        connection.commit()


def store_provider_credential(
    database_url: str,
    device_id: str,
    provider_id: str,
    secret: str,
) -> None:
    """Encrypt and upsert one provider key for one authenticated device."""
    _validate_identity(device_id, provider_id)
    _validate_secret(secret)
    key = _master_key()
    nonce = os.urandom(12)
    cipher = AES.new(key, AES.MODE_GCM, nonce=nonce)
    cipher.update(_aad(device_id, provider_id))
    ciphertext, tag = cipher.encrypt_and_digest(secret.encode("utf-8"))
    encoded = (
        base64.b64encode(ciphertext).decode("ascii"),
        base64.b64encode(nonce).decode("ascii"),
        base64.b64encode(tag).decode("ascii"),
    )
    now = int(time.time())
    with closing(connect_database(database_url)) as connection:
        connection.execute(
            """
            INSERT INTO provider_credentials
                (device_id, provider_id, encrypted_secret, nonce, auth_tag, created_at, updated_at)
            VALUES (?, ?, ?, ?, ?, ?, ?)
            ON CONFLICT (device_id, provider_id) DO UPDATE SET
                encrypted_secret = excluded.encrypted_secret,
                nonce = excluded.nonce,
                auth_tag = excluded.auth_tag,
                updated_at = excluded.updated_at
            """,
            (device_id, provider_id, *encoded, now, now),
        )
        connection.commit()


def get_provider_credential(
    database_url: str,
    device_id: str,
    provider_id: str,
) -> str | None:
    """Decrypt a credential for an authenticated device; never log or cache it."""
    _validate_identity(device_id, provider_id)
    with closing(connect_database(database_url)) as connection:
        row = connection.execute(
            """
            SELECT encrypted_secret, nonce, auth_tag
            FROM provider_credentials
            WHERE device_id = ? AND provider_id = ?
            """,
            (device_id, provider_id),
        ).fetchone()
    if row is None:
        return None
    try:
        ciphertext = base64.b64decode(row["encrypted_secret"], validate=True)
        nonce = base64.b64decode(row["nonce"], validate=True)
        tag = base64.b64decode(row["auth_tag"], validate=True)
        cipher = AES.new(_master_key(), AES.MODE_GCM, nonce=nonce)
        cipher.update(_aad(device_id, provider_id))
        plaintext = cipher.decrypt_and_verify(ciphertext, tag)
        secret = plaintext.decode("utf-8")
        _validate_secret(secret)
        return secret
    except Exception as exc:
        raise CredentialVaultError(
            "Stored provider credential failed integrity verification."
        ) from exc


def has_provider_credential(
    database_url: str,
    device_id: str,
    provider_id: str,
) -> bool:
    _validate_identity(device_id, provider_id)
    with closing(connect_database(database_url)) as connection:
        row = connection.execute(
            """
            SELECT 1 FROM provider_credentials
            WHERE device_id = ? AND provider_id = ?
            """,
            (device_id, provider_id),
        ).fetchone()
    return row is not None


def delete_provider_credential(
    database_url: str,
    device_id: str,
    provider_id: str,
) -> bool:
    """Remove the encrypted credential when the user disconnects the provider."""
    _validate_identity(device_id, provider_id)
    with closing(connect_database(database_url)) as connection:
        cursor = connection.execute(
            "DELETE FROM provider_credentials WHERE device_id = ? AND provider_id = ?",
            (device_id, provider_id),
        )
        connection.commit()
        return cursor.rowcount == 1
