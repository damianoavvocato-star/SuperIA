"""Offline runtime probe for the Workers AI ReadableStream-to-Python bridge."""

from pyodide.code import run_js
from workers import Response, WorkerEntrypoint

from app.providers.free_router import (
    WORKERS_AI_BINDING_MODEL,
    _stream_workers_ai_binding,
)

_STREAM_FACTORY = run_js(
    """
    () => {
      const encoder = new TextEncoder();
      const chunks = [
        'data: {"choices":[{"delta":{"content":"Risposta "}}]}\\n\\n',
        'data: {"choices":[{"delta":{"content":"in streaming"}}]}\\n\\n',
        'data: [DONE]\\n\\n',
      ];
      return new ReadableStream({
        start(controller) {
          for (const chunk of chunks) controller.enqueue(encoder.encode(chunk));
          controller.close();
        },
      });
    }
    """
)


class _FakeWorkersAI:
    async def run(self, model, inputs):
        if model != WORKERS_AI_BINDING_MODEL or inputs.get("stream") is not True:
            raise AssertionError("Unexpected Workers AI probe request")
        return _STREAM_FACTORY()


class Default(WorkerEntrypoint):
    async def fetch(self, request):
        events = [
            event
            async for event in _stream_workers_ai_binding(
                _FakeWorkersAI(),
                [{"role": "user", "content": "Probe SSE"}],
            )
        ]
        return Response.json(events)
