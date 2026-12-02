import os
import uuid

import pytest

from app.chat_requests import (
    claim_chat_request,
    complete_chat_request,
    request_payload_hash,
    fail_chat_request,
    refresh_chat_request_lease,
    initialize_chat_request_store,
)


def test_postgres_chat_request_claim_and_encrypted_replay():
    database_url = os.environ.get("SUPERIA_TEST_POSTGRES_URL")
    if not database_url:
        pytest.skip("PostgreSQL integration service is not configured")

    device_id = str(uuid.uuid4())
    request_id = str(uuid.uuid4())
    initialize_chat_request_store(database_url)
    secret = "postgres-test-idempotency-secret-at-least-32-chars"
    messages = [{"role": "user", "content": "Test PostgreSQL replay"}]
    payload_hash = request_payload_hash(messages, None)

    first = claim_chat_request(database_url, device_id, request_id, payload_hash, secret)
    assert first["state"] == "claimed"

    duplicate = claim_chat_request(database_url, device_id, request_id, payload_hash, secret)
    assert duplicate["state"] == "processing"

    complete_chat_request(
        database_url,
        device_id,
        request_id,
        "Risposta PostgreSQL cifrata",
        "test-model",
        "test-provider",
        secret,
        str(first["lease_token"]),
    )

    replay = claim_chat_request(database_url, device_id, request_id, payload_hash, secret)
    assert replay == {
        "state": "completed",
        "content": "Risposta PostgreSQL cifrata",
        "model": "test-model",
        "provider": "test-provider",
    }



def test_active_stream_refreshes_its_processing_lease(tmp_path, monkeypatch):
    import app.chat_requests as store

    database = str(tmp_path / "lease.sqlite3")
    initialize_chat_request_store(database)
    secret = "lease-test-secret-that-is-at-least-32-characters"
    messages = [{"role": "user", "content": "Stream lungo"}]
    payload_hash = request_payload_hash(messages, None)
    clock = [1_000_000]
    monkeypatch.setattr(store.time, "time", lambda: clock[0])

    first = claim_chat_request(database, "device-1", "request-1", payload_hash, secret)
    assert first["state"] == "claimed"

    clock[0] += 29 * 60
    assert refresh_chat_request_lease(database, "device-1", "request-1", str(first["lease_token"])) is True

    clock[0] += 2 * 60
    duplicate = claim_chat_request(database, "device-1", "request-1", payload_hash, secret)
    assert duplicate["state"] == "processing"


def test_stale_processing_lease_can_be_recovered(tmp_path, monkeypatch):
    import app.chat_requests as store

    database = str(tmp_path / "stale.sqlite3")
    initialize_chat_request_store(database)
    secret = "stale-test-secret-that-is-at-least-32-characters"
    messages = [{"role": "user", "content": "Recupero stream"}]
    payload_hash = request_payload_hash(messages, None)
    clock = [2_000_000]
    monkeypatch.setattr(store.time, "time", lambda: clock[0])

    first = claim_chat_request(database, "device-1", "request-2", payload_hash, secret)
    assert first["state"] == "claimed"

    clock[0] += store.PROCESSING_LEASE_SECONDS + 1
    recovered = claim_chat_request(database, "device-1", "request-2", payload_hash, secret)
    assert recovered["state"] == "claimed"

    duplicate = claim_chat_request(database, "device-1", "request-2", payload_hash, secret)
    assert duplicate["state"] == "processing"


def test_failed_request_can_be_retried_once(tmp_path):
    database = str(tmp_path / "failed.sqlite3")
    initialize_chat_request_store(database)
    secret = "failed-test-secret-that-is-at-least-32-characters"
    messages = [{"role": "user", "content": "Riprova"}]
    payload_hash = request_payload_hash(messages, None)

    first = claim_chat_request(database, "device-1", "request-3", payload_hash, secret)
    assert first["state"] == "claimed"
    assert fail_chat_request(database, "device-1", "request-3", str(first["lease_token"])) is True

    retry = claim_chat_request(database, "device-1", "request-3", payload_hash, secret)
    assert retry["state"] == "claimed"
    concurrent_retry = claim_chat_request(database, "device-1", "request-3", payload_hash, secret)
    assert concurrent_retry["state"] == "processing"



