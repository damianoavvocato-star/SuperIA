# Audit hosting gratuito per SuperIA

Aggiornato: 21 novembre 2026. Obiettivo inderogabile: backend HTTPS senza carta/metodo di pagamento, senza addebiti, ricariche, upgrade automatici o overage fatturabili. I crediti gratuiti sono ammessi anche quando il provider li esprime in unità monetarie: non devono però richiedere un pagamento reale. Quando una quota gratuita finisce, il servizio deve fermarsi senza addebiti e senza passare a un piano a pagamento.

## Valutazione

| Servizio | Esito | Motivo |
|---|---|---|
| Hugging Face Spaces (Docker/Gradio) | Escluso | Il CPU Basic gratuito non è utilizzabile per Docker/Gradio senza un piano PRO/Team/Enterprise. |
| Koyeb | Escluso | La FAQ documenta verifica con carta e preautorizzazione di 29 USD; non rispetta il requisito senza carta. |
| Render Free | Non approvato | Il piano gratuito esiste e non richiede carta, ma non è ancora verificato un hard-stop completo per tutte le risorse e gli eventuali servizi accessori. Il Postgres gratuito scade dopo 30 giorni. |
| Cloudflare Workers Free + Python Workers | Candidato tecnico, non approvato per produzione | Workers Free è disponibile per impostazione predefinita; 100.000 richieste/giorno, 10 ms CPU per richiesta, 128 MB memoria e 50 subrequests. Il superamento della quota giornaliera produce Error 1027; va verificata e impostata la modalità fail-closed. Il limite CPU può essere troppo stretto per FastAPI e parsing/autenticazione. |
| FastAPI Cloud Hobby | Non approvato | No carta richiesta; 3 app, 0,1 CPU/500 MiB per replica, scale-to-zero, 180 replica-ore, 5 GB outbound e 500 minuti build. La documentazione descrive addebiti Pro per overage, ma non chiarisce con sufficiente precisione il comportamento di blocco quando un account Hobby esaurisce le quote. Non attivare Pro. |
| Vercel Hobby + Python Functions | Candidato prioritario per uso personale, non ancora approvato | FastAPI è supportato direttamente. Hobby è gratuito, limitato a uso personale/non commerciale e, superate le quote, i progetti Hobby vengono messi in pausa invece di addebitare overage. Va ancora verificato che registrazione e utilizzo siano possibili senza carta e senza avviare trial Pro. Il runtime usa `/tmp` temporaneo, quindi SQLite non garantisce persistenza tra istanze/cold start. |
| EthioDeploy Free | Escluso | I termini ufficiali dicono che il servizio è fatturato in Birr etiope (ETB), prevede acquisti e ricariche del wallet e addebita gli overage al saldo quando applicabile. Anche se il piano Free dichiara nessuna carta, non rispetta il criterio economico richiesto. |
| Enzonic Python Free / Deploy | Non approvato | Dichiara risorse Python gratuite senza carta, ma i termini consultati sono specifici per game hosting e non chiariscono le condizioni del prodotto Python Deploy. Mancano quindi conferme legali e tecniche su quote, privacy e hard-stop. |
| Waifly | Escluso | Anche se dichiara hosting gratuito senza carta, i termini prevedono una possibile commissione amministrativa di 1 € per recupero/verifica account: non rispetta il criterio di escludere servizi che introducono importi in euro. |

## Verifiche ufficiali Cloudflare aggiornate al 21 novembre 2026

- Workers Free: 100.000 richieste al giorno, reset a mezzanotte UTC, 10 ms di CPU per richiesta, 128 MB di memoria e 50 subrequests per invocazione.
- Superata la quota giornaliera, Cloudflare restituisce Error 1027. Per le route configurabili esistono modalità fail-open e fail-closed: per un backend privato è obbligatoria la modalità fail-closed, così il traffico non aggira il backend.
- Superato il limite CPU, Cloudflare restituisce Error 1102. La documentazione segnala che autenticazione e parsing di payload possono richiedere 10–20 ms: il limite Free di 10 ms è quindi un rischio concreto.
- FastAPI è supportato in Python Workers tramite `workers.asgi.entrypoint(app)`; questo non prova automaticamente che tutte le dipendenze e il codice attuale di SuperIA siano compatibili.
- La documentazione billing indica che un metodo di pagamento è richiesto per acquistare prodotti/servizi Cloudflare. Non aggiungere mai un metodo di pagamento né passare al piano Workers Paid.
- Non attivare Workers Paid, D1 Paid, Durable Objects a pagamento, R2 o altri add-on che richiedano un metodo di pagamento.
- Se le quote Free non sono sufficienti, il sistema deve fermarsi: nessun upgrade automatico, nessun prodotto a pagamento e nessun fallback fatturabile.

