# Microfase 43 — audit autenticazione provider e priorità integrazione

Aggiornato: 2 dicembre 2026

## Esito dell'audit documentale

Questa microfase approfondisce i provider più promettenti e corregge le classificazioni precedenti. Sono state consultate le documentazioni ufficiali, ma non è stata eseguita una richiesta di inferenza live: nessun provider può ancora essere dichiarato funzionante nella chat Android.

### 1. Kilo AI Gateway — prima scelta anonima da provare

Documentazione ufficiale:
- https://kilo.ai/docs/gateway/authentication
- https://kilo.ai/docs/gateway/models-and-providers
- https://kilo.ai/docs/gateway/usage-and-billing
- https://kilo.ai/docs/gateway/api-reference

Risultati:
- Accesso non autenticato esplicitamente consentito per modelli contrassegnati `:free`.
- Limite documentato: 200 richieste/ora per IP, condiviso tra richieste anonime e autenticate.
- Catalogo modelli e provider leggibile senza autenticazione.
- API compatibile OpenAI per chat.
- I modelli gratuiti e la loro disponibilità cambiano: il client deve interrogare il catalogo e selezionare solo ID con suffisso `:free`.
- Vietato inviare modelli a pagamento, anche se il gateway li elenca.

Decisione: priorità 1 per un test tecnico anonimo a basso costo. Applicare allowlist lato server ai modelli `:free`, controllo risposta/prezzi, timeout, limiti di token e hard-stop su qualsiasi costo non zero. Non considerare 200 richieste/ora una garanzia di throughput o disponibilità.

### 2. OpenRouter — collegamento utente via PKCE ufficiale

Documentazione ufficiale:
- https://openrouter.ai/collections/free-models/
- https://openrouter.ai/developers
- https://openrouter.ai/docs/api/api-reference/o-auth/create-auth-keys-code
- https://openrouter.ai/docs/api/api-reference/o-auth/exchange-auth-code-for-api-key
- https://openrouter.ai/support/

Risultati:
- API key necessaria per le richieste API.
- Esiste un flusso OAuth/PKCE ufficiale che permette a un'app di ottenere una chiave API controllata dall'utente, dopo consenso sul servizio.
- Questo è molto vicino al collegamento GitHub descritto dall'utente, ma non equivale a un token OAuth generico: il risultato del flusso è una API key utente.
- I modelli con suffisso `:free` hanno pricing $0 e non richiedono acquisto crediti; limite documentato 20 richieste/minuto e 50 richieste/giorno per account. L'acquisto di crediti aumenta il limite a 1.000/giorno, ma SuperIA non deve acquistare crediti né chiedere di farlo.
- Alcuni modelli a prezzo $0 senza suffisso `:free` possono comunque richiedere account finanziato: non selezionarli.
- Il router `openrouter/free` sceglie un modello gratuito, ma l'allowlist di SuperIA deve verificare l'ID/variante e prezzo $0 prima di inviare.

Decisione: ammesso come provider facoltativo collegabile una volta tramite PKCE, solo con modelli `:free`. Prima di abilitarlo in produzione verificare la schermata di consenso, la gestione/revoca chiave, i limiti e che nessun percorso possa consumare crediti. Se il collegamento non si completa senza deposito/carta, disattivarlo.

### 3. Pollinations — supporta OAuth/PKCE, ma NON è automaticamente gratuito

Documentazione ufficiale:
- https://gen.pollinations.ai/docs
- https://github.com/pollinations/pollinations/blob/main/gen.pollinations.ai/src/docs/authentication.md
- https://github.com/pollinations/pollinations/blob/main/gen.pollinations.ai/src/docs/apidocs-recipes.md
- https://github.com/pollinations/pollinations.ai/blob/main/public/legal/TERMS_OF_SERVICE.md

Risultati:
- Dal 1 novembre 2026 le richieste di generazione richiedono una secret key `sk_`; la App Key `pk_` identifica l'app e non autentica direttamente le richieste.
- Per app web/mobile è documentato un flusso OAuth authorization-code con PKCE o device flow (Pollinations Pay / BYOP), che restituisce una chiave utente con scope.
- Il materiale ufficiale descrive Pollinations Pay come "users pay for their own usage, you pay $0": ciò non prova un'inferenza gratuita per l'utente. La presenza di modelli o endpoint a prezzo zero va verificata per modello e per utente.
- Non usare vecchi endpoint anonimi legacy come base di produzione, né assumere che la precedente API senza chiave sia ancora valida.
- La chiave utente va trattata come credenziale sensibile; mai esporla nei log o nel client se non è progettata come token scoped temporaneo.

Decisione: ammesso soltanto come integrazione sperimentale dopo verifica di una quota realmente gratuita, senza carta, acquisto, ricarica o spesa dell'utente. Escluso dal pool gratuito predefinito finché questa condizione non è dimostrata.

