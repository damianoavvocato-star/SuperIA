# Piano di ampliamento gratuito delle capacità AI — SuperIA

Aggiornato: 2 dicembre 2026  
Ambito: SuperIA personale, Android, inferenza AI esclusivamente online. Questo documento prevale sulle proposte storiche local-first quando sono in conflitto con le decisioni correnti.

## 1. Decisione utente e criterio economico

L'utente autorizza a considerare anche provider che usano prompt e risposte per addestrare o migliorare i propri modelli/prodotti. Questa caratteristica, da sola, non è più motivo di esclusione; deve però essere dichiarata chiaramente nell'app.

Il requisito inderogabile è **costo totale pari a zero per l'utente, senza possibilità tecnica o contrattuale di generare addebiti**:
- nessuna carta o metodo di pagamento obbligatorio;
- nessuna sottoscrizione, ricarica, acquisto, deposito, overage o credito acquistabile;
- nessun passaggio automatico a un piano pagato;
- nessun modello o strumento a pagamento raggiungibile per errore;
- al termine della quota gratuita, blocco netto e passaggio solo a un altro provider/funzione già verificato e gratuito;
- nessun account multiplo, rotazione di chiavi o altra tecnica per eludere limiti o condizioni.

Sono accettabili quote gratuite limitate, giornaliere/mensili, crediti promozionali non acquistabili e servizi che si arrestano a quota esaurita, purché non scattino costi e l'uso sia ammesso dai termini applicabili. Una prova gratuita a tempo non è una fonte stabile: va classificata separatamente e non deve diventare dipendenza del servizio.

L'accettazione dell'uso dei dati per training non elimina gli obblighi di sicurezza, la verifica delle condizioni d'uso, le restrizioni territoriali/consumer, il consenso informato o la protezione dei segreti. Le chiavi API restano solo sul backend.

## 2. Modalità d'integrazione

Ogni capacità va classificata in una di queste classi:
1. **Gratuita senza quota di provider**: codice/libreria open source o funzione deterministica eseguita nell'app/backend già disponibile, senza consumo di un servizio esterno. Verificare licenza, dipendenze, costi infrastrutturali e compatibilità.
2. **API con quota gratuita**: servizio remoto con quota a prezzo zero e hard-stop verificabile. Si può integrare solo dopo aver verificato termini, area geografica, assenza di carta/billing, modello esatto, limiti e risposta al superamento.
3. **Servizio gratuito via web/app, ma senza API consentita**: non automatizzare scraping, reverse engineering o riuso di account/sessioni. Può essere indicato come collegamento esterno, non come provider automatico.
4. **Open-weight / open-source che richiede GPU o hosting**: non è automaticamente gratuito da eseguire online. Non reintrodurre inferenza LLM locale; valutare solo se esiste un hosting online gratuito e autorizzato, altrimenti lasciare come alternativa futura non attiva.
5. **Escluso/non verificato**: niente integrazione finché non emergono prove ufficiali sufficienti.

Non si può promettere AI online illimitata e gratuita: GPU, storage, banda e servizi hanno costi per chi li eroga. L'obiettivo è combinare tutte le quote gratuite lecite, con failover trasparente, senza promettere disponibilità infinita.

## 3. Catalogo delle capacità da coprire

### A. Conversazione e ragionamento
- Chat generalista multilingue, italiano prioritario.
- Ragionamento, spiegazioni, sintesi, riscrittura, brainstorming e pianificazione.
- Conversazioni multi-turno, memoria per progetto, profili e istruzioni personalizzate.
- Risposte in streaming, interruzione, retry idempotente e ripresa dopo perdita rete/riavvio.
- Modelli alternativi per codice, ragionamento, velocità e contesto lungo.
- Failover tra provider e modelli gratuiti approvati, con quota e stato visibili.

### B. Ricerca e conoscenza online
- Ricerca web, ricerca per notizie e aggiornamenti, confronto fonti.
- Apertura/lettura URL, estrazione testo, riassunto e confronto pagine.
- Citazioni e link alle fonti, data di pubblicazione e distinzione tra fatti e inferenze.
- Ricerca scientifica e accademica, metadati bibliografici e DOI.
- Ricerca immagini e video solo quando utile e consentita.
- Ricerca geografica/mappe e dati pubblici.
- Cache locale limitata e trasparente; nessuna memorizzazione di prompt lato provider oltre le condizioni dichiarate.