## Verifiche e limiti degli altri candidati

### Vercel Hobby — candidato prioritario, non ancora approvato
- Vercel documenta il deploy diretto di FastAPI tramite Python Functions; il backend esistente può essere esposto con un entrypoint sottile senza riscrivere le route.
- Il piano Hobby è gratuito e riservato a uso personale/non commerciale. I piani Hobby vengono messi in pausa quando superano le quote gratuite; non è previsto l'acquisto di overage nel piano Hobby.
- Non è ancora stata verificata con un account reale la registrazione senza carta/metodo di pagamento. Non avviare trial Pro e non collegare alcun metodo di pagamento.
- Il runtime Python usa filesystem read-only con spazio temporaneo `/tmp`. Il database SQLite del router può funzionare come cache temporanea, ma non garantisce cooldown persistenti tra istanze o cold start.
- Preparato `services/api/index.py` come entrypoint. Root Directory prevista: `services/api`. Nessun deploy o account creato.
- Il piano Hobby non è idoneo a un utilizzo commerciale o a distribuire SuperIA come servizio a pagamento.

### FastAPI Cloud
- Hobby è dichiarato gratuito e senza carta; 180 replica-ore mensili corrispondono a 7,5 giorni di esecuzione continua per una singola replica, quindi non basta per un servizio sempre acceso.
- Il piano Hobby include anche 5 GB di dati in uscita e 500 minuti di build.
- La documentazione distingue Hobby e Pro e descrive addebiti di overage per Pro. Non è stata trovata una garanzia sufficiente che l'account Hobby blocchi ogni risorsa all'esaurimento; resta non approvato finché questo punto non è verificato.

### EthioDeploy — escluso
- Sebbene il piano Free dichiari nessuna carta, i termini ufficiali specificano che il servizio è fatturato in Birr etiope (ETB), permette ricariche wallet e applica addebiti per overage al saldo quando applicabile.
- La policy non soddisfa il vincolo di non avere servizi che introducano pagamenti/ricariche in valuta; non collegare GitHub e non creare progetti.

### Enzonic — non approvato
- La pagina Python dichiara un server gratuito per account, 512 MB RAM, 50% CPU, 10 GB storage e nessuna carta.
- La pagina Deploy dichiara FastAPI/Flask e risorse gratuite, ma i termini consultati riguardano esplicitamente il game server e non disciplinano con chiarezza il prodotto Python Deploy.
- Non usare finché non sono disponibili termini applicabili al servizio Python, policy privacy, localizzazione dati, limiti e comportamento a quota esaurita. Nessuna credenziale o progetto è stato creato.

### Waifly
- I termini prevedono sospensione per inattività e possibili sospensioni/cancellazioni per superamento risorse.
- La sezione 6 prevede una possibile commissione amministrativa di 1 € per verifica/recupero account: escluso in base al criterio economico richiesto.

## Database persistente: nuova valutazione

Il database di autenticazione non può usare SQLite in /tmp su un hosting serverless: token revocati, scadenze e stato di sicurezza devono sopravvivere ai riavvii ed essere condivisi tra istanze.

| Database | Esito | Evidenza e limiti |
|---|---|---|
| Prisma Postgres Free | Candidato prioritario, non attivato | La pagina ufficiale dichiara 2 GB, 200.000 operazioni/mese, fino a 50 database, nessuna carta e nessuna scadenza. Al limite mensile le query si fermano fino al reset o a un upgrade: comportamento coerente con il fail-closed e senza overage sul piano Free. Non include backup nel piano Free. Richiede migrare lo storage auth/router da SQLite a PostgreSQL e testare la compatibilità. |
| Aiven PostgreSQL Free | Candidato alternativo, non attivato | La pagina ufficiale dichiara 1 GB storage, 1 GB RAM, 1 CPU, nessuna carta e nessun limite temporale; il servizio viene spento dopo inattività e può essere riavviato. È dichiarato senza costi inattesi, ma prima dell'uso va verificato nel pannello che non sia associato alcun metodo di pagamento e che il passaggio a Paid richieda sempre un'azione esplicita. |
| Turso Free | Non approvato finché gli overage non sono esclusi | La pagina ufficiale conferma Free senza carta e 5 GB, ma indica che gli overage per storage/letture/scritture/sync vengono fatturati automaticamente una volta abilitati. Non è quindi un'opzione sicura senza una verifica inequivocabile che gli overage restino disabilitati e non sia possibile abilitarli accidentalmente. |

