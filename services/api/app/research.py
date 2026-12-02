"""Free-tier web research adapter with explicit no-billing gates and a shared quota guard."""
from __future__ import annotations

import ipaddress
import json
import math
import os
import socket
import asyncio
from contextlib import closing
from datetime import datetime, timezone
from typing import Callable
from urllib.parse import urlsplit

import httpx

from app.database import connect_database

TAVILY_ENDPOINT = "https://api.tavily.com/search"
TAVILY_MONTHLY_FREE_CREDITS = 1000
TAVILY_MONTHLY_SAFETY_BUDGET = 900
MAX_TAVILY_RESPONSE_BYTES = 64 * 1024
MAX_TAVILY_RESULT_TEXT = 2400


class ResearchUnavailable(RuntimeError):
    """Research is disabled or not configured for a verified free-only account."""


class ResearchQuotaExhausted(RuntimeError):
    """The provider or local safety budget has no free credits left."""


class ResearchUpstreamError(RuntimeError):
    """The upstream research service failed or returned an invalid response."""


def initialize_research_usage_store(database_url: str) -> None:
    with closing(connect_database(database_url)) as connection:
        connection.execute(
            """
            CREATE TABLE IF NOT EXISTS research_usage_counters (
                provider_id TEXT NOT NULL,
                month_key TEXT NOT NULL,
                credits_used BIGINT NOT NULL,
                PRIMARY KEY (provider_id, month_key)
            )
            """
        )
        connection.commit()


def reserve_tavily_credit(
    database_url: str,
    *,
    monthly_limit: int = TAVILY_MONTHLY_SAFETY_BUDGET,
    now: datetime | None = None,
) -> tuple[bool, int]:
    """Atomically reserve one basic-search credit across all devices."""
    if monthly_limit < 1:
        raise ValueError("Research monthly budget must be positive.")
    timestamp = now or datetime.now(timezone.utc)
    month_key = timestamp.astimezone(timezone.utc).strftime("%Y-%m")
    from app.database import connect_database

    with closing(connect_database(database_url)) as connection:
        row = connection.execute(
            """
            INSERT INTO research_usage_counters (provider_id, month_key, credits_used)
            VALUES ('tavily', ?, 1)
            ON CONFLICT (provider_id, month_key) DO UPDATE SET
                credits_used = research_usage_counters.credits_used + 1
            WHERE research_usage_counters.credits_used < ?
            RETURNING credits_used
            """,
            (month_key, monthly_limit),
        ).fetchone()
        connection.commit()
        if row is None:
            current = connection.execute(
                "SELECT credits_used FROM research_usage_counters WHERE provider_id = 'tavily' AND month_key = ?",
                (month_key,),
            ).fetchone()
            used = int(current["credits_used"]) if current else monthly_limit
            return False, used
        return True, int(row["credits_used"])


def exhaust_tavily_budget(
    database_url: str,
    *,
    monthly_limit: int = TAVILY_MONTHLY_SAFETY_BUDGET,
    now: datetime | None = None,
) -> None:
    """Fail closed for the rest of the month after an upstream quota/rate error."""
    timestamp = now or datetime.now(timezone.utc)
    month_key = timestamp.astimezone(timezone.utc).strftime("%Y-%m")
    from app.database import connect_database

    with closing(connect_database(database_url)) as connection:
        connection.execute(
            """
            INSERT INTO research_usage_counters (provider_id, month_key, credits_used)
            VALUES ('tavily', ?, ?)
            ON CONFLICT (provider_id, month_key) DO UPDATE SET
                credits_used = CASE
                    WHEN research_usage_counters.credits_used > excluded.credits_used
                    THEN research_usage_counters.credits_used
                    ELSE excluded.credits_used
                END
            """,
            (month_key, monthly_limit),
        )
        connection.commit()


