import hashlib
import os
from email.utils import parsedate_to_datetime
import time
from contextlib import closing
from contextvars import ContextVar, Token
from pathlib import Path
from dataclasses import dataclass
from typing import Callable

import httpx

from app.database import connect_database, validate_deployment_database_url

MAX_PROVIDER_SSE_LINE_BYTES = 64 * 1024
WORKERS_AI_BINDING_MODEL = "@cf/zai-org/glm-4.7-flash"
_WORKERS_AI_BINDING: ContextVar[object | None] = ContextVar(
    "superia_workers_ai_binding",
    default=None,
)


def bind_workers_ai_binding(binding: object) -> Token:
    """Bind the Cloudflare Workers AI runtime object to the current request."""
    if binding is None or not callable(getattr(binding, "run", None)):
        raise ValueError("Workers AI binding is invalid")
    return _WORKERS_AI_BINDING.set(binding)


def reset_workers_ai_binding(token: Token) -> None:
    _WORKERS_AI_BINDING.reset(token)


def _object_field(value: object, name: str):
    if isinstance(value, dict):
        return value.get(name)
    try:
        return getattr(value, name)
    except (AttributeError, TypeError):
        try:
            return value[name]  # type: ignore[index]
        except (KeyError, TypeError, IndexError):
            return None


def _workers_ai_response_text(response: object) -> str:
    choices = _object_field(response, "choices")
    if choices is None or len(choices) < 1:
        raise ValueError("Workers AI response has no choices")
    message = _object_field(choices[0], "message")
    content = _object_field(message, "content")
    if not isinstance(content, str) or not content.strip():
        raise ValueError("Workers AI response has no text content")
    return content





class _WorkersAIStreamResponse:
    """Expose a JavaScript ReadableStream as the httpx-style byte iterator."""

    def __init__(self, stream: object) -> None:
        self.stream = stream

    async def aiter_bytes(self):
        reader = self.stream.getReader()
        try:
            while True:
                result = await reader.read()
                if result.done:
                    break
                chunk = result.value
                if hasattr(chunk, "to_py"):
                    chunk = chunk.to_py()
                if isinstance(chunk, memoryview):
                    chunk = chunk.tobytes()
                elif isinstance(chunk, bytearray):
                    chunk = bytes(chunk)
                elif not isinstance(chunk, bytes):
                    chunk = bytes(chunk)
                if chunk:
                    yield chunk
        finally:
            release = getattr(reader, "releaseLock", None)
            if callable(release):
                release()


async def _stream_workers_ai_binding(binding: object, messages: list[dict[str, str]]):
    """Stream OpenAI-compatible SSE chunks from the native Workers AI binding."""
    import json

    stream = await binding.run(
        WORKERS_AI_BINDING_MODEL,
        {
            "messages": messages,
            "stream": True,
            "max_completion_tokens": 2048,
        },
    )
    emitted = False
    provider_done = False
    provider_error: str | None = None
    async for line in _iter_bounded_sse_lines(_WorkersAIStreamResponse(stream)):
        if not line.startswith("data:"):
            continue
        data = line[5:].strip()
        if not data:
            continue
        if data == "[DONE]":
            provider_done = True
            break
        try:
            payload = json.loads(data)
        except (ValueError, TypeError):
            continue
        error = payload.get("error") if isinstance(payload, dict) else None
        if error:
            if isinstance(error, dict):
                error = error.get("message") or error.get("code") or "errore non specificato"
            provider_error = str(error)[:300]
            continue
        choices = payload.get("choices") or []
        delta = choices[0].get("delta", {}) if choices else {}
        piece = delta.get("content") if isinstance(delta, dict) else None
        if isinstance(piece, list):
            piece = "".join(
                item.get("text", "") for item in piece
                if isinstance(item, dict) and isinstance(item.get("text", ""), str)
            )
        if isinstance(piece, str) and piece:
            emitted = True
            yield {
                "event": "delta",
                "text": piece,
                "provider": "cloudflare",
                "model": WORKERS_AI_BINDING_MODEL,
            }
    if provider_error:
        raise RuntimeError(provider_error)
    if not provider_done:
        raise RuntimeError("Workers AI stream ended without [DONE].")
    if not emitted:
        raise RuntimeError("Workers AI stream completed without text.")
    yield {
        "event": "done",
        "provider": "cloudflare",
        "model": WORKERS_AI_BINDING_MODEL,
    }


def _workers_ai_error_kind(error: Exception) -> str:
    detail = str(error).lower()
    code = str(_object_field(error, "code") or "")
    combined = detail + " " + code
    if "3036" in combined or "daily free allocation" in combined or "quota exceeded" in combined:
        return "quota"
    if "3040" in combined or "out of capacity" in combined or "capacity" in combined:
        return "capacity"
    if "5035" in combined or "paid plan" in combined or "billing required" in combined:
        return "paid_required"
    return "temporary"


