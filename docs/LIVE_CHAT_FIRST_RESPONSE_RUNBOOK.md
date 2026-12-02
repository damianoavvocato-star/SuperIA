# SuperIA — procedura di collaudo della prima risposta AI online

Aggiornato: 2 dicembre 2026  
Obiettivo: ottenere una risposta generata da un provider AI reale attraverso la chat SuperIA. Questo collaudo precede qualsiasi APK.

## Stato prima del collaudo

- L'app Android contiene già il client HTTPS SSE per `POST /api/v1/chat/stream`.
- Il backend espone pairing individuale, readiness amministrativa e probe esplicito del provider.
- Workers AI viene richiamato tramite binding nativo `env.AI`; non si deve inventare o inserire una API key per questo binding.
- Il provider di produzione attualmente consentito è Cloudflare Workers AI. La rotazione verso altri provider non è ancora abilitata in produzione.
- I test CI verificano il runtime locale e usano binding AI simulati: non consumano quota e non provano la disponibilità remota.

## Sequenza obbligatoria

### A. Account e risorse
1. Verificare nell'account Cloudflare che il piano sia Free e che non sia richiesto un metodo di pagamento, una prova a pagamento o un upgrade.
2. Creare il database Neon Free e verificare che la console non richieda carta o attivazione di un piano a pagamento.
3. Creare Hyperdrive collegato al database Neon e annotare il suo ID.
4. Creare il database D1 per i limiti IP del gateway edge ed eseguire la migrazione `services/cloudflare-edge/migrations/0001_pairing_ip_limits.sql`.
5. Se una schermata richiede carta, pagamento, credito prepagato o upgrade, interrompere: nessuna risorsa va attivata.

### B. Configurazione e deploy
1. Inserire gli ID Hyperdrive e D1 nei rispettivi file Wrangler, senza inserire password o URL database in file versionati.
2. Configurare il binding AI nativo sul Worker API e il Service Binding edge → API privata.
3. Configurare i segreti server-side tramite il pannello/CLI Cloudflare; mai inserirli in chat, commit o log.
4. Mantenere `SUPERIA_FREE_ONLY=true`; non impostare alcun provider paid.
5. Mantenere `SUPERIA_PAIRING_EDGE_RATE_LIMIT_CONFIRMED=false` finché i test remoti del gateway edge non sono conclusi.
6. Distribuire prima il Worker API privato e poi il gateway edge pubblico. L'API privata non deve essere raggiungibile direttamente da Internet.

### C. Verifica infrastruttura e provider
1. `GET /health` deve restituire HTTP 200.
2. Con il token amministratore, `GET /api/v1/readiness` deve indicare database, autenticazione dispositivo, archivi condivisi e idempotenza operativi. Prima della probe AI lo stato deve restare degradato/non pronto.
3. Con il token amministratore, chiamare una sola volta `POST /api/v1/admin/provider-probe`. Questa chiamata invia una richiesta reale al modello e consuma una piccola quantità di quota gratuita.
4. La probe deve restituire `status=responding` e `probe=passed`. Non registrare o stampare token e credenziali.
5. Ripetere `GET /api/v1/readiness`: deve indicare `status=ready` e `upstream_provider_probe=fresh_probe_passed`.
6. Prima di abilitare pairing, verificare da rete esterna i limiti del gateway edge: soglia per IP, risposta 429, Retry-After e comportamento fail-closed se D1 o segreto HMAC non sono disponibili.
7. Solo dopo il superamento di questi test si può impostare la conferma del rate limit e attivare il pairing.

### D. Prima chat reale
1. Associare il dispositivo attraverso il gateway edge e ottenere il token individuale.
2. Inviare dalla chat Android un messaggio breve e non sensibile, per esempio: `Rispondi soltanto: SuperIA online`.
3. Verificare che `POST /api/v1/chat/stream` risponda con SSE, almeno un evento `delta` con testo non vuoto e un evento `done`.
4. Verificare che l'interfaccia Android mostri la risposta completa, senza errori, e che il provider/model registrato sia quello gratuito atteso.
5. Ripetere con una seconda domanda nella stessa conversazione per verificare la continuità del contesto.
6. Annotare data, commit, esito HTTP, eventi SSE e modello; non salvare prompt privati o segreti nei log.

## Criterio che autorizza il primo APK

Il primo APK è autorizzato soltanto quando:
- la probe amministrativa reale ha avuto successo;
- readiness è `ready`;
- il pairing protetto è verificato;
- una richiesta inviata dall'app Android ha prodotto testo AI reale con eventi SSE `delta` e `done`;
- una seconda richiesta nella stessa chat è riuscita;
- nessun percorso ha richiesto o attivato pagamenti.

Un test CI con mock, un bundle dry-run, `/health=200` o una risposta simulata non soddisfa questo criterio.

## Situazione attuale

Il runbook è preparato, ma account, database, deploy, probe AI reale e test Android non risultano ancora eseguiti. Nessun APK è stato creato. Il prossimo blocco esterno è la disponibilità degli account Cloudflare e Neon gratuiti e delle relative risorse.
