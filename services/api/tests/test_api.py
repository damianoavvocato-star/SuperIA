import hashlib
import json
import os
import pytest

from fastapi.testclient import TestClient

from app.device_auth import issue_device_token, validate_device_token
from app.main import MAX_API_BODY_BYTES, app, get_jina_reader_client, get_openalex_client, get_crossref_client, get_wikipedia_client, get_arxiv_client, get_provider, get_research_client, get_fish_audio_tts
from app.database import connect_database



class FakeOpenAlex:
    def __init__(self, fail_with_quota=False):
        self.fail_with_quota = fail_with_quota
        self.calls = []

    async def search(self, query, max_results=5):
        self.calls.append((query, max_results))
        if self.fail_with_quota:
            from app.research import ResearchQuotaExhausted
            raise ResearchQuotaExhausted("quota")
        return {"provider": "openalex", "results": [{"title": "Paper di prova"}]}


def test_scholarly_search_requires_device_token(auth_environment):
    response = TestClient(app).post(
        "/api/v1/research/scholarly",
        json={"query": "intelligenza artificiale"},
    )
    assert response.status_code == 401


def test_scholarly_search_uses_authenticated_keyless_adapter(auth_environment):
    database, token_data = auth_environment
    fake = FakeOpenAlex()
    app.dependency_overrides[get_openalex_client] = lambda: fake
    try:
        response = TestClient(
            app,
            headers={"Authorization": "Bearer " + token_data["access_token"]},
        ).post(
            "/api/v1/research/scholarly",
            json={"query": "intelligenza artificiale", "max_results": 3},
        )
        assert response.status_code == 200
        assert response.json()["provider"] == "openalex"
        assert fake.calls == [("intelligenza artificiale", 3)]
        with connect_database(database) as connection:
            used = connection.execute(
                "SELECT credits_used FROM research_usage_counters WHERE provider_id = 'openalex'"
            ).fetchone()
        assert int(used["credits_used"]) == 1
    finally:
        app.dependency_overrides.pop(get_openalex_client, None)


def test_scholarly_search_quota_response_stops_for_the_utc_day(auth_environment):
    database, token_data = auth_environment
    fake = FakeOpenAlex(fail_with_quota=True)
    app.dependency_overrides[get_openalex_client] = lambda: fake
    try:
        response = TestClient(
            app,
            headers={"Authorization": "Bearer " + token_data["access_token"]},
        ).post(
            "/api/v1/research/scholarly",
            json={"query": "intelligenza artificiale"},
        )
        assert response.status_code == 429
        with connect_database(database) as connection:
            used = connection.execute(
                "SELECT credits_used FROM research_usage_counters WHERE provider_id = 'openalex'"
            ).fetchone()
        from app.research import OPENALEX_DAILY_SAFETY_BUDGET
        assert int(used["credits_used"]) == OPENALEX_DAILY_SAFETY_BUDGET
    finally:
        app.dependency_overrides.pop(get_openalex_client, None)


class FakeProvider:
    def __init__(self):
        self.stream_calls = 0
        self.chat_calls = 0

    async def chat(self, messages, model=None):
        self.chat_calls += 1
        return {"content": "Risposta di prova", "model": model or "fake-local", "provider": "fake"}

    async def list_models(self):
        return ["fake-local"]

    def probe_fingerprint(self, provider_id, model):
        return hashlib.sha256(f"{provider_id}:{model}:test".encode()).hexdigest()

    async def stream_chat(self, messages, model=None):
        self.stream_calls += 1
        yield {"event": "delta", "text":"Risposta ", "provider": "fake", "model": "fake-local"}
        yield {"event": "delta", "text":"in streaming", "provider": "fake", "model": "fake-local"}
        yield {"event": "done", "provider": "fake", "model": "fake-local"}


@pytest.fixture
def auth_environment(tmp_path, monkeypatch):
    database = str(tmp_path / "auth.sqlite3")
    monkeypatch.setenv("SUPERIA_AUTH_DB", database)
    monkeypatch.setenv("SUPERIA_PAIRING_CODE", "pairing-secret-code-123456")
    monkeypatch.setenv("SUPERIA_PAIRING_EDGE_RATE_LIMIT_CONFIRMED", "true")
    monkeypatch.setenv("SUPERIA_ADMIN_TOKEN", "admin-secret-token-123456")
    monkeypatch.setenv("SUPERIA_CHAT_IDEMPOTENCY_KEY", "test-idempotency-encryption-secret-keep-stable")
    app.dependency_overrides[get_provider] = lambda: FakeProvider()
    from app.rate_limits import initialize_rate_limit_store
    from app.chat_requests import initialize_chat_request_store
    from app.research import initialize_research_usage_store
    initialize_rate_limit_store(database)
    initialize_chat_request_store(database)
    initialize_research_usage_store(database)
    token_data = issue_device_token(database, "test-device")
    yield database, token_data
    app.dependency_overrides.pop(get_provider, None)


def test_health():
    response = TestClient(app).get("/health")
    assert response.status_code == 200 and response.json()["status"] == "ok"


def test_device_pairing_stays_disabled_without_confirmed_edge_limit(monkeypatch):
    monkeypatch.setenv("SUPERIA_PAIRING_CODE", "pairing-secret-code-123456")
    monkeypatch.delenv("SUPERIA_PAIRING_EDGE_RATE_LIMIT_CONFIRMED", raising=False)
    response = TestClient(app).post("/api/v1/device/pair", json={
        "pairing_code": "pairing-secret-code-123456",
        "device_name": "Realme",
    })
    assert response.status_code == 503
    assert "protezione anti-abuso non confermata" in response.json()["detail"]


def test_device_pairing_issues_unique_token(auth_environment):
    database, _ = auth_environment
    client = TestClient(app)
    response = client.post("/api/v1/device/pair", json={
        "pairing_code": "pairing-secret-code-123456",
        "device_name": "Realme",
    })
    assert response.status_code == 200
    token = response.json()["access_token"]
    assert validate_device_token(database, token)
    assert response.json()["device_id"]


def test_device_pairing_rejects_wrong_code(auth_environment):
    response = TestClient(app).post("/api/v1/device/pair", json={
        "pairing_code": "incorrect-pairing-code",
        "device_name": "Unknown",
    })
    assert response.status_code == 401


def test_device_token_can_be_revoked(auth_environment):
    database, token_data = auth_environment
    client = TestClient(app, headers={"Authorization": "Bearer admin-secret-token-123456"})
    response = client.post("/api/v1/device/revoke", json={"device_id": token_data["device_id"]})
    assert response.status_code == 200 and response.json()["revoked"] is True
    assert not validate_device_token(database, token_data["access_token"])
    protected = TestClient(app, headers={"Authorization": "Bearer " + token_data["access_token"]})
    assert protected.get("/api/v1/models").status_code == 401


def test_revoke_requires_admin_token(auth_environment):
    response = TestClient(app).post("/api/v1/device/revoke", json={"device_id": "00000000-0000-0000-0000-000000000000"})
    assert response.status_code == 401


def test_capabilities_keep_cloud_disabled(auth_environment):
    database, token_data = auth_environment
    client = TestClient(app, headers={"Authorization": "Bearer " + token_data["access_token"]})
    response = client.get("/api/v1/capabilities")
    assert response.status_code == 200
    assert response.json()["external_providers_enabled_by_default"] is False
    assert response.json()["paid_fallback"] is False


def test_models_require_device_token(auth_environment):
    _, token_data = auth_environment
    client = TestClient(app, headers={"Authorization": "Bearer " + token_data["access_token"]})
    assert client.get("/api/v1/models").status_code == 200


def test_stream_endpoint_requires_device_token():
    response = TestClient(app).post(
        "/api/v1/chat/stream",
        json={"messages": [{"role": "user", "content": "Ciao"}]},
    )
    assert response.status_code == 401


def test_stream_endpoint_emits_sse_deltas_and_done(auth_environment):
    _, token_data = auth_environment
    client = TestClient(app, headers={"Authorization": "Bearer " + token_data["access_token"]})
    response = client.post(
        "/api/v1/chat/stream",
        json={"messages": [{"role": "user", "content": "Ciao"}]},
    )
    assert response.status_code == 200
    assert response.headers["content-type"].startswith("text/event-stream")
    assert 'event: delta' in response.text
    assert '"text":"Risposta "' in response.text
    assert '"text":"in streaming"' in response.text
    assert 'event: done' in response.text



def test_empty_provider_stream_is_retryable_and_never_replayed_as_completed(auth_environment):
    class EmptyProvider:
        async def stream_chat(self, messages, model=None):
            yield {"event": "done", "provider": "fake", "model": "fake-local"}

        async def list_models(self):
            return ["fake-local"]

    database, token_data = auth_environment
    request_id = "1b7a6d9e-4e31-4f3b-9a2c-8d6e5f4a3b21"
    payload = {
        "request_id": request_id,
        "messages": [{"role": "user", "content": "Rispondi con testo"}],
    }
    client = TestClient(app, headers={"Authorization": "Bearer " + token_data["access_token"]})
    app.dependency_overrides[get_provider] = lambda: EmptyProvider()
    try:
        empty = client.post("/api/v1/chat/stream", json=payload)
        assert empty.status_code == 200
        assert "event: error" in empty.text
        assert "event: done" not in empty.text

        with connect_database(database) as connection:
            row = connection.execute(
                "SELECT status FROM chat_requests WHERE request_id = ?",
                (request_id,),
            ).fetchone()
        assert row is not None and row["status"] == "failed"

        recovered = FakeProvider()
        app.dependency_overrides[get_provider] = lambda: recovered
        retry = client.post("/api/v1/chat/stream", json=payload)
        assert retry.status_code == 200
        assert "event: delta" in retry.text
        assert "event: done" in retry.text
        assert recovered.stream_calls == 1
    finally:
        app.dependency_overrides[get_provider] = lambda: FakeProvider()



def test_api_rejects_missing_or_invalid_device_token(auth_environment):
    TestClient(app)
    assert TestClient(app).get("/api/v1/models").status_code == 401
    assert TestClient(app, headers={"Authorization": "Bearer wrong-secret"}).get("/api/v1/models").status_code == 401


