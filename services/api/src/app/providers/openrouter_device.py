"""Per-device OpenRouter adapter with strict free-model enforcement.

The user's OAuth credential is decrypted only for the duration of a request.
Only concrete model IDs ending in :free with explicit zero prompt and completion
pricing are eligible. No dynamic router aliases, paid fallback, or retries.
"""
from __future__ import annotations

import json
from decimal import Decimal, InvalidOperation
from typing import Callable

import httpx

from app.provider_credentials import get_provider_credential
from app.providers.free_router import NoFreeProviderAvailable
from app.providers.sse import _iter_bounded_sse_lines

_MODELS_URL = "https://openrouter.ai/api/v1/models"
_CHAT_URL = "https://openrouter.ai/api/v1/chat/completions"
_MAX_MODEL_CATALOG_BYTES = 2 * 1024 * 1024


def _zero_price(value: object) -> bool:
    try:
        return Decimal(str(value)) == 0
    except (InvalidOperation, ValueError, TypeError):
        return False


def is_verified_free_chat_model(item: object) -> bool:
    """Require a concrete :free chat model and explicit $0 input/output prices."""
    if not isinstance(item, dict):
        return False
    model_id = item.get("id")
    pricing = item.get("pricing")
    architecture = item.get("architecture")
    modalities = architecture.get("output_modalities") if isinstance(architecture, dict) else None
    if not isinstance(model_id, str) or not model_id.endswith(":free"):
        return False
    if model_id == "openrouter/free" or model_id.count("/") != 1:
        return False
    if not isinstance(pricing, dict):
        return False
    if not _zero_price(pricing.get("prompt")) or not _zero_price(pricing.get("completion")):
        return False
    # If modality metadata is present, require text output; missing metadata is
    # tolerated because the chat-completions endpoint itself is the final check.
    if modalities is not None and (not isinstance(modalities, list) or "text" not in modalities):
        return False
    return True


class OpenRouterDeviceAdapter:
    """Single-request, no-retry OpenRouter adapter scoped to one authenticated device."""

    def __init__(
        self,
        database_url: str,
        device_id: str,
        client_factory: Callable[..., httpx.AsyncClient] = httpx.AsyncClient,
    ) -> None:
        self.database_url = database_url
        self.device_id = device_id
        self.client_factory = client_factory

    async def _credential_and_model(self, requested_model: str | None) -> tuple[str, str]:
        key = get_provider_credential(self.database_url, self.device_id, "openrouter")
        if not key:
            raise NoFreeProviderAvailable("Collega OpenRouter per usare i modelli gratuiti autorizzati.")
        try:
            async with self.client_factory(timeout=httpx.Timeout(15.0, connect=5.0)) as client:
                response = await client.get(_MODELS_URL, headers={"Authorization": f"Bearer {key}"})
        except httpx.HTTPError as exc:
            raise NoFreeProviderAvailable("Catalogo OpenRouter temporaneamente non disponibile.") from exc
        if response.status_code in (401, 402, 403, 429):
            raise NoFreeProviderAvailable("OpenRouter non consente in questo momento richieste gratuite; nessun addebito o nuovo tentativo è stato avviato.")
        if response.status_code != 200:
            raise NoFreeProviderAvailable("Catalogo dei modelli gratuiti OpenRouter non disponibile.")
        try:
            payload = response.json()
            data = payload.get("data") if isinstance(payload, dict) else None
            if not isinstance(data, list):
                raise ValueError("invalid catalog")
            eligible = sorted(
                item["id"] for item in data
                if is_verified_free_chat_model(item)
            )
        except (ValueError, TypeError, KeyError):
            raise NoFreeProviderAvailable("Catalogo OpenRouter non verificabile: richiesta bloccata.")
        if requested_model:
            if not requested_model.startswith("openrouter:"):
                raise NoFreeProviderAvailable("Il modello richiesto non appartiene a OpenRouter.")
            candidate = requested_model.removeprefix("openrouter:")
            if candidate not in eligible:
                raise NoFreeProviderAvailable("Il modello richiesto non risulta gratuito con prezzo zero.")
            model = candidate
        else:
            if not eligible:
                raise NoFreeProviderAvailable("OpenRouter non espone modelli chat gratuiti verificabili in questo momento.")
            model = eligible[0]
        return key, model

    async def stream_chat(self, messages: list[dict[str, str]], model: str | None = None):
        key, model_id = await self._credential_and_model(model)
        emitted = False
        done = False
        try:
            async with self.client_factory(
                timeout=httpx.Timeout(90.0, connect=10.0, read=90.0)
            ) as client:
                async with client.stream(
                    "POST",
                    _CHAT_URL,
                    headers={
                        "Authorization": f"Bearer {key}",
                        "Content-Type": "application/json",
                        "Accept": "text/event-stream",
                    },
                    json={"model": model_id, "messages": messages, "stream": True},
                ) as response:
                    if response.status_code in (401, 402, 403, 429):
                        raise NoFreeProviderAvailable("Quota gratuita OpenRouter non disponibile o esaurita; SuperIA ha interrotto la richiesta senza fallback a pagamento.")
                    if response.status_code != 200:
                        raise NoFreeProviderAvailable(f"OpenRouter non disponibile (HTTP {response.status_code}); nessun retry automatico.")
                    async for line in _iter_bounded_sse_lines(response):
                        if not line.startswith("data:"):
                            continue
                        data = line[5:].strip()
                        if not data:
                            continue
                        if data == "[DONE]":
                            done = True
                            break
                        try:
                            payload = json.loads(data)
                        except (ValueError, TypeError):
                            continue
                        if isinstance(payload, dict) and payload.get("error"):
                            raise NoFreeProviderAvailable("OpenRouter ha interrotto la generazione gratuita.")
                        choices = payload.get("choices") or []
                        delta = choices[0].get("delta", {}) if choices else {}
                        piece = delta.get("content") if isinstance(delta, dict) else None
                        if isinstance(piece, list):
                            piece = "".join(
                                part.get("text", "") for part in piece
                                if isinstance(part, dict) and isinstance(part.get("text", ""), str)
                            )
                        if isinstance(piece, str) and piece:
                            emitted = True
                            yield {"event": "delta", "text": piece, "provider": "openrouter", "model": model_id}
        except httpx.HTTPError as exc:
            raise NoFreeProviderAvailable("Connessione OpenRouter interrotta; nessun retry automatico.") from exc
        finally:
            key = ""
        if not done or not emitted:
            raise NoFreeProviderAvailable("OpenRouter non ha completato una risposta testuale valida.")
        yield {"event": "done", "provider": "openrouter", "model": model_id}