class TavilyResearchClient:
    """Tavily basic search, disabled unless all free/no-payment safety flags are explicit."""

    def __init__(
        self,
        *,
        environ: dict[str, str] | None = None,
        client_factory: Callable[..., httpx.AsyncClient] = httpx.AsyncClient,
    ) -> None:
        self.environ = os.environ if environ is None else environ
        self.client_factory = client_factory

    @property
    def enabled(self) -> bool:
        required_flags = (
            "SUPERIA_TAVILY_APPROVED_FREE",
            "SUPERIA_TAVILY_NO_PAYMENT_METHOD",
            "SUPERIA_TAVILY_HARD_STOP",
            "SUPERIA_TAVILY_PAYG_DISABLED",
            "SUPERIA_TAVILY_DATA_POLICY_APPROVED",
        )
        return (
            all(self.environ.get(name, "").strip().lower() == "true" for name in required_flags)
            and bool(self.environ.get("SUPERIA_TAVILY_API_KEY", "").strip())
        )

    async def search(
        self,
        query: str,
        *,
        max_results: int = 5,
        topic: str = "general",
        time_range: str | None = None,
    ) -> dict[str, object]:
        if not self.enabled:
            raise ResearchUnavailable("Ricerca web gratuita non configurata.")
        if not isinstance(query, str) or not 3 <= len(query.strip()) <= 400:
            raise ValueError("La ricerca deve contenere da 3 a 400 caratteri.")
        if max_results < 1 or max_results > 5:
            raise ValueError("Il numero di risultati deve essere compreso tra 1 e 5.")
        if topic not in {"general", "news", "finance"}:
            raise ValueError("Categoria di ricerca non valida.")
        if time_range not in {None, "day", "week", "month", "year"}:
            raise ValueError("Intervallo temporale non valido.")

        payload: dict[str, object] = {
            "query": query.strip(),
            "search_depth": "basic",
            "topic": topic,
            "max_results": max_results,
            "include_answer": False,
            "include_raw_content": False,
            "include_images": False,
        }
        if time_range:
            payload["time_range"] = time_range

        headers = {
            "Authorization": "Bearer " + self.environ["SUPERIA_TAVILY_API_KEY"].strip(),
            "Content-Type": "application/json",
        }
        try:
            async with self.client_factory(timeout=httpx.Timeout(15.0, connect=5.0)) as client:
                async with client.stream("POST", TAVILY_ENDPOINT, headers=headers, json=payload) as response:
                    if response.status_code in {402, 429, 432, 433}:
                        raise ResearchQuotaExhausted("La quota gratuita di ricerca non è disponibile.")
                    if response.status_code < 200 or response.status_code >= 300:
                        raise ResearchUpstreamError("Il servizio di ricerca non è disponibile.")
                    chunks = bytearray()
                    async for chunk in response.aiter_bytes():
                        chunks.extend(chunk)
                        if len(chunks) > MAX_TAVILY_RESPONSE_BYTES:
                            raise ResearchUpstreamError("La risposta del servizio di ricerca è troppo grande.")
            data = json.loads(bytes(chunks).decode("utf-8"))
        except (ResearchQuotaExhausted, ResearchUpstreamError):
            raise
        except (httpx.HTTPError, UnicodeDecodeError, json.JSONDecodeError, ValueError) as exc:
            raise ResearchUpstreamError("La ricerca web non è riuscita.") from exc

        raw_results = data.get("results") if isinstance(data, dict) else None
        if not isinstance(raw_results, list):
            raise ResearchUpstreamError("Il servizio di ricerca ha restituito un formato non valido.")
        results: list[dict[str, object]] = []
        for item in raw_results[:max_results]:
            if not isinstance(item, dict):
                continue
            url = item.get("url")
            if not isinstance(url, str) or len(url) > 2048:
                continue
            parsed_url = urlsplit(url)
            if parsed_url.scheme != "https" or not parsed_url.hostname or parsed_url.username or parsed_url.password:
                continue
            title = item.get("title")
            content = item.get("content")
            score = item.get("score")
            score_value = float(score) if isinstance(score, (int, float)) else None
            if score_value is not None and not math.isfinite(score_value):
                score_value = None
            results.append({
                "title": title[:300] if isinstance(title, str) else "",
                "url": url,
                "content": content[:MAX_TAVILY_RESULT_TEXT] if isinstance(content, str) else "",
                "score": score_value,
            })
        return {"provider": "tavily", "query": query.strip(), "results": results}