### C. Documenti e conoscenza personale
- PDF nativi e scansioni, DOCX, ODT, TXT, Markdown, HTML, CSV, XLSX, PPTX e formati aperti.
- Estrazione testo, tabelle, immagini, pagine e metadati.
- OCR per scansioni, foto, screenshot e testo multilingue.
- Sintesi, domande/risposte, confronto versioni, estrazione dati e citazioni pagina/paragrafo.
- Ricerca full-text e semantica, indicizzazione, RAG, reranking e riferimenti alla fonte.
- Creazione e modifica di documenti, fogli, presentazioni e report.
- Archivio cifrato per chat/progetto, esportazione e cancellazione verificabile.

### D. Immagini e grafica
- Comprensione di immagini, screenshot, grafici, diagrammi e fotografie.
- OCR, classificazione, rilevamento oggetti, segmentazione e descrizione accessibile.
- Generazione da testo, varianti, inpainting/outpainting, rimozione sfondo e upscaling.
- Editing guidato, ritaglio, composizione, conversione e annotazioni.
- Generazione di icone, loghi, illustrazioni, mockup, diagrammi e infografiche.
- Verifica separata di licenze di modelli, pesi, dataset e output.

### E. Audio, voce e lingue
- Speech-to-text, trascrizione multilingue e riconoscimento lingua.
- Trascrizione con timestamp, segmentazione parlanti e sottotitoli.
- Text-to-speech, lettura ad alta voce, voce conversazionale e accessibilità.
- Traduzione testo/audio, doppiaggio, sincronizzazione e sottotitoli.
- Pulizia audio, riduzione rumore, separazione voce/musica e conversione formati.
- Generazione audio/musica/effetti solo con modelli e licenze idonei.
- Clonazione vocale solo con consenso esplicito e controlli anti-abuso.

### F. Video e animazione
- Comprensione e riassunto video, capitoli, scene, oggetti e OCR dei fotogrammi.
- Trascrizione, sottotitoli, traduzione e doppiaggio.
- Taglio automatico, clip brevi, rimozione silenzi, montaggio e conversione.
- Storyboard, presentazioni animate, avatar e lip-sync.
- Generazione/trasformazione video da testo o immagini solo quando esiste quota gratuita stabile verificata.
- Elaborazioni classiche con FFmpeg non sono inferenza AI e vanno conteggiate separatamente.

### G. Programmazione e creazione
- Spiegazione, completamento, revisione, refactoring e generazione di codice.
- Debug, test, analisi statica, documentazione e migrazioni.
- Generazione di pagine web, UI, prototipi e piccoli strumenti.
- Analisi repository Git, issue e changelog.
- Esecuzione di codice solo in sandbox isolata, con limiti CPU/memoria/tempo e consenso prima di operazioni esterne o distruttive.
- Nessun deploy, acquisto, modifica account o invio dati esterno senza autorizzazione.

### H. Dati, calcolo e produttività
- Calcolatrice, matematica simbolica e numerica, conversioni e unità.
- Analisi CSV/XLSX, pulizia dati, statistiche e grafici.
- Tabelle pivot, formule, controllo qualità e spiegazione dei risultati.
- Presentazioni, diagrammi, mappe mentali, schemi e diagrammi di flusso.
- Pianificazione, calendari e liste attività; integrazioni esterne solo se gratuite e autorizzate.
- Generazione di PDF, report e file esportabili.

### I. Agenti e automazioni
- Uso di strumenti (tool calling), piani multi-step e agenti specializzati.
- Workflow visuali, trigger, code di lavoro e attività in background.
- Connettori a servizi personali solo con autorizzazione, permessi minimi e conferma per azioni irreversibili.
- Registro azioni, anteprima, annullamento quando possibile e audit log.
- Hard cap per chiamate, tempo e risorse; stop a quota zero.
- Non automatizzare account creation, click-through di termini, pagamenti, elusione di CAPTCHA o limiti provider.