def test_api_fails_closed_when_auth_database_is_not_configured(monkeypatch):
    monkeypatch.delenv("SUPERIA_AUTH_DB", raising=False)
    monkeypatch.setenv("SUPERIA_PAIRING_CODE", "pairing-secret-code-123456")
    response = TestClient(app).post("/api/v1/device/pair", json={
        "pairing_code": "pairing-secret-code-123456",
        "device_name": "Test",
    })
    assert response.status_code == 503


def test_api_rejects_body_over_hard_limit(auth_environment):
    _, token_data = auth_environment
    client = TestClient(app, headers={"Authorization": "Bearer " + token_data["access_token"]})
    response = client.post(
        "/api/v1/chat/stream",
        content=b"x" * (MAX_API_BODY_BYTES + 1),
        headers={"Content-Type": "application/json"},
    )
    assert response.status_code == 413


def test_legacy_web_root_and_non_streaming_chat_routes_are_removed():
    client = TestClient(app)
    assert client.get("/").status_code == 404
    assert client.post("/api/v1/chat", json={"messages": [{"role": "user", "content": "Ciao"}]}).status_code == 404


def test_pairing_fails_closed_without_confirmed_edge_rate_limit(auth_environment, monkeypatch):
    monkeypatch.delenv("SUPERIA_PAIRING_EDGE_RATE_LIMIT_CONFIRMED", raising=False)
    response = TestClient(app).post("/api/v1/device/pair", json={
        "pairing_code": "pairing-secret-code-123456",
        "device_name": "Unprotected",
    })
    assert response.status_code == 503

def test_stream_returns_error_event_when_all_free_providers_are_exhausted(auth_environment):
    from app.providers.free_router import NoFreeProviderAvailable

    class UnavailableProvider:
        async def stream_chat(self, messages, model=None):
            raise NoFreeProviderAvailable(
                "Nessun provider gratuito disponibile. La conversazione resta salvata; riprova più tardi."
            )
            yield {}

        async def list_models(self):
            return []

    app.dependency_overrides[get_provider] = lambda: UnavailableProvider()
    try:
        _, token_data = auth_environment
        client = TestClient(
            app,
            headers={"Authorization": "Bearer " + token_data["access_token"]},
        )
        response = client.post(
            "/api/v1/chat/stream",
            json={"messages": [{"role": "user", "content": "Riprendi la mia richiesta"}]},
        )

        assert response.status_code == 200
        assert "event: error" in response.text
        assert "Nessun provider gratuito disponibile" in response.text
        assert "riprova più tardi" in response.text
    finally:
        app.dependency_overrides[get_provider] = lambda: FakeProvider()


def test_provider_endpoint_reports_safe_operational_state(auth_environment, tmp_path):
    from app.providers.free_router import FreeOnlyRouter

    _, token_data = auth_environment
    env = {
        "SUPERIA_FREE_ONLY": "true",
        "SUPERIA_PROVIDER_CLOUDFLARE_APPROVED_FREE": "true",
        "SUPERIA_PROVIDER_CLOUDFLARE_NO_PAYMENT_METHOD": "true",
        "SUPERIA_PROVIDER_CLOUDFLARE_HARD_STOP": "true",
        "SUPERIA_PROVIDER_CLOUDFLARE_NO_FIAT_BILLING": "true",
        "SUPERIA_PROVIDER_CLOUDFLARE_DATA_POLICY_APPROVED": "true",
        "SUPERIA_PROVIDER_CLOUDFLARE_API_KEY": "must-never-be-returned",
        "SUPERIA_PROVIDER_CLOUDFLARE_MODEL": "@cf/zai-org/glm-4.7-flash",
        "SUPERIA_PROVIDER_CLOUDFLARE_FREE_MODEL_IDS": "@cf/zai-org/glm-4.7-flash",
        "SUPERIA_PROVIDER_CLOUDFLARE_ACCOUNT_ID": "test-account",
    }
    router = FreeOnlyRouter(
        environ=env,
        state_db_path=str(tmp_path / "provider-status.sqlite3"),
    )
    app.dependency_overrides[get_provider] = lambda: router
    try:
        client = TestClient(
            app,
            headers={"Authorization": "Bearer " + token_data["access_token"]},
        )
        response = client.get("/api/v1/providers")
        assert response.status_code == 200
        payload = response.json()
        cloudflare = next(item for item in payload["providers"] if item["id"] == "cloudflare")
        assert cloudflare["enabled"] is True
        assert cloudflare["available"] is True
        assert cloudflare["state"] == "ready"
        assert "must-never-be-returned" not in response.text
        assert payload["paid_fallback"] is False
    finally:
        app.dependency_overrides[get_provider] = lambda: FakeProvider()



def test_stream_request_id_replays_completed_response_without_second_provider_call(auth_environment):
    _, token_data = auth_environment
    fake = FakeProvider()
    app.dependency_overrides[get_provider] = lambda: fake
    client = TestClient(app, headers={"Authorization": "Bearer " + token_data["access_token"]})
    payload = {
        "request_id": "d6cc17ef-78e6-4eb8-bba5-8a4c164bba6f",
        "messages": [{"role": "user", "content": "Rispondi una volta"}],
    }
    first = client.post("/api/v1/chat/stream", json=payload)
    second = client.post("/api/v1/chat/stream", json=payload)
    assert first.status_code == 200 and second.status_code == 200
    assert "Risposta " in first.text and "Risposta " in second.text
    assert 'event: done' in second.text
    assert fake.stream_calls == 1



def test_large_provider_delta_and_completed_replay_are_chunked_for_android_sse(auth_environment):
    class LargeDeltaProvider:
        def __init__(self):
            self.stream_calls = 0

        async def stream_chat(self, messages, model=None):
            self.stream_calls += 1
            yield {"event": "delta", "text": "é" * 40_000, "provider": "fake", "model": "fake-large"}
            yield {"event": "done", "provider": "fake", "model": "fake-large"}

        async def list_models(self):
            return ["fake-large"]

    _, token_data = auth_environment
    fake = LargeDeltaProvider()
    app.dependency_overrides[get_provider] = lambda: fake
    client = TestClient(app, headers={"Authorization": "Bearer " + token_data["access_token"]})
    payload = {
        "request_id": "4e2f6d2b-6e9a-45b0-a6c1-8c8a9b5b4a31",
        "messages": [{"role": "user", "content": "Verifica frame SSE grandi"}],
    }

    def collect_delta_text(response_text):
        pieces = []
        for block in response_text.split("\n\n"):
            if not block.startswith("event: delta\n"):
                continue
            data_line = next(line for line in block.splitlines() if line.startswith("data:"))
            raw = data_line.removeprefix("data:").strip()
            assert len(raw) <= 64 * 1024
            pieces.append(json.loads(raw)["text"])
        return "".join(pieces)

    try:
        first = client.post("/api/v1/chat/stream", json=payload)
        replay = client.post("/api/v1/chat/stream", json=payload)
        expected = "é" * 40_000
        assert first.status_code == replay.status_code == 200
        assert collect_delta_text(first.text) == expected
        assert collect_delta_text(replay.text) == expected
        assert "event: done" in replay.text
        assert fake.stream_calls == 1
    finally:
        app.dependency_overrides[get_provider] = lambda: FakeProvider()

def test_stream_request_id_rejects_reuse_with_different_payload(auth_environment):
    _, token_data = auth_environment
    client = TestClient(app, headers={"Authorization": "Bearer " + token_data["access_token"]})
    request_id = "6a2eac45-7b6d-4bd8-8d1b-97dc07a1c74e"
    first = client.post("/api/v1/chat/stream", json={
        "request_id": request_id,
        "messages": [{"role": "user", "content": "Prima richiesta"}],
    })
    conflict = client.post("/api/v1/chat/stream", json={
        "request_id": request_id,
        "messages": [{"role": "user", "content": "Contenuto diverso"}],
    })
    assert first.status_code == 200
    assert conflict.status_code == 409
    assert "contenuto diverso" in conflict.json()["detail"]


def test_stream_request_id_is_scoped_to_authenticated_device(auth_environment):
    database, token_data = auth_environment
    from app.device_auth import issue_device_token

    second_device = issue_device_token(database, "second-device")
    payload = {
        "request_id": "9a3e39a6-fbf6-47cc-b5de-f43a719ab6c8",
        "messages": [{"role": "user", "content": "Richiesta per dispositivo"}],
    }
    first_client = TestClient(app, headers={"Authorization": "Bearer " + token_data["access_token"]})
    second_client = TestClient(app, headers={"Authorization": "Bearer " + second_device["access_token"]})
    assert first_client.post("/api/v1/chat/stream", json=payload).status_code == 200
    assert second_client.post("/api/v1/chat/stream", json=payload).status_code == 200


def test_stream_request_id_rejects_an_already_processing_duplicate(auth_environment):
    from app.chat_requests import claim_chat_request, request_payload_hash

    database, token_data = auth_environment
    request_id = "ed75b51c-5078-4d0f-b11c-9a5cc0f0df53"
    messages = [{"role": "user", "content": "Richiesta già avviata"}]
    claim = claim_chat_request(
        database,
        token_data["device_id"],
        request_id,
        request_payload_hash(messages, None),
        os.environ["SUPERIA_CHAT_IDEMPOTENCY_KEY"],
    )
    assert claim["state"] == "claimed"
    client = TestClient(app, headers={"Authorization": "Bearer " + token_data["access_token"]})
    response = client.post("/api/v1/chat/stream", json={
        "request_id": request_id,
        "messages": messages,
    })
    assert response.status_code == 409
    assert "già in elaborazione" in response.json()["detail"]


def test_stream_returns_503_when_idempotency_store_is_unavailable(auth_environment, monkeypatch):
    import app.main as api_module

    _, token_data = auth_environment

    def unavailable(*args, **kwargs):
        raise RuntimeError("database schema unavailable")

    monkeypatch.setattr(api_module, "claim_chat_request", unavailable)
    client = TestClient(app, headers={"Authorization": "Bearer " + token_data["access_token"]})
    response = client.post("/api/v1/chat/stream", json={
        "request_id": "a9a2fd12-ec9c-4a1d-b8c8-4f7d3c8f4a1e",
        "messages": [{"role": "user", "content": "Archivio non disponibile"}],
    })

    assert response.status_code == 503
    assert response.json()["detail"] == "Archivio delle richieste chat temporaneamente non disponibile."