async def _iter_bounded_sse_lines(response: httpx.Response):
    """Decode SSE lines incrementally without buffering for a fixed-size read."""
    pending = bytearray()
    scan_from = 0
    async for incoming_chunk in response.aiter_bytes():
        # Process immediately available bytes in bounded slices. Supplying a
        # chunk_size to httpx.aiter_bytes would wait for that many bytes before
        # yielding and could hide partial output if the stream then fails.
        for offset in range(0, len(incoming_chunk), 8 * 1024):
            pending.extend(incoming_chunk[offset:offset + 8 * 1024])
            while True:
                # Resume at the last byte inspected; only that byte can begin
                # a delimiter split across incoming chunks.
                lf_index = pending.find(b"\n", scan_from)
                cr_index = pending.find(b"\r", scan_from)
                delimiter_indexes = [
                    index for index in (lf_index, cr_index) if index >= 0
                ]
                if not delimiter_indexes:
                    if len(pending) > MAX_PROVIDER_SSE_LINE_BYTES:
                        raise ValueError("il provider ha inviato una riga SSE troppo grande (limite 64 KiB UTF-8).")
                    scan_from = max(0, len(pending) - 1)
                    break
                newline = min(delimiter_indexes)
                if newline > MAX_PROVIDER_SSE_LINE_BYTES:
                    raise ValueError("il provider ha inviato una riga SSE troppo grande (limite 64 KiB UTF-8).")
                delimiter_size = 1
                if pending[newline] == 13:
                    if newline + 1 == len(pending):
                        # A CR at the end of a slice may be the first half of CRLF.
                        scan_from = newline
                        break
                    if pending[newline + 1] == 10:
                        delimiter_size = 2
                line = bytes(pending[:newline])
                del pending[:newline + delimiter_size]
                scan_from = 0
                yield line.decode("utf-8")
    # A final CR is a complete delimiter when the upstream closes the stream.
    if pending.endswith(b"\r"):
        line = bytes(pending[:-1])
        if len(line) > MAX_PROVIDER_SSE_LINE_BYTES:
            raise ValueError("il provider ha inviato una riga SSE troppo grande (limite 64 KiB UTF-8).")
        yield line.decode("utf-8")
        pending.clear()
    if len(pending) > MAX_PROVIDER_SSE_LINE_BYTES:
        raise ValueError("il provider ha inviato una riga SSE troppo grande (limite 64 KiB UTF-8).")
    if pending:
        yield bytes(pending).decode("utf-8")


def _retry_after_seconds(response: httpx.Response, default: float = 15.0) -> float:
    """Honor a valid Retry-After delta or HTTP date, with a bounded fallback."""
    value = response.headers.get("Retry-After", "").strip()
    if not value:
        return max(1.0, min(default, 3600.0))
    try:
        delay = float(value)
    except ValueError:
        try:
            retry_at = parsedate_to_datetime(value)
            if retry_at.tzinfo is None:
                from datetime import timezone
                retry_at = retry_at.replace(tzinfo=timezone.utc)
            delay = retry_at.timestamp() - time.time()
        except (TypeError, ValueError, OverflowError):
            delay = default
    if not delay >= 0:
        delay = default
    return max(1.0, min(delay, 3600.0))


def _cloudflare_error_codes(response: httpx.Response) -> set[str]:
    """Collect nested Cloudflare error codes from a JSON response."""
    try:
        payload = response.json()
    except (ValueError, TypeError):
        return set()

    codes: set[str] = set()
    pending = [payload]
    while pending:
        item = pending.pop()
        if isinstance(item, dict):
            if "code" in item:
                codes.add(str(item["code"]))
            pending.extend(item.values())
        elif isinstance(item, list):
            pending.extend(item)
    return codes


def _cloudflare_daily_free_quota_exhausted(response: httpx.Response) -> bool:
    """Identify Cloudflare's exhausted 10,000-Neuron free allocation (error 3036)."""
    if "3036" in _cloudflare_error_codes(response):
        return True
    try:
        payload = response.json()
    except (ValueError, TypeError):
        return False
    pending = [payload]
    while pending:
        item = pending.pop()
        if isinstance(item, dict):
            message = item.get("message")
            if isinstance(message, str):
                normalized = message.lower()
                if "daily free allocation" in normalized and "neuron" in normalized:
                    return True
            pending.extend(item.values())
        elif isinstance(item, list):
            pending.extend(item)
    return False


