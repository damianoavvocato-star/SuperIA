"""Anonymous Kilo Gateway adapter prototype.

Only explicit :free models with zero input/output prices are eligible.
No account, API key, Authorization header, retries, or paid fallback.
This module is deliberately not in the production router allowlist until
the anonymous live probe has passed and provider data terms are approved.
"""
from __future__ import annotations

from dataclasses import dataclass
from typing import Callable

import httpx

KILO_BASE_URL = "https://ai-gateway.kilo.ai/api/v1"
MAX_CATALOG_BYTES = 4 * 1024 * 1024
MAX_COMPLETION_TOKENS = 2048


class KiloAnonymousUnavailable(RuntimeError):
    """Kilo has no demonstrably zero-priced anonymous model or is unavailable."""


def _explicit_zero(value: object) -> bool:
    if value is None or isinstance(value, bool):
        return False
    try:
        number = float(value)
    except (TypeError, ValueError, OverflowError):
        return False
    return number == 0.0


def select_zero_price_free_model(payload: object) -> str:
    """Select one deterministic model only when both token prices are explicit zero."""
    entries = payload.get("data") if isinstance(payload, dict) else None
    if not isinstance(entries, list):
        raise KiloAnonymousUnavailable("Kilo catalog response has an unknown format.")
    eligible: set[str] = set()
    for item in entries:
        if not isinstance(item, dict):
            continue
        model_id = item.get("id")
        pricing = item.get("pricing")
        if (
            isinstance(model_id, str)
            and model_id.endswith(":free")
            and isinstance(pricing, dict)
            and _explicit_zero(pricing.get("prompt"))
            and _explicit_zero(pricing.get("completion"))
        ):
            eligible.add(model_id)
    if not eligible:
        raise KiloAnonymousUnavailable("No explicit zero-price :free model is currently listed.")
    return sorted(eligible)[0]


def _extract_text(payload: object) -> str:
    if not isinstance(payload, dict):
        raise KiloAnonymousUnavailable("Kilo returned an invalid response.")
    choices = payload.get("choices")
    if not isinstance(choices, list) or not choices or not isinstance(choices[0], dict):
        raise KiloAnonymousUnavailable("Kilo returned no chat choices.")
    message = choices[0].get("message")
    content = message.get("content") if isinstance(message, dict) else None
    if isinstance(content, list):
        content = "".join(
            part.get("text", "")
            for part in content
            if isinstance(part, dict) and isinstance(part.get("text", ""), str)
        )
    if not isinstance(content, str) or not content.strip():
        raise KiloAnonymousUnavailable("Kilo returned no text.")
    return content


@dataclass(frozen=True)
class KiloAnonymousResult:
    content: str
    model: str
    provider: str = "kilo-anonymous"


