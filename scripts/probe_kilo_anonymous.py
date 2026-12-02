#!/usr/bin/env python3
"""One-shot, anonymous, zero-price Kilo Gateway smoke test.

No API key, account, retries, paid model fallback, or prompt logging.
Run manually; this sends exactly one short inference request if a currently
listed :free model explicitly reports zero input and output pricing.
"""
from __future__ import annotations

import json
import sys
import time
from urllib.error import HTTPError, URLError
from urllib.request import (
    HTTPRedirectHandler,
    Request,
    build_opener,
)

BASE = "https://ai-gateway.kilo.ai/api/v1"
TIMEOUT_SECONDS = 20
MAX_CATALOG_BYTES = 4 * 1024 * 1024
MAX_RESPONSE_BYTES = 256 * 1024
PROBE_PROMPT = "Rispondi solo con: SUPERIA_KILO_OK"


class RejectRedirects(HTTPRedirectHandler):
    def redirect_request(self, req, fp, code, msg, headers, newurl):
        raise RuntimeError("Redirect rifiutato: endpoint inatteso.")


def read_limited(response, limit: int) -> bytes:
    data = response.read(limit + 1)
    if len(data) > limit:
        raise RuntimeError("Risposta oltre il limite di sicurezza.")
    return data


def is_zero_price(value: object) -> bool:
    # bool is a subclass of int in Python; never treat false/true as pricing.
    if isinstance(value, bool) or value is None:
        return False
    try:
        number = float(value)
        return number == 0.0 and number >= 0.0
    except (TypeError, ValueError, OverflowError):
        return False


def select_free_model(entries: object) -> str:
    if not isinstance(entries, list):
        raise RuntimeError("Formato catalogo non riconosciuto.")
    eligible = []
    for item in entries:
        if not isinstance(item, dict):
            continue
        model_id = item.get("id")
        pricing = item.get("pricing")
        if (
            isinstance(model_id, str)
            and model_id.endswith(":free")
            and isinstance(pricing, dict)
            and is_zero_price(pricing.get("prompt"))
            and is_zero_price(pricing.get("completion"))
        ):
            eligible.append(model_id)
    if not eligible:
        raise RuntimeError("Nessun modello :free con prezzo input/output esplicitamente zero.")
    return sorted(set(eligible))[0]


def main() -> int:
    opener = build_opener(RejectRedirects)
    catalog_request = Request(
        BASE + "/models",
        headers={"Accept": "application/json", "User-Agent": "SuperIA-free-probe/1.0"},
        method="GET",
    )
    started = time.monotonic()
    try:
        with opener.open(catalog_request, timeout=TIMEOUT_SECONDS) as response:
            if response.status != 200:
                raise RuntimeError(f"Catalogo HTTP {response.status}.")
            catalog = json.loads(read_limited(response, MAX_CATALOG_BYTES))
        entries = catalog.get("data") if isinstance(catalog, dict) else None

        # Stable selection; no automatic retry or second-model attempt.
        model_id = select_free_model(entries)
        body = json.dumps(
            {
                "model": model_id,
                "messages": [{"role": "user", "content": PROBE_PROMPT}],
                "stream": False,
                "max_tokens": 24,
                "temperature": 0,
            },
            separators=(",", ":"),
        ).encode("utf-8")
        inference_request = Request(
            BASE + "/chat/completions",
            data=body,
            headers={
                "Accept": "application/json",
                "Content-Type": "application/json",
                "User-Agent": "SuperIA-free-probe/1.0",
            },
            method="POST",
        )
        with opener.open(inference_request, timeout=TIMEOUT_SECONDS) as response:
            if response.status != 200:
                raise RuntimeError(f"Inferenza HTTP {response.status}.")
            payload = json.loads(read_limited(response, MAX_RESPONSE_BYTES))

        choices = payload.get("choices") if isinstance(payload, dict) else None
        message = choices[0].get("message") if isinstance(choices, list) and choices else None
        content = message.get("content") if isinstance(message, dict) else None
        if not isinstance(content, str) or not content.strip():
            raise RuntimeError("Il provider non ha restituito testo.")
        elapsed = time.monotonic() - started
        print("RESULT=PASS")
        print(f"PROVIDER=kilo-anonymous")
        print(f"MODEL={model_id}")
        print(f"LATENCY_SECONDS={elapsed:.2f}")
        print(f"RESPONSE_TEXT={content.strip()[:160]!r}")
        print("AUTHORIZATION_HEADER=absent")
        print("INFERENCE_REQUESTS=1")
        print("PAID_FALLBACK=disabled")
        return 0
    except HTTPError as exc:
        # Never print provider response bodies: they may contain request metadata.
        print(f"RESULT=FAIL")
        print(f"HTTP_STATUS={exc.code}")
        print("DETAIL=Provider rejected the anonymous request; no retry was attempted.")
        return 1
    except (URLError, TimeoutError, RuntimeError, ValueError, KeyError, IndexError, TypeError) as exc:
        print("RESULT=FAIL")
        print(f"DETAIL={type(exc).__name__}: {str(exc)[:180]}")
        return 1


if __name__ == "__main__":
    sys.exit(main())
