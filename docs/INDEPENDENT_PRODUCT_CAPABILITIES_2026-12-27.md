# Piano di capacità originali SuperIA — prodotti di riferimento e modelli AI

Data: 27 dicembre 2026  
Branch: integration/magiciaedit-audit  
Stato: specifica funzionale e ricognizione iniziale; non equivale a funzioni già implementate.

## 1. Regola di indipendenza e provenienza

SuperIA non deve copiare sorgenti, asset, modelli proprietari, interfacce distintive, database, cataloghi, marchi o contenuti dei prodotti elencati. I prodotti esterni sono riferimenti per identificare bisogni degli utenti. Le funzioni SuperIA devono essere definite da requisiti astratti e implementate con codice originale, algoritmi documentati, componenti con licenza verificata e test propri.

Per ogni modulo conservare:
- requisiti funzionali scritti da SuperIA;
- progettazione e commit della nostra implementazione;
- elenco dipendenze, versioni, licenze, provenienza e avvisi;
- test originali e risultati;
- registro di eventuali contributi esterni autorizzati.

Non è possibile garantire che nessuno contesterà mai una somiglianza o un diritto: il metodo riduce il rischio ma una verifica legale di marchi, copyright, brevetti, licenze e contenuti resta necessaria prima della distribuzione commerciale. Non rinominare o mascherare codice copiato: non lo copieremo.

## 2. Mappatura delle capacità richieste

| Riferimento | Capacità osservata da studiare | Funzione originale prevista in SuperIA | Note e limiti |
|---|---|---|---|
| Freevee | Servizio streaming gratuito con pubblicità, film/serie e canali FAST | Libreria multimediale personale: catalogazione di video posseduti o legalmente accessibili, ricerca, watchlist, player e metadati; eventuale discovery solo da cataloghi autorizzati | Freevee standalone è stato ritirato e i contenuti sono confluiti in Prime Video. Non copiare né ridistribuire film, serie, loghi o cataloghi. Un servizio di streaming pubblico richiede licenze dei contenuti e infrastruttura |
| Google Docs | Editor documenti, collaborazione, commenti, suggerimenti, versioni, dettatura, traduzione, offline | Suite SuperIA documenti: editor testo, autosalvataggio, versioni, commenti, suggerimenti, esportazione/importazione, dettatura e traduzione; collaborazione locale/LAN in una fase successiva | Creare un formato e un'interfaccia propri. Compatibilità DOCX/ODT/PDF da testare; editing collaborativo richiede sincronizzazione e risoluzione conflitti |
| Perplexity | Ricerca web, risposte con citazioni, ricerca approfondita multi-fonte | Ricerca SuperIA: query, fetch consentito, estratti, deduplicazione, citazioni verificabili, confronto fonti e rapporto con cronologia fonti | Internet è necessario. Rispettare robots/ToS, copyright, rate limit e privacy; non replicare il design |
| Playground | Generazione immagini, variazioni, design board, livelli/oggetti modificabili | Studio grafico SuperIA: canvas, livelli, testo, forme, varianti, maschere, ritaglio, esportazione; generazione AI come modulo separato con modello autorizzato | Modello generativo non creato dal solo editor; costi hardware/dataset e licenza separati |
| Fotor | Ritocco, rimozione oggetti/sfondo, miglioramento, restauro, upscale, filtri, avatar | Laboratorio foto SuperIA: crop, livelli, curve, colore, maschere, rimozione/riempimento, denoise, upscale e pipeline batch | Alcune funzioni AI richiedono modelli addestrati; implementare prima strumenti classici deterministici |
| CapCut | Timeline video, template, auto-caption, TTS, sfondo, video da testo/immagini, montaggio guidato | Editor video SuperIA: timeline multi-traccia, taglio, trim, transizioni, titoli, keyframe, audio mix, sottotitoli, export e workflow guidato | La generazione video/audio AI è una capacità separata e onerosa. Non copiare template, musica, font o asset proprietari |
| Anytype | Knowledge base locale, oggetti, relazioni, database, template, offline-first, cifratura | Archivio conoscenza SuperIA: note, pagine, schede, tag, relazioni, viste tabellari, link bidirezionali, ricerca e backup cifrato | Definire schema e storage propri; sincronizzazione multi-dispositivo è fase separata. Non copiare protocollo o UX proprietari |
| Polarr (probabile correzione di “Pollar”) | Filtri condivisibili, regolazioni colore, maschere selettive, ritocco, LUT, batch export, effetti foto/video | Motore look SuperIA: preset originali, curve/HSL, LUT con licenze verificate, maschere, overlay, ritocco e batch processing | “Pollar” non è stato identificato con certezza; la ricerca ha trovato Polarr. Verificare che fosse il prodotto inteso prima di considerare la mappatura definitiva |

