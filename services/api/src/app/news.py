"""Keyless GDELT DOC 2.0 news search adapter."""

from __future__ import annotations

from collections.abc import Callable
from typing import Any

import httpx


class NewsUnavailable(RuntimeError):
    """The public news provider could not be reached."""


class NewsUpstreamError(RuntimeError):
    """The public news provider returned an invalid response."""


class GdeltNewsClient:
    ENDPOINT = "https://api.gdeltproject.org/api/v2/doc/doc"
    MAX_RESPONSE_BYTES = 256 * 1024

    def __init__(
        self,
        *,
        client_factory: Callable[..., httpx.AsyncClient] = httpx.AsyncClient,
    ) -> None:
        self._client_factory = client_factory

    async def search(self, query: str, *, max_results: int = 5, timespan: str = "1day") -> dict[str, Any]:
        query = query.strip()
        if not 3 <= len(query) <= 300:
            raise ValueError("La ricerca notizie deve contenere da 3 a 300 caratteri.")
        if not 1 <= max_results <= 5:
            raise ValueError("Sono consentiti da 1 a 5 risultati.")
        if timespan not in {"1day", "3days", "1week"}:
            raise ValueError("Intervallo notizie non valido.")

        try:
            async with self._client_factory(
                timeout=httpx.Timeout(12.0, connect=5.0),
                follow_redirects=False,
                headers={"User-Agent": "SuperIA/0.4 (news search; https://github.com/damianoavvocato-star/SuperIA)"},
            ) as client:
                async with client.stream(
                    "GET",
                    self.ENDPOINT,
                    params={
                        "query": query,
                        "mode": "ArtList",
                        "format": "json",
                        "maxrecords": str(max_results),
                        "timespan": timespan,
                        "sort": "DateDesc",
                    },
                ) as response:
                    if response.status_code == 429:
                        raise NewsUnavailable("GDELT ha temporaneamente limitato le richieste; riprova tra poco.")
                    if response.status_code != 200:
                        raise NewsUpstreamError(f"GDELT ha risposto con HTTP {response.status_code}.")
                    chunks = bytearray()
                    async for chunk in response.aiter_bytes():
                        chunks.extend(chunk)
                        if len(chunks) > self.MAX_RESPONSE_BYTES:
                            raise NewsUpstreamError("La risposta delle notizie supera il limite consentito.")
        except (NewsUnavailable, NewsUpstreamError):
            raise
        except httpx.HTTPError as exc:
            raise NewsUnavailable("Il servizio gratuito di notizie non è raggiungibile.") from exc

        try:
            payload = httpx.Response(200, content=bytes(chunks)).json()
        except ValueError as exc:
            raise NewsUpstreamError("GDELT ha restituito dati non validi.") from exc

        articles = payload.get("articles", []) if isinstance(payload, dict) else []
        results: list[dict[str, str]] = []
        for article in articles[:max_results]:
            if not isinstance(article, dict):
                continue
            url = str(article.get("url", "")).strip()
            title = str(article.get("title", "")).strip()
            if not url.startswith("https://") or not title:
                continue
            results.append({
                "title": title[:300],
                "url": url[:2048],
                "source": str(article.get("domain", ""))[:180],
                "published_at": str(article.get("seendate", ""))[:40],
                "language": str(article.get("language", ""))[:40],
                "source_country": str(article.get("sourcecountry", ""))[:80],
                "content": "Articolo individuato da GDELT. Apri il link per leggere il contenuto originale.",
            })
        return {"provider": "gdelt", "attribution": "GDELT Project — https://www.gdeltproject.org/", "results": results}