class JinaReaderClient:
    """Keyless URL-to-text reader; public free tier is rate-limited by IP."""

    def __init__(
        self,
        *,
        environ: dict[str, str] | None = None,
        client_factory: Callable[..., httpx.AsyncClient] = httpx.AsyncClient,
        resolve_host: Callable[[str, int], list[str]] | None = None,
    ) -> None:
        self.environ = os.environ if environ is None else environ
        self.client_factory = client_factory
        self.resolve_host = resolve_host or self._resolve_host

    @staticmethod
    def _resolve_host(hostname: str, port: int) -> list[str]:
        return list({
            item[4][0]
            for item in socket.getaddrinfo(hostname, port, type=socket.SOCK_STREAM)
        })

    @property
    def enabled(self) -> bool:
        required_flags = (
            "SUPERIA_JINA_READER_APPROVED_FREE",
            "SUPERIA_JINA_READER_NO_API_KEY",
            "SUPERIA_JINA_READER_TERMS_APPROVED",
        )
        return all(self.environ.get(name, "").strip().lower() == "true" for name in required_flags)

    async def read(self, url: str) -> dict[str, object]:
        if not isinstance(url, str) or len(url) > 2048:
            raise ValueError("URL non valida.")
        parsed = urlsplit(url)
        hostname = (parsed.hostname or "").lower().rstrip(".")
        try:
            port = parsed.port
        except ValueError as exc:
            raise ValueError("Porta URL non valida.") from exc
        if (
            parsed.scheme != "https"
            or port not in {None, 443}
            or not hostname
            or parsed.username
            or parsed.password
            or hostname == "localhost"
            or hostname.endswith((".local", ".internal", ".localhost"))
        ):
            raise ValueError("È consentito soltanto un URL HTTPS pubblico.")
        try:
            address = ipaddress.ip_address(hostname)
        except ValueError:
            address = None
        if address is not None and not address.is_global:
            raise ValueError("Gli indirizzi IP non pubblici non sono consentiti.")

        # Jina fetches the target URL on behalf of this backend. Reject hostnames
        # that resolve to any non-global address, not just literal private IPs.
        try:
            resolved = await asyncio.wait_for(
                asyncio.to_thread(self.resolve_host, hostname, port or 443),
                timeout=5.0,
            )
        except (OSError, asyncio.TimeoutError) as exc:
            raise ValueError("Il dominio dell'URL non è risolvibile in modo sicuro.") from exc
        if not resolved:
            raise ValueError("Il dominio dell'URL non è risolvibile in modo sicuro.")
        try:
            if any(not ipaddress.ip_address(item).is_global for item in resolved):
                raise ValueError("Il dominio dell'URL risolve a un indirizzo non pubblico.")
        except ValueError as exc:
            if "non pubblico" in str(exc):
                raise
            raise ValueError("Il dominio dell'URL non è risolvibile in modo sicuro.") from exc

        endpoint = "https://r.jina.ai/" + url
        try:
            async with self.client_factory(
                timeout=httpx.Timeout(20.0, connect=5.0),
                follow_redirects=False,
            ) as client:
                async with client.stream("GET", endpoint, headers={"Accept": "text/plain"}) as response:
                    if response.status_code == 429:
                        raise ResearchQuotaExhausted("Il limite gratuito di lettura URL è temporaneamente esaurito.")
                    if response.status_code < 200 or response.status_code >= 300:
                        raise ResearchUpstreamError("La lettura dell'URL non è riuscita.")
                    chunks = bytearray()
                    async for chunk in response.aiter_bytes():
                        chunks.extend(chunk)
                        if len(chunks) > MAX_TAVILY_RESPONSE_BYTES:
                            raise ResearchUpstreamError("Il testo estratto supera il limite consentito.")
            content = bytes(chunks).decode("utf-8").strip()
        except (ResearchQuotaExhausted, ResearchUpstreamError):
            raise
        except (httpx.HTTPError, UnicodeDecodeError) as exc:
            raise ResearchUpstreamError("La lettura dell'URL non è riuscita.") from exc
        if not content:
            raise ResearchUpstreamError("La pagina non contiene testo leggibile.")
        return {"provider": "jina-reader", "url": url, "content": content}



OPENALEX_ENDPOINT = "https://api.openalex.org/works"
OPENALEX_DAILY_SAFETY_BUDGET = 80
MAX_OPENALEX_RESPONSE_BYTES = 64 * 1024