### J. Aree specialistiche
- Apprendimento, tutor, esercizi e flashcard.
- Ricerca scientifica, lettura paper e bibliografie.
- Supporto giuridico e amministrativo con fonti, data e avvertenza di verifica professionale.
- Analisi economica e finanziaria descrittiva senza eseguire transazioni.
- CAD/3D, mesh, conversione e visualizzazione, se le dipendenze sono gratuite.
- Sicurezza informatica difensiva: analisi configurazioni, dipendenze, vulnerabilità e hardening; niente funzioni offensive o malware.
- Accessibilità: dettatura, lettura, descrizioni immagini, semplificazione e traduzione.

## 4. Prima mappa di candidati e limiti noti

| Fonte/candidato | Capacità potenzialmente utili | Stato e condizioni |
|---|---|---|
| Cloudflare Workers AI | Chat, embeddings, reranking, traduzione, ASR, TTS, visione, classificazione e generazione immagini; catalogo documenta 76 modelli | Candidato API principale già presente. Quota condivisa di 10.000 Neurons/giorno sul piano Free; alcuni modelli richiedono billing. Ogni modello va verificato singolarmente e non si deve superare la quota. Il modello chat attuale GLM-4.7-Flash resta l'unico in allowlist finché non si completa audit di prezzo e uso. |
| Google AI Studio / Gemini API | Chat, multimodalità e alcuni strumenti come code execution/URL context | Google dichiara Free tier e uso dei contenuti per migliorare i prodotti; tuttavia le condizioni API per client resi disponibili in EEA e l'uso consumer vanno rispettati. Non riattivare Gemini Free in SuperIA Italia senza una base contrattuale verificata. |
| Google Cloud Vision, Speech-to-Text, Text-to-Speech, Translation, Video Intelligence, Natural Language | OCR/visione, audio, voce, traduzione, video e NLP | Google pubblica quote mensili gratuite per alcune API, ma occorre verificare per ciascuna API se attivazione, account e billing richiedono carta/metodo di pagamento e se l'hard-stop è effettivo. Non attivare automaticamente. |
| Open-source non-LLM (es. Tesseract, FFmpeg, Whisper/whisper.cpp, librerie PDF e immagini) | OCR, media, parsing, trascrizione e manipolazione file | Codice potenzialmente gratuito; licenza, pesi, dipendenze, hardware e hosting vanno verificati. L'esecuzione di LLM locali resta esclusa. |
| Provider già esaminati (Groq, Cohere, OpenRouter, NVIDIA NIM, Alibaba, Cerebras, SambaNova, Mistral, Hugging Face, GitHub Models, Z.AI, Synap) | Chat/inferenza o strumenti specializzati | Applicare le decisioni aggiornate nel registro provider. La gratuità nominale non basta: uso consumer/produzione, EEA, carta, scadenza crediti e hard-stop possono escludere un servizio. |

## 5. Riferimenti ufficiali iniziali

- Cloudflare Workers AI catalogo: https://developers.cloudflare.com/workers-ai/models/
- Cloudflare Workers AI prezzi e quote: https://developers.cloudflare.com/workers-ai/platform/pricing/
- Cloudflare Workers AI dati: https://developers.cloudflare.com/workers-ai/platform/data-usage/
- Google Gemini API prezzi: https://ai.google.dev/gemini-api/docs/pricing
- Google Gemini API termini: https://ai.google.dev/gemini-api/terms
- Google Cloud strumenti AI gratuiti: https://cloud.google.com/use-cases/free-ai-tools
- OpenAI API prezzi (riferimento per escludere API a consumo): https://platform.openai.com/pricing/

Le quote e i termini cambiano: registrare data di verifica e conservare l'URL ufficiale per ogni scheda.

## 6. Gate prima di attivare qualunque funzione

Una funzione può passare a "integrabile" solo quando sono documentati:
- prezzo effettivo zero per il caso d'uso e paese Italia/EEA;
- assenza di carta/metodo di pagamento e di billing che possa generare addebiti;
- quota e comportamento esatto a quota esaurita (hard-stop dimostrato);
- API/SDK ufficiale e permesso d'uso per app personale;
- modello/endpoint esatto, licenza e capacità;
- trattamento dati, training e retention descritti all'utente;
- timeout, rate limit, limiti input/output e fallback;
- test automatici simulati e, solo dopo autorizzazione, test live senza rischio di costi.

