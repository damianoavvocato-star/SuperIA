import asyncio
import hmac
import json
import os
from functools import lru_cache

from fastapi import Depends, FastAPI, Header, HTTPException, Query
from fastapi.responses import JSONResponse, RedirectResponse, Response, StreamingResponse
from fastapi.security import HTTPAuthorizationCredentials, HTTPBearer
from pydantic import BaseModel, Field

from app.device_auth import device_id_for_token, initialize_auth_store, issue_device_token, revoke_device_token, rotate_device_token
from app.providers.free_router import FreeOnlyRouter, NoFreeProviderAvailable
from app.providers.fish_audio import FishAudioDisabled, FishAudioTTS, FishAudioUpstreamError
from app.providers.openrouter_device import OpenRouterDeviceAdapter
from app.chat_requests import claim_chat_request, complete_chat_request, fail_chat_request, initialize_chat_request_store, refresh_chat_request_lease, request_payload_hash
from app.schemas import ChatRequest
from app.database import connect_database, validate_deployment_database_url
from app.rate_limits import consume_rate_limit, initialize_rate_limit_store, prune_rate_limit_store
from app.research import (
    ResearchQuotaExhausted,
    ResearchUnavailable,
    ResearchUpstreamError,
    JinaReaderClient,
    OpenAlexResearchClient,
    CrossrefResearchClient,
    WikipediaResearchClient,
    ArxivResearchClient,
    TavilyResearchClient,
    exhaust_openalex_budget,
    exhaust_tavily_budget,
    initialize_research_usage_store,
    reserve_openalex_request,
    reserve_tavily_credit,
)
from app.provider_credentials import (
    delete_provider_credential,
    has_provider_credential,
    initialize_provider_credential_store,
)
from app.provider_oauth import (
    ProviderOAuthError,
    complete_openrouter_authorization,
    create_openrouter_authorization,
    initialize_provider_oauth_store,
)
from app.weather import OpenMeteoWeatherClient, WeatherLocationNotFound, WeatherUnavailable
from app.news import GdeltNewsClient, NewsUnavailable, NewsUpstreamError
from app.traffic import CcissTrafficClient, TrafficFeedInvalid, TrafficUnavailable
from app.provider_probe_state import (
    has_fresh_provider_probe,
    initialize_provider_probe_store,
    invalidate_provider_probes,
    record_provider_probe,
)

MAX_API_BODY_BYTES = 2 * 1024 * 1024
MAX_CHAT_RESPONSE_BYTES = 128 * 1024
SSE_HEARTBEAT_SECONDS = 15
CHAT_RATE_LIMIT_PER_MINUTE = 30
CHAT_RATE_LIMIT_WINDOW_SECONDS = 60
RESEARCH_RATE_LIMIT_PER_MINUTE = 10
RESEARCH_RATE_LIMIT_WINDOW_SECONDS = 60


class RequestBodyTooLarge(Exception):
    """Raised when a streamed API request exceeds the configured body limit."""


class RequestBodyLimitMiddleware:
    """Hard cap API request bodies, including requests without Content-Length."""

    def __init__(self, app, max_body_bytes: int = MAX_API_BODY_BYTES) -> None:
        self.app = app
        self.max_body_bytes = max_body_bytes

    async def __call__(self, scope, receive, send) -> None:
        if scope["type"] != "http" or not scope.get("path", "").startswith("/api/v1/"):
            await self.app(scope, receive, send)
            return
        raw_length = dict(scope.get("headers", [])).get(b"content-length")
        if raw_length:
            try:
                if int(raw_length) > self.max_body_bytes:
                    await JSONResponse(status_code=413, content={"detail": "Richiesta troppo grande."})(scope, receive, send)
                    return
            except ValueError:
                await JSONResponse(status_code=400, content={"detail": "Header Content-Length non valido."})(scope, receive, send)
                return
        received_bytes = 0

        async def limited_receive():
            nonlocal received_bytes
            message = await receive()
            if message["type"] == "http.request":
                received_bytes += len(message.get("body", b""))
                if received_bytes > self.max_body_bytes:
                    raise RequestBodyTooLarge
            return message

        try:
            await self.app(scope, limited_receive, send)
        except RequestBodyTooLarge:
            await JSONResponse(status_code=413, content={"detail": "Richiesta troppo grande."})(scope, receive, send)


class FishAudioTTSRequest(BaseModel):
    text: str = Field(min_length=1, max_length=5000)
    voice_id: str = Field(min_length=1, max_length=160)
    language: str = Field(default="it", min_length=2, max_length=12, pattern="^[a-zA-Z]{2,3}(-[a-zA-Z0-9]{2,8})*$")


class PairDeviceRequest(BaseModel):
    pairing_code: str = Field(min_length=16, max_length=256)
    device_name: str = Field(min_length=1, max_length=80)


class RevokeDeviceRequest(BaseModel):
    device_id: str = Field(min_length=36, max_length=36)


class ResearchSearchRequest(BaseModel):
    query: str = Field(min_length=3, max_length=400)
    max_results: int = Field(default=5, ge=1, le=5)
    topic: str = Field(default="general", pattern="^(general|news|finance)$")
    time_range: str | None = Field(default=None, pattern="^(day|week|month|year)$")

class ResearchReadRequest(BaseModel):
    url: str = Field(min_length=12, max_length=2048)


class ResearchScholarlyRequest(BaseModel):
    query: str = Field(min_length=3, max_length=300)
    max_results: int = Field(default=5, ge=1, le=5)


class ResearchReferenceRequest(BaseModel):
    query: str = Field(min_length=2, max_length=300)
    max_results: int = Field(default=5, ge=1, le=5)


class ResearchArxivRequest(BaseModel):
    query: str = Field(min_length=3, max_length=300)
    max_results: int = Field(default=5, ge=1, le=5)


class WeatherRequest(BaseModel):
    location: str = Field(min_length=2, max_length=120)


class NewsSearchRequest(BaseModel):
    query: str = Field(min_length=3, max_length=300)
    max_results: int = Field(default=5, ge=1, le=5)
    timespan: str = Field(default="1day", pattern="^(1day|3days|1week)$")


class TrafficSearchRequest(BaseModel):
    query: str = Field(min_length=2, max_length=150)
    max_results: int = Field(default=20, ge=1, le=30)


