"""Fail-closed Fish Audio TTS adapter.

The model header is pinned to the documented $0 model. Never omit or infer it:
Fish Audio otherwise defaults to a paid model. This adapter does not retry using
a paid model and does not implement paid speech-to-text endpoints.
"""
import os
from collections.abc import Callable
from datetime import date, datetime, timezone

import httpx

FISH_AUDIO_TTS_URL = "https://api.fish.audio/v1/tts"
FISH_AUDIO_FREE_MODEL = "s3-pro-free"
FISH_AUDIO_FREE_UNTIL = date(2026, 12, 31)
MAX_TTS_TEXT_CHARS = 5_000
MAX_TTS_AUDIO_BYTES = 12 * 1024 * 1024


class FishAudioDisabled(RuntimeError):
    pass


class FishAudioUpstreamError(RuntimeError):
    pass


class FishAudioTTS:
    def __init__(
        self,
        client: httpx.AsyncClient | None = None,
        today: Callable[[], date] | None = None,
    ) -> None:
        self._client = client
        self._today = today or (lambda: datetime.now(timezone.utc).date())

    def _credentials(self) -> str:
        # The published $0 window is temporary. Fail closed after its last
        # documented day until a fresh official price/eligibility check is made.
        if self._today() > FISH_AUDIO_FREE_UNTIL:
            raise FishAudioDisabled(
                "La finestra gratuita documentata di Fish Audio è terminata; "
                "SuperIA non passerà a un modello a pagamento."
            )
        if os.environ.get("SUPERIA_FISH_AUDIO_TTS_ENABLED", "").strip().lower() != "true":
            raise FishAudioDisabled("Fish Audio TTS non è abilitato nella configurazione SuperIA.")
        token = os.environ.get("FISH_AUDIO_API_KEY", "").strip()
        if not token:
            raise FishAudioDisabled("Chiave Fish Audio non configurata.")
        return token

    async def synthesize(self, text: str, voice_id: str, language: str = "it") -> bytes:
        token = self._credentials()
        clean_text = text.strip()
        clean_voice = voice_id.strip()
        if not clean_text or len(clean_text) > MAX_TTS_TEXT_CHARS:
            raise ValueError("Il testo deve contenere da 1 a 5.000 caratteri.")
        if not clean_voice or len(clean_voice) > 160:
            raise ValueError("Identificativo voce non valido.")
        clean_language = language.strip()
        if not clean_language or len(clean_language) > 12:
            raise ValueError("Codice lingua non valido.")

        headers = {
            "Authorization": f"Bearer {token}",
            "Content-Type": "application/json",
            "model": FISH_AUDIO_FREE_MODEL,
        }
        payload = {
            "text": clean_text,
            "reference_id": clean_voice,
            "language": clean_language,
            "format": "mp3",
        }

        owns_client = self._client is None
        client = self._client or httpx.AsyncClient(timeout=httpx.Timeout(90.0, connect=10.0))
        try:
            async with client.stream(
                "POST", FISH_AUDIO_TTS_URL, headers=headers, json=payload
            ) as response:
                if response.status_code == 402:
                    raise FishAudioUpstreamError(
                        "Fish Audio ha rifiutato la richiesta per credito o billing: "
                        "nessun fallback a modelli a pagamento."
                    )
                if response.status_code in (401, 403):
                    raise FishAudioUpstreamError("Credenziali Fish Audio non valide o non autorizzate.")
                if response.status_code == 429:
                    raise FishAudioUpstreamError("Limite Fair Use Fish Audio raggiunto; riprova più tardi.")
                if response.status_code >= 400:
                    raise FishAudioUpstreamError(
                        f"Fish Audio non disponibile (HTTP {response.status_code})."
                    )
                content_type = response.headers.get("content-type", "").lower()
                if "audio/" not in content_type and "application/octet-stream" not in content_type:
                    raise FishAudioUpstreamError("Fish Audio ha restituito un formato inatteso.")

                chunks = bytearray()
                async for chunk in response.aiter_bytes():
                    if len(chunks) + len(chunk) > MAX_TTS_AUDIO_BYTES:
                        raise FishAudioUpstreamError(
                            "Audio superiore al limite SuperIA di 12 MiB."
                        )
                    chunks.extend(chunk)
                if not chunks:
                    raise FishAudioUpstreamError("Fish Audio ha restituito un audio vuoto.")
                return bytes(chunks)
        except httpx.HTTPError as exc:
            raise FishAudioUpstreamError("Connessione a Fish Audio non riuscita.") from exc
        finally:
            if owns_client:
                await client.aclose()
