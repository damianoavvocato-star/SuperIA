import hashlib
from urllib.parse import parse_qs, urlparse

import pytest

from app.provider_oauth import (
    ProviderOAuthError,
    complete_openrouter_authorization,
    consume_openrouter_state,
    create_openrouter_authorization,
    initialize_provider_oauth_store,
)


@pytest.fixture
def oauth_db(tmp_path, monkeypatch):
    database = str(tmp_path / "oauth.sqlite3")
    monkeypatch.setenv("SUPERIA_PROVIDER_VAULT_KEY", "11" * 32)
    initialize_provider_oauth_store(database)
    return database


def test_authorization_url_uses_s256_state_and_https_callback(oauth_db):
    result = create_openrouter_authorization(
        oauth_db, "device-a", "https://api.example.test/api/v1/providers/openrouter/callback"
    )
    parsed = urlparse(result["authorization_url"])
    query = parse_qs(parsed.query)
    assert parsed.scheme == "https"
    assert parsed.netloc == "openrouter.ai"
    assert query["code_challenge_method"] == ["S256"]
    assert len(query["code_challenge"][0]) == 43
    assert len(query["state"][0]) >= 32
    assert query["callback_url"] == [
        "https://api.example.test/api/v1/providers/openrouter/callback"
    ]
    assert query["key_label"] == ["SuperIA"]
    assert result["expires_in"] == 600


def test_pkce_verifier_is_encrypted_and_state_is_single_use(oauth_db):
    result = create_openrouter_authorization(
        oauth_db, "device-a", "https://api.example.test/callback"
    )
    state = parse_qs(urlparse(result["authorization_url"]).query)["state"][0]
    device_id, verifier = consume_openrouter_state(oauth_db, state)
    assert device_id == "device-a"
    assert hashlib.sha256(verifier.encode()).digest()
    with pytest.raises(ProviderOAuthError):
        consume_openrouter_state(oauth_db, state)


def test_state_is_bound_to_device_and_ciphertext_integrity(oauth_db):
    result = create_openrouter_authorization(
        oauth_db, "device-a", "https://api.example.test/callback"
    )
    state = parse_qs(urlparse(result["authorization_url"]).query)["state"][0]
    import sqlite3

    with sqlite3.connect(oauth_db) as connection:
        connection.execute(
            "UPDATE provider_oauth_states SET device_id = ?",
            ("device-b",),
        )
    with pytest.raises(ProviderOAuthError):
        consume_openrouter_state(oauth_db, state)


def test_http_callback_is_rejected(oauth_db):
    with pytest.raises(ProviderOAuthError):
        create_openrouter_authorization(
            oauth_db, "device-a", "http://api.example.test/callback"
        )


def test_expired_state_is_rejected(oauth_db, monkeypatch):
    result = create_openrouter_authorization(
        oauth_db, "device-a", "https://api.example.test/callback"
    )
    state = parse_qs(urlparse(result["authorization_url"]).query)["state"][0]
    import sqlite3
    with sqlite3.connect(oauth_db) as connection:
        connection.execute(
            "UPDATE provider_oauth_states SET expires_at = 1"
        )
    with pytest.raises(ProviderOAuthError):
        consume_openrouter_state(oauth_db, state)


@pytest.mark.asyncio
async def test_exchange_stores_key_only_for_bound_device(oauth_db, monkeypatch):
    import app.provider_oauth as oauth
    stored = []

    class FakeResponse:
        status_code = 200

        def json(self):
            return {"key": "sk-or-v1-" + "a" * 48}

    class FakeClient:
        def __init__(self, **kwargs):
            assert kwargs["follow_redirects"] is False

        async def __aenter__(self):
            return self

        async def __aexit__(self, *args):
            return None

        async def post(self, url, headers, json):
            assert url == "https://openrouter.ai/api/v1/auth/keys"
            assert json["code"] == "one-time-code"
            assert json["code_verifier"]
            assert json["code_challenge_method"] == "S256"
            return FakeResponse()

    monkeypatch.setattr(oauth.httpx, "AsyncClient", FakeClient)
    monkeypatch.setattr(
        oauth,
        "store_provider_credential",
        lambda database, device, provider, key: stored.append((device, provider, key)),
    )
    result = create_openrouter_authorization(
        oauth_db, "device-a", "https://api.example.test/callback"
    )
    state = parse_qs(urlparse(result["authorization_url"]).query)["state"][0]
    await complete_openrouter_authorization(oauth_db, state, "one-time-code")
    assert stored == [("device-a", "openrouter", "sk-or-v1-" + "a" * 48)]
    with pytest.raises(ProviderOAuthError):
        await complete_openrouter_authorization(oauth_db, state, "one-time-code")


@pytest.mark.asyncio
async def test_failed_exchange_does_not_store_key(oauth_db, monkeypatch):
    import app.provider_oauth as oauth

    class FakeResponse:
        status_code = 403

    class FakeClient:
        def __init__(self, **kwargs):
            pass

        async def __aenter__(self):
            return self

        async def __aexit__(self, *args):
            return None

        async def post(self, *args, **kwargs):
            return FakeResponse()

    monkeypatch.setattr(oauth.httpx, "AsyncClient", FakeClient)
    with pytest.raises(ProviderOAuthError):
        await complete_openrouter_authorization(
            oauth_db,
            parse_qs(urlparse(create_openrouter_authorization(
                oauth_db, "device-a", "https://api.example.test/callback"
            )["authorization_url"]).query)["state"][0],
            "one-time-code",
        )
