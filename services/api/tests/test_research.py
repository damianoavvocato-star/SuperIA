import asyncio
import json

import httpx
import pytest

from app.research import (
    JinaReaderClient,
    OpenAlexResearchClient,
    CrossrefResearchClient,
    WikipediaResearchClient,
    ArxivResearchClient,
    ResearchQuotaExhausted,
    TavilyResearchClient,
    exhaust_openalex_budget,
    exhaust_tavily_budget,
    initialize_research_usage_store,
    reserve_openalex_request,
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


def test_jina_reader_fetches_https_url_without_api_key():
    captured = {}

    def handler(request):
        captured["url"] = str(request.url)
        captured["headers"] = dict(request.headers)
        return httpx.Response(200, text="# Titolo\n\nTesto pagina")

    factory = lambda **kwargs: httpx.AsyncClient(
        transport=httpx.MockTransport(handler), **kwargs
    )
    reader = JinaReaderClient(
        client_factory=factory,
        resolve_host=lambda hostname, port: ["93.184.216.34"],
    )
    result = asyncio.run(reader.read("https://example.org/article"))

    assert captured["url"] == "https://r.jina.ai/https://example.org/article"
    assert "authorization" not in captured["headers"]
    assert result["provider"] == "jina-reader"
    assert "Testo pagina" in result["content"]


@pytest.mark.parametrize("url", [
    "http://example.org/article",
    "https://localhost/private",
    "https://127.0.0.1/admin",
    "https://192.168.1.1/private",
    "https://example.org:8443/private",
    "https://printer.local/",
    "https://user:pass@example.org/private",
])
def test_jina_reader_rejects_non_public_or_unsafe_urls(url):
    reader = JinaReaderClient()
    with pytest.raises(ValueError):
        asyncio.run(reader.read(url))


def test_jina_reader_quota_limit_is_reported():
    def handler(request):
        return httpx.Response(429, text="rate limit")

    factory = lambda **kwargs: httpx.AsyncClient(
        transport=httpx.MockTransport(handler), **kwargs
    )
    reader = JinaReaderClient(
        client_factory=factory,
        resolve_host=lambda hostname, port: ["93.184.216.34"],
    )
    with pytest.raises(ResearchQuotaExhausted):
        asyncio.run(reader.read("https://example.org/article"))


def test_jina_reader_caps_extracted_content():
    def handler(request):
        return httpx.Response(200, content=b"x" * (64 * 1024 + 1))

    factory = lambda **kwargs: httpx.AsyncClient(
        transport=httpx.MockTransport(handler), **kwargs
    )
    reader = JinaReaderClient(
        client_factory=factory,
        resolve_host=lambda hostname, port: ["93.184.216.34"],
    )
    with pytest.raises(Exception, match="supera il limite"):
        asyncio.run(reader.read("https://example.org/article"))


def test_jina_reader_is_disabled_until_all_approval_flags_are_set():
    reader = JinaReaderClient(environ={})
    assert reader.enabled is False
    env = {
        "SUPERIA_JINA_READER_APPROVED_FREE": "true",
        "SUPERIA_JINA_READER_NO_API_KEY": "true",
        "SUPERIA_JINA_READER_TERMS_APPROVED": "true",
    }
    assert JinaReaderClient(environ=env).enabled is True



def test_jina_reader_rejects_hostname_resolving_to_private_ip_before_request():
    called = False

    def handler(request):
        nonlocal called
        called = True
        return httpx.Response(200, text="unexpected")

    factory = lambda **kwargs: httpx.AsyncClient(
        transport=httpx.MockTransport(handler), **kwargs
    )
    reader = JinaReaderClient(
        client_factory=factory,
        resolve_host=lambda hostname, port: ["93.184.216.34", "10.0.0.8"],
    )
    with pytest.raises(ValueError, match="indirizzo non pubblico"):
        asyncio.run(reader.read("https://example.org/article"))
    assert called is False


def test_jina_reader_rejects_unresolvable_hostname_before_request():
    called = False

    def handler(request):
        nonlocal called
        called = True
        return httpx.Response(200, text="unexpected")

    factory = lambda **kwargs: httpx.AsyncClient(
        transport=httpx.MockTransport(handler), **kwargs
    )

    def fail_resolution(hostname, port):
        raise OSError("DNS unavailable")

    reader = JinaReaderClient(client_factory=factory, resolve_host=fail_resolution)
    with pytest.raises(ValueError, match="non è risolvibile"):
        asyncio.run(reader.read("https://example.org/article"))
    assert called is False


def test_jina_reader_does_not_follow_redirects():
    def handler(request):
        return httpx.Response(302, headers={"Location": "https://127.0.0.1/admin"})

    factory = lambda **kwargs: httpx.AsyncClient(
        transport=httpx.MockTransport(handler), **kwargs
    )
    reader = JinaReaderClient(
        client_factory=factory,
        resolve_host=lambda hostname, port: ["93.184.216.34"],
    )
    with pytest.raises(Exception, match="non è riuscita"):
        asyncio.run(reader.read("https://example.org/article"))



def test_openalex_search_uses_keyless_endpoint_and_returns_bounded_metadata():
    captured = {}

    def handler(request):
        captured["url"] = str(request.url)
        captured["headers"] = dict(request.headers)
        return httpx.Response(200, json={
            "results": [{
                "id": "https://openalex.org/W123",
                "doi": "https://doi.org/10.1234/example",
                "title": "Ricerca scientifica gratuita",
                "publication_year": 2025,
                "authorships": [
                    {"author": {"display_name": "Ada Lovelace"}},
                    {"author": {"display_name": "Alan Turing"}},
                ],
                "primary_location": {
                    "landing_page_url": "https://example.org/paper",
                    "pdf_url": "https://example.org/paper.pdf",
                },
                "open_access": {"is_oa": True},
                "cited_by_count": 12,
            }]
        })

    factory = lambda **kwargs: httpx.AsyncClient(
        transport=httpx.MockTransport(handler), **kwargs
    )
    client = OpenAlexResearchClient(client_factory=factory)
    result = asyncio.run(client.search("machine learning", max_results=3))

    assert captured["url"].startswith("https://api.openalex.org/works?")
    assert "api_key" not in captured["url"]
    assert "authorization" not in captured["headers"]
    assert "per-page=3" in captured["url"]
    assert result["provider"] == "openalex"
    assert result["results"][0]["authors"] == ["Ada Lovelace", "Alan Turing"]
    assert result["results"][0]["open_access"] is True
    assert result["results"][0]["pdf_url"] == "https://example.org/paper.pdf"


def test_openalex_search_rejects_invalid_query_before_request():
    called = False

    def handler(request):
        nonlocal called
        called = True
        return httpx.Response(200, json={"results": []})

    factory = lambda **kwargs: httpx.AsyncClient(
        transport=httpx.MockTransport(handler), **kwargs
    )
    client = OpenAlexResearchClient(client_factory=factory)
    with pytest.raises(ValueError):
        asyncio.run(client.search("x"))
    assert called is False


def test_openalex_quota_response_raises_hard_stop():
    def handler(request):
        return httpx.Response(429, json={"error": "daily budget"})

    factory = lambda **kwargs: httpx.AsyncClient(
        transport=httpx.MockTransport(handler), **kwargs
    )
    client = OpenAlexResearchClient(client_factory=factory)
    with pytest.raises(ResearchQuotaExhausted):
        asyncio.run(client.search("machine learning"))


def test_openalex_response_size_is_bounded():
    def handler(request):
        return httpx.Response(200, content=b'{"results":[]}' + b" " * (64 * 1024))

    factory = lambda **kwargs: httpx.AsyncClient(
        transport=httpx.MockTransport(handler), **kwargs
    )
    client = OpenAlexResearchClient(client_factory=factory)
    with pytest.raises(Exception, match="supera il limite"):
        asyncio.run(client.search("machine learning"))


def test_openalex_daily_budget_is_shared_and_fails_closed(tmp_path):
    database = str(tmp_path / "openalex.sqlite3")
    initialize_research_usage_store(database)

    assert reserve_openalex_request(database, daily_limit=2)[0] is True
    assert reserve_openalex_request(database, daily_limit=2)[0] is True
    allowed, used = reserve_openalex_request(database, daily_limit=2)
    assert allowed is False
    assert used == 2


def test_openalex_provider_quota_exhaustion_disables_daily_budget(tmp_path):
    database = str(tmp_path / "openalex.sqlite3")
    initialize_research_usage_store(database)
    exhaust_openalex_budget(database, daily_limit=2)

    allowed, used = reserve_openalex_request(database, daily_limit=2)
    assert allowed is False
    assert used == 2


def test_crossref_public_search_is_keyless_and_returns_bounded_metadata():
    captured = {}

    def handler(request):
        captured["url"] = str(request.url)
        captured["headers"] = dict(request.headers)
        return httpx.Response(200, json={"message": {"items": [{
            "title": ["Studio di prova"],
            "DOI": "10.1234/example",
            "author": [{"given": "Ada", "family": "Lovelace"}],
            "published": {"date-parts": [[2024, 5, 1]]},
            "container-title": ["Rivista scientifica"],
            "type": "journal-article",
            "is-referenced-by-count": 12,
            "URL": "https://doi.org/10.1234/example",
        }]}})

    factory = lambda **kwargs: httpx.AsyncClient(transport=httpx.MockTransport(handler), **kwargs)
    result = asyncio.run(CrossrefResearchClient(client_factory=factory).search("studio di prova"))
    assert "query.bibliographic=studio+di+prova" in captured["url"]
    assert "crossref-api-key" not in captured["headers"]
    assert captured["headers"]["user-agent"].startswith("SuperIA/")
    assert result["provider"] == "crossref"
    assert result["results"][0]["doi"] == "10.1234/example"
    assert result["results"][0]["authors"] == ["Ada Lovelace"]
    assert result["results"][0]["year"] == 2024


def test_crossref_429_requests_backoff():
    def handler(request):
        return httpx.Response(429)
    factory = lambda **kwargs: httpx.AsyncClient(transport=httpx.MockTransport(handler), **kwargs)
    with pytest.raises(ResearchQuotaExhausted):
        asyncio.run(CrossrefResearchClient(client_factory=factory).search("metadata prova"))


def test_wikipedia_search_uses_italian_public_api_and_identifying_user_agent():
    captured = {}

    def handler(request):
        captured["url"] = str(request.url)
        captured["headers"] = dict(request.headers)
        return httpx.Response(200, json={"query": {"pages": [{
            "pageid": 42,
            "title": "Intelligenza artificiale",
            "fullurl": "https://it.wikipedia.org/wiki/Intelligenza_artificiale",
            "extract": "Voce enciclopedica di prova",
        }]}})

    factory = lambda **kwargs: httpx.AsyncClient(transport=httpx.MockTransport(handler), **kwargs)
    result = asyncio.run(WikipediaResearchClient(client_factory=factory).search("intelligenza artificiale"))
    assert "generator=search" in captured["url"]
    assert "it.wikipedia.org" in captured["url"]
    assert captured["headers"]["user-agent"].startswith("SuperIA/")
    assert result["provider"] == "wikipedia"
    assert result["results"][0]["url"].startswith("https://")
    assert result["results"][0]["extract"] == "Voce enciclopedica di prova"


def test_wikipedia_429_requests_backoff():
    def handler(request):
        return httpx.Response(429)
    factory = lambda **kwargs: httpx.AsyncClient(transport=httpx.MockTransport(handler), **kwargs)
    with pytest.raises(ResearchQuotaExhausted):
        asyncio.run(WikipediaResearchClient(client_factory=factory).search("storia italiana"))


def test_arxiv_search_parses_bounded_atom_metadata_without_api_key():
    captured = {}

    def handler(request):
        captured["url"] = str(request.url)
        captured["headers"] = dict(request.headers)
        return httpx.Response(200, content=b'''<?xml version="1.0" encoding="UTF-8"?>
        <feed xmlns="http://www.w3.org/2005/Atom">
          <entry>
            <id>https://arxiv.org/abs/2401.12345</id>
            <title>  Un   articolo di prova </title>
            <summary>Un abstract di prova.</summary>
            <published>2024-01-20T00:00:00Z</published>
            <author><name>Ada Lovelace</name></author>
            <link href="https://arxiv.org/abs/2401.12345" rel="alternate" type="text/html"/>
          </entry>
        </feed>''', headers={"Content-Type": "application/atom+xml"})

    factory = lambda **kwargs: httpx.AsyncClient(transport=httpx.MockTransport(handler), **kwargs)
    result = asyncio.run(ArxivResearchClient(client_factory=factory).search("intelligenza artificiale"))
    assert "search_query=all%3Aintelligenza" in captured["url"]
    assert captured["headers"]["user-agent"].startswith("SuperIA/")
    assert "authorization" not in captured["headers"]
    assert result["provider"] == "arxiv"
    assert result["results"][0]["title"] == "Un articolo di prova"
    assert result["results"][0]["authors"] == ["Ada Lovelace"]
    assert result["results"][0]["arxiv_id"] == "2401.12345"


def test_arxiv_rejects_doctype_and_entity_declarations():
    def handler(request):
        return httpx.Response(200, content=b'<!DOCTYPE feed [<!ENTITY x "boom">]><feed/>')
    factory = lambda **kwargs: httpx.AsyncClient(transport=httpx.MockTransport(handler), **kwargs)
    with pytest.raises(Exception, match="dichiarazioni XML"):
        asyncio.run(ArxivResearchClient(client_factory=factory).search("test articolo"))


def test_arxiv_429_requests_backoff():
    def handler(request):
        return httpx.Response(429)
    factory = lambda **kwargs: httpx.AsyncClient(transport=httpx.MockTransport(handler), **kwargs)
    with pytest.raises(ResearchQuotaExhausted):
        asyncio.run(ArxivResearchClient(client_factory=factory).search("test articolo"))