app = FastAPI(
    title="SuperIA API",
    version="0.4.0",
    description="Router online free-only con associazione dispositivi e token revocabili.",
)
app.add_middleware(RequestBodyLimitMiddleware, max_body_bytes=MAX_API_BODY_BYTES)


def get_fish_audio_tts() -> FishAudioTTS:
    """Return the opt-in Fish Audio adapter; disabled unless server flags are explicit."""
    return FishAudioTTS()


def get_research_client() -> TavilyResearchClient:
    """Create the optional research client; disabled unless all free-plan gates are explicit."""
    return TavilyResearchClient()


def get_jina_reader_client() -> JinaReaderClient:
    """Return the keyless public URL reader client."""
    return JinaReaderClient()


def get_openalex_client() -> OpenAlexResearchClient:
    """Return the keyless scholarly metadata search client."""
    return OpenAlexResearchClient()


def get_crossref_client() -> CrossrefResearchClient:
    """Return Crossref's anonymous public metadata client; never uses paid Plus."""
    return CrossrefResearchClient()


def get_wikipedia_client() -> WikipediaResearchClient:
    """Return the public Italian Wikipedia API client."""
    return WikipediaResearchClient()


def get_arxiv_client() -> ArxivResearchClient:
    """Return the public arXiv Atom metadata client."""
    return ArxivResearchClient()


def get_weather_client() -> OpenMeteoWeatherClient:
    """Return the keyless Open-Meteo weather client."""
    return OpenMeteoWeatherClient()


def get_gdelt_news_client() -> GdeltNewsClient:
    """Return the public GDELT news client; no API key or account required."""
    return GdeltNewsClient()


def get_cciss_traffic_client() -> CcissTrafficClient:
    """Return the official public CCISS traffic RSS client; no API key required."""
    return CcissTrafficClient()


@lru_cache(maxsize=1)
def get_provider() -> FreeOnlyRouter:
    """Reuse router state within a warm serverless instance."""
    return FreeOnlyRouter()


_bearer_scheme = HTTPBearer(auto_error=False)


def _required_secret(name: str) -> str:
    value = os.environ.get(name, "").strip()
    if not value:
        raise HTTPException(status_code=503, detail=f"Configurazione server mancante: {name}.")
    return value


def _auth_database_path() -> str:
    # Platform runtime is authoritative: custom settings must never downgrade Vercel
    # Preview/Production to development and permit ephemeral SQLite.
    vercel_runtime = os.environ.get("VERCEL", "").strip() == "1"
    vercel_env = os.environ.get("VERCEL_ENV", "").strip().lower()
    configured_environment = os.environ.get("SUPERIA_ENVIRONMENT", "").strip().lower()
    if vercel_runtime:
        environment = "staging" if vercel_env == "preview" else "production"
    else:
        environment = configured_environment or "development"

    database_url = os.environ.get("SUPERIA_DATABASE_URL", "").strip()
    try:
        validate_deployment_database_url(database_url, environment, "SUPERIA_DATABASE_URL")
    except ValueError as exc:
        raise HTTPException(status_code=503, detail=str(exc)) from exc
    return database_url or _required_secret("SUPERIA_AUTH_DB")


async def require_api_token(
    credentials: HTTPAuthorizationCredentials | None = Depends(_bearer_scheme),
) -> str:
    if not credentials or not credentials.credentials:
        raise HTTPException(status_code=401, detail="Token dispositivo mancante o non valido.")
    device_id = device_id_for_token(_auth_database_path(), credentials.credentials)
    if not device_id:
        raise HTTPException(status_code=401, detail="Token dispositivo scaduto, revocato o non valido.")
    return device_id


async def require_admin_token(
    credentials: HTTPAuthorizationCredentials | None = Depends(_bearer_scheme),
) -> None:
    expected = _required_secret("SUPERIA_ADMIN_TOKEN")
    supplied = credentials.credentials if credentials else ""
    if not supplied or not hmac.compare_digest(supplied, expected):
        raise HTTPException(status_code=401, detail="Credenziale amministratore non valida.")


@app.get("/health", tags=["system"])
async def health() -> dict[str, str]:
    return {"status": "ok", "project": "SuperIA"}



@app.get("/api/v1/readiness", tags=["system"])
async def readiness(_: None = Depends(require_admin_token)) -> JSONResponse:
    """Admin-only readiness details; never returns URLs, credentials, or provider identifiers."""
    database_status = "unavailable"
    device_auth_status = "not_checked"
    provider_configuration = "not_checked"
    upstream_provider_probe = "not_confirmed"
    chat_idempotency = "not_configured"
    shared_stores = "unavailable"

    try:
        database_url = _auth_database_path()
        with connect_database(database_url) as connection:
            connection.execute("SELECT 1").fetchone()
            database_status = "ok"
        # Provision authentication schema only in this protected admin maintenance path.
        initialize_auth_store(database_url)
        try:
            with connect_database(database_url) as connection:
                connection.execute("SELECT COUNT(*) FROM device_tokens").fetchone()
                device_auth_status = "ok"
        except Exception:
            device_auth_status = "schema_missing"
        try:
            initialize_rate_limit_store(database_url)
            initialize_provider_probe_store(database_url)
            initialize_research_usage_store(database_url)
            prune_rate_limit_store(database_url)
            shared_stores = "ok"
        except Exception:
            shared_stores = "unavailable"
    except Exception:
        database_status = "unavailable"
        device_auth_status = "not_checked"

    if database_status == "ok":
        idempotency_secret = os.environ.get("SUPERIA_CHAT_IDEMPOTENCY_KEY", "").strip()
        if len(idempotency_secret) >= 32:
            try:
                initialize_chat_request_store(database_url)
                chat_idempotency = "ok"
            except Exception:
                chat_idempotency = "unavailable"

        try:
            provider_states = get_provider().provider_status()
            has_configured_provider = any(item.get("enabled") is True for item in provider_states)
            has_available_provider = any(item.get("available") is True for item in provider_states)
            if has_available_provider:
                # Local configuration/cooldown state is not proof that the upstream
                # provider accepts credentials or still has free quota.
                provider_configuration = "configured_not_probed"
            elif has_configured_provider:
                provider_configuration = "configured_but_unavailable"
            else:
                provider_configuration = "none_configured"

            # A successful admin probe is persisted against the exact active
            # provider/model/endpoint/key fingerprint and expires after 15 minutes.
            if has_available_provider:
                available_ids = {
                    str(item.get("id"))
                    for item in provider_states
                    if item.get("available") is True
                }
                for config in get_provider().configured_providers():
                    if config.provider_id not in available_ids:
                        continue
                    fingerprint = get_provider().probe_fingerprint(
                        config.provider_id, config.model
                    )
                    if has_fresh_provider_probe(
                        database_url,
                        config.provider_id,
                        config.model,
                        fingerprint,
                    ):
                        upstream_provider_probe = "fresh_probe_passed"
                        break

        except Exception:
            provider_configuration = "invalid_or_unavailable"

    ready = (
        database_status == "ok"
        and device_auth_status == "ok"
        and chat_idempotency == "ok"
        and shared_stores == "ok"
        and provider_configuration == "configured_not_probed"
        and upstream_provider_probe == "fresh_probe_passed"
    )
    return JSONResponse(
        status_code=200 if ready else 503,
        content={
            "status": "ready" if ready else "degraded",
            "process": "ok",
            "database": database_status,
            "device_auth": device_auth_status,
            "chat_idempotency": chat_idempotency,
            "shared_stores": shared_stores,
            "provider_configuration": provider_configuration,
            "upstream_provider_probe": upstream_provider_probe,
        },
    )



