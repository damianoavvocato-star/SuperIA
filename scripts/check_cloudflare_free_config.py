#!/usr/bin/env python3
"""Fail-closed static preflight for SuperIA's free-only Cloudflare configuration.

This checks repository configuration only. It never reads secrets, calls Cloudflare,
deploys resources, or proves that a remote provider/database is operational.
"""
from __future__ import annotations

import json
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
API_CONFIG = ROOT / "services/api/wrangler.jsonc"
EDGE_CONFIG = ROOT / "services/cloudflare-edge/wrangler.jsonc"
HYPERDRIVE_PLACEHOLDER = "REPLACE_WITH_HYPERDRIVE_CONFIG_ID"
D1_PLACEHOLDER = "REPLACE_WITH_D1_DATABASE_ID"


def load_json(path: Path) -> dict:
    # Current Wrangler JSONC files intentionally contain strict JSON (no comments).
    with path.open(encoding="utf-8") as handle:
        value = json.load(handle)
    if not isinstance(value, dict):
        raise ValueError(f"{path.relative_to(ROOT)} must contain a JSON object")
    return value


def validate(api: dict, edge: dict) -> list[str]:
    errors: list[str] = []
    api_vars = api.get("vars", {})
    hyperdrive = api.get("hyperdrive", [])
    ai = api.get("ai", {})
    edge_services = edge.get("services", [])
    d1 = edge.get("d1_databases", [])

    if api.get("workers_dev") is not False:
        errors.append("API Worker must remain private (workers_dev=false)")
    if api_vars.get("SUPERIA_FREE_ONLY") != "true":
        errors.append("SUPERIA_FREE_ONLY must remain true")
    if api_vars.get("SUPERIA_PAIRING_EDGE_RATE_LIMIT_CONFIRMED") != "false":
        errors.append("pairing confirmation must remain false until remote edge tests pass")
    if api.get("limits", {}).get("cpu_ms") != 10:
        errors.append("API Worker CPU cap must remain 10 ms (Workers Free)")
    if ai.get("binding") != "AI":
        errors.append("native Workers AI binding must be named AI")
    if len(hyperdrive) != 1 or hyperdrive[0].get("binding") != "HYPERDRIVE":
        errors.append("API must declare exactly one HYPERDRIVE binding")
    elif hyperdrive[0].get("id") != HYPERDRIVE_PLACEHOLDER:
        errors.append("Hyperdrive ID must remain a placeholder until the free account is verified")

    if edge.get("workers_dev") is not True:
        errors.append("only the edge guard may be public on workers.dev")
    if len(edge_services) != 1 or edge_services[0].get("binding") != "API" or edge_services[0].get("service") != api.get("name"):
        errors.append("edge Service Binding must target the private API Worker")
    if len(d1) != 1 or d1[0].get("binding") != "DB":
        errors.append("edge guard must declare exactly one D1 binding")
    elif d1[0].get("database_id") != D1_PLACEHOLDER:
        errors.append("D1 ID must remain a placeholder until the free account is verified")

    # This sentinel is deliberately unusable: production must receive the real
    # PostgreSQL URL only as a server-side secret after Neon Free is approved.
    if api_vars.get("SUPERIA_DATABASE_URL") != "postgresql://hyperdrive.invalid/superia":
        errors.append("repository must not contain a real database URL")
    return errors


def main() -> int:
    try:
        api = load_json(API_CONFIG)
        edge = load_json(EDGE_CONFIG)
        errors = validate(api, edge)
    except (OSError, json.JSONDecodeError, ValueError) as exc:
        print(f"CONFIGURATION ERROR: {exc}")
        return 1

    if errors:
        for error in errors:
            print(f"BLOCKED: {error}")
        return 1

    print("PASS: free-only, private API, edge-only public entry, 10 ms CPU and pairing fail-closed.")
    print("PASS: no real database URL or production resource IDs are stored in the repository.")
    print("DEPLOYMENT STATUS: BLOCKED as intended; real free accounts/resources and remote tests are still required.")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