### Priorità di realizzazione
1. Documenti e archivio conoscenza (strumenti deterministici, senza modello AI obbligatorio).
2. Editor foto classico con livelli, maschere, colore e pipeline batch.
3. Editor video deterministico e stabile: timeline, compositing, audio e export end-to-end.
4. Ricerca web con citazioni e trasparenza delle fonti.
5. Studio grafico e strumenti AI per immagini.
6. Assistente di scrittura, trascrizione, traduzione e sottotitoli.
7. Streaming/discovery soltanto con contenuti autorizzati e sostenibilità legale/economica.

## 3. Ricognizione modelli: MiniMax H3

Fonte ufficiale: https://www.minimax.io/news/minimax-h3-open-source  
Repository/scheda: https://huggingface.co/MiniMaxAI/MiniMax-H3

La documentazione pubblica descrive H3 come modello multimodale per testo, immagini, video e audio, con generazione video e audio stereo nativo, clip da 4 a 15 secondi e output fino a 2K tramite fase di rigenerazione. Le varianti documentate includono text-to-video, first/last-frame-to-video e riferimenti multimodali.

Aspetti importanti:
- Il Transformer H3 è descritto come modello denso da 33 miliardi di parametri; il text encoder riutilizza pesi Qwen3-VL-32B.
- La pipeline H3 completa comprende H3-Context-IR, ma la stessa MiniMax dichiara che questo preprocessore orchestrato e ospitato non è incluso nel rilascio open-source.
- I pesi sono distribuiti con MiniMax H3 Community License Agreement: non trattarli come MIT/Apache né presumere libertà illimitata di uso, modifica o redistribuzione.
- I requisiti di memoria/GPU sono molto oltre ciò che si può presumere sul Realme C75; serve una misurazione ufficiale e un benchmark reale prima di considerare un deployment.
- Per il nostro obiettivo indipendente, H3 è per ora un riferimento tecnico e un candidato di valutazione licenza/hardware, non una dipendenza runtime né una promessa di funzione integrata.

## 4. Ricognizione modelli: DeepSeek

Fonti:
- API/news ufficiali: https://api-docs.deepseek.com/news/news260424/
- Model card e repository: https://huggingface.co/collections/deepseek-ai/deepseek-v4
- Repository V3: https://github.com/deepseek-ai/DeepSeek-V3

La documentazione consultata presenta DeepSeek-V4 Preview con varianti Pro e Flash, contesto dichiarato fino a 1M token e pesi pubblicati. Il model card consultato distingue API deployment (governato dai termini API) da open-weight deployment (licenza MIT per i pesi di quel rilascio). La licenza va verificata sulla specifica versione scaricata, inclusi tokenizer, codice, dataset e dipendenze.

Il precedente DeepSeek-V3 è descritto nel repository ufficiale come MoE da 671B parametri totali, 37B attivi per token; la dimensione complessiva indicata per i pesi supera 680B. Non è adatto a esecuzione su smartphone. Non assumere che il nuovo modello V4 sia leggero solo perché esiste la variante Flash: la documentazione riporta comunque centinaia di miliardi di parametri totali per la famiglia.