def _cloudflare_capacity_temporarily_exhausted(response: httpx.Response) -> bool:
    """Identify Cloudflare's temporary out-of-capacity error (3040)."""
    if "3040" in _cloudflare_error_codes(response):
        return True
    try:
        payload = response.json()
    except (ValueError, TypeError):
        return False
    pending = [payload]
    while pending:
        item = pending.pop()
        if isinstance(item, dict):
            message = item.get("message")
            if isinstance(message, str) and "capacity temporarily exceeded" in message.lower():
                return True
            pending.extend(item.values())
        elif isinstance(item, list):
            pending.extend(item)
    return False


GEMINI_VERIFIED_FREE_MODELS = frozenset({
    "gemini-3.8-flash",
    "gemini-3.1-flash-lite",
    "gemini-3-flash-preview",
})

GROQ_VERIFIED_FREE_MODELS = frozenset({
    "openai/gpt-oss-120b",
    "openai/gpt-oss-20b",
    "qwen/qwen3.8-27b",
})

COHERE_VERIFIED_FREE_MODELS = frozenset({"command-r7b-12-2024"})

CLOUDFLARE_VERIFIED_FREE_MODELS = frozenset({
    "@cf/zai-org/glm-4.7-flash",
})

ZAI_VERIFIED_FREE_MODELS = frozenset({
    "glm-4.7-flash",
    "glm-4.5-flash",
    "glm-4.6v-flash",
})

SYNAP_VERIFIED_FREE_MODELS = frozenset({"qwen3-coder-30b"})

def _is_explicit_openrouter_free_model(model: str) -> bool:
    """Accept concrete provider/model:free IDs, never the dynamic openrouter/free alias."""
    if not model.endswith(":free"):
        return False
    model_slug = model[:-5]
    if model_slug == "openrouter/free" or model_slug.count("/") != 1:
        return False
    author, slug = model_slug.split("/", 1)
    return bool(author and slug and ":" not in model_slug)




class NoFreeProviderAvailable(RuntimeError):
    """No verified zero-cost provider is currently available."""


@dataclass(frozen=True)
class ProviderConfig:
    provider_id: str
    endpoint: str
    api_key: str
    model: str
    headers: dict[str, str]


def validate_provider_environment(environ: dict[str, str]) -> None:
    """Reject partial or ambiguous provider configuration before routing any request."""
    global_mode = environ.get("SUPERIA_FREE_ONLY", "").strip().lower()
    if global_mode and global_mode not in {"true", "false"}:
        raise ValueError("SUPERIA_FREE_ONLY must be exactly 'true' or 'false'.")

    if any(name.startswith("SUPERIA_PROVIDER_SAMBANOVA_") for name in environ):
        raise ValueError("SambaNova is excluded from the SuperIA free-only provider pool.")

    provider_ids = ("gemini", "groq", "cohere", "zai", "synap", "openrouter", "cloudflare")
    attestation_keys = ("APPROVED_FREE", "NO_PAYMENT_METHOD", "HARD_STOP", "NO_FIAT_BILLING", "DATA_POLICY_APPROVED")
    for provider_id in provider_ids:
        prefix = f"SUPERIA_PROVIDER_{provider_id.upper()}_"
        key = environ.get(prefix + "API_KEY", "").strip()
        model = environ.get(prefix + "MODEL", "").strip()
        model_ids = {
            item.strip()
            for item in environ.get(prefix + "FREE_MODEL_IDS", "").split(",")
            if item.strip()
        }
        configured = bool(key or model or model_ids or environ.get(prefix + "ACCOUNT_ID", "").strip())
        if not configured:
            continue
        if global_mode != "true":
            raise ValueError(f"{prefix} configuration requires SUPERIA_FREE_ONLY=true.")
        missing = [
            name for name in attestation_keys
            if environ.get(prefix + name, "").strip().lower() != "true"
        ]
        if missing:
            raise ValueError(
                f"{prefix} provider configuration rejected: missing affirmative free-only attestations: "
                + ", ".join(missing)
            )
        if not key or not model or not model_ids:
            raise ValueError(f"{prefix} API_KEY, MODEL and FREE_MODEL_IDS must all be configured.")
        if model not in model_ids:
            raise ValueError(f"{prefix} MODEL must be included in FREE_MODEL_IDS.")
        if provider_id == "gemini" and model not in GEMINI_VERIFIED_FREE_MODELS:
            raise ValueError(f"{prefix} MODEL must be one of the verified Gemini API Free-tier model IDs.")
        if provider_id == "groq" and model not in GROQ_VERIFIED_FREE_MODELS:
            raise ValueError(f"{prefix} MODEL must be one of the verified Groq Free-plan model IDs.")
        if provider_id == "cohere" and model not in COHERE_VERIFIED_FREE_MODELS:
            raise ValueError(f"{prefix} MODEL must be the verified Cohere Trial chat model ID.")
        if provider_id == "openrouter" and not _is_explicit_openrouter_free_model(model):
            raise ValueError("OpenRouter model must end with ':free'.")
        if provider_id == "cloudflare" and not environ.get(prefix + "ACCOUNT_ID", "").strip():
            raise ValueError(f"{prefix} ACCOUNT_ID is required for Cloudflare.")
        if provider_id == "cloudflare" and model not in CLOUDFLARE_VERIFIED_FREE_MODELS:
            raise ValueError(
                f"{prefix} MODEL must be one of the verified Workers Free model IDs."
            )
        if provider_id == "zai" and model not in ZAI_VERIFIED_FREE_MODELS:
            raise ValueError(
                f"{prefix} MODEL must be one of the verified Z.AI zero-price model IDs."
            )
        if provider_id == "synap" and model not in SYNAP_VERIFIED_FREE_MODELS:
            raise ValueError(
                f"{prefix} MODEL must be the single verified Synap free-tier model ID."
            )


