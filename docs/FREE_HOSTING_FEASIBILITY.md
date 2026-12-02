# Verifica infrastruttura gratuita per SuperIA

Aggiornato: 2 dicembre 2026. Solo ricerca documentale e valutazione architetturale: nessun account o servizio attivato.

## Decisione preliminare

La strada da prototipare per prima è **Cloudflare Workers Free + Python Workers (FastAPI ASGI) + D1**. È l'unica combinazione esaminata in questo passaggio che può concentrare API HTTPS, database persistente, rate limit prima del router FastAPI e inferenza Workers AI su un piano gratuito con quote che si fermano quando esaurite.

Non è ancora approvata per produzione: la compatibilità del codice attuale deve essere dimostrata con un prototipo locale/CI e test completi di streaming, persistenza e concorrenza.

## Cloudflare Workers Free

- Prezzo del piano Workers Free: 0; Cloudflare dichiara che si può iniziare senza carta.
- Limiti pubblicati: 100.000 richieste al giorno, 10 ms di CPU per invocazione e 128 MB di memoria.
- Il sottodominio `workers.dev` viene assegnato all'account e consente di iniziare senza acquistare o configurare un dominio proprio. Cloudflare lo indica per progetti personali/hobby e non per servizi business-critical.
- Il piano Free è soggetto a limiti giornalieri; non si deve abilitare Workers Paid, billing o spesa automatica.

## Python Workers e FastAPI

Cloudflare documenta ufficialmente l'esecuzione di FastAPI tramite ASGI su Python Workers. I binding Cloudflare sono accessibili da Python tramite FFI verso JavaScript.

Questo rende possibile mantenere le route FastAPI e valutare una migrazione graduale, ma non significa che l'attuale backend funzioni senza modifiche: l'entrypoint ASGI, l'accesso alle variabili d'ambiente/segreti, il logging, le dipendenze e lo streaming SSE vanno verificati nel runtime.

## D1 come database persistente

Quote Workers Free pubblicate per D1:
- 5 milioni di righe lette al giorno;
- 100.000 righe scritte al giorno;
- 500 MB per singolo database, 5 GB complessivi per account;
- massimo 10 database sul piano Free;
- le query vengono rifiutate quando si raggiungono i limiti Free; i dati restano memorizzati e le quote si resettano secondo il periodo indicato da Cloudflare;
- nessun costo di egress D1.

**Incompatibilità da risolvere:** l'attuale `DatabaseConnection` usa chiamate sincrone compatibili con `sqlite3`/PostgreSQL. D1 è un binding JavaScript asincrono: non è possibile impostare semplicemente un URL SQLite. Occorre un adattatore dedicato, con query parametrizzate, transazioni/batch atomici e test che riproducano:
- pairing e revoca token;
- rate limiting condiviso;
- idempotenza e lease dei messaggi;
- concorrenza e recupero dopo riavvio;
- budget ricerca e stato provider;
- cifratura AES-GCM e replay delle risposte.

D1 è single-threaded per database; query e batch devono essere brevi e indicizzati. Il limite di 500 MB per database richiede retention e limiti di crescita espliciti.

## Rate limiting del pairing

Il WAF Free ufficiale consente una sola regola di rate limiting: match basato sul percorso, contatore per IP, finestra di 10 secondi e blocco di 10 secondi. Tuttavia, le regole WAF sono legate a una zona/dominio controllato dall'utente. Il dominio `workers.dev` è gestito da Cloudflare, non è una zona DNS dell'utente: non si può presumere di poter applicare lì la propria regola WAF.

Cloudflare offre anche un Rate Limiting binding per Workers, ma la documentazione lo definisce approssimativo e separato per località Cloudflare; le richieste possono superare la soglia mentre i contatori si aggiornano. Non va usato come unica difesa contro il brute force del pairing.

**Prototipo richiesto:** un controllo IP globale e persistente su D1, eseguito nel Worker prima dell'inoltro a FastAPI. La chiave deve derivare dall'header IP fornito da Cloudflare, mai da un header liberamente impostabile dal client. Il contatore deve aggiornarsi atomicamente; in caso di D1 non disponibile, errore o quota esaurita, il pairing deve fallire chiuso. I test devono provare che le richieste oltre soglia vengano rifiutate prima che il codice FastAPI di pairing venga eseguito.

## Workers AI

Il piano Free include 10.000 Neurons al giorno condivisi tra i modelli Workers AI. La documentazione Cloudflare indica `@cf/zai-org/glm-4.7-flash` tra i modelli disponibili sul piano Free. La quota è condivisa: cambiare modello non crea una nuova quota né un provider indipendente.

Il router deve mantenere un hard-stop persistente al segnale di quota giornaliera esaurita e non deve passare a Workers Paid o crediti prepagati. Prima di abilitare il provider occorre una verifica manuale del piano/account e del comportamento effettivo di rifiuto a quota zero.

## Perché Render Free non viene scelto come database

Render Postgres Free scade dopo 30 giorni, non offre backup e il Web Service Free va in sleep dopo 15 minuti senza traffico. Il filesystem è effimero. La documentazione Render avverte inoltre che il traffico outbound oltre le quote incluse può essere fatturato. Non è adatto come archivio persistente principale per SuperIA con requisito di costo zero garantito.

## Sequenza tecnica successiva

1. Creare un prototipo isolato Python Worker/FastAPI senza segreti né deployment.
2. Verificare l'accesso a D1 dal runtime Python e realizzare un adattatore minimo asincrono.
3. Portare prima le tabelle e i test di pairing/rate-limit; verificare atomicità e fail-closed.
4. Portare registro idempotenza e lease, quindi il router AI e il budget provider.
5. Verificare streaming SSE, cancellazione, timeout, limiti CPU e risposta parziale.
6. Eseguire CI backend e Worker locale; nessun test live su provider.
7. Solo dopo esito positivo rivalutare il deployment, che resta subordinato ad autorizzazione esplicita.

## Fonti ufficiali

- Cloudflare Workers Free: https://www.cloudflare.com/plans/developer-platform/
- Limiti Workers: https://developers.cloudflare.com/workers/platform/limits/
- Python Workers: https://developers.cloudflare.com/workers/languages/python/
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