class KiloAnonymousClient:
    """One-turn OpenAI-compatible Kilo client, with strict no-payment behavior."""

    def __init__(
        self,
        client_factory: Callable[..., httpx.AsyncClient] = httpx.AsyncClient,
        base_url: str = KILO_BASE_URL,
    ) -> None:
        if base_url != KILO_BASE_URL:
            raise ValueError("Kilo endpoint must be the official HTTPS gateway.")
        self.client_factory = client_factory
        self.base_url = base_url

    async def chat(self, messages: list[dict[str, str]]) -> KiloAnonymousResult:
        if not messages or any(
            not isinstance(item, dict)
            or item.get("role") not in {"system", "user", "assistant"}
            or not isinstance(item.get("content"), str)
            for item in messages
        ):
            raise ValueError("Chat messages are invalid.")

        timeout = httpx.Timeout(20.0, connect=8.0, read=20.0)
        headers = {"Accept": "application/json", "User-Agent": "SuperIA/0.1"}
        async with self.client_factory(timeout=timeout, follow_redirects=False) as client:
            try:
                catalog_response = await client.get(
                    self.base_url + "/models",
                    headers=headers,
                )
                if catalog_response.status_code != 200:
                    raise KiloAnonymousUnavailable(
                        f"Kilo model catalog returned HTTP {catalog_response.status_code}."
                    )
                if len(catalog_response.content) > MAX_CATALOG_BYTES:
                    raise KiloAnonymousUnavailable("Kilo model catalog exceeded the response limit.")
                model = select_zero_price_free_model(catalog_response.json())

                response = await client.post(
                    self.base_url + "/chat/completions",
                    headers={**headers, "Content-Type": "application/json"},
                    json={
                        "model": model,
                        "messages": messages,
                        "stream": False,
                        "max_tokens": MAX_COMPLETION_TOKENS,
                    },
                )
                if response.status_code == 429:
                    raise KiloAnonymousUnavailable(
                        "Kilo anonymous quota/rate limit reached; stop without retry."
                    )
                if response.status_code in {401, 402, 403}:
                    raise KiloAnonymousUnavailable(
                        "Kilo rejected anonymous free access; no credentials or payment fallback."
                    )
                if response.status_code != 200:
                    raise KiloAnonymousUnavailable(
                        f"Kilo chat returned HTTP {response.status_code}; no retry."
                    )
                return KiloAnonymousResult(
                    content=_extract_text(response.json()),
                    model=model,
                )
            except KiloAnonymousUnavailable:
                raise
            except (httpx.HTTPError, ValueError, TypeError) as exc:
                raise KiloAnonymousUnavailable(
                    f"Kilo anonymous request failed ({type(exc).__name__}); no retry."
                ) from exc


    async def stream_chat(self, messages: list[dict[str, str]]):
        """Yield OpenAI-compatible SSE deltas; never retry or switch to paid models."""
        import json
        from app.providers.free_router import _iter_bounded_sse_lines

        if not messages or any(
            not isinstance(item, dict)
            or item.get("role") not in {"system", "user", "assistant"}
            or not isinstance(item.get("content"), str)
            for item in messages
        ):
            raise ValueError("Chat messages are invalid.")

        timeout = httpx.Timeout(90.0, connect=8.0, read=90.0)
        headers = {"Accept": "application/json", "User-Agent": "SuperIA/0.1"}
        emitted = False
        completed = False
        async with self.client_factory(timeout=timeout, follow_redirects=False) as client:
            try:
                catalog_response = await client.get(
                    self.base_url + "/models",
                    headers=headers,
                )
                if catalog_response.status_code != 200:
                    raise KiloAnonymousUnavailable(
                        f"Kilo model catalog returned HTTP {catalog_response.status_code}."
                    )
                if len(catalog_response.content) > MAX_CATALOG_BYTES:
                    raise KiloAnonymousUnavailable("Kilo model catalog exceeded the response limit.")
                model = select_zero_price_free_model(catalog_response.json())

                async with client.stream(
                    "POST",
                    self.base_url + "/chat/completions",
                    headers={**headers, "Content-Type": "application/json", "Accept": "text/event-stream"},
                    json={
                        "model": model,
                        "messages": messages,
                        "stream": True,
                        "max_tokens": MAX_COMPLETION_TOKENS,
                    },
                ) as response:
                    if response.status_code == 429:
                        raise KiloAnonymousUnavailable(
                            "Kilo anonymous quota/rate limit reached; stop without retry."
                        )
                    if response.status_code in {401, 402, 403}:
                        raise KiloAnonymousUnavailable(
                            "Kilo rejected anonymous free access; no credentials or payment fallback."
                        )
                    if response.status_code != 200:
                        raise KiloAnonymousUnavailable(
                            f"Kilo streaming chat returned HTTP {response.status_code}; no retry."
                        )

                    provider_error = None
                    async for line in _iter_bounded_sse_lines(response):
                        if line.startswith("event:") and line[6:].strip() == "error":
                            provider_error = "Kilo reported a streaming error."
                            continue
                        if not line.startswith("data:"):
                            continue
                        data = line[5:].strip()
                        if not data:
                            continue
                        if data == "[DONE]":
                            completed = True
                            break
                        try:
                            payload = json.loads(data)
                        except (ValueError, TypeError):
                            continue
                        if not isinstance(payload, dict):
                            continue
                        error = payload.get("error")
                        if error:
                            if isinstance(error, dict):
                                error = error.get("message") or error.get("code") or "unknown error"
                            provider_error = str(error)[:300]
                            continue
                        choices = payload.get("choices") or []
                        delta = choices[0].get("delta", {}) if choices and isinstance(choices[0], dict) else {}
                        piece = delta.get("content") if isinstance(delta, dict) else None
                        if isinstance(piece, list):
                            piece = "".join(
                                part.get("text", "") for part in piece
                                if isinstance(part, dict) and isinstance(part.get("text", ""), str)
                            )
                        if isinstance(piece, str) and piece:
                            emitted = True
                            yield {
                                "event": "delta",
                                "text": piece,
                                "provider": "kilo-anonymous",
                                "model": model,
                            }
                    if provider_error:
                        raise KiloAnonymousUnavailable(
                            f"Kilo streaming error ({provider_error}); no retry."
                        )
                    if not completed:
                        raise KiloAnonymousUnavailable(
                            "Kilo stream ended without [DONE]; no retry."
                        )
                    if not emitted:
                        raise KiloAnonymousUnavailable(
                            "Kilo stream completed without text; no retry."
                        )
                    yield {
                        "event": "done",
                        "provider": "kilo-anonymous",
                        "model": model,
                    }
            except KiloAnonymousUnavailable:
                raise
            except (httpx.HTTPError, ValueError, TypeError, UnicodeDecodeError) as exc:
                raise KiloAnonymousUnavailable(
                    f"Kilo anonymous stream failed ({type(exc).__name__}); no retry."
                ) from exc