def reserve_openalex_request(
    database_url: str,
    *,
    daily_limit: int = OPENALEX_DAILY_SAFETY_BUDGET,
    now: datetime | None = None,
) -> tuple[bool, int]:
    """Atomically reserve one keyless OpenAlex request across all devices."""
    if daily_limit < 1:
        raise ValueError("OpenAlex daily budget must be positive.")
    timestamp = now or datetime.now(timezone.utc)
    day_key = timestamp.astimezone(timezone.utc).strftime("%Y-%m-%d")
    with closing(connect_database(database_url)) as connection:
        row = connection.execute(
            """
            INSERT INTO research_usage_counters (provider_id, month_key, credits_used)
            VALUES ('openalex', ?, 1)
            ON CONFLICT (provider_id, month_key) DO UPDATE SET
                credits_used = research_usage_counters.credits_used + 1
            WHERE research_usage_counters.credits_used < ?
            RETURNING credits_used
            """,
            (day_key, daily_limit),
        ).fetchone()
        connection.commit()
        if row is None:
            current = connection.execute(
                "SELECT credits_used FROM research_usage_counters WHERE provider_id = 'openalex' AND month_key = ?",
                (day_key,),
            ).fetchone()
            used = int(current["credits_used"]) if current else daily_limit
            return False, used
        return True, int(row["credits_used"])


def exhaust_openalex_budget(
    database_url: str,
    *,
    daily_limit: int = OPENALEX_DAILY_SAFETY_BUDGET,
    now: datetime | None = None,
) -> None:
    """Stop keyless OpenAlex requests for the UTC day after an upstream quota response."""
    timestamp = now or datetime.now(timezone.utc)
    day_key = timestamp.astimezone(timezone.utc).strftime("%Y-%m-%d")
    with closing(connect_database(database_url)) as connection:
        connection.execute(
            """
            INSERT INTO research_usage_counters (provider_id, month_key, credits_used)
            VALUES ('openalex', ?, ?)
            ON CONFLICT (provider_id, month_key) DO UPDATE SET
                credits_used = CASE
                    WHEN research_usage_counters.credits_used > excluded.credits_used
                    THEN research_usage_counters.credits_used
                    ELSE excluded.credits_used
                END
            """,
            (day_key, daily_limit),
        )
        connection.commit()


class OpenAlexResearchClient:
    """Keyless scholarly metadata search; never sends or accepts a billing credential."""

    def __init__(
        self,
        *,
        client_factory: Callable[..., httpx.AsyncClient] = httpx.AsyncClient,
    ) -> None:
        self.client_factory = client_factory

    async def search(self, query: str, *, max_results: int = 5) -> dict[str, object]:
        if not isinstance(query, str) or not 3 <= len(query.strip()) <= 300:
            raise ValueError("La ricerca scientifica deve contenere da 3 a 300 caratteri.")
        if max_results < 1 or max_results > 5:
            raise ValueError("Il numero di risultati deve essere compreso tra 1 e 5.")
        params = {
            "search": query.strip(),
            "per-page": str(max_results),
            "select": "id,doi,title,publication_year,authorships,primary_location,open_access,cited_by_count",
        }
        try:
            async with self.client_factory(
                timeout=httpx.Timeout(15.0, connect=5.0),
                follow_redirects=False,
            ) as client:
                async with client.stream(
                    "GET",
                    OPENALEX_ENDPOINT,
                    params=params,
                    headers={"Accept": "application/json"},
                ) as response:
                    if response.status_code == 429:
                        raise ResearchQuotaExhausted("Il limite gratuito giornaliero di ricerca scientifica è stato raggiunto.")
                    if response.status_code < 200 or response.status_code >= 300:
                        raise ResearchUpstreamError("La ricerca scientifica non è disponibile.")
                    chunks = bytearray()
                    async for chunk in response.aiter_bytes():
                        chunks.extend(chunk)
                        if len(chunks) > MAX_OPENALEX_RESPONSE_BYTES:
                            raise ResearchUpstreamError("La risposta scientifica supera il limite consentito.")
            payload = json.loads(bytes(chunks).decode("utf-8"))
        except (ResearchQuotaExhausted, ResearchUpstreamError):
            raise
        except (httpx.HTTPError, UnicodeDecodeError, json.JSONDecodeError) as exc:
            raise ResearchUpstreamError("La ricerca scientifica non è riuscita.") from exc

        raw_results = payload.get("results") if isinstance(payload, dict) else None
        if not isinstance(raw_results, list):
            raise ResearchUpstreamError("La risposta scientifica non contiene risultati validi.")
        results = []
        for item in raw_results[:max_results]:
            if not isinstance(item, dict):
                continue
            authors = []
            raw_authorships = item.get("authorships")
            if not isinstance(raw_authorships, list):
                raw_authorships = []
            for authorship in raw_authorships[:5]:
                author = authorship.get("author") if isinstance(authorship, dict) else None
                name = author.get("display_name") if isinstance(author, dict) else None
                if isinstance(name, str) and name.strip():
                    authors.append(name.strip()[:120])
            location = item.get("primary_location") or {}
            if not isinstance(location, dict):
                location = {}
            landing_url = location.get("landing_page_url")
            pdf_url = location.get("pdf_url")
            open_access = item.get("open_access") or {}
            if not isinstance(open_access, dict):
                open_access = {}
            results.append({
                "id": str(item.get("id", ""))[:300],
                "doi": str(item.get("doi", ""))[:300],
                "title": str(item.get("title", ""))[:500],
                "publication_year": item.get("publication_year"),
                "authors": authors,
                "open_access": bool(open_access.get("is_oa", False)),
                "landing_page_url": landing_url if isinstance(landing_url, str) and landing_url.startswith("https://") else None,
                "pdf_url": pdf_url if isinstance(pdf_url, str) and pdf_url.startswith("https://") else None,
                "cited_by_count": item.get("cited_by_count") if isinstance(item.get("cited_by_count"), int) else 0,
            })
        return {"provider": "openalex", "results": results}


