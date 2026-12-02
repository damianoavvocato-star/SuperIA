"""Local-only runtime compatibility probe; it does not connect to external services."""

from fastapi import FastAPI
from cryptography.hazmat.primitives.ciphers.aead import AESGCM
import httpx
import psycopg
from workers import asgi

app = FastAPI(title="SuperIA Python Workers compatibility probe")


@app.get("/health")
async def health() -> dict[str, str]:
    return {"status": "ok", "probe": "superia-python-workers"}


@app.get("/compat")
async def compatibility() -> dict[str, object]:
    key = AESGCM.generate_key(bit_length=128)
    cipher = AESGCM(key)
    nonce = b"superia-probe"
    encrypted = cipher.encrypt(nonce, b"runtime-ok", None)
    decrypted = cipher.decrypt(nonce, encrypted, None)
    if decrypted != b"runtime-ok":
        raise RuntimeError("AES-GCM self-test failed")

    return {
        "fastapi": app.version or "imported",
        "httpx": httpx.__version__,
        "psycopg": psycopg.__version__,
        "cryptography": "AES-GCM-ok",
        "database": "not-connected",
        "external_requests": False,
    }


Default = asgi.entrypoint(app)