def test_stream_idempotency_response_is_encrypted_in_database(auth_environment):
    import sqlite3

    database, token_data = auth_environment
    client = TestClient(app, headers={"Authorization": "Bearer " + token_data["access_token"]})
    client.post("/api/v1/chat/stream", json={
        "request_id": "a9a2fd12-ec9c-4a1d-b8c8-4f7d3c8f4a1e",
        "messages": [{"role": "user", "content": "Risposta da proteggere"}],
    })
    with sqlite3.connect(database) as connection:
        stored = connection.execute(
            "SELECT response_text FROM chat_requests WHERE request_id = ?",
            ("a9a2fd12-ec9c-4a1d-b8c8-4f7d3c8f4a1e",),
        ).fetchone()[0]
    assert stored
    assert "Risposta " not in stored
    assert "in streaming" not in stored


def test_stream_request_id_fails_closed_without_encryption_secret(auth_environment, monkeypatch):
    _, token_data = auth_environment
    monkeypatch.delenv("SUPERIA_CHAT_IDEMPOTENCY_KEY", raising=False)
    client = TestClient(app, headers={"Authorization": "Bearer " + token_data["access_token"]})
    response = client.post("/api/v1/chat/stream", json={
        "request_id": "bb4fbfa9-2d48-4624-83b2-1a33f22a4edc",
        "messages": [{"role": "user", "content": "Non archiviare in chiaro"}],
    })
    assert response.status_code == 503
    assert "SUPERIA_CHAT_IDEMPOTENCY_KEY" in response.json()["detail"]



def test_stream_rejects_untrusted_sse_event_names(auth_environment):
    class MaliciousEventProvider:
        async def stream_chat(self, messages, model=None):
            yield {"event": "delta\nevent: injected", "text": "non deve passare"}
            yield {"event": "done"}

        async def list_models(self):
            return []

    _, token_data = auth_environment
    app.dependency_overrides[get_provider] = lambda: MaliciousEventProvider()
    try:
        client = TestClient(app, headers={"Authorization": "Bearer " + token_data["access_token"]})
        response = client.post("/api/v1/chat/stream", json={
            "messages": [{"role": "user", "content": "Test evento non valido"}],
        })
        assert response.status_code == 200
        assert "event: injected" not in response.text
        assert "event: error" in response.text
    finally:
        app.dependency_overrides[get_provider] = lambda: FakeProvider()


def test_stream_stops_consuming_provider_after_done(auth_environment):
    class TrailingProvider:
        def __init__(self):
            self.after_done = False

        async def stream_chat(self, messages, model=None):
            yield {"event": "delta", "text": "Risposta valida"}
            yield {"event": "done", "provider": "fake", "model": "fake-local"}
            self.after_done = True
            yield {"event": "delta", "text": "Dato tardivo"}

        async def list_models(self):
            return []

    _, token_data = auth_environment
    provider = TrailingProvider()
    app.dependency_overrides[get_provider] = lambda: provider
    try:
        client = TestClient(app, headers={"Authorization": "Bearer " + token_data["access_token"]})
        response = client.post("/api/v1/chat/stream", json={
            "messages": [{"role": "user", "content": "Termina al done"}],
        })
        assert response.status_code == 200
        assert "event: done" in response.text
        assert "Dato tardivo" not in response.text
        assert provider.after_done is False
    finally:
        app.dependency_overrides[get_provider] = lambda: FakeProvider()


def test_stream_emits_heartbeat_while_provider_is_silent(auth_environment, monkeypatch):
    import asyncio
    import app.main as api_module

    class SlowProvider(FakeProvider):
        async def stream_chat(self, messages, model=None):
            self.stream_calls += 1
            await asyncio.sleep(0.04)
            yield {"event": "delta", "text": "Dopo attesa", "provider": "fake", "model": "fake-local"}
            yield {"event": "done", "provider": "fake", "model": "fake-local"}

    _, token_data = auth_environment
    monkeypatch.setattr(api_module, "SSE_HEARTBEAT_SECONDS", 0.01)
    slow = SlowProvider()
    api_module.app.dependency_overrides[api_module.get_provider] = lambda: slow
    try:
        client = TestClient(
            api_module.app,
            headers={"Authorization": "Bearer " + token_data["access_token"]},
        )
        response = client.post(
            "/api/v1/chat/stream",
            json={
                "request_id": "b0b3c01f-4e61-4f0e-bfe8-4db3e1c2d3a4",
                "messages": [{"role": "user", "content": "Attendi il provider"}],
            },
        )
        assert response.status_code == 200
        assert ": keep-alive\n\n" in response.text
        assert 'event: delta' in response.text
        assert '"text":"Dopo attesa"' in response.text
        assert 'event: done' in response.text
        assert slow.stream_calls == 1
    finally:
        api_module.app.dependency_overrides[api_module.get_provider] = lambda: FakeProvider()



def test_pairing_requires_server_side_pairing_secret(auth_environment, monkeypatch):
    monkeypatch.delenv("SUPERIA_PAIRING_CODE", raising=False)
    response = TestClient(app).post("/api/v1/device/pair", json={
        "pairing_code": "pairing-secret-code-123456",
        "device_name": "NoSecret",
    })
    assert response.status_code == 503
    assert "SUPERIA_PAIRING_CODE" in response.json()["detail"]


@pytest.mark.parametrize("payload", [
    {"pairing_code": "too-short", "device_name": "Phone"},
    {"pairing_code": "pairing-secret-code-123456", "device_name": ""},
    {"pairing_code": "p" * 257, "device_name": "Phone"},
    {"pairing_code": "pairing-secret-code-123456", "device_name": "x" * 81},
])
def test_pairing_rejects_out_of_range_input(auth_environment, payload):
    response = TestClient(app).post("/api/v1/device/pair", json=payload)
    assert response.status_code == 422


def test_pairing_response_contains_only_individual_device_credentials(auth_environment):
    response = TestClient(app).post("/api/v1/device/pair", json={
        "pairing_code": "pairing-secret-code-123456",
        "device_name": "Privacy test phone",
    })
    assert response.status_code == 200
    payload = response.json()
    assert set(payload) == {"access_token", "device_id", "expires_at", "token_type"}
    assert payload["token_type"] == "Bearer"
    assert payload["expires_at"] > 0
    assert "pairing-secret-code-123456" not in response.text



def test_authenticated_device_rotation_replaces_old_token(auth_environment):
    database, token_data = auth_environment
    client = TestClient(app, headers={"Authorization": "Bearer " + token_data["access_token"]})
    response = client.post("/api/v1/device/rotate")
    assert response.status_code == 200
    rotated = response.json()
    assert rotated["device_id"] == token_data["device_id"]
    assert rotated["access_token"] != token_data["access_token"]
    assert validate_device_token(database, rotated["access_token"])
    assert not validate_device_token(database, token_data["access_token"])

    new_client = TestClient(app, headers={"Authorization": "Bearer " + rotated["access_token"]})
    assert new_client.get("/api/v1/models").status_code == 200


def test_authenticated_device_can_revoke_its_own_token(auth_environment):
    database, token_data = auth_environment
    client = TestClient(app, headers={"Authorization": "Bearer " + token_data["access_token"]})
    response = client.post("/api/v1/device/revoke-self")
    assert response.status_code == 200
    assert response.json() == {"revoked": True}
    assert not validate_device_token(database, token_data["access_token"])
    assert client.get("/api/v1/providers").status_code == 401


def test_device_rotation_requires_valid_current_token():
    response = TestClient(app).post("/api/v1/device/rotate")
    assert response.status_code == 401


def test_self_revocation_requires_valid_current_token():
    response = TestClient(app).post("/api/v1/device/revoke-self")
    assert response.status_code == 401



def test_staging_auth_database_rejects_sqlite_fallback(monkeypatch, tmp_path):
    from fastapi import HTTPException
    from app.main import _auth_database_path

    monkeypatch.setenv("SUPERIA_ENVIRONMENT", "staging")
    monkeypatch.setenv("SUPERIA_AUTH_DB", str(tmp_path / "auth.sqlite3"))
    monkeypatch.delenv("SUPERIA_DATABASE_URL", raising=False)
    with pytest.raises(HTTPException) as error:
        _auth_database_path()
    assert error.value.status_code == 503

    monkeypatch.setenv("SUPERIA_DATABASE_URL", str(tmp_path / "auth.sqlite3"))
    with pytest.raises(HTTPException) as error:
        _auth_database_path()
    assert error.value.status_code == 503


def test_staging_auth_database_accepts_shared_postgres_url(monkeypatch):
    from app.main import _auth_database_path

    monkeypatch.setenv("SUPERIA_ENVIRONMENT", "staging")
    monkeypatch.setenv("SUPERIA_DATABASE_URL", "postgresql://user:pass@db.example/superia")
    assert _auth_database_path() == "postgresql://user:pass@db.example/superia"



def test_admin_readiness_rejects_missing_and_invalid_admin_tokens(monkeypatch):
    monkeypatch.setenv("SUPERIA_ADMIN_TOKEN", "readiness-admin-secret")
    client = TestClient(app)

    missing = client.get("/api/v1/readiness")
    invalid = client.get(
        "/api/v1/readiness",
        headers={"Authorization": "Bearer wrong-admin-token"},
    )

    assert missing.status_code == 401
    assert invalid.status_code == 401
    assert "readiness-admin-secret" not in missing.text
    assert "readiness-admin-secret" not in invalid.text


def test_admin_readiness_distinguishes_database_auth_and_provider_state(tmp_path, monkeypatch):
    database = str(tmp_path / "readiness.sqlite3")
    issue_device_token(database, "readiness-device")
    monkeypatch.setenv("SUPERIA_ENVIRONMENT", "development")
    monkeypatch.setenv("SUPERIA_AUTH_DB", database)
    monkeypatch.setenv("SUPERIA_ROUTER_STATE_DB", str(tmp_path / "router-state.sqlite3"))
    monkeypatch.setenv("SUPERIA_ADMIN_TOKEN", "readiness-admin-secret")
    monkeypatch.setenv("SUPERIA_FREE_ONLY", "false")
    monkeypatch.delenv("SUPERIA_DATABASE_URL", raising=False)
    get_provider.cache_clear()
    try:
        response = TestClient(app).get(
            "/api/v1/readiness",
            headers={"Authorization": "Bearer readiness-admin-secret"},
        )
    finally:
        get_provider.cache_clear()

    assert response.status_code == 503
    payload = response.json()
    assert payload == {
        "status": "degraded",
        "process": "ok",
        "database": "ok",
        "device_auth": "ok",
        "chat_idempotency": "not_configured",
        "shared_stores": "ok",
        "provider_configuration": "none_configured",
        "upstream_provider_probe": "not_confirmed",
    }
    assert "readiness-admin-secret" not in response.text


