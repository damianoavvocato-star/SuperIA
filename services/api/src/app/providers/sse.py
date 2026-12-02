"""Shared bounded Server-Sent Events line decoder for provider adapters."""
from __future__ import annotations

import httpx

MAX_PROVIDER_SSE_LINE_BYTES = 64 * 1024


async def _iter_bounded_sse_lines(response: httpx.Response):
    """Decode SSE lines incrementally without buffering for a fixed-size read."""
    pending = bytearray()
    scan_from = 0
    async for incoming_chunk in response.aiter_bytes():
        # Process immediately available bytes in bounded slices. Supplying a
        # chunk_size to httpx.aiter_bytes would wait for that many bytes before
        # yielding and could hide partial output if the stream then fails.
        for offset in range(0, len(incoming_chunk), 8 * 1024):
            pending.extend(incoming_chunk[offset:offset + 8 * 1024])
            while True:
                # Resume at the last byte inspected; only that byte can begin
                # a delimiter split across incoming chunks.
                lf_index = pending.find(b"\n", scan_from)
                cr_index = pending.find(b"\r", scan_from)
                delimiter_indexes = [
                    index for index in (lf_index, cr_index) if index >= 0
                ]
                if not delimiter_indexes:
                    if len(pending) > MAX_PROVIDER_SSE_LINE_BYTES:
                        raise ValueError("il provider ha inviato una riga SSE troppo grande (limite 64 KiB UTF-8).")
                    scan_from = max(0, len(pending) - 1)
                    break
                newline = min(delimiter_indexes)
                if newline > MAX_PROVIDER_SSE_LINE_BYTES:
                    raise ValueError("il provider ha inviato una riga SSE troppo grande (limite 64 KiB UTF-8).")
                delimiter_size = 1
                if pending[newline] == 13:
                    if newline + 1 == len(pending):
                        # A CR at the end of a slice may be the first half of CRLF.
                        scan_from = newline
                        break
                    if pending[newline + 1] == 10:
                        delimiter_size = 2
                line = bytes(pending[:newline])
                del pending[:newline + delimiter_size]
                scan_from = 0
                yield line.decode("utf-8")
    # A final CR is a complete delimiter when the upstream closes the stream.
    if pending.endswith(b"\r"):
        line = bytes(pending[:-1])
        if len(line) > MAX_PROVIDER_SSE_LINE_BYTES:
            raise ValueError("il provider ha inviato una riga SSE troppo grande (limite 64 KiB UTF-8).")
        yield line.decode("utf-8")
        pending.clear()
    if len(pending) > MAX_PROVIDER_SSE_LINE_BYTES:
        raise ValueError("il provider ha inviato una riga SSE troppo grande (limite 64 KiB UTF-8).")
    if pending:
        yield bytes(pending).decode("utf-8")
