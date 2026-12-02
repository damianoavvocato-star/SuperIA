# SuperIA

Assistente AI personale e modulare, con client Android nativo e inferenza esclusivamente online tramite provider gratuiti verificati. Repository indipendente da **Editore Foto e Video IA** e **Imperium_Italia**.

## Regole inderogabili
- Nessun abbonamento, pagamento, ricarica, carta, acquisto, overage fatturabile o fallback a pagamento.
- Sono ammessi crediti gratuiti concessi dai fornitori, anche se contabilizzati in valuta o token. Quando terminano, il provider viene sospeso fino al reset o si passa a un altro provider gratuito approvato.
- Non creare account multipli o ruotare chiavi per aggirare i termini dei fornitori.
- Le chiavi dei provider restano esclusivamente sul backend.
- L'app Android usa il backend SuperIA tramite HTTPS; non contiene modelli LLM locali.
- La cronologia delle conversazioni resta cifrata sul dispositivo; viene inviato al backend solo il contesto necessario alla richiesta.

## Stato attuale — 2 dicembre 2026

### Android
- Chat Compose collegata al client OnlineAssistantClient per richieste HTTPS in streaming SSE a POST /api/v1/chat/stream; il vecchio endpoint non-streaming e il prototipo web sono stati rimossi; SSE è l'unica API chat.
- Pairing individuale tramite POST /api/v1/device/pair; token e ID dispositivo conservati cifrati tramite Android Keystore. Il codice pairing non viene persistito.
- Token individuali memorizzati come hash lato server, revocabili e con scadenza di 90 giorni.
- Cronologia cifrata localmente, memoria di progetto, ricostruzione del contesto e gestione delle richieste pendenti con possibilità di ripresa.
- Importazione PDF, DOCX, TXT e CSV, estrazione testo, archivio cifrato, ricerca lessicale e OCR PDF tramite Tesseract se è disponibile il dizionario italiano.
- La continuità del contesto è un primo incremento implementato, ma va ancora collaudata end-to-end con backend e provider online reali.

### Backend e provider
- Backend FastAPI in services/api/src/app e entrypoint Cloudflare Python in services/api/src/worker.py.
- Unico candidato LLM attualmente ammesso nel router di produzione: binding nativo Cloudflare Workers AI con @cf/zai-org/glm-4.7-flash; nessuna API key nell'app o nel backend. Il router è free-only e sospende il provider quando la quota gratuita finisce o il modello richiede un piano a pagamento.
- Streaming AI collegato al parser SSE. Il bridge JavaScript ReadableStream → Pyodide → FastAPI StreamingResponse è verificato in CI con binding simulato; nessuna inferenza reale eseguita.
- Il Worker API di produzione ha workers_dev=false e non è esposto direttamente. L'unico Worker pubblico previsto è superia-pairing-edge, che limita POST /api/v1/device/pair a 5 tentativi per IP ogni 10 secondi tramite D1 e inoltra al backend via Service Binding.
- Edge guard test superati: concorrenza, HTTP 429/Retry-After, IP pseudonimizzato con HMAC, D1 fail-closed, secret mancante/corto e pass-through delle altre route. Worker edge non ancora distribuito.
- Runtime CI locale: 17 route FastAPI, PostgreSQL effimero tramite Hyperdrive, SSE bridge e configurazione CPU 10 ms superati. Dry-run bundle 28,82 MiB, sotto il limite di 64 MiB. Non è una prova su Cloudflare remoto.
- Neon Free è il candidato PostgreSQL; nessun progetto Neon, D1, Hyperdrive o account Cloudflare è stato creato/attivato. La configurazione Hyperdrive contiene ancora il segnaposto per il database ID.
- Il binding AI reale viene classificato da Wrangler come risorsa remote e richiede un token Cloudflare per la prova locale/deploy; non è stato creato o fornito alcun token. La CI usa un binding mock e non consuma quota.
- Gate ancora aperti: misurare il CPU time reale su Cloudflare Free (10 ms/invocazione), collegare Neon/Hyperdrive/D1 reali, verificare Service Binding e pairing edge in ambiente remoto, eseguire un'inferenza autorizzata e test end-to-end su Android.
- Nessun backend pubblico, database persistente o provider AI è attualmente attivato. Nessun APK generato.
  
## Blocco APK — vincolante
Su richiesta dell'utente, non generare, assemblare, firmare o pubblicare APK intermedi. Il workflow Android deve eseguire soltanto test unitari, senza assembleDebug, assembleRelease o upload di artefatti APK. L'APK definitivo sarà prodotto una sola volta, dopo che tutte le funzioni necessarie alla chat online saranno implementate e verificate end-to-end.

## Gratuità e hosting
- Neon Free è stato verificato come database PostgreSQL permanente senza carta: 100 CU-hours, 1 GB storage e 5 GB egress per progetto/mese; il compute si sospende al raggiungimento dei limiti.
- Hyperdrive Free: 100.000 query database/giorno, reset UTC; le query successive vengono rifiutate, senza addebiti.
- D1 Free per il pairing edge: 5 milioni righe lette e 100.000 scritte/giorno, 5 GB storage; a quota esaurita le query falliscono e il pairing resta bloccato (fail-closed).
- Cloudflare Workers Free include 100.000 richieste/giorno ma solo 10 ms CPU per richiesta; il bundle deve restare entro 64 MiB non compressi. Il dry-run attuale misura 28,82 MiB.
- Non attivare Neon AI Gateway: richiede carta e crediti prepagati. SuperIA usa il binding Workers AI, non il gateway Neon.
- Nessun account o servizio è stato attivato. Non collegare carte o abilitare piani a pagamento.