def test_old_lease_owner_cannot_refresh_fail_or_complete_after_recovery(tmp_path, monkeypatch):
    import app.chat_requests as store

    database = str(tmp_path / "fencing.sqlite3")
    initialize_chat_request_store(database)
    secret = "fencing-test-secret-that-is-at-least-32-characters"
    messages = [{"role": "user", "content": "Proteggi il proprietario"}]
    payload_hash = request_payload_hash(messages, None)
    clock = [3_000_000]
    monkeypatch.setattr(store.time, "time", lambda: clock[0])

    old_claim = claim_chat_request(database, "device-1", "request-fence", payload_hash, secret)
    assert old_claim["state"] == "claimed"
    old_token = str(old_claim["lease_token"])

    clock[0] += store.PROCESSING_LEASE_SECONDS + 1
    new_claim = claim_chat_request(database, "device-1", "request-fence", payload_hash, secret)
    assert new_claim["state"] == "claimed"
    new_token = str(new_claim["lease_token"])
    assert new_token != old_token

    assert refresh_chat_request_lease(database, "device-1", "request-fence", old_token) is False
    assert fail_chat_request(database, "device-1", "request-fence", old_token) is False
    assert complete_chat_request(
        database, "device-1", "request-fence", "Risposta vecchia",
        "old-model", "old-provider", secret, old_token,
    ) is False

    assert complete_chat_request(
        database, "device-1", "request-fence", "Risposta nuova",
        "new-model", "new-provider", secret, new_token,
    ) is True

    replay = claim_chat_request(database, "device-1", "request-fence", payload_hash, secret)
    assert replay["state"] == "completed"
    assert replay["content"] == "Risposta nuova"


def test_existing_chat_request_table_is_migrated_with_lease_token(tmp_path):
    import sqlite3

    database = str(tmp_path / "legacy.sqlite3")
    with sqlite3.connect(database) as connection:
        connection.execute("""
            CREATE TABLE chat_requests (
                device_id TEXT NOT NULL,
                request_id TEXT NOT NULL,
                payload_hash TEXT NOT NULL,
                status TEXT NOT NULL,
                response_text TEXT,
                model TEXT,
                provider TEXT,
                created_at BIGINT NOT NULL,
                updated_at BIGINT NOT NULL,
                PRIMARY KEY (device_id, request_id)
            )
        """)
    initialize_chat_request_store(database)

    messages = [{"role": "user", "content": "Compatibilità database"}]
    claim = claim_chat_request(
        database, "device-1", "legacy-request",
        request_payload_hash(messages, None),
        "legacy-migration-secret-32-chars-minimum",
    )
    assert claim["state"] == "claimed"
    assert claim["lease_token"]



def test_idempotency_records_are_isolated_between_devices(tmp_path):
    database = str(tmp_path / "cross-device.sqlite3")
    initialize_chat_request_store(database)
    secret = "cross-device-secret-that-is-at-least-32-characters"
    request_id = "shared-request-id"
    messages = [{"role": "user", "content": "Richiesta privata"}]
    payload_hash = request_payload_hash(messages, None)

    first = claim_chat_request(database, "device-A", request_id, payload_hash, secret)
    assert first["state"] == "claimed"
    assert complete_chat_request(
        database, "device-A", request_id, "Risposta A", "model-a", "provider-a",
        secret, str(first["lease_token"]),
    )

    second = claim_chat_request(database, "device-B", request_id, payload_hash, secret)
    assert second["state"] == "claimed"
    assert complete_chat_request(
        database, "device-B", request_id, "Risposta B", "model-b", "provider-b",
        secret, str(second["lease_token"]),
    )

    replay_a = claim_chat_request(database, "device-A", request_id, payload_hash, secret)
    replay_b = claim_chat_request(database, "device-B", request_id, payload_hash, secret)
    assert replay_a["content"] == "Risposta A"
    assert replay_b["content"] == "Risposta B"


def test_reused_request_id_with_different_payload_is_rejected(tmp_path):
    database = str(tmp_path / "payload-conflict.sqlite3")
    initialize_chat_request_store(database)
    secret = "payload-conflict-secret-at-least-32-characters"
    first_messages = [{"role": "user", "content": "Prima domanda"}]
    second_messages = [{"role": "user", "content": "Domanda diversa"}]
    first_hash = request_payload_hash(first_messages, None)
    second_hash = request_payload_hash(second_messages, None)

    first = claim_chat_request(database, "device-1", "same-request-id", first_hash, secret)
    assert first["state"] == "claimed"
    assert complete_chat_request(
        database, "device-1", "same-request-id", "Risposta privata",
        "test-model", "test-provider", secret, str(first["lease_token"]),
    )

    conflict = claim_chat_request(database, "device-1", "same-request-id", second_hash, secret)
    assert conflict == {"state": "conflict"}


