import asyncio
import httpx
import pytest

from app.providers.openrouter_device import (
    OpenRouterDeviceAdapter,
    is_verified_free_chat_model,
)
from app.providers.free_router import NoFreeProviderAvailable


def _model(model_id="org/model:free", prompt="0", completion="0"):
    return {
        "id": model_id,
        "pricing": {"prompt": prompt, "completion": completion},
        "architecture": {"output_modalities": ["text"]},
    }


def test_free_model_requires_suffix_and_explicit_zero_prices():
    assert is_verified_free_chat_model(_model())
    assert not is_verified_free_chat_model(_model("openrouter/free"))
    assert not is_verified_free_chat_model(_model("org/model"))
    assert not is_verified_free_chat_model(_model(prompt="0.000001"))
    assert not is_verified_free_chat_model(_model(completion=None))
    assert not is_verified_free_chat_model(_model()["id"])


def test_openrouter_adapter_uses_only_live_verified_free_model(monkeypatch):
    import app.providers.openrouter_device as module

    monkeypatch.setattr(module, "get_provider_credential", lambda *_: "sk-or-v1-test")
    requests = []

    async def handler(request):
        requests.append(request)
        if request.url.path.endswith("/models"):
            return httpx.Response(200, json={"data": [
                _model("org/paid"),
                _model("org/zero-free:free"),
                _model("openrouter/free"),
                _model("org/not-zero:free", completion="0.01"),
            ]})
        return httpx.Response(
            200,
            headers={"content-type": "text/event-stream"},
            content=(
                b'data: {"choices":[{"delta":{"content":"Ciao"}}]}\n\n'
                b'data: [DONE]\n\n'
            ),
        )

    def factory(**kwargs):
        return httpx.AsyncClient(transport=httpx.MockTransport(handler), **kwargs)

    adapter = OpenRouterDeviceAdapter("unused", "device-1", factory)

    async def run():
        return [event async for event in adapter.stream_chat(
            [{"role": "user", "content": "Ciao"}]
        )]

    events = asyncio.run(run())
    assert [event["event"] for event in events] == ["delta", "done"]
    assert events[0]["text"] == "Ciao"
    assert events[0]["model"] == "org/zero-free:free"
    assert len(requests) == 2
    assert requests[1].headers["authorization"] == "Bearer sk-or-v1-test"
    import json
    assert json.loads(requests[1].content)["model"] == "org/zero-free:free"


def test_openrouter_adapter_stops_on_quota_without_retry(monkeypatch):
    import app.providers.openrouter_device as module

    monkeypatch.setattr(module, "get_provider_credential", lambda *_: "sk-or-v1-test")
    calls = []

    async def handler(request):
        calls.append(request)
        if request.url.path.endswith("/models"):
            return httpx.Response(200, json={"data": [_model()]})
        return httpx.Response(429, json={"error": {"message": "rate limited"}})

    def factory(**kwargs):
        return httpx.AsyncClient(transport=httpx.MockTransport(handler), **kwargs)

    adapter = OpenRouterDeviceAdapter("unused", "device-1", factory)

    async def run():
        return [event async for event in adapter.stream_chat(
            [{"role": "user", "content": "Test"}]
        )]

    with pytest.raises(NoFreeProviderAvailable, match="Quota gratuita"):
        asyncio.run(run())
    assert len(calls) == 2


def test_openrouter_adapter_rejects_paid_or_dynamic_requested_model(monkeypatch):
    import app.providers.openrouter_device as module

    monkeypatch.setattr(module, "get_provider_credential", lambda *_: "sk-or-v1-test")

    async def handler(request):
        return httpx.Response(200, json={"data": [_model()]})

    def factory(**kwargs):
        return httpx.AsyncClient(transport=httpx.MockTransport(handler), **kwargs)

    adapter = OpenRouterDeviceAdapter("unused", "device-1", factory)

    async def run():
        await adapter._credential_and_model("openrouter:openrouter/free")

    with pytest.raises(NoFreeProviderAvailable, match="non risulta gratuito"):
        asyncio.run(run())
