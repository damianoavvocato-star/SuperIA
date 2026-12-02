"""Local-only runtime compatibility probe; it does not connect to external services."""

from fastapi import FastAPI
from Crypto.Cipher import AES
from Crypto.Random import get_random_bytes
import httpx
import psycopg
from workers import asgi

app = FastAPI(title="SuperIA Python Workers compatibility probe")


@app.get("/health")
async def health() -> dict[str, str]:
    return {"status": "ok", "probe": "superia-python-workers"}


@app.get("/compat")
async def compatibility() -> dict[str, object]:
    key = get_random_bytes(16)
    nonce = get_random_bytes(12)
    cipher = AES.new(key, AES.MODE_GCM, nonce=nonce, mac_len=16)
    encrypted, tag = cipher.encrypt_and_digest(b"runtime-ok")
    verifier = AES.new(key, AES.MODE_GCM, nonce=nonce, mac_len=16)
    decrypted = verifier.decrypt_and_verify(encrypted, tag)
    if decrypted != b"runtime-ok":
        raise RuntimeError("AES-GCM self-test failed")

    return {
        "fastapi": app.version or "imported",
        "httpx": httpx.__version__,
        "psycopg": psycopg.__version__,
        "pycryptodome": "AES-GCM-ok",
        "database": "not-connected",
        "external_requests": False,
    }


Default = asgi.entrypoint(app)
