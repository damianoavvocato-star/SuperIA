# Microfase 42 — catalogo provider e collegamenti autorizzati

Aggiornato: 2 dicembre 2026

## Obiettivo confermato dall'utente

SuperIA deve offrire un solo account principale e una chat unica. Per i servizi AI esterni:
- usare prima gli endpoint anonimi ufficialmente consentiti;
- se un provider richiede un account, proporre nella chat un collegamento una tantum tramite il flusso ufficiale del provider (OAuth/authorization code o altro metodo ufficialmente supportato);
- conservare l'autorizzazione in modo sicuro e rinnovarla solo se il provider lo consente;
- non chiedere nuovamente la password del provider a ogni utilizzo;
- consentire revoca/scollegamento e mostrare chiaramente quota e stato;
- usare esclusivamente quote gratuite. Quando una quota termina, passare a un altro provider gratuito autorizzato oppure fermarsi;
- mai attivare piani a pagamento, carte, ricariche, overage o fallback fatturabili.

Il collegamento di un account provider è facoltativo e separato dall'account SuperIA. Il login Google/Facebook/email a SuperIA non concede automaticamente accesso alle API dei provider.

## Distinzione tecnica inderogabile

OAuth per accedere al pannello web di un provider NON equivale a OAuth per chiamare la sua API di inferenza. Il provider deve documentare un flusso di delega per l'applicazione di terze parti e autorizzare l'uso API con gli scope concessi. Se offre soltanto API key, non simulare OAuth e non automatizzare l'estrazione della chiave dal browser.

Le API key create dall'utente possono essere considerate solo come alternativa esplicitamente autorizzata, con inserimento una tantum e conservazione cifrata server-side; non vanno mai richieste se il provider offre un collegamento OAuth ufficiale. Nessuna chiave va salvata nel client Android o nel repository.

## Catalogo verificato / candidati

| Servizio | Modalità verificata | Gratuità / limiti | Decisione |
|---|---|---|---|
| Kilo AI Gateway | Endpoint anonimo per modelli marcati `:free`; nessuna chiave. Limite documentato 200 richieste/ora/IP. | Modelli gratuiti soggetti a disponibilità e rate limit; non è garanzia di capacità. | Candidato prioritario per test anonimo. Non serve collegamento account. |
| AI Horde | API comunitaria con chiave pubblica anonima condivisa; testo e immagini secondo worker disponibili. | Coda/priorità anonima bassa; latenza e disponibilità variabili. | Candidato per testo/immagini non urgenti; testare SLA pratico e policy. |
| Pollinations | API classica anonima storicamente disponibile; documentazione/servizio nuovi usano chiave. | Endpoint legacy best-effort e soggetto a limiti; non assumere continuità. | Solo esperimento isolato, non provider primario; verificare endpoint e termini prima di abilitare. |
| OpenRouter | API con chiave account; catalogo di modelli `:free` e router `openrouter/free`. | Free variant: 20 RPM e 50 richieste/giorno per account secondo documentazione corrente; i limiti aumentano solo dopo acquisto crediti, vietato da SuperIA. | Riammesso come candidato solo se l'utente autorizza collegamento supportato o inserimento chiave una tantum; verificare se esiste OAuth API ufficiale. Mai acquistare crediti. |
| Google Gemini API / AI Studio | API key creata da AI Studio; il quickstart API usa una chiave, non un OAuth generico dell'utente finale. | Free tier ricorrente per modelli/regioni idonei, con rate limits; condizioni di uso dati diverse dal paid tier. | Candidato gratuito, ma l'accesso API non va chiamato OAuth finché Google non documenta il flusso delegato adatto. |
| GroqCloud | API key obbligatoria per API; console account separato dal normale login consumer. | Free developer tier con rate limit specifici per modello/organizzazione; superamento produce 429, non deve attivare upgrade. | Candidato dopo autorizzazione una tantum solo con modalità ufficiale; altrimenti API key esplicitamente fornita dall'utente e cifrata. |
| Cloudflare Workers AI | Binding nativo sul Worker o API REST con account ID/token; OAuth login a dashboard non equivale a token inference delegato. | 10.000 Neurons/giorno sul Free; quota esaurita blocca richieste sul Free. Alcuni modelli richiedono piano/crediti: vietati. | Candidato per infrastruttura gestita da SuperIA solo se il proprietario del servizio configura il backend; non chiedere account Cloudflare a ogni utente. |
| Cohere | API key / trial key; endpoint API documentati. | Limiti Free/trial da verificare puntualmente per account e modello; non equiparare trial a quota gratuita perpetua. | Candidato secondario, solo dopo conferma di quota ricorrente e no-card; niente upgrade. |
| SambaNova Cloud | API key; rate limits per tier e modello. | Free/developer tier indicato con limiti giornalieri; modelli Preview possono essere rimossi o limitati. | Candidato secondario, verificare account idoneo e disponibilità modello. |
| Alibaba Cloud Model Studio | Account e credenziali API; starter quota regionale/modello. | Crediti iniziali per alcune regioni/modelli, non necessariamente ricorrenti. | Non considerare provider sempre gratuito; mantenere in quarantena finché non è dimostrata quota ricorrente senza carta. |
| Cerebras Inference | API key e metodo di pagamento per il trial indicato nella verifica. | Credito promozionale temporaneo, non quota gratuita ricorrente. | Escluso per regola no-card/no-trial. |
| Hugging Face Inference Providers | Token/account richiesto. | La verifica corrente segnala zero crediti ricorrenti per Free; PRO è a pagamento. | Escluso dal pool di inferenza gratuita continuativa, riaprire solo se cambiano i termini. |
| GitHub Models | Servizio ritirato il 30 luglio 2026 secondo verifica corrente. | Non disponibile. | Escluso/ritirato. |
| Duck.ai | Chat web guest; non è stata individuata API pubblica ufficiale per integrazione terza parte. | Gratuito per uso consumer con limiti. | Non integrare tramite scraping, reverse engineering o WebView fragile; solo se viene pubblicata API/SDK autorizzata. |
| UsingOpen | Chat guest con limite dichiarato di 10 prompt/giorno; nessuna API pubblica ufficiale verificata. | Limite guest. | Solo sito/esperimento, non backend provider finché non esiste API autorizzata. |
| ROK | Chat guest; API richiede chiave. | Uso guest e accesso API sono distinti. | Candidato solo se la chiave/API è fornita con modalità ufficiale e condizioni gratuite confermate. |