CROSSREF_ENDPOINT = "https://api.crossref.org/works"
WIKIPEDIA_API_ENDPOINT = "https://it.wikipedia.org/w/api.php"
MAX_OPEN_REFERENCE_RESPONSE_BYTES = 64 * 1024


class CrossrefResearchClient:
    """Anonymous Crossref metadata search; public pool only, no account or API key."""

    def __init__(self, *, client_factory: Callable = httpx.AsyncClient) -> None:
        self.client_factory = client_factory

    async def search(self, query: str, max_results: int = 5) -> dict[str, object]:
        if not isinstance(query, str) or not 3 <= len(query.strip()) <= 300:
            raise ValueError("La ricerca bibliografica deve contenere da 3 a 300 caratteri.")
        if not 1 <= max_results <= 5:
            raise ValueError("Il numero di risultati deve essere compreso tra 1 e 5.")
        params = {
            "query.bibliographic": query.strip(),
            "rows": str(max_results),
            "select": "DOI,title,author,published,container-title,type,is-referenced-by-count,URL",
        }
        try:
            async with self.client_factory(
                timeout=httpx.Timeout(15.0, connect=5.0), follow_redirects=False
            ) as client:
                async with client.stream(
                    "GET", CROSSREF_ENDPOINT, params=params,
                    headers={
                        "Accept": "application/json",
                        "User-Agent": "SuperIA/0.1 (https://github.com/damianoavvocato-star/SuperIA)",
                    },
                ) as response:
                    if response.status_code == 429:
                        raise ResearchQuotaExhausted("Crossref ha chiesto di rallentare le richieste.")
                    if response.status_code < 200 or response.status_code >= 300:
                        raise ResearchUpstreamError("Crossref non è disponibile.")
                    body = bytearray()
                    async for chunk in response.aiter_bytes():
                        body.extend(chunk)
                        if len(body) > MAX_OPEN_REFERENCE_RESPONSE_BYTES:
                            raise ResearchUpstreamError("La risposta bibliografica supera il limite consentito.")
            payload = json.loads(bytes(body).decode("utf-8"))
        except (ResearchQuotaExhausted, ResearchUpstreamError):
            raise
        except (httpx.HTTPError, UnicodeDecodeError, json.JSONDecodeError) as exc:
            raise ResearchUpstreamError("La ricerca Crossref non è riuscita.") from exc
        message = payload.get("message", {}) if isinstance(payload, dict) else {}
        items = message.get("items", []) if isinstance(message, dict) else []
        results = []
        for item in items[:max_results] if isinstance(items, list) else []:
            if not isinstance(item, dict):
                continue
            authors = []
            for author in (item.get("author") or [])[:5]:
                if isinstance(author, dict):
                    name = " ".join(part for part in (author.get("given"), author.get("family")) if isinstance(part, str))
                    if name.strip():
                        authors.append(name.strip()[:120])
            published = item.get("published", {})
            date_parts = published.get("date-parts", []) if isinstance(published, dict) else []
            year = date_parts[0][0] if date_parts and isinstance(date_parts[0], list) and date_parts[0] else None
            doi = item.get("DOI")
            results.append({
                "title": (item.get("title") or [""])[0][:500] if isinstance(item.get("title"), list) else "",
                "doi": doi[:300] if isinstance(doi, str) else "",
                "year": year if isinstance(year, int) else None,
                "authors": authors,
                "publication": (item.get("container-title") or [""])[0][:250] if isinstance(item.get("container-title"), list) else "",
                "type": str(item.get("type", ""))[:80],
                "cited_by_count": item.get("is-referenced-by-count") if isinstance(item.get("is-referenced-by-count"), int) else 0,
                "url": item.get("URL") if isinstance(item.get("URL"), str) and item["URL"].startswith("https://") else None,
            })
        return {"provider": "crossref", "results": results}


