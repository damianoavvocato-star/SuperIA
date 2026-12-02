#!/usr/bin/env python3
"""One-shot anonymous AI Horde text-chat probe.

This revision triggers the first bounded GitHub Actions smoke test; the probe remains one-shot.

Uses the official chat endpoint without an apikey header. It submits exactly
one short synthetic request, caps the request at one internal kudos, never
retries submission, and cancels the queued job if the bounded poll expires.
"""
from __future__ import annotations

import json
import sys
import time
from urllib.error import HTTPError, URLError
from urllib.request import HTTPRedirectHandler, Request, build_opener

BASE = "https://aihorde.net/api/v2"
TIMEOUT_SECONDS = 12
MAX_RESPONSE_BYTES = 512 * 1024
MAX_POLLS = 8
POLL_INTERVAL_SECONDS = 5
PROBE_PROMPT = "Rispondi solo con: SUPERIA_HORDE_OK"
CLIENT_AGENT = "SuperIA:0.1.0:https://github.com/damianoavvocato-star/SuperIA"


class RejectRedirects(HTTPRedirectHandler):
    def redirect_request(self, req, fp, code, msg, headers, newurl):
        raise RuntimeError("Redirect rifiutato: endpoint inatteso.")


def read_limited(response, limit: int = MAX_RESPONSE_BYTES) -> bytes:
    data = response.read(limit + 1)
    if len(data) > limit:
        raise RuntimeError("Risposta oltre il limite di sicurezza.")
    return data


def select_chat_model(entries: object) -> str:
    if not isinstance(entries, list):
        raise RuntimeError("Catalogo modelli non valido.")
    eligible = []
    for item in entries:
        if not isinstance(item, dict):
            continue
        name = item.get("name")
        chat = item.get("chat")
        workers = chat.get("workers") if isinstance(chat, dict) else None
        if (
            isinstance(name, str)
            and name.strip()
            and isinstance(workers, int)
            and not isinstance(workers, bool)
            and workers > 0
        ):
            eligible.append((workers, name))
    if not eligible:
        raise RuntimeError("Nessun modello chat con worker online.")
    eligible.sort(key=lambda item: (-item[0], item[1]))
    return eligible[0][1]


def build_chat_payload(model: str) -> dict:
    return {
        "model": model,
        "messages": [{"role": "user", "content": PROBE_PROMPT}],
        "max_tokens": 24,
        "temperature": 0,
        "n": 1,
        "horde": {
            "max_kudos": 1,
            "availability_mode": "fail_fast",
            "context_fit": "reject",
            "conformance": "best_effort",
            "include_reasoning": False,
        },
    }


def extract_reply(status: object) -> str:
    if not isinstance(status, dict) or status.get("done") is not True:
        raise RuntimeError("La richiesta non risulta completata.")
    generations = status.get("generations")
    if not isinstance(generations, list) or not generations:
        raise RuntimeError("Il provider non ha restituito generazioni.")
    message = generations[0].get("message") if isinstance(generations[0], dict) else None
    content = message.get("content") if isinstance(message, dict) else None
    if not isinstance(content, str) or not content.strip():
        raise RuntimeError("La risposta del provider è vuota.")
    return content.strip()


def request_json(opener, method: str, url: str, payload: dict | None = None):
    body = None if payload is None else json.dumps(payload, separators=(",", ":")).encode("utf-8")
    headers = {
        "Accept": "application/json",
        "Client-Agent": CLIENT_AGENT,
        "User-Agent": "SuperIA-anonymous-probe/1.0",
    }
    if body is not None:
        headers["Content-Type"] = "application/json"
    request = Request(url, data=body, headers=headers, method=method)
    with opener.open(request, timeout=TIMEOUT_SECONDS) as response:
        if response.status not in (200, 202):
            raise RuntimeError(f"HTTP {response.status}")
        return json.loads(read_limited(response)), response.status


def run_probe(opener, sleep_fn=time.sleep) -> dict:
    models, _ = request_json(
        opener, "GET", BASE + "/status/models?type=text&chat=true&model_state=known"
    )
    model = select_chat_model(models)
    accepted, status_code = request_json(
        opener, "POST", BASE + "/generate/chat/async", build_chat_payload(model)
    )
    request_id = accepted.get("id") if isinstance(accepted, dict) else None
    if not isinstance(request_id, str) or not request_id:
        raise RuntimeError("Il provider non ha restituito l'ID della richiesta.")
    kudos = accepted.get("kudos")
    if isinstance(kudos, (int, float)) and not isinstance(kudos, bool) and kudos > 1:
        raise RuntimeError("Costo interno oltre il limite di un kudos.")

    for attempt in range(MAX_POLLS):
        status, _ = request_json(
            opener, "GET", BASE + "/generate/chat/status/" + request_id
        )
        if status.get("faulted") is True:
            raise RuntimeError("Il worker ha segnalato un errore.")
        if status.get("done") is True:
            return {
                "model": model,
                "request_status": status_code,
                "reply": extract_reply(status),
            }
        if status.get("is_possible") is False:
            raise RuntimeError("Nessun worker compatibile può completare la richiesta.")
        if attempt + 1 < MAX_POLLS:
            sleep_fn(POLL_INTERVAL_SECONDS)

    # Best-effort cancellation; never submit a second inference request.
    try:
        request = Request(
            BASE + "/generate/chat/status/" + request_id,
            headers={"Accept": "application/json", "Client-Agent": CLIENT_AGENT},
            method="DELETE",
        )
        with opener.open(request, timeout=TIMEOUT_SECONDS):
            pass
    except Exception:
        pass
    raise RuntimeError("Timeout: richiesta annullata o scaduta senza risposta.")


def main() -> int:
    opener = build_opener(RejectRedirects)
    try:
        result = run_probe(opener)
        print("RESULT=PASS")
        print("PROVIDER=ai-horde-anonymous")
        print(f"MODEL={result['model']}")
        print(f"HTTP_SUBMIT_STATUS={result['request_status']}")
        print(f"RESPONSE_TEXT={result['reply'][:160]!r}")
        print("APIKEY_HEADER=absent")
        print("INFERENCE_SUBMISSIONS=1")
        print("MAX_INTERNAL_KUDOS=1")
        print("PAID_FALLBACK=disabled")
        return 0
    except HTTPError as exc:
        print("RESULT=FAIL")
        print(f"HTTP_STATUS={exc.code}")
        print("DETAIL=Anonymous chat request rejected; no resubmission attempted.")
        return 1
    except (URLError, TimeoutError, RuntimeError, ValueError, KeyError, TypeError) as exc:
        print("RESULT=FAIL")
        print(f"DETAIL={type(exc).__name__}: {str(exc)[:180]}")
        return 1


if __name__ == "__main__":
    sys.exit(main())
