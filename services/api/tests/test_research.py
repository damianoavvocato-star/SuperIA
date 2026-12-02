import asyncio
import json

import httpx
import pytest

from app.research import (
    ResearchQuotaExhausted,
    TavilyResearchClient,
    exhaust_tavily_budget,
    initialize_research_usage_store,
    reserve_tavily_credit,
)


def tavily_env():
    return {
        "SUPERIA_TAVILY_APPROVED_FREE": "true",
        "SUPERIA_TAVILY_NO_PAYMENT_METHOD": "true",
        "SUPERIA_TAVILY_HARD_STOP": "true",
        "SUPERIA_TAVILY_PAYG_DISABLED": "true",
        "SUPERIA_TAVILY_DATA_POLICY_APPROVED": "true",
        "SUPERIA_TAVILY_API_KEY": "test-secret",
    }


def test_tavily_client_is_disabled_without_every_no_payment_gate():
    env = tavily_env()
    env["SUPERIA_TAVILY_PAYG_DISABLED"] = "false"
    client = TavilyResearchClient(environ=env)
    assert client.enabled is False


def test_tavily_search_uses_basic_depth_and_never_requests_raw_content():
    captured = {}

    def handler(request):
        captured["authorization"] = request.headers["authorization"]
        captured["payload"] = json.loads(request.content)
        return httpx.Response(200, json={
            "results": [
                {
                    "title": "Pagina pubblica",
                    "url": "https://example.org/page",
                    "content": "Estratto della pagina",
                    "score": 0.91,
                },
                {
                    "title": "URL non sicuro",
                    "url": "http://example.org/insecure",
                    "content": "Non deve essere restituito",
                    "score": 0.5,
                },
            ]
        })

    factory = lambda **kwargs: httpx.AsyncClient(
        transport=httpx.MockTransport(handler), **kwargs
    )
    client = TavilyResearchClient(environ=tavily_env(), client_factory=factory)
    result = asyncio.run(client.search("ricerca di prova", topic="news", time_range="week"))

    assert captured["authorization"] == "Bearer test-secret"
    assert captured["payload"]["search_depth"] == "basic"
    assert captured["payload"]["max_results"] == 5
    assert captured["payload"]["include_raw_content"] is False
    assert captured["payload"]["include_answer"] is False
    assert captured["payload"]["topic"] == "news"
    assert captured["payload"]["time_range"] == "week"
    assert len(result["results"]) == 1
    assert result["results"][0]["url"] == "https://example.org/page"


def test_tavily_quota_response_raises_hard_stop():
    def handler(request):
        return httpx.Response(429, json={"detail": "quota exhausted"})

    factory = lambda **kwargs: httpx.AsyncClient(
        transport=httpx.MockTransport(handler), **kwargs
    )
    client = TavilyResearchClient(environ=tavily_env(), client_factory=factory)
    with pytest.raises(ResearchQuotaExhausted):
        asyncio.run(client.search("ricerca di prova"))


def test_tavily_response_size_is_bounded():
    def handler(request):
        return httpx.Response(200, content=b'{"results":[]}' + b" " * (64 * 1024))

    factory = lambda **kwargs: httpx.AsyncClient(
        transport=httpx.MockTransport(handler), **kwargs
    )
    client = TavilyResearchClient(environ=tavily_env(), client_factory=factory)
    with pytest.raises(Exception, match="troppo grande"):
        asyncio.run(client.search("ricerca di prova"))


def test_tavily_monthly_budget_is_shared_and_fails_closed(tmp_path):
    database = str(tmp_path / "research.sqlite3")
    initialize_research_usage_store(database)

    assert reserve_tavily_credit(database, monthly_limit=2)[0] is True
    assert reserve_tavily_credit(database, monthly_limit=2)[0] is True
    allowed, used = reserve_tavily_credit(database, monthly_limit=2)
    assert allowed is False
    assert used == 2


def test_tavily_provider_quota_exhaustion_disables_monthly_budget(tmp_path):
    database = str(tmp_path / "research.sqlite3")
    initialize_research_usage_store(database)
    exhaust_tavily_budget(database, monthly_limit=2)

    allowed, used = reserve_tavily_credit(database, monthly_limit=2)
    assert allowed is False
    assert used == 2
