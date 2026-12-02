# Verifica infrastruttura gratuita per SuperIA

Aggiornato: 2 dicembre 2026. Solo ricerca documentale e valutazione architetturale: nessun account o servizio attivato.

## Decisione preliminare aggiornata

La combinazione più promettente da prototipare è:

**Cloudflare Workers Free (edge + Python Worker/FastAPI) + Hyperdrive + Neon Free Postgres. D1 viene usato soltanto per il contatore anti-abuso del pairing.**

Questo evita di riscrivere subito il livello di persistenza: Cloudflare documenta Hyperdrive per Python Workers e dichiara psycopg tra i driver PostgreSQL testati. Il codice SuperIA usa già PostgreSQL tramite psycopg. Non è ancora dimostrato che l'app FastAPI completa sia compatibile con il runtime, né che rispetti il limite CPU Free.

## Cloudflare Workers Free e Python Workers

- Workers Free: 100.000 richieste al giorno, 10 ms CPU per richiesta, 128 MB RAM e 50 subrequests per richiesta.
- Il piano Free è soggetto a limiti giornalieri; non si deve abilitare Workers Paid, billing o spesa automatica.
- FastAPI è documentato come supportato tramite ASGI.
- Python Workers e Hyperdrive in Python sono indicati dalla documentazione come funzionalità Beta.
- Rischio fondamentale: 10 ms CPU è un limite stretto. FastAPI, validazione Pydantic, crittografia e parsing possono superarlo; i tempi di attesa su rete/DB non contano come CPU, ma il lavoro Python sì. Il runtime può tollerare sforamenti occasionali, non un carico costantemente sopra il limite.
- Prima di considerare questa soluzione adatta, occorre misurare CPU e startup con il backend reale e verificare le richieste chat SSE. Se il backend supera stabilmente 10 ms, Workers Free non è un hosting affidabile per questo progetto: non si passa a Workers Paid.

## Database principale: Neon Free tramite Hyperdrive

Neon dichiara un piano Free continuativo:
- 100 CU-hours per progetto al mese;
- 1 GB Postgres per progetto;
- 5 GB di trasferimento pubblico per progetto al mese;
- compute che va in scale-to-zero dopo 5 minuti senza attività;
- 6 ore di cronologia di ripristino; backup pianificati non inclusi;
- se si esauriscono compute o trasferimento, il compute viene sospeso fino al reset o a un upgrade; superare lo storage blocca le scritture. Non viene effettuato un addebito automatico sul piano Free.
- Neon dichiara che il piano Free non richiede carta di credito.

Hyperdrive è incluso nel piano Cloudflare Free e documenta:
- supporto a Python Workers e driver PostgreSQL, inclusi psycopg;
- pooling gestito delle connessioni;
- massimo circa 20 connessioni verso il database per configurazione nel piano Free;
- limite di 100.000 query al giorno nel piano Workers Free;
- timeout connessioni origin inattive di 10 minuti.

### Compatibilità ancora da dimostrare

- La documentazione Hyperdrive elenca psycopg come driver supportato, ma richiede una connessione costruita con i valori del binding HYPERDRIVE; il backend deve ricevere questi parametri per-request senza usare variabili globali condivise tra richieste.
- Cloudflare avverte che le operazioni DB sincrone in Python Workers devono essere serializzate con un asyncio.Lock. L'attuale backend apre/chiude connessioni sincrone in funzioni condivise; serve un adattamento controllato o un percorso asincrono, più test di concorrenza. Non basta sostituire una variabile URL.
- Il Free tier Neon non garantisce disponibilità continua: il database può dormire e riattivarsi alla prima query; il ripristino automatico dopo esaurimento compute avviene al reset del periodo. Nessun SLA o backup pianificato nel Free.
- Per l'uso in Italia va selezionata una regione database UE quando si crea il progetto, se disponibile per il piano/account.

## D1 soltanto per il rate limit edge

D1 non viene più considerato il database principale del backend. È usato dal Worker JavaScript edge per un solo contatore di pairing, con un record per hash IP.

Quote Free pubblicate: 5 milioni righe lette/giorno, 100.000 righe scritte/giorno, 500 MB per database e 5 GB complessivi. Al superamento delle quote le operazioni vengono rifiutate; il filtro pairing fallisce chiuso con HTTP 503. Il Worker usa una singola scrittura atomica per tentativo.