### 4. AI Horde — accesso anonimo, con considerazioni sulla privacy

Documentazione ufficiale:
- https://aihorde.net/api/
- https://aihorde.net/terms/

Risultati:
- API asincrona per chat/testo e generazione immagini; include endpoint di interrogazione immagini.
- È disponibile una chiave anonima condivisa pubblicamente per inviare richieste senza registrare un account.
- Le richieste anonime hanno priorità bassa e dipendono da worker volontari: attesa e disponibilità non garantite.
- I termini indicano che le generazioni text-to-image inviate anonimamente e i relativi metadati/prompt vengono condivisi con LAION per miglioramento dei dataset.

Decisione: candidato per richieste non sensibili e attività non urgenti, previa informativa chiara all'utente. Non inviare dati personali, documenti privati, immagini sensibili o contenuti riservati tramite modalità anonima. La chat non deve bloccare indefinitamente in attesa della coda.

### 5. Groq — API key, non OAuth verificato

Documentazione ufficiale:
- https://console.groq.com/docs/quickstart
- https://console.groq.com/docs/rate-limits

Risultati:
- La quickstart ufficiale richiede creazione e invio di una API key.
- Non è stato verificato un OAuth delegato ufficiale per consentire a SuperIA di chiamare le API per conto dell'utente.
- Il free developer tier è soggetto a limiti per modello/account; superamento deve fermarsi con errore di quota, senza upgrade.

Decisione: candidato secondario solo se esiste un metodo di collegamento ufficiale adatto o se l'utente sceglie consapevolmente di fornire una chiave una tantum. Non chiamarlo OAuth e non implementare login scraping.

## Correzioni importanti alla microfase 42

- OpenRouter non è solo "API key manuale": esiste un flusso ufficiale PKCE per ottenere una chiave API utente dopo consenso. Rimane limitato ai modelli realmente gratuiti e ai relativi limiti.
- Pollinations non va classificato come anonimo gratuito sulla base dei vecchi endpoint. Le nuove API richiedono chiave e il percorso BYOP consente agli utenti di pagare il proprio utilizzo; quindi non è automaticamente idoneo.
- AI Horde è asincrono e la condivisione di prompt/metadati delle richieste text-to-image anonime è un elemento privacy da comunicare.
- Kilo documenta accesso anonimo gratuito in modo esplicito; è il candidato più semplice per il primo test end-to-end.
- La possibilità di accedere alla dashboard di un provider con Google/GitHub non implica che l'API di inferenza supporti lo stesso OAuth.

## Piano tecnico successivo

### Test Kilo anonimo
1. Interrogare GET /models senza Authorization.
2. Filtrare esclusivamente ID con suffisso `:free`.
3. Scegliere un modello gratuito effettivamente disponibile dal catalogo live.
4. Inviare una singola richiesta breve a /chat/completions senza Authorization.
5. Verificare risposta HTTP, costo dichiarato pari a zero se fornito, contenuto non vuoto e latenza.
6. Verificare errori 429/5xx e che non venga mai tentato un modello a pagamento.
7. Non registrare prompt o segreti nei log.

### Test OpenRouter PKCE (successivo)
1. Registrare SuperIA come applicazione solo dopo aver verificato requisiti e callback URI.
2. Usare authorization code + PKCE S256.
3. Ottenere la chiave API user-controlled tramite exchange ufficiale.
4. Memorizzarla cifrata lato server e mostrarne lo stato di connessione.
5. Richiedere all'utente revoca/scollegamento quando desiderato.
6. Usare soltanto modelli `:free`; non comprare crediti e non consentire modelli non gratuiti.
7. Testare quota 50/giorno e stop automatico quando esaurita.

### Gate di sicurezza gratuito
- Non affidarsi al solo nome del modello: controllare ID variante, prezzo e catalogo.
- Non effettuare fallback su modelli pagati o account finanziati.
- Nessuna carta, prova temporanea, top-up, billing automatico o credito acquistato.
- Quando l'esito di costo o autenticazione è ambiguo, bloccare la richiesta.
- Evitare rotazione di IP/account per eludere rate limit.
- Nessuna API key nel repository o nell'APK.
- Token e chiavi utente cifrati server-side; accesso limitato al solo utente proprietario.
- Revoca e cancellazione disponibili nell'app.

## Stato

- Audit documentale completato.
- Kilo: prima scelta da testare anonimamente.
- OpenRouter: flusso PKCE ufficiale individuato; candidato per collegamento una tantum.
- Pollinations: PKCE esiste ma la gratuità non è dimostrata; non attivare.
- AI Horde: candidato anonimo con limiti di coda e privacy.
- Groq: API key obbligatoria secondo quickstart; OAuth delegato non verificato.
- Nessuna richiesta di inferenza live eseguita.
- Nessun provider attivato in produzione.
- Nessun account o chiave creati.
- Nessun deploy e nessun APK.