@app.post("/api/v1/admin/provider-probe", tags=["system"])
async def provider_probe(
    _: None = Depends(require_admin_token),
    provider: FreeOnlyRouter = Depends(get_provider),
) -> JSONResponse:
    """Explicitly send one minimal upstream request; this consumes provider quota."""
    try:
        result = await provider.chat([{
            "role": "user",
            "content": "Rispondi esclusivamente con: OK",
        }])
        content = result.get("content") if isinstance(result, dict) else None
        provider_id = result.get("provider") if isinstance(result, dict) else None
        model = result.get("model") if isinstance(result, dict) else None
        fingerprint_fn = getattr(provider, "probe_fingerprint", None)
        if (
            not isinstance(content, str) or not content.strip()
            or not isinstance(provider_id, str) or not provider_id
            or not isinstance(model, str) or not model
            or not callable(fingerprint_fn)
        ):
            raise ValueError("La risposta del provider non contiene un'identità verificabile.")
        fingerprint = fingerprint_fn(provider_id, model)
        if not isinstance(fingerprint, str) or not fingerprint:
            raise ValueError("Configurazione provider non più valida.")
        record_provider_probe(
            _auth_database_path(), provider_id, model, fingerprint
        )
        return JSONResponse(status_code=200, content={
            "status": "responding",
            "probe": "passed",
            "valid_for_seconds": 900,
            "quota_note": "Una richiesta di prova è stata inviata al provider configurato.",
        })
    except NoFreeProviderAvailable:
        try:
            invalidate_provider_probes(_auth_database_path())
        except Exception:
            pass
        return JSONResponse(status_code=503, content={
            "status": "unavailable",
            "probe": "failed",
            "detail": "Nessun provider gratuito disponibile per la prova.",
        })
    except Exception:
        try:
            invalidate_provider_probes(_auth_database_path())
        except Exception:
            pass
        return JSONResponse(status_code=503, content={
            "status": "unavailable",
            "probe": "failed",
            "detail": "La prova del provider non è riuscita.",
        })


@app.post("/api/v1/device/pair", tags=["devices"])
async def pair_device(request: PairDeviceRequest) -> dict[str, object]:
    # Do not expose pairing until a shared gateway/WAF rate limit is explicitly confirmed.
    edge_limit = os.environ.get("SUPERIA_PAIRING_EDGE_RATE_LIMIT_CONFIRMED", "").strip().lower()
    if edge_limit != "true":
        raise HTTPException(status_code=503, detail="Associazione temporaneamente disabilitata: protezione anti-abuso non confermata.")
    expected = _required_secret("SUPERIA_PAIRING_CODE")
    if not hmac.compare_digest(request.pairing_code, expected):
        raise HTTPException(status_code=401, detail="Codice di associazione non valido.")
    return issue_device_token(_auth_database_path(), request.device_name)


@app.post("/api/v1/device/revoke", tags=["devices"])
async def revoke_device(
    request: RevokeDeviceRequest,
    _: None = Depends(require_admin_token),
) -> dict[str, bool]:
    revoked = revoke_device_token(_auth_database_path(), request.device_id)
    if not revoked:
        raise HTTPException(status_code=404, detail="Dispositivo non trovato o già revocato.")
    return {"revoked": True}


@app.post("/api/v1/device/rotate", tags=["devices"])
async def rotate_current_device_token(
    credentials: HTTPAuthorizationCredentials | None = Depends(_bearer_scheme),
    device_id: str = Depends(require_api_token),
) -> dict[str, object]:
    current_token = credentials.credentials if credentials else ""
    rotated = rotate_device_token(_auth_database_path(), device_id, current_token)
    if not rotated:
        raise HTTPException(status_code=401, detail="Token dispositivo scaduto o non più attivo; associa nuovamente il dispositivo.")
    return rotated


@app.post("/api/v1/device/revoke-self", tags=["devices"])
async def revoke_current_device_token(
    device_id: str = Depends(require_api_token),
) -> dict[str, bool]:
    revoked = revoke_device_token(_auth_database_path(), device_id)
    if not revoked:
        raise HTTPException(status_code=401, detail="Dispositivo già revocato o non più attivo.")
    return {"revoked": True}


@app.post("/api/v1/providers/openrouter/connect", tags=["providers"])
async def connect_openrouter(
    device_id: str = Depends(require_api_token),
) -> dict[str, object]:
    """Start official OpenRouter PKCE; the authorization URL contains no secret."""
    callback_url = os.environ.get("SUPERIA_OPENROUTER_CALLBACK_URL", "").strip()
    if not callback_url:
        raise HTTPException(status_code=503, detail="Collegamento OpenRouter non configurato.")
    database_url = _auth_database_path()
    try:
        initialize_provider_credential_store(database_url)
        initialize_provider_oauth_store(database_url)
        return create_openrouter_authorization(database_url, device_id, callback_url)
    except ProviderOAuthError as exc:
        raise HTTPException(status_code=503, detail=str(exc)) from exc
    except Exception as exc:
        raise HTTPException(status_code=503, detail="Collegamento OpenRouter temporaneamente non disponibile.") from exc