### Decisione provvisoria sul database
- Preferire Prisma Postgres Free per la prima integrazione: il blocco delle query a 200.000 operazioni/mese è esplicito e non richiede carta; non attivare upgrade o piani a pagamento.
- Il database gratuito non sostituisce un backup: prima di salvare credenziali reali, predisporre un export cifrato e test di ripristino. Non inserire segreti provider nella tabella auth.
- Migrare device_tokens e lo stato router in PostgreSQL con transazioni e indici; verificare che revoca e scadenza funzionino su più istanze.
- Nessun account o database è stato creato. La selezione resta candidata fino a verifica manuale dell'account e implementazione/test del driver.
- Fonti ufficiali: https://www.prisma.io/postgres/free-postgresql-hosting ; https://aiven.io/free-postgresql-database ; https://turso.tech/pricing

## Rotazione dei database gratuiti (policy proposta)

I database gratuiti entrano in un pool di candidati, ma non si effettua un failover cieco tra database indipendenti. I provider non condividono automaticamente le stesse tabelle: cambiare URL senza migrazione può perdere associazioni, revoche e stato. La rotazione è autorizzata solo dopo aver verificato che il database di destinazione contenga una copia coerente e aggiornata.

### Pool candidati
- **Prisma Postgres Free** — primario candidato: 2 GB e 200.000 operazioni al mese; quando il limite viene raggiunto le query si fermano fino al reset mensile o a un upgrade. Nessun backup automatico incluso. Nessun account creato.
- **Aiven PostgreSQL Free** — standby candidato: 1 GB disco, 1 GB RAM, 1 CPU, backup inclusi e nessuna carta per il piano Free; il servizio può essere spento per inattività e richiedere riattivazione. Nessun account creato.
- **Neon Free** — standby candidato da verificare: la documentazione aggiornata indica 1 GB per progetto, 100 progetti e 100 CU-hours mensili per progetto; al superamento delle quote il compute viene sospeso e le operazioni che aumenterebbero lo storage oltre il limite vengono rifiutate. Prima di approvarlo bisogna verificare in modo esplicito registrazione senza carta, assenza di metodo di pagamento e impossibilità di overage/addebiti.
- **Turso** resta escluso dalla rotazione finché non è provato che ogni opzione di overage fatturabile sia disattivata e non attivabile accidentalmente.

### Regole di failover obbligatorie
1. Monitorare in anticipo query/operazioni, spazio, compute e stato del provider; avviso interno a soglie conservative (es. 70% e 85%). Le soglie sono allarmi, non autorizzazioni a superare il piano.
2. Prima di raggiungere il limite, bloccare nuove scritture durante la migrazione; mantenere l'app in modalità protetta e non perdere le richieste in attesa.
3. Esportare il database sorgente, trasferire i dati al candidato, applicare schema/migrazioni e verificare conteggi, vincoli e controlli di integrità. Per token dispositivo verificare in particolare hash, device_id, expires_at e revoked_at.
4. Solo dopo una verifica positiva, aggiornare atomicamente la configurazione del database attivo e verificare pairing, autenticazione e revoca. Non accettare scritture concorrenti su due database indipendenti e non consentire split-brain.
5. Se il provider si blocca prima che la copia sia aggiornata, non tentare un cambio automatico non verificato: sospendere pairing/revoche e tutte le scritture, mantenere i dati locali cifrati nell'app e mostrare un avviso. L'accesso non deve essere concesso sulla base di uno stato di revoca incerto.
6. Non cancellare il database precedente finché la nuova istanza non ha superato i test e non esiste un export cifrato verificato. Non usare account multipli per moltiplicare quote o aggirare i limiti.
7. Se tutti i database gratuiti sono pieni, sospendere le operazioni server che richiedono persistenza e attendere il reset/riattivazione o un intervento manuale. Nessun upgrade, carta, pagamento o provider a consumo.