Per SuperIA:
- usare DeepSeek come benchmark di capacità di ragionamento, coding, tool-use e qualità italiana;
- non collegare API DeepSeek come dipendenza obbligatoria, perché ciò richiederebbe provider esterno, rete e termini di servizio;
- non scaricare pesi prima di verificare hardware, dimensioni, licenza esatta e sostenibilità;
- il nostro agente, planner, memoria e strumenti restano codice SuperIA indipendente;
- un modello SuperIA addestrato da zero resta un progetto di ricerca separato, non una conseguenza automatica dell'integrazione di DeepSeek.

## 5. Altri progetti simili individuati

| Progetto | Area | Possibile utilità | Attenzione |
|---|---|---|---|
| ONLYOFFICE Docs | Documenti, fogli, presentazioni, PDF e collaborazione | Riferimento per compatibilità OOXML e collaborazione; codice dichiarato AGPL-3.0 per Docs | AGPL ha obblighi quando si distribuisce/espone una versione modificata; verificare componenti e integrazione prima di riutilizzare codice |
| Shotcut | Montaggio video | Riferimento per timeline, formati e workflow; usa FFmpeg | Desktop, non è un editor Android pronto da integrare; controllare licenze di dipendenze/codec |
| Kdenlive | Montaggio video | Riferimento open source GPL-3.0 e architettura MLT | Non copiare UI/asset; porting Android non automatico |
| Polarr | Editing foto/video | Conferma che “Pollar” potrebbe voler dire Polarr; riferimento per filtri e maschere | Prodotto proprietario con funzioni premium e account/sync |
| Prime Video | Streaming dopo Freevee | Punto di migrazione dei contenuti Freevee | Nessuna licenza per includere contenuti Prime Video in SuperIA |

Altri candidati da ricercare nelle prossime verifiche: Collabora Online, Etherpad, AppFlowy, Logseq, GIMP, Krita, darktable, FFmpeg e ExoPlayer/Media3. Nessuno è automaticamente approvato: prima verificare licenze, piattaforme, dipendenze e costi di distribuzione.

## 6. Decisioni e verifiche ancora aperte

- Chiarire se “Pollar” significa Polarr.
- Per Freevee decidere se l'obiettivo è un player/catalogo personale oppure un servizio di streaming con contenuti licenziati. Non è lecito promettere una libreria di film e serie gratuiti senza accordi sui diritti.
- Audit completo delle licenze di ogni componente e delle relative dipendenze.
- Benchmark modelli MiniMax H3 e DeepSeek su hardware disponibile; nessun benchmark è stato eseguito in questo documento.
- Definire una roadmap per moduli Android scaricabili separatamente per limitare lo spazio occupato.
- Non dichiarare nessuna delle funzioni elencate come già implementata sulla sola base di questo piano.

## 7. Fonti pubbliche consultate

- MiniMax H3 official release: https://www.minimax.io/news/minimax-h3-open-source
- MiniMax H3 model card: https://huggingface.co/MiniMaxAI/MiniMax-H3
- DeepSeek V4 official announcement/docs: https://api-docs.deepseek.com/news/news260424/
- DeepSeek V3 repository: https://github.com/deepseek-ai/DeepSeek-V3
- Google Docs product features: https://www.about.google/docs/about/
- Perplexity Search: https://www.perplexity.ai/en-GB/hub/products/search
- Fotor AI photo editor: https://www.fotor.com/ai-photo-editor/
- CapCut product features: https://www.capcut.com/
- Playground AI updates: https://playgroundai.com/design/whats-new
- Anytype FAQ: https://anytype.io/faq/
- Polarr product: https://www.polarr.com/
- Freevee shutdown and migration: https://techcrunch.com/2025/07/02/amazon-is-shutting-down-its-freevee-app-in-august/
- ONLYOFFICE source/license overview: https://www.onlyoffice.com/open-source
- Shotcut: https://shotcut.org/
- Kdenlive: https://github.com/KDE/kdenlive

