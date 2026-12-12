import asyncio

import httpx
import pytest

from app.traffic import (
    CcissTrafficClient,
    MAX_RESPONSE_BYTES,
    TrafficFeedInvalid,
    TrafficUnavailable,
)


RSS = """<?xml version="1.0" encoding="UTF-8"?>
<rss version="2.0"><channel><title>CCISS</title>
<item>
<title>A12 Genova-Rosignano: veicolo fermo a Sestri Levante</title>
<description>Segnalazione di veicolo fermo in carreggiata. Prestare attenzione.</description>
<link>https://www.cciss.it/web/cciss/dettaglio-evento</link>
<guid>cciss-123</guid><pubDate>Mon, 07 Dec 2026 14:35:00 +0100</pubDate>
</item>
<item>
<title>A1 Milano-Napoli: traffico rallentato</title>
<description>Code per traffico intenso.</description>
<link>https://www.cciss.it/web/cciss/evento-2</link>
<guid>cciss-456</guid><pubDate>Mon, 07 Dec 2026 14:30:00 +0100</pubDate>
</item>
<item>
<title>Evento con link non sicuro</title>
<description>Da scartare.</description>
<link>http://www.cciss.it/evento</link>
</item>
</channel></rss>"""


def test_cciss_search_filters_feed_by_road_and_returns_official_attribution():
    requests = []

    def handler(request):
        requests.append(request)
        return httpx.Response(200, headers={"content-type": "application/rss+xml"}, text=RSS)

    factory = lambda **kwargs: httpx.AsyncClient(transport=httpx.MockTransport(handler), **kwargs)
    result = asyncio.run(CcissTrafficClient(client_factory=factory).search("A12", max_results=10))

    assert len(requests) == 1
    assert requests[0].url.host == "www.cciss.it"
    assert result["provider"] == "cciss_rss"
    assert result["attribution"].startswith("CCISS")
    assert len(result["results"]) == 1
    assert result["results"][0]["title"].startswith("A12 Genova-Rosignano")
    assert result["results"][0]["url"].startswith("https://www.cciss.it/")
    assert "non significa" in result["coverage_note"]


def test_cciss_matches_normalized_names_and_exact_road_codes():
    feed = """<rss><channel>
      <item><title>A12 Genova - Rosignano: code a Sestri Levante</title>
      <description>Traffico rallentato.</description>
      <link>https://www.cciss.it/web/cciss/a12</link></item>
      <item><title>A120: traffico regolare</title>
      <description>Nessuna segnalazione.</description>
      <link>https://www.cciss.it/web/cciss/a120</link></item>
      <item><title>SS1 Aurelia: lavori a Monterosso al Mare</title>
      <description>Viabilità modificata.</description>
      <link>https://www.cciss.it/web/cciss/ss1</link></item>
    </channel></rss>"""

    def handler(request):
        return httpx.Response(200, headers={"content-type": "application/rss+xml"}, text=feed)

    factory = lambda **kwargs: httpx.AsyncClient(transport=httpx.MockTransport(handler), **kwargs)
    by_road = asyncio.run(CcissTrafficClient(client_factory=factory).search("a12"))
    by_place = asyncio.run(CcissTrafficClient(client_factory=factory).search("Monterosso al Mare"))
    assert len(by_road["results"]) == 1
    assert "A12" in by_road["results"][0]["title"]
    assert len(by_place["results"]) == 1
    assert "SS1 Aurelia" in by_place["results"][0]["title"]


def test_cciss_parses_namespaced_atom_feed():
    atom = """<?xml version="1.0"?>
    <feed xmlns="http://www.w3.org/2005/Atom">
      <entry>
        <title>A12: traffico rallentato a Sestri Levante</title>
        <summary>Rallentamenti segnalati.</summary>
        <link href="https://www.cciss.it/web/cciss/evento-atom" rel="alternate"/>
        <updated>2026-12-07T14:35:00+01:00</updated>
        <id>cciss-atom-1</id>
      </entry>
    </feed>"""

    def handler(request):
        return httpx.Response(200, headers={"content-type": "application/atom+xml"}, text=atom)

    factory = lambda **kwargs: httpx.AsyncClient(transport=httpx.MockTransport(handler), **kwargs)
    result = asyncio.run(CcissTrafficClient(client_factory=factory).search("A12"))
    assert len(result["results"]) == 1
    assert result["results"][0]["description"] == "Rallentamenti segnalati."
    assert result["results"][0]["url"] == "https://www.cciss.it/web/cciss/evento-atom"
    assert result["results"][0]["published_at"].startswith("2026-12-07")


def test_cciss_search_returns_empty_without_claiming_road_is_clear():
    def handler(request):
        return httpx.Response(200, headers={"content-type": "application/rss+xml"}, text=RSS)

    factory = lambda **kwargs: httpx.AsyncClient(transport=httpx.MockTransport(handler), **kwargs)
    result = asyncio.run(CcissTrafficClient(client_factory=factory).search("SS1 Aurelia"))
    assert result["results"] == []
    assert "non significa" in result["coverage_note"]


def test_cciss_rejects_non_xml_content_type():
    def handler(request):
        return httpx.Response(200, headers={"content-type": "text/html"}, text="<html/>")

    factory = lambda **kwargs: httpx.AsyncClient(transport=httpx.MockTransport(handler), **kwargs)
    with pytest.raises(TrafficFeedInvalid):
        asyncio.run(CcissTrafficClient(client_factory=factory).search("A12"))


def test_cciss_rejects_malformed_xml():
    def handler(request):
        return httpx.Response(200, headers={"content-type": "application/rss+xml"}, text="<rss>")

    factory = lambda **kwargs: httpx.AsyncClient(transport=httpx.MockTransport(handler), **kwargs)
    with pytest.raises(TrafficFeedInvalid):
        asyncio.run(CcissTrafficClient(client_factory=factory).search("A12"))


def test_cciss_rejects_doctype_and_entity_declarations():
    xml = '<!DOCTYPE rss [<!ENTITY x "unsafe">]><rss><channel/></rss>'

    def handler(request):
        return httpx.Response(200, headers={"content-type": "application/rss+xml"}, text=xml)

    factory = lambda **kwargs: httpx.AsyncClient(transport=httpx.MockTransport(handler), **kwargs)
    with pytest.raises(TrafficFeedInvalid):
        asyncio.run(CcissTrafficClient(client_factory=factory).search("A12"))


def test_cciss_maps_rate_limit_to_unavailable():
    def handler(request):
        return httpx.Response(429, text="rate limit")

    factory = lambda **kwargs: httpx.AsyncClient(transport=httpx.MockTransport(handler), **kwargs)
    with pytest.raises(TrafficUnavailable):
        asyncio.run(CcissTrafficClient(client_factory=factory).search("A12"))


def test_cciss_caps_feed_size():
    def handler(request):
        return httpx.Response(200, headers={"content-type": "application/rss+xml"},
                              content=b"x" * (MAX_RESPONSE_BYTES + 1))

    factory = lambda **kwargs: httpx.AsyncClient(transport=httpx.MockTransport(handler), **kwargs)
    with pytest.raises(TrafficFeedInvalid):
        asyncio.run(CcissTrafficClient(client_factory=factory).search("A12"))


@pytest.mark.parametrize("query", ["", "A", "x" * 151])
def test_cciss_rejects_invalid_query(query):
    with pytest.raises(ValueError):
        asyncio.run(CcissTrafficClient().search(query))
