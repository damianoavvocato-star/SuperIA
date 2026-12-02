"""Cloudflare Python Worker entrypoint for the existing SuperIA FastAPI app."""

import asyncio
import os
from urllib.parse import urlsplit

from workers import Response, WorkerEntrypoint, asgi

from app.database import bind_hyperdrive_config, reset_hyperdrive_config
from app.providers.free_router import bind_workers_ai_binding, reset_workers_ai_binding
from app.main import app

# psycopg synchronous operations must not overlap inside a Python Worker isolate.
# This intentionally serializes requests, including a live SSE response. SuperIA
# is a personal-use app; the trade-off is documented and must be measured.
_DATABASE_REQUEST_LOCK = asyncio.Lock()

_STATIC_ENV_BINDINGS = (
    "SUPERIA_ENVIRONMENT",
    "SUPERIA_DATABASE_URL",
    "SUPERIA_ROUTER_STATE_DB",
    "SUPERIA_AUTH_DB",
    "SUPERIA_ADMIN_TOKEN",
    "SUPERIA_PAIRING_CODE",
    "SUPERIA_CHAT_IDEMPOTENCY_KEY",
    "SUPERIA_FREE_ONLY",
    "SUPERIA_PAIRING_EDGE_RATE_LIMIT_CONFIRMED",
    "SUPERIA_TAVILY_API_KEY",
    "SUPERIA_TAVILY_APPROVED_FREE",
    "SUPERIA_TAVILY_NO_PAYMENT_METHOD",
    "SUPERIA_TAVILY_HARD_STOP",
    "SUPERIA_TAVILY_PAYG_DISABLED",
    "SUPERIA_TAVILY_DATA_POLICY_APPROVED",
    "SUPERIA_JINA_READER_APPROVED_FREE",
    "SUPERIA_JINA_READER_NO_API_KEY",
    "SUPERIA_JINA_READER_TERMS_APPROVED",
)
_PROVIDER_IDS = ("gemini", "groq", "cohere", "zai", "synap", "openrouter", "cloudflare")
_PROVIDER_FIELDS = (
    "API_KEY", "MODEL", "FREE_MODEL_IDS", "ACCOUNT_ID",
    "APPROVED_FREE", "NO_PAYMENT_METHOD", "HARD_STOP",
    "NO_FIAT_BILLING", "DATA_POLICY_APPROVED",
)
_WORKER_ENV_BINDINGS = _STATIC_ENV_BINDINGS + tuple(
    f"SUPERIA_PROVIDER_{provider_id.upper()}_{field}"
    for provider_id in _PROVIDER_IDS
    for field in _PROVIDER_FIELDS
)


def _install_worker_environment(env):
    """Temporarily expose Worker bindings to legacy os.environ-based modules."""
    previous = {name: os.environ.get(name) for name in _WORKER_ENV_BINDINGS}
    for name in _WORKER_ENV_BINDINGS:
        value = getattr(env, name, None)
        if value is None:
            os.environ.pop(name, None)
        else:
            os.environ[name] = str(value)
    return previous


def _restore_worker_environment(previous):
    for name, value in previous.items():
        if value is None:
            os.environ.pop(name, None)
        else:
            os.environ[name] = value


class Default(WorkerEntrypoint):
    async def fetch(self, request):
        hyperdrive = getattr(self.env, "HYPERDRIVE", None)
        path = urlsplit(request.js_object.url).path
        if hyperdrive is None and path.startswith("/api/v1/"):
            return Response.json(
                {"detail": "Database PostgreSQL non configurato."},
                status=503,
            )

        async with _DATABASE_REQUEST_LOCK:
            previous_environment = _install_worker_environment(self.env)
            token = None
            ai_token = None
            ai_binding = getattr(self.env, "AI", None)
            if ai_binding is not None:
                ai_token = bind_workers_ai_binding(ai_binding)
            if hyperdrive is not None:
                token = bind_hyperdrive_config(
                    host=hyperdrive.host,
                    port=hyperdrive.port,
                    user=hyperdrive.user,
                    password=hyperdrive.password,
                    database=hyperdrive.database,
                )
            try:
                return await asgi.fetch(app, request.js_object, self.env)
            finally:
                if token is not None:
                    reset_hyperdrive_config(token)
                if ai_token is not None:
                    reset_workers_ai_binding(ai_token)
                _restore_worker_environment(previous_environment)