def test_tampered_encrypted_replay_fails_closed(tmp_path):
    import sqlite3

    from cryptography.exceptions import InvalidTag

    database = str(tmp_path / "tampered-replay.sqlite3")
    initialize_chat_request_store(database)
    secret = "tampered-replay-secret-at-least-32-characters"
    messages = [{"role": "user", "content": "Non divulgare"}]
    payload_hash = request_payload_hash(messages, None)

    first = claim_chat_request(database, "device-1", "tampered-request", payload_hash, secret)
    assert first["state"] == "claimed"
    assert complete_chat_request(
        database, "device-1", "tampered-request", "Risposta segreta",
        "test-model", "test-provider", secret, str(first["lease_token"]),
    )

    with sqlite3.connect(database) as connection:
        encrypted = connection.execute(
            "SELECT response_text FROM chat_requests WHERE device_id = ? AND request_id = ?",
            ("device-1", "tampered-request"),
        ).fetchone()[0]
        replacement = ("A" if encrypted[0] != "A" else "B") + encrypted[1:]
        connection.execute(
            "UPDATE chat_requests SET response_text = ? WHERE device_id = ? AND request_id = ?",
            (replacement, "device-1", "tampered-request"),
        )

    with pytest.raises(InvalidTag):
        claim_chat_request(database, "device-1", "tampered-request", payload_hash, secret)

def test_concurrent_claims_only_grant_one_lease(tmp_path):
    from concurrent.futures import ThreadPoolExecutor
    from threading import Barrier

    database = str(tmp_path / "concurrent-claims.sqlite3")
    initialize_chat_request_store(database)
    secret = "concurrent-claim-secret-at-least-32-characters"
    messages = [{"role": "user", "content": "Una sola esecuzione"}]
    payload_hash = request_payload_hash(messages, None)
    barrier = Barrier(2)

    def claim():
        barrier.wait(timeout=5)
        return claim_chat_request(
            database, "device-1", "concurrent-request", payload_hash, secret
        )

    with ThreadPoolExecutor(max_workers=2) as executor:
        results = list(executor.map(lambda _: claim(), range(2)))

    states = sorted(result["state"] for result in results)
    assert states == ["claimed", "processing"]
    assert len({result.get("lease_token") for result in results if result["state"] == "claimed"}) == 1



def test_postgres_concurrent_claims_only_grant_one_lease():
    database_url = os.environ.get("SUPERIA_TEST_POSTGRES_URL")
    if not database_url:
        pytest.skip("PostgreSQL integration service is not configured")

    from concurrent.futures import ThreadPoolExecutor
    from threading import Barrier

    initialize_chat_request_store(database_url)
    secret = "postgres-concurrent-claim-secret-at-least-32-chars"
    device_id = str(uuid.uuid4())
    request_id = str(uuid.uuid4())
    messages = [{"role": "user", "content": "Claim concorrente PostgreSQL"}]
    payload_hash = request_payload_hash(messages, None)
    barrier = Barrier(2)

    def claim():
        barrier.wait(timeout=5)
        return claim_chat_request(
            database_url, device_id, request_id, payload_hash, secret
        )

    with ThreadPoolExecutor(max_workers=2) as executor:
        results = list(executor.map(lambda _: claim(), range(2)))

    assert sorted(result["state"] for result in results) == ["claimed", "processing"]
    claimed = [result for result in results if result["state"] == "claimed"]
    assert len(claimed) == 1
    assert claimed[0]["lease_token"]


def test_stale_request_recovers_from_persistent_store_after_module_restart(tmp_path, monkeypatch):
    import importlib
    import app.chat_requests as store

    database = str(tmp_path / "restart-recovery.sqlite3")
    initialize_chat_request_store(database)
    secret = "restart-recovery-secret-at-least-32-characters"
    messages = [{"role": "user", "content": "Recupero dopo riavvio"}]
    payload_hash = request_payload_hash(messages, None)
    clock = [4_000_000]
    monkeypatch.setattr(store.time, "time", lambda: clock[0])

    original = store.claim_chat_request(
        database, "device-restart", "request-restart", payload_hash, secret
    )
    assert original["state"] == "claimed"

    # Simulate a fresh backend process: module-level state is discarded while
    # the SQLite file remains the shared persistent store.
    restarted_store = importlib.reload(store)
    monkeypatch.setattr(restarted_store.time, "time", lambda: clock[0])
    clock[0] += restarted_store.PROCESSING_LEASE_SECONDS + 1

    recovered = restarted_store.claim_chat_request(
        database, "device-restart", "request-restart", payload_hash, secret
    )
    assert recovered["state"] == "claimed"
    assert recovered["lease_token"] != original["lease_token"]

    assert restarted_store.complete_chat_request(
        database, "device-restart", "request-restart",
        "Risposta recuperata", "restart-model", "restart-provider",
        secret, str(original["lease_token"]),
    ) is False
    assert restarted_store.complete_chat_request(
        database, "device-restart", "request-restart",
        "Risposta recuperata", "restart-model", "restart-provider",
        secret, str(recovered["lease_token"]),
    ) is True

    replay = restarted_store.claim_chat_request(
        database, "device-restart", "request-restart", payload_hash, secret
    )
    assert replay["state"] == "completed"
    assert replay["content"] == "Risposta recuperata"