Le variabili di configurazione non costituiscono prova di account gratuito. Nessun provider deve essere abilitato in produzione solo perché il codice lo supporta.

## 7. Ordine di lavoro

1. Ampliare l'audit dei provider e dei modelli, partendo dal catalogo Cloudflare e dalle API gratuite con quote permanenti.
2. Separare le capacità AI da quelle deterministiche/non-LLM, così funzioni come PDF, calcoli, conversioni e media non consumano token inutilmente.
3. Progettare interfacce modulari per chat, vision, OCR, embeddings, ASR, TTS, traduzione, immagini, video e tool execution.
4. Integrare prima le funzioni a costo zero senza provider, poi le API con quota gratuita verificata.
5. Implementare quote per provider/funzione, telemetria senza contenuti sensibili, hard-stop e fallback.
6. Testare tutte le funzioni con provider simulati; nessuna chiamata live o consumo di quota senza autorizzazione.
7. Mantenere la chat online come gate prioritario. Nessun APK fino al completamento e all'autorizzazione esplicita dell'utente.

## 8. Stato iniziale al 2 dicembre 2026

- Decisione utente registrata: uso dei prompt per training accettabile; costo totale deve restare zero.
- Il router di produzione continua ad avere un solo provider candidato Cloudflare e un solo modello chat approvato dal codice; non è ancora attivato su account reale.
- La suite backend del run GitHub Actions 46817161856, commit `34eaaf137a4571fb50fcb5a4cdfb419d143528fb`, è conclusa con successo.
- Nessuna chiave/account/provider attivato, nessuna quota consumata, nessun servizio remoto creato, nessun APK o deploy.
- Questo documento è una mappa di copertura e un piano: non dichiara le funzioni elencate già implementate.


## 9. Ricognizione tecnica dettagliata — 2 dicembre 2026

### Cloudflare Workers AI: un pool condiviso, non 76 API gratis separate

Il catalogo ufficiale mostra 76 modelli e le seguenti famiglie: generazione testo, embeddings, classificazione/reranking, image-to-text/vision, text-to-image, ASR, TTS, traduzione e rilevamento attività vocale. La presenza nel catalogo non garantisce da sola l'accesso Free: la tariffa è misurata in Neurons per modello e tutte le richieste consumano l'allocazione giornaliera comune di 10.000 Neurons del piano Workers Free.

Esempi di prezzi ufficiali espressi in Neurons:
- GLM-4.7-Flash: 5.500 Neurons per milione di token input e 36.400 per milione di token output.
- EmbeddingGemma 2: 154 Neurons per milione di token input.
- BGE-M3: 1.075 Neurons per milione di token input.
- Whisper: 41,14 Neurons per minuto audio.
- Whisper Large v3 Turbo: 46,63 Neurons per minuto audio.
- MeloTTS: 18,63 Neurons per minuto audio.
- FLUX.1 Schnell: 4,8 Neurons per tile 512x512 e 9,6 per step.

Questi esempi sono prezzi/consumi del pool, non una conferma che il singolo account SuperIA sia già abilitato. Il piano Free blocca le richieste quando si supera l'allocazione; non attivare Workers Paid o AI Gateway prepaid. I modelli contrassegnati come paid-only sono vietati. Prima di ampliare la allowlist servono verifica account-level senza metodo di pagamento, verifica del modello esatto sul piano Free e test simulati di hard-stop. Il modello chat attualmente configurato resta invariato; non aggiungere modelli alternativi solo sulla base del catalogo.

### Ricerca web e lettura URL