def test_admin_readiness_reports_missing_postgres_as_degraded(monkeypatch, tmp_path):
    monkeypatch.setenv("SUPERIA_ENVIRONMENT", "staging")
    monkeypatch.setenv("SUPERIA_ADMIN_TOKEN", "readiness-admin-secret")
    monkeypatch.setenv("SUPERIA_AUTH_DB", str(tmp_path / "must-not-fallback.sqlite3"))
    monkeypatch.delenv("SUPERIA_DATABASE_URL", raising=False)
    response = TestClient(app).get(
        "/api/v1/readiness",
        headers={"Authorization": "Bearer readiness-admin-secret"},
    )
    assert response.status_code == 503
    assert response.json()["database"] == "unavailable"
    assert response.json()["device_auth"] == "not_checked"



@pytest.mark.parametrize("messages", [
    [],
    [{"role": "tool", "content": "non ammesso"}],
    [{"role": "user", "content": ""}],
    [{"role": "user", "content": "x" * 32_001}],
    [{"role": "user", "content": "messaggio"}] * 61,
])
def test_stream_rejects_invalid_conversation_contract(auth_environment, messages):
    _, token_data = auth_environment
    client = TestClient(app, headers={"Authorization": "Bearer " + token_data["access_token"]})
    response = client.post("/api/v1/chat/stream", json={"messages": messages})
    assert response.status_code == 422


@pytest.mark.parametrize("edge_flag", ["", "false", "0", "yes", "enabled"])
def test_pairing_gate_rejects_unconfirmed_values_and_spoofed_forwarding_headers(
    auth_environment, monkeypatch, edge_flag
):
    import app.main as main_module

    monkeypatch.setenv("SUPERIA_PAIRING_EDGE_RATE_LIMIT_CONFIRMED", edge_flag)

    def token_must_not_be_issued(*args, **kwargs):
        raise AssertionError("Il pairing non deve emettere token senza protezione edge confermata.")

    monkeypatch.setattr(main_module, "issue_device_token", token_must_not_be_issued)
    response = TestClient(app).post(
        "/api/v1/device/pair",
        json={
            "pairing_code": "pairing-secret-code-123456",
            "device_name": "Unprotected",
        },
        headers={
            "X-Forwarded-For": "203.0.113.77",
            "X-Real-IP": "203.0.113.77",
            "Forwarded": "for=203.0.113.77",
        },
    )

    assert response.status_code == 503
    assert "protezione anti-abuso non confermata" in response.json()["detail"]
    assert "pairing-secret-code-123456" not in response.text


def test_interrupted_stream_can_retry_same_request_id_and_then_replay(auth_environment):
    class InterruptedProvider:
        def __init__(self):
            self.stream_calls = 0

        async def stream_chat(self, messages, model=None):
            self.stream_calls += 1
            yield {"event": "delta", "text": "Parte parziale", "provider": "fake", "model": "fake-local"}
            raise RuntimeError("connessione provider interrotta")

        async def list_models(self):
            return ["fake-local"]

    _, token_data = auth_environment
    request_id = "f02d78f5-c40e-4d55-9f2d-cb8f82c2d6d1"
    payload = {
        "request_id": request_id,
        "messages": [{"role": "user", "content": "Verifica retry dopo interruzione"}],
    }
    client = TestClient(app, headers={"Authorization": "Bearer " + token_data["access_token"]})
    interrupted = InterruptedProvider()
    app.dependency_overrides[get_provider] = lambda: interrupted
    try:
        first = client.post("/api/v1/chat/stream", json=payload)
        assert first.status_code == 200
        assert '"text":"Parte parziale"' in first.text
        assert "event: error" in first.text
        assert interrupted.stream_calls == 1

        recovered = FakeProvider()
        app.dependency_overrides[get_provider] = lambda: recovered
        second = client.post("/api/v1/chat/stream", json=payload)
        assert second.status_code == 200
        assert "event: done" in second.text
        assert '"text":"Risposta "' in second.text
        assert recovered.stream_calls == 1

        replay = client.post("/api/v1/chat/stream", json=payload)
        assert replay.status_code == 200
        assert "event: done" in replay.text
        assert "Risposta in streaming" in replay.text
        assert recovered.stream_calls == 1
    finally:
        app.dependency_overrides[get_provider] = lambda: FakeProvider()




def test_cancelled_chat_stream_releases_lease_and_closes_provider(auth_environment, monkeypatch):
    import asyncio
    import sqlite3
    import app.main as api_module
    from app.schemas import ChatRequest

    database, token_data = auth_environment
    request_id = "5a8b1f8d-4c0d-4d7b-8a11-5f9d1c8b7e20"
    monkeypatch.setattr(api_module, "_auth_database_path", lambda: database)

    class BlockingProvider:
        def __init__(self):
            self.waiting = asyncio.Event()
            self.closed = asyncio.Event()

        async def stream_chat(self, messages, model=None):
            try:
                yield {"event": "delta", "text": "Parziale", "provider": "fake", "model": "fake-local"}
                self.waiting.set()
                await asyncio.Event().wait()
            finally:
                self.closed.set()

    async def scenario():
        provider = BlockingProvider()
        request = ChatRequest(
            request_id=request_id,
            messages=[{"role": "user", "content": "Interrompi lo stream"}],
        )
        response = await api_module.chat_stream(
            request,
            device_id=token_data["device_id"],
            provider=provider,
        )
        iterator = response.body_iterator
        first = await iterator.__anext__()
        assert "event: delta" in first
        next_event = asyncio.create_task(iterator.__anext__())
        await asyncio.wait_for(provider.waiting.wait(), timeout=1)
        next_event.cancel()
        with pytest.raises(asyncio.CancelledError):
            await next_event
        assert provider.closed.is_set()

    asyncio.run(scenario())

    with sqlite3.connect(database) as connection:
        row = connection.execute(
            "SELECT status, lease_token FROM chat_requests WHERE request_id = ?",
            (request_id,),
        ).fetchone()
    assert row is not None
    assert row[0] == "failed"
    assert row[1]

    # The same immutable request ID must be immediately retryable after cancellation.
    from app.chat_requests import claim_chat_request, request_payload_hash
    messages = [{"role": "user", "content": "Interrompi lo stream"}]
    retry = claim_chat_request(
        database,
        token_data["device_id"],
        request_id,
        request_payload_hash(messages, None),
        os.environ["SUPERIA_CHAT_IDEMPOTENCY_KEY"],
    )
    assert retry["state"] == "claimed"
    assert str(retry["lease_token"]) != row[1]


def test_admin_readiness_stays_degraded_without_chat_idempotency_key(tmp_path, monkeypatch):
    database = str(tmp_path / "readiness-no-idempotency.sqlite3")
    issue_device_token(database, "readiness-device")
    monkeypatch.setenv("SUPERIA_ENVIRONMENT", "development")
    monkeypatch.setenv("SUPERIA_AUTH_DB", database)
    monkeypatch.setenv("SUPERIA_ROUTER_STATE_DB", str(tmp_path / "router-state-no-idempotency.sqlite3"))
    monkeypatch.setenv("SUPERIA_ADMIN_TOKEN", "readiness-admin-secret")
    monkeypatch.delenv("SUPERIA_CHAT_IDEMPOTENCY_KEY", raising=False)
    monkeypatch.setenv("SUPERIA_FREE_ONLY", "true")
    monkeypatch.setenv("SUPERIA_PROVIDER_CLOUDFLARE_APPROVED_FREE", "true")
    monkeypatch.setenv("SUPERIA_PROVIDER_CLOUDFLARE_NO_PAYMENT_METHOD", "true")
    monkeypatch.setenv("SUPERIA_PROVIDER_CLOUDFLARE_HARD_STOP", "true")
    monkeypatch.setenv("SUPERIA_PROVIDER_CLOUDFLARE_NO_FIAT_BILLING", "true")
    monkeypatch.setenv("SUPERIA_PROVIDER_CLOUDFLARE_DATA_POLICY_APPROVED", "true")
    monkeypatch.setenv("SUPERIA_PROVIDER_CLOUDFLARE_API_KEY", "test-provider-key")
    monkeypatch.setenv("SUPERIA_PROVIDER_CLOUDFLARE_ACCOUNT_ID", "test-account")
    monkeypatch.setenv("SUPERIA_PROVIDER_CLOUDFLARE_MODEL", "@cf/zai-org/glm-4.7-flash")
    monkeypatch.setenv("SUPERIA_PROVIDER_CLOUDFLARE_FREE_MODEL_IDS", "@cf/zai-org/glm-4.7-flash")
    monkeypatch.delenv("SUPERIA_DATABASE_URL", raising=False)
    get_provider.cache_clear()
    try:
        response = TestClient(app).get(
            "/api/v1/readiness",
            headers={"Authorization": "Bearer readiness-admin-secret"},
        )
    finally:
        get_provider.cache_clear()

    assert response.status_code == 503
    assert response.json()["chat_idempotency"] == "not_configured"
    assert response.json()["provider_configuration"] == "configured_not_probed"
    assert response.json()["upstream_provider_probe"] == "not_confirmed"
    assert response.json()["status"] == "degraded"