## Roadmap e verifiche
La roadmap in 16 fasi (0–15) è in docs/ROADMAP.md; il registro operativo aggiornato e la checklist per il completamento della chat online sono in docs/PHASE_TRACKER.md. La migrazione online-only è descritta in docs/ONLINE_ONLY_MIGRATION_PLAN.md.

## Avvio prototipo backend
Requisiti: Python 3.13+ e uv.

```bash
cd services/api
uv sync --group local
PYTHONPATH=src uv run uvicorn app.main:app --host 127.0.0.1 --port 8000 --reload
```

Per eseguire i test backend: `uv sync --group test` e poi `PYTHONPATH=src uv run pytest -q tests`.

Per avviare il Worker Python localmente senza distribuirlo: `uv sync --group workers` e `uv run pywrangler dev --config wrangler.probe.toml`. Il dry-run di build non effettua deploy.

Interfaccia: http://127.0.0.1:8000 — API docs: http://127.0.0.1:8000/docs

## Privacy e sicurezza
La cronologia Android e i testi estratti dai documenti sono cifrati AES-GCM con chiavi non esportabili in Android Keystore. Il backend non va usato per dati altamente riservati finché hosting pubblico, hardening, rate limiting, autenticazione, retention e procedure di cancellazione non sono configurati e verificati.

### Aggiornamento tecnico — streaming chat (21 novembre 2026)
- Implementato il primo percorso SSE autenticato `POST /api/v1/chat/stream`.
- Il router gratuito legge i delta OpenAI-compatible e può passare al provider gratuito successivo soltanto prima del primo token; dopo l'inizio della risposta non concatena un secondo modello e segnala l'interruzione.
- Il client Android legge gli eventi SSE e aggiorna progressivamente il messaggio nella chat Compose; il testo parziale viene salvato in caso di errore/cancellazione.
- Aggiunti test backend per delta, failover pre-token e autenticazione SSE e test Android per le validazioni del nuovo client.
- Stato: implementazione iniziale presente, ma CI non ha ancora restituito esiti verificabili e il test end-to-end con provider reale non è stato eseguito. Non considerare la chat online pronta per produzione.

- Il client Android interrompe anche la connessione HTTP sottostante quando la coroutine viene cancellata, evitando di lasciare una lettura SSE bloccata fino al timeout.


### Richieste chat: retry e deduplicazione
L'app assegna un identificativo stabile a ogni messaggio e lo conserva nella cronologia cifrata. Il backend registra l'esito per dispositivo, rifiuta ID riutilizzati con contenuti diversi e riproduce le risposte già completate senza richiamare il provider. Le risposte memorizzate per il replay sono cifrate AES-GCM; il backend richiede il segreto stabile `SUPERIA_CHAT_IDEMPOTENCY_KEY`, solo server-side. Questa protezione non equivale a exactly-once assoluto in caso di arresto del server tra la generazione del provider e la registrazione della risposta.


### Aggiornamento tecnico — protezione dei tentativi concorrenti
- Ogni acquisizione o recupero di una richiesta riceve un token di proprietà casuale (fencing token); rinnovo lease, errore e completamento sono accettati soltanto dal proprietario corrente.
- Un vecchio stream che riprende dopo il recupero della lease non può più aggiornare, fallire o completare la richiesta appartenente al nuovo tentativo.
- Il database esistente viene aggiornato aggiungendo la colonna lease_token senza eliminare le risposte cifrate già registrate.
- Corretto anche il primo claim: l'inserimento riuscito restituisce immediatamente lo stato claimed e il relativo token, anziché essere scambiato per un duplicato già in elaborazione.
- Aggiunti test per fencing token, recupero lease, retry fallito e migrazione SQLite. Esecuzione CI ancora da verificare; nessun test è dichiarato superato.


### Verifica backend — 23 novembre 2026
GitHub Actions Backend tests, run 577, commit `036a2be916c7828be6c492d43b6b37fcc1dcacd3`: **60 test superati**, 1 warning, nessun test fallito. La verifica include PostgreSQL effimero, streaming SSE, deduplicazione e fencing delle richieste. Non sostituisce il collaudo end-to-end con provider reale e app Android; nessun APK viene generato in questa fase.


## Piano operativo aggiornato — 23 novembre 2026
Il piano esecutivo corrente è [docs/MASTER_MICRO_PHASE_PLAN.md](docs/MASTER_MICRO_PHASE_PLAN.md), articolato in 50 micro-fasi. Il [registro operativo](docs/PHASE_TRACKER.md) contiene i gate obbligatori e prevale sulle descrizioni sintetiche o storiche delle roadmap precedenti. Le fasi 01–04 sono completate; la fase 05 è il prossimo audit operativo. La presenza del codice non equivale a disponibilità online: hosting, database persistente, rate limiting edge e provider reale restano da configurare e verificare. Nessun APK intermedio.


### Verifiche CI — 27 novembre 2026
- Backend tests sul commit `f6daca313b35f911f4eb3c16a6d665c9a57864e6`: **success** (GitHub Actions run `46068234567`).
- Android unit tests sul commit `9af73f2f080ee4f5e53452d83f19fbbb235afe70`: **success** (run `46067889203`); i test strumentali sono stati saltati e non sono conteggiati come superati.
- Nessuna verifica end-to-end con provider reale: hosting HTTPS, database persistente, rate limiting edge, credenziali provider e pairing reale restano non attivati.