@app.get("/api/v1/providers/openrouter/callback", tags=["providers"])
async def openrouter_callback(
    code: str | None = Query(default=None, min_length=1, max_length=512),
    state: str | None = Query(default=None, min_length=32, max_length=256),
    error: str | None = Query(default=None, max_length=128),
) -> RedirectResponse:
    """Handle approval, denial, or malformed callbacks without exposing OAuth data."""
    if error is not None:
        return RedirectResponse(
            url="superia://oauth/openrouter?status=cancelled",
            status_code=303,
        )
    if not code or not state:
        return RedirectResponse(
            url="superia://oauth/openrouter?status=failed",
            status_code=303,
        )
    try:
        await complete_openrouter_authorization(_auth_database_path(), state, code)
    except ProviderOAuthError:
        return RedirectResponse(
            url="superia://oauth/openrouter?status=failed",
            status_code=303,
        )
    except Exception:
        return RedirectResponse(
            url="superia://oauth/openrouter?status=failed",
            status_code=303,
        )
    return RedirectResponse(
        url="superia://oauth/openrouter?status=connected",
        status_code=303,
    )


@app.get("/api/v1/providers/openrouter/status", tags=["providers"])
async def openrouter_status(
    device_id: str = Depends(require_api_token),
) -> dict[str, object]:
    try:
        database_url = _auth_database_path()
        initialize_provider_credential_store(database_url)
        connected = has_provider_credential(
            database_url, device_id, "openrouter"
        )
    except Exception as exc:
        raise HTTPException(status_code=503, detail="Stato collegamento non disponibile.") from exc
    return {"provider": "openrouter", "connected": connected, "free_models_only": True}


@app.delete("/api/v1/providers/openrouter/connect", tags=["providers"])
async def disconnect_openrouter(
    device_id: str = Depends(require_api_token),
) -> dict[str, object]:
    try:
        database_url = _auth_database_path()
        initialize_provider_credential_store(database_url)
        deleted = delete_provider_credential(
            database_url, device_id, "openrouter"
        )
    except Exception as exc:
        raise HTTPException(status_code=503, detail="Disconnessione non disponibile.") from exc
    return {"provider": "openrouter", "disconnected": True}


@app.get("/api/v1/capabilities", tags=["system"])
async def capabilities(
    _: None = Depends(require_api_token),
    provider: FreeOnlyRouter = Depends(get_provider),
) -> dict[str, object]:
    configured = await provider.list_models()
    return {
        "project": "SuperIA",
        "version": "0.4.0",
        "mode": "online-free-only",
        "modules": {
            "assistant": "online-free-only",
            "images": "planned",
            "video": "planned",
            "audio": "planned",
            "coding": "planned",
            "research": "partially-implemented",
            "weather": "open-meteo-keyless-private-use",
            "news": "gdelt-keyless-public-api",
            "traffic": "cciss-official-public-rss",
            "agents": "planned",
        },
        "research_modules": {
            "web_search": "optional-free-tier",
            "url_reader": "optional-free-tier",
            "scholarly_search": "keyless-free",
            "weather_forecast": "keyless-free-noncommercial",
            "news_search": "keyless-free-with-attribution",
            "traffic_alerts": "cciss-public-rss-with-attribution",
        },
        "external_providers_enabled_by_default": False,
        "paid_fallback": False,
        "payment_methods_allowed": False,
        "configured_free_providers": len(configured),
    }


@app.get("/api/v1/providers", tags=["system"])
async def providers(
    _: None = Depends(require_api_token),
    provider: FreeOnlyRouter = Depends(get_provider),
) -> dict[str, object]:
    return {
        "mode": "free-only",
        "paid_fallback": False,
        "providers": provider.provider_status(),
    }


@app.get("/api/v1/models", tags=["assistant"])
async def models(
    _: None = Depends(require_api_token),
    provider: FreeOnlyRouter = Depends(get_provider),
) -> dict[str, object]:
    return {"provider": "free-only-router", "models": await provider.list_models()}


@app.post("/api/v1/research/read", tags=["research"])
async def research_read(
    request: ResearchReadRequest,
    device_id: str = Depends(require_api_token),
    reader: JinaReaderClient = Depends(get_jina_reader_client),
) -> dict[str, object]:
    """Read one public HTTPS URL through Jina Reader's keyless free endpoint."""
    if not reader.enabled:
        raise HTTPException(status_code=503, detail="Lettura URL gratuita non configurata o non approvata.")
    database_url = _auth_database_path()
    try:
        device_allowed, device_retry_after, _ = consume_rate_limit(
            database_url,
            f"research-read-device:{device_id}",
            limit=5,
            window_seconds=60,
        )
        global_allowed, global_retry_after, _ = consume_rate_limit(
            database_url,
            "research-read-global",
            limit=15,
            window_seconds=60,
        )
    except Exception as exc:
        raise HTTPException(status_code=503, detail="Limite di lettura URL temporaneamente non disponibile.") from exc
    if not device_allowed or not global_allowed:
        retry_after = max(device_retry_after if not device_allowed else 1,
                          global_retry_after if not global_allowed else 1)
        raise HTTPException(
            status_code=429,
            detail="Limite gratuito temporaneo di lettura URL raggiunto.",
            headers={"Retry-After": str(retry_after)},
        )
    try:
        return await reader.read(request.url)
    except ResearchQuotaExhausted as exc:
        raise HTTPException(status_code=429, detail="Limite gratuito del servizio di lettura URL raggiunto; riprova più tardi.") from exc
    except ResearchUpstreamError as exc:
        raise HTTPException(status_code=502, detail="Il servizio di lettura URL non è disponibile al momento.") from exc
    except ValueError as exc:
        raise HTTPException(status_code=422, detail="È consentito soltanto un URL HTTPS pubblico.") from exc




