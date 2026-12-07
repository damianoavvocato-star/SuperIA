import asyncio
import json

import httpx
import pytest

from app.news import GdeltNewsClient, NewsUnavailable, NewsUpstreamError


def test_gdelt_news_search_returns_bounded_https_article_metadata():
    captured = {}

    def handler(request):
        captured["url"] = str(request.url)
        captured["params"] = dict(request.url.params)
        captured["headers"] = dict(request.headers)
        return httpx.Response(200, json={
            "articles": [
                {
                    "title": "Notizia recente",
                    "url": "https://news.example/article",
                    "domain": "news.example",
                    "seendate": "20261207T120000Z",
                    "language": "Italian",
                    "sourcecountry": "Italy",
                },
                {"title": "URL non sicuro", "url": "http://example.org/a"},
                {"title": "Senza titolo", "url": "https://example.org/b"},
            ]
        })

    factory = lambda **kwargs: httpx.AsyncClient(
        transport=httpx.MockTransport(handler), **kwargs
    )
    client = GdeltNewsClient(client_factory=factory)
    result = asyncio.run(client.search("notizie Italia", max_results=5, timespan="1day"))

    assert captured["params"]["mode"] == "ArtList"
    assert captured["params"]["format"] == "json"
    assert captured["params"]["timespan"] == "1day"
    assert "authorization" not in captured["headers"]
    assert result["provider"] == "gdelt"
    assert len(result["results"]) == 1
    assert result["results"][0]["url"] == "https://news.example/article"
    assert "gdeltproject.org" in result["attribution"]


def test_gdelt_news_caps_response_size():
    def handler(request):
        return httpx.Response(200, content=b"x" * (GdeltNewsClient.MAX_RESPONSE_BYTES + 1))

    factory = lambda **kwargs: httpx.AsyncClient(
        transport=httpx.MockTransport(handler), **kwargs
    )
    with pytest.raises(NewsUpstreamError, match="supera il limite"):
        asyncio.run(GdeltNewsClient(client_factory=factory).search("notizie Italia"))


def test_gdelt_news_maps_rate_limit_to_unavailable():
    def handler(request):
        return httpx.Response(429, text="Please limit requests to one every 5 seconds")

    factory = lambda **kwargs: httpx.AsyncClient(
        transport=httpx.MockTransport(handler), **kwargs
    )
    with pytest.raises(NewsUnavailable):
        asyncio.run(GdeltNewsClient(client_factory=factory).search("notizie Italia"))


@pytest.mark.parametrize("query", ["x", "a" * 301])
def test_gdelt_news_rejects_invalid_query(query):
    with pytest.raises(ValueError):
        asyncio.run(GdeltNewsClient().search(query))


def test_gdelt_news_rejects_invalid_timespan():
    with pytest.raises(ValueError):
        asyncio.run(GdeltNewsClient().search("notizie Italia", timespan="all"))
