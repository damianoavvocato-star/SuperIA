# Ricerca web gratuita Tavily — integrazione backend

Aggiornato: 2 dicembre 2026.

## Stato

L'adapter Tavily è stato aggiunto al backend come funzione opzionale e disabilitata per impostazione predefinita. Nessun account o API key è stato creato, nessuna richiesta reale è stata inviata, nessuna quota è stata consumata. L'app Android non è ancora collegata a questa rotta.

## Condizioni obbligatorie per abilitarla

Tutte le seguenti variabili server devono essere impostate esplicitamente a `true`, oltre alla chiave segreta:
- `SUPERIA_TAVILY_APPROVED_FREE`
- `SUPERIA_TAVILY_NO_PAYMENT_METHOD`
- `SUPERIA_TAVILY_HARD_STOP`
- `SUPERIA_TAVILY_PAYG_DISABLED`
- `SUPERIA_TAVILY_DATA_POLICY_APPROVED`
- `SUPERIA_TAVILY_API_KEY` contiene la chiave segreta, solo server-side.

Queste variabili sono attestazioni amministrative e non sostituiscono la verifica manuale del piano Researcher. Tavily dichiara 1.000 crediti al mese, nessuna carta richiesta e arresto delle richieste quando i crediti finiscono, salvo attivazione volontaria di Pay As You Go. Per SuperIA Pay As You Go deve restare disattivato. Non inserire mai la chiave nell'app Android o nel repository.

## Endpoint

`POST /api/v1/research/search` richiede Bearer token di un dispositivo associato.

Corpo:
```json
{
  "query": "argomento da cercare",
  "max_results": 5,
  "topic": "general",
  "time_range": "week"
}
```

- Query: 3–400 caratteri.
- Risultati: massimo 5.
- Ricerca: solo profondità `basic`, una credit per richiesta secondo il listino Tavily.
- Nessuna risposta generata da Tavily, nessun raw page content e nessuna immagine; vengono restituiti titolo, URL HTTPS, estratto e score.
- Risposta upstream limitata a 64 KiB; estratti limitati a 2.400 caratteri.
- Rate limit locale: 10 richieste/minuto per dispositivo.
- Budget prudenziale condiviso tra tutti i dispositivi: 900 crediti/mese, sotto i 1.000 dichiarati dal piano Free. Il contatore persistente si aggiorna prima della chiamata: errori di rete possono consumare un credito locale anche se il provider non lo ha addebitato. È una scelta conservativa.
- Se il provider restituisce 402/429/432/433, la ricerca viene bloccata fino al mese successivo. Non si effettuano retry automatici né upgrade.
- Nessun failover verso servizi a pagamento.

## Test

I test simulano il provider con HTTP mock e verificano:
- disabilitazione se manca anche una sola attestazione;
- autenticazione dispositivo;
- richiesta basic senza raw content/answer;
- filtro degli URL non HTTPS;
- limite dimensione risposta;
- blocco mensile condiviso e blocco persistente dopo risposta quota esaurita.

Non viene eseguito alcun test live.


## Lettura URL gratuita Jina Reader (seconda funzione, ancora disabilitata)

È stata aggiunta anche la rotta `POST /api/v1/research/read`, che usa l'endpoint pubblico Jina Reader senza API key per convertire una pagina HTTPS pubblica (anche PDF supportati dal servizio) in testo leggibile.

Per evitare qualunque chiamata esterna prima dell'approvazione manuale, la rotta resta disabilitata finché non sono impostate tutte queste attestazioni server:
- `SUPERIA_JINA_READER_APPROVED_FREE=true`
- `SUPERIA_JINA_READER_NO_API_KEY=true`
- `SUPERIA_JINA_READER_TERMS_APPROVED=true`

La funzione:
- richiede token dispositivo;
- accetta solo URL HTTPS pubblici, rifiuta localhost, suffissi locali, credenziali nell'URL e IP non pubblici;
- non invia chiavi API o dati di autenticazione a Jina;
- limita il testo estratto a 64 KiB;
- applica un limite globale di 15 richieste/minuto e 5/minuto per dispositivo, più prudente dei 20 RPM documentati per l'uso senza chiave;
- non effettua retry automatici in caso di 429 o errore.

Il limite globale è condiviso nel database e quindi protegge più dispositivi che usano lo stesso backend. La rotta non è ancora collegata all'app Android. Nessuna chiamata live eseguita.


## Hardening SSRF per Jina Reader — 2 dicembre 2026

- La validazione ora risolve il nome host prima di inviare la richiesta a Jina e rifiuta il dominio se almeno un indirizzo A/AAAA restituito non è globale/pubblico; anche gli errori DNS e le risposte DNS vuote falliscono in modo chiuso.
- La risoluzione è limitata a 5 secondi. Il client HTTP non segue redirect, così una risposta 3xx non può trasformarsi in una seconda richiesta verso una destinazione differente.
- Aggiunti test mock per DNS misto pubblico/privato, DNS non risolvibile e redirect; i test usano un resolver deterministico e non effettuano query DNS reali.
- Limite residuo: la risoluzione locale non può garantire contro ogni possibile DNS rebinding tra il controllo del backend e la risoluzione effettuata dal servizio proxy Jina. L'endpoint resta disabilitato finché non è approvato e la funzione non va considerata un proxy per URL non fidati.