| Servizio | Dati ufficiali | Decisione |
|---|---|---|
| Tavily Researcher | 1.000 crediti API/mese, nessuna carta richiesta; il fornitore dichiara che le chiamate si fermano quando i crediti finiscono e che non viene addebitato nulla a meno che l'utente abiliti Pay As You Go. | CANDIDATO forte per ricerca/estrazione web. Integrare solo con piano Researcher, Pay As You Go disabilitato e test di esaurimento quota. |
| Exa Starter | 10 crediti al mese più bonus iniziale, nessun metodo di pagamento richiesto; piano Developer separato con Pay As You Go e pagamento. | CANDIDATO condizionato: verificare che l'account Starter si fermi e non possa passare automaticamente al piano Developer. Non abilitarlo ora. |
| SearXNG | Metamotore open source AGPL-3.0 che aggrega motori esterni; si può auto-ospitare. | Il software è gratuito, ma l'hosting pubblico richiede risorse. Le istanze pubbliche non sono una dipendenza affidabile o garantita per un'app. Valutare solo un'istanza pubblica con API e condizioni d'uso esplicite; non creare hosting a pagamento. |
| DuckDuckGo Instant Answer | Risposte istantanee/riassunti di alcune query, non un'API generale di ricerca web completa. | Possibile fallback limitato, non sostituisce ricerca web completa; verificare endpoint e limiti prima di usarlo in produzione. |

Tavily ed Exa richiedono chiave/account e non sono ancora attivati. Nessuna chiave deve essere inserita nel client Android. Ricerca e fetch URL devono avere limiti per dominio, dimensione, timeout, SSRF protection, rispetto robots/termini e nessun bypass di login/paywall/CAPTCHA.

### Funzioni gratuite senza API AI

Queste capacità possono essere realizzate con codice e librerie aperte, senza consumare la quota LLM:
- parsing e indicizzazione PDF/DOCX/XLSX/PPTX/CSV/HTML;
- ricerca testuale, filtri, ordinamento, estrazione metadati e tabelle;
- calcoli, conversioni unità, date, statistiche e grafici;
- compressione/estrazione archivi, hashing, checksum e conversione formati;
- taglio, unione, ridimensionamento e conversione media con FFmpeg, nel rispetto della licenza/build scelta;
- operazioni immagine classiche (crop, rotate, resize, compressione, filtri e rimozione metadati);
- OCR tramite Tesseract (licenza Apache 2.0) solo se eseguito su risorse già disponibili e con licenza/dipendenze verificate;
- generazione di documenti, fogli, presentazioni e PDF tramite librerie open source;
- sottotitoli e sincronizzazione da trascrizioni già ottenute.

Queste operazioni non sono inferenza AI e non devono essere presentate come tali. Anche se il software non costa, hosting, storage, banda, elaborazione server e licenze di componenti commerciali possono introdurre costi: usare l'elaborazione Android o infrastruttura già disponibile quando possibile, senza reintrodurre LLM locali.

### Decisione immediata

1. Tavily è il primo candidato da portare alla fase di verifica tecnica/account-level per la ricerca web.
2. Exa resta candidato secondario, subordinato alla prova del blocco a quota zero.
3. Cloudflare resta la base per chat; le funzioni non-chat verranno aggiunte per gradi dopo verifica del pool Neurons e dei modelli specifici.
4. Le funzioni deterministiche e i parser saranno implementati senza chiamate AI e senza consumo di token.
5. Nessun servizio viene attivato o chiamato dal vivo senza autorizzazione esplicita; nessuna chiave o account viene creato automaticamente.

### Fonti ufficiali
- Cloudflare catalogo modelli: https://developers.cloudflare.com/workers-ai/models/
- Cloudflare prezzi e quote: https://developers.cloudflare.com/workers-ai/platform/pricing/
- Cloudflare errori e hard-stop: https://developers.cloudflare.com/workers-ai/platform/errors/
- Tavily prezzi: https://www.tavily.com/pricing
- Tavily crediti e limiti: https://help.tavily.com/articles/8298987937-billing-credits-usage-limits
- Exa prezzi: https://exa.ai/pricing
- SearXNG repository/licenza: https://github.com/searxng/searxng
- Whisper repository/licenza: https://github.com/openai/whisper


