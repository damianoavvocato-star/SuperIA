"""OpenRouter OAuth PKCE state and exchange service.

The PKCE verifier is kept encrypted server-side and bound to the authenticated
SuperIA device. Authorization codes and API keys are never logged or placed in
redirect URLs except the provider's short-lived code callback.
"""
from __future__ import annotations

import base64
import hashlib
import os
import secrets
import time
from contextlib import closing
from urllib.parse import urlencode

import httpx
from Crypto.Cipher import AES

from app.database import connect_database
from app.provider_credentials import store_provider_credential

_PROVIDER_ID = "openrouter"
_MASTER_KEY_ENV = "SUPERIA_PROVIDER_VAULT_KEY"
_STATE_TTL_SECONDS = 600
_OPENROUTER_AUTH_URL = "https://openrouter.ai/auth"
_OPENROUTER_EXCHANGE_URL = "https://openrouter.ai/api/v1/auth/keys"
_MAX_CODE_LENGTH = 512


class ProviderOAuthError(RuntimeError):
    """OAuth setup, state validation, or exchange failed."""


def _master_key() -> bytes:
    value = os.environ.get(_MASTER_KEY_ENV, "").strip()
    if len(value) != 64:
        raise ProviderOAuthError("Provider credential encryption is not configured.")
    try:
        return bytes.fromhex(value)
    except ValueError as exc:
        raise ProviderOAuthError("Provider credential encryption is not configured.") from exc


def _challenge(verifier: str) -> str:
    digest = hashlib.sha256(verifier.encode("ascii")).digest()
    return base64.urlsafe_b64encode(digest).rstrip(b"=").decode("ascii")


def _aad(state_hash: str, device_id: str) -> bytes:
    return f"SuperIA/openrouter-pkce/v1/{state_hash}/{device_id}".encode("utf-8")


def initialize_provider_oauth_store(database_url: str) -> None:
    with closing(connect_database(database_url)) as connection:
        connection.execute(
            """
            CREATE TABLE IF NOT EXISTS provider_oauth_states (
                state_hash TEXT PRIMARY KEY,
                device_id TEXT NOT NULL,
                encrypted_verifier TEXT NOT NULL,
                nonce TEXT NOT NULL,
                auth_tag TEXT NOT NULL,
                created_at BIGINT NOT NULL,
                expires_at BIGINT NOT NULL,
                used_at BIGINT
            )
            """
        )
        connection.commit()


def create_openrouter_authorization(
    database_url: str,
    device_id: str,
    callback_url: str,
) -> dict[str, str | int]:
    if not callback_url.startswith("https://") or len(callback_url) > 2048:
        raise ProviderOAuthError("È necessario configurare un callback HTTPS pubblico.")
    if not device_id or len(device_id) > 128:
        raise ProviderOAuthError("Dispositivo non valido.")
    key = _master_key()
    verifier = secrets.token_urlsafe(48)
    state = secrets.token_urlsafe(32)
    state_hash = hashlib.sha256(state.encode("ascii")).hexdigest()
    nonce = os.urandom(12)
    cipher = AES.new(key, AES.MODE_GCM, nonce=nonce)
    cipher.update(_aad(state_hash, device_id))
    ciphertext, tag = cipher.encrypt_and_digest(verifier.encode("ascii"))
    now = int(time.time())
    expires_at = now + _STATE_TTL_SECONDS
    with closing(connect_database(database_url)) as connection:
        connection.execute(
            """
            INSERT INTO provider_oauth_states
                (state_hash, device_id, encrypted_verifier, nonce, auth_tag, created_at, expires_at, used_at)
            VALUES (?, ?, ?, ?, ?, ?, ?, NULL)
            """,
            (
                state_hash,
                device_id,
                base64.b64encode(ciphertext).decode("ascii"),
                base64.b64encode(nonce).decode("ascii"),
                base64.b64encode(tag).decode("ascii"),
                now,
                expires_at,
            ),
        )
        connection.commit()
    query = urlencode({
        "callback_url": callback_url,
        "code_challenge": _challenge(verifier),
        "code_challenge_method": "S256",
        "state": state,
        "key_label": "SuperIA",
    })
    return {
        "authorization_url": f"{_OPENROUTER_AUTH_URL}?{query}",
        "expires_in": _STATE_TTL_SECONDS,
    }


def consume_openrouter_state(
    database_url: str,
    state: str,
) -> tuple[str, str]:
    if not isinstance(state, str) or len(state) < 32 or len(state) > 256:
        raise ProviderOAuthError("Stato OAuth non valido o scaduto.")
    state_hash = hashlib.sha256(state.encode("ascii", errors="ignore")).hexdigest()
    now = int(time.time())
    with closing(connect_database(database_url)) as connection:
        cursor = connection.execute(
            """
            UPDATE provider_oauth_states SET used_at = ?
            WHERE state_hash = ? AND expires_at > ? AND used_at IS NULL
            """,
            (now, state_hash, now),
        )
        if cursor.rowcount != 1:
            connection.commit()
            raise ProviderOAuthError("Stato OAuth non valido, scaduto o già utilizzato.")
        row = connection.execute(
            """
            SELECT device_id, encrypted_verifier, nonce, auth_tag
            FROM provider_oauth_states WHERE state_hash = ?
            """,
            (state_hash,),
        ).fetchone()
        connection.commit()
    if row is None:
        raise ProviderOAuthError("Stato OAuth non disponibile.")
    try:
        cipher = AES.new(
            _master_key(),
            AES.MODE_GCM,
            nonce=base64.b64decode(row["nonce"], validate=True),
        )
        cipher.update(_aad(state_hash, str(row["device_id"])))
        verifier = cipher.decrypt_and_verify(
            base64.b64decode(row["encrypted_verifier"], validate=True),
            base64.b64decode(row["auth_tag"], validate=True),
        ).decode("ascii")
        if _challenge(verifier) == "":
            raise ValueError("Invalid verifier")
        return str(row["device_id"]), verifier
    except Exception as exc:
        raise ProviderOAuthError("Verifica PKCE non riuscita.") from exc


async def complete_openrouter_authorization(
    database_url: str,
    state: str,
    code: str,
) -> None:
    if not isinstance(code, str) or not code or len(code) > _MAX_CODE_LENGTH:
        raise ProviderOAuthError("Codice di autorizzazione non valido.")
    device_id, verifier = consume_openrouter_state(database_url, state)
    try:
        async with httpx.AsyncClient(
            timeout=httpx.Timeout(15.0, connect=5.0),
            follow_redirects=False,
        ) as client:
            response = await client.post(
                _OPENROUTER_EXCHANGE_URL,
                headers={"Content-Type": "application/json"},
                json={
                    "code": code,
                    "code_verifier": verifier,
                    "code_challenge_method": "S256",
                },
            )
        if response.status_code != 200:
            raise ProviderOAuthError("OpenRouter non ha completato l'autorizzazione.")
        payload = response.json()
        api_key = payload.get("key") if isinstance(payload, dict) else None
        if not isinstance(api_key, str) or not api_key.startswith("sk-or-v1-"):
            raise ProviderOAuthError("OpenRouter ha restituito una credenziale non valida.")
        store_provider_credential(database_url, device_id, _PROVIDER_ID, api_key)
    except ProviderOAuthError:
        raise
    except Exception as exc:
        raise ProviderOAuthError("Collegamento OpenRouter non riuscito.") from exc
    finally:
        verifier = ""