@app.post("/api/v1/research/arxiv", tags=["research"])
async def research_arxiv(
    request: ResearchArxivRequest,
    device_id: str = Depends(require_api_token),
    research: ArxivResearchClient = Depends(get_arxiv_client),
) -> dict[str, object]:
    """Search arXiv public metadata; serialize all requests at one per three seconds."""
    database_url = _auth_database_path()
    try:
        device_allowed, device_retry, _ = consume_rate_limit(
            database_url, f"research-arxiv-device:{device_id}", limit=5, window_seconds=60
        )
        global_allowed, global_retry, _ = consume_rate_limit(
            database_url, "research-arxiv-global", limit=1, window_seconds=3
        )
    except Exception as exc:
        raise HTTPException(status_code=503, detail="Limite arXiv temporaneamente non disponibile.") from exc
    if not device_allowed or not global_allowed:
        retry_after = max(device_retry if not device_allowed else 1, global_retry if not global_allowed else 3)
        raise HTTPException(status_code=429, detail="Limite pubblico arXiv raggiunto; attendi prima di riprovare.",
                            headers={"Retry-After": str(retry_after)})
    try:
        return await research.search(request.query, max_results=request.max_results)
    except ResearchQuotaExhausted as exc:
        raise HTTPException(status_code=429, detail="arXiv richiede una pausa; riprova più tardi.",
                            headers={"Retry-After": "5"}) from exc
    except ResearchUpstreamError as exc:
        raise HTTPException(status_code=502, detail="arXiv non è disponibile al momento.") from exc
    except ValueError as exc:
        raise HTTPException(status_code=422, detail="Parametri arXiv non validi.") from exc


@app.post("/api/v1/research/crossref", tags=["research"])
async def research_crossref(
    request: ResearchReferenceRequest,
    device_id: str = Depends(require_api_token),
    research: CrossrefResearchClient = Depends(get_crossref_client),
) -> dict[str, object]:
    """Search Crossref public scholarly metadata; no key, account or paid Plus."""
    database_url = _auth_database_path()
    try:
        device_allowed, device_retry, _ = consume_rate_limit(
            database_url, f"research-crossref-device:{device_id}", limit=5, window_seconds=60
        )
        global_allowed, global_retry, _ = consume_rate_limit(
            database_url, "research-crossref-public-global", limit=1, window_seconds=1
        )
    except Exception as exc:
        raise HTTPException(status_code=503, detail="Limite Crossref temporaneamente non disponibile.") from exc
    if not device_allowed or not global_allowed:
        retry_after = max(device_retry if not device_allowed else 1, global_retry if not global_allowed else 1)
        raise HTTPException(status_code=429, detail="Limite pubblico Crossref raggiunto; attendi prima di riprovare.",
                            headers={"Retry-After": str(retry_after)})
    try:
        return await research.search(request.query, max_results=request.max_results)
    except ResearchQuotaExhausted as exc:
        raise HTTPException(status_code=429, detail="Crossref richiede una pausa; riprova più tardi.",
                            headers={"Retry-After": "5"}) from exc
    except ResearchUpstreamError as exc:
        raise HTTPException(status_code=502, detail="Crossref non è disponibile al momento.") from exc
    except ValueError as exc:
        raise HTTPException(status_code=422, detail="Parametri Crossref non validi.") from exc


@app.post("/api/v1/research/wikipedia", tags=["research"])
async def research_wikipedia(
    request: ResearchReferenceRequest,
    device_id: str = Depends(require_api_token),
    research: WikipediaResearchClient = Depends(get_wikipedia_client),
) -> dict[str, object]:
    """Search Italian Wikipedia's public API, respecting its anonymous 10/minute cap."""
    database_url = _auth_database_path()
    try:
        device_allowed, device_retry, _ = consume_rate_limit(
            database_url, f"research-wikipedia-device:{device_id}", limit=5, window_seconds=60
        )
        global_allowed, global_retry, _ = consume_rate_limit(
            database_url, "research-wikipedia-anonymous-global", limit=8, window_seconds=60
        )
    except Exception as exc:
        raise HTTPException(status_code=503, detail="Limite Wikipedia temporaneamente non disponibile.") from exc
    if not device_allowed or not global_allowed:
        retry_after = max(device_retry if not device_allowed else 1, global_retry if not global_allowed else 1)
        raise HTTPException(status_code=429, detail="Limite pubblico Wikipedia raggiunto; attendi prima di riprovare.",
                            headers={"Retry-After": str(retry_after)})
    try:
        return await research.search(request.query, max_results=request.max_results)
    except ResearchQuotaExhausted as exc:
        raise HTTPException(status_code=429, detail="Wikipedia richiede una pausa; riprova più tardi.",
                            headers={"Retry-After": "5"}) from exc
    except ResearchUpstreamError as exc:
        raise HTTPException(status_code=502, detail="Wikipedia non è disponibile al momento.") from exc
    except ValueError as exc:
        raise HTTPException(status_code=422, detail="Parametri Wikipedia non validi.") from exc


@app.post("/api/v1/research/scholarly", tags=["research"])
async def research_scholarly(
    request: ResearchScholarlyRequest,
    device_id: str = Depends(require_api_token),
    research: OpenAlexResearchClient = Depends(get_openalex_client),
) -> dict[str, object]:
    """Search scholarly metadata through OpenAlex without an API key or billing account."""
    database_url = _auth_database_path()
    try:
        device_allowed, device_retry_after, _ = consume_rate_limit(
            database_url,
            f"research-scholarly-device:{device_id}",
            limit=5,
            window_seconds=60,
        )
        global_allowed, global_retry_after, _ = consume_rate_limit(
            database_url,
            "research-scholarly-global",
            limit=20,
            window_seconds=60,
        )
    except Exception as exc:
        raise HTTPException(status_code=503, detail="Limite di ricerca scientifica temporaneamente non disponibile.") from exc
    if not device_allowed or not global_allowed:
        retry_after = max(device_retry_after if not device_allowed else 1,
                          global_retry_after if not global_allowed else 1)
        raise HTTPException(
            status_code=429,
            detail="Limite temporaneo di ricerca scientifica raggiunto.",
            headers={"Retry-After": str(retry_after)},
        )
    try:
        reserved, _ = reserve_openalex_request(database_url)
    except Exception as exc:
        raise HTTPException(status_code=503, detail="Contatore della quota scientifica non disponibile.") from exc
    if not reserved:
        raise HTTPException(status_code=429, detail="Budget prudenziale giornaliero di ricerca scientifica esaurito.")
    try:
        return await research.search(request.query, max_results=request.max_results)
    except ResearchQuotaExhausted as exc:
        try:
            exhaust_openalex_budget(database_url)
        except Exception as budget_error:
            raise HTTPException(
                status_code=503,
                detail="Impossibile registrare in modo sicuro l'esaurimento della quota scientifica.",
            ) from budget_error
        raise HTTPException(status_code=429, detail="Limite gratuito giornaliero OpenAlex raggiunto; riprova dopo il reset UTC.") from exc
    except ResearchUpstreamError as exc:
        raise HTTPException(status_code=502, detail="La ricerca scientifica non è disponibile al momento.") from exc
    except ValueError as exc:
        raise HTTPException(status_code=422, detail="Parametri di ricerca scientifica non validi.") from exc


