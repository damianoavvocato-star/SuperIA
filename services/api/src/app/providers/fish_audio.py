"""Fail-closed Fish Audio TTS adapter.

The model header is pinned to the documented $0 model. Never omit or infer it:
Fish Audio otherwise defaults to a paid model. This adapter does not retry using
a paid model and does not implement paid speech-to-text endpoints.
"""
import os

import httpx

FISH_AUDIO_TTS_URL = "https://api.fish.audio/v1/tts"
FISH_AUDIO_FREE_MODEL = "s3-pro-free"
MAX_TTS_TEXT_CHARS = 5_000
MAX_TTS_AUDIO_BYTES = 12 * 1024 * 1024


class FishAudioDisabled(RuntimeError):
    pass


class FishAudioUpstreamError(RuntimeError):
    pass


class FishAudioTTS:
    def __init__(self, client: httpx.AsyncClient | None = None) -> None:
        self._client = client

    @staticmethod
    def _credentials() -> str:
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

        headers = {
            "Authorization": f"Bearer {token}",
            "Content-Type": "application/json",
            "model": FISH_AUDIO_FREE_MODEL,
        }
        clean_language = language.strip()
        if not clean_language or len(clean_language) > 12:
            raise ValueError("Codice lingua non valido.")
        payload = {
            "text": clean_text,
            "reference_id": clean_voice,
            "language": clean_language,
            "format": "mp3",
        }

        owns_client = self._client is None
        client = self._client or httpx.AsyncClient(timeout=httpx.Timeout(90.0, connect=10.0))
        try:
            response = await client.post(FISH_AUDIO_TTS_URL, headers=headers, json=payload)
            if response.status_code == 402:
                raise FishAudioUpstreamError("Fish Audio ha rifiutato la richiesta per credito o billing: nessun fallback a modelli a pagamento.")
            if response.status_code in (401, 403):
                raise FishAudioUpstreamError("Credenziali Fish Audio non valide o non autorizzate.")
            if response.status_code == 429:
                raise FishAudioUpstreamError("Limite Fair Use Fish Audio raggiunto; riprova più tardi.")
            if response.status_code >= 400:
                raise FishAudioUpstreamError(f"Fish Audio non disponibile (HTTP {response.status_code}).")
            content_type = response.headers.get("content-type", "").lower()
            if "audio/" not in content_type and "application/octet-stream" not in content_type:
                raise FishAudioUpstreamError("Fish Audio ha restituito un formato inatteso.")
            audio = response.content
            if not audio or len(audio) > MAX_TTS_AUDIO_BYTES:
                raise FishAudioUpstreamError("Dimensione audio vuota o superiore al limite SuperIA.")
            return audio
        except httpx.HTTPError as exc:
            raise FishAudioUpstreamError("Connessione a Fish Audio non riuscita.") from exc
        finally:
            if owns_client:
                await client.aclose()