## Regole di ammissione nel pool

Ogni provider deve avere una scheda con:
1. URL della documentazione ufficiale API e autenticazione.
2. Tipo di autenticazione: anonima, OAuth delegato, API key, account tecnico.
3. Prova che l'accesso di terze parti sia consentito dai termini.
4. Quota gratuita: ricorrente o una tantum, reset, modelli ammessi e limiti.
5. Carta, billing, trial, top-up e rischio di addebito: tutti assenti.
6. Modalità di revoca token e cancellazione credenziali.
7. Compatibilità OpenAI API / streaming / tool calling / multimodalità.
8. Test con richiesta minima, gestione 401/403/429/5xx e hard-stop.
9. Data dell'ultima verifica e scadenza della verifica.

Solo i provider con tutti i requisiti economici e legali superati possono diventare attivi. Una pagina web gratuita non dimostra l'esistenza di un'API gratuita integrabile.

## Architettura account-linking proposta

- Account SuperIA unico (email/password, Google o Facebook sono metodi di login a SuperIA, non credenziali provider).
- Registro provider per utente con stato: non collegato, collegato, scaduto, quota esaurita, revocato.
- OAuth authorization code con PKCE quando il provider lo supporta; redirect URI verificato; scope minimo; state/nonce anti-CSRF.
- Token e refresh token cifrati con KMS/secret manager lato server, separati per utente e provider; mai nel client, log, analytics o Git.
- Refresh server-side solo quando consentito; se revocato/scaduto, richiesta di nuovo collegamento nella chat.
- Per provider solo API-key: percorso facoltativo esplicito, non presentarlo come OAuth; chiave cifrata e revocabile, mai richiesta a ogni messaggio.
- Backend multi-tenant: ogni richiesta può usare solo le credenziali appartenenti all'utente autenticato; isolamento testato.
- Nessuna rotazione di chiavi/account per aggirare quote o limiti.
- Router sceglie prima provider anonimi, poi provider collegati dall'utente, esclusivamente entro quota gratuita.
- Quota esaurita: disabilitare provider per il periodo previsto e provare il prossimo; nessun tentativo di upgrade o pagamento.
- UI chat: messaggio contestuale e pulsante "Collega [provider]" solo quando indispensabile; ritorno automatico alla conversazione dopo autorizzazione.
- Impostazioni: elenco collegamenti, stato, quota, ultimo utilizzo e pulsante "Scollega".

## Sicurezza e privacy

Non chiedere né memorizzare password dei provider. Non usare cookie del browser come sostituto OAuth. Non leggere credenziali da sessioni consumer. Spiegare all'utente che il provider riceve i prompt necessari per generare la risposta e mostrare le rispettive policy. Consentire revoca e cancellazione. Il token di refresh è un segreto equivalente a una password e va protetto con cifratura e accesso minimo.

## Prossime attività

1. Audit endpoint ufficiali e modalità OAuth/API-key per ogni candidato.
2. Verificare in particolare se OpenRouter, Groq, Google, Cohere e SambaNova offrono davvero OAuth delegato per app terze parti; non presumere che login dashboard sia sufficiente.
3. Test anonimo Kilo e AI Horde senza credenziali, senza scraping e senza aggirare rate limit.
4. Progettare schema DB/token vault multi-tenant solo dopo avere un hosting gratuito realmente utilizzabile; non richiedere ora all'utente account Cloudflare/Neon.
5. Attivare un solo provider alla volta e ottenere una risposta reale nella chat.
6. Continuare a vietare la creazione APK fino al superamento della prova end-to-end con risposta AI reale e secondo turno conversazionale.

## Stato

- Questa microfase aggiorna la policy e il catalogo candidati; non implementa ancora OAuth né attiva provider.
- Nessun account provider creato, nessun token/chiave acquisito, nessun deploy o chiamata inference reale.
- Nessun APK creato.
- Fonti iniziali consultate il 2 dicembre 2026:
  - https://kilo.ai/docs/gateway/authentication
  - https://openrouter.ai/collections/free-models/
  - https://developers.cloudflare.com/workers-ai/platform/pricing/
  - https://developers.cloudflare.com/workers-ai/platform/errors/
  - https://console.groq.com/docs/quickstart
  - https://console.groq.com/docs/rate-limits
  - https://docs.sambanova.ai/docs/en/models/rate-limits
  - https://docs.cohere.com/docs/rate-limits
  - https://www.freetricks.net/which-ai-providers-still-give-you-a-free-api-key/
  - https://broadrouter.com/data/llm-api-free-tiers-and-rate-limits/