@app.post("/api/v1/research/search", tags=["research"])
async def research_search(
    request: ResearchSearchRequest,
    device_id: str = Depends(require_api_token),
    research: TavilyResearchClient = Depends(get_research_client),
) -> dict[str, object]:
    """Run one basic Tavily search only when the no-payment free-plan gates are explicit."""
    if not research.enabled:
        raise HTTPException(status_code=503, detail="Ricerca web gratuita non configurata o non approvata.")
    database_url = _auth_database_path()
    try:
        allowed, retry_after, _ = consume_rate_limit(
            database_url,
            f"research-device:{device_id}",
            limit=RESEARCH_RATE_LIMIT_PER_MINUTE,
            window_seconds=RESEARCH_RATE_LIMIT_WINDOW_SECONDS,
        )
    except Exception as exc:
        raise HTTPException(status_code=503, detail="Limite di ricerca temporaneamente non disponibile.") from exc
    if not allowed:
        raise HTTPException(
            status_code=429,
            detail="Limite temporaneo di ricerche raggiunto.",
            headers={"Retry-After": str(retry_after)},
        )
    try:
        reserved, _ = reserve_tavily_credit(database_url)
    except Exception as exc:
        raise HTTPException(status_code=503, detail="Contatore della quota gratuita non disponibile.") from exc
    if not reserved:
        raise HTTPException(status_code=429, detail="Quota mensile gratuita di ricerca esaurita.")
    try:
        return await research.search(
            request.query,
            max_results=request.max_results,
            topic=request.topic,
            time_range=request.time_range,
        )
    except ResearchQuotaExhausted as exc:
        try:
            exhaust_tavily_budget(database_url)
        except Exception:
            pass
        raise HTTPException(status_code=429, detail="Il provider ha esaurito la quota o il limite gratuito; ricerca sospesa fino al reset mensile.") from exc
    except ResearchUnavailable as exc:
        raise HTTPException(status_code=503, detail="Ricerca web gratuita non disponibile.") from exc
    except ResearchUpstreamError as exc:
        raise HTTPException(status_code=502, detail="Il servizio di ricerca non è disponibile al momento.") from exc
    except ValueError as exc:
        raise HTTPException(status_code=422, detail="Parametri di ricerca non validi.") from exc


@app.post("/api/v1/weather", tags=["weather"])
async def weather_forecast(
    request: WeatherRequest,
    device_id: str = Depends(require_api_token),
    weather: OpenMeteoWeatherClient = Depends(get_weather_client),
) -> dict[str, object]:
    """Fetch current conditions and a seven-day forecast from Open-Meteo."""
    database_url = _auth_database_path()
    try:
        device_allowed, device_retry, _ = consume_rate_limit(
            database_url, f"weather-device:{device_id}", limit=4, window_seconds=60
        )
        global_allowed, global_retry, _ = consume_rate_limit(
            database_url, "weather-global", limit=60, window_seconds=60
        )
        daily_allowed, daily_retry, _ = consume_rate_limit(
            database_url, "weather-global-daily", limit=4_000, window_seconds=86_400
        )
    except Exception as exc:
        raise HTTPException(status_code=503, detail="Protezione meteo temporaneamente non disponibile.") from exc
    if not device_allowed or not global_allowed or not daily_allowed:
        retry_after = max(
            device_retry if not device_allowed else 1,
            global_retry if not global_allowed else 1,
            daily_retry if not daily_allowed else 1,
        )
        raise HTTPException(status_code=429, detail="Limite temporaneo delle richieste meteo raggiunto.",
                            headers={"Retry-After": str(retry_after)})
    try:
        return await weather.forecast(request.location)
    except WeatherLocationNotFound as exc:
        raise HTTPException(status_code=404, detail=str(exc)) from exc
    except WeatherUnavailable as exc:
        raise HTTPException(status_code=502, detail=str(exc)) from exc
    except ValueError as exc:
        raise HTTPException(status_code=422, detail=str(exc)) from exc


@app.post("/api/v1/news/search", tags=["news"])
async def news_search(
    request: NewsSearchRequest,
    device_id: str = Depends(require_api_token),
    news: GdeltNewsClient = Depends(get_gdelt_news_client),
) -> dict[str, object]:
    """Search recent international news through the public GDELT DOC API."""
    database_url = _auth_database_path()
    try:
        device_allowed, device_retry, _ = consume_rate_limit(
            database_url, f"news-device:{device_id}", limit=4, window_seconds=60
        )
        global_allowed, global_retry, _ = consume_rate_limit(
            database_url, "news-global", limit=1, window_seconds=5
        )
        daily_allowed, daily_retry, _ = consume_rate_limit(
            database_url, "news-global-daily", limit=1_000, window_seconds=86_400
        )
    except Exception as exc:
        raise HTTPException(status_code=503, detail="Protezione ricerca notizie temporaneamente non disponibile.") from exc
    if not device_allowed or not global_allowed or not daily_allowed:
        retry_after = max(
            device_retry if not device_allowed else 1,
            global_retry if not global_allowed else 1,
            daily_retry if not daily_allowed else 1,
        )
        raise HTTPException(
            status_code=429,
            detail="Limite temporaneo della ricerca notizie raggiunto; riprova tra poco.",
            headers={"Retry-After": str(retry_after)},
        )
    try:
        return await news.search(request.query, max_results=request.max_results, timespan=request.timespan)
    except NewsUnavailable as exc:
        raise HTTPException(status_code=503, detail=str(exc)) from exc
    except NewsUpstreamError as exc:
        raise HTTPException(status_code=502, detail="Il servizio notizie ha restituito una risposta non valida.") from exc
    except ValueError as exc:
        raise HTTPException(status_code=422, detail=str(exc)) from exc