### Stato implementativo
- Questa è la policy di progettazione e il pool di candidati; la rotazione automatica non è ancora implementata nel backend.
- L'attuale `device_auth.py` e il router provider usano SQLite; non collegare un database PostgreSQL finché non esiste un livello storage astratto testato e una migrazione completa.
- Il database auth deve essere persistente e condiviso tra tutte le istanze. SQLite in `/tmp` su serverless non è idoneo.
- Prima del rilascio: testare failover, rollback, database indisponibile, quota esaurita, token revocato e recupero dopo ripristino. La sicurezza ha priorità sulla continuità apparente.

### Fonti ufficiali database
- Prisma Postgres Free e limiti: https://www.prisma.io/postgres/free-postgresql-hosting ; https://www.prisma.io/docs/postgres/faq
- Aiven Free PostgreSQL: https://aiven.io/free-postgresql-database ; https://aiven.io/docs/products/postgresql/concepts/pg-free-tier
- Neon Free e comportamento dei limiti: https://neon.com/pricing ; https://neon.com/docs/introduction/pro-plan
- Turso pricing: https://turso.tech/pricing
## Gate di approvazione

1. Verifica manuale dell'account: registrazione e uso Free senza carta, PayPal, wallet o altro metodo di pagamento richiesto/collegato.
2. Nessun prodotto Paid, prova gratuita convertibile, abbonamento o servizio a consumo attivo.
3. Prova documentata che ogni quota gratuita si arresti con errore o sospensione e non generi addebiti.
4. Test di sleep/risveglio, persistenza, backup, localizzazione dati e limiti CPU/RAM.
5. Test provider senza crediti, errori 401/402/403/429 e indisponibilità: ogni scenario deve fallire in modo chiuso, conservare la conversazione lato app e non tentare servizi a pagamento.
6. Chiavi provider e token API solo server-side, mai in APK, codice sorgente o variabili pubbliche.

## Decisione

Nessun hosting è stato attivato o pubblicato. Cloudflare Workers Free resta il candidato tecnico principale ma con rischio CPU; FastAPI Cloud Hobby resta sospeso finché non è dimostrato l'hard-stop delle quote. EthioDeploy e Waifly sono esclusi per riferimenti espliciti a valuta/ricariche o commissioni. Enzonic non è approvato perché mancano termini chiari applicabili al suo servizio Python. Nessun account, carta, abbonamento o credenziale è stato creato o inserito.

## Fonti

- Cloudflare Workers pricing: https://developers.cloudflare.com/workers/platform/pricing/
- Cloudflare Workers limits: https://developers.cloudflare.com/workers/platform/limits/
- FastAPI su Python Workers: https://developers.cloudflare.com/workers/languages/python/packages/fastapi/
- Cloudflare billing profile: https://developers.cloudflare.com/billing/get-started/create-billing-profile/
- FastAPI Cloud pricing: https://fastapicloud.com/pricing/
- FastAPI Cloud usage/billing: https://fastapicloud.com/docs/team-management/billing/usage-based-billing/
- EthioDeploy free backend: https://ethiodeploy.com/free-backend-hosting
- EthioDeploy FastAPI guide: https://ethiodeploy.com/deploy/fastapi
- EthioDeploy terms (ETB and wallet overage): https://ethiodeploy.com/terms
- Enzonic Python hosting: https://enzonic.com/python
- Enzonic terms: https://enzonic.com/legal/terms
- Enzonic pricing: https://enzonic.com/pricing
- Waifly free Python hosting: https://waifly.com/guides/free-python-hosting
- Waifly terms: https://waifly.com/cgu
- Hugging Face Spaces: https://huggingface.co/docs/hub/spaces-overview
- Koyeb pricing FAQ: https://www.koyeb.com/docs/faqs/pricing
- Render free services: https://render.com/docs/free
- Vercel FastAPI: https://vercel.com/docs/frameworks/backend/fastapi
- Vercel Hobby plan: https://vercel.com/docs/plans/hobby
- Vercel plan limits and pause behavior: https://vercel.com/docs/plans
- Vercel Python runtime/filesystem: https://vercel.com/docs/functions/runtimes
- Vercel Terms (Hobby personal/non-commercial; fees): https://vercel.com/legal/terms

## Nota tecnica aggiornata — storage e protezione pairing (21 novembre 2026)

