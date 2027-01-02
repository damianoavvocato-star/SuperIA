"""Official CCISS RSS traffic alerts adapter.

The feed is a rolling selection of published alerts, not a complete live map.
"""
from __future__ import annotations

import xml.etree.ElementTree as ET
from collections.abc import Callable
from email.utils import parsedate_to_datetime
from datetime import timezone
import re
import unicodedata
from typing import Any

import httpx

CCISS_RSS_ENDPOINT = "https://www.cciss.it/web/cciss/rss-feed"
MAX_RESPONSE_BYTES = 512 * 1024


class TrafficUnavailable(RuntimeError):
    """The official traffic feed is temporarily unavailable."""


class TrafficFeedInvalid(RuntimeError):
    """The official traffic feed returned invalid data."""


def _local_name(tag: str) -> str:
    return tag.rsplit("}", 1)[-1].lower()


def _tag_text(element: ET.Element, *names: str) -> str:
    wanted = {name.lower() for name in names}
    for child in element:
        if _local_name(child.tag) in wanted:
            value = "".join(child.itertext()).strip()
            if value:
                return value
    return ""


def _normalize_search_text(value: str) -> str:
    decomposed = unicodedata.normalize("NFKD", value.casefold())
    without_marks = "".join(char for char in decomposed if not unicodedata.combining(char))
    return " ".join(re.sub(r"[^a-z0-9]+", " ", without_marks).split())


def _contains_query(text: str, query: str) -> bool:
    normalized_text = _normalize_search_text(text)
    normalized_query = _normalize_search_text(query)
    if not normalized_query:
        return False
    return re.search(
        rf"(?<![a-z0-9]){re.escape(normalized_query)}(?![a-z0-9])",
        normalized_text,
    ) is not None


def _safe_date(value: str) -> str:
    if not value:
        return ""
    try:
        parsed = parsedate_to_datetime(value)
        if parsed.tzinfo is None:
            parsed = parsed.replace(tzinfo=timezone.utc)
        return parsed.isoformat()
    except (TypeError, ValueError, OverflowError):
        return value[:80]


class CcissTrafficClient:
    """Read the public official CCISS RSS feed without credentials."""

    def __init__(
        self,
        *,
        client_factory: Callable[..., httpx.AsyncClient] = httpx.AsyncClient,
    ) -> None:
        self.client_factory = client_factory

    async def search(self, query: str, *, max_results: int = 20) -> dict[str, Any]:
        query = query.strip()
        if not 2 <= len(query) <= 150:
            raise ValueError("Indica una strada o località da cercare (2–150 caratteri).")
        if not 1 <= max_results <= 30:
            raise ValueError("Sono consentite da 1 a 30 segnalazioni.")
        try:
            async with self.client_factory(
                timeout=httpx.Timeout(12.0, connect=5.0),
                follow_redirects=False,
                headers={"Accept": "application/rss+xml, application/xml, text/xml"},
            ) as client:
                async with client.stream("GET", CCISS_RSS_ENDPOINT) as response:
                    if response.status_code == 429:
                        raise TrafficUnavailable("Il feed CCISS ha temporaneamente limitato le richieste.")
                    if response.status_code != 200:
                        raise TrafficUnavailable("Il feed ufficiale CCISS non è al momento raggiungibile.")
                    content_type = response.headers.get("content-type", "").lower()
                    if content_type and not any(t in content_type for t in ("xml", "rss", "text/plain")):
                        raise TrafficFeedInvalid("Il feed CCISS non ha restituito un documento XML.")
                    body = bytearray()
                    async for chunk in response.aiter_bytes():
                        body.extend(chunk)
                        if len(body) > MAX_RESPONSE_BYTES:
                            raise TrafficFeedInvalid("Il feed CCISS supera il limite di dimensione.")
        except (TrafficUnavailable, TrafficFeedInvalid):
            raise
        except httpx.HTTPError as exc:
            raise TrafficUnavailable("Non è stato possibile contattare il feed ufficiale CCISS.") from exc

        if b"<!DOCTYPE" in body.upper() or b"<!ENTITY" in body.upper():
            raise TrafficFeedInvalid("Il feed CCISS contiene dichiarazioni XML non consentite.")

        try:
            root = ET.fromstring(bytes(body))
        except ET.ParseError as exc:
            raise TrafficFeedInvalid("Il feed CCISS ha restituito XML non valido.") from exc

        items = [
            element for element in root.iter()
            if _local_name(element.tag) in {"item", "entry"}
        ]
        results: list[dict[str, str]] = []
        for item in items:
            title = _tag_text(item, "title")
            description = _tag_text(item, "description", "summary", "content")
            link = _tag_text(item, "link")
            if not link:
                link_element = next(
                    (child for child in item if _local_name(child.tag) == "link"),
                    None,
                )
                if link_element is not None:
                    link = (link_element.attrib.get("href") or "").strip()
            guid = _tag_text(item, "guid", "id")
            published = _tag_text(item, "pubDate", "published", "updated")
            if not title or not link.startswith("https://www.cciss.it/"):
                continue
            if not _contains_query(f"{title} {description}", query):
                continue
            results.append({
                "title": title[:300],
                "description": description[:1200],
                "url": link[:2048],
                "published_at": _safe_date(published),
                "guid": guid[:300],
                "source": "CCISS — Ministero delle Infrastrutture e dei Trasporti",
            })
            if len(results) >= max_results:
                break

        return {
            "provider": "cciss_rss",
            "query": query,
            "feed_url": CCISS_RSS_ENDPOINT,
            "attribution": "CCISS — Ministero delle Infrastrutture e dei Trasporti",
            "coverage_note": (
                "Sono le ultime segnalazioni pubblicate nel feed CCISS, che è una selezione e può includere "
                "eventi programmati. Non è un elenco completo di tutti gli eventi attivi; l'assenza di risultati "
                "non significa che la strada sia libera."
            ),
            "results": results,
        }