@app.post("/api/v1/traffic/cciss", tags=["traffic"])
async def cciss_traffic_search(
    request: TrafficSearchRequest,
    device_id: str = Depends(require_api_token),
    traffic: CcissTrafficClient = Depends(get_cciss_traffic_client),
) -> dict[str, object]:
    """Search the latest published traffic alerts from the official CCISS RSS feed."""
    database_url = _auth_database_path()
    try:
        device_allowed, device_retry, _ = consume_rate_limit(
            database_url, f"traffic-device:{device_id}", limit=3, window_seconds=60
        )
        global_allowed, global_retry, _ = consume_rate_limit(
            database_url, "traffic-global", limit=1, window_seconds=5
        )
        daily_allowed, daily_retry, _ = consume_rate_limit(
            database_url, "traffic-global-daily", limit=1_000, window_seconds=86_400
        )
    except Exception as exc:
        raise HTTPException(status_code=503, detail="Protezione traffico temporaneamente non disponibile.") from exc
    if not device_allowed or not global_allowed or not daily_allowed:
        retry_after = max(
            device_retry if not device_allowed else 1,
            global_retry if not global_allowed else 1,
            daily_retry if not daily_allowed else 1,
        )
        raise HTTPException(
            status_code=429,
            detail="Limite temporaneo della ricerca traffico raggiunto; riprova tra poco.",
            headers={"Retry-After": str(retry_after)},
        )
    try:
        return await traffic.search(request.query, max_results=request.max_results)
    except TrafficUnavailable as exc:
        raise HTTPException(status_code=503, detail=str(exc)) from exc
    except TrafficFeedInvalid as exc:
        raise HTTPException(status_code=502, detail="Il feed ufficiale CCISS ha restituito dati non validi.") from exc
    except ValueError as exc:
        raise HTTPException(status_code=422, detail=str(exc)) from exc


@app.post("/api/v1/media/tts/fish-audio", tags=["media"])
async def fish_audio_tts(
    request: FishAudioTTSRequest,
    device_id: str = Depends(require_api_token),
    fish_audio: FishAudioTTS = Depends(get_fish_audio_tts),
) -> Response:
    """Generate MP3 speech only through Fish Audio's explicitly free S3 Pro model."""
    database_url = _auth_database_path()
    try:
        device_allowed, device_retry_after, _ = consume_rate_limit(
            database_url,
            f"fish-tts-device:{device_id}",
            limit=3,
            window_seconds=60,
        )
        global_allowed, global_retry_after, _ = consume_rate_limit(
            database_url,
            "fish-tts-global",
            limit=30,
            window_seconds=60,
        )
    except Exception as exc:
        raise HTTPException(status_code=503, detail="Protezione TTS temporaneamente non disponibile.") from exc
    if not device_allowed or not global_allowed:
        retry_after = max(
            device_retry_after if not device_allowed else 1,
            global_retry_after if not global_allowed else 1,
        )
        raise HTTPException(
            status_code=429,
            detail="Limite temporaneo di sintesi vocale raggiunto.",
            headers={"Retry-After": str(retry_after)},
        )
    try:
        audio = await fish_audio.synthesize(request.text, request.voice_id, request.language)
    except FishAudioDisabled as exc:
        raise HTTPException(status_code=503, detail=str(exc)) from exc
    except FishAudioUpstreamError as exc:
        status_code = 429 if "Fair Use" in str(exc) else 502
        raise HTTPException(status_code=status_code, detail=str(exc)) from exc
    except ValueError as exc:
        raise HTTPException(status_code=422, detail=str(exc)) from exc
    return Response(
        content=audio,
        media_type="audio/mpeg",
        headers={"Cache-Control": "no-store", "X-Content-Type-Options": "nosniff"},
    )