- Il backend ora dispone di un adapter condiviso SQLite/PostgreSQL (services/api/app/database.py); autenticazione dispositivi e stato del router possono usare SUPERIA_DATABASE_URL. La migrazione SQLite→PostgreSQL è implementata con verifica di conteggi e fingerprint SHA-256. Questo non significa che un database esterno sia stato attivato: nessun account/database è stato creato e nessuna URL reale è configurata.
- I test di integrazione PostgreSQL sono predisposti nel workflow CI con servizio PostgreSQL. I test più recenti di migrazione isolano lo schema per evitare collisioni.
- **Blocco di rilascio pairing:** l'endpoint pubblico /api/v1/device/pair non ha ancora un rate limit IP applicato. Prima di esporlo su Internet è obbligatorio configurare un limite per IP sul gateway/WAF (e un limite aggiuntivo per codice di associazione), con risposta 429 e log senza registrare il codice. Non fidarsi di X-Forwarded-For o header analoghi se non provengono da proxy esplicitamente fidati.
- Un rate limiter in memoria nel singolo processo non è sufficiente in produzione multi-istanza/serverless: può essere aggirato distribuendo richieste tra istanze e si azzera ai riavvii. Usare un controllo condiviso sul gateway o uno storage condiviso con comportamento fail-closed.
- Il test test_postgres_auth_database_outage_does_not_fall_back_to_sqlite verifica che un errore del database PostgreSQL configurato venga propagato e non provochi un ripiego silenzioso su SQLite. Il test è stato aggiunto, ma il suo esito CI deve ancora essere verificato.

## Gate tecnico pairing — fail-closed applicativo (21 novembre 2026)

L'endpoint `POST /api/v1/device/pair` ora restituisce HTTP 503 e non emette token se `SUPERIA_PAIRING_EDGE_RATE_LIMIT_CONFIRMED` non è impostata esattamente a `true`. La variabile è una conferma operativa: può essere impostata solo dopo aver configurato e verificato un rate limit condiviso sul gateway/WAF (per IP e tentativi di codice). Non è essa stessa un rate limiter e non sostituisce la configurazione del gateway. I test API impostano la variabile solo nel fixture di test e verificano il blocco predefinito. Non impostarla in produzione finché la protezione esterna non è effettivamente attiva.


## Rivalutazione ufficiale — 24 novembre 2026

Questa rivalutazione non autorizza account, deploy o attivazioni.

### Vercel Hobby — candidato per staging personale, non ancora approvato
- Il piano Hobby è gratuito e usa quote incluse; in genere, superate le quote, le funzionalità vengono sospese fino al ripristino della finestra. Non è previsto l'acquisto di overage nel piano Hobby.
- Quote pubblicate: 1.000.000 invocazioni Functions, 4 ore CPU attiva, 360 GB-ore memoria, 100 GB trasferimento dati e 1.000.000 richieste CDN.
- Il Firewall Hobby consente fino a 3 regole personalizzate e una sola regola rate-limit per progetto; la tabella prezzi indica 1.000.000 richieste consentite incluse. Le richieste bloccate/sfidate/limitate dal WAF sono escluse dai costi CDN e trasferimento.
- La regola singola è sufficiente per proteggere `POST /api/v1/device/pair`, ma deve essere creata, pubblicata e testata nel pannello.
- Non è stata verificata la registrazione Vercel senza carta per questo account/paese: non avviare trial Pro e non inserire metodi di pagamento. Se la carta è richiesta, interrompere.
- Hobby è riservato a uso personale/non commerciale. Restano da verificare compatibilità runtime Python, streaming SSE, limiti CPU/memoria e cold start.

**Esito:** candidato tecnico preferito per staging personale, ma deploy bloccato fino alla verifica manuale senza carta e ai test runtime/firewall.

### Prisma Postgres Free — candidato database preferito
La pagina ufficiale aggiornata il 24 novembre 2026 conferma PostgreSQL 17, 2 GB, 200.000 operazioni mensili, fino a 50 database, nessuna carta e nessuna scadenza per database reclamati nel workspace Free. Al limite le query si fermano fino al primo giorno del mese o a un upgrade; non c'è overage automatico sul piano Free. Non sono inclusi backup automatici. I database istantanei non reclamati vengono eliminati dopo 24 ore: non usarli per dati reali.

**Esito:** candidato coerente con gratuità e fail-closed; prima di dati reali servono export cifrato, prova di ripristino e verifica limiti. Nessun account o database è stato creato.