def test_admin_readiness_is_ready_only_with_configured_free_provider(tmp_path, monkeypatch):
    database = str(tmp_path / "readiness-provider.sqlite3")
    issue_device_token(database, "readiness-device")
    monkeypatch.setenv("SUPERIA_ENVIRONMENT", "development")
    monkeypatch.setenv("SUPERIA_AUTH_DB", database)
    monkeypatch.setenv("SUPERIA_ROUTER_STATE_DB", str(tmp_path / "router-state-provider.sqlite3"))
    monkeypatch.setenv("SUPERIA_ADMIN_TOKEN", "readiness-admin-secret")
    monkeypatch.setenv("SUPERIA_CHAT_IDEMPOTENCY_KEY", "readiness-idempotency-secret-32chars")
    monkeypatch.setenv("SUPERIA_FREE_ONLY", "true")
    monkeypatch.setenv("SUPERIA_PROVIDER_CLOUDFLARE_APPROVED_FREE", "true")
    monkeypatch.setenv("SUPERIA_PROVIDER_CLOUDFLARE_NO_PAYMENT_METHOD", "true")
    monkeypatch.setenv("SUPERIA_PROVIDER_CLOUDFLARE_HARD_STOP", "true")
    monkeypatch.setenv("SUPERIA_PROVIDER_CLOUDFLARE_NO_FIAT_BILLING", "true")
    monkeypatch.setenv("SUPERIA_PROVIDER_CLOUDFLARE_DATA_POLICY_APPROVED", "true")
    monkeypatch.setenv("SUPERIA_PROVIDER_CLOUDFLARE_API_KEY", "test-provider-key")
    monkeypatch.setenv("SUPERIA_PROVIDER_CLOUDFLARE_ACCOUNT_ID", "test-account")
    monkeypatch.setenv("SUPERIA_PROVIDER_CLOUDFLARE_MODEL", "@cf/zai-org/glm-4.7-flash")
    monkeypatch.setenv("SUPERIA_PROVIDER_CLOUDFLARE_FREE_MODEL_IDS", "@cf/zai-org/glm-4.7-flash")
    monkeypatch.delenv("SUPERIA_DATABASE_URL", raising=False)
    get_provider.cache_clear()
    try:
        response = TestClient(app).get(
            "/api/v1/readiness",
            headers={"Authorization": "Bearer readiness-admin-secret"},
        )
    finally:
        get_provider.cache_clear()

    # A configured provider is not proof of working upstream credentials or quota.
    # Readiness must remain closed until an explicit, successful admin probe is attested.
    assert response.status_code == 503
    assert response.json() == {
        "status": "degraded",
        "process": "ok",
        "database": "ok",
        "device_auth": "ok",
        "chat_idempotency": "ok",
        "shared_stores": "ok",
        "provider_configuration": "configured_not_probed",
        "upstream_provider_probe": "not_confirmed",
    }
    assert "test-provider-key" not in response.text
    assert "test-account" not in response.text



def test_sse_heartbeat_refreshes_request_lease(auth_environment, monkeypatch):
    import asyncio
    import app.main as api_module
    from app.schemas import ChatRequest

    database, token_data = auth_environment
    request_id = "7f5a1b9c-2d31-4c7e-8a90-123456789abc"
    monkeypatch.setattr(api_module, "_auth_database_path", lambda: database)
    monkeypatch.setattr(api_module, "SSE_HEARTBEAT_SECONDS", 0.01)
    original_refresh = api_module.refresh_chat_request_lease
    refresh_calls = []

    def tracked_refresh(database_url, device_id, current_request_id, lease_token):
        refresh_calls.append((device_id, current_request_id, lease_token))
        return original_refresh(database_url, device_id, current_request_id, lease_token)

    monkeypatch.setattr(api_module, "refresh_chat_request_lease", tracked_refresh)

    class SlowProvider:
        async def stream_chat(self, messages, model=None):
            await asyncio.sleep(0.04)
            yield {"event": "delta", "text": "Risposta lenta", "provider": "fake", "model": "fake-local"}
            yield {"event": "done", "provider": "fake", "model": "fake-local"}

    async def scenario():
        request = ChatRequest(
            request_id=request_id,
            messages=[{"role": "user", "content": "Verifica heartbeat"}],
        )
        response = await api_module.chat_stream(
            request,
            device_id=token_data["device_id"],
            provider=SlowProvider(),
        )
        return [chunk async for chunk in response.body_iterator]

    chunks = asyncio.run(scenario())
    assert any(": keep-alive" in chunk for chunk in chunks)
    assert any("event: delta" in chunk for chunk in chunks)
    assert any("event: done" in chunk for chunk in chunks)
    assert len(refresh_calls) >= 2
    assert all(call[1] == request_id for call in refresh_calls)



def test_stream_cancellation_releases_lease_and_cancels_provider(auth_environment):
    import asyncio
    import app.main as api_module
    from app.chat_requests import claim_chat_request, request_payload_hash
    from app.schemas import ChatRequest

    database, token_data = auth_environment
    request_id = "4f0e2d3c-6b7a-4891-9c2d-3e4f5a6b7c8d"
    messages = [{"role": "user", "content": "Interrompi lo stream"}]
    provider_started = asyncio.Event()
    provider_cancelled = asyncio.Event()

    class WaitingProvider:
        async def stream_chat(self, messages, model=None):
            try:
                provider_started.set()
                await asyncio.Event().wait()
                yield {"event": "delta", "text": "non deve arrivare"}
            finally:
                provider_cancelled.set()

    async def scenario():
        request = ChatRequest(request_id=request_id, messages=messages)
        response = await api_module.chat_stream(
            request,
            device_id=token_data["device_id"],
            provider=WaitingProvider(),
        )

        async def consume():
            async for _chunk in response.body_iterator:
                pass

        consumer = asyncio.create_task(consume())
        await asyncio.wait_for(provider_started.wait(), timeout=1)
        consumer.cancel()
        with pytest.raises(asyncio.CancelledError):
            await consumer
        assert provider_cancelled.is_set()

    asyncio.run(scenario())

    retry = claim_chat_request(
        database,
        token_data["device_id"],
        request_id,
        request_payload_hash(messages, None),
        os.environ["SUPERIA_CHAT_IDEMPOTENCY_KEY"],
    )
    assert retry["state"] == "claimed"


def test_admin_readiness_is_degraded_when_all_configured_providers_are_disabled(tmp_path, monkeypatch):
    import app.main as api_module

    database = str(tmp_path / "readiness-disabled.sqlite3")
    issue_device_token(database, "readiness-disabled-device")
    monkeypatch.setenv("SUPERIA_ENVIRONMENT", "development")
    monkeypatch.setenv("SUPERIA_AUTH_DB", database)
    monkeypatch.setenv("SUPERIA_ROUTER_STATE_DB", str(tmp_path / "router-state-disabled.sqlite3"))
    monkeypatch.setenv("SUPERIA_ADMIN_TOKEN", "readiness-admin-secret")
    monkeypatch.setenv("SUPERIA_FREE_ONLY", "true")
    monkeypatch.setenv("SUPERIA_PROVIDER_CLOUDFLARE_APPROVED_FREE", "true")
    monkeypatch.setenv("SUPERIA_PROVIDER_CLOUDFLARE_NO_PAYMENT_METHOD", "true")
    monkeypatch.setenv("SUPERIA_PROVIDER_CLOUDFLARE_HARD_STOP", "true")
    monkeypatch.setenv("SUPERIA_PROVIDER_CLOUDFLARE_NO_FIAT_BILLING", "true")
    monkeypatch.setenv("SUPERIA_PROVIDER_CLOUDFLARE_DATA_POLICY_APPROVED", "true")
    monkeypatch.setenv("SUPERIA_PROVIDER_CLOUDFLARE_API_KEY", "test-provider-key")
    monkeypatch.setenv("SUPERIA_PROVIDER_CLOUDFLARE_ACCOUNT_ID", "test-account")
    monkeypatch.setenv("SUPERIA_PROVIDER_CLOUDFLARE_MODEL", "@cf/zai-org/glm-4.7-flash")
    monkeypatch.setenv("SUPERIA_PROVIDER_CLOUDFLARE_FREE_MODEL_IDS", "@cf/zai-org/glm-4.7-flash")
    monkeypatch.delenv("SUPERIA_DATABASE_URL", raising=False)
    get_provider.cache_clear()
    try:
        get_provider()._disable("cloudflare")
        response = TestClient(app).get(
            "/api/v1/readiness",
            headers={"Authorization": "Bearer readiness-admin-secret"},
        )
    finally:
        get_provider.cache_clear()

    assert response.status_code == 503
    assert response.json() == {
        "status": "degraded",
        "process": "ok",
        "database": "ok",
        "device_auth": "ok",
        "chat_idempotency": "not_configured",
        "shared_stores": "ok",
        "provider_configuration": "configured_but_unavailable",
        "upstream_provider_probe": "not_confirmed",
    }


def test_admin_readiness_is_degraded_when_no_free_provider_is_configured(tmp_path, monkeypatch):
    database = str(tmp_path / "readiness-no-provider.sqlite3")
    issue_device_token(database, "readiness-no-provider-device")
    monkeypatch.setenv("SUPERIA_ENVIRONMENT", "development")
    monkeypatch.setenv("SUPERIA_AUTH_DB", database)
    monkeypatch.setenv("SUPERIA_ROUTER_STATE_DB", str(tmp_path / "router-state-no-provider.sqlite3"))
    monkeypatch.setenv("SUPERIA_ADMIN_TOKEN", "readiness-admin-secret")
    monkeypatch.setenv("SUPERIA_FREE_ONLY", "false")
    monkeypatch.delenv("SUPERIA_DATABASE_URL", raising=False)
    get_provider.cache_clear()
    try:
        response = TestClient(app).get(
            "/api/v1/readiness",
            headers={"Authorization": "Bearer readiness-admin-secret"},
        )
    finally:
        get_provider.cache_clear()

    assert response.status_code == 503
    assert response.json() == {
        "status": "degraded",
        "process": "ok",
        "database": "ok",
        "device_auth": "ok",
        "chat_idempotency": "not_configured",
        "shared_stores": "ok",
        "provider_configuration": "none_configured",
        "upstream_provider_probe": "not_confirmed",
    }


def test_stream_rejects_provider_response_over_128_kib_and_releases_request(auth_environment, monkeypatch):
    import app.main as api_module
    from app.chat_requests import claim_chat_request, request_payload_hash

    database, token_data = auth_environment
    request_id = "5a9c1b2d-3e4f-4a6b-8c0d-1e2f3a4b5c6d"
    messages = [{"role": "user", "content": "Risposta troppo lunga"}]

    class OversizedProvider:
        async def stream_chat(self, messages, model=None):
            yield {"event": "delta", "text": "x" * (api_module.MAX_CHAT_RESPONSE_BYTES + 1)}
            yield {"event": "done", "provider": "fake", "model": "fake-local"}

    original_provider_override = app.dependency_overrides[api_module.get_provider]
    app.dependency_overrides[api_module.get_provider] = lambda: OversizedProvider()
    try:
        response = TestClient(app).post(
            "/api/v1/chat/stream",
            headers={"Authorization": "Bearer " + token_data["access_token"]},
            json={"request_id": request_id, "messages": messages},
        )
    finally:
        app.dependency_overrides[api_module.get_provider] = original_provider_override
    assert response.status_code == 200
    assert "event: error" in response.text
    assert "event: delta" not in response.text
    assert '"error_type": "ValueError"' in response.text

    retry = claim_chat_request(
        database,
        token_data["device_id"],
        request_id,
        request_payload_hash(messages, None),
        os.environ["SUPERIA_CHAT_IDEMPOTENCY_KEY"],
    )
    assert retry["state"] == "claimed"