### Jina AI Reader — lettura URL gratuita senza chiave
- La documentazione ufficiale descrive `https://r.jina.ai` come servizio Reader che converte URL in testo leggibile da LLM e supporta anche PDF.
- La pagina ufficiale riporta 20 richieste/minuto senza API key; con chiave gratuita aumenta il limite ma l'API conta token in output. La lettura base senza chiave è quindi il candidato preferibile per estrazione URL a volume basso.
- L'endpoint di ricerca `s.jina.ai` è bloccato senza chiave e ogni richiesta consuma token; non va confuso con il Reader.
- Stato: candidato per una funzione separata "Leggi URL", con limite locale prudenziale inferiore al limite pubblico. Prima dell'integrazione vanno verificati termini d'uso e comportamento dell'endpoint; nessuna chiamata live eseguita.
- Fonti: https://jina.ai/en-US/reader/ ; https://jina.ai/en-US/api-dashboard/rate-limit/ .

### Google Custom Search JSON API — esclusa per nuova integrazione
- La documentazione ufficiale dichiara 100 query/giorno gratuite, ma l'API è chiusa ai nuovi clienti e il servizio verrà dismesso il 1 gennaio 2027; le opzioni oltre quota richiedono billing.
- Esito: non iniziare una nuova integrazione, anche se il piano Free nominale esiste ancora per i clienti già attivi.
- Fonte: https://developers.google.com/custom-search/v1/overview .


### Ricerca scientifica gratuita senza chiave — OpenAlex
- Aggiunta l'integrazione keyless OpenAlex per metadati scientifici e pubblicazioni: accesso di base gratuito senza account o API key, dati CC0. Sono esclusi chiavi, prepaid usage e piani a pagamento.
- L'adapter restituisce solo metadati compatti e link HTTPS; non scarica full text e non genera risposte AI. Budget interno 80 richieste/giorno UTC e rate limit condiviso.


### Nuove fonti gratuite: Crossref e Wikipedia
- Crossref REST API pubblica anonima: metadati bibliografici senza registrazione e senza chiave; pool Plus premium escluso. Limite applicato da SuperIA: massimo una ricerca bibliografica al secondo globalmente, più 5/minuto per dispositivo.
- Wikipedia italiana: API pubblica MediaWiki, con User-Agent identificativo e limite globale interno 8/minuto per rimanere sotto il limite anonimo documentato. Risultati enciclopedici estratti in forma testuale; contenuti riutilizzabili secondo la licenza della singola pagina e con attribuzione/link.
- Entrambe le fonti sono ricerca di metadati/enciclopedia, non provider di modelli linguistici e non sostituiscono il motore web generale.


### arXiv: preprint e metadati scientifici
- Integrata l'API Atom pubblica di arXiv senza account o API key; metadati, abstract, autori e link. Nessun download PDF automatico.
- Il limite di un accesso ogni tre secondi e una sola connessione è rispettato globalmente per l'intero backend; le regole vietano di distribuire le richieste su più macchine per aggirare il limite. Nessuna quota commerciale.


### Cloudflare Workers AI via binding nativo Python
- Nuovo percorso per evitare API key e token: il Worker usa il binding nativo env.AI e chiama il modello Cloudflare direttamente dal runtime Python.
- Modello allowlist: @cf/zai-org/glm-4.7-flash, indicato da Cloudflare come compatibile con Workers Free; 131k context, multilingua, reasoning e function calling.
- Workers Free dispone di 10.000 Neurons/giorno; superata la quota, le richieste vengono rifiutate. SuperIA non deve attivare Workers Paid o billing automatico.
- Il router ha un hard-stop persistente su errore quota 3036 e cooldown per errore temporaneo 3040. Errore che indica piano a pagamento disabilita il provider.
- Stato codice: binding collegato all'entrypoint Python, configurazione AI nel Wrangler di produzione, test mock per risposta e quota. Nessuna chiamata live o attivazione Cloudflare.
- Streaming nativo implementato e verificato localmente end-to-end: un JS ReadableStream simulato viene consumato da Python/Pyodide e inoltrato da FastAPI StreamingResponse come delta SSE progressivi; contextvar preservato nel body ASGI differito. Test backend e runtime passati. Manca solo la prova live autorizzata del binding AI reale e la verifica CPU/limiti su Cloudflare remoto.
- Fonti: https://developers.cloudflare.com/workers/languages/python/ ; https://developers.cloudflare.com/workers-ai/models/glm-4.7-flash/ ; https://developers.cloudflare.com/workers-ai/platform/pricing/ .