## Rate limiting del pairing

Il WAF Free ufficiale consente una sola regola di rate limiting: match basato sul percorso, contatore per IP, finestra di 10 secondi e blocco di 10 secondi. Tuttavia, le regole WAF sono legate a una zona/dominio controllato dall'utente. Il dominio `workers.dev` è gestito da Cloudflare, non è una zona DNS dell'utente: non si può presumere di poter applicare lì la propria regola WAF.

Cloudflare offre anche un Rate Limiting binding per Workers, ma la documentazione lo definisce approssimativo e separato per località Cloudflare; le richieste possono superare la soglia mentre i contatori si aggiornano. Non va usato come unica difesa contro il brute force del pairing.

**Prototipo realizzato:** il Worker services/cloudflare-edge applica già il controllo IP su D1 prima dell'inoltro. Restano da verificare D1 reale, header IP nel runtime e HTTP 429/503 dopo deployment autorizzato.

## Workers AI

Il piano Free include 10.000 Neurons al giorno condivisi tra i modelli Workers AI. La documentazione Cloudflare indica `@cf/zai-org/glm-4.7-flash` tra i modelli disponibili sul piano Free. La quota è condivisa: cambiare modello non crea una nuova quota né un provider indipendente.

Il router deve mantenere un hard-stop persistente al segnale di quota giornaliera esaurita e non deve passare a Workers Paid o crediti prepagati. Prima di abilitare il provider occorre una verifica manuale del piano/account e del comportamento effettivo di rifiuto a quota zero.

## Perché Render Free non viene scelto come database

Render Postgres Free scade dopo 30 giorni, non offre backup e il Web Service Free va in sleep dopo 15 minuti senza traffico. Il filesystem è effimero. La documentazione Render avverte inoltre che il traffico outbound oltre le quote incluse può essere fatturato. Non è adatto come archivio persistente principale per SuperIA con requisito di costo zero garantito.

## Sequenza tecnica successiva

1. Creare un prototipo isolato Python Worker/FastAPI con Hyperdrive e Neon, senza segreti né deployment.
2. Adattare l'iniezione per-request dei parametri Hyperdrive e serializzare in sicurezza le operazioni psycopg sincrone, oppure progettare la migrazione async.
3. Verificare schema, pairing, token, rate limit, idempotenza e lease su PostgreSQL compatibile.
4. Verificare FastAPI/ASGI, crittografia, dipendenze e streaming SSE nel runtime Python Workers.
5. Misurare CPU per richiesta: se supera stabilmente i 10 ms del piano Free, scartare il runtime senza passare a pagamento.
6. Testare Neon scale-to-zero, risveglio, esaurimento CU/egress e blocco delle scritture a storage pieno.
7. Eseguire CI backend e Worker locale; nessun test live su provider.
8. Solo dopo esito positivo rivalutare il deployment, che resta subordinato ad autorizzazione esplicita.

## Fonti ufficiali

- Cloudflare Workers Free: https://www.cloudflare.com/plans/developer-platform/
- Limiti Workers: https://developers.cloudflare.com/workers/platform/limits/
- Python Workers: https://developers.cloudflare.com/workers/languages/python/
- Hyperdrive Python Workers/psycopg: https://developers.cloudflare.com/hyperdrive/examples/python-workers/
- Hyperdrive limiti: https://developers.cloudflare.com/hyperdrive/platform/limits/
- Hyperdrive pricing: https://developers.cloudflare.com/workers/platform/pricing/
- Neon Free plan: https://github.com/neondatabase/website/blob/main/content/faqs/free-plan-limits-and-quotas.md
- Neon Free plan update: https://neon.com/blog/neon-free-plan-1-gb-per-project
- FastAPI su Python Workers: https://developers.cloudflare.com/workers/languages/python/packages/fastapi/
- Python FFI e binding: https://developers.cloudflare.com/workers/languages/python/ffi/
- D1 prezzi: https://developers.cloudflare.com/d1/platform/pricing/
- D1 limiti: https://developers.cloudflare.com/d1/platform/limits/
- Workers AI prezzi: https://developers.cloudflare.com/workers-ai/platform/pricing/
- Modelli Workers AI: https://developers.cloudflare.com/workers-ai/models/
- WAF Rate Limiting: https://developers.cloudflare.com/waf/rate-limiting-rules/
- Rate Limiting binding Worker: https://developers.cloudflare.com/workers/runtime-apis/bindings/rate-limit/
- workers.dev: https://developers.cloudflare.com/workers/configuration/routing/workers-dev/
- Render Free: https://render.com/docs/free


