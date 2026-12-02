"""Cloudflare Python Worker entrypoint for the existing SuperIA FastAPI app."""

import asyncio

import asgi
from workers import WorkerEntrypoint

from app.database import bind_hyperdrive_config, reset_hyperdrive_config
from app.main import app

# psycopg synchronous operations must not overlap inside a Python Worker isolate.
# This intentionally serializes requests, including a live SSE response. SuperIA
# is a personal-use app; the trade-off is documented and must be measured.
_DATABASE_REQUEST_LOCK = asyncio.Lock()


class Default(WorkerEntrypoint):
    async def fetch(self, request):
        async with _DATABASE_REQUEST_LOCK:
            hyperdrive = getattr(self.env, "HYPERDRIVE", None)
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