class WikipediaResearchClient:
    """Italian Wikipedia public API search with a compliant identifying User-Agent."""

    def __init__(self, *, client_factory: Callable = httpx.AsyncClient) -> None:
        self.client_factory = client_factory

    async def search(self, query: str, max_results: int = 5) -> dict[str, object]:
        if not isinstance(query, str) or not 2 <= len(query.strip()) <= 300:
            raise ValueError("La ricerca Wikipedia deve contenere da 2 a 300 caratteri.")
        if not 1 <= max_results <= 5:
            raise ValueError("Il numero di risultati deve essere compreso tra 1 e 5.")
        params = {
            "action": "query", "format": "json", "formatversion": "2",
            "generator": "search", "gsrsearch": query.strip(),
            "gsrnamespace": "0", "gsrlimit": str(max_results),
            "prop": "extracts|info", "inprop": "url",
            "exintro": "1", "explaintext": "1", "exchars": "1800",
        }
        try:
            async with self.client_factory(
                timeout=httpx.Timeout(15.0, connect=5.0), follow_redirects=False
            ) as client:
                async with client.stream(
                    "GET", WIKIPEDIA_API_ENDPOINT, params=params,
                    headers={
                        "Accept": "application/json",
                        "User-Agent": "SuperIA/0.1 (https://github.com/damianoavvocato-star/SuperIA)",
                    },
                ) as response:
                    if response.status_code == 429:
                        raise ResearchQuotaExhausted("Wikipedia ha chiesto di rallentare le richieste.")
                    if response.status_code < 200 or response.status_code >= 300:
                        raise ResearchUpstreamError("Wikipedia non è disponibile.")
                    body = bytearray()
                    async for chunk in response.aiter_bytes():
                        body.extend(chunk)
                        if len(body) > MAX_OPEN_REFERENCE_RESPONSE_BYTES:
                            raise ResearchUpstreamError("La risposta Wikipedia supera il limite consentito.")
            payload = json.loads(bytes(body).decode("utf-8"))
        except (ResearchQuotaExhausted, ResearchUpstreamError):
            raise
        except (httpx.HTTPError, UnicodeDecodeError, json.JSONDecodeError) as exc:
            raise ResearchUpstreamError("La ricerca Wikipedia non è riuscita.") from exc
        pages = payload.get("query", {}).get("pages", []) if isinstance(payload, dict) else []
        results = []
        if isinstance(pages, list):
            for page in pages[:max_results]:
                if not isinstance(page, dict):
                    continue
                title = page.get("title")
                page_url = page.get("fullurl")
                results.append({
                    "title": title[:300] if isinstance(title, str) else "",
                    "url": page_url if isinstance(page_url, str) and page_url.startswith("https://") else None,
                    "extract": page.get("extract", "")[:1800] if isinstance(page.get("extract"), str) else "",
                })
        return {"provider": "wikipedia", "results": results}


