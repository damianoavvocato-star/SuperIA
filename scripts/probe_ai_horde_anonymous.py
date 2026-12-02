#!/usr/bin/env python3
"""One-shot live smoke test for SuperIA's exact anonymous AI Horde SSE route."""
from __future__ import annotations

import json
import sys
from urllib.error import HTTPError, URLError
from urllib.request import HTTPRedirectHandler, Request, build_opener

BASE = "https://oai.aihorde.net/v1"
ANONYMOUS_KEY = "0000000000"
TIMEOUT_SECONDS = 180
MAX_RESPONSE_BYTES = 512 * 1024
MAX_LINE_CHARACTERS = 64 * 1024
MAX_EVENT_CHARACTERS = 256 * 1024
PROMPT = "Rispondi esattamente con: SUPERIA_HORDE_OK"
CLIENT_TITLE = "SuperIA"


class RejectRedirects(HTTPRedirectHandler):
    def redirect_request(self, req, fp, code, msg, headers, newurl):
        raise RuntimeError("Redirect rifiutato: endpoint inatteso.")


def read_limited(response, limit: int = MAX_RESPONSE_BYTES) -> bytes:
    data = response.read(limit + 1)
    if len(data) > limit:
        raise RuntimeError("Risposta oltre il limite di sicurezza.")
    return data


def select_chat_model(payload: object) -> str:
    if not isinstance(payload, dict) or not isinstance(payload.get("data"), list):
        raise RuntimeError("Catalogo modelli non valido.")
    for item in payload["data"]:
        if not isinstance(item, dict):
            continue
        model_id = item.get("id")
        if isinstance(model_id, str) and model_id.strip() and len(model_id) <= 256:
            return model_id.strip()
    raise RuntimeError("Nessun modello chat online è disponibile.")


def build_chat_payload(model: str, messages: list[dict] | None = None) -> dict:
    return {
        "model": model,
        "messages": messages if messages is not None else [{"role": "user", "content": PROMPT}],
        "stream": True,
        "max_tokens": 32,
        "temperature": 0.0,
    }


def request_json(opener, method: str, url: str, payload: dict | None = None):
    body = None if payload is None else json.dumps(payload, separators=(",", ":")).encode("utf-8")
    headers = {
        "Accept": "application/json",
        "Authorization": f"Bearer {ANONYMOUS_KEY}",
        "User-Agent": "SuperIA-anonymous-probe/1.0",
        "X-Title": CLIENT_TITLE,
    }
    if body is not None:
        headers["Content-Type"] = "application/json"
    request = Request(url, data=body, headers=headers, method=method)
    with opener.open(request, timeout=TIMEOUT_SECONDS) as response:
        if response.status != 200:
            raise RuntimeError(f"HTTP {response.status}")
        return json.loads(read_limited(response))


def consume_sse(response) -> str:
    answer = []
    answer_bytes = 0
    event_chars = 0
    saw_done = False
    while True:
        raw = response.readline(MAX_LINE_CHARACTERS + 1)
        if not raw:
            break
        if len(raw) > MAX_LINE_CHARACTERS:
            raise RuntimeError("Riga SSE oltre il limite.")
        line = raw.decode("utf-8", errors="strict").rstrip("\r\n")
        if line.startswith(":") or not line:
            continue
        if not line.startswith("data:"):
            continue
        data = line[5:].lstrip(" ")
        event_chars += len(data)
        if event_chars > MAX_EVENT_CHARACTERS:
            raise RuntimeError("Evento SSE oltre il limite.")
        if data == "[DONE]":
            saw_done = True
            break
        try:
            event = json.loads(data)
        except json.JSONDecodeError as exc:
            raise RuntimeError("Evento SSE JSON non valido.") from exc
        provider_error = event.get("error") if isinstance(event, dict) else None
        if isinstance(provider_error, dict):
            raise RuntimeError(str(provider_error.get("message", "Errore AI Horde"))[:180])
        choices = event.get("choices", []) if isinstance(event, dict) else []
        if not isinstance(choices, list) or not choices:
            continue
        delta = choices[0].get("delta", {}) if isinstance(choices[0], dict) else {}
        piece = delta.get("content") if isinstance(delta, dict) else None
        if isinstance(piece, str) and piece:
            answer_bytes += len(piece.encode("utf-8"))
            if answer_bytes > MAX_RESPONSE_BYTES:
                raise RuntimeError("Risposta AI oltre il limite.")
            answer.append(piece)
    if not saw_done:
        raise RuntimeError("Stream terminato senza marker [DONE].")
    result = "".join(answer).strip()
    if not result:
        raise RuntimeError("AI Horde ha restituito una risposta vuota.")
    return result


def run_completion(opener, model: str, messages: list[dict]) -> str:
    body = json.dumps(build_chat_payload(model, messages), separators=(",", ":")).encode("utf-8")
    request = Request(
        BASE + "/chat/completions",
        data=body,
        headers={
            "Accept": "text/event-stream",
            "Authorization": f"Bearer {ANONYMOUS_KEY}",
            "Content-Type": "application/json",
            "User-Agent": "SuperIA-anonymous-probe/1.0",
            "X-Title": CLIENT_TITLE,
        },
        method="POST",
    )
    with opener.open(request, timeout=TIMEOUT_SECONDS) as response:
        if response.status != 200:
            raise RuntimeError(f"Chat HTTP {response.status}")
        content_type = response.headers.get("Content-Type", "").split(";", 1)[0].strip().lower()
        if content_type != "text/event-stream":
            raise RuntimeError("Il provider non ha restituito uno stream SSE.")
        return consume_sse(response)


def run_probe(opener) -> dict:
    catalog = request_json(opener, "GET", BASE + "/models")
    model = select_chat_model(catalog)
    first_messages = [{"role": "user", "content": "Rispondi con una breve frase di saluto."}]
    first_reply = run_completion(opener, model, first_messages)
    continued_messages = first_messages + [
        {"role": "assistant", "content": first_reply},
        {"role": "user", "content": "Continuiamo la stessa conversazione. Rispondi soltanto: SECONDA_RISPOSTA_OK"},
    ]
    second_reply = run_completion(opener, model, continued_messages)
    return {"model": model, "first_reply": first_reply, "second_reply": second_reply}


def main() -> int:
    opener = build_opener(RejectRedirects)
    try:
        result = run_probe(opener)
        print("RESULT=PASS")
        print("PROVIDER=ai-horde-anonymous-openai-front")
        print(f"MODEL={result['model']}")
        print(f"FIRST_RESPONSE_TEXT={result['first_reply'][:160]!r}")
        print(f"SECOND_RESPONSE_TEXT={result['second_reply'][:160]!r}")
        print("APIKEY=public-anonymous-key")
        print("INFERENCE_SUBMISSIONS=2")
        print("CONVERSATION_TURNS=2")
        print("RETRIES=0")
        print("PAID_FALLBACK=disabled")
        return 0
    except HTTPError as exc:
        print("RESULT=FAIL")
        print(f"HTTP_STATUS={exc.code}")
        print("DETAIL=Anonymous chat request rejected; no retry attempted.")
        return 1
    except (URLError, TimeoutError, RuntimeError, ValueError, KeyError, TypeError) as exc:
        print("RESULT=FAIL")
        print(f"DETAIL={type(exc).__name__}: {str(exc)[:180]}")
        return 1


if __name__ == "__main__":
    sys.exit(main())
