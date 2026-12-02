const PAIRING_PATH = "/api/v1/device/pair";
const WINDOW_SECONDS = 10;
const MAX_ATTEMPTS_PER_WINDOW = 5;

const UPSERT_PAIRING_COUNTER = `
INSERT INTO pairing_ip_limits (ip_hash, window_start, request_count, updated_at)
VALUES (?, ?, 1, ?)
ON CONFLICT(ip_hash) DO UPDATE SET
  request_count = CASE
    WHEN pairing_ip_limits.window_start = excluded.window_start
      THEN pairing_ip_limits.request_count + 1
    ELSE 1
  END,
  window_start = excluded.window_start,
  updated_at = excluded.updated_at
RETURNING request_count
`;

function jsonError(status, detail, headers = {}) {
  return new Response(JSON.stringify({ detail }), {
    status,
    headers: {
      "content-type": "application/json; charset=utf-8",
      "cache-control": "no-store",
      ...headers,
    },
  });
}

async function hashClientIp(ip, secret) {
  const key = await crypto.subtle.importKey(
    "raw",
    new TextEncoder().encode(secret),
    { name: "HMAC", hash: "SHA-256" },
    false,
    ["sign"],
  );
  const digest = await crypto.subtle.sign("HMAC", key, new TextEncoder().encode(ip));
  return Array.from(new Uint8Array(digest), (byte) =>
    byte.toString(16).padStart(2, "0"),
  ).join("");
}

/**
 * Fixed-window, shared D1 counter. Raw client IPs never leave this function
 * and are never stored. Any missing binding, invalid input, or D1 error fails
 * closed so pairing cannot become publicly reachable without its guard.
 */
export async function consumePairingAttempt(request, env, nowSeconds = Math.floor(Date.now() / 1000)) {
  const clientIp = request.headers.get("CF-Connecting-IP");
  const secret = env.PAIRING_IP_HASH_SECRET;

  if (
    !clientIp ||
    typeof secret !== "string" ||
    new TextEncoder().encode(secret).byteLength < 32 ||
    !env.DB
  ) {
    return { allowed: false, unavailable: true };
  }

  try {
    const ipHash = await hashClientIp(clientIp, secret);
    const windowStart = Math.floor(nowSeconds / WINDOW_SECONDS) * WINDOW_SECONDS;
    const row = await env.DB.prepare(UPSERT_PAIRING_COUNTER)
      .bind(ipHash, windowStart, nowSeconds)
      .first();

    const count = Number(row?.request_count);
    if (!Number.isSafeInteger(count) || count < 1) {
      return { allowed: false, unavailable: true };
    }

    return {
      allowed: count <= MAX_ATTEMPTS_PER_WINDOW,
      unavailable: false,
      retryAfter: Math.max(1, windowStart + WINDOW_SECONDS - nowSeconds),
      count,
    };
  } catch {
    // Do not leak D1 errors, SQL, bindings, or infrastructure details.
    return { allowed: false, unavailable: true };
  }
}

async function forwardToApi(request, env) {
  if (!env.API || typeof env.API.fetch !== "function") {
    return jsonError(503, "Servizio temporaneamente non disponibile.");
  }
  try {
    return await env.API.fetch(request);
  } catch {
    return jsonError(503, "Servizio temporaneamente non disponibile.");
  }
}

export default {
  async fetch(request, env) {
    const url = new URL(request.url);

    if (url.pathname === PAIRING_PATH && request.method === "POST") {
      const decision = await consumePairingAttempt(request, env);
      if (decision.unavailable) {
        return jsonError(503, "Associazione dispositivo temporaneamente non disponibile.");
      }
      if (!decision.allowed) {
        return jsonError(429, "Troppi tentativi di associazione. Riprova tra poco.", {
          "retry-after": String(decision.retryAfter),
        });
      }
    }

    return forwardToApi(request, env);
  },

  async scheduled(_controller, env) {
    // Keep one counter row per observed IP hash; never retain raw IP addresses.
    // Cleanup is best-effort and does not participate in the pairing decision.
    try {
      await env.DB.prepare(
        "DELETE FROM pairing_ip_limits WHERE updated_at < ?",
      ).bind(Math.floor(Date.now() / 1000) - 86400).run();
    } catch {
      // Expired rows are harmless; the next scheduled cleanup can retry.
    }
  },
};

export const pairingRateLimitPolicy = Object.freeze({
  path: PAIRING_PATH,
  windowSeconds: WINDOW_SECONDS,
  maxAttempts: MAX_ATTEMPTS_PER_WINDOW,
});