ARXIV_ENDPOINT = "https://export.arxiv.org/api/query"
MAX_ARXIV_RESPONSE_BYTES = 64 * 1024


class ArxivResearchClient:
    """arXiv legacy Atom API; public metadata only, serial calls at >=3-second intervals."""

    def __init__(self, *, client_factory: Callable = httpx.AsyncClient) -> None:
        self.client_factory = client_factory

    async def search(self, query: str, max_results: int = 5) -> dict[str, object]:
        if not isinstance(query, str) or not 3 <= len(query.strip()) <= 300:
            raise ValueError("La ricerca arXiv deve contenere da 3 a 300 caratteri.")
        if not 1 <= max_results <= 5:
            raise ValueError("Il numero di risultati deve essere compreso tra 1 e 5.")
        params = {
            "search_query": f"all:{query.strip()}",
            "start": "0",
            "max_results": str(max_results),
            "sortBy": "relevance",
            "sortOrder": "descending",
        }
        try:
            async with self.client_factory(
                timeout=httpx.Timeout(20.0, connect=5.0), follow_redirects=False
            ) as client:
                async with client.stream(
                    "GET", ARXIV_ENDPOINT, params=params,
                    headers={
                        "Accept": "application/atom+xml",
                        "User-Agent": "SuperIA/0.1 (https://github.com/damianoavvocato-star/SuperIA)",
                    },
                ) as response:
                    if response.status_code == 429:
                        raise ResearchQuotaExhausted("arXiv ha chiesto di rallentare le richieste.")
                    if response.status_code < 200 or response.status_code >= 300:
                        raise ResearchUpstreamError("arXiv non è disponibile.")
                    body = bytearray()
                    async for chunk in response.aiter_bytes():
                        body.extend(chunk)
                        if len(body) > MAX_ARXIV_RESPONSE_BYTES:
                            raise ResearchUpstreamError("La risposta arXiv supera il limite consentito.")
            raw_xml = bytes(body)
            upper_xml = raw_xml.upper()
            if b"<!DOCTYPE" in upper_xml or b"<!ENTITY" in upper_xml:
                raise ResearchUpstreamError("La risposta arXiv contiene dichiarazioni XML non consentite.")
            import xml.etree.ElementTree as ET
            root = ET.fromstring(raw_xml)
        except (ResearchQuotaExhausted, ResearchUpstreamError):
            raise
        except (httpx.HTTPError, UnicodeDecodeError, ValueError) as exc:
            raise ResearchUpstreamError("La ricerca arXiv non è riuscita.") from exc
        except Exception as exc:
            # ElementTree parse failures are intentionally normalized for the API client.
            if exc.__class__.__module__ == "xml.etree.ElementTree":
                raise ResearchUpstreamError("La risposta arXiv non è XML Atom valido.") from exc
            raise
        ns = {"atom": "http://www.w3.org/2005/Atom"}
        results = []
        for entry in root.findall("atom:entry", ns)[:max_results]:
            title = " ".join((entry.findtext("atom:title", default="", namespaces=ns)).split())
            summary = " ".join((entry.findtext("atom:summary", default="", namespaces=ns)).split())
            authors = [
                " ".join((author.findtext("atom:name", default="", namespaces=ns)).split())[:120]
                for author in entry.findall("atom:author", ns)[:5]
            ]
            published = entry.findtext("atom:published", default="", namespaces=ns)
            entry_id = entry.findtext("atom:id", default="", namespaces=ns)
            abstract_url = next(
                (link.attrib.get("href") for link in entry.findall("atom:link", ns)
                 if link.attrib.get("rel") == "alternate"
                 and isinstance(link.attrib.get("href"), str)
                 and link.attrib["href"].startswith("https://")),
                entry_id if entry_id.startswith("https://") else None,
            )
            results.append({
                "title": title[:500],
                "summary": summary[:2400],
                "authors": [author for author in authors if author],
                "published": published[:40],
                "url": abstract_url,
                "arxiv_id": entry_id.rsplit("/", 1)[-1][:80] if entry_id else "",
            })
        return {"provider": "arxiv", "results": results}
