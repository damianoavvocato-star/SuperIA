# SuperIA Python Workers compatibility probe

Questo progetto è esclusivamente un test locale/CI del runtime Python Workers. Importa FastAPI, httpx, PyCryptodome e psycopg; verifica una cifratura AES-GCM in memoria e espone /health e /compat. PyCryptodome è stato scelto per evitare il crash del modulo cryptography osservato nel runtime Pyodide provato da Cloudflare.

- Non apre connessioni PostgreSQL.
- Non usa Hyperdrive, D1, Workers AI, API key o servizi esterni.
- Non contiene credenziali.
- Il workflow avvia soltanto il server locale Wrangler e interroga /health e /compat.
- Non esegue deploy, login Cloudflare, creazione di risorse o APK.

Il superamento prova soltanto che dipendenze e ASGI funzionano nel runtime locale Cloudflare. Non dimostra il limite CPU di produzione, il collegamento Hyperdrive/Neon, lo streaming SSE o la disponibilità del piano Free.