class FreeOnlyRouter:
    """
    Fail-closed router. A provider is eligible only when the operator has
    explicitly attested that its account is free-only, has no payment method,
    and hard-stops at quota exhaustion. No paid model is selected automatically.
    """

    # The personal app remains online-only. Cloudflare is the sole current
    # production candidate: its free allocation hard-stops at the daily limit,
    # and its standard inference data policy commits to zero retention/no training.
    # Groq is adapter-only because its Services Agreement says Cloud Services
    # are not for consumer use. NVIDIA NIM hosted is prototyping-only; Gemini Free
    # is excluded for EEA API clients. Other adapters remain test-only.
    PRODUCTION_PROVIDER_ORDER = ("cloudflare",)
    PROVIDER_ORDER = PRODUCTION_PROVIDER_ORDER

    def __init__(
        self,
        environ: dict[str, str] | None = None,
        client_factory: Callable[..., httpx.AsyncClient] = httpx.AsyncClient,
        state_db_path: str | None = None,
    ) -> None:
        self.environ = os.environ if environ is None else environ
        validate_provider_environment(self.environ)
        # Vercel's platform environment is authoritative; never permit ephemeral
        # SQLite router state in Preview/Production through a custom development flag.
        vercel_runtime = self.environ.get("VERCEL", "").strip() == "1"
        vercel_env = self.environ.get("VERCEL_ENV", "").strip().lower()
        configured_environment = self.environ.get("SUPERIA_ENVIRONMENT", "").strip().lower()
        if vercel_runtime:
            environment = "staging" if vercel_env == "preview" else "production"
        else:
            environment = configured_environment or "development"
        database_url = self.environ.get("SUPERIA_DATABASE_URL", "").strip()
        router_state_url = self.environ.get("SUPERIA_ROUTER_STATE_DB", "").strip()
        validate_deployment_database_url(database_url, environment, "SUPERIA_DATABASE_URL")
        if router_state_url:
            validate_deployment_database_url(router_state_url, environment, "SUPERIA_ROUTER_STATE_DB")
        self.client_factory = client_factory
        self.state_db_path = state_db_path or router_state_url or database_url or "/tmp/superia-router-state.sqlite3"
        validate_deployment_database_url(self.state_db_path, environment, "SUPERIA_ROUTER_STATE_DB")
        self._init_state()

    def _connect_state(self):
        if not self.state_db_path.startswith(("postgresql://", "postgres://", "postgresql+psycopg://")):
            db_path = Path(self.state_db_path)
            db_path.parent.mkdir(parents=True, exist_ok=True)
        connection = connect_database(self.state_db_path)
        connection.execute(
            "CREATE TABLE IF NOT EXISTS provider_state ("
            "provider_id TEXT PRIMARY KEY, cooldown_until REAL NOT NULL DEFAULT 0, "
            "disabled INTEGER NOT NULL DEFAULT 0)"
        )
        connection.commit()
        return connection

    def _init_state(self) -> None:
        with closing(self._connect_state()):
            pass

    def _state(self, provider_id: str) -> tuple[float, bool]:
        with closing(self._connect_state()) as connection:
            row = connection.execute(
                "SELECT cooldown_until, disabled FROM provider_state WHERE provider_id = ?",
                (provider_id,),
            ).fetchone()
        return (
            (float(row["cooldown_until"]), bool(row["disabled"]))
            if row
            else (0.0, False)
        )

    def _set_cooldown(self, provider_id: str, seconds: float) -> None:
        until = time.time() + max(1.0, min(seconds, 3600.0))
        with closing(self._connect_state()) as connection:
            connection.execute(
                "INSERT INTO provider_state(provider_id, cooldown_until, disabled) "
                "VALUES (?, ?, 0) ON CONFLICT(provider_id) DO UPDATE SET "
                "cooldown_until = excluded.cooldown_until",
                (provider_id, until),
            )
            connection.commit()

    def _disable(self, provider_id: str) -> None:
        with closing(self._connect_state()) as connection:
            connection.execute(
                "INSERT INTO provider_state(provider_id, cooldown_until, disabled) "
                "VALUES (?, 0, 1) ON CONFLICT(provider_id) DO UPDATE SET disabled = 1",
                (provider_id,),
            )
            connection.commit()

    def _provider(self, provider_id: str) -> ProviderConfig | None:
        env = self.environ
        prefix = f"SUPERIA_PROVIDER_{provider_id.upper()}_"
        if env.get("SUPERIA_FREE_ONLY", "").lower() != "true":
            return None
        if provider_id == "cloudflare":
            binding = _WORKERS_AI_BINDING.get()
            if binding is not None:
                return ProviderConfig(
                    "cloudflare",
                    "workers-ai-binding://" + WORKERS_AI_BINDING_MODEL,
                    "",
                    WORKERS_AI_BINDING_MODEL,
                    {},
                )

        if env.get(prefix + "APPROVED_FREE", "").lower() != "true":
            return None
        if env.get(prefix + "NO_PAYMENT_METHOD", "").lower() != "true":
            return None
        if env.get(prefix + "HARD_STOP", "").lower() != "true":
            return None
        if env.get(prefix + "NO_FIAT_BILLING", "").lower() != "true":
            return None
        # Re-check every safety attestation at selection time, not only during
        # construction. This keeps runtime provider selection fail-closed if
        # configuration is changed or partially reloaded.
        if env.get(prefix + "DATA_POLICY_APPROVED", "").lower() != "true":
            return None

        api_key = env.get(prefix + "API_KEY", "").strip()
        model = env.get(prefix + "MODEL", "").strip()
        if not api_key or not model:
            return None

        allowed_models = {
            item.strip()
            for item in env.get(prefix + "FREE_MODEL_IDS", "").split(",")
            if item.strip()
        }
        if model not in allowed_models:
            return None
        if provider_id == "gemini" and model not in GEMINI_VERIFIED_FREE_MODELS:
            return None
        if provider_id == "groq" and model not in GROQ_VERIFIED_FREE_MODELS:
            return None
        if provider_id == "cohere" and model not in COHERE_VERIFIED_FREE_MODELS:
            return None
        if provider_id == "openrouter" and not _is_explicit_openrouter_free_model(model):
            return None
        if provider_id == "cloudflare" and model not in CLOUDFLARE_VERIFIED_FREE_MODELS:
            return None
        if provider_id == "zai" and model not in ZAI_VERIFIED_FREE_MODELS:
            return None
        if provider_id == "synap" and model not in SYNAP_VERIFIED_FREE_MODELS:
            return None

        if provider_id == "gemini":
            endpoint = "https://generativelanguage.googleapis.com/v1beta/openai/chat/completions"
            headers = {"Authorization": f"Bearer {api_key}"}
        elif provider_id == "groq":
            endpoint = "https://api.groq.com/openai/v1/chat/completions"
            headers = {"Authorization": f"Bearer {api_key}"}
        elif provider_id == "cohere":
            endpoint = "https://api.cohere.com/v2/chat"
            headers = {"Authorization": f"Bearer {api_key}"}
        elif provider_id == "zai":
            endpoint = "https://api.z.ai/api/paas/v4/chat/completions"
            headers = {"Authorization": f"Bearer {api_key}"}
        elif provider_id == "synap":
            endpoint = "https://synap402.com/v1/chat/completions"
            headers = {"Authorization": f"Bearer {api_key}"}
        elif provider_id == "openrouter":
            endpoint = "https://openrouter.ai/api/v1/chat/completions"
            headers = {"Authorization": f"Bearer {api_key}"}
        elif provider_id == "cloudflare":
            account_id = env.get(prefix + "ACCOUNT_ID", "").strip()
            if not account_id:
                return None
            endpoint = f"https://api.cloudflare.com/client/v4/accounts/{account_id}/ai/v1/chat/completions"
            headers = {"Authorization": f"Bearer {api_key}"}
        else:
            return None

        return ProviderConfig(provider_id, endpoint, api_key, model, headers)

    def configured_providers(self) -> list[ProviderConfig]:
        return [
            config
            for provider_id in self.PROVIDER_ORDER
            if (config := self._provider(provider_id)) is not None
        ]

    def probe_fingerprint(self, provider_id: str, model: str) -> str:
        """Bind probe freshness to endpoint, model, and the current secret without storing it."""
        config = self._provider(provider_id)
        if config is None or config.model != model:
            return ""
        secret_digest = hashlib.sha256(config.api_key.encode("utf-8")).hexdigest()
        identity = "\\0".join((config.provider_id, config.endpoint, config.model, secret_digest))
        return hashlib.sha256(identity.encode("utf-8")).hexdigest()

    def provider_status(self) -> list[dict[str, object]]:
        """Return safe operational state without exposing provider credentials."""
        now = time.time()
        statuses: list[dict[str, object]] = []
        for provider_id in self.PROVIDER_ORDER:
            configured = self._provider(provider_id) is not None
            if not configured:
                statuses.append({
                    "id": provider_id,
                    "enabled": False,
                    "available": False,
                    "state": "not_configured",
                    "cooldown_seconds": 0,
                })
                continue
            cooldown_until, disabled = self._state(provider_id)
            remaining = max(0, int(cooldown_until - now + 0.999))
            if disabled:
                state = "disabled"
            elif remaining > 0:
                state = "cooldown"
            else:
                state = "ready"
            statuses.append({
                "id": provider_id,
                "enabled": True,
                "available": state == "ready",
                "state": state,
                "cooldown_seconds": remaining,
            })
        return statuses

    async def list_models(self) -> list[str]:
        return [f"{p.provider_id}:{p.model}" for p in self.configured_providers()]

    async def stream_chat(self, messages: list[dict[str, str]], model: str | None = None):
        """Yield text deltas; fail over only before the first user-visible token."""
        import json

        binding = _WORKERS_AI_BINDING.get()
        if binding is not None and self.environ.get("SUPERIA_FREE_ONLY", "").lower() == "true":
            if model is not None and model != f"cloudflare:{WORKERS_AI_BINDING_MODEL}":
                raise NoFreeProviderAvailable(
                    "Il modello richiesto non è tra quelli gratuiti attualmente configurati."
                )
            cooldown_until, disabled = self._state("cloudflare")
            if disabled or cooldown_until > time.time():
                raise NoFreeProviderAvailable(
                    "Workers AI è temporaneamente disabilitato o in cooldown; nessun tentativo automatico verrà eseguito."
                )
            try:
                async for event in _stream_workers_ai_binding(binding, messages):
                    yield event
                return
            except Exception as exc:
                kind = _workers_ai_error_kind(exc)
                if kind in {"quota", "paid_required"}:
                    self._disable("cloudflare")
                    detail = (
                        "quota gratuita Workers AI esaurita; provider disabilitato fino a verifica manuale."
                        if kind == "quota"
                        else "il modello richiede un piano con billing; provider disabilitato senza attivare pagamenti."
                    )
                elif kind == "capacity":
                    self._set_cooldown("cloudflare", 30.0)
                    detail = "capacità Workers AI temporaneamente esaurita; nuovo tentativo dopo il cooldown."
                else:
                    self._set_cooldown("cloudflare", 15.0)
                    detail = "Workers AI temporaneamente non disponibile."
                raise NoFreeProviderAvailable(
                    "Nessun provider gratuito disponibile. La conversazione resta salvata; " + detail
                ) from exc

        providers = self.configured_providers()
        if model is not None:
            providers = [
                provider for provider in providers
                if f"{provider.provider_id}:{provider.model}" == model
            ]
            if not providers:
                raise NoFreeProviderAvailable(
                    "Il modello richiesto non è tra quelli gratuiti attualmente configurati."
                )
        if not providers:
            raise NoFreeProviderAvailable(
                "Nessun provider gratuito verificato è configurato. La richiesta è stata conservata; riprova più tardi."
            )

        last_error = "Nessun provider gratuito disponibile."
        attempted = False
        for provider in providers:
            cooldown_until, disabled = self._state(provider.provider_id)
            if disabled or cooldown_until > time.time():
                continue
            attempted = True
            emitted = False
            try:
                timeout = httpx.Timeout(90.0, connect=10.0, read=90.0)
                async with self.client_factory(timeout=timeout) as client:
                    async with client.stream(
                        "POST",
                        provider.endpoint,
                        headers={**provider.headers, "Content-Type": "application/json", "Accept": "text/event-stream"},
                        json={"model": provider.model, "messages": messages, "stream": True},
                    ) as response:
                        if response.status_code == 429:
                            # Read the streaming response body before inspecting Cloudflare's
                            # structured quota error; httpx does not expose response.json()
                            # until a streamed response has been consumed.
                            if provider.provider_id == "cloudflare":
                                await response.aread()
                            # Free-only safety: provider APIs may use 429 for RPM,
                            # daily request, token, or account quota exhaustion. Without
                            # a provider-specific, trustworthy reset signal, do not retry
                            # automatically after a short cooldown; require manual review.
                            if provider.provider_id == "cloudflare" and _cloudflare_daily_free_quota_exhausted(response):
                                self._disable(provider.provider_id)
                                last_error = "cloudflare: quota gratuita giornaliera esaurita; provider disabilitato fino a verifica manuale."
                            elif provider.provider_id == "cloudflare" and _cloudflare_capacity_temporarily_exhausted(response):
                                self._set_cooldown(provider.provider_id, _retry_after_seconds(response, default=30.0))
                                last_error = "cloudflare: capacità temporaneamente esaurita; nuovo tentativo dopo il cooldown."
                            else:
                                self._disable(provider.provider_id)
                                last_error = f"{provider.provider_id}: limite o quota gratuita raggiunta; provider disabilitato fino a verifica manuale."
                            continue
                        if response.status_code in (401, 402, 403):
                            self._disable(provider.provider_id)
                            last_error = f"{provider.provider_id}: credenziali, billing o permessi non compatibili con il profilo gratuito; provider disabilitato."
                            continue
                        if response.status_code == 408 or response.status_code >= 500:
                            self._set_cooldown(provider.provider_id, _retry_after_seconds(response))
                            last_error = f"{provider.provider_id}: servizio temporaneamente non disponibile."
                            continue
                        if response.status_code < 200 or response.status_code >= 300:
                            last_error = f"{provider.provider_id}: errore HTTP {response.status_code}."
                            continue

                        provider_done = False
                        provider_stream_error: str | None = None
                        try:
                            async for line in _iter_bounded_sse_lines(response):
                                # Cohere v2 uses named SSE events (not OpenAI's [DONE]
                                # sentinel). Its message-end event marks successful completion.
                                if line.startswith("event:"):
                                    event_name = line[6:].strip()
                                    if provider.provider_id == "cohere" and event_name == "message-end":
                                        provider_done = True
                                    elif event_name == "error":
                                        provider_stream_error = "il provider ha segnalato un errore durante lo streaming."
                                    continue
                                if not line.startswith("data:"):
                                    continue
                                data = line[5:].strip()
                                if not data:
                                    continue
                                if data == "[DONE]":
                                    provider_done = True
                                    break
                                try:
                                    payload = json.loads(data)
                                    provider_error = payload.get("error")
                                    if provider_error:
                                        if isinstance(provider_error, dict):
                                            provider_error = provider_error.get("message") or "errore non specificato"
                                        provider_stream_error = str(provider_error)[:300]
                                        continue
                                    if provider.provider_id == "cohere":
                                        delta = payload.get("delta", {})
                                        message_delta = delta.get("message", {}) if isinstance(delta, dict) else {}
                                        content_delta = message_delta.get("content", {}) if isinstance(message_delta, dict) else {}
                                        piece = content_delta.get("text") if isinstance(content_delta, dict) else None
                                    else:
                                        choices = payload.get("choices") or []
                                        delta = choices[0].get("delta", {}) if choices else {}
                                        piece = delta.get("content")
                                    if isinstance(piece, list):
                                        piece = "".join(
                                            item.get("text", "") for item in piece
                                            if isinstance(item, dict) and isinstance(item.get("text", ""), str)
                                        )
                                except (ValueError, TypeError, IndexError, AttributeError):
                                    continue
                                if isinstance(piece, str) and piece:
                                    emitted = True
                                    yield {"event": "delta", "text": piece, "provider": provider.provider_id, "model": provider.model}
                        except (ValueError, UnicodeDecodeError) as exc:
                            provider_stream_error = str(exc)[:300]

                if provider_stream_error:
                    if emitted:
                        raise RuntimeError(
                            "Flusso interrotto dopo l'inizio della risposta: " + provider_stream_error
                        )
                    last_error = f"{provider.provider_id}: {provider_stream_error}"
                    continue

                if emitted:
                    if not provider_done:
                        raise RuntimeError(
                            "Flusso interrotto dopo l'inizio della risposta: il provider non ha inviato il terminatore [DONE]."
                        )
                    yield {"event": "done", "provider": provider.provider_id, "model": provider.model}
                    return
                last_error = f"{provider.provider_id}: il flusso non ha prodotto testo."
            except (httpx.HTTPError, OSError) as exc:
                self._set_cooldown(provider.provider_id, 15.0)
                last_error = f"{provider.provider_id}: errore di rete ({type(exc).__name__})."
                if emitted:
                    raise RuntimeError("Flusso interrotto dopo l'inizio della risposta; riprova solo dopo aver verificato il testo già ricevuto.") from exc
                continue

        if not attempted:
            last_error = "Tutti i provider configurati sono in cooldown o disabilitati."
        raise NoFreeProviderAvailable(
            "Nessun provider gratuito disponibile. La conversazione resta salvata; " + last_error
        )

    async def chat(
        self,
        messages: list[dict[str, str]],
        model: str | None = None,
    ) -> dict[str, str]:
        binding = _WORKERS_AI_BINDING.get()
        if binding is not None and self.environ.get("SUPERIA_FREE_ONLY", "").lower() == "true":
            if model is not None and model != f"cloudflare:{WORKERS_AI_BINDING_MODEL}":
                raise NoFreeProviderAvailable(
                    "Il modello richiesto non è tra quelli gratuiti attualmente configurati."
                )
            cooldown_until, disabled = self._state("cloudflare")
            if disabled or cooldown_until > time.time():
                raise NoFreeProviderAvailable(
                    "Workers AI è temporaneamente disabilitato o in cooldown; nessun tentativo automatico verrà eseguito."
                )
            try:
                response = await binding.run(
                    WORKERS_AI_BINDING_MODEL,
                    {"messages": messages, "max_completion_tokens": 2048},
                )
                content = _workers_ai_response_text(response)
                return {
                    "content": content,
                    "model": WORKERS_AI_BINDING_MODEL,
                    "provider": "cloudflare",
                }
            except Exception as exc:
                kind = _workers_ai_error_kind(exc)
                if kind in {"quota", "paid_required"}:
                    self._disable("cloudflare")
                elif kind == "capacity":
                    self._set_cooldown("cloudflare", 30.0)
                else:
                    self._set_cooldown("cloudflare", 15.0)
                raise NoFreeProviderAvailable(
                    "Workers AI non disponibile nel profilo gratuito; nessun servizio a pagamento verrà attivato."
                ) from exc

        providers = self.configured_providers()
        if model is not None:
            providers = [
                provider
                for provider in providers
                if f"{provider.provider_id}:{provider.model}" == model
            ]
            if not providers:
                raise NoFreeProviderAvailable(
                    "Il modello richiesto non è tra quelli gratuiti attualmente configurati."
                )
        if not providers:
            raise NoFreeProviderAvailable(
                "Nessun provider gratuito verificato è configurato. La richiesta è stata conservata; riprova più tardi."
            )

        last_error = "Nessun provider gratuito disponibile."
        attempted = False
        for provider in providers:
            cooldown_until, disabled = self._state(provider.provider_id)
            if disabled or cooldown_until > time.time():
                continue
            attempted = True
            try:
                async with self.client_factory(timeout=httpx.Timeout(45.0, connect=10.0)) as client:
                    response = await client.post(
                        provider.endpoint,
                        headers={**provider.headers, "Content-Type": "application/json"},
                        json={
                            "model": provider.model,
                            "messages": messages,
                            "stream": False,
                        },
                    )
                if response.status_code == 429:
                    # Same fail-closed policy as streaming: an ambiguous 429 may
                    # mean a daily free quota, not merely a short RPM window.
                    if provider.provider_id == "cloudflare" and _cloudflare_daily_free_quota_exhausted(response):
                        self._disable(provider.provider_id)
                        last_error = "cloudflare: quota gratuita giornaliera esaurita; provider disabilitato fino a verifica manuale."
                    elif provider.provider_id == "cloudflare" and _cloudflare_capacity_temporarily_exhausted(response):
                        self._set_cooldown(provider.provider_id, _retry_after_seconds(response, default=30.0))
                        last_error = "cloudflare: capacità temporaneamente esaurita; nuovo tentativo dopo il cooldown."
                    else:
                        self._disable(provider.provider_id)
                        last_error = f"{provider.provider_id}: limite o quota gratuita raggiunta; provider disabilitato fino a verifica manuale."
                    continue
                if response.status_code in (401, 402, 403):
                    self._disable(provider.provider_id)
                    last_error = (
                        f"{provider.provider_id}: credenziali, billing o permessi non compatibili "
                        "con il profilo gratuito; provider disabilitato."
                    )
                    continue
                if response.status_code == 408 or response.status_code >= 500:
                    self._set_cooldown(provider.provider_id, _retry_after_seconds(response))
                    last_error = f"{provider.provider_id}: servizio temporaneamente non disponibile."
                    continue
                response.raise_for_status()
                payload = response.json()
                if provider.provider_id == "cohere":
                    message = payload.get("message", {})
                    blocks = message.get("content", []) if isinstance(message, dict) else []
                    content = "".join(
                        block.get("text", "") for block in blocks
                        if isinstance(block, dict) and block.get("type") == "text"
                        and isinstance(block.get("text", ""), str)
                    )
                else:
                    content = payload.get("choices", [{}])[0].get("message", {}).get("content")
                if not isinstance(content, str) or not content.strip():
                    last_error = f"{provider.provider_id}: risposta vuota o formato non riconosciuto."
                    continue
                return {"content": content, "model": provider.model, "provider": provider.provider_id}
            except (httpx.HTTPError, ValueError, KeyError, IndexError, TypeError) as exc:
                self._set_cooldown(provider.provider_id, 15.0)
                last_error = f"{provider.provider_id}: errore di rete o risposta non valida ({type(exc).__name__})."
                continue

        if not attempted:
            last_error = "Tutti i provider configurati sono in cooldown o disabilitati."
        raise NoFreeProviderAvailable(
            "Nessun provider gratuito disponibile. La conversazione resta salvata; " + last_error
        )
