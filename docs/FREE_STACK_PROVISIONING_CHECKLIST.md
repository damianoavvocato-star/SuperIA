# Attivazione controllata dei servizi gratuiti — checklist operativa

Aggiornato: 2 dicembre 2026  
Stato: preparazione tecnica completata in CI; attivazione remota ancora bloccata.  
Vincolo: nessuna carta, prova Pro, ricarica, overage, upgrade o risorsa a pagamento. Se un pannello richiede un metodo di pagamento, interrompere la procedura.

## Architettura scelta per il primo test

- **Runtime/API e inferenza:** Cloudflare Workers Free + Python Workers + binding Workers AI.
- **Database applicativo:** Neon Free, PostgreSQL in regione UE.
- **Connessione PostgreSQL:** Cloudflare Hyperdrive Free.
- **Protezione pairing:** Cloudflare D1 Free tramite Worker pubblico `superia-pairing-edge`.
- **Modello iniziale:** `@cf/zai-org/glm-4.7-flash`, solo se il dashboard conferma l'accesso gratuito e la quota disponibile.

Questa è una combinazione candidata, non una garanzia di servizio illimitato. Quote giornaliere/mensili, sospensioni e limiti possono interrompere la chat; SuperIA deve fermarsi senza addebiti.

## Stato già verificato in repository/CI

- Backend FastAPI eseguito nel runtime locale Cloudflare Python.
- Bridge SSE JavaScript ReadableStream → Python/Pyodide → FastAPI testato con binding simulato.
- Test backend, edge guard e configurazione Worker superati nelle run CI documentate nel registro fasi.
- Bundle dry-run: 28,82 MiB, sotto il limite documentato di 64 MiB.
- API Worker configurato con `workers_dev=false`, `SUPERIA_FREE_ONLY=true` e cap CPU 10 ms.
- Edge guard implementa 5 tentativi per IP ogni 10 secondi, hash HMAC dell'IP, 429/Retry-After e fail-closed in caso di D1/secret/IP mancanti.
- Il flag `SUPERIA_PAIRING_EDGE_RATE_LIMIT_CONFIRMED` resta **false**.

Questi sono test locali/CI: non dimostrano un deployment, un'inferenza AI reale o il comportamento CPU sul servizio remoto.

## Sequenza di provisioning — non saltare i gate

### 1. Verificare l'accesso Cloudflare senza billing

1. Accedere/registrarsi al piano gratuito.
2. Non aggiungere carta o metodo di pagamento; non avviare trial o upgrade.
3. Verificare nel dashboard che Workers Free e Workers AI siano disponibili per l'account e per il modello allowlist.
4. Se viene richiesta una carta o un piano a pagamento per attivare l'inferenza, fermarsi: non usare quel provider.

Non creare ancora il Worker pubblico.

### 2. Creare il database Neon Free

1. Creare un solo progetto PostgreSQL sul piano Free, scegliendo una regione UE disponibile.
2. Non selezionare Neon AI Gateway o funzioni che chiedano crediti/carta.
3. Conservare la stringa di connessione soltanto come secret; non incollarla in issue, commit o chat pubbliche.
4. Verificare connessione TLS, migrazioni, persistenza dopo riavvio e comportamento al raggiungimento dei limiti.
5. Preparare export cifrato e prova di ripristino: il piano Free non va considerato dotato di backup automatico.

Se il piano non è più gratuito o non consente l'uso senza carta, interrompere e non creare il database.

### 3. Creare Hyperdrive Free

1. Collegare Hyperdrive al database Neon PostgreSQL appena creato.
2. Copiare l'ID della configurazione Hyperdrive nel secret store/ambiente di deployment, non nel repository.
3. Sostituire il placeholder `REPLACE_WITH_HYPERDRIVE_CONFIG_ID` in `services/api/wrangler.jsonc` soltanto dopo aver verificato l'ID.
4. Verificare il binding con una query innocua e controllare il contatore quota.
5. Non usare servizi Cloudflare a pagamento e non attivare billing.

### 4. Creare D1 per il pairing edge

1. Creare un database D1 sul piano Free.
2. Applicare `services/cloudflare-edge/migrations/0001_pairing_ip_limits.sql`.
3. Sostituire `REPLACE_WITH_D1_DATABASE_ID` in `services/cloudflare-edge/wrangler.jsonc` con l'ID reale.
4. Generare un segreto casuale `PAIRING_IP_HASH_SECRET` di almeno 32 byte e configurarlo esclusivamente come secret Worker.
5. Verificare che il Worker riceva `CF-Connecting-IP` dal perimetro Cloudflare e che il client non possa falsificarlo.

Non attivare il pairing finché D1 non è stato provato da remoto.

### 5. Configurare il Worker API privato e il binding AI

1. Collegare Hyperdrive e il binding nativo `AI` al Worker `superia-api`.
2. Mantenere `workers_dev=false`: il backend non deve essere esposto direttamente.
3. Mantenere `SUPERIA_FREE_ONLY=true` e `SUPERIA_PAIRING_EDGE_RATE_LIMIT_CONFIRMED=false`.
4. Configurare solo i secret necessari; nessuna API key deve essere inserita nell'app Android.
5. Eseguire il dry-run e il deployment soltanto dopo aver verificato che ogni risorsa sia Free e senza billing.

### 6. Pubblicare l'edge guard e collaudare la sicurezza

1. Collegare il Service Binding `API` a `superia-api`.
2. Pubblicare `superia-pairing-edge` come unico ingresso pubblico.
3. Verificare dall'esterno: richieste valide inoltrate; 6° tentativo nella finestra limitato con HTTP 429; `Retry-After`; IP diversi con contatori separati; D1 indisponibile/quota esaurita → HTTP 503; secret mancante/corto → HTTP 503.
4. Verificare che nessuna route backend sia raggiungibile direttamente.
5. Solo dopo tutte le prove remote documentate si potrà valutare l'impostazione di `SUPERIA_PAIRING_EDGE_RATE_LIMIT_CONFIRMED=true`.

### 7. Prima inferenza reale e test Android

1. Eseguire una sola inferenza autorizzata con il modello gratuito allowlist.
2. Verificare risposta, streaming SSE, latenza, CPU time reale e quota residua.
3. Verificare hard-stop alla quota esaurita: nessun fallback a pagamento, nessun upgrade e nessun tentativo di aggirare limiti o termini.
4. Eseguire pairing, chat multi-turno, riavvio app/server, revoca dispositivo e cancellazione sul Realme C75.
5. Documentare esiti e log privi di token, prompt privati o IP grezzi.

## Gate che restano chiusi

- Nessun deployment finché gli ID reali e i secret non sono configurati.
- Nessun pairing pubblico finché l'edge guard non è verificato da remoto.
- Nessuna chat dichiarata online finché non è stata eseguita una vera inferenza sul binding AI.
- Nessun APK finché l'intero test end-to-end non è superato; l'APK definitivo sarà prodotto una sola volta, dopo il completamento delle funzioni online.

## Dati da non condividere

Non inviare in chat o commit: stringhe PostgreSQL, token Cloudflare, secret HMAC, codici pairing, chiavi provider o token dispositivo. In caso di assistenza, condividere solo ID non segreti, stato dei binding e log redatti.
