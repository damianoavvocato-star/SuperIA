"""Cloudflare Python Worker entrypoint for the existing SuperIA FastAPI app."""

import asyncio
from urllib.parse import urlsplit

from workers import Response, WorkerEntrypoint, asgi

from app.database import bind_hyperdrive_config, reset_hyperdrive_config
from app.main import app

# psycopg synchronous operations must not overlap inside a Python Worker isolate.
# This intentionally serializes requests, including a live SSE response. SuperIA
# is a personal-use app; the trade-off is documented and must be measured.
_DATABASE_REQUEST_LOCK = asyncio.Lock()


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
            token = None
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