## Prototipo edge pairing realizzato — 2 dicembre 2026

È stato aggiunto `services/cloudflare-edge`, un Worker indipendente che può stare davanti al backend attraverso un Service Binding:

- intercetta esclusivamente `POST /api/v1/device/pair`;
- applica una finestra fissa di 10 secondi e massimo 5 tentativi per IP;
- usa un singolo UPSERT D1 con `RETURNING`, così incremento e decisione derivano dalla stessa scrittura atomica;
- legge l'IP soltanto da `CF-Connecting-IP`, calcola un HMAC-SHA-256 con segreto server-side e non salva l'IP grezzo;
- restituisce 429 con `Retry-After` oltre soglia;
- restituisce 503 e non inoltra il pairing se manca l'IP, il binding, il segreto o se D1 fallisce;
- inoltra le altre route senza consumare il contatore pairing;
- include migrazione SQL e pulizia giornaliera delle righe hash inattive da 24 ore.

### Test effettuati

- 11 test Node locali superati, inclusi tentativi concorrenti simulati, reset finestra, 429, 503 fail-closed, assenza header IP, non persistenza IP grezzo e forwarding delle altre route.
- La query UPSERT con `RETURNING` è stata eseguita anche contro SQLite locale: incremento progressivo e reset finestra verificati.
- Questi test non sostituiscono un test con D1 reale né una prova di carico nel runtime Cloudflare.
- Il workflow GitHub Actions dedicato è stato aggiunto; esito CI remoto non ancora acquisito.

### Limiti residui

- Il Service Binding `API` punta al nome previsto `superia-api`, ma il Worker backend non è ancora portato/deployato.
- `database_id` è volutamente un segnaposto; non è stato creato alcun database D1.
- `PAIRING_IP_HASH_SECRET` non è stato generato né configurato.
- Il limite è una finestra fissa, quindi può consentire un burst al confine tra due finestre. È una prima protezione anti-brute-force, non un sistema anti-bot completo.
- Il rate limit D1 consuma una scrittura per tentativo; se D1 raggiunge la quota o non è disponibile, il pairing si blocca in modo sicuro.
- Nessun deploy, nessun account/secret/database creato, nessun provider contattato, nessun APK.


## Revisione architettura DB — Neon + Hyperdrive — 2 dicembre 2026
- Nuova evidenza ufficiale: Cloudflare Hyperdrive supporta Python Workers e documenta psycopg tra i driver PostgreSQL testati. Il backend SuperIA usa già psycopg, quindi Neon+Hyperdrive può preservare il modello PostgreSQL attuale e risulta preferibile a una migrazione immediata di tutte le tabelle su D1.
- Neon Free pubblica 100 CU-hours/mese, 1 GB storage/progetto, 5 GB egress/mese, scale-to-zero dopo 5 minuti, compute sospeso al raggiungimento del budget e scritture bloccate a storage pieno; il piano Free è dichiarato senza carta. Nessun upgrade o pagamento automatico deve essere attivato.
- Hyperdrive Free: 100.000 query/giorno e circa 20 connessioni origin per configurazione. Python Workers e Hyperdrive in Python sono Beta.
- Rischio bloccante: Workers Free consente 10 ms CPU per richiesta. FastAPI/Pydantic/crypto potrebbero superare la soglia; va misurato nel runtime reale. Se supera stabilmente il limite, questa strada non è adatta al piano Free.
- Cloudflare indica che le operazioni DB sincrone Python devono essere serializzate con asyncio.Lock; l'adattamento per-request dei parametri Hyperdrive e la concorrenza del backend sono ancora da implementare e testare.
- Decisione architetturale aggiornata: Neon+Hyperdrive candidato per DB principale; D1 rimane soltanto il contatore del Worker edge pairing già prototipato. Nessun account, DB, Hyperdrive, secret o deployment è stato creato.