### Architettura candidata
- Backend: Vercel Hobby solo dopo verifica senza carta e conferma uso personale.
- Database: Prisma Postgres Free.
- Pairing: una sola regola Firewall rate-limit per `POST /api/v1/device/pair`, risposta 429 e test pratico. Non impostare `SUPERIA_PAIRING_EDGE_RATE_LIMIT_CONFIRMED=true` prima della pubblicazione e verifica della regola.
- Segreti solo server-side; provider AI disabilitati finché non viene verificato almeno un provider reale gratuito e senza carta.
- Nessun deploy, account, database, segreto o provider è stato creato/attivato.

### Fonti ufficiali verificate il 24 novembre 2026
- Vercel Hobby e quote: https://vercel.com/docs/plans/hobby
- Prezzi Vercel, quote Firewall e rate limiting: https://vercel.com/pricing
- Rate limiting Hobby (una regola per progetto): https://vercel.com/academy/optimize-your-vercel-account/firewall-rules
- Traffico WAF bloccato/limitato escluso dai costi CDN: https://vercel.com/changelog/web-application-firewall-mitigated-traffic-is-free-on-vercel
- Prisma Postgres Free e hard-stop: https://www.prisma.io/postgres/free-postgresql-hosting

## Aggiornamento database PostgreSQL gratuito — 29 novembre 2026

### Prisma Postgres Free — candidato prioritario per il database
- Documentazione ufficiale aggiornata consultata: https://www.prisma.io/pricing
- Piano Free dichiarato a costo zero senza carta; include 200.000 operazioni PostgreSQL/mese, 2 GB di storage e fino a 50 database.
- Il piano Free ha spesa fissa a zero e nessuna fatturazione a consumo. La documentazione specifica che il Free non è disponibile oltre i limiti mensili: le richieste/operazioni non vengono fatturate; non va effettuato alcun passaggio al piano Starter/Pro.
- Nessun backup incluso nel piano Free secondo la tabella ufficiale: prima di un uso reale occorre definire un'esportazione/backup indipendente senza introdurre servizi a pagamento.
- Valutazione: **candidato prioritario per PostgreSQL**, soggetto a verifica pratica di registrazione senza carta, connessione dall'hosting scelto, comportamento al limite e policy di conservazione/backup. Nessun account o database creato.

### Aiven PostgreSQL Free — alternativa
- Documentazione ufficiale: https://aiven.io/docs/products/postgresql/concepts/pg-free-tier
- Confermati: nessuna carta, uso gratuito senza limite temporale, singolo nodo, 1 CPU, 1 GB RAM, 1 GB storage e backup.
- Limiti importanti: massimo 20 connessioni, nessun connection pooling, nessuna SLA 99,99%; il servizio può essere spento dopo inattività e riattivato manualmente. Aiven dichiara che l'upgrade richiede l'aggiunta di un metodo di pagamento: SuperIA non deve aggiungerlo né richiedere upgrade.
- Valutazione: **alternativa valida per test/staging e possibile piccolo carico**, ma meno adatta come database primario per un'app che deve restare sempre disponibile. Nessun account o database creato.

### Vercel Hobby — aggiornamento hosting
- Documentazione ufficiale: https://vercel.com/docs/plans/hobby (aggiornata 12 novembre 2026).
- Hobby include 1 milione di invocazioni Function, 4 CPU-ore attive, 360 GB-ore memoria, 10 GB trasferimento origin e 100 GB trasferimento veloce. Superati molti limiti, la funzione resta in pausa fino al reset; il passaggio a Pro richiede inserimento carta e conferma esplicita.
- Il piano include WAF, ma la documentazione Hobby limita le regole personalizzate (fino a 3 IP blocking rules e 3 custom rules). Non è ancora dimostrato che il rate limiting condiviso richiesto per il pairing possa essere configurato e collaudato con il solo piano Hobby.
- Valutazione: resta **candidato per hosting personale/staging**, non approvato per produzione. Va verificata la compatibilità FastAPI/SSE, il limite effettivo delle funzioni durante stream lunghi, la protezione anti-abuso prima del pairing e la registrazione senza carta; non avviare Pro trial né inserire carte.

### Decisione aggiornata
- Per il database si preferisce proseguire con una verifica controllata di **Prisma Postgres Free**; Aiven resta alternativa di riserva.
- Nessuna delle opzioni è stata provisionata o collegata al repository. Micro-fasi 14, 15 e 17 restano bloccate fino a una scelta e attivazione esplicitamente autorizzate, con prove reali di hard-stop, HTTPS, PostgreSQL persistente e segreti.


