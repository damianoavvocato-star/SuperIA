"""Offline end-to-end ASGI probe for the Workers AI ReadableStream bridge."""

import json

from fastapi import FastAPI
from fastapi.responses import StreamingResponse
from js import Object, ReadableStream, Uint8Array
from pyodide.ffi import create_proxy, to_js
from workers import WorkerEntrypoint, asgi

from app.database import _HYPERDRIVE_CONFIG, bind_hyperdrive_config, reset_hyperdrive_config
from app.providers.free_router import (
    WORKERS_AI_BINDING_MODEL,
    _WORKERS_AI_BINDING,
    _stream_workers_ai_binding,
    bind_workers_ai_binding,
    reset_workers_ai_binding,
)

_CHUNKS = (
    b'data: {"choices":[{"delta":{"content":"Risposta "}}]}\n\n',
    b'data: {"choices":[{"delta":{"content":"in streaming"}}]}\n\n',
    b'data: [DONE]\n\n',
)


def _start_stream(controller):
    for chunk in _CHUNKS:
        controller.enqueue(Uint8Array.new(to_js(list(chunk))))
    controller.close()


# Keep the PyProxy alive for as long as the Worker isolate exists.
_STREAM_START = create_proxy(_start_stream)


class _FakeWorkersAI:
    async def run(self, model, inputs):
        if model != WORKERS_AI_BINDING_MODEL or inputs.get("stream") is not True:
            raise AssertionError("Unexpected Workers AI probe request")
        source = Object.new()
        source.start = _STREAM_START
        return ReadableStream.new(source)


app = FastAPI()


@app.get("/")
async def stream_probe():
    async def body():
        # Resolve the ContextVar during generator iteration, not when the
        # response object is created. This detects premature Worker cleanup.
        binding = _WORKERS_AI_BINDING.get()
        async for event in _stream_workers_ai_binding(
            binding,
            [{"role": "user", "content": "Probe SSE"}],
        ):
            yield "data: " + json.dumps(event, ensure_ascii=False) + "\n\n"

    return StreamingResponse(body(), media_type="text/event-stream")


@app.get("/hyperdrive-context")
async def hyperdrive_context_probe():
    async def body():
        config = _HYPERDRIVE_CONFIG.get()
        if not config or config.get("host") != "hyperdrive.probe.local":
            raise RuntimeError("Hyperdrive request context was lost before SSE iteration")
        yield "data: hyperdrive-context-ok\\n\\n"

    return StreamingResponse(body(), media_type="text/event-stream")


class Default(WorkerEntrypoint):
    async def fetch(self, request):
        ai_token = bind_workers_ai_binding(_FakeWorkersAI())
        hyperdrive_token = bind_hyperdrive_config(
            host="hyperdrive.probe.local",
            port=5432,
            user="probe",
            password="probe-only-secret",
            database="probe",
        )
        try:
            return await asgi.fetch(app, request.js_object, self.env)
        finally:
            reset_hyperdrive_config(hyperdrive_token)
            reset_workers_ai_binding(ai_token)