def test_stream_accepts_response_at_exact_128_kib_limit(auth_environment):
    import app.main as api_module

    _database, token_data = auth_environment
    expected = "x" * api_module.MAX_CHAT_RESPONSE_BYTES

    class BoundaryProvider:
        async def stream_chat(self, messages, model=None):
            yield {"event": "delta", "text": expected, "provider": "fake", "model": "fake-local"}
            yield {"event": "done", "provider": "fake", "model": "fake-local"}

    original_provider_override = app.dependency_overrides[api_module.get_provider]
    app.dependency_overrides[api_module.get_provider] = lambda: BoundaryProvider()
    try:
        response = TestClient(app).post(
            "/api/v1/chat/stream",
            headers={"Authorization": "Bearer " + token_data["access_token"]},
            json={"messages": [{"role": "user", "content": "Limite esatto"}]},
        )
    finally:
        app.dependency_overrides[api_module.get_provider] = original_provider_override

    assert response.status_code == 200
    assert "event: delta" in response.text
    assert "event: done" in response.text
    assert "event: error" not in response.text


def test_stream_counts_utf8_bytes_not_python_characters(auth_environment):
    import app.main as api_module

    _database, token_data = auth_environment
    oversized_utf8_text = "€" * (api_module.MAX_CHAT_RESPONSE_BYTES // 3 + 1)
    assert len(oversized_utf8_text) < api_module.MAX_CHAT_RESPONSE_BYTES
    assert len(oversized_utf8_text.encode("utf-8")) > api_module.MAX_CHAT_RESPONSE_BYTES

    class Utf8OversizedProvider:
        async def stream_chat(self, messages, model=None):
            yield {"event": "delta", "text": oversized_utf8_text, "provider": "fake", "model": "fake-local"}
            yield {"event": "done", "provider": "fake", "model": "fake-local"}

    original_provider_override = app.dependency_overrides[api_module.get_provider]
    app.dependency_overrides[api_module.get_provider] = lambda: Utf8OversizedProvider()
    try:
        response = TestClient(app).post(
            "/api/v1/chat/stream",
            headers={"Authorization": "Bearer " + token_data["access_token"]},
            json={"messages": [{"role": "user", "content": "Limite UTF-8"}]},
        )
    finally:
        app.dependency_overrides[api_module.get_provider] = original_provider_override

    assert response.status_code == 200
    assert "event: error" in response.text
    assert "event: delta" not in response.text
    assert '"error_type": "ValueError"' in response.text


def test_admin_provider_probe_sends_one_explicit_request(auth_environment):
    _, token_data = auth_environment
    fake = FakeProvider()
    app.dependency_overrides[get_provider] = lambda: fake
    try:
        client = TestClient(app, headers={"Authorization": "Bearer admin-secret-token-123456"})
        response = client.post("/api/v1/admin/provider-probe")
        assert response.status_code == 200
        assert response.json()["probe"] == "passed"
        assert response.json()["status"] == "responding"
        assert fake.chat_calls == 1
        assert fake.stream_calls == 0
    finally:
        app.dependency_overrides[get_provider] = lambda: FakeProvider()


def test_admin_provider_probe_requires_admin_token(auth_environment):
    response = TestClient(app).post("/api/v1/admin/provider-probe")
    assert response.status_code == 401


def test_admin_provider_probe_sanitizes_upstream_failure(auth_environment):
    class FailingProvider(FakeProvider):
        async def chat(self, messages, model=None):
            self.chat_calls += 1
            raise RuntimeError("sensitive-upstream-detail-and-api-key")

    fake = FailingProvider()
    app.dependency_overrides[get_provider] = lambda: fake
    try:
        client = TestClient(app, headers={"Authorization": "Bearer admin-secret-token-123456"})
        response = client.post("/api/v1/admin/provider-probe")
        assert response.status_code == 503
        assert response.json() == {
            "status": "unavailable",
            "probe": "failed",
            "detail": "La prova del provider non è riuscita.",
        }
        assert "sensitive-upstream-detail-and-api-key" not in response.text
        assert fake.chat_calls == 1
    finally:
        app.dependency_overrides[get_provider] = lambda: FakeProvider()


def test_readiness_does_not_confuse_local_provider_state_with_upstream_probe(auth_environment, monkeypatch):
    auth_environment
    monkeypatch.setenv("SUPERIA_ADMIN_TOKEN", "admin-secret-token-123456")
    monkeypatch.delenv("SUPERIA_UPSTREAM_PROVIDER_PROBE_CONFIRMED", raising=False)
    monkeypatch.setenv("SUPERIA_ENVIRONMENT", "development")
    monkeypatch.setenv("SUPERIA_ROUTER_STATE_DB", str(__import__("pathlib").Path(auth_environment[0]).with_name("readiness-router.sqlite3")))
    monkeypatch.setenv("SUPERIA_FREE_ONLY", "true")
    monkeypatch.setenv("SUPERIA_PROVIDER_CLOUDFLARE_APPROVED_FREE", "true")
    monkeypatch.setenv("SUPERIA_PROVIDER_CLOUDFLARE_NO_PAYMENT_METHOD", "true")
    monkeypatch.setenv("SUPERIA_PROVIDER_CLOUDFLARE_HARD_STOP", "true")
    monkeypatch.setenv("SUPERIA_PROVIDER_CLOUDFLARE_NO_FIAT_BILLING", "true")
    monkeypatch.setenv("SUPERIA_PROVIDER_CLOUDFLARE_DATA_POLICY_APPROVED", "true")
    monkeypatch.setenv("SUPERIA_PROVIDER_CLOUDFLARE_API_KEY", "test-key-not-returned")
    monkeypatch.setenv("SUPERIA_PROVIDER_CLOUDFLARE_ACCOUNT_ID", "test-account")
    monkeypatch.setenv("SUPERIA_PROVIDER_CLOUDFLARE_MODEL", "@cf/zai-org/glm-4.7-flash")
    monkeypatch.setenv("SUPERIA_PROVIDER_CLOUDFLARE_FREE_MODEL_IDS", "@cf/zai-org/glm-4.7-flash")
    get_provider.cache_clear()
    try:
        client = TestClient(app, headers={"Authorization": "Bearer admin-secret-token-123456"})
        response = client.get("/api/v1/readiness")
        assert response.status_code == 503
        assert response.json()["provider_configuration"] == "configured_not_probed"
        assert response.json()["upstream_provider_probe"] == "not_confirmed"
    finally:
        get_provider.cache_clear()



def test_chat_stream_rate_limits_each_authenticated_device(auth_environment, monkeypatch):
    import app.main as api_module

    _, token_data = auth_environment
    fake = FakeProvider()
    app.dependency_overrides[get_provider] = lambda: fake
    monkeypatch.setattr(api_module, "CHAT_RATE_LIMIT_PER_MINUTE", 2)
    client = TestClient(app, headers={"Authorization": "Bearer " + token_data["access_token"]})
    payload = {"messages": [{"role": "user", "content": "Richiesta limitata"}]}

    first = client.post("/api/v1/chat/stream", json=payload)
    second = client.post("/api/v1/chat/stream", json=payload)
    third = client.post("/api/v1/chat/stream", json=payload)

    assert first.status_code == 200
    assert second.status_code == 200
    assert third.status_code == 429
    assert int(third.headers["Retry-After"]) >= 1
    assert fake.stream_calls == 2


def test_chat_stream_fails_closed_when_rate_limit_storage_is_unavailable(auth_environment, monkeypatch):
    import app.main as api_module

    _, token_data = auth_environment

    def unavailable(*args, **kwargs):
        raise RuntimeError("private database failure")

    monkeypatch.setattr(api_module, "consume_rate_limit", unavailable)
    client = TestClient(app, headers={"Authorization": "Bearer " + token_data["access_token"]})
    response = client.post(
        "/api/v1/chat/stream",
        json={"messages": [{"role": "user", "content": "Non bypassare il limite"}]},
    )

    assert response.status_code == 503
    assert "Protezione anti-abuso" in response.json()["detail"]
    assert "private database failure" not in response.text


def test_rate_limit_retention_prunes_only_inactive_scopes(tmp_path):
    from app.rate_limits import (
        consume_rate_limit,
        initialize_rate_limit_store,
        prune_rate_limit_store,
    )

    database = str(tmp_path / "rate-limit-retention.sqlite3")
    initialize_rate_limit_store(database)
    consume_rate_limit(database, "active-device", limit=30, window_seconds=60, now=200_000)
    consume_rate_limit(database, "inactive-device", limit=30, window_seconds=60, now=100_000)

    removed = prune_rate_limit_store(database, older_than_seconds=24 * 60 * 60, now=200_000)

    assert removed == 1
    with connect_database(database) as connection:
        rows = connection.execute(
            "SELECT scope_key FROM rate_limit_counters ORDER BY scope_key"
        ).fetchall()
    assert [row["scope_key"] for row in rows] == ["active-device"]


def test_database_rate_limit_resets_on_next_fixed_window(tmp_path):
    from app.rate_limits import consume_rate_limit, initialize_rate_limit_store

    database = str(tmp_path / "rate-limit.sqlite3")
    initialize_rate_limit_store(database)
    first = consume_rate_limit(database, "chat-device:test", limit=1, window_seconds=60, now=120)
    second = consume_rate_limit(database, "chat-device:test", limit=1, window_seconds=60, now=121)
    next_window = consume_rate_limit(database, "chat-device:test", limit=1, window_seconds=60, now=180)

    assert first == (True, 60, 1)
    assert second == (False, 59, 2)
    assert next_window == (True, 60, 1)



def test_admin_provider_probe_confirms_real_chat_response_without_exposing_identity(auth_environment):
    _, token_data = auth_environment
    client = TestClient(
        app,
        headers={"Authorization": "Bearer admin-secret-token-123456"},
    )

    response = client.post("/api/v1/admin/provider-probe")

    assert response.status_code == 200
    payload = response.json()
    assert payload["status"] == "responding"
    assert payload["probe"] == "passed"
    assert payload["valid_for_seconds"] == 900
    assert "quota_note" in payload
    assert "fake" not in response.text
    assert "admin-secret-token" not in response.text
    assert "must-never-be-returned" not in response.text


def test_admin_provider_probe_reports_no_free_provider_without_leaking_details(auth_environment):
    from app.providers.free_router import NoFreeProviderAvailable

    class NoFreeProvider:
        async def chat(self, messages, model=None):
            raise NoFreeProviderAvailable("private provider diagnostic")

    app.dependency_overrides[get_provider] = lambda: NoFreeProvider()
    try:
        client = TestClient(
            app,
            headers={"Authorization": "Bearer admin-secret-token-123456"},
        )
        response = client.post("/api/v1/admin/provider-probe")

        assert response.status_code == 503
        assert response.json() == {
            "status": "unavailable",
            "probe": "failed",
            "detail": "Nessun provider gratuito disponibile per la prova.",
        }
        assert "private provider diagnostic" not in response.text
    finally:
        app.dependency_overrides[get_provider] = lambda: FakeProvider()


def test_failed_admin_provider_probe_invalidates_previous_success(auth_environment):
    from app.provider_probe_state import (
        has_fresh_provider_probe,
        initialize_provider_probe_store,
        record_provider_probe,
    )

    database, _ = auth_environment
    initialize_provider_probe_store(database)
    record_provider_probe(
        database, "fake", "fake-local",
        hashlib.sha256(b"fake:fake-local:test").hexdigest(),
    )

    class FailingProvider(FakeProvider):
        async def chat(self, messages, model=None):
            self.chat_calls += 1
            raise RuntimeError("upstream unavailable")

    app.dependency_overrides[get_provider] = lambda: FailingProvider()
    try:
        client = TestClient(
            app,
            headers={"Authorization": "Bearer admin-secret-token-123456"},
        )
        response = client.post("/api/v1/admin/provider-probe")
        assert response.status_code == 503
        assert not has_fresh_provider_probe(
            database,
            "fake",
            "fake-local",
            hashlib.sha256(b"fake:fake-local:test").hexdigest(),
        )
    finally:
        app.dependency_overrides[get_provider] = lambda: FakeProvider()


@pytest.mark.parametrize("vercel_env", ["preview", "production"])
def test_vercel_runtime_cannot_be_downgraded_to_development_for_sqlite(
    monkeypatch, tmp_path, vercel_env
):
    from fastapi import HTTPException
    from app.main import _auth_database_path

    monkeypatch.setenv("VERCEL", "1")
    monkeypatch.setenv("VERCEL_ENV", vercel_env)
    monkeypatch.setenv("SUPERIA_ENVIRONMENT", "development")
    monkeypatch.setenv(
        "SUPERIA_DATABASE_URL", str(tmp_path / f"{vercel_env}-must-not-use.sqlite3")
    )
    monkeypatch.setenv("SUPERIA_AUTH_DB", str(tmp_path / "fallback.sqlite3"))

    with pytest.raises(HTTPException) as error:
        _auth_database_path()

    assert error.value.status_code == 503
    assert "PostgreSQL" in error.value.detail


@pytest.mark.parametrize("vercel_env", ["preview", "production"])
def test_vercel_runtime_accepts_shared_postgres_even_if_custom_environment_says_dev(
    monkeypatch, vercel_env
):
    from app.main import _auth_database_path

    database_url = "postgresql://user:pass@db.example/superia"
    monkeypatch.setenv("VERCEL", "1")
    monkeypatch.setenv("VERCEL_ENV", vercel_env)
    monkeypatch.setenv("SUPERIA_ENVIRONMENT", "development")
    monkeypatch.setenv("SUPERIA_DATABASE_URL", database_url)

    assert _auth_database_path() == database_url


def test_admin_readiness_provisions_device_auth_schema(auth_environment, monkeypatch):
    import app.main as api_module

    database, _ = auth_environment
    calls = []
    original = api_module.initialize_auth_store

    def tracked(database_url):
        calls.append(database_url)
        return original(database_url)

    monkeypatch.setattr(api_module, "initialize_auth_store", tracked)
    client = TestClient(
        app,
        headers={"Authorization": "Bearer admin-secret-token-123456"},
    )
    response = client.get("/api/v1/readiness")

    # The fake provider has not been probed, so readiness remains degraded.
    assert response.status_code == 503
    assert calls == [database]
    assert response.json()["device_auth"] == "ok"


def test_research_search_requires_device_token():
    response = TestClient(app).post(
        "/api/v1/research/search",
        json={"query": "notizie tecnologia"},
    )
    assert response.status_code == 401


def test_research_search_is_disabled_without_explicit_free_plan_gates(auth_environment):
    from app.research import TavilyResearchClient

    _, token_data = auth_environment
    app.dependency_overrides[get_research_client] = lambda: TavilyResearchClient(environ={})
    try:
        client = TestClient(app, headers={"Authorization": "Bearer " + token_data["access_token"]})
        response = client.post(
            "/api/v1/research/search",
            json={"query": "notizie tecnologia"},
        )
        assert response.status_code == 503
        assert "non configurata" in response.json()["detail"]
    finally:
        app.dependency_overrides.pop(get_research_client, None)


def test_research_search_uses_authenticated_device_and_returns_sources(auth_environment):
    class FakeResearch:
        enabled = True

        async def search(self, query, *, max_results=5, topic="general", time_range=None):
            return {
                "provider": "tavily",
                "query": query,
                "results": [{
                    "title": "Fonte di prova",
                    "url": "https://example.org/source",
                    "content": "Estratto verificato",
                    "score": 0.9,
                }],
            }

    _, token_data = auth_environment
    app.dependency_overrides[get_research_client] = lambda: FakeResearch()
    try:
        client = TestClient(app, headers={"Authorization": "Bearer " + token_data["access_token"]})
        response = client.post(
            "/api/v1/research/search",
            json={"query": "notizie tecnologia", "topic": "news"},
        )
        assert response.status_code == 200
        assert response.json()["provider"] == "tavily"
        assert response.json()["results"][0]["url"] == "https://example.org/source"
    finally:
        app.dependency_overrides.pop(get_research_client, None)


def test_research_search_stops_when_monthly_free_budget_is_exhausted(auth_environment):
    from app.research import exhaust_tavily_budget

    database, token_data = auth_environment
    exhaust_tavily_budget(database)
    class FakeResearch:
        enabled = True

        async def search(self, *args, **kwargs):
            raise AssertionError("Provider must not be contacted after local quota exhaustion")

    app.dependency_overrides[get_research_client] = lambda: FakeResearch()
    try:
        client = TestClient(app, headers={"Authorization": "Bearer " + token_data["access_token"]})
        response = client.post(
            "/api/v1/research/search",
            json={"query": "notizie tecnologia"},
        )
        assert response.status_code == 429
        assert "Quota mensile gratuita" in response.json()["detail"]
    finally:
        app.dependency_overrides.pop(get_research_client, None)



def test_research_provider_quota_error_locks_the_month(auth_environment):
    from app.research import ResearchQuotaExhausted

    _, token_data = auth_environment

    class QuotaResearch:
        enabled = True
        calls = 0

        async def search(self, *args, **kwargs):
            self.calls += 1
            raise ResearchQuotaExhausted("quota")

    fake = QuotaResearch()
    app.dependency_overrides[get_research_client] = lambda: fake
    try:
        client = TestClient(app, headers={"Authorization": "Bearer " + token_data["access_token"]})
        first = client.post("/api/v1/research/search", json={"query": "notizie tecnologia"})
        second = client.post("/api/v1/research/search", json={"query": "notizie tecnologia"})
        assert first.status_code == 429
        assert second.status_code == 429
        assert fake.calls == 1
    finally:
        app.dependency_overrides.pop(get_research_client, None)


def test_research_read_requires_device_token():
    response = TestClient(app).post(
        "/api/v1/research/read",
        json={"url": "https://example.org/article"},
    )
    assert response.status_code == 401


def test_research_read_returns_text_for_authenticated_device(auth_environment):
    class FakeReader:
        enabled = True

        async def read(self, url):
            return {
                "provider": "jina-reader",
                "url": url,
                "content": "Testo estratto dalla pagina",
            }

    _, token_data = auth_environment
    app.dependency_overrides[get_jina_reader_client] = lambda: FakeReader()
    try:
        client = TestClient(app, headers={"Authorization": "Bearer " + token_data["access_token"]})
        response = client.post(
            "/api/v1/research/read",
            json={"url": "https://example.org/article"},
        )
        assert response.status_code == 200
        assert response.json()["provider"] == "jina-reader"
        assert "Testo estratto" in response.json()["content"]
    finally:
        app.dependency_overrides.pop(get_jina_reader_client, None)


def test_research_read_rate_limit_is_shared_across_devices(auth_environment):
    from app.rate_limits import consume_rate_limit

    database, token_data = auth_environment
    for _ in range(15):
        allowed, _, _ = consume_rate_limit(
            database,
            "research-read-global",
            limit=15,
            window_seconds=60,
        )
        assert allowed
    class FakeReader:
        enabled = True

        async def read(self, url):
            raise AssertionError("Reader must not be called after global limit")

    app.dependency_overrides[get_jina_reader_client] = lambda: FakeReader()
    try:
        client = TestClient(app, headers={"Authorization": "Bearer " + token_data["access_token"]})
        response = client.post(
            "/api/v1/research/read",
            json={"url": "https://example.org/article"},
        )
        assert response.status_code == 429
    finally:
        app.dependency_overrides.pop(get_jina_reader_client, None)


def test_research_read_is_disabled_without_manual_approval(auth_environment, monkeypatch):
    from app.main import get_jina_reader_client

    for name in (
        "SUPERIA_JINA_READER_APPROVED_FREE",
        "SUPERIA_JINA_READER_NO_API_KEY",
        "SUPERIA_JINA_READER_TERMS_APPROVED",
    ):
        monkeypatch.delenv(name, raising=False)
    _, token_data = auth_environment
    client = TestClient(app, headers={"Authorization": "Bearer " + token_data["access_token"]})
    response = client.post(
        "/api/v1/research/read",
        json={"url": "https://example.org/article"},
    )
    assert response.status_code == 503
    assert "non configurata" in response.json()["detail"]


def test_scholarly_search_fails_closed_if_quota_stop_cannot_be_persisted(auth_environment, monkeypatch):
    _, token_data = auth_environment
    fake = FakeOpenAlex(fail_with_quota=True)
    app.dependency_overrides[get_openalex_client] = lambda: fake
    def fail_budget_write(database_url):
        raise RuntimeError("database unavailable")
    monkeypatch.setattr("app.main.exhaust_openalex_budget", fail_budget_write)
    try:
        response = TestClient(
            app,
            headers={"Authorization": "Bearer " + token_data["access_token"]},
        ).post(
            "/api/v1/research/scholarly",
            json={"query": "intelligenza artificiale"},
        )
        assert response.status_code == 503
    finally:
        app.dependency_overrides.pop(get_openalex_client, None)


class FakeReferenceSearch:
    def __init__(self, provider):
        self.provider = provider
        self.calls = []

    async def search(self, query, max_results=5):
        self.calls.append((query, max_results))
        return {"provider": self.provider, "results": [{"title": "Risultato prova"}]}


def test_crossref_search_requires_device_token(auth_environment):
    response = TestClient(app).post("/api/v1/research/crossref", json={"query": "metadati scientifici"})
    assert response.status_code == 401


def test_crossref_search_uses_public_keyless_adapter(auth_environment):
    _, token_data = auth_environment
    fake = FakeReferenceSearch("crossref")
    app.dependency_overrides[get_crossref_client] = lambda: fake
    try:
        response = TestClient(app, headers={"Authorization": "Bearer " + token_data["access_token"]}).post(
            "/api/v1/research/crossref", json={"query": "metadati scientifici", "max_results": 3}
        )
        assert response.status_code == 200
        assert response.json()["provider"] == "crossref"
        assert fake.calls == [("metadati scientifici", 3)]
    finally:
        app.dependency_overrides.pop(get_crossref_client, None)


def test_wikipedia_search_requires_device_token(auth_environment):
    response = TestClient(app).post("/api/v1/research/wikipedia", json={"query": "storia italiana"})
    assert response.status_code == 401


def test_wikipedia_search_uses_public_italian_api_adapter(auth_environment):
    _, token_data = auth_environment
    fake = FakeReferenceSearch("wikipedia")
    app.dependency_overrides[get_wikipedia_client] = lambda: fake
    try:
        response = TestClient(app, headers={"Authorization": "Bearer " + token_data["access_token"]}).post(
            "/api/v1/research/wikipedia", json={"query": "storia italiana", "max_results": 2}
        )
        assert response.status_code == 200
        assert response.json()["provider"] == "wikipedia"
        assert fake.calls == [("storia italiana", 2)]
    finally:
        app.dependency_overrides.pop(get_wikipedia_client, None)


def test_arxiv_search_requires_device_token(auth_environment):
    response = TestClient(app).post("/api/v1/research/arxiv", json={"query": "intelligenza artificiale"})
    assert response.status_code == 401


def test_arxiv_search_uses_public_metadata_adapter(auth_environment):
    _, token_data = auth_environment
    fake = FakeReferenceSearch("arxiv")
    app.dependency_overrides[get_arxiv_client] = lambda: fake
    try:
        response = TestClient(app, headers={"Authorization": "Bearer " + token_data["access_token"]}).post(
            "/api/v1/research/arxiv", json={"query": "intelligenza artificiale", "max_results": 4}
        )
        assert response.status_code == 200
        assert response.json()["provider"] == "arxiv"
        assert fake.calls == [("intelligenza artificiale", 4)]
    finally:
        app.dependency_overrides.pop(get_arxiv_client, None)


def test_openrouter_pkce_connect_status_and_disconnect(auth_environment, monkeypatch):
    _, token_data = auth_environment
    monkeypatch.setenv("SUPERIA_PROVIDER_VAULT_KEY", "11" * 32)
    monkeypatch.setenv(
        "SUPERIA_OPENROUTER_CALLBACK_URL",
        "https://api.example.test/api/v1/providers/openrouter/callback",
    )
    client = TestClient(app, headers={
        "Authorization": "Bearer " + token_data["access_token"]
    })
    start = client.post("/api/v1/providers/openrouter/connect")
    assert start.status_code == 200
    assert start.json()["authorization_url"].startswith("https://openrouter.ai/auth?")
    assert start.json()["expires_in"] == 600

    status = client.get("/api/v1/providers/openrouter/status")
    assert status.status_code == 200
    assert status.json()["connected"] is False

    disconnected = client.delete("/api/v1/providers/openrouter/connect")
    assert disconnected.status_code == 200
    assert disconnected.json()["disconnected"] is True


def test_openrouter_status_before_first_connect_is_disconnected(auth_environment, monkeypatch):
    _, token_data = auth_environment
    monkeypatch.setenv("SUPERIA_PROVIDER_VAULT_KEY", "11" * 32)
    client = TestClient(app, headers={
        "Authorization": "Bearer " + token_data["access_token"]
    })

    status = client.get("/api/v1/providers/openrouter/status")

    assert status.status_code == 200
    assert status.json() == {
        "provider": "openrouter",
        "connected": False,
        "free_models_only": True,
    }


def test_openrouter_pkce_start_requires_callback_configuration(auth_environment, monkeypatch):
    _, token_data = auth_environment
    monkeypatch.delenv("SUPERIA_OPENROUTER_CALLBACK_URL", raising=False)
    client = TestClient(app, headers={
        "Authorization": "Bearer " + token_data["access_token"]
    })
    assert client.post("/api/v1/providers/openrouter/connect").status_code == 503


def test_openrouter_pkce_routes_require_device_auth(auth_environment):
    client = TestClient(app)
    assert client.post("/api/v1/providers/openrouter/connect").status_code == 401
    assert client.get("/api/v1/providers/openrouter/status").status_code == 401
    assert client.delete("/api/v1/providers/openrouter/connect").status_code == 401


def test_openrouter_callback_exchanges_code_and_redirects(auth_environment, monkeypatch):
    import app.main as main_module
    _, token_data = auth_environment
    async def fake_exchange(database_url, state, code):
        assert code == "single-use-code"
        assert state == "s" * 43
    monkeypatch.setattr(main_module, "complete_openrouter_authorization", fake_exchange)
    response = TestClient(app).get(
        "/api/v1/providers/openrouter/callback",
        params={"code": "single-use-code", "state": "s" * 43},
        follow_redirects=False,
    )
    assert response.status_code == 303
    assert response.headers["location"] == "superia://oauth/openrouter?status=connected"


def test_openrouter_callback_rejects_failed_exchange(auth_environment, monkeypatch):
    import app.main as main_module
    async def fail_exchange(*args):
        raise main_module.ProviderOAuthError("bad state")
    monkeypatch.setattr(main_module, "complete_openrouter_authorization", fail_exchange)
    response = TestClient(app).get(
        "/api/v1/providers/openrouter/callback",
        params={"code": "single-use-code", "state": "s" * 43},
        follow_redirects=False,
    )
    assert response.status_code == 303
    assert response.headers["location"] == "superia://oauth/openrouter?status=failed"


def test_openrouter_callback_handles_user_denial_without_exposing_provider_error(auth_environment):
    response = TestClient(app).get(
        "/api/v1/providers/openrouter/callback",
        params={"error": "access_denied", "error_description": "User declined authorization"},
        follow_redirects=False,
    )
    assert response.status_code == 303
    assert response.headers["location"] == "superia://oauth/openrouter?status=cancelled"
    assert "access_denied" not in response.headers["location"]
    assert "error_description" not in response.headers["location"]


def test_openrouter_callback_handles_missing_code_or_state(auth_environment):
    response = TestClient(app).get(
        "/api/v1/providers/openrouter/callback",
        params={"code": "missing-state"},
        follow_redirects=False,
    )
    assert response.status_code == 303
    assert response.headers["location"] == "superia://oauth/openrouter?status=failed"


class FakeFishAudioTTS:
    def __init__(self, audio=b"fake-mp3", error=None):
        self.audio = audio
        self.error = error
        self.calls = []

    async def synthesize(self, text, voice_id, language="it"):
        self.calls.append((text, voice_id, language))
        if self.error:
            raise self.error
        return self.audio


def test_fish_audio_tts_requires_device_token():
    response = TestClient(app).post(
        "/api/v1/media/tts/fish-audio",
        json={"text": "Ciao", "voice_id": "voice-123"},
    )
    assert response.status_code == 401


def test_fish_audio_tts_returns_mp3_for_authenticated_device(auth_environment):
    _, token_data = auth_environment
    fake = FakeFishAudioTTS()
    app.dependency_overrides[get_fish_audio_tts] = lambda: fake
    try:
        response = TestClient(
            app,
            headers={"Authorization": "Bearer " + token_data["access_token"]},
        ).post(
            "/api/v1/media/tts/fish-audio",
            json={"text": "Ciao mondo", "voice_id": "voice-123"},
        )
        assert response.status_code == 200
        assert response.content == b"fake-mp3"
        assert response.headers["content-type"] == "audio/mpeg"
        assert fake.calls == [("Ciao mondo", "voice-123", "it")]
    finally:
        app.dependency_overrides.pop(get_fish_audio_tts, None)


def test_fish_audio_tts_disabled_is_reported_without_paid_fallback(auth_environment):
    from app.providers.fish_audio import FishAudioDisabled
    _, token_data = auth_environment
    fake = FakeFishAudioTTS(error=FishAudioDisabled("TTS disabilitato"))
    app.dependency_overrides[get_fish_audio_tts] = lambda: fake
    try:
        response = TestClient(
            app,
            headers={"Authorization": "Bearer " + token_data["access_token"]},
        ).post(
            "/api/v1/media/tts/fish-audio",
            json={"text": "Ciao", "voice_id": "voice-123"},
        )
        assert response.status_code == 503
        assert "disabilitato" in response.json()["detail"]
    finally:
        app.dependency_overrides.pop(get_fish_audio_tts, None)


def test_fish_audio_tts_rejects_oversized_text(auth_environment):
    _, token_data = auth_environment
    fake = FakeFishAudioTTS()
    app.dependency_overrides[get_fish_audio_tts] = lambda: fake
    try:
        response = TestClient(
            app,
            headers={"Authorization": "Bearer " + token_data["access_token"]},
        ).post(
            "/api/v1/media/tts/fish-audio",
            json={"text": "x" * 5001, "voice_id": "voice-123"},
        )
        assert response.status_code == 422
        assert fake.calls == []
    finally:
        app.dependency_overrides.pop(get_fish_audio_tts, None)