@app.post("/api/v1/chat/stream", tags=["assistant"])
async def chat_stream(
    request: ChatRequest,
    device_id: str = Depends(require_api_token),
    provider: FreeOnlyRouter = Depends(get_provider),
) -> StreamingResponse:
    database_url = _auth_database_path()
    chat_provider = provider
    # A linked OpenRouter account is scoped to this authenticated device. The
    # adapter checks live model pricing on every request and never uses paid IDs.
    try:
        if has_provider_credential(database_url, device_id, "openrouter"):
            chat_provider = OpenRouterDeviceAdapter(database_url, device_id)
    except Exception:
        # Missing/unavailable vault must not break already-configured anonymous
        # providers; it must never expose or guess a stored credential.
        chat_provider = provider
    try:
        allowed, retry_after, _ = consume_rate_limit(
            database_url,
            f"chat-device:{device_id}",
            limit=CHAT_RATE_LIMIT_PER_MINUTE,
            window_seconds=CHAT_RATE_LIMIT_WINDOW_SECONDS,
        )
    except Exception as exc:
        raise HTTPException(
            status_code=503,
            detail="Protezione anti-abuso temporaneamente non disponibile.",
        ) from exc
    if not allowed:
        raise HTTPException(
            status_code=429,
            detail="Limite temporaneo di richieste chat raggiunto. Riprova tra poco.",
            headers={"Retry-After": str(retry_after)},
        )
    request_id = str(request.request_id) if request.request_id else None
    if request_id:
        idempotency_secret = _required_secret("SUPERIA_CHAT_IDEMPOTENCY_KEY")
        if len(idempotency_secret) < 32:
            raise HTTPException(status_code=503, detail="SUPERIA_CHAT_IDEMPOTENCY_KEY deve contenere almeno 32 caratteri.")
        messages = [message.model_dump() for message in request.messages]
        try:
            claim = claim_chat_request(
                database_url,
                device_id,
                request_id,
                request_payload_hash(messages, request.model),
                idempotency_secret,
            )
        except Exception as exc:
            raise HTTPException(
                status_code=503,
                detail="Archivio delle richieste chat temporaneamente non disponibile.",
            ) from exc
        if claim["state"] == "conflict":
            raise HTTPException(status_code=409, detail="Questo ID richiesta è già associato a un contenuto diverso.")
        if claim["state"] == "processing":
            raise HTTPException(status_code=409, detail="Questa richiesta è già in elaborazione.")
        lease_token = str(claim["lease_token"]) if claim["state"] == "claimed" else None
        if claim["state"] == "completed":
            async def replay_events():
                # Keep every replay delta below the Android SSE event limit (64 KiB).
                # Split by UTF-8 bytes without cutting a multibyte character.
                text = str(claim["content"])
                chunk_parts: list[str] = []
                chunk_bytes = 0
                max_chunk_bytes = 8 * 1024
                for character in text:
                    character_bytes = len(character.encode("utf-8"))
                    if chunk_parts and chunk_bytes + character_bytes > max_chunk_bytes:
                        replay_payload = json.dumps(
                            {"text": "".join(chunk_parts), "provider": claim["provider"], "model": claim["model"]},
                            ensure_ascii=False,
                            separators=(",", ":"),
                        )
                        yield f"event: delta\ndata: {replay_payload}\n\n"
                        chunk_parts = []
                        chunk_bytes = 0
                    chunk_parts.append(character)
                    chunk_bytes += character_bytes
                if chunk_parts:
                    replay_payload = json.dumps(
                        {"text": "".join(chunk_parts), "provider": claim["provider"], "model": claim["model"]},
                        ensure_ascii=False,
                        separators=(",", ":"),
                    )
                    yield f"event: delta\ndata: {replay_payload}\n\n"
                done_payload = json.dumps(
                    {"provider": claim["provider"], "model": claim["model"]},
                    ensure_ascii=False,
                    separators=(",", ":"),
                )
                yield f"event: done\ndata: {done_payload}\n\n"
            return StreamingResponse(
                replay_events(),
                media_type="text/event-stream",
                headers={"Cache-Control": "no-cache, no-transform", "X-Accel-Buffering": "no"},
            )

    async def events():
        accumulated = []
        accumulated_bytes = 0
        final_model = request.model or "unknown"
        final_provider = "free-only-router"
        completed = False
        try:
            stream_iterator = chat_provider.stream_chat(
                [message.model_dump() for message in request.messages],
                request.model,
            ).__aiter__()
            pending_next = asyncio.create_task(stream_iterator.__anext__())
            try:
                while True:
                    finished, _ = await asyncio.wait(
                        {pending_next},
                        timeout=SSE_HEARTBEAT_SECONDS,
                    )
                    if not finished:
                        if request_id and not refresh_chat_request_lease(
                            database_url, device_id, request_id, lease_token or ""
                        ):
                            raise RuntimeError("Lease della richiesta non più attivo.")
                        # SSE comment: keeps proxies alive without becoming a chat event.
                        yield ": keep-alive\n\n"
                        continue
                    try:
                        item = pending_next.result()
                    except StopAsyncIteration:
                        break
                    event = item.get("event", "delta")
                    # Provider output is untrusted: fixed SSE names prevent event injection.
                    if event not in {"delta", "done"}:
                        raise ValueError("Il provider ha restituito un tipo di evento non supportato.")
                    if event == "delta":
                        delta_text = str(item.get("text", ""))
                        accumulated_bytes += len(delta_text.encode("utf-8"))
                        if accumulated_bytes > MAX_CHAT_RESPONSE_BYTES:
                            raise ValueError("La risposta del provider supera il limite massimo di 128 KiB.")
                        accumulated.append(delta_text)
                        if request_id and not refresh_chat_request_lease(database_url, device_id, request_id, lease_token or ""):
                            raise RuntimeError("Lease della richiesta non più attivo.")
                    if item.get("model"):
                        final_model = str(item["model"])
                    if item.get("provider"):
                        final_provider = str(item["provider"])
                    if event == "done":
                        # Android rejects empty assistant responses. Never persist one
                        # as completed, otherwise the same request ID cannot recover.
                        if not "".join(accumulated).strip():
                            raise RuntimeError("Il provider ha chiuso la risposta senza produrre testo.")
                        if request_id:
                            saved = complete_chat_request(
                                database_url, device_id, request_id,
                                "".join(accumulated), final_model, final_provider,
                                idempotency_secret,
                                lease_token or "",
                            )
                            if not saved:
                                raise RuntimeError("La richiesta non appartiene più a questo tentativo.")
                        completed = True
                    if event == "delta":
                        # Provider adapters may emit a large delta in one frame.
                        # Keep each SSE event below Android's 64 KiB parser limit.
                        chunk_parts: list[str] = []
                        chunk_bytes = 0
                        for character in delta_text:
                            character_bytes = len(character.encode("utf-8"))
                            if chunk_parts and chunk_bytes + character_bytes > 8 * 1024:
                                payload = json.dumps(
                                    {**item, "text": "".join(chunk_parts)},
                                    ensure_ascii=False,
                                    separators=(",", ":"),
                                )
                                yield f"event: delta\ndata: {payload}\n\n"
                                chunk_parts = []
                                chunk_bytes = 0
                            chunk_parts.append(character)
                            chunk_bytes += character_bytes
                        if chunk_parts:
                            payload = json.dumps(
                                {**item, "text": "".join(chunk_parts)},
                                ensure_ascii=False,
                                separators=(",", ":"),
                            )
                            yield f"event: delta\ndata: {payload}\n\n"
                    else:
                        payload = json.dumps(item, ensure_ascii=False, separators=(",", ":"))
                        yield f"event: {event}\ndata: {payload}\n\n"
                    if event == "done":
                        break
                    pending_next = asyncio.create_task(stream_iterator.__anext__())
            finally:
                if not pending_next.done():
                    pending_next.cancel()
                    try:
                        await pending_next
                    except (asyncio.CancelledError, StopAsyncIteration):
                        pass
                close_iterator = getattr(stream_iterator, "aclose", None)
                if close_iterator is not None:
                    await close_iterator()
            if not completed:
                raise RuntimeError("Il provider ha chiuso lo stream senza evento done.")
        except NoFreeProviderAvailable as exc:
            if request_id:
                fail_chat_request(database_url, device_id, request_id, lease_token or '')
            payload = json.dumps({"message": str(exc), "retryable": True}, ensure_ascii=False)
            yield f"event: error\ndata: {payload}\n\n"
        except asyncio.CancelledError:
            # A disconnected client cancels the streaming task. Release its
            # lease immediately so the same persisted request ID can be retried
            # without waiting for the two-minute stale-lease timeout.
            if request_id and not completed:
                fail_chat_request(database_url, device_id, request_id, lease_token or '')
            raise
        except Exception as exc:
            if request_id and not completed:
                fail_chat_request(database_url, device_id, request_id, lease_token or '')
            payload = json.dumps({
                "message": "Il flusso si è interrotto. Il testo già ricevuto resta visibile; non è stato effettuato un fallback dopo l'inizio della risposta.",
                "retryable": True,
                "error_type": type(exc).__name__,
            }, ensure_ascii=False)
            yield f"event: error\ndata: {payload}\n\n"

    return StreamingResponse(
        events(),
        media_type="text/event-stream",
        headers={
            "Cache-Control": "no-cache, no-transform",
            "X-Accel-Buffering": "no",
            "Connection": "keep-alive",
        },
    )