## Rivalutazione fonti ufficiali — 30 novembre 2026

### Prisma Postgres Free — evidenza aggiornata
- La pagina ufficiale aggiornata al 24 novembre 2026 conferma piano Free senza carta e senza scadenza, 2 GB condivisi, 200.000 operazioni mensili e fino a 50 database. Ogni query conta come un'operazione; al raggiungimento del limite le query si fermano fino al primo del mese successivo o a un upgrade. Il piano Free non include backup automatici.
- La pagina prezzi distingue chiaramente Free da Starter/Pro; per il Free il limite operativo è fisso e non viene descritto un addebito di overage automatico. Resta obbligatorio non effettuare upgrade e mantenere il progetto sul piano Free.
- È una conferma documentale più recente e precisa della precedente nota: resta candidato database, non attivato. La mancanza di backup richiede export cifrato indipendente e prova di ripristino prima di dati reali.
- Fonti: https://www.prisma.io/postgres/free-postgresql-hosting (aggiornata 24/11/2026); https://www.prisma.io/pricing.

### Aiven PostgreSQL Free — conferma e limiti
- La documentazione ufficiale conferma assenza di carta, durata indefinita, 1 CPU, 1 GB RAM, 1 GB storage e massimo 20 connessioni; il servizio può spegnersi per inattività e non offre SLA 99,99%.
- Rimane alternativa candidata per test/staging, non scelta per produzione: la sospensione per inattività e l'assenza di SLA non garantiscono continuità; prima di un uso reale va verificato il comportamento esatto al limite e il blocco esplicito di ogni passaggio a Paid.
- Fonti: https://aiven.io/docs/products/postgresql/concepts/pg-free-tier ; https://aiven.io/free-postgresql-database.

### Reverhost — nuovo candidato da non approvare ancora
- La pagina FastAPI aggiornata al 25/11/2026 dichiara container sempre attivo, 256 MB RAM, 0,5 CPU, un PostgreSQL 16 da 128 MB e bucket S3 da 256 MB per progetto; piano gratuito senza carta e senza trial.
- La pagina prezzi aggiornata al 29/11/2026 conferma tre progetti, due app per progetto, database da 128 MB e storage da 256 MB. Database oltre dimensione vengono bloccati e le app del progetto si fermano; bucket pieno rifiuta upload. Esiste però un piano Pro opzionale e il servizio è in beta.
- I termini non garantiscono disponibilità o assenza di perdita dati. La privacy dichiara che i dati archiviati non ricevono cifratura aggiuntiva da Reverhost, i bucket S3 sono pubblici a chi possiede l'URL e il personale può accedere a progetti/log per sicurezza/supporto. La pagina FastAPI indica una sola regione ma non specifica in modo sufficiente la localizzazione; non c'è Git integration.
- Esito: non approvato per SuperIA, in particolare per la RAM molto ridotta, database 128 MB, beta, incertezza sulla localizzazione e mancanza di garanzie di disponibilità. Non creare account o progetto.
- Fonti: https://reverhost.com/free-fastapi-hosting ; https://reverhost.com/pricing ; https://reverhost.com/privacy ; https://reverhost.com/terms.

### Enzonic Deploy — escluso dal percorso corrente
- Le pagine ufficiali mostrano piano Hobby senza carta ma anche piani a pagamento, account/saldo condiviso con altri servizi Enzonic, app Hobby in pausa dopo 15 minuti e regione attiva negli Stati Uniti (Europa in arrivo). La documentazione non basta a dimostrare hard-stop di tutte le quote e isolamento completo da billing/saldo.
- Esito: non approvare per SuperIA secondo il requisito di gratuità rigorosa e continuità SSE; nessun account o collegamento GitHub.
- Fonti: https://deploy.enzonic.com/it/ ; https://enzonic.com/it/cloud/deploy.

### Decisione aggiornata
- Prisma Postgres Free resta il candidato database più promettente per il limite di query con stop esplicito; backup esterno obbligatorio.
- Aiven resta alternativa per test, con rischio di spegnimento per inattività.
- Reverhost e Enzonic non vengono approvati.
- Nessun servizio, account, database, token o deploy è stato creato/attivato. La ricerca documentale non sostituisce la verifica manuale del pannello né autorizza l'attivazione.