## Ricerca scientifica gratuita OpenAlex (senza chiave) — 2 dicembre 2026

- Aggiunta la rotta autenticata POST /api/v1/research/scholarly, che interroga esclusivamente l'API keyless OpenAlex: nessun account, chiave, carta o billing configurato da SuperIA.
- Restituisce fino a 5 record bibliografici compatti (titolo, DOI, anno, autori, stato open access, link HTTPS e citazioni), senza scaricare PDF o full text.
- Risposta limitata a 64 KiB; rate limit condiviso 20/minuto e 5/minuto per dispositivo; budget prudenziale persistente di 80 richieste al giorno UTC per tutti i dispositivi. Una risposta upstream 429 blocca OpenAlex fino al giorno UTC successivo.
- Nessuna chiave OpenAlex viene creata o richiesta; non viene usato il percorso API con budget giornaliero a pagamento/prepagato. Non è un motore di ricerca generale del web, ma un indice scientifico.
- Test unitari e API mock; nessuna richiesta reale e nessuna quota consumata.


## Collegamento Android (client e pannello Ricerca) — 2 dicembre 2026
- Aggiunto il client Android autenticato per le tre rotte: ricerca web Tavily, lettura URL Jina Reader e ricerca scientifica OpenAlex.
- Nel pannello chat è disponibile il pannello Ricerca con campi per query e URL e azioni separate per ricerca web, studi scientifici e lettura pagina. I risultati vengono mostrati nel pannello senza inserirli automaticamente nel prompt della chat.
- Il client richiede token dispositivo, accetta soltanto backend HTTPS, non segue redirect, limita le risposte a 64 KiB e non contiene chiavi provider.
- Le funzioni remote restano dipendenti dal backend HTTPS/database e dalle attestazioni gratuite; Tavily e Jina sono disabilitati per default. OpenAlex usa solo API keyless con budget interno.
- Aggiunti test JVM per i controlli preventivi HTTPS, credenziali e query; test/build Android non ancora eseguiti. Nessun APK creato.


## Crossref e Wikipedia italiana — 2 dicembre 2026
- Crossref: aggiunta ricerca bibliografica tramite REST API pubblica anonima, senza account, API key o pagamento. SuperIA usa esclusivamente il pool Public, senza `mailto` inventato e senza Metadata Plus; query limitate a una richiesta al secondo globalmente, 5/minuto per dispositivo, 5 risultati e risposta upstream massima 64 KiB. HTTP 429 viene rispettato con pausa.
- Wikipedia: aggiunta ricerca nell'enciclopedia italiana tramite API pubblica MediaWiki, User-Agent identificativo, massimo 8 richieste/minuto globali (margine sotto il limite anonimo documentato di 10/minuto), 5/minuto per dispositivo, massimo 5 voci e risposta 64 KiB. Rispettare `Retry-After` e robot/API policy.
- Android: aggiunte azioni Crossref e Wikipedia nel pannello Ricerca, risultati con titolo, riferimenti e link; i risultati non vengono inseriti automaticamente nel prompt.
- Test mock per gli adapter, 429, headers senza chiavi e route autenticate; test Android di validazione input. Nessuna chiamata live, nessun account/chiave, nessun pagamento.
- Crossref REST API: https://www.crossref.org/documentation/retrieve-metadata/rest-api/ e https://www.crossref.org/documentation/retrieve-metadata/rest-api/access-and-authentication/ . Wikimedia rate limits: https://www.mediawiki.org/wiki/Wikimedia_APIs/Rate_limits e REST API policies: https://www.mediawiki.org/wiki/API:REST_API/Policies .


## arXiv — 2 dicembre 2026
- Aggiunta ricerca di metadati/preprint tramite API Atom pubblica `export.arxiv.org/api/query`, senza chiavi, account o pagamenti. Sono restituiti titolo, abstract, autori, data, identificativo e URL HTTPS; nessun download automatico del PDF.
- Il backend impone una richiesta globale ogni 3 secondi (serializzazione), massimo 5/minuto per dispositivo, 5 risultati, risposta massima 64 KiB, redirect disabilitati e User-Agent identificativo. Rispetta 429 con pausa; rifiuta XML con DOCTYPE/ENTITY.
- Android: nuovo pulsante arXiv nel pannello Ricerca e visualizzazione risultati. I risultati restano separati dalla chat.
- Documentazione ufficiale: https://info.arxiv.org/help/api/user-manual.html e https://info.arxiv.org/help/api/tou.html .
