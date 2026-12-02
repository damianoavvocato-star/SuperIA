import asyncio
import json

import httpx
import pytest

from app.providers.kilo_anonymous import (
    KiloAnonymousClient,
    KiloAnonymousUnavailable,
    select_zero_price_free_model,
)


def test_selects_only_free_model_with_explicit_zero_input_and_output_prices():
    model = select_zero_price_free_model({
        "data": [
            {"id": "vendor/paid", "pricing": {"prompt": "0", "completion": "0"}},
            {"id": "z-provider/model:free", "pricing": {"prompt": "0", "completion": "0"}},
            {"id": "a-provider/model:free", "pricing": {"prompt": 0, "completion": 0}},
            {"id": "vendor/not-free:free", "pricing": {"prompt": "0", "completion": "0.01"}},
        ]
    })
    assert model == "a-provider/model:free"


@pytest.mark.parametrize("pricing", [
    {},
    {"prompt": False, "completion": 0},
    {"prompt": None, "completion": 0},
    {"prompt": "0", "completion": "0.0001"},
])
def test_rejects_missing_ambiguous_or_nonzero_pricing(pricing):
    with pytest.raises(KiloAnonymousUnavailable):
        select_zero_price_free_model({"data": [{"id": "vendor/model:free", "pricing": pricing}]})


class MockClient:
    def __init__(self, responses):
        self.responses = list(responses)
        self.requests = []

    async def __aenter__(self):
        return self

    async def __aexit__(self, *args):
        return False

    async def get(self, url, **kwargs):
        self.requests.append(("GET", url, kwargs))
        return self.responses.pop(0)

    async def post(self, url, **kwargs):
        self.requests.append(("POST", url, kwargs))
        return self.responses.pop(0)


def test_chat_sends_one_anonymous_post_with_no_authorization_and_uses_dynamic_free_model():
    mock = MockClient([
        httpx.Response(200, json={"data": [
            {"id": "vendor/model:free", "pricing": {"prompt": "0", "completion": "0"}}
        ]}),
        httpx.Response(200, json={"choices": [{"message": {"content": "Ciao da Kilo"}}]}),
    ])

    def factory(**kwargs):
        return mock

    async def run():
        result = await KiloAnonymousClient(client_factory=factory).chat([
            {"role": "user", "content": "Rispondi con Ciao"}
        ])
        assert result.content == "Ciao da Kilo"
        assert result.model == "vendor/model:free"
        assert [request[0] for request in mock.requests] == ["GET", "POST"]
        post = mock.requests[1][2]
        assert "Authorization" not in post["headers"]
        assert post["json"]["model"] == "vendor/model:free"
        assert post["json"]["stream"] is False

    asyncio.run(run())


def test_no_free_model_means_no_inference_post():
    mock = MockClient([
        httpx.Response(200, json={"data": [
            {"id": "vendor/paid", "pricing": {"prompt": "0.1", "completion": "0.1"}}
        ]})
    ])

    async def run():
        with pytest.raises(KiloAnonymousUnavailable):
            await KiloAnonymousClient(client_factory=lambda **kwargs: mock).chat([
                {"role": "user", "content": "test"}
            ])
        assert [request[0] for request in mock.requests] == ["GET"]

    asyncio.run(run())


@pytest.mark.parametrize("status", [401, 402, 403, 429, 500])
def test_http_errors_fail_closed_without_retry(status):
    mock = MockClient([
        httpx.Response(200, json={"data": [
            {"id": "vendor/model:free", "pricing": {"prompt": "0", "completion": "0"}}
        ]}),
        httpx.Response(status),
    ])

    async def run():
        with pytest.raises(KiloAnonymousUnavailable):
            await KiloAnonymousClient(client_factory=lambda **kwargs: mock).chat([
                {"role": "user", "content": "test"}
            ])
        assert [request[0] for request in mock.requests] == ["GET", "POST"]

    asyncio.run(run())


def test_rejects_non_official_endpoint():
    with pytest.raises(ValueError):
        KiloAnonymousClient(base_url="https://example.com/api/v1")
