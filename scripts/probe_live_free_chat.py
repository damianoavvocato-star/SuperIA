#!/usr/bin/env python3
"""Explicit, fail-closed live probe for the first SuperIA AI response.

No inference is sent unless --run-inference is supplied. Credentials are read
only from environment variables and are never printed. This script does not
deploy resources, pair Android devices, or enable pairing.
"""
from __future__ import annotations

import argparse
import json
import os
import sys
from urllib.error import HTTPError, URLError
from urllib.request import HTTPRedirectHandler, Request, build_opener
from urllib.parse import urlsplit


class NoRedirect(HTTPRedirectHandler):
    def redirect_request(self, req, fp, code, msg, headers, newurl):
        return None


def request_json(opener, url: str, token: str | None, method: str = "GET", timeout: int = 20):
    headers = {"Accept": "application/json"}
    if token:
        headers["Authorization"] = f"Bearer {token}"
    req = Request(url, headers=headers, method=method)
    try:
        with opener.open(req, timeout=timeout) as response:
            status = response.status
            raw = response.read(256 * 1024 + 1)
    except HTTPError as exc:
        status = exc.code
        raw = exc.read(256 * 1024 + 1)
    except (URLError, TimeoutError, OSError) as exc:
        raise RuntimeError(f"Connessione non riuscita ({type(exc).__name__}).") from None
    if len(raw) > 256 * 1024:
        raise RuntimeError("Risposta del backend oltre il limite di 256 KiB.")
    try:
        payload = json.loads(raw.decode("utf-8"))
    except (UnicodeDecodeError, json.JSONDecodeError):
        raise RuntimeError(f"Il backend ha restituito una risposta non JSON (HTTP {status}).") from None
    if not isinstance(payload, dict):
        raise RuntimeError(f"Il backend ha restituito un formato inatteso (HTTP {status}).")
    return status, payload


def main() -> int:
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--run-inference", action="store_true",
                        help="invia UNA richiesta reale e consuma una piccola quota AI gratuita")
    args = parser.parse_args()

    base = os.environ.get("SUPERIA_BACKEND_URL", "").strip().rstrip("/")
    admin_token = os.environ.get("SUPERIA_ADMIN_TOKEN", "").strip()
    if not base or not admin_token:
        print("BLOCKED: imposta SUPERIA_BACKEND_URL e SUPERIA_ADMIN_TOKEN nell'ambiente; non inserirli nel repository.")
        return 2
    parsed = urlsplit(base)
    if parsed.scheme != "https" or not parsed.hostname or parsed.username or parsed.password or parsed.query or parsed.fragment:
        print("BLOCKED: SUPERIA_BACKEND_URL deve essere un URL HTTPS pulito, senza credenziali, query o frammenti.")
        return 2

    opener = build_opener(NoRedirect())
    try:
        status, health = request_json(opener, base + "/health", None)
        if status != 200 or health.get("status") != "ok":
            raise RuntimeError(f"Health check non superato (HTTP {status}).")
        print("PASS: endpoint HTTPS raggiungibile (/health).")

        status, readiness = request_json(opener, base + "/api/v1/readiness", admin_token)
        if status not in (200, 503):
            raise RuntimeError(f"Readiness non verificabile (HTTP {status}).")
        if readiness.get("database") != "ok" or readiness.get("device_auth") != "ok" or readiness.get("chat_idempotency") != "ok" or readiness.get("shared_stores") != "ok":
            raise RuntimeError("Infrastruttura non pronta: database, autenticazione, idempotenza o store condivisi non risultano operativi.")
        if readiness.get("provider_configuration") != "configured_not_probed":
            raise RuntimeError("Il provider gratuito non risulta configurato e disponibile, oppure la configurazione è ambigua.")
        if readiness.get("upstream_provider_probe") == "fresh_probe_passed":
            print("PASS: esiste già una probe upstream recente e valida.")
        elif args.run_inference:
            print("INFO: invio una sola probe AI reale; questa operazione consuma quota gratuita.")
            status, probe = request_json(opener, base + "/api/v1/admin/provider-probe", admin_token, method="POST")
            if status != 200 or probe.get("status") != "responding" or probe.get("probe") != "passed":
                raise RuntimeError("La probe AI non ha ricevuto una risposta valida. Nessun fallback a pagamento viene tentato.")
            print("PASS: il provider AI gratuito ha risposto alla probe.")
            status, readiness = request_json(opener, base + "/api/v1/readiness", admin_token)
            if status != 200 or readiness.get("status") != "ready" or readiness.get("upstream_provider_probe") != "fresh_probe_passed":
                raise RuntimeError("La probe è riuscita ma la readiness finale non è pronta.")
            print("PASS: readiness finale ready; il backend è pronto per il successivo test di pairing/chat Android.")
        else:
            print("PASS: database, store e provider risultano configurati; nessuna inferenza è stata inviata.")
            print("NEXT: ripeti con --run-inference soltanto quando autorizzi esplicitamente il consumo di una singola richiesta gratuita.")
        return 0
    except RuntimeError as exc:
        print(f"BLOCKED: {exc}")
        return 1


if __name__ == "__main__":
    sys.exit(main())