def test_concurrent_stale_lease_recovery_grants_one_new_owner(tmp_path, monkeypatch):
    from concurrent.futures import ThreadPoolExecutor
    from threading import Barrier
    import app.chat_requests as store

    database = str(tmp_path / "concurrent-stale-recovery.sqlite3")
    initialize_chat_request_store(database)
    secret = "concurrent-stale-secret-at-least-32-characters"
    payload_hash = request_payload_hash([{"role": "user", "content": "Ripresa concorrente"}], None)
    clock = [5_000_000]
    monkeypatch.setattr(store.time, "time", lambda: clock[0])
    initial = claim_chat_request(database, "device-stale", "request-stale", payload_hash, secret)
    assert initial["state"] == "claimed"

    clock[0] += store.PROCESSING_LEASE_SECONDS + 1
    barrier = Barrier(2)

    def recover():
        barrier.wait(timeout=5)
        return claim_chat_request(database, "device-stale", "request-stale", payload_hash, secret)

    with ThreadPoolExecutor(max_workers=2) as executor:
        results = list(executor.map(lambda _: recover(), range(2)))

    assert sorted(result["state"] for result in results) == ["claimed", "processing"]
    new_owner = next(result for result in results if result["state"] == "claimed")
    assert new_owner["lease_token"] != initial["lease_token"]


def test_postgres_concurrent_stale_lease_recovery_grants_one_new_owner(monkeypatch):
    database_url = os.environ.get("SUPERIA_TEST_POSTGRES_URL")
    if not database_url:
        pytest.skip("PostgreSQL integration service is not configured")

    from concurrent.futures import ThreadPoolExecutor
    from threading import Barrier
    import app.chat_requests as store

    initialize_chat_request_store(database_url)
    secret = "postgres-stale-recovery-secret-at-least-32-chars"
    device_id, request_id = str(uuid.uuid4()), str(uuid.uuid4())
    payload_hash = request_payload_hash([{"role": "user", "content": "Ripresa PostgreSQL"}], None)
    clock = [6_000_000]
    monkeypatch.setattr(store.time, "time", lambda: clock[0])
    initial = claim_chat_request(database_url, device_id, request_id, payload_hash, secret)
    assert initial["state"] == "claimed"

    clock[0] += store.PROCESSING_LEASE_SECONDS + 1
    barrier = Barrier(2)

    def recover():
        barrier.wait(timeout=5)
        return claim_chat_request(database_url, device_id, request_id, payload_hash, secret)

    with ThreadPoolExecutor(max_workers=2) as executor:
        results = list(executor.map(lambda _: recover(), range(2)))

    assert sorted(result["state"] for result in results) == ["claimed", "processing"]
    new_owner = next(result for result in results if result["state"] == "claimed")
    assert new_owner["lease_token"] != initial["lease_token"]


def test_processing_lease_recovery_window_is_two_minutes():
    from app.chat_requests import PROCESSING_LEASE_SECONDS

    assert PROCESSING_LEASE_SECONDS == 120


def test_chat_response_encryption_round_trip_and_tamper_detection():
    import base64

    from app.chat_requests import _decrypt_response, _encrypt_response

    secret = "aes-gcm-test-secret-that-is-at-least-32-characters"
    encrypted = _encrypt_response("Risposta privata cifrata", secret)
    assert _decrypt_response(encrypted, secret) == "Risposta privata cifrata"

    packed = bytearray(base64.urlsafe_b64decode(encrypted.encode("ascii")))
    packed[-1] ^= 0x01
    tampered = base64.urlsafe_b64encode(packed).decode("ascii")
    with pytest.raises(ValueError):
        _decrypt_response(tampered, secret)


def test_chat_response_encryption_rejects_truncated_payload():
    from app.chat_requests import _decrypt_response

    with pytest.raises(ValueError, match="truncated"):
        _decrypt_response("YWJj", "truncated-test-secret-at-least-32-chars")
