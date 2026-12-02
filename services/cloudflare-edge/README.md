# SuperIA pairing edge guard

Componente Cloudflare Worker isolato che protegge esclusivamente `POST /api/v1/device/pair` prima di inoltrare le richieste al backend FastAPI tramite Service Binding.

## Policy implementata

- Massimo 5 tentativi per IP in una finestra fissa di 10 secondi.
- Contatore atomico condiviso su D1 tramite singolo `INSERT ... ON CONFLICT ... RETURNING`.
- IP Cloudflare letto esclusivamente da `CF-Connecting-IP`; non viene accettato un header IP scelto dal client.
- L'IP grezzo non viene scritto nel database: viene conservato soltanto un HMAC-SHA-256 con segreto server-side casuale di almeno 32 byte; segreto mancante o troppo corto blocca il pairing (fail-closed).
- Soglia superata: HTTP 429 con `Retry-After`.
- D1, binding o header IP mancanti, oppure errore/quota D1: HTTP 503 e pairing non inoltrato (fail-closed).
- Le altre route vengono inoltrate senza consumare il budget del pairing.
- Pulizia giornaliera delle righe non aggiornate da 24 ore; il fallimento della pulizia non modifica la decisione di sicurezza.

La finestra fissa può consentire un burst al confine tra due finestre. La soglia è una prima difesa di rete, non sostituisce controlli applicativi, protezioni anti-automazione o monitoraggio degli abusi.

## Dipendenze di deployment non ancora soddisfatte

1. Il Worker backend `superia-api` deve essere portato e collaudato su un runtime compatibile.
2. Deve essere creato un database D1 e sostituito il segnaposto `database_id` in `wrangler.jsonc`.
3. Il segreto `PAIRING_IP_HASH_SECRET` deve essere generato casualmente con almeno 32 byte e configurato come secret Cloudflare; non inserirlo in repository o nell'app Android.
4. Le migrazioni D1 devono essere applicate.
5. Il Service Binding `API` deve puntare al servizio backend reale.
6. Devono essere verificati in ambiente Cloudflare test HTTP 429, errore D1 fail-closed, IP header affidabile, concorrenza e comportamento a quota D1 esaurita.

**Nessun deploy, database, account, secret o provider è stato creato/attivato da questo repository.**
