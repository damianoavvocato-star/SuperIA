import sqlite3

import pytest

from app.provider_credentials import (
    CredentialVaultError,
    delete_provider_credential,
    get_provider_credential,
    has_provider_credential,
    initialize_provider_credential_store,
    store_provider_credential,
)

KEY = "11" * 32
OTHER_KEY = "22" * 32
SECRET = "sk-or-v1-" + "a" * 48


@pytest.fixture
def vault(tmp_path, monkeypatch):
    database = str(tmp_path / "provider-vault.sqlite3")
    monkeypatch.setenv("SUPERIA_PROVIDER_VAULT_KEY", KEY)
    initialize_provider_credential_store(database)
    return database


def test_credential_round_trip_is_encrypted_at_rest(vault):
    store_provider_credential(vault, "device-a", "openrouter", SECRET)
    assert get_provider_credential(vault, "device-a", "openrouter") == SECRET

    with sqlite3.connect(vault) as connection:
        stored = connection.execute(
            "SELECT encrypted_secret, nonce, auth_tag FROM provider_credentials"
        ).fetchone()
    assert SECRET not in stored[0]
    assert SECRET.encode() not in stored[0].encode()
    assert len(stored[1]) > 0 and len(stored[2]) > 0


def test_credentials_are_isolated_by_device(vault):
    store_provider_credential(vault, "device-a", "openrouter", SECRET)
    assert get_provider_credential(vault, "device-b", "openrouter") is None
    assert has_provider_credential(vault, "device-a", "openrouter")
    assert not has_provider_credential(vault, "device-b", "openrouter")


def test_upsert_replaces_existing_key(vault):
    replacement = "sk-or-v1-" + "b" * 48
    store_provider_credential(vault, "device-a", "openrouter", SECRET)
    store_provider_credential(vault, "device-a", "openrouter", replacement)
    assert get_provider_credential(vault, "device-a", "openrouter") == replacement


def test_delete_disconnects_provider(vault):
    store_provider_credential(vault, "device-a", "openrouter", SECRET)
    assert delete_provider_credential(vault, "device-a", "openrouter")
    assert get_provider_credential(vault, "device-a", "openrouter") is None
    assert not delete_provider_credential(vault, "device-a", "openrouter")


def test_wrong_master_key_fails_closed(vault, monkeypatch):
    store_provider_credential(vault, "device-a", "openrouter", SECRET)
    monkeypatch.setenv("SUPERIA_PROVIDER_VAULT_KEY", OTHER_KEY)
    with pytest.raises(CredentialVaultError):
        get_provider_credential(vault, "device-a", "openrouter")


def test_missing_or_malformed_master_key_fails_closed(vault, monkeypatch):
    monkeypatch.delenv("SUPERIA_PROVIDER_VAULT_KEY")
    with pytest.raises(CredentialVaultError):
        store_provider_credential(vault, "device-a", "openrouter", SECRET)
    monkeypatch.setenv("SUPERIA_PROVIDER_VAULT_KEY", "not-a-key")
    with pytest.raises(CredentialVaultError):
        store_provider_credential(vault, "device-a", "openrouter", SECRET)


def test_rejects_non_openrouter_or_malformed_credentials(vault):
    with pytest.raises(ValueError):
        store_provider_credential(vault, "device-a", "groq", SECRET)
    with pytest.raises(ValueError):
        store_provider_credential(vault, "device-a", "openrouter", "not-a-key")


def test_ciphertext_cannot_be_moved_to_another_device(vault):
    store_provider_credential(vault, "device-a", "openrouter", SECRET)
    with sqlite3.connect(vault) as connection:
        connection.execute(
            "UPDATE provider_credentials SET device_id = ? WHERE device_id = ?",
            ("device-b", "device-a"),
        )
        connection.commit()
    with pytest.raises(CredentialVaultError):
        get_provider_credential(vault, "device-b", "openrouter")


def test_postgres_vault_round_trip(monkeypatch):
    import os

    monkeypatch.setenv("SUPERIA_PROVIDER_VAULT_KEY", KEY)
    database_url = os.environ.get("SUPERIA_TEST_POSTGRES_URL")
    if not database_url:
        pytest.skip("PostgreSQL integration service is not configured")
    initialize_provider_credential_store(database_url)
    store_provider_credential(database_url, "provider-vault-ci-device", "openrouter", SECRET)
    try:
        assert get_provider_credential(
            database_url, "provider-vault-ci-device", "openrouter"
        ) == SECRET
    finally:
        delete_provider_credential(
            database_url, "provider-vault-ci-device", "openrouter"
        )
