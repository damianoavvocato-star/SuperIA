## Avanzamento tecnico — Universal File Compatibility F1/F2 (4 dicembre 2026)

- Creato `FileFormatRegistry.kt`: catalogo ampio di estensioni, riconoscimento di firme binarie comuni (PDF, immagini, ZIP, archivi, audio/video) e avviso quando l'estensione contrasta con la firma. Il catalogo non equivale a parser disponibili.
- Integrato il fingerprint nell'importazione documenti: i file con firma incompatibile o contenuto non riconosciuto vengono rifiutati prima dell'estrazione; l'originale resta intatto.
- Estesa l'estrazione testuale locale a Markdown, HTML/XML, JSON/JSONL, YAML, TOML, INI/config, log, sottotitoli, TSV e numerosi formati sorgente/configurazione, oltre a PDF/DOCX/TXT/CSV già presenti. L'archivio cifrato per workspace accetta la stessa allowlist.
- Aggiunti test unitari per fingerprint PDF, mismatch estensione/contenuto, ZIP Office, binari sconosciuti, testo UTF-8 e registrazione dei formati testuali.
- Commit principali: registry `f7393de973d0dcbfe0fa6d01cc98fd59b99937d6`; estrazione testuale `330fbfca53c0b1fc9ce6f56facc92ca698d856d5`; registry nel repository `87d4d6cf29754a87fb94115bb0b8feeb82eb4096`; test formati `9dd947fe082e7aa7ecd5e9a04caa873d1cd21325`; correzioni estensione senza suffisso `b6288290f236c843ebf7519ae5acb8ddd76d9ee4` e test finale `29fddb72de62aa225d0cfae4efb6bfc2c84a5892`.
- CI: Android tests run `47419702684` sul commit `29fddb72` **pending**; Backend tests run `47419702541` sullo stesso commit **failure** (97 test falliti su 337 per errore preesistente/esterno a questa modifica: `get_logger() takes 1 positional argument but 3 positional arguments`). Android fast checks run `47419617393` sul commit precedente `539d0a4` **failure**: il log mostrava un escape non valido nella gestione del separatore di percorso. Corretto prima del commit `b6288290` semplificando il parsing del display name; la correzione è inclusa nel commit `29fddb72` in attesa dei test Android. Non dichiarare F1/F2 completate finché la nuova CI non risulta verde.
- Limite attuale: i formati binari catalogati (immagini, audio/video, archivi, Office non-DOCX, CAD/3D ecc.) non sono ancora tutti leggibili dall'estrattore. Sono riconosciuti come famiglie da gestire, non supporto operativo. Prossime microfasi: migliorare rilevamento MIME/magic bytes, ampliare Office Open XML, poi OpenDocument/PDF avanzati e pipeline multimediali.
- Nessun APK creato; nessun provider esterno o servizio a pagamento attivato.

## Nuova specifica — compatibilità universale dei file (4 dicembre 2026)

- Aggiunta `docs/UNIVERSAL_FILE_COMPATIBILITY_SPEC_2026-12-04.md` (commit `092409516ad8fe9a1604a60a38cf4b6d2625e3d3`): matrice estesa per immagini/RAW, documenti/ebook, Office, testo/codice, audio/video/sottotitoli, archivi, email, database, dataset, GIS, CAD e 3D.
- Aggiornata la roadmap multimodale (commit `ee560a6cef006855e98652efc7b04bf9e5e4b9bd`) con requisiti di sicurezza, riconoscimento del formato reale, conversioni in copia e priorità F0–F10.
- Stato effettivo iniziale: estrattore documenti PDF/DOCX/TXT/CSV; Media Workspace importa già immagini/video/audio in forma cifrata, ma ciò non equivale ancora a preview o analisi AI. Gli altri formati elencati sono obiettivi, non capacità già disponibili.
- Prossimo lavoro tecnico: F1, fingerprinting MIME/magic bytes e diagnostica; quindi F2, estrazione sicura di Markdown, HTML, XML, JSON, YAML, log, codice, sottotitoli e TSV con test automatici.
- Nessun APK creato. Nessuna nuova dipendenza o provider esterno attivato. Le microfasi saranno implementate e verificate singolarmente.

## Aggiornamento — Microfase 69, verifica CI e piano di persistenza multimediale (4 dicembre 2026)

- Verifica del commit test `d3242dbfdc3e8ca4be9815351e665810fb96d333`: Android fast checks `47348348201` **success**; Backend tests `47348348102` **success**; SuperIA Android tests `47348348129` ancora **in_progress** al momento del controllo.
- Ispezionati `ChatWorkspaceStore`, `ChatHistoryStore`, `ChatWorkspaceDeletion` e `LocalDocumentRepository`: l'app usa già archivi cifrati per workspace e cancellazione fail-closed con preflight; l'indice viene rimosso solo dopo la pulizia dei dati.
- La persistenza multimediale dovrà seguire lo stesso isolamento UUID e lo stesso principio fail-closed. Gli URI originali selezionati dall'utente non saranno cancellati; la rimozione riguarderà soltanto copie app-private verificate e associate al workspace.
- Ricerca ufficiale Android: Photo Picker supporta selezione singola/multipla di immagini e video senza permessi ampi; Media3 Transformer supporta trimming, crop, rotazione, effetti ed export. Riferimenti: https://developer.android.com/training/data-storage/shared/photo-picker e https://developer.android.com/media/implement/editing-app.
- Nessun APK creato e nessun provider cloud multimediale attivato. M69 resta in lavorazione fino al completamento della persistenza, integrazione nella cancellazione e test Android verdi.

## Avanzamento — Microfasi 68–69 (4 dicembre 2026)

- M68: audit e roadmap multimodale documentati in `docs/MULTIMODAL_CAPABILITY_AUDIT_AND_ROADMAP_2026-12-04.md`; commit documento `acad524344789fd660e06d6a7f1dc3434166761f`. Audit conferma che Renderforest è solo un hub di link e che CameraX/Media3 non sono ancora integrati.
- M69 avviata: aggiunto `MediaAsset.kt`, modello tipizzato per asset immagini/video/audio con ID, workspace proprietario, content URI, MIME, dimensione, origine, stato e timestamp; commit `bee44d1ad454b2ebaf26ab7acb7c0bdbcad1f315`.
- Aggiunti test unitari per classificazione MIME, proprietà workspace/origine e rifiuto di URI filesystem, MIME non valido e dimensioni negative; commit `d3242dbfdc3e8ca4be9815351e665810fb96d333`.
- CI sul commit test `d3242db`: Android fast checks `47348348201`, SuperIA Android tests `47348348129`, Backend tests `47348348102` risultano **queued** al momento di questo aggiornamento. Non dichiarare la microfase superata prima dei risultati.
- Nessun APK creato; nessun provider AI multimediale attivato. Prossimo: verificare CI e implementare persistenza/cancellazione asset legata al workspace.

## Avvio — Microfase 68, audit multimodale e roadmap (4 dicembre 2026)

- Verificato il repository `main` al commit base `158932d1fd29e1e81f051fcd072b3323127451a9`.
- Audit Android: manifest con sola permission INTERNET; nessuna dipendenza CameraX/Media3; cartella multimedia contiene solo `RenderforestPanel.kt`, che apre il servizio esterno e dichiara di non avere API diretta.
- Confermati chat Compose e importazione/estrazione documenti già presenti; non confondere queste capacità con generazione multimediale.
- Creato `docs/MULTIMODAL_CAPABILITY_AUDIT_AND_ROADMAP_2026-12-04.md` (commit `acad524344789fd660e06d6a7f1dc3434166761f`) con catalogo funzioni, architettura Media Workspace, vincoli free-only e sequenza M68–M85.
- Prima scelta tecnica: Photo Picker per importazione senza permessi ampi; CameraX per foto/video; Media3 per editing locale; provider cloud separati per ogni capability e verificati su termini/quote.
- Ricerca ufficiale: CameraX documenta Preview, ImageCapture e VideoCapture; la pagina prezzi Gemini mostra capacità multimodali ma i modelli e le quote gratuite variano, e il free tier può usare i contenuti per migliorare i prodotti; Workers AI pubblica limiti specifici per task/modello. Nessun provider generazione video è ancora approvato.
- Stato: specifica M68 avviata; nessun codice app modificato, nessun provider multimediale attivato, nessun APK generato. Prossimo passo M69: Media Workspace e proprietà/cancellazione degli asset.

# Registro operativo delle fasi — SuperIA

Aggiornato: 4 dicembre 2026



## Aggiornamento — Microfase 63, priorità dei turni recenti sotto pressione del contesto (3 dicembre 2026)

- Audit di `ChatPromptBuilder.buildMessages`: ruoli user/assistant distinti, nuova richiesta mantenuta in coda, budget cronologia assegnato dai turni più recenti e ordine cronologico preservato.
- Aggiunto `buildMessagesPrioritizesNewestCompleteTurnsWhenContextBudgetIsTight`, che verifica la conservazione dei turni user/assistant recenti quando il nuovo prompt occupa gran parte del budget.
- Commit test: `2a5488b809c4fb22edac323ddeb7cb1823c0c5ef`.
- Workflow del commit test: Android fast checks `47194790968`, Backend tests `47194790977`, SuperIA Android tests `47194791062`; al momento dell'aggiornamento risultano in coda.
- Microfase 62 confermata completa: Android fast checks `47194307434`, Backend tests `47194307428`, SuperIA Android tests `47194307392`: tutti success.
- Nessuna modifica UI, nessun provider aggiunto, nessun APK generato.
- Resta aperto il test live su telefono di due messaggi consecutivi nella stessa chat, con verifica che il secondo turno ricordi il primo.
- Report: [MICROFASE_63_RECENT_TURNS_CONTEXT_PRIORITY_2026-12-03.md](MICROFASE_63_RECENT_TURNS_CONTEXT_PRIORITY_2026-12-03.md).

## Aggiornamento — Microfase 62, confine di completamento SSE AI Horde (3 dicembre 2026)

- Aggiunto il test Android `anonymousHordeSseStopsAtDoneAndIgnoresTrailingProviderData`: dopo il marker SSE `[DONE]` il parser deve terminare e ignorare eventuali eventi successivi.
- Commit test: `fbe43921034c43e009636129c54e162566fcb9b8`.
- Il parser già interrompeva correttamente il ciclo su `[DONE]`; la microfase aggiunge una regressione automatizzata per proteggere questo comportamento.
- Il workflow Android fast checks associato al commit è in esecuzione; non dichiarare superato finché GitHub Actions non restituisce `success`.
- Nessuna modifica UI, nessun provider aggiunto, nessun APK generato.
- Resta aperto il test live su telefono di due messaggi consecutivi nella stessa chat, con verifica che il secondo turno ricordi il primo.
- Report: [MICROFASE_62_SSE_DONE_BOUNDARY_2026-12-03.md](MICROFASE_62_SSE_DONE_BOUNDARY_2026-12-03.md).
Ambito: esclusivamente il repository SuperIA. Questo registro separa codice presente, test CI, collaudo reale e rilascio.


## Aggiornamento — 3 dicembre 2026: CI senza APK e audit provider

- Commit workflow Android: `80f0e59414204e7fa96eb78dc764126d550820d2`.
- Run Android tests `47122003186`: **success**. Superati `testDebugUnitTest` e `compileDebugAndroidTestKotlin`; nessun task assemble, nessun APK e nessun artifact.
- Run Backend tests `47122003220`: **success**. La suite backend è terminata senza errori.
- La micro-fase 06 resta completata e la baseline CI Android è aggiornata; la micro-fase 07 resta completata con nuova conferma CI. Questi esiti non sono test con provider di produzione né collaudo sul telefono.
- Audit documentale provider aggiornato consultando le pagine ufficiali disponibili: Cloudflare Workers AI dichiara una quota gratuita di 10.000 Neurons al giorno e che, superata la quota, le operazioni falliscono; alcuni modelli richiedono comunque un piano o crediti pagati e vanno esclusi. La configurazione SuperIA resta limitata al modello esplicitamente allowlistato e con hard-stop.
- Google Gemini API Free dichiara che i contenuti possono essere usati per migliorare i prodotti; questo è compatibile con la preferenza espressa dall'utente, ma non autorizza mai un upgrade o billing automatico.
- Cohere dichiara che le chiavi Trial gratuite non sono consentite per uso production/commerciale: non considerarle provider di produzione per SuperIA.
- I confronti indipendenti individuano altre API con quote gratuite, ma non sono sufficienti da soli a dichiarare un provider approvato. Restano necessari verifica dei termini ufficiali, assenza di metodo di pagamento, hard-stop e test con credenziale reale.
- Stato invariato: nessun provider di produzione configurato, nessun backend pubblico pronto, micro-fase 36 bloccata. Nessun APK generato.

## Aggiornamento — 3 dicembre 2026: firma stabile e blocco APK ripristinato

- L'utente ha installato sul Realme C75 la build di riferimento del run GitHub Actions `47058263341`, dopo aver disinstallato la precedente build firmata con una chiave diversa.
- Il log del run conferma che il keystore stabile è stato decodificato dal secret `SUPERIA_KEYSTORE_BASE64`; il workflow ha passato a Gradle le variabili dei segreti di firma. Nessun valore segreto è stato esposto.
- Artifact storico di riferimento: `SuperIA-debug-apk`, ID `15695694118`. Questa build serve soltanto come baseline installata per il futuro controllo di aggiornamento; non certifica ancora in modo indipendente il fingerprint del certificato.
- Corretto il workflow Android: dal commit `80f0e59414204e7fa96eb78dc764126d550820d2` esegue soltanto `testDebugUnitTest` e `compileDebugAndroidTestKotlin`. Sono stati rimossi assemblaggio APK, firma temporanea, preparazione keystore nel job CI e caricamento artifact.
- Nessun nuovo APK deve essere generato finché tutti i gate della chat online non sono superati. Il keystore stabile, alias, password e `applicationId` devono restare invariati per la futura build definitiva.
- Criterio del prossimo rilascio: verificare che la build definitiva abbia `versionCode` maggiore e lo stesso certificato della baseline, quindi installarla sopra l'app esistente senza disinstallarla. La compatibilità della firma non è ancora stata verificata confrontando i fingerprint.

## Verifica emulatore Android — 26 novembre 2026
- Run `45796356330` sul commit `2dea1b02`: test unitari Android superati e APK debug temporanei compilati; test strumentali non avviati.
- Diagnosi dai log: il workflow forzava TCG/software emulation tramite `ANDROID_I_WANT_MY_TCG=yes`; l'emulatore ha impiegato circa 479 secondi per il boot e il servizio `settings` ha restituito `Broken pipe`, causando exit code 224 prima dell'esecuzione dello script di test.
- Correzione workflow: rimosso il forcing TCG e impostata accelerazione automatica (`-accel auto`) con opzioni headless/no-snapshot/SwiftShader. La correzione deve essere convalidata da una nuova esecuzione CI; non equivale a test strumentali superati.

## Seconda diagnosi emulatore Android — 26 novembre 2026
- Run `45800116557` sul commit `dd6fa40b`: test unitari Android superati, backend superato, build APK debug temporanea superata; test strumentali non avviati.
- Log: l'action `reactivecircus/android-emulator-runner` disabilita l'accelerazione hardware e aggiunge `-accel off`; l'emulatore termina con `Software CPU emulation (-accel off) is not supported` perché il runner non espone accelerazione hardware.
- Correzione successiva: abilita esplicitamente TCG tramite `ANDROID_I_WANT_MY_TCG=yes` e aumenta il boot timeout a 1200 secondi. Il precedente tentativo TCG ha raggiunto `sys.boot_completed=1` dopo circa 479 secondi ma ha poi avuto `Broken pipe` sul servizio Settings; questa soluzione resta sperimentale e deve essere verificata.

## Regole inderogabili
- SuperIA deve restare gratuita: niente pagamenti, carte, ricariche, acquisti, overage fatturabili o fallback a pagamento.
- I crediti gratuiti dei provider sono ammessi anche se espressi in valuta o token; quando terminano si passa a un provider gratuito approvato oppure si interrompe il servizio senza addebiti.
- Non creare account multipli né ruotare chiavi per aggirare i termini dei fornitori.
- Le chiavi dei provider restano esclusivamente sul backend.
- Inferenza AI esclusivamente online. Gemma/LiteRT-LM e il runtime locale sono stati rimossi dal progetto Android.
- Cronologia e memoria di progetto restano cifrate localmente; al backend si invia soltanto il contesto necessario.
- SuperIA resta indipendente da Editore Foto e Video IA e Imperium_Italia.
- Nota storica: il 24 novembre 2026 era stata autorizzata un'eccezione limitata per APK debug temporanei in CI; tale eccezione è stata revocata il 30 novembre e non è più valida.

## Stato generale verificato
- Repository: https://github.com/damianoavvocato-star/SuperIA, branch predefinito main.
- Android: client HTTPS, chat, pairing individuale, token cifrato tramite Android Keystore, cronologia cifrata, memoria di progetto, ricostruzione del contesto e funzioni documentali presenti nel codice.
- Backend: prototipo FastAPI, autenticazione per dispositivo, pairing, revoca, endpoint chat e stato provider; non è pubblicato in produzione.
- Provider: router free-only presente, provider disabilitati per default; nessun provider di produzione è stato attivato o verificato su account reale.
- Hosting e database: nessun servizio di produzione creato o collegato; i candidati gratuiti restano da verificare prima della registrazione.
- CI Android: workflow ordinario limitato ai test JVM rapidi; la suite strumentale su emulatore è disattivata; non avviare build APK né test che li impacchettano prima del completamento della chat online.
- Non dichiarare un esito CI successivo a tale modifica senza una run verificata. Nessun APK va prodotto durante il completamento della chat online.

## Stato delle 16 fasi

| Fase | Ambito | Stato attuale | Lavoro residuo / criterio di chiusura |
|---|---|---|---|
| 0 | Inventario e progettazione | Documentazione presente, audit incompleto | Verificare individualmente le 182 IA: termini, licenze, prezzi, disponibilità, API e alternative; il catalogo non equivale a integrazione. |
| 1 | Fondamenta Android e connessioni | Parziale | Completare configurazione, pairing/connessione reali, gestione dispositivi e test su hardware. Il pairing backend richiede rate limiting IP effettivo sul gateway/WAF. |
| 2 | Motore AI e chat | Parziale, online-only | Completare e collaudare conversazione multi-turno, streaming, errori, retry, failover, quota esaurita, continuità del contesto e ripresa dopo riavvio. |
| 3 | Documenti e conoscenza | Primo incremento presente | Test pratici PDF/DOCX/TXT/CSV, OCR, archivio cifrato, recupero, citazioni e limiti; migliorare retrieval dove necessario. |
| 4 | Ricerca, navigazione e traduzione | Ricerca web/scientifica parzialmente integrata in backend e Android | Verificare su backend pubblicato; completare traduzione e inserimento controllato delle fonti nel contesto chat, con citazioni e attribution. Tavily/Jina restano disabilitati finché non approvati. |
| 5 | Immagini e grafica | Non implementata | Pipeline generazione/modifica, OCR immagini e verifica licenze/costi. |
| 6 | Video | Non implementata | Import, montaggio, sottotitoli, trascrizione, traduzione e rendering. |
| 7 | Audio, voce e musica | Non implementata | STT/TTS, pulizia, doppiaggio e gestione dei diritti/consensi. |
| 8 | Programmazione e GitHub | Non integrata come funzione prodotto | Agente coding controllato, diff, branch, commit, issue/PR e test con approvazioni. |
| 9 | Produttività e dati | Non implementata | Documenti, fogli, presentazioni, CSV, formule, grafici e database. |
| 10 | Agenti e automazioni | Non implementata | Workflow multi-step, pianificazione, ripresa, audit e conferme per azioni sensibili. |
| 11 | Aree professionali | Non implementata | Moduli specialistici con fonti, limiti e verifiche specifiche. |
| 12 | Ecosistema modelli/componenti | Registry documentale | Gestione operativa di componenti, versioni, dipendenze, licenze e compatibilità. |
| 13 | App unica e interfacce | UI Android di base | Completare interfaccia unificata, conversazione persistente, progetti, accessibilità e gestione dispositivi. |
| 14 | Privacy e sicurezza | Protezioni parziali | Threat model, calibrazione rate limit chat, protezione edge/IP per pairing, retention, export/cancellazione, isolamento, minimizzazione log e test di sicurezza. |
| 15 | Collaudo e distribuzione | Non chiusa; APK bloccato | Test unitari/integrati, prove su telefoni reali, sicurezza, prestazioni e verifica online end-to-end. Solo dopo autorizzare l'unica build APK definitiva. |

## Chat online: checklist obbligatoria prima dell'APK
1. Backend HTTPS pubblicato su hosting gratuito verificato, senza carta, pagamenti o overage.
2. Database persistente configurato e verificato; niente stato di produzione su filesystem temporanei come /tmp.
3. Rate limiting IP reale sul gateway/WAF prima di abilitare il pairing pubblico.
4. Pairing individuale, token cifrato sul dispositivo, hash lato server, scadenza e revoca testati.
5. Almeno un provider AI gratuito verificato su account reale; chiavi solo server-side.
6. Rotazione tra provider gratuiti con cooldown, hard-stop e nessun fallback a pagamento.
7. Streaming della risposta, timeout, errori HTTP, retry e ripresa delle richieste interrotte verificati.
8. Conversazione multi-turno con cronologia, memoria e documenti; contesto pertinente senza inviare tutta la cronologia.
9. Quota esaurita, provider indisponibile, rete assente, riavvio backend e database testati.
10. Privacy: minimizzazione dati/log, retention, revoca dispositivo, export/cancellazione e segreti verificati.
11. Test end-to-end completati su backend e dispositivi Android reali.
12. Documentazione aggiornata e tutti i gate superati.

Finché anche un solo punto obbligatorio resta aperto, non generare né distribuire l'APK definitivo. Non sono consentiti APK debug, release o distribuzione prima del completamento della chat online.

## Sicurezza del backend
- SUPERIA_PAIRING_EDGE_RATE_LIMIT_CONFIRMED=true è soltanto un gate di configurazione: non implementa il rate limiting. Non abilitarlo in produzione finché la protezione effettiva non è configurata e provata sul gateway/WAF.
- /health verifica la disponibilità del processo, non quella dei provider o la piena operatività.
- Il backend non deve esporre chiavi, token o dettagli sensibili di configurazione.
- PostgreSQL persistente è necessario per lo stato condiviso di produzione; SQLite su /tmp è ammesso soltanto per test/sviluppo.
- Non attivare provider o servizi hosting finché gratuità, assenza di carta, assenza di billing automatico e hard-stop non sono verificati.

## Criteri di aggiornamento
- Registrare commit, run CI, test report e dispositivo per ogni verifica.
- Distinguere sempre codice presente, test CI superato, test reale superato e funzione pronta.
- Non attribuire percentuali globali arbitrarie alle fasi.
- Non dichiarare un servizio online operativo finché non è pubblicato e testato.
- Non generare APK release né distribuire build. Non sono consentiti APK debug, release o distribuzione prima del completamento della chat online.

## Aggiornamento 21 novembre 2026 — streaming chat
- Backend: endpoint SSE autenticato `/api/v1/chat/stream` aggiunto.
- Router: parsing dei delta OpenAI-compatible; failover limitato alla fase precedente al primo token; niente cambio silenzioso dopo output parziale.
- Android: client SSE e aggiornamento progressivo della risposta nella chat unica; salvataggio del testo parziale in caso di errore.
- Test: aggiunti test backend e Android. Esito CI ancora non verificato; test end-to-end con provider reale, cancellazione di rete e ripresa completa restano aperti.
- Questa funzione è quindi **implementata a livello iniziale, non ancora validata**. Non sblocca la generazione dell'APK.

- Ulteriore protezione Android: la cancellazione della coroutine chiude la connessione HTTP sottostante; aggiunto test backend che impedisce il failover dopo l'emissione di un frammento.

- Il comando di ripresa conserva nella cronologia il testo parziale già mostrato, ma lo esclude dal contesto della nuova generazione per evitare che venga ripetuto come risposta completa.


- Persistenza durante lo streaming: Android salva snapshot cifrati della conversazione a intervalli limitati (circa 900 ms), con scritture serializzate e controllo versione per impedire che uno snapshot più vecchio sovrascriva uno più recente. Al termine viene forzato un salvataggio completo; in caso di errore/cancellazione resta attivo il salvataggio di recupero già esistente.
- Limite noto: il server non dispone ancora di un registro persistente di idempotenza per richiesta. Un retry dopo perdita della connessione può quindi avviare una nuova generazione, non riprendere quella precedente. Non dichiarare garantita l'esecuzione exactly-once finché request ID, stato e risposta non sono registrati atomicamente nel database persistente condiviso.


## Aggiornamento — identificativi e deduplicazione richieste chat
- Ogni nuovo messaggio Android riceve un UUID stabile, conservato insieme al messaggio nell'archivio cifrato. Il retry riutilizza lo stesso UUID; se recupera una vecchia richiesta senza ID, assegna e salva l'ID prima di inviare.
- Il backend associa ogni richiesta all'ID dispositivo autenticato e salva hash del payload, stato e risposta completata nel database condiviso configurato. La stessa coppia dispositivo/ID con payload differente viene rifiutata (HTTP 409); una richiesta già in elaborazione viene rifiutata (HTTP 409); una richiesta completata viene riprodotta dal registro senza invocare nuovamente il provider.
- Gli errori prima del completamento rendono la richiesta riprovabile; i record in elaborazione hanno una lease di 2 minuti e il recupero della lease usa un aggiornamento condizionale atomico.
- Test backend aggiunti per replay senza seconda chiamata al provider, conflitto di payload e isolamento tra dispositivi. Esito CI non ancora verificato.
- Limite distribuito: questa protezione evita la duplicazione dopo che la risposta completata è stata registrata e blocca i duplicati durante l'elaborazione. Non può garantire exactly-once nel caso estremo in cui il provider abbia già generato la risposta ma il processo server si interrompa prima di registrarla nel database. La ripresa dello stream non riparte dal token interrotto: ritenta la richiesta con lo stesso ID.
- Il registro usa lo stesso database configurato per l'autenticazione. Per produzione deve essere PostgreSQL persistente e condiviso tra tutte le istanze; SQLite locale resta soltanto per sviluppo/test.

- Privacy del registro richieste: le risposte salvate per il replay sono cifrate lato applicazione con AES-256-GCM. Il backend richiede il segreto stabile `SUPERIA_CHAT_IDEMPOTENCY_KEY`; deve essere generato casualmente, custodito solo nel secret manager del backend e condiviso tra le istanze. Non inserirlo nell'app Android, nel repository o nei log. Se manca, l'endpoint con request ID fallisce chiuso con HTTP 503. La rotazione della chiave richiede una procedura di ricifratura dei record esistenti, altrimenti il replay dei record precedenti non sarà decifrabile.

- È stato aggiunto anche un test d'integrazione PostgreSQL che verifica claim, rifiuto del duplicato in elaborazione, completamento e replay della risposta decifrata; il workflow backend dispone già di un servizio PostgreSQL effimero. Il risultato della nuova run CI non è ancora verificabile da qui.


### Aggiornamento — fencing delle richieste chat
- Ogni claim nuovo, recupero di lease scaduta o retry di richiesta fallita assegna un token di proprietà distinto.
- Le operazioni di rinnovo, completamento e fallimento richiedono il token corrente; un worker precedente non può modificare lo stato dopo che un altro worker ha recuperato la richiesta.
- Migrazione compatibile del registro esistente: aggiunta della colonna lease_token sia per SQLite sia per PostgreSQL, senza cancellare risposte cifrate.
- Corretto il primo inserimento: se l'INSERT crea il record, claim_chat_request restituisce immediatamente claimed. Il duplicato simultaneo resta processing.
- Test aggiunti per proprietario precedente, token nuovo, completamento protetto e migrazione di un database SQLite preesistente.
- Stato: codice e test aggiunti al repository; esecuzione CI e verifica PostgreSQL reale ancora non confermate. Non dichiarare la funzione validata end-to-end.


### Verifica CI — 23 novembre 2026
- GitHub Actions Backend tests, run **577**, commit `036a2be916c7828be6c492d43b6b37fcc1dcacd3`: **success**.
- Esito: **60 test superati**, 1 warning, nessun test fallito.
- La run comprende il test PostgreSQL del registro richieste e i test backend di streaming, deduplicazione, recupero lease e fencing token.
- Il precedente run 576 aveva 59 test superati e un test router fallito per newline letterali errati nel fixture SSE; fixture corretto e run 577 superata.
- Questa è una verifica CI backend, non un collaudo end-to-end con provider reale o dispositivo Android. Il blocco APK resta attivo.

### Verifica Android — ripresa dopo chiusura/riapertura
- Aggiunti due test strumentali per l'archivio cifrato: il primo ricrea ChatHistoryStore e verifica che una richiesta pendente conservi lo stesso requestId; il secondo verifica la compatibilità con una vecchia richiesta pendente senza requestId e la sua successiva migrazione.
- Commit test: `978c82fe5b4f9f252abc462bd2925e4f5a7d162e`.
- Stato: test aggiunti, **non eseguiti**. Il workflow corrente esegue test unitari Android e non avvia test strumentali sul dispositivo/emulatore. Serve un successivo collaudo Android dedicato, senza produrre o distribuire APK intermedi.
- La ripresa manuale resta necessaria dopo la riapertura; l'app non riparte automaticamente a generare per evitare invii inattesi e duplicazioni.
- Nessun APK generato.

### Miglioramento ripresa rete e diagnostica errori HTTP — 23 novembre 2026
- Il client Android valida localmente che il requestId dello streaming sia un UUID prima di aprire la connessione, evitando richieste che il backend rifiuterebbe.
- Aggiunta diagnostica specifica per HTTP 401 (riassociazione), 409 (richiesta già in elaborazione/conflitto), 429 (attendere il limite) e 5xx/503 (indisponibilità temporanea e provider gratuiti non pronti).
- L'interfaccia mantiene la richiesta pendente e il testo parziale in cronologia cifrata in caso di errore; il recupero continua a usare lo stesso requestId.
- Aggiunto test unitario per rifiutare un requestId malformato prima di aprire la rete.
- Commit codice: `d59a7f462766c71b2899e2e9da2af6378128fdda`; commit test: `8ca78906102ae74b4612d1d7e1cc5ea51a789ff1`.
- Stato: modifiche e test aggiunti; CI Android non verificata per questi commit. Non è stato eseguito un test end-to-end con rete intermittente e provider reale.
- Nessun APK generato o distribuito.


## Aggiornamento 23 novembre 2026 — heartbeat SSE
- Backend: lo stream chat invia commenti SSE `: keep-alive` ogni 15 secondi mentre il provider non produce nuovi eventi; i commenti non diventano delta e non modificano la risposta visualizzata.
- Durante l'attesa viene rinnovata anche la lease della richiesta idempotente, evitando che una generazione lenta venga recuperata da un secondo worker solo perché non ha ancora prodotto token.
- La lettura asincrona del provider resta pendente tra gli heartbeat; alla chiusura/cancellazione dello stream il task pendente viene cancellato e l'iteratore viene chiuso.
- Aggiunto test backend con provider simulato lento: verifica heartbeat, delta finale, evento done e singola invocazione del provider.
- Esito CI da verificare; il test non è dichiarato superato finché GitHub Actions non termina con successo.
- Nessun APK generato. Hosting, provider reale, PostgreSQL di produzione e collaudo su telefono restano non configurati/non verificati.

### Fase 1 — hardening test client Android (23 novembre 2026)
- Estesa la suite OnlineAssistantClientTest con verifiche pre-rete per lo streaming: rifiuto di endpoint HTTPS contenenti query string, credenziali nell'URL o frammenti, e rifiuto di prompt vuoti.
- Commit test: 045a619b092d93b4da8f132ae3f6479b0f45cc96.
- La modifica al percorso android/** attiva il workflow Android unit tests su push a main; l'esito deve essere controllato prima di considerare verificata la suite.
- La Fase 1 resta aperta: pairing e connessione su backend HTTPS pubblicato, rate limiting effettivo sul gateway/WAF e prova su dispositivo fisico non sono ancora eseguibili perché l'infrastruttura di produzione non è stata configurata. Nessun APK creato.


## Piano dettagliato in 50 micro-fasi — 23 novembre 2026

Il lavoro operativo viene ora suddiviso in 50 micro-fasi numerate, ognuna con criterio di accettazione, stato iniziale e dipendenze. Consultare [docs/MASTER_MICRO_PHASE_PLAN.md](MASTER_MICRO_PHASE_PLAN.md). Le 16 fasi macro restano la mappa generale; le 50 micro-fasi sono l'unità di esecuzione e verifica. Si procede una micro-fase alla volta. Il gate chat online è la micro-fase 36; il blocco APK resta attivo fino al suo superamento e alla verifica completa dei requisiti.

Audit repository del 23 novembre 2026: è presente soltanto il branch `main`; la ricerca pull request non ha restituito PR nel repository. Non sono stati creati rami aggiuntivi.


## Micro-fase 01 completata — 23 novembre 2026

Inventario verificato: 182 record numerati da 1 a 182. La policy online-only è stata applicata all'audit strutturato; 16 riferimenti a inferenza LLM locale sono stati sostituiti e i documenti/matrice storici sono stati marcati come superati dove in conflitto. Il registro componenti marca Ollama e llama.cpp come non integrabili per inferenza. Questo completamento è documentale e strutturale: non certifica termini, prezzi, quote, licenze, provider o hardware dei servizi nominati. L'audit dei provider effettivamente candidati resta nella micro-fase 19.

Commit di riferimento: audit `c3815b8`, matrice `585a2c9`, analisi `08cdd38`, registro `cea44df`.


## Micro-fase 02 completata — 23 novembre 2026

Consolidata la policy online-only: le proposte local-first/local LLM presenti in ROADMAP, decisioni Fase 0 e architettura Android sono marcate come storiche; il registro modelli locali è disattivato come fonte di candidati per l'inferenza corrente. Nessun modello locale deve essere scaricato o integrato. Le elaborazioni non-LLM locali restano valutabili. Verifica documentale, non runtime.


## Micro-fase 03 completata — 23 novembre 2026

Audit statico repository/branch/cronologia/workflow/documenti registrato in [REPOSITORY_AUDIT_2026-11-23.md](REPOSITORY_AUDIT_2026-11-23.md). Branch unico `main`, zero PR. README allineati a SSE; documentazione legacy su token condiviso e prototipo web marcata storica; registry Android online-only. I residui legacy web/Ollama e route non-streaming sono documentati ma non cancellati senza micro-fase specifica e test. Backend CI run 605 SUCCESS sul commit precedente a questo audit; non è CI Android né E2E.


## Allineamento al piano 50 micro-fasi — 23 novembre 2026
Il presente tracker contiene anche una vista macro storica delle 16 fasi. Per la sequenza operativa corrente e lo stato delle singole unità fa fede [MASTER_MICRO_PHASE_PLAN.md](MASTER_MICRO_PHASE_PLAN.md). Stato micro-fasi: 01 Completata; 02 Completata; 03 Completata; 04 Completata; 05–50 secondo gli stati registrati nel piano. La dicitura nelle sezioni macro che riporta streaming o client come mancanti va letta come fotografia storica: il client Android usa POST /api/v1/chat/stream e il backend ha il primo percorso SSE, ma la verifica E2E con provider reale resta aperta.

Ultima evidenza CI backend registrata nell'audit del 23 novembre: run 605 SUCCESS sul commit d168e0b2660fedf6a4fd5a3b3c6923e2fcdcee72. Questo esito riguarda la suite backend PostgreSQL e non dimostra un deploy pubblico, un provider reale o un test Android. Nessun APK è stato generato.


### Esito micro-fase 04 — 23 novembre 2026
- README, ROADMAP, PHASE0_DECISIONS e PHASE_TRACKER aggiornati con la prevalenza del piano da 50 micro-fasi e lo stato reale della chat online.
- Le decisioni obsolete del verbale Fase 0 sono esplicitamente archiviate come storiche; la guida backend con token condiviso resta non operativa.
- I README Android e principale sono stati ricontrollati: pairing individuale, SSE, cifratura, limiti di rilascio e blocco APK sono coerenti.
- Verifica: riletti i file aggiornati da GitHub; nessun test runtime necessario per modifiche solo documentali.
- Limite: la coerenza documentale non certifica hosting, provider o chat E2E.


## Gruppo 01–07 — avanzamento autonomo (23 novembre 2026)

### Micro-fase 05 — Completata
Audit statico del client Android: [ANDROID_CLIENT_AUDIT_2026-11-23.md](ANDROID_CLIENT_AUDIT_2026-11-23.md). Verificati HTTPS, pairing, token cifrato, SSE, request ID, cancellazione, storage cifrato, memoria e limiti prompt. Resta rilevato il metodo legacy non-streaming `send()`, da rimuovere solo dopo ricerca riferimenti e test mirati. Nessun APK.

### Micro-fase 06 — Completata
GitHub Actions Android unit tests, run 222 (ID `45091390966`), commit `739f585b168b24bc817ab0cbcc49babc799ad392`: SUCCESS. Log: `gradle --no-daemon testDebugUnitTest`, task `:app:testDebugUnitTest`, BUILD SUCCESSFUL in 28s. Job esegue checkout, JDK 17, Gradle e test unitari; nessun task assemble/sign/upload APK. Evidenza CI del commit indicato; non è un test su dispositivo fisico.

### Micro-fase 07 — Completata
GitHub Actions Backend tests, run 577 (ID `45089445756`), commit `036a2be916c7828be6c492d43b6b37fcc1dcacd3`: job PostgreSQL SUCCESS; log pytest **60 passed, 1 warning in 1.31s**. Tutti gli step del job hanno conclusione success. Questa è baseline backend automatica, non test E2E con provider reale.

- Micro-fase 06 chiusa con evidenza run Android 222, job SUCCESS, comando unit-test only; nessun APK prodotto.


## Micro-fase 08 — Completata (23 novembre 2026)
Aggiunta validazione fail-closed della configurazione provider in `services/api/app/providers/free_router.py`; test per modalità globale, attestazioni, credenziali parziali, allowlist, OpenRouter e Cloudflare. Rapporto: [BACKEND_CONFIG_VALIDATION_2026-11-23.md](BACKEND_CONFIG_VALIDATION_2026-11-23.md). GitHub Actions Backend tests run 634, commit `a526d3fb69af368a16fe9a3120b7000eed6822e7`: **SUCCESS, 68 passed, 1 warning** con PostgreSQL. Le condizioni contrattuali/account reali non sono certificate dal codice e restano da verificare nella fase provider 19. Nessun APK.


## Micro-fase 09 — Completata (23 novembre 2026)
Verificati token casuali per dispositivo, hash SHA-256 lato server, UUID, TTL 90 giorni, scadenza, revoca selettiva e isolamento tra dispositivi. Test aggiunti e CI backend run 638 SUCCESS: **70 passed, 1 warning** con PostgreSQL. Rapporto: [DEVICE_AUTH_VALIDATION_2026-11-23.md](DEVICE_AUTH_VALIDATION_2026-11-23.md).

## Micro-fase 10 — In corso (23 novembre 2026)
Aggiunti test pairing per segreto server mancante, input fuori range e risposta contenente esclusivamente credenziali individuali. CI run successiva in attesa. Il flag `SUPERIA_PAIRING_EDGE_RATE_LIMIT_CONFIRMED` resta un gate e non prova il rate limiting effettivo; la protezione edge sarà verificata nella micro-fase 12. Nessun APK.


## Micro-fase 10 — Completata (23 novembre 2026)
Pairing server-side verificato: codice segreto con `hmac.compare_digest`, gate fail-closed, vincoli input, token individuale e risposta minimale. Test aggiunti. Backend CI run 639 SUCCESS: **76 passed, 1 warning**. Rapporto: [PAIRING_SECURITY_VALIDATION_2026-11-23.md](PAIRING_SECURITY_VALIDATION_2026-11-23.md). Attenzione: il flag edge non implementa il rate limiting IP; la fase 12 resta obbligatoria prima dell'esposizione pubblica.


## Micro-fase 11 — In corso (23 novembre 2026)
Aggiunti rinnovo token individuale (nuovo token, stesso device ID, vecchio token invalidato) e revoca self-service autenticata. Rotazione protetta da compare-and-swap sul token hash attuale per evitare gare tra richieste concorrenti. Android aggiunge pulsanti per rinnovare e revocare sul server; l'endpoint associato è mantenuto separato dal campo modificabile, così il Bearer token non viene inoltrato a un host digitato successivamente. Test backend e Android in esecuzione. Non segnare completata finché le run finali non sono SUCCESS. Nessun APK.


## Micro-fase 11 — Completata (23 novembre 2026)
Aggiunti rinnovo token compare-and-swap (stesso device ID, token precedente invalidato) e revoca self-service autenticata. Android integra rinnovo e revoca remota; l'endpoint associato è fissato per non inoltrare il Bearer token a un host modificato. CI backend run 661 SUCCESS: **83 passed, 1 warning**; Android run 229 SUCCESS, testDebugUnitTest, BUILD SUCCESSFUL in 36s. Rapporto: [DEVICE_TOKEN_LIFECYCLE_2026-11-23.md](DEVICE_TOKEN_LIFECYCLE_2026-11-23.md). Test su dispositivo reale ancora da svolgere alla fase 35. Nessun APK.


## Micro-fase 12 — Bloccata da dipendenza esterna (23 novembre 2026)
Preparata la regola candidata Cloudflare WAF Free: path `/api/v1/device/pair`, conteggio IP, 5 richieste/10s, block per 10s. Nessuna zone/dominio autorizzato né deploy pubblico; la documentazione Cloudflare segnala ritardo dei contatori. Il flag edge resta false. Rapporto: [EDGE_RATE_LIMIT_PREPARATION_2026-11-23.md](EDGE_RATE_LIMIT_PREPARATION_2026-11-23.md).

## Micro-fase 13 — Completata (selezione staging, non provisioning)
Selezionati Render Free Web Service (staging only) e Aiven PostgreSQL Free (test data only). EthioDeploy escluso per overage wallet; Render Postgres escluso per scadenza 30 giorni. Limiti e fonti: [FREE_STAGING_HOST_SELECTION_2026-11-23.md](FREE_STAGING_HOST_SELECTION_2026-11-23.md). Nessun account o servizio creato.

## Micro-fase 14 — Bloccata da autorizzazione esterna
Preparato `render.yaml` con piano Free, Frankfurt, autoDeploy false, health check, provider AI e pairing disabilitati; segreti solo variabili non sincronizzate nel repository. Guida: [RENDER_STAGING_DEPLOY_GUIDE.md](RENDER_STAGING_DEPLOY_GUIDE.md). Per collegare account Render/Aiven e autorizzare GitHub App serve consenso esplicito. Nessun deploy eseguito.


## Micro-fase 15 — Bloccata da provisioning esterno
Il codice ora rifiuta SQLite e filesystem temporanei in staging/production e richiede PostgreSQL condiviso per auth e router state. CI run 678: **95 passed, 1 warning**. Database esterno non creato; consenso e provisioning Aiven ancora necessari.

## Micro-fase 16 — Completata
Migrazione SQLite/PostgreSQL verificata con conteggi, digest SHA-256, destinazione non vuota, schema errato, rollback completo e sorgente senza provider_state. CI run 680: **99 passed, 1 warning** con PostgreSQL. Rapporto: [DATABASE_PERSISTENCE_AND_MIGRATION_2026-11-23.md](DATABASE_PERSISTENCE_AND_MIGRATION_2026-11-23.md).

## Micro-fase 17 — In corso
Esteso `.gitignore` per .env e segreti; aggiunto template `services/api/.env.example` senza credenziali reali e con provider disabilitati; test di redazione delle API key nelle diagnostiche. Ricerca pattern segreti noti senza match. CI finale da verificare; secret manager reale richiede deploy/consenso esterno.


## Micro-fase 17 — Bloccata da dipendenza esterna (23 novembre 2026)
Completata igiene repository: `.gitignore` esteso, template `services/api/.env.example` senza segreti, provider disabilitati, test che impedisce API key nelle diagnostiche; code search pattern segreti senza match. CI run 683: **100 passed, 1 warning**. Secret manager e rotazione produzione non configurabili senza deploy autorizzato. Rapporto: [SECRET_MANAGEMENT_BASELINE_2026-11-23.md](SECRET_MANAGEMENT_BASELINE_2026-11-23.md).


## Micro-fase 18 — Completata (23 novembre 2026)
Aggiunto `GET /api/v1/readiness` admin-only con stati sintetici process/database/device-auth/provider e nessun segreto in risposta. `/health` resta process-only. CI backend run 691: **102 passed, 1 warning**. Rapporto: [READINESS_DIAGNOSTICS_2026-11-23.md](READINESS_DIAGNOSTICS_2026-11-23.md).
Test di regressione aggiuntivo: richieste readiness senza token o con token amministrativo errato devono restituire 401 senza esporre il segreto. Backend CI run 760 sul commit `53c9a18b1f9c7f833e453c8b30560b28d4a6be40`: **SUCCESS, 116 passed, 1 warning in 1.49s**.


## Micro-fase 19 — Bloccata da verifica account-level
Audit pubblico provider aggiornato: Groq/Cloudflare candidati condizionati; OpenRouter e Gemini non approvati per chat privata; SambaNova escluso. Aggiunta attestazione `DATA_POLICY_APPROVED`, SambaNova rimosso dal router. Nessun provider abilitato; account no-card/ZDR da verificare con consenso. Rapporto: [AI_PROVIDER_FREE_TIER_AUDIT_2026-11-23.md](AI_PROVIDER_FREE_TIER_AUDIT_2026-11-23.md).

## Micro-fase 20 — Bloccata da consenso esterno
Nessun account provider o API key creati. Attivazione del primo provider reale richiede consenso e verifica account no-card/hard-stop/ZDR. Nessuna inferenza reale eseguita.

## Micro-fase 21 — Completata
Guard-rail free-only verificati: allowlist, attestazioni economiche + data policy, esclusione SambaNova, cooldown/failover 429, disabilitazione 401/402/403, cooldown 408/5xx/rete, nessun cambio provider dopo primo token, nessun fallback locale o pagato. CI backend run 705: **104 passed, 1 warning**. Rapporto: [PROVIDER_AUDIT_AND_FREE_GUARDS_2026-11-23.md](PROVIDER_AUDIT_AND_FREE_GUARDS_2026-11-23.md).


## Micro-fasi 22–28 — aggiornamento 23 novembre 2026
- 22 Completata: failover/cooldown solo tra provider free approvati, nessun fallback locale o pagato.
- 23 Completata: schema ruoli/limiti verificato; Android invia ora messaggi strutturati user/assistant separati, contesto memoria/documenti etichettato e nuovo messaggio finale. Retry conserva i ruoli. Limite client: 1–60 messaggi, 32.000 caratteri totali.
- 24 Completata: rimosse route non-streaming, root web prototype, static index, Ollama backend e metodo client send; solo SSE.
- 25 Completata: parser SSE Android testato per delta, heartbeat, done, error, troncamento ed escape JSON.
- 26 In attesa di verifica: heartbeat e lease implementati; test disconnessione reale telefono/rete ancora mancante.
- 27 Completata: idempotenza, replay cifrato, conflitto payload, lease e fencing testati su PostgreSQL CI.
- 28 In attesa di verifica: ID e pending persistono, retry usa lo stesso ID; manca test E2E kill/restart app su dispositivo.

Evidenze: backend CI run 738 **109 passed, 1 warning**; Android CI run 246 SUCCESS, BUILD SUCCESSFUL in 39s. Rapporto: [ONLINE_CHAT_ENGINE_AUDIT_2026-11-23.md](ONLINE_CHAT_ENGINE_AUDIT_2026-11-23.md).


## Micro-fasi 29–35 — aggiornamento 23 novembre 2026
- 29 In attesa: cronologia cifrata, AtomicFile, pending ID, memoria editabile/cancellabile e export TXT; instrumented tests Android presenti ma non eseguiti.
- 30 In attesa: documenti locali cifrati, BM25, fonti, contesto limitato, export testo e cancellazione; OCR e storage reali da provare.
- 31 Bloccata: account/deploy staging non autorizzati.
- 32 Bloccata: nessun provider reale o API key attivato.
- 33 Completata con test simulati: status provider, quote, rete, DB e stop no-paid; CI run 750 **110 passed, 1 warning**.
- 34 In attesa: revoca, rotazione, isolamento cross-device, input oversized, segreti e concorrenza testati; rate limit WAF mancante.
- 35 Bloccata: test fisico Android richiede backend/provider e telefono.

Rapporto: [CONVERSATION_AND_DOCUMENTS_VALIDATION_2026-11-23.md](CONVERSATION_AND_DOCUMENTS_VALIDATION_2026-11-23.md).


## Micro-fase 36 — Gate finale chat online — BLOCCATO (23 novembre 2026)
Non soddisfatti: backend HTTPS pubblico, database PostgreSQL persistente, WAF IP rate limit reale, provider free account-level, secret manager e test E2E su telefono reale. Nessun APK autorizzato o generato. Fasi 37–50 in attesa del gate. Rapporto: [ONLINE_CHAT_FINAL_GATE_2026-11-23.md](ONLINE_CHAT_FINAL_GATE_2026-11-23.md).

## Riepilogo stato piano — 23 novembre 2026
21/50 micro-fasi completate (42%); 10 bloccate da dipendenze esterne; 5 in attesa di verifica pratica; 14 non iniziate (fasi 37–50). Le fasi completate sono supportate da test/documenti/commit indicati nei rapporti; nessun completamento è attribuito a deploy o provider reali non eseguiti.


## Aggiornamento micro-fase 34 — 23 novembre 2026
Aggiunto test di regressione pairing: valori non confermati del flag edge, header proxy falsificati, nessuna emissione token, risposta 503 senza segreto. Backend CI run 45119185491: **115 passed, 1 warning in 1.52s**, SUCCESS. La fase 34 resta in attesa della protezione WAF/gateway reale (micro-fase 12); il gate edge non va abilitato. Rapporto: [SECURITY_PAIRING_ANTI_SPOOFING_TEST_2026-11-23.md](SECURITY_PAIRING_ANTI_SPOOFING_TEST_2026-11-23.md).


### Micro-fase 23 — aggiornamento contratto multi-turno — 23 novembre 2026
Il client Android non appiattisce più la cronologia in un singolo messaggio user: invia array JSON con ruoli originali, contesto memoria/documenti separato e messaggio utente finale. Stesso comportamento per il retry. Test unitari coprono ruoli, budget totale, memoria/documenti e rifiuto di ruolo non supportato. È stato aggiunto anche il rifiuto esplicito di ruoli inattesi nella cronologia cifrata: nessun ruolo sconosciuto viene convertito silenziosamente in `user`. Backend CI [run 771](https://github.com/damianoavvocato-star/SuperIA/actions/runs/45119737059): **116 passed, 1 warning**. Android CI [run 259](https://github.com/damianoavvocato-star/SuperIA/actions/runs/45119737107): **SUCCESS**, BUILD SUCCESSFUL in 36s. Fase 23 completata senza il precedente limite noto. Nessun APK.


### Micro-fase 23 — validazione ruoli della cronologia persistita — 23 novembre 2026
Il builder Android rifiuta ora ruoli storici diversi da `user` e `assistant`, invece di reinterpretarli silenziosamente come messaggi utente. Test Android [run 261](https://github.com/damianoavvocato-star/SuperIA/actions/runs/45124275214): **SUCCESS**, `testDebugUnitTest`, BUILD SUCCESSFUL. Test backend [run 776](https://github.com/damianoavvocato-star/SuperIA/actions/runs/45124275144): **116 passed, 1 warning**. Il workflow Android continua a eseguire soltanto test unitari, nessun APK.


### Micro-fase 29 — hardening validazione archivio cronologia — 23 novembre 2026
Aggiunta validazione condivisa prima del salvataggio e dopo la decodifica dell'archivio cifrato: sono ammessi soltanto i ruoli persistiti `user` e `assistant`; gli eventuali request ID devono essere UUID validi. I record legacy pending senza request ID restano leggibili. Aggiunti test unitari per ruolo anomalo, UUID malformato, ruoli validi e compatibilità legacy. La fase 29 resta **In attesa di verifica** fino al collaudo instrumented su Android reale/emulatore; il test unitario CI non sostituisce tale prova.


### Micro-fase 29 — unicità identificativi cronologia — 23 novembre 2026
La validazione dell'archivio rifiuta ora anche ID messaggio duplicati, request ID duplicati e messaggi assistant marcati pending. Aggiunti tre test unitari di regressione. Android CI [run 263](https://github.com/damianoavvocato-star/SuperIA/actions/runs/45131163579): **SUCCESS**, `testDebugUnitTest`. Backend CI [run 780](https://github.com/damianoavvocato-star/SuperIA/actions/runs/45131163584): **116 passed, 1 warning**. La fase 29 resta **In attesa di verifica** per il collaudo instrumented su dispositivo/emulatore reale. Nessun APK.

## Verifica persistenza chat e CI — 23 novembre 2026
- Commit `ec03c7d`: corretta l'aspettativa del test ID duplicati (candidato 42 con 42/43/44 occupati produce 45).
- Commit `12fe5d1`: salvataggio preventivo del messaggio pending e del segnaposto assistant anche nel normale invio; rimosso un salvataggio duplicato nel percorso di ripresa.
- Android CI [run 45158387411](https://github.com/damianoavvocato-star/SuperIA/actions/runs/45158387411): SUCCESS, solo `testDebugUnitTest`, BUILD SUCCESSFUL in 38s.
- Backend CI [run 45158387265](https://github.com/damianoavvocato-star/SuperIA/actions/runs/45158387265): SUCCESS, **116 passed, 1 warning in 1.57s**.
- La persistenza periodica dei delta resta serializzata e versionata; il test di terminazione forzata, riavvio, sospensione e perdita rete su dispositivo reale non è ancora eseguito. Micro-fasi 26, 28 e 29 restano in attesa di verifica pratica; gate 36 bloccato. Nessun APK.
- Rapporto: [CHAT_STREAM_PERSISTENCE_HARDENING_2026-11-23.md](CHAT_STREAM_PERSISTENCE_HARDENING_2026-11-23.md).


### Verifica successiva — 23 novembre 2026
- Commit `786823c12afee6f4c94c942f4afd1c250f6993bb`: Android unit tests e backend tests **SUCCESS**.
- Commit `827ad1b35e41b00767235dab5a67496c75becad9`: Android run [45161032871](https://github.com/damianoavvocato-star/SuperIA/actions/runs/45161032871) **SUCCESS**; backend run [45161032819](https://github.com/damianoavvocato-star/SuperIA/actions/runs/45161032819) **SUCCESS**.
- Il nuovo test copre collisione ID dopo overflow di `Long.MAX_VALUE`; commento KDoc del persister riallineato alla classe corretta.
- Questi sono test automatici CI; non eseguono instrumented test né provano kill/restart, perdita rete o sospensione su dispositivo. Micro-fasi 26, 28 e 29 restano in attesa di verifica pratica; gate 36 resta bloccato. Nessun APK.


### Verifica persistenza serializzata — commit 790e88d — 23 novembre 2026
- Individuato e corretto un possibile conflitto tra i salvataggi periodici dello streaming e i salvataggi di recupero nei percorsi di errore/cancellazione.
- I percorsi di invio normale e retry creano ora il medesimo `StreamHistoryPersister` prima dello streaming; anche il recupero nei catch passa da `flush()`, così usa mutex e ordinamento per versione condivisi con gli snapshot periodici.
- Il salvataggio iniziale del messaggio utente pending e del segnaposto assistant resta precedente all'apertura della rete.
- Commit: `790e88da53c2e4e9bf649e465f354e85cd7cad0d`.
- Android CI [run 45162213509](https://github.com/damianoavvocato-star/SuperIA/actions/runs/45162213509): **SUCCESS**, job `android-unit-tests` completato.
- Backend CI [run 45162213485](https://github.com/damianoavvocato-star/SuperIA/actions/runs/45162213485): **SUCCESS**, job `test` completato.
- La CI conferma i test automatici del commit; non prova terminazione forzata, riavvio, sospensione o perdita rete su dispositivo reale. Micro-fasi 26, 28 e 29 restano in attesa di verifica pratica; gate 36 resta bloccato. Nessun APK generato.

### Micro-fase 29 — sincronizzazione archivio condivisa tra istanze — 23 novembre 2026
- La sincronizzazione di `ChatHistoryStore` comprende ora il ciclo completo di lettura/scrittura, cifratura AES-GCM e inizializzazione della chiave Android Keystore tramite monitor condiviso `ARCHIVE_WRITE_LOCK`.
- Aggiunti test instrumented per scritture simultanee da due istanze, letture concorrenti durante sostituzione dell'archivio e lettura/scrittura concorrente della memoria di progetto. I task concorrenti propagano gli errori al test chiamante con `Future.get(timeout)`.
- Commit codice: `e811ca6be1f7811a205c393e36165ea4c893a73b`, `92d11e3724b759516241771ea7be0669aa955735`, `878a4323ebe03f109902e0d763e8fd8f955a77f2`.
- Android CI [run 45211341253](https://github.com/damianoavvocato-star/SuperIA/actions/runs/45211341253): **SUCCESS**, solo `testDebugUnitTest`. Backend CI [run 45211341376](https://github.com/damianoavvocato-star/SuperIA/actions/runs/45211341376): **SUCCESS**.
- **La micro-fase 29 resta in attesa di verifica pratica:** i test aggiunti sono sotto `androidTest` e non sono stati eseguiti dalla CI unit; mancano emulator/device, force-stop/reopen, retry con request ID invariato, sospensione e perdita/ripristino rete. Gate 36 resta bloccato. Nessun APK e nessun servizio esterno attivato.
- Rapporto: [CHAT_STREAM_PERSISTENCE_HARDENING_2026-11-23.md](CHAT_STREAM_PERSISTENCE_HARDENING_2026-11-23.md).

### Micro-fase 29 — test prima inizializzazione Keystore concorrente — 23 novembre 2026
Aggiunta al test instrumented `concurrentStoreInstancesSerializeAtomicTranscriptWrites` la rimozione preventiva della chiave Android Keystore dedicata, così due istanze partono senza chiave e tentano il primo salvataggio simultaneamente. Commit test `f459de5fe9a5756b688f4acafa2caab91b810cab`. CI Android [run 45213497131](https://github.com/damianoavvocato-star/SuperIA/actions/runs/45213497131) **SUCCESS** (`testDebugUnitTest`) e backend [run 45213496563](https://github.com/damianoavvocato-star/SuperIA/actions/runs/45213496563) **SUCCESS**. Il test è instrumented: la CI unit non lo esegue e non equivale a una prova su device. Micro-fase 29 ancora in attesa di verifica pratica; nessun APK.


### Micro-fase 29 — perdita della chiave Keystore — 23 novembre 2026
- Corretto il test di migrazione legacy affinché inizializzi esplicitamente la chiave prima della cifratura di prova.
- Android CI [run 45213885568](https://github.com/damianoavvocato-star/SuperIA/actions/runs/45213885568): **SUCCESS**; backend [run 45213885468](https://github.com/damianoavvocato-star/SuperIA/actions/runs/45213885468): **SUCCESS**.
- Aggiunto nel commit `76cd14a285d610f8b38ab40703e349890c895d0e` un test instrumented per perdita della chiave: la cronologia deve fallire chiusa e l'archivio cifrato deve restare invariato. CI Android [run 45214332436](https://github.com/damianoavvocato-star/SuperIA/actions/runs/45214332436) e backend [run 45214332705](https://github.com/damianoavvocato-star/SuperIA/actions/runs/45214332705) avviate, esito da verificare.
- Il test instrumented non è eseguito da `testDebugUnitTest`; serve ancora emulatore/dispositivo. Fase 29 aperta; nessun APK.


### Micro-fase 29 — lettura senza ricreazione della chiave persa — 23 novembre 2026
- Android CI [run 45214332436](https://github.com/damianoavvocato-star/SuperIA/actions/runs/45214332436) e backend [run 45214332705](https://github.com/damianoavvocato-star/SuperIA/actions/runs/45214332705): **SUCCESS** sul commit `76cd14a`.
- La decifratura usa ora `getExistingKey()`: se la chiave Android Keystore manca, la lettura fallisce esplicitamente e non genera una chiave incompatibile. La creazione resta ammessa soltanto per nuove scritture.
- Test instrumented esteso: verifica che la chiave non venga ricreata e che il file cifrato non venga modificato dopo il fallimento.
- Commit codice `13a2770`, test `bac1cbb`. CI di `bac1cbb`: Android [run 45214619189](https://github.com/damianoavvocato-star/SuperIA/actions/runs/45214619189) **SUCCESS** (`testDebugUnitTest`); backend [run 45214619136](https://github.com/damianoavvocato-star/SuperIA/actions/runs/45214619136) **SUCCESS** (`pytest`).
- La fase 29 resta aperta: i test sono instrumented e non sono stati eseguiti su emulatore/dispositivo. Nessun APK.


### Esito CI finale — micro-fase 29, commit bac1cbb — 23 novembre 2026
Android unit CI e backend CI sono entrambe **SUCCESS**. Il workflow Android esegue esclusivamente `gradle --no-daemon testDebugUnitTest`; non genera APK. Il test che manipola la chiave Keystore è instrumented (`androidTest`) e non è eseguito da questa CI. Micro-fase 29 resta in attesa del collaudo su emulatore/dispositivo, incluse perdita chiave, integrità archivio, force-stop/reopen e recupero rete. Gate 36 bloccato; nessun APK o servizio esterno attivato.


### Micro-fase 29 — coerenza fixture test instrumented — 23 novembre 2026
In revisione di `ChatHistoryStoreInstrumentedTest` è stata corretta la fixture `persistsMoreThanOneHundredMessagesAndPendingState`: il messaggio pending finale ora ha ruolo `user`, conforme alla validazione di archivio (pending consentito soltanto per user); gli altri messaggi mantengono l'alternanza dei ruoli. Commit `ed650a4af63e7bb4cb242fee6832e7a11b03327b`. La modifica è in `androidTest`, quindi non viene compilata/eseguita dal task CI unitario `testDebugUnitTest`; nessuna evidenza di run dedicata disponibile al momento. La micro-fase 29 resta aperta per collaudo strumentale reale. Nessun APK.


### Micro-fase 29 — recupero backup AtomicFile — 23 novembre 2026
Individuato e corretto il percorso di lettura: ChatHistoryStore ora chiama AtomicFile.openRead() anche quando il file principale non esiste, così AtomicFile può ripristinare l'unica copia valida dal backup .bak. Aggiunto test instrumented che simula backup-only e verifica contenuto, ripristino del file principale e rimozione del backup. Commit codice 40a9e712ae8efd3c1d7ab971e44ccb95b445daf2; commit test 409fb3703372bfee2d587118a61e013246e0497f. Il test è in androidTest e richiede esecuzione strumentale su device/emulatore; non è coperto da testDebugUnitTest. Micro-fase 29 resta in attesa di verifica pratica. Nessun APK.


### Micro-fase 29 — recupero AtomicFile anche per memoria progetto — 23 novembre 2026
L'audit ha trovato lo stesso caso limite nel caricamento della memoria di progetto: il controllo preliminare di esistenza del file principale poteva impedire il recupero del backup. loadProjectMemory() ora tenta direttamente AtomicFile.openRead() e tratta come memoria vuota soltanto FileNotFoundException; gli errori di decifratura non vengono mascherati. Aggiunto test instrumented backup-only per la memoria oltre a quello per la cronologia. Commit codice 3b68cdec62d0b657f411b050da75b062db0d74bc; test 6af06776deb6ff4dc6d7ac5f9e75fbfd0b231fee. Test non eseguiti da testDebugUnitTest: micro-fase 29 resta in attesa di collaudo Android. Nessun APK.


### Verifica CI — recupero AtomicFile cronologia e memoria — 23 novembre 2026
- Backend CI sul commit `7732dbf040b32fc45c49d8fdddacfc64bce45345`: **SUCCESS** ([run 45216360181](https://github.com/damianoavvocato-star/SuperIA/actions/runs/45216360181)).
- Android CI sul commit `6af06776deb6ff4dc6d7ac5f9e75fbfd0b231fee`: lo step `Run Android unit tests` risulta **SUCCESS** ([run 45216321285](https://github.com/damianoavvocato-star/SuperIA/actions/runs/45216321285)); al momento della verifica il job stava ancora completando gli step post-job. La CI non esegue `androidTest`, quindi non convalida i due nuovi test backup-only.
- Il test Android unitario non genera APK: workflow confermato limitato a `gradle --no-daemon testDebugUnitTest`. Branch presente: solo `main`.
- La micro-fase 29 resta aperta fino all'esecuzione dei test strumentali su emulatore/dispositivo. Nessun APK; nessun backend/provider/servizio esterno attivato.


### Micro-fase 29 — test aggiuntivi di integrità e cancellazione — 23 novembre 2026
- CI del commit `74201a0ad2996f561931b6bab4eb3a1c06b62ad8`: Android unit tests SUCCESS ([45265214148](https://github.com/damianoavvocato-star/SuperIA/actions/runs/45265214148)); Backend tests SUCCESS ([45265214131](https://github.com/damianoavvocato-star/SuperIA/actions/runs/45265214131)).
- Aggiunti test instrumented per cancellazione anche dei backup AtomicFile, assenza di resurrezione dei dati, memoria corrotta (fail-closed) e chiave Keystore mancante senza ricreazione né perdita dell'archivio.
- Commit test `271e913e78e90aeb51eb21a55171af28f3d986c9`; commit documentazione `6393a5007ae5346ad9444f9eeca0b07e387a1d52`.
- I nuovi test instrumented non sono coperti dal workflow CI ordinario; micro-fase 29 resta aperta in attesa di test su emulatore/dispositivo. Nessun APK.


### Micro-fase 29 — memoria cifrata: corruzione, perdita chiave e cancellazione backup — 23 novembre 2026
Aggiunti test instrumented che verificano: memoria alterata rifiutata; chiave Keystore mancante senza ricreazione e senza modifica dell'archivio cifrato; cancellazione dei backup AtomicFile della cronologia e della memoria senza resurrezione dei dati. Commit test `271e913e78e90aeb51eb21a55171af28f3d986c9`. Android CI [run 45265475942](https://github.com/damianoavvocato-star/SuperIA/actions/runs/45265475942) e backend CI [run 45265476027](https://github.com/damianoavvocato-star/SuperIA/actions/runs/45265476027) risultano ancora in esecuzione all'aggiornamento. I test instrumented non sono coperti dal workflow `testDebugUnitTest`; micro-fase 29 resta aperta in attesa di emulatore/dispositivo. Nessun APK.


### Micro-fase 29 — segnalazione errori di lettura memoria cifrata — 23 novembre 2026
Il client Android non converte più silenziosamente gli errori di `loadProjectMemory()` in una memoria apparentemente vuota: conserva il risultato del caricamento e inizializza `memoryError` con l'errore effettivo, così corruzione/perdita chiave è distinguibile da memoria vuota. Commit `82ca6606083bb5b656e4935f6eb174fa8ed477fa`. Android CI [run 45265714340](https://github.com/damianoavvocato-star/SuperIA/actions/runs/45265714340) e Backend CI [run 45265714497](https://github.com/damianoavvocato-star/SuperIA/actions/runs/45265714497) ancora in esecuzione al momento dell'annotazione. I test instrumented restano da eseguire su emulatore/dispositivo; nessun APK.


### Micro-fase 29 — stabilità dell'identificativo nei retry — 23 novembre 2026
Verificato il successo Android+Backend sul commit `82ca6606083bb5b656e4935f6eb174fa8ed477fa` (run [45265714340](https://github.com/damianoavvocato-star/SuperIA/actions/runs/45265714340), [45265714497](https://github.com/damianoavvocato-star/SuperIA/actions/runs/45265714497)). Introdotta `requestIdForRetry`: riutilizza sempre lo stesso UUID salvato per i retry; genera e rende persistente un UUID soltanto per richieste legacy senza ID. Aggiunti test unitari di riuso ripetuto e generazione legacy. Commit `eccdef8fa7fa2d0a76cd45fb083bb7476d4e691a`; CI finale Android [45265956708](https://github.com/damianoavvocato-star/SuperIA/actions/runs/45265956708) e Backend [45265956651](https://github.com/damianoavvocato-star/SuperIA/actions/runs/45265956651) in coda al momento dell'annotazione. Restano necessari test strumentali su dispositivo/emulatore; nessun APK.


### Continuità chat — disconnessione SSE
Corretto il percorso server quando il client interrompe la connessione: la cancellazione asyncio rilascia subito il lease idempotente come `failed`, consentendo un nuovo claim con lo stesso request ID senza attendere i 2 minuti di timeout. Il lease token mantiene il fencing. La funzione di retry `failed` è già coperta da `test_failed_request_can_be_retried_once`; resta da aggiungere/eseguire una prova E2E di disconnessione ASGI e rete reale. Commit `96dc9e943864b328cc0f3dd5ff4d5b8ef68fd939`; Backend CI [45267609593](https://github.com/damianoavvocato-star/SuperIA/actions/runs/45267609593) completata con esito **SUCCESS**.


### Micro-fase 29 — payload esatto conservato per retry idempotente — 23 novembre 2026
- Audit del percorso di ripresa: prima della correzione Android conservava il request ID ma ricostruiva il payload usando memoria/documenti correnti. Una modifica del contesto dopo l'interruzione poteva causare HTTP 409 perché lo stesso ID sarebbe stato riutilizzato con hash diverso.
- `ChatLine` ora può conservare `requestMessages` completi; il payload viene serializzato nell'archivio AES-GCM/AtomicFile insieme alla cronologia. Le richieste nuove salvano il payload costruito prima della rete; i retry usano il payload salvato, senza ricostruirlo. Per le vecchie richieste pendenti prive di payload viene costruito una sola volta e salvato prima del retry.
- Dopo completamento il payload temporaneo viene rimosso dalla riga, mantenendo la cronologia conversazionale ordinaria.
- Validazione aggiunta: payload solo su righe user pendenti, ruoli/contenuti ammessi, limite totale 32.000 caratteri e ultimo messaggio user coerente con il testo pendente.
- Commit codice: store `94fff4ca0e915fce66f85c2e7b1af98a198def8f`; UI `b4192e29b29b4aca2ce579753f0a0d79b9c81838`; test unitari `5b1a139dd3e28c096e889d4e0b55a6332e791438`; test instrumented persistenza `b5df43041238c39893b54cafdd04a6c85e77dca1`.
- Stato test: in attesa della nuova CI Android; il test instrumented di ricreazione archivio ora verifica anche il round-trip del payload, ma non è eseguito da `testDebugUnitTest` e resta da eseguire su emulatore/dispositivo. Nessun test di force-stop reale, nessun APK.
- Gate 36 resta bloccato; nessun backend/provider/database/WAF esterno attivato.


- Rifinitura finale della persistenza payload: al completamento di una richiesta nuova il campo temporaneo `requestMessages` viene azzerato, come già avviene nel percorso di retry. Commit UI `542af37dca194db2bc9ecfd6e12943ef9b9d867c`. Android CI run [45268304090](https://github.com/damianoavvocato-star/SuperIA/actions/runs/45268304090) in esecuzione al momento dell'annotazione; Backend CI run [45268304495](https://github.com/damianoavvocato-star/SuperIA/actions/runs/45268304495) in esecuzione. Nessun APK.


- Esito della prima CI Android: run [45268304090](https://github.com/damianoavvocato-star/SuperIA/actions/runs/45268304090) **FAILURE** in compilazione Kotlin, per due dichiarazioni locali con lo stesso nome `pendingIndex` nel blocco di invio iniziale (non per i test di persistenza). Corretto rinominando la variabile dedicata al salvataggio del payload in `payloadPendingIndex`. Commit fix `da713b3b3c4ddd938e410563815fbf92fc4d8af8`. Nuove CI Android [45268526027](https://github.com/damianoavvocato-star/SuperIA/actions/runs/45268526027) e Backend [45268526344](https://github.com/damianoavvocato-star/SuperIA/actions/runs/45268526344) avviate; esito ancora da verificare.


- Verifica finale dopo fix `da713b3b3c4ddd938e410563815fbf92fc4d8af8`: Android unit tests [run 45268526027](https://github.com/damianoavvocato-star/SuperIA/actions/runs/45268526027) **SUCCESS**; Backend tests [run 45268526344](https://github.com/damianoavvocato-star/SuperIA/actions/runs/45268526344) **SUCCESS**. Il task Android è esclusivamente `gradle --no-daemon testDebugUnitTest`: nessun APK assemblato. La CI conferma la compilazione Kotlin e i test unitari, non esegue `androidTest`; il round-trip del payload cifrato, il force-stop/reopen e la ripresa rete reale restano da provare su emulatore/dispositivo. Gate 36 ancora bloccato.

### Micro-fase 29 — audit ripresa dopo riapertura e payload immutabile — 23 novembre 2026
- Revisione statica del percorso UI “Richiesta non completata” / “Riprendi richiesta”: la cronologia iniziale viene caricata dallo store cifrato; la ripresa è esplicita e non automatica; il retry riutilizza request ID e payload salvato; il placeholder assistant viene riutilizzato e il primo delta del replay sostituisce il testo parziale precedente.
- Verificato il round-trip request ID + payload nel test strumentale `pendingRequestIdSurvivesStoreRecreationForSafeRetry`, ma il test non è stato eseguito: il workflow ordinario lancia soltanto `testDebugUnitTest`.
- Android unit CI [45268526027](https://github.com/damianoavvocato-star/SuperIA/actions/runs/45268526027) e Backend CI [45268526344](https://github.com/damianoavvocato-star/SuperIA/actions/runs/45268526344) SUCCESS. Nessuna prova di force-stop reale, rete reale o dispositivo; nessun APK.
- Rapporto: [ANDROID_RECOVERY_REVIEW_2026-11-23.md](ANDROID_RECOVERY_REVIEW_2026-11-23.md), commit `0f28518a2a1da5b863ab94d5d6c7e96e08163cfc`.
- La micro-fase resta aperta finché non viene eseguita la suite instrumented su emulatore/dispositivo e completato il test E2E con backend/provider autorizzati. Gate 36 resta bloccato.

### Streaming SSE — validazione rigorosa eventi — 23 novembre 2026
- Audit del parser Android: i frammenti `delta` con JSON malformato o campo `text` non stringa venivano ignorati tramite estrazione permissiva, con rischio di accettare una risposta apparentemente completata ma incompleta.
- Il parser ora richiede un oggetto JSON valido per `delta` e `done`; `delta.text` deve essere stringa. Anche l'evento `error` richiede JSON valido e usa un messaggio stringa valido, altrimenti produce un errore esplicito. I frammenti precedenti restano già persistiti dal persister e la richiesta resta pendente per il retry.
- Aggiunti test per delta malformato, campo text non stringa e evento done malformato. Test ancora da eseguire nella CI successiva; non dichiarare il fix validato fino a esito verde.
- Commit parser a248b47c73054781a9c803ea636cacc5fa883be6; commit test 992f6cdee2b12ce8dc8fe36ce0628d3910096dff.
- Confermato che il repository espone solo il branch `main`. Nessun APK; nessuna modifica a provider o servizi esterni. Micro-fase 29 e gate 36 restano aperti/bloccati.

### SSE Android — hardening parser e CI — 23 novembre 2026
- Audit statico conferma: EOF senza `done` genera errore; delta ricevute sono persistite; la UI mantiene la richiesta pendente e il retry riusa request ID/payload congelato. La prima delta del retry sostituisce il parziale, evitando duplicazioni.
- Parser irrigidito: JSON valido richiesto per `delta`, `done`, `error`; `delta.text` deve essere stringa. Test negativi aggiunti.
- Prima CI Android fallita: `org.json` Android è stub non implementato nei test JVM locali. Correzione: aggiunta dipendenza `testImplementation("org.json:json:20250517")` nel commit `20b33283961322f1adae8df2d29aae3cc98ef543`.
- Run 45269768768 (Android) e 45269768629 (backend) erano ancora in corso all'ultimo controllo; non conteggiare la modifica come validata finché Android non è verde. Report: `docs/ANDROID_SSE_STREAM_RELIABILITY_2026-11-23.md`.
- Nessun test rete reale/device; micro-fase 29 resta aperta e gate 36 bloccato. Nessun APK o provisioning esterno.

### SSE multiline framing — 23 novembre 2026
- Parser aggiornato per accumulare più righe `data:` nello stesso evento e dispatch soltanto alla riga vuota; heartbeat ignorati; un evento incompleto a EOF non viene consegnato.
- Aggiunti test per evento JSON multilinea e EOF senza delimitatore; i test precedenti coprono errori JSON, heartbeat, errore dopo delta e assenza di `done`.
- Commit parser `772f711040c1930eaa25d27883903b7122d1b3e8`; test `5edf07e801c326f0eb98d44dcdaa187c479580d2`. CI Android run 45270145822 e backend run 45270145607 ancora in corso all'ultimo controllo.
- Report `docs/SSE_MULTILINE_FRAMING_HARDENING_2026-11-23.md`. Test in memoria, non E2E rete/device. Micro-fase 29 aperta; gate 36 bloccato; nessun APK.

### Correzione fixture SSE — 23 novembre 2026
- Prima CI Android sui test multilinea: 6 test falliti perché `trimIndent()` rimuoveva i delimitatori SSE finali dalle fixture; compilazione Kotlin riuscita. Aggiornate le fixture per terminare esplicitamente gli eventi completi e distinguere EOF su evento completo da EOF su evento incompleto.
- Commit test `547b6bb8e9ed9dd074ef0ba88fdbdfc05ddcafb2`. Android run 45270440049 e backend run 45270440091 ancora in corso all'ultimo controllo; non dichiarare validazione completata.
- Report `docs/SSE_MULTILINE_FRAMING_HARDENING_2026-11-23.md`. Micro-fase 29 resta aperta, gate 36 bloccato, nessun APK.

### Esito CI SSE e test delta parziale — 23 novembre 2026
- Android run 45270440049 e backend run 45270440091: SUCCESS sul commit `547b6bb8e9ed9dd074ef0ba88fdbdfc05ddcafb2`.
- Aggiunto test per conservare il delta precedente se l'evento successivo è malformato; commit `e083de6094fab41afe21fd7c04cf05d3f344af2d`, CI da verificare.
- Verificato staticamente che la cancellazione coroutine chiude la connessione HTTP con `disconnect()`; manca prova su rete reale/device. Micro-fase 29 aperta, gate 36 bloccato, nessun APK.


### SSE Android — CRLF, data vuoti e campi di estensione — 23 novembre 2026
- CI Android [45271269847](https://github.com/damianoavvocato-star/SuperIA/actions/runs/45271269847) e Backend [45271269817](https://github.com/damianoavvocato-star/SuperIA/actions/runs/45271269817): **SUCCESS** sul commit `0b84d9fa662f847ec3e87a9581afc7ab45df4a70`.
- Parser ora dispatcha anche un campo `data:` esplicitamente vuoto (distinto da evento privo di data); un `done` vuoto viene rifiutato come JSON non valido. Test CRLF e dati vuoti inclusi.
- Aggiunto test per campi SSE `id`, `retry`, campi sconosciuti e tipo evento non gestito, verificando che il delta e il completamento successivi siano comunque elaborati. Commit test `46ebb5a6376bb048c5e4a391a6b7a29056f310ae`; CI Android [45271516710](https://github.com/damianoavvocato-star/SuperIA/actions/runs/45271516710) e Backend [45271516892](https://github.com/damianoavvocato-star/SuperIA/actions/runs/45271516892) avviate, esito da verificare.
- Nessun test instrumented/device o rete reale eseguito; micro-fase 29 resta aperta. Gate 36 bloccato. Nessun APK, provisioning o provider attivato.


### Esito CI finale hardening SSE — 23 novembre 2026
- Verificati gli esiti delle run Android [45271516710](https://github.com/damianoavvocato-star/SuperIA/actions/runs/45271516710) e backend [45271516892](https://github.com/damianoavvocato-star/SuperIA/actions/runs/45271516892): **SUCCESS** per il test sui campi di estensione SSE.
- Anche le run di controllo documentazione [45271549194](https://github.com/damianoavvocato-star/SuperIA/actions/runs/45271549194) e [45271565435](https://github.com/damianoavvocato-star/SuperIA/actions/runs/45271565435): **SUCCESS**.
- Hardening parser SSE e relativi test JVM validati in CI; non equivale a test instrumented/device o E2E su rete reale.
- Micro-fase 29 resta aperta; gate 36 bloccato dalle dipendenze esterne e dal collaudo reale. Nessun APK, provider o infrastruttura esterna attivati.
- Report: `docs/SSE_MULTILINE_FRAMING_HARDENING_2026-11-23.md`.

### Integrità archivio retry Android — 23 novembre 2026
- Commit test strumentali 13c3f3e7d5781f1779d324477c71a617f83eaf7e: rifiuto di UUID duplicati tra richieste pendenti, payload associato a messaggio completato e payload non coerente con il messaggio pendente. Il test sul duplicato verifica anche che l'archivio precedente resti intatto.
- I test appartengono ad androidTest e non sono eseguiti da testDebugUnitTest. Non dichiarare questi casi superati finché non girano su emulatore/dispositivo.
- Chiarimento: pendingRequestIdSurvivesStoreRecreationForSafeRetry verifica una nuova istanza dello store nello stesso processo, non un vero force-stop/riavvio del processo Android.
- Micro-fase 29 aperta; prove su processo reale/device e rete ancora necessarie. Gate 36 bloccato; nessun APK.
- Report: docs/ANDROID_RECOVERY_REVIEW_2026-11-23.md.


### CI confermata — integrità archivio retry Android — 23 novembre 2026
- Android unit tests [45272097900](https://github.com/damianoavvocato-star/SuperIA/actions/runs/45272097900) e backend tests [45272097827](https://github.com/damianoavvocato-star/SuperIA/actions/runs/45272097827): **SUCCESS**.
- Controlli documentazione [45272126971](https://github.com/damianoavvocato-star/SuperIA/actions/runs/45272126971) e tracker [45272141250](https://github.com/damianoavvocato-star/SuperIA/actions/runs/45272141250): **SUCCESS**.
- La CI Android esegue `testDebugUnitTest`, non `androidTest`: i tre test strumentali aggiunti restano da eseguire su emulatore/dispositivo. Nessun force-stop o riavvio reale verificato.
- Micro-fase 29 resta aperta; gate 36 resta bloccato. Nessun APK, deploy o provisioning esterno.
- Dettagli: `docs/ANDROID_RECOVERY_REVIEW_2026-11-23.md`.


### Revisione test strumentali e vincolo APK — 23 novembre 2026
- Corretto il commento del test di ripristino: nuova istanza dello store nello stesso processo, non simulazione process death. Commit `90fc1150650278b78f5e14fb5516d18cf58a6b26`.
- Audit statico della suite androidTest completato senza individuare una regressione certa da correggere.
- Il workflow Android resta limitato a `testDebugUnitTest`. La task `connectedDebugAndroidTest` richiede build/installazione degli APK debug e test, vietati dal gate attuale che impedisce qualsiasi assemblaggio APK prima del completamento funzionale. Nessuna task di assemblaggio avviata.
- Microfase 29 resta aperta: serve autorizzazione esplicita futura per build strumentale non distribuibile, oltre a force-stop/process death, riavvio, rete interrotta e test su dispositivo fisico. Non dichiarare prove eseguite.
- Report: `docs/ANDROID_RECOVERY_REVIEW_2026-11-23.md`.


## Verifica CI e stato micro-fase 29 — 24 novembre 2026
- Android unit tests [45273970255](https://github.com/damianoavvocato-star/SuperIA/actions/runs/45273970255): **SUCCESS**.
- Backend tests [45273970258](https://github.com/damianoavvocato-star/SuperIA/actions/runs/45273970258): **SUCCESS**.
- Controllo report/documentazione [45273993198](https://github.com/damianoavvocato-star/SuperIA/actions/runs/45273993198): **SUCCESS**.
- Branch `main`, HEAD verificato: `1331a58f87c9abcf423602d1ba34b2d99b89ddc0`.
- Questi esiti non includono `androidTest`: nessuna build/installazione APK, force-stop, process death, emulatore o prova su dispositivo fisico. Il workflow continua a eseguire soltanto `gradle --no-daemon testDebugUnitTest`.
- Micro-fase 29 resta aperta; gate 36 resta bloccato. Nessun servizio esterno o provider attivato.


## Audit aggiuntivo del flusso di ripresa e CI — 24 novembre 2026
- Riesaminati il percorso UI “Riprendi richiesta”, la costruzione del payload immutabile, il riuso del request ID e il `StreamHistoryPersister`: il retry usa il payload cifrato già salvato quando presente, conserva lo stesso UUID e persiste placeholder/risposta parziale prima della conclusione. Il flush finale e quello su errore/cancellazione sono presenti. Nessuna modifica al codice è stata giustificata dall'audit statico.
- Ricontrollati i test JVM `ChatHistoryValidationTest` e `OnlineAssistantClientTest`: coprono validazione ruoli/ID/payload, ID stabile e legacy, limiti messaggi e parser SSE (framing, CRLF, heartbeat, errori, EOF e campi sconosciuti).
- Backend/documentation CI [45288035460](https://github.com/damianoavvocato-star/SuperIA/actions/runs/45288035460) sul commit `d970de1dc97c1375f678c4913be61544250b391d`: **SUCCESS**. Tracker CI [45288042336](https://github.com/damianoavvocato-star/SuperIA/actions/runs/45288042336) sul commit `cc665f9bc5d8aaae278f921c517f8e08d2b7d004`: **SUCCESS**.
- Limite della verifica: si tratta di audit statico e CI; non equivale a `androidTest`, force-stop/process death, test su dispositivo o E2E di rete. Microfase 29 resta aperta e gate 36 bloccato. Nessun APK o servizio esterno attivato.


## Preparazione recovery Android — 24 novembre 2026
- Aggiornato `docs/DEVICE_SMOKE_TEST.md` con una sequenza riproducibile per process death reale, ripresa con lo stesso request ID/payload, Wi-Fi/mobile, sospensione, riavvio, cancellazione e controlli fail-closed.
- Audit statico della suite `ChatHistoryStoreInstrumentedTest`: sono presenti test per cifratura AES-GCM, chiave Keystore mancante, archivio corrotto, AtomicFile backup, cancellazione senza resurrection, migrazione legacy, concorrenza e payload pendente.
- Il test di ricreazione dello store è esplicitamente limitato allo stesso processo e non viene contato come simulazione di process death.
- Nessuna build o installazione APK è stata avviata; `connectedDebugAndroidTest` resta non eseguito perché genera/installa APK e il blocco APK è ancora in vigore.
- Microfase 29 resta **In attesa di verifica**; il protocollo è preparato, ma i test strumentali e le prove su telefono non sono stati eseguiti.


## Audit e correzione archivio documenti — 24 novembre 2026
- Audit statico di `LocalDocumentRepository` ha rilevato che `list()` ignorava gli archivi illeggibili (`mapNotNull`/`runCatching`) e usava una nuova chiave Keystore in lettura. In caso di chiave mancante i documenti potevano sparire dall'interfaccia e restare irrecuperabili con una chiave appena creata.
- Corretto: la lettura usa esclusivamente la chiave Keystore già esistente; un archivio illeggibile interrompe il caricamento con errore esplicito senza cancellare o nascondere i file. Nuovi import non creano una chiave sostitutiva se esistono già archivi.
- Corretto il recupero AtomicFile: `list()` considera anche backup `.enc.bak` e legge tramite `AtomicFile.openRead()`, consentendo il ripristino del backup dopo scrittura interrotta.
- La UI carica l'archivio su dispatcher IO e mostra l'errore di recupero invece di fallire in composizione. La cancellazione verifica che il file appartenga alla directory privata e corrisponda all'ID del documento.
- Aggiunti `LocalDocumentRepositoryInstrumentedTest` per lettura cifrata, backup-only, chiave mancante, archivio corrotto e rifiuto di path esterni. Sono test Android strumentali predisposti, **non eseguiti**: nessun APK di test generato/installato.
- Backend CI [45288625663](https://github.com/damianoavvocato-star/SuperIA/actions/runs/45288625663) sul commit `78f1d9e`: SUCCESS. Android unit CI sui commit successivi e backend CI recenti sono in coda/in corso al momento dell'aggiornamento; vedere [run Android 45288717504](https://github.com/damianoavvocato-star/SuperIA/actions/runs/45288717504) e [run Backend 45288717639](https://github.com/damianoavvocato-star/SuperIA/actions/runs/45288717639).
- Microfase 30 resta **parziale/in attesa di verifica runtime**: i test strumentali e OCR/import/export reali su dispositivo non sono stati eseguiti. Microfase 29 e gate 36 invariati.


### Autorizzazione test APK temporanei e avvio collaudo microfase 29 — 24 novembre 2026
- Su esplicita autorizzazione dell'utente, revocato il divieto limitatamente alla generazione/installazione di APK debug temporanei in CI per i test strumentali. Resta vietata la build release e la distribuzione dell'APK finale prima del gate 36.
- Aggiunta ProcessRestartRecoveryInstrumentedTest: due invocazioni separate verificano scrittura e lettura della cronologia pendente, request UUID, payload immutabile e memoria progetto.
- Aggiornato .github/workflows/android-build.yml: job JVM invariato; aggiunto job con emulatore Android API 35 che esegue i test strumentali di chat/documenti, poi il test di scrittura, adb shell am force-stop e il test di recupero in una nuova invocazione.
- Commit test 3b5c43b4b48df0d3652c0863d7584da5987f4186; commit workflow 22b54c6c2c75c530004d4d80ac0011481949538a.
- Run Android sul workflow aggiornato: [45289452674](https://github.com/damianoavvocato-star/SuperIA/actions/runs/45289452674), in esecuzione al momento dell'aggiornamento. Run JVM separata [45289429271](https://github.com/damianoavvocato-star/SuperIA/actions/runs/45289429271), in esecuzione.
- Fino all'esito delle run non dichiarare superati i test strumentali. La prova su telefono fisico, Wi-Fi/rete mobile e riavvio dispositivo resta distinta e non viene simulata dall'emulatore.


## Aggiornamento CI e documentazione — 24 novembre 2026
- Allineato `docs/DEVICE_SMOKE_TEST.md`: la precedente frase che vietava ogni APK intermedio è stata sostituita con l'autorizzazione circoscritta per APK debug temporanei in CI/emulatore. Commit documentazione: `2328406f798179c70dd8d0df3b5aafc36f1793d9`.
- Run Android [45289452674](https://github.com/damianoavvocato-star/SuperIA/actions/runs/45289452674), tentativo rilanciato: job `android-unit-tests` **SUCCESS**; job `android-instrumented-tests` ancora **IN_PROGRESS** all'ultimo controllo, step emulatore/test in esecuzione. Il recupero log GitHub ha restituito 404 BlobNotFound; non è quindi disponibile il dettaglio dei test in corso.
- Non conteggiare ancora la sequenza instrumented/process-restart come superata. Microfase 29 resta aperta; microfase 30 resta in attesa di verifica runtime. Nessuna prova su telefono fisico è stata eseguita. Nessun APK release, distribuzione, deploy, provider o servizio esterno è stato attivato.


### Correzione controllo process-death CI — 24 novembre 2026
- Corretto il controllo successivo a `adb shell am force-stop`: ora verifica la presenza di un PID numerico con `grep`, evitando il parsing CRLF fragile della precedente pipeline `tr`.
- Commit: `96c867ef84ec120eeccde3794de5121bcdc37265`.
- Backend CI [45403971830](https://github.com/damianoavvocato-star/SuperIA/actions/runs/45403971830): **SUCCESS**.
- Backend CI [45403894403](https://github.com/damianoavvocato-star/SuperIA/actions/runs/45403894403): **SUCCESS**.
- Android CI [45404458992](https://github.com/damianoavvocato-star/SuperIA/actions/runs/45404458992): **IN_PROGRESS** al controllo; entrambi i job erano in preparazione Gradle, test strumentali non ancora iniziati.
- La precedente run Android [45289452674](https://github.com/damianoavvocato-star/SuperIA/actions/runs/45289452674) risulta ancora bloccata nello step emulator/test; log non disponibili (404 BlobNotFound). Non conteggiare come successo.
- Microfase 29 aperta; microfase 30 in attesa di verifica runtime; nessun test su telefono fisico, release APK o servizio esterno.


### Aggiornamento 24 novembre 2026 — prima esecuzione test strumentali 29–30
- Commit CI esaminato: `783637a9b2877bcf3ebe94b31d8aad507d1a6744`.
- Android JVM: job `android-unit-tests` **SUCCESS**.
- Emulator API 35: job `android-instrumented-tests` **FAILURE**. Il report XML indica **0 test eseguiti** e `Instrumentation run failed due to Process crashed`; non è quindi un fallimento di asserzioni e non prova né smentisce il comportamento delle classi sotto test.
- Diagnostica caricata come artifact GitHub Actions `android-instrumented-test-reports` (ID `14939369301`). Il log UTP conferma installazione dei due APK debug temporanei e crash del processo instrumentation; non contiene lo stack trace nativo/Java necessario per attribuire la causa.
- Commit `c6a7bba04e9a49a3b58045690f2cb27bc93d02e1`: il workflow ora raccoglie logcat, stato instrumentation e lista dei runner installati in caso di crash e li allega all'artifact. In attesa della nuova run per identificare la causa.
- Micro-fasi 29 e 30 **restano aperte**: nessun test strumentale è ancora stato eseguito con esito verificabile. Nessun test su telefono fisico, nessuna build release o distribuzione.


### Correzione workflow emulatore — 24 novembre 2026
- Esaminati i log completi della run Android [45483033138](https://github.com/damianoavvocato-star/SuperIA/actions/runs/45483033138): il runner emulatore si avvia correttamente, ma lo script si interrompe prima di Gradle con errore shell `Syntax error: end of file unexpected (expecting "}")` sulla definizione di funzione `run_instrumented_tests()`.
- Causa identificata: l'azione emulator-runner esegue le righe dello script tramite invocazioni shell separate; la definizione multilinea della funzione non persiste tra le invocazioni. Nessun test strumentale è stato eseguito in questa run; l'artifact contiene solo la lista instrumentation vuota.
- Corretto il workflow eliminando la funzione e rendendo ogni chiamata Gradle e la relativa raccolta diagnostica un singolo comando shell. Il controllo force-stop resta separato.
- Commit fix: `a3302498c9b460f3a334ab0d24e4e157c980d701`. Nuova run automatica da verificare.
- Android JVM: **SUCCESS**; backend: **SUCCESS**. Micro-fasi 29 e 30 restano aperte: nessuna prova strumentale completata. Nessun test su telefono fisico, nessuna build release/distribuzione e nessun servizio esterno attivato.


## Aggiornamento hosting — 24 novembre 2026
- Verificata la struttura effettiva del backend: `services/api/index.py` esporta già l'istanza FastAPI `app`; `services/api/requirements.txt` dichiara le dipendenze runtime e il test `test_vercel_entrypoint.py` controlla l'entrypoint.
- Le istruzioni ufficiali Vercel confermano che `index.py` è un entrypoint FastAPI riconosciuto; con Root Directory `services/api` non serve creare un wrapper aggiuntivo o un `vercel.json` catch-all.
- Aggiunta checklist di configurazione Preview, variabili server-side, test health/readiness, SSE, PostgreSQL e firewall nel documento `docs/VERCEL_HOBBY_PREPARATION.md`.
- Confermato da Prisma che Free prevede 200.000 operazioni/mese, 2 GB e nessuna carta; non include backup automatici e al limite le query si fermano. Non è stato creato alcun database.
- Vercel Hobby è gratuito per uso personale ma non è stata verificata la registrazione senza carta per l'account/paese dell'utente. Questo resta un passaggio manuale obbligatorio; non fare trial Pro, non inserire carta e non effettuare deploy senza verifica.
- Nessun account, progetto Vercel, database, segreto, provider AI o deployment è stato creato/attivato. Backend online e chat Android restano non operativi.
- Microfasi backend/staging non chiuse: necessarie registrazione Hobby senza carta, import Preview, PostgreSQL, segreti, firewall rate-limit pubblicato e testato, SSE end-to-end e provider gratuito reale approvato.



### Correzione preventiva ambiente Vercel — 25 novembre 2026
- Rilevamento automatico del runtime tramite `VERCEL=1` e `VERCEL_ENV`: Production viene trattato come production, Preview come staging, anche senza `SUPERIA_ENVIRONMENT` personalizzata.
- In entrambi gli ambienti il backend rifiuta SQLite e richiede `SUPERIA_DATABASE_URL` PostgreSQL; la presenza di `SUPERIA_AUTH_DB` non consente più il fallback a storage effimero.
- In locale, fuori da Vercel, resta invariata la modalità development per SQLite.
- Commit codice: `739a9a3ae5fb16e71b96eb6192ff574525b57f80`; commit test: `9b2d19065e3a0a7fbafe00d4567cbb074437d579`; commit documentazione: `20de12c2f4c74849139f48413b5d570cd96c863d`.
- Aggiunti test per Vercel Production senza configurazione custom, Preview e PostgreSQL configurato. Esito CI non ancora verificato.
- Nessun account, database, segreto, provider o deployment è stato creato. Il pairing resta disabilitato finché non è confermato il rate limit gateway effettivo.


### Rafforzamento fail-closed Vercel — 25 novembre 2026
- Revisione del controllo precedente: la variabile di piattaforma `VERCEL=1` ora prevale sempre su `SUPERIA_ENVIRONMENT`, così un valore custom `development` non può riabilitare SQLite in Preview/Production.
- Aggiunti test specifici per downgrade tentato sia in Production sia in Preview.
- Commit logica: `b290eb875dfb633acbb67393590fd76924c3fba0`; commit test: `c30e5ff5c076ba66b5d0a8412ddfc2185d446156`.
- Stato CI non verificabile tramite i controlli disponibili al momento; non dichiarare i test superati finché GitHub Actions non mostra un'esecuzione completata.


### Isolamento dei test Vercel — 25 novembre 2026
- Il fixture helper dei test rimuove anche `VERCEL` e `VERCEL_ENV` prima di impostare i valori specifici di ciascun test, evitando dipendenze dall'ambiente del runner.
- Commit: `2c7882ada509b686174cbfcacf2ef7bb20e23902`. Esito CI non ancora disponibile tramite i controlli consultabili.


### Hardening stato router su Vercel — 25 novembre 2026
- Audit ha rilevato che `FreeOnlyRouter` determinava l'ambiente solo da `SUPERIA_ENVIRONMENT`: una variabile custom `development` avrebbe potuto consentire `SUPERIA_ROUTER_STATE_DB=/tmp/...` anche su Vercel.
- Corretto: `VERCEL=1` prevale sempre; Preview è staging e Production è production. PostgreSQL è richiesto anche per lo stato del router; nessun fallback SQLite temporaneo in quei runtime.
- Test aggiunti: Preview/Production senza PostgreSQL e Production con override development ma stato router SQLite vengono rifiutati.
- Codice: `ca5a7e9c6b1a575e370ba3c332a72358e441a725`; test: `e44d38af7535778664ab615e943b7ad819d3077e`. CI da verificare.


### Verifica backend — idempotenza concorrente e hardening SSE — 25 novembre 2026
- Run Backend tests [45650079235](https://github.com/damianoavvocato-star/SuperIA/actions/runs/45650079235): **SUCCESS**. La suite completa ha verificato il claim concorrente: due chiamate simultanee con lo stesso dispositivo/ID producono un solo lease `claimed` e un risultato `processing`.
- Correzione del test introdotta nel commit `e3cea74238fb2b11e250f45175f2fc0092033406`; non sono stati modificati i vincoli di produzione.
- Hardening SSE: commit codice `0446d0dcdfc2c2f009fd1fb8ac465e25994a8c83`; commit test `b137a8601bfd4b1cd394a485719253900876e7ea`.
- Il backend ora accetta soltanto i nomi evento `delta` e `done`; un evento provider non previsto viene trattato come errore retryable. Dopo `done` interrompe il consumo dello stream e chiude l'iteratore, senza elaborare eventi successivi.
- Run Backend tests [45687252959](https://github.com/damianoavvocato-star/SuperIA/actions/runs/45687252959): **SUCCESS**, inclusi i test contro event injection e dati successivi a `done`.
- Questi risultati validano la suite backend in CI, non il provider AI reale, il deploy HTTPS, il database persistente di produzione, il pairing protetto da WAF o l'esperienza Android end-to-end.
- Micro-fase 36 resta **bloccata** dai prerequisiti esterni già elencati. Microfasi Android 29–30 restano aperte per le verifiche strumentali/device non completate. Nessun APK release, provider, hosting o database esterno attivato.



### Correzione fixture SSE e verifica cancellazione stream — 25 novembre 2026
- Il test anti-iniezione SSE è stato corretto per includere un vero carattere di nuova riga nel valore evento; Backend tests [45687491112](https://github.com/damianoavvocato-star/SuperIA/actions/runs/45687491112): **SUCCESS**, suite completa superata.
- Precisazione sull'idempotenza: `test_stream_request_id_rejects_an_already_processing_duplicate` prepara un claim già in stato `processing` e verifica il rifiuto HTTP 409; separatamente, `test_concurrent_claims_only_grant_one_lease` usa `Barrier` e `ThreadPoolExecutor` per avviare due claim simultanei e verifica un solo lease `claimed` e l'altro `processing`. Il test di race reale è presente nel commit `e3cea74238fb2b11e250f45175f2fc0092033406` e nella suite Backend tests [45650079235](https://github.com/damianoavvocato-star/SuperIA): **SUCCESS**.
- Aggiunto `test_cancelled_chat_stream_releases_lease_and_closes_provider`: consuma un delta, simula la cancellazione del client durante l'attesa del provider e verifica chiusura dell'iteratore e rilascio del lease allo stato `failed`. Commit test: `e82ec2fb5e5b727c9f97f2bbe8ddda976b79acb8`; commit di chiarimento asserzioni: `8ae3322f7a5a91c927b487a661cd4062d6132aab`.
- La verifica CI del nuovo test di cancellazione è in attesa di un riscontro GitHub Actions consultabile; non dichiarare il test superato fino al completamento del workflow.
- I test backend in CI non dimostrano ancora pairing pubblico, provider AI reale, PostgreSQL di produzione, deploy HTTPS o chat Android end-to-end. Gate 36 resta bloccato dai prerequisiti esterni; microfasi Android 29–30 restano aperte per i test strumentali non completati. Nessun APK release, servizio esterno, database o provider è stato attivato.

- Estensione successiva del test di cancellazione: dopo aver verificato `failed` e chiusura dell'iteratore, il test prova a reclamare immediatamente lo stesso `request_id` con lo stesso payload e verifica un nuovo lease. Commit: `5c228d2a392335b7d45fcfeb8662dd9d300e2d88`. Il wrapper GitHub disponibile non espone l'elenco completo dei workflow push; lo stato CI di questo commit non è stato quindi confermato e resta da verificare dalla pagina Actions.


## Nuova funzionalità approvata — chat multiple, progetti separati e cancellazione completa — 25 novembre 2026
- L'utente ha approvato la possibilità di creare più chat/progetti indipendenti, passare da un progetto all'altro e conservare separatamente cronologia, memoria, documenti e file.
- Requisito di eliminazione: cancellare definitivamente i dati della chat e gli output attribuiti ad essa, incluse copie private dell'app e copie esportate nella Galleria quando Android consente la rimozione.
- Specifica dettagliata aggiunta in `docs/MULTI_CHAT_PROJECTS_AND_DELETION_PLAN.md` (commit `0a2d38de32cf2cdc701d81e4dd920d09939eb7bc`).
- Vincoli Android: le copie in MediaStore create da SuperIA saranno tracciate per chat; se il sistema richiede consenso, la cancellazione attende il dialogo Android. Non si eliminano file preesistenti/importati o copie esterne non più controllabili; gli esiti parziali devono essere espliciti.
- Audit iniziale: l'archivio corrente `ChatHistoryStore` conserva una sola cronologia cifrata e una memoria progetto globale; `LocalDocumentRepository` conserva documenti in un archivio privato condiviso. Non esiste ancora un'associazione per chat ID sufficiente per cancellare selettivamente.
- Stato: **specifica approvata, implementazione da avviare**. Prossimo passo: audit completo delle dipendenze di persistenza/UI, poi modello multi-chat cifrato con migrazione legacy atomica. Nessun test nuovo eseguito, nessun APK, deploy, provider o servizio esterno attivato.


### Audit iniziale multi-chat e cancellazione — 25 novembre 2026
- Verificati staticamente `ChatHistoryStore.kt`, `AssistantChatPanel.kt`, `LocalDocumentRepository.kt` e `MainActivity.kt`.
- Confermato: una sola cronologia cifrata `conversation_history.enc`, una sola memoria globale `project_memory.enc`, documenti condivisi in `filesDir/documents`, UI senza elenco conversazioni né ID chat.
- Il pulsante attuale `Svuota` elimina soltanto la cronologia globale, non è ancora una cancellazione completa chat/progetto.
- L'import documenti conserva una copia cifrata globale e la UI la rende consultabile nelle chat successive; non attribuire retroattivamente tali file a una nuova chat né cancellarli automaticamente.
- L'esportazione TXT usa un URI scelto dall'utente e non è attualmente tracciata; non dichiarare che SuperIA possa cancellare copie esterne già esportate.
- Audit dettagliato: `docs/MULTI_CHAT_INITIAL_AUDIT_2026-11-25.md` (commit `0d1b7036856f204ed3bec9a0782940c67ec3ed94`).
- Prossimo step implementativo: progettare/aggiungere archivio cifrato multi-chat con migrazione legacy atomica, preservando memoria e richieste pendenti. Nessuna modifica runtime né test sono stati eseguiti in questo audit.
# Registro operativo delle fasi — SuperIA

Aggiornato: 25 novembre 2026
Ambito: esclusivamente il repository SuperIA. Questo registro separa codice presente, test CI, collaudo reale e rilascio.

## Regole inderogabili
- SuperIA deve restare gratuita: niente pagamenti, carte, ricariche, acquisti, overage fatturabili o fallback a pagamento.
- I crediti gratuiti dei provider sono ammessi anche se espressi in valuta o token; quando terminano si passa a un provider gratuito approvato oppure si interrompe il servizio senza addebiti.
- Non creare account multipli né ruotare chiavi per aggirare i termini dei fornitori.
- Le chiavi dei provider restano esclusivamente sul backend.
- Inferenza AI esclusivamente online. Gemma/LiteRT-LM e il runtime locale sono stati rimossi dal progetto Android.
- Cronologia e memoria di progetto restano cifrate localmente; al backend si invia soltanto il contesto necessario.
- SuperIA resta indipendente da Editore Foto e Video IA e Imperium_Italia.
- Nota storica: il 24 novembre 2026 era stata autorizzata un'eccezione limitata per APK debug temporanei in CI; tale eccezione è stata revocata il 30 novembre e non è più valida.

## Stato generale verificato
- Repository: https://github.com/damianoavvocato-star/SuperIA, branch predefinito main.
- Android: client HTTPS, chat, pairing individuale, token cifrato tramite Android Keystore, cronologia cifrata, memoria di progetto, ricostruzione del contesto e funzioni documentali presenti nel codice.
- Backend: prototipo FastAPI, autenticazione per dispositivo, pairing, revoca, endpoint chat e stato provider; non è pubblicato in produzione.
- Provider: router free-only presente, provider disabilitati per default; nessun provider di produzione è stato attivato o verificato su account reale.
- Hosting e database: nessun servizio di produzione creato o collegato; i candidati gratuiti restano da verificare prima della registrazione.
- CI Android: workflow con job JVM testDebugUnitTest e job strumentale su emulatore API 35. Il secondo può assemblare/installare soltanto APK debug temporanei non firmati per prove; non carica né distribuisce APK.
- Non dichiarare un esito CI successivo a tale modifica senza una run verificata. Nessun APK va prodotto durante il completamento della chat online.

## Stato delle 16 fasi

| Fase | Ambito | Stato attuale | Lavoro residuo / criterio di chiusura |
|---|---|---|---|
| 0 | Inventario e progettazione | Documentazione presente, audit incompleto | Verificare individualmente le 182 IA: termini, licenze, prezzi, disponibilità, API e alternative; il catalogo non equivale a integrazione. |
| 1 | Fondamenta Android e connessioni | Parziale | Completare configurazione, pairing/connessione reali, gestione dispositivi e test su hardware. Il pairing backend richiede rate limiting IP effettivo sul gateway/WAF. |
| 2 | Motore AI e chat | Parziale, online-only | Completare e collaudare conversazione multi-turno, streaming, errori, retry, failover, quota esaurita, continuità del contesto e ripresa dopo riavvio. |
| 3 | Documenti e conoscenza | Primo incremento presente | Test pratici PDF/DOCX/TXT/CSV, OCR, archivio cifrato, recupero, citazioni e limiti; migliorare retrieval dove necessario. |
| 4 | Ricerca, navigazione e traduzione | Non integrata nell'app | Ricerca web esplicita, analisi link, estrazione contenuti, traduzione e citazioni. |
| 5 | Immagini e grafica | Non implementata | Pipeline generazione/modifica, OCR immagini e verifica licenze/costi. |
| 6 | Video | Non implementata | Import, montaggio, sottotitoli, trascrizione, traduzione e rendering. |
| 7 | Audio, voce e musica | Non implementata | STT/TTS, pulizia, doppiaggio e gestione dei diritti/consensi. |
| 8 | Programmazione e GitHub | Non integrata come funzione prodotto | Agente coding controllato, diff, branch, commit, issue/PR e test con approvazioni. |
| 9 | Produttività e dati | Non implementata | Documenti, fogli, presentazioni, CSV, formule, grafici e database. |
| 10 | Agenti e automazioni | Non implementata | Workflow multi-step, pianificazione, ripresa, audit e conferme per azioni sensibili. |
| 11 | Aree professionali | Non implementata | Moduli specialistici con fonti, limiti e verifiche specifiche. |
| 12 | Ecosistema modelli/componenti | Registry documentale | Gestione operativa di componenti, versioni, dipendenze, licenze e compatibilità. |
| 13 | App unica e interfacce | UI Android di base | Completare interfaccia unificata, conversazione persistente, progetti, accessibilità e gestione dispositivi. |
| 14 | Privacy e sicurezza | Protezioni parziali | Threat model, rate limiting, retention, export/cancellazione, isolamento, minimizzazione log e test di sicurezza. |
| 15 | Collaudo e distribuzione | Non chiusa; APK bloccato | Test unitari/integrati, prove su telefoni reali, sicurezza, prestazioni e verifica online end-to-end. Solo dopo autorizzare l'unica build APK definitiva. |

## Chat online: checklist obbligatoria prima dell'APK
1. Backend HTTPS pubblicato su hosting gratuito verificato, senza carta, pagamenti o overage.
2. Database persistente configurato e verificato; niente stato di produzione su filesystem temporanei come /tmp.
3. Rate limiting IP reale sul gateway/WAF prima di abilitare il pairing pubblico.
4. Pairing individuale, token cifrato sul dispositivo, hash lato server, scadenza e revoca testati.
5. Almeno un provider AI gratuito verificato su account reale; chiavi solo server-side.
6. Rotazione tra provider gratuiti con cooldown, hard-stop e nessun fallback a pagamento.
7. Streaming della risposta, timeout, errori HTTP, retry e ripresa delle richieste interrotte verificati.
8. Conversazione multi-turno con cronologia, memoria e documenti; contesto pertinente senza inviare tutta la cronologia.
9. Quota esaurita, provider indisponibile, rete assente, riavvio backend e database testati.
10. Privacy: minimizzazione dati/log, retention, revoca dispositivo, export/cancellazione e segreti verificati.
11. Test end-to-end completati su backend e dispositivi Android reali.
12. Documentazione aggiornata e tutti i gate superati.

Finché anche un solo punto obbligatorio resta aperto, non generare né distribuire l'APK definitivo. Non sono consentiti APK debug, release o distribuzione prima del completamento della chat online.

## Sicurezza del backend
- SUPERIA_PAIRING_EDGE_RATE_LIMIT_CONFIRMED=true è soltanto un gate di configurazione: non implementa il rate limiting. Non abilitarlo in produzione finché la protezione effettiva non è configurata e provata sul gateway/WAF.
- /health verifica la disponibilità del processo, non quella dei provider o la piena operatività.
- Il backend non deve esporre chiavi, token o dettagli sensibili di configurazione.
- PostgreSQL persistente è necessario per lo stato condiviso di produzione; SQLite su /tmp è ammesso soltanto per test/sviluppo.
- Non attivare provider o servizi hosting finché gratuità, assenza di carta, assenza di billing automatico e hard-stop non sono verificati.

## Criteri di aggiornamento
- Registrare commit, run CI, test report e dispositivo per ogni verifica.
- Distinguere sempre codice presente, test CI superato, test reale superato e funzione pronta.
- Non attribuire percentuali globali arbitrarie alle fasi.
- Non dichiarare un servizio online operativo finché non è pubblicato e testato.
- Non generare APK release né distribuire build. Le precedenti autorizzazioni per APK debug temporanei sono revocate dal 30 novembre 2026.

## Aggiornamento 21 novembre 2026 — streaming chat
- Backend: endpoint SSE autenticato `/api/v1/chat/stream` aggiunto.
- Router: parsing dei delta OpenAI-compatible; failover limitato alla fase precedente al primo token; niente cambio silenzioso dopo output parziale.
- Android: client SSE e aggiornamento progressivo della risposta nella chat unica; salvataggio del testo parziale in caso di errore.
- Test: aggiunti test backend e Android. Esito CI ancora non verificato; test end-to-end con provider reale, cancellazione di rete e ripresa completa restano aperti.
- Questa funzione è quindi **implementata a livello iniziale, non ancora validata**. Non sblocca la generazione dell'APK.

- Ulteriore protezione Android: la cancellazione della coroutine chiude la connessione HTTP sottostante; aggiunto test backend che impedisce il failover dopo l'emissione di un frammento.

- Il comando di ripresa conserva nella cronologia il testo parziale già mostrato, ma lo esclude dal contesto della nuova generazione per evitare che venga ripetuto come risposta completa.


- Persistenza durante lo streaming: Android salva snapshot cifrati della conversazione a intervalli limitati (circa 900 ms), con scritture serializzate e controllo versione per impedire che uno snapshot più vecchio sovrascriva uno più recente. Al termine viene forzato un salvataggio completo; in caso di errore/cancellazione resta attivo il salvataggio di recupero già esistente.
- Limite noto: il server non dispone ancora di un registro persistente di idempotenza per richiesta. Un retry dopo perdita della connessione può quindi avviare una nuova generazione, non riprendere quella precedente. Non dichiarare garantita l'esecuzione exactly-once finché request ID, stato e risposta non sono registrati atomicamente nel database persistente condiviso.


## Aggiornamento — identificativi e deduplicazione richieste chat
- Ogni nuovo messaggio Android riceve un UUID stabile, conservato insieme al messaggio nell'archivio cifrato. Il retry riutilizza lo stesso UUID; se recupera una vecchia richiesta senza ID, assegna e salva l'ID prima di inviare.
- Il backend associa ogni richiesta all'ID dispositivo autenticato e salva hash del payload, stato e risposta completata nel database condiviso configurato. La stessa coppia dispositivo/ID con payload differente viene rifiutata (HTTP 409); una richiesta già in elaborazione viene rifiutata (HTTP 409); una richiesta completata viene riprodotta dal registro senza invocare nuovamente il provider.
- Gli errori prima del completamento rendono la richiesta riprovabile; i record in elaborazione hanno una lease di 30 minuti e il recupero della lease usa un aggiornamento condizionale atomico.
- Test backend aggiunti per replay senza seconda chiamata al provider, conflitto di payload e isolamento tra dispositivi. Esito CI non ancora verificato.
- Limite distribuito: questa protezione evita la duplicazione dopo che la risposta completata è stata registrata e blocca i duplicati durante l'elaborazione. Non può garantire exactly-once nel caso estremo in cui il provider abbia già generato la risposta ma il processo server si interrompa prima di registrarla nel database. La ripresa dello stream non riparte dal token interrotto: ritenta la richiesta con lo stesso ID.
- Il registro usa lo stesso database configurato per l'autenticazione. Per produzione deve essere PostgreSQL persistente e condiviso tra tutte le istanze; SQLite locale resta soltanto per sviluppo/test.

- Privacy del registro richieste: le risposte salvate per il replay sono cifrate lato applicazione con AES-256-GCM. Il backend richiede il segreto stabile `SUPERIA_CHAT_IDEMPOTENCY_KEY`; deve essere generato casualmente, custodito solo nel secret manager del backend e condiviso tra le istanze. Non inserirlo nell'app Android, nel repository o nei log. Se manca, l'endpoint con request ID fallisce chiuso con HTTP 503. La rotazione della chiave richiede una procedura di ricifratura dei record esistenti, altrimenti il replay dei record precedenti non sarà decifrabile.

- È stato aggiunto anche un test d'integrazione PostgreSQL che verifica claim, rifiuto del duplicato in elaborazione, completamento e replay della risposta decifrata; il workflow backend dispone già di un servizio PostgreSQL effimero. Il risultato della nuova run CI non è ancora verificabile da qui.


### Aggiornamento — fencing delle richieste chat
- Ogni claim nuovo, recupero di lease scaduta o retry di richiesta fallita assegna un token di proprietà distinto.
- Le operazioni di rinnovo, completamento e fallimento richiedono il token corrente; un worker precedente non può modificare lo stato dopo che un altro worker ha recuperato la richiesta.
- Migrazione compatibile del registro esistente: aggiunta della colonna lease_token sia per SQLite sia per PostgreSQL, senza cancellare risposte cifrate.
- Corretto il primo inserimento: se l'INSERT crea il record, claim_chat_request restituisce immediatamente claimed. Il duplicato simultaneo resta processing.
- Test aggiunti per proprietario precedente, token nuovo, completamento protetto e migrazione di un database SQLite preesistente.
- Stato: codice e test aggiunti al repository; esecuzione CI e verifica PostgreSQL reale ancora non confermate. Non dichiarare la funzione validata end-to-end.


### Verifica CI — 23 novembre 2026
- GitHub Actions Backend tests, run **577**, commit `036a2be916c7828be6c492d43b6b37fcc1dcacd3`: **success**.
- Esito: **60 test superati**, 1 warning, nessun test fallito.
- La run comprende il test PostgreSQL del registro richieste e i test backend di streaming, deduplicazione, recupero lease e fencing token.
- Il precedente run 576 aveva 59 test superati e un test router fallito per newline letterali errati nel fixture SSE; fixture corretto e run 577 superata.
- Questa è una verifica CI backend, non un collaudo end-to-end con provider reale o dispositivo Android. Il blocco APK resta attivo.

### Verifica Android — ripresa dopo chiusura/riapertura
- Aggiunti due test strumentali per l'archivio cifrato: il primo ricrea ChatHistoryStore e verifica che una richiesta pendente conservi lo stesso requestId; il secondo verifica la compatibilità con una vecchia richiesta pendente senza requestId e la sua successiva migrazione.
- Commit test: `978c82fe5b4f9f252abc462bd2925e4f5a7d162e`.
- Stato: test aggiunti, **non eseguiti**. Il workflow corrente esegue test unitari Android e non avvia test strumentali sul dispositivo/emulatore. Serve un successivo collaudo Android dedicato, senza produrre o distribuire APK intermedi.
- La ripresa manuale resta necessaria dopo la riapertura; l'app non riparte automaticamente a generare per evitare invii inattesi e duplicazioni.
- Nessun APK generato.

### Miglioramento ripresa rete e diagnostica errori HTTP — 23 novembre 2026
- Il client Android valida localmente che il requestId dello streaming sia un UUID prima di aprire la connessione, evitando richieste che il backend rifiuterebbe.
- Aggiunta diagnostica specifica per HTTP 401 (riassociazione), 409 (richiesta già in elaborazione/conflitto), 429 (attendere il limite) e 5xx/503 (indisponibilità temporanea e provider gratuiti non pronti).
- L'interfaccia mantiene la richiesta pendente e il testo parziale in cronologia cifrata in caso di errore; il recupero continua a usare lo stesso requestId.
- Aggiunto test unitario per rifiutare un requestId malformato prima di aprire la rete.
- Commit codice: `d59a7f462766c71b2899e2e9da2af6378128fdda`; commit test: `8ca78906102ae74b4612d1d7e1cc5ea51a789ff1`.
- Stato: modifiche e test aggiunti; CI Android non verificata per questi commit. Non è stato eseguito un test end-to-end con rete intermittente e provider reale.
- Nessun APK generato o distribuito.


## Aggiornamento 23 novembre 2026 — heartbeat SSE
- Backend: lo stream chat invia commenti SSE `: keep-alive` ogni 15 secondi mentre il provider non produce nuovi eventi; i commenti non diventano delta e non modificano la risposta visualizzata.
- Durante l'attesa viene rinnovata anche la lease della richiesta idempotente, evitando che una generazione lenta venga recuperata da un secondo worker solo perché non ha ancora prodotto token.
- La lettura asincrona del provider resta pendente tra gli heartbeat; alla chiusura/cancellazione dello stream il task pendente viene cancellato e l'iteratore viene chiuso.
- Aggiunto test backend con provider simulato lento: verifica heartbeat, delta finale, evento done e singola invocazione del provider.
- Esito CI da verificare; il test non è dichiarato superato finché GitHub Actions non termina con successo.
- Nessun APK generato. Hosting, provider reale, PostgreSQL di produzione e collaudo su telefono restano non configurati/non verificati.

### Fase 1 — hardening test client Android (23 novembre 2026)
- Estesa la suite OnlineAssistantClientTest con verifiche pre-rete per lo streaming: rifiuto di endpoint HTTPS contenenti query string, credenziali nell'URL o frammenti, e rifiuto di prompt vuoti.
- Commit test: 045a619b092d93b4da8f132ae3f6479b0f45cc96.
- La modifica al percorso android/** attiva il workflow Android unit tests su push a main; l'esito deve essere controllato prima di considerare verificata la suite.
- La Fase 1 resta aperta: pairing e connessione su backend HTTPS pubblicato, rate limiting effettivo sul gateway/WAF e prova su dispositivo fisico non sono ancora eseguibili perché l'infrastruttura di produzione non è stata configurata. Nessun APK creato.


## Piano dettagliato in 50 micro-fasi — 23 novembre 2026

Il lavoro operativo viene ora suddiviso in 50 micro-fasi numerate, ognuna con criterio di accettazione, stato iniziale e dipendenze. Consultare [docs/MASTER_MICRO_PHASE_PLAN.md](MASTER_MICRO_PHASE_PLAN.md). Le 16 fasi macro restano la mappa generale; le 50 micro-fasi sono l'unità di esecuzione e verifica. Si procede una micro-fase alla volta. Il gate chat online è la micro-fase 36; il blocco APK resta attivo fino al suo superamento e alla verifica completa dei requisiti.

Audit repository del 23 novembre 2026: è presente soltanto il branch `main`; la ricerca pull request non ha restituito PR nel repository. Non sono stati creati rami aggiuntivi.


## Micro-fase 01 completata — 23 novembre 2026

Inventario verificato: 182 record numerati da 1 a 182. La policy online-only è stata applicata all'audit strutturato; 16 riferimenti a inferenza LLM locale sono stati sostituiti e i documenti/matrice storici sono stati marcati come superati dove in conflitto. Il registro componenti marca Ollama e llama.cpp come non integrabili per inferenza. Questo completamento è documentale e strutturale: non certifica termini, prezzi, quote, licenze, provider o hardware dei servizi nominati. L'audit dei provider effettivamente candidati resta nella micro-fase 19.

Commit di riferimento: audit `c3815b8`, matrice `585a2c9`, analisi `08cdd38`, registro `cea44df`.


## Micro-fase 02 completata — 23 novembre 2026

Consolidata la policy online-only: le proposte local-first/local LLM presenti in ROADMAP, decisioni Fase 0 e architettura Android sono marcate come storiche; il registro modelli locali è disattivato come fonte di candidati per l'inferenza corrente. Nessun modello locale deve essere scaricato o integrato. Le elaborazioni non-LLM locali restano valutabili. Verifica documentale, non runtime.


## Micro-fase 03 completata — 23 novembre 2026

Audit statico repository/branch/cronologia/workflow/documenti registrato in [REPOSITORY_AUDIT_2026-11-23.md](REPOSITORY_AUDIT_2026-11-23.md). Branch unico `main`, zero PR. README allineati a SSE; documentazione legacy su token condiviso e prototipo web marcata storica; registry Android online-only. I residui legacy web/Ollama e route non-streaming sono documentati ma non cancellati senza micro-fase specifica e test. Backend CI run 605 SUCCESS sul commit precedente a questo audit; non è CI Android né E2E.


## Allineamento al piano 50 micro-fasi — 23 novembre 2026
Il presente tracker contiene anche una vista macro storica delle 16 fasi. Per la sequenza operativa corrente e lo stato delle singole unità fa fede [MASTER_MICRO_PHASE_PLAN.md](MASTER_MICRO_PHASE_PLAN.md). Stato micro-fasi: 01 Completata; 02 Completata; 03 Completata; 04 Completata; 05–50 secondo gli stati registrati nel piano. La dicitura nelle sezioni macro che riporta streaming o client come mancanti va letta come fotografia storica: il client Android usa POST /api/v1/chat/stream e il backend ha il primo percorso SSE, ma la verifica E2E con provider reale resta aperta.

Ultima evidenza CI backend registrata nell'audit del 23 novembre: run 605 SUCCESS sul commit d168e0b2660fedf6a4fd5a3b3c6923e2fcdcee72. Questo esito riguarda la suite backend PostgreSQL e non dimostra un deploy pubblico, un provider reale o un test Android. Nessun APK è stato generato.


### Esito micro-fase 04 — 23 novembre 2026
- README, ROADMAP, PHASE0_DECISIONS e PHASE_TRACKER aggiornati con la prevalenza del piano da 50 micro-fasi e lo stato reale della chat online.
- Le decisioni obsolete del verbale Fase 0 sono esplicitamente archiviate come storiche; la guida backend con token condiviso resta non operativa.
- I README Android e principale sono stati ricontrollati: pairing individuale, SSE, cifratura, limiti di rilascio e blocco APK sono coerenti.
- Verifica: riletti i file aggiornati da GitHub; nessun test runtime necessario per modifiche solo documentali.
- Limite: la coerenza documentale non certifica hosting, provider o chat E2E.


## Gruppo 01–07 — avanzamento autonomo (23 novembre 2026)

### Micro-fase 05 — Completata
Audit statico del client Android: [ANDROID_CLIENT_AUDIT_2026-11-23.md](ANDROID_CLIENT_AUDIT_2026-11-23.md). Verificati HTTPS, pairing, token cifrato, SSE, request ID, cancellazione, storage cifrato, memoria e limiti prompt. Resta rilevato il metodo legacy non-streaming `send()`, da rimuovere solo dopo ricerca riferimenti e test mirati. Nessun APK.

### Micro-fase 06 — Completata
GitHub Actions Android unit tests, run 222 (ID `45091390966`), commit `739f585b168b24bc817ab0cbcc49babc799ad392`: SUCCESS. Log: `gradle --no-daemon testDebugUnitTest`, task `:app:testDebugUnitTest`, BUILD SUCCESSFUL in 28s. Job esegue checkout, JDK 17, Gradle e test unitari; nessun task assemble/sign/upload APK. Evidenza CI del commit indicato; non è un test su dispositivo fisico.

### Micro-fase 07 — Completata
GitHub Actions Backend tests, run 577 (ID `45089445756`), commit `036a2be916c7828be6c492d43b6b37fcc1dcacd3`: job PostgreSQL SUCCESS; log pytest **60 passed, 1 warning in 1.31s**. Tutti gli step del job hanno conclusione success. Questa è baseline backend automatica, non test E2E con provider reale.

- Micro-fase 06 chiusa con evidenza run Android 222, job SUCCESS, comando unit-test only; nessun APK prodotto.


## Micro-fase 08 — Completata (23 novembre 2026)
Aggiunta validazione fail-closed della configurazione provider in `services/api/app/providers/free_router.py`; test per modalità globale, attestazioni, credenziali parziali, allowlist, OpenRouter e Cloudflare. Rapporto: [BACKEND_CONFIG_VALIDATION_2026-11-23.md](BACKEND_CONFIG_VALIDATION_2026-11-23.md). GitHub Actions Backend tests run 634, commit `a526d3fb69af368a16fe9a3120b7000eed6822e7`: **SUCCESS, 68 passed, 1 warning** con PostgreSQL. Le condizioni contrattuali/account reali non sono certificate dal codice e restano da verificare nella fase provider 19. Nessun APK.


## Micro-fase 09 — Completata (23 novembre 2026)
Verificati token casuali per dispositivo, hash SHA-256 lato server, UUID, TTL 90 giorni, scadenza, revoca selettiva e isolamento tra dispositivi. Test aggiunti e CI backend run 638 SUCCESS: **70 passed, 1 warning** con PostgreSQL. Rapporto: [DEVICE_AUTH_VALIDATION_2026-11-23.md](DEVICE_AUTH_VALIDATION_2026-11-23.md).

## Micro-fase 10 — In corso (23 novembre 2026)
Aggiunti test pairing per segreto server mancante, input fuori range e risposta contenente esclusivamente credenziali individuali. CI run successiva in attesa. Il flag `SUPERIA_PAIRING_EDGE_RATE_LIMIT_CONFIRMED` resta un gate e non prova il rate limiting effettivo; la protezione edge sarà verificata nella micro-fase 12. Nessun APK.


## Micro-fase 10 — Completata (23 novembre 2026)
Pairing server-side verificato: codice segreto con `hmac.compare_digest`, gate fail-closed, vincoli input, token individuale e risposta minimale. Test aggiunti. Backend CI run 639 SUCCESS: **76 passed, 1 warning**. Rapporto: [PAIRING_SECURITY_VALIDATION_2026-11-23.md](PAIRING_SECURITY_VALIDATION_2026-11-23.md). Attenzione: il flag edge non implementa il rate limiting IP; la fase 12 resta obbligatoria prima dell'esposizione pubblica.


## Micro-fase 11 — In corso (23 novembre 2026)
Aggiunti rinnovo token individuale (nuovo token, stesso device ID, vecchio token invalidato) e revoca self-service autenticata. Rotazione protetta da compare-and-swap sul token hash attuale per evitare gare tra richieste concorrenti. Android aggiunge pulsanti per rinnovare e revocare sul server; l'endpoint associato è mantenuto separato dal campo modificabile, così il Bearer token non viene inoltrato a un host digitato successivamente. Test backend e Android in esecuzione. Non segnare completata finché le run finali non sono SUCCESS. Nessun APK.


## Micro-fase 11 — Completata (23 novembre 2026)
Aggiunti rinnovo token compare-and-swap (stesso device ID, token precedente invalidato) e revoca self-service autenticata. Android integra rinnovo e revoca remota; l'endpoint associato è fissato per non inoltrare il Bearer token a un host modificato. CI backend run 661 SUCCESS: **83 passed, 1 warning**; Android run 229 SUCCESS, testDebugUnitTest, BUILD SUCCESSFUL in 36s. Rapporto: [DEVICE_TOKEN_LIFECYCLE_2026-11-23.md](DEVICE_TOKEN_LIFECYCLE_2026-11-23.md). Test su dispositivo reale ancora da svolgere alla fase 35. Nessun APK.


## Micro-fase 12 — Bloccata da dipendenza esterna (23 novembre 2026)
Preparata la regola candidata Cloudflare WAF Free: path `/api/v1/device/pair`, conteggio IP, 5 richieste/10s, block per 10s. Nessuna zone/dominio autorizzato né deploy pubblico; la documentazione Cloudflare segnala ritardo dei contatori. Il flag edge resta false. Rapporto: [EDGE_RATE_LIMIT_PREPARATION_2026-11-23.md](EDGE_RATE_LIMIT_PREPARATION_2026-11-23.md).

## Micro-fase 13 — Completata (selezione staging, non provisioning)
Selezionati Render Free Web Service (staging only) e Aiven PostgreSQL Free (test data only). EthioDeploy escluso per overage wallet; Render Postgres escluso per scadenza 30 giorni. Limiti e fonti: [FREE_STAGING_HOST_SELECTION_2026-11-23.md](FREE_STAGING_HOST_SELECTION_2026-11-23.md). Nessun account o servizio creato.

## Micro-fase 14 — Bloccata da autorizzazione esterna
Preparato `render.yaml` con piano Free, Frankfurt, autoDeploy false, health check, provider AI e pairing disabilitati; segreti solo variabili non sincronizzate nel repository. Guida: [RENDER_STAGING_DEPLOY_GUIDE.md](RENDER_STAGING_DEPLOY_GUIDE.md). Per collegare account Render/Aiven e autorizzare GitHub App serve consenso esplicito. Nessun deploy eseguito.


## Micro-fase 15 — Bloccata da provisioning esterno
Il codice ora rifiuta SQLite e filesystem temporanei in staging/production e richiede PostgreSQL condiviso per auth e router state. CI run 678: **95 passed, 1 warning**. Database esterno non creato; consenso e provisioning Aiven ancora necessari.

## Micro-fase 16 — Completata
Migrazione SQLite/PostgreSQL verificata con conteggi, digest SHA-256, destinazione non vuota, schema errato, rollback completo e sorgente senza provider_state. CI run 680: **99 passed, 1 warning** con PostgreSQL. Rapporto: [DATABASE_PERSISTENCE_AND_MIGRATION_2026-11-23.md](DATABASE_PERSISTENCE_AND_MIGRATION_2026-11-23.md).

## Micro-fase 17 — In corso
Esteso `.gitignore` per .env e segreti; aggiunto template `services/api/.env.example` senza credenziali reali e con provider disabilitati; test di redazione delle API key nelle diagnostiche. Ricerca pattern segreti noti senza match. CI finale da verificare; secret manager reale richiede deploy/consenso esterno.


## Micro-fase 17 — Bloccata da dipendenza esterna (23 novembre 2026)
Completata igiene repository: `.gitignore` esteso, template `services/api/.env.example` senza segreti, provider disabilitati, test che impedisce API key nelle diagnostiche; code search pattern segreti senza match. CI run 683: **100 passed, 1 warning**. Secret manager e rotazione produzione non configurabili senza deploy autorizzato. Rapporto: [SECRET_MANAGEMENT_BASELINE_2026-11-23.md](SECRET_MANAGEMENT_BASELINE_2026-11-23.md).


## Micro-fase 18 — Completata (23 novembre 2026)
Aggiunto `GET /api/v1/readiness` admin-only con stati sintetici process/database/device-auth/provider e nessun segreto in risposta. `/health` resta process-only. CI backend run 691: **102 passed, 1 warning**. Rapporto: [READINESS_DIAGNOSTICS_2026-11-23.md](READINESS_DIAGNOSTICS_2026-11-23.md).
Test di regressione aggiuntivo: richieste readiness senza token o con token amministrativo errato devono restituire 401 senza esporre il segreto. Backend CI run 760 sul commit `53c9a18b1f9c7f833e453c8b30560b28d4a6be40`: **SUCCESS, 116 passed, 1 warning in 1.49s**.


## Micro-fase 19 — Bloccata da verifica account-level
Audit pubblico provider aggiornato: Groq/Cloudflare candidati condizionati; OpenRouter e Gemini non approvati per chat privata; SambaNova escluso. Aggiunta attestazione `DATA_POLICY_APPROVED`, SambaNova rimosso dal router. Nessun provider abilitato; account no-card/ZDR da verificare con consenso. Rapporto: [AI_PROVIDER_FREE_TIER_AUDIT_2026-11-23.md](AI_PROVIDER_FREE_TIER_AUDIT_2026-11-23.md).

## Micro-fase 20 — Bloccata da consenso esterno
Nessun account provider o API key creati. Attivazione del primo provider reale richiede consenso e verifica account no-card/hard-stop/ZDR. Nessuna inferenza reale eseguita.

## Micro-fase 21 — Completata
Guard-rail free-only verificati: allowlist, attestazioni economiche + data policy, esclusione SambaNova, cooldown/failover 429, disabilitazione 401/402/403, cooldown 408/5xx/rete, nessun cambio provider dopo primo token, nessun fallback locale o pagato. CI backend run 705: **104 passed, 1 warning**. Rapporto: [PROVIDER_AUDIT_AND_FREE_GUARDS_2026-11-23.md](PROVIDER_AUDIT_AND_FREE_GUARDS_2026-11-23.md).


## Micro-fasi 22–28 — aggiornamento 23 novembre 2026
- 22 Completata: failover/cooldown solo tra provider free approvati, nessun fallback locale o pagato.
- 23 Completata: schema ruoli/limiti verificato; Android invia ora messaggi strutturati user/assistant separati, contesto memoria/documenti etichettato e nuovo messaggio finale. Retry conserva i ruoli. Limite client: 1–60 messaggi, 32.000 caratteri totali.
- 24 Completata: rimosse route non-streaming, root web prototype, static index, Ollama backend e metodo client send; solo SSE.
- 25 Completata: parser SSE Android testato per delta, heartbeat, done, error, troncamento ed escape JSON.
- 26 In attesa di verifica: heartbeat e lease implementati; test disconnessione reale telefono/rete ancora mancante.
- 27 Completata: idempotenza, replay cifrato, conflitto payload, lease e fencing testati su PostgreSQL CI.
- 28 In attesa di verifica: ID e pending persistono, retry usa lo stesso ID; manca test E2E kill/restart app su dispositivo.

Evidenze: backend CI run 738 **109 passed, 1 warning**; Android CI run 246 SUCCESS, BUILD SUCCESSFUL in 39s. Rapporto: [ONLINE_CHAT_ENGINE_AUDIT_2026-11-23.md](ONLINE_CHAT_ENGINE_AUDIT_2026-11-23.md).


## Micro-fasi 29–35 — aggiornamento 23 novembre 2026
- 29 In attesa: cronologia cifrata, AtomicFile, pending ID, memoria editabile/cancellabile e export TXT; instrumented tests Android presenti ma non eseguiti.
- 30 In attesa: documenti locali cifrati, BM25, fonti, contesto limitato, export testo e cancellazione; OCR e storage reali da provare.
- 31 Bloccata: account/deploy staging non autorizzati.
- 32 Bloccata: nessun provider reale o API key attivato.
- 33 Completata con test simulati: status provider, quote, rete, DB e stop no-paid; CI run 750 **110 passed, 1 warning**.
- 34 In attesa: revoca, rotazione, isolamento cross-device, input oversized, segreti e concorrenza testati; rate limit WAF mancante.
- 35 Bloccata: test fisico Android richiede backend/provider e telefono.

Rapporto: [CONVERSATION_AND_DOCUMENTS_VALIDATION_2026-11-23.md](CONVERSATION_AND_DOCUMENTS_VALIDATION_2026-11-23.md).


## Micro-fase 36 — Gate finale chat online — BLOCCATO (23 novembre 2026)
Non soddisfatti: backend HTTPS pubblico, database PostgreSQL persistente, WAF IP rate limit reale, provider free account-level, secret manager e test E2E su telefono reale. Nessun APK autorizzato o generato. Fasi 37–50 in attesa del gate. Rapporto: [ONLINE_CHAT_FINAL_GATE_2026-11-23.md](ONLINE_CHAT_FINAL_GATE_2026-11-23.md).

## Riepilogo stato piano — 23 novembre 2026
21/50 micro-fasi completate (42%); 10 bloccate da dipendenze esterne; 5 in attesa di verifica pratica; 14 non iniziate (fasi 37–50). Le fasi completate sono supportate da test/documenti/commit indicati nei rapporti; nessun completamento è attribuito a deploy o provider reali non eseguiti.


## Aggiornamento micro-fase 34 — 23 novembre 2026
Aggiunto test di regressione pairing: valori non confermati del flag edge, header proxy falsificati, nessuna emissione token, risposta 503 senza segreto. Backend CI run 45119185491: **115 passed, 1 warning in 1.52s**, SUCCESS. La fase 34 resta in attesa della protezione WAF/gateway reale (micro-fase 12); il gate edge non va abilitato. Rapporto: [SECURITY_PAIRING_ANTI_SPOOFING_TEST_2026-11-23.md](SECURITY_PAIRING_ANTI_SPOOFING_TEST_2026-11-23.md).


### Micro-fase 23 — aggiornamento contratto multi-turno — 23 novembre 2026
Il client Android non appiattisce più la cronologia in un singolo messaggio user: invia array JSON con ruoli originali, contesto memoria/documenti separato e messaggio utente finale. Stesso comportamento per il retry. Test unitari coprono ruoli, budget totale, memoria/documenti e rifiuto di ruolo non supportato. È stato aggiunto anche il rifiuto esplicito di ruoli inattesi nella cronologia cifrata: nessun ruolo sconosciuto viene convertito silenziosamente in `user`. Backend CI [run 771](https://github.com/damianoavvocato-star/SuperIA/actions/runs/45119737059): **116 passed, 1 warning**. Android CI [run 259](https://github.com/damianoavvocato-star/SuperIA/actions/runs/45119737107): **SUCCESS**, BUILD SUCCESSFUL in 36s. Fase 23 completata senza il precedente limite noto. Nessun APK.


### Micro-fase 23 — validazione ruoli della cronologia persistita — 23 novembre 2026
Il builder Android rifiuta ora ruoli storici diversi da `user` e `assistant`, invece di reinterpretarli silenziosamente come messaggi utente. Test Android [run 261](https://github.com/damianoavvocato-star/SuperIA/actions/runs/45124275214): **SUCCESS**, `testDebugUnitTest`, BUILD SUCCESSFUL. Test backend [run 776](https://github.com/damianoavvocato-star/SuperIA/actions/runs/45124275144): **116 passed, 1 warning**. Il workflow Android continua a eseguire soltanto test unitari, nessun APK.


### Micro-fase 29 — hardening validazione archivio cronologia — 23 novembre 2026
Aggiunta validazione condivisa prima del salvataggio e dopo la decodifica dell'archivio cifrato: sono ammessi soltanto i ruoli persistiti `user` e `assistant`; gli eventuali request ID devono essere UUID validi. I record legacy pending senza request ID restano leggibili. Aggiunti test unitari per ruolo anomalo, UUID malformato, ruoli validi e compatibilità legacy. La fase 29 resta **In attesa di verifica** fino al collaudo instrumented su Android reale/emulatore; il test unitario CI non sostituisce tale prova.


### Micro-fase 29 — unicità identificativi cronologia — 23 novembre 2026
La validazione dell'archivio rifiuta ora anche ID messaggio duplicati, request ID duplicati e messaggi assistant marcati pending. Aggiunti tre test unitari di regressione. Android CI [run 263](https://github.com/damianoavvocato-star/SuperIA/actions/runs/45131163579): **SUCCESS**, `testDebugUnitTest`. Backend CI [run 780](https://github.com/damianoavvocato-star/SuperIA/actions/runs/45131163584): **116 passed, 1 warning**. La fase 29 resta **In attesa di verifica** per il collaudo instrumented su dispositivo/emulatore reale. Nessun APK.

## Verifica persistenza chat e CI — 23 novembre 2026
- Commit `ec03c7d`: corretta l'aspettativa del test ID duplicati (candidato 42 con 42/43/44 occupati produce 45).
- Commit `12fe5d1`: salvataggio preventivo del messaggio pending e del segnaposto assistant anche nel normale invio; rimosso un salvataggio duplicato nel percorso di ripresa.
- Android CI [run 45158387411](https://github.com/damianoavvocato-star/SuperIA/actions/runs/45158387411): SUCCESS, solo `testDebugUnitTest`, BUILD SUCCESSFUL in 38s.
- Backend CI [run 45158387265](https://github.com/damianoavvocato-star/SuperIA/actions/runs/45158387265): SUCCESS, **116 passed, 1 warning in 1.57s**.
- La persistenza periodica dei delta resta serializzata e versionata; il test di terminazione forzata, riavvio, sospensione e perdita rete su dispositivo reale non è ancora eseguito. Micro-fasi 26, 28 e 29 restano in attesa di verifica pratica; gate 36 bloccato. Nessun APK.
- Rapporto: [CHAT_STREAM_PERSISTENCE_HARDENING_2026-11-23.md](CHAT_STREAM_PERSISTENCE_HARDENING_2026-11-23.md).


### Verifica successiva — 23 novembre 2026
- Commit `786823c12afee6f4c94c942f4afd1c250f6993bb`: Android unit tests e backend tests **SUCCESS**.
- Commit `827ad1b35e41b00767235dab5a67496c75becad9`: Android run [45161032871](https://github.com/damianoavvocato-star/SuperIA/actions/runs/45161032871) **SUCCESS**; backend run [45161032819](https://github.com/damianoavvocato-star/SuperIA/actions/runs/45161032819) **SUCCESS**.
- Il nuovo test copre collisione ID dopo overflow di `Long.MAX_VALUE`; commento KDoc del persister riallineato alla classe corretta.
- Questi sono test automatici CI; non eseguono instrumented test né provano kill/restart, perdita rete o sospensione su dispositivo. Micro-fasi 26, 28 e 29 restano in attesa di verifica pratica; gate 36 resta bloccato. Nessun APK.


### Verifica persistenza serializzata — commit 790e88d — 23 novembre 2026
- Individuato e corretto un possibile conflitto tra i salvataggi periodici dello streaming e i salvataggi di recupero nei percorsi di errore/cancellazione.
- I percorsi di invio normale e retry creano ora il medesimo `StreamHistoryPersister` prima dello streaming; anche il recupero nei catch passa da `flush()`, così usa mutex e ordinamento per versione condivisi con gli snapshot periodici.
- Il salvataggio iniziale del messaggio utente pending e del segnaposto assistant resta precedente all'apertura della rete.
- Commit: `790e88da53c2e4e9bf649e465f354e85cd7cad0d`.
- Android CI [run 45162213509](https://github.com/damianoavvocato-star/SuperIA/actions/runs/45162213509): **SUCCESS**, job `android-unit-tests` completato.
- Backend CI [run 45162213485](https://github.com/damianoavvocato-star/SuperIA/actions/runs/45162213485): **SUCCESS**, job `test` completato.
- La CI conferma i test automatici del commit; non prova terminazione forzata, riavvio, sospensione o perdita rete su dispositivo reale. Micro-fasi 26, 28 e 29 restano in attesa di verifica pratica; gate 36 resta bloccato. Nessun APK generato.

### Micro-fase 29 — sincronizzazione archivio condivisa tra istanze — 23 novembre 2026
- La sincronizzazione di `ChatHistoryStore` comprende ora il ciclo completo di lettura/scrittura, cifratura AES-GCM e inizializzazione della chiave Android Keystore tramite monitor condiviso `ARCHIVE_WRITE_LOCK`.
- Aggiunti test instrumented per scritture simultanee da due istanze, letture concorrenti durante sostituzione dell'archivio e lettura/scrittura concorrente della memoria di progetto. I task concorrenti propagano gli errori al test chiamante con `Future.get(timeout)`.
- Commit codice: `e811ca6be1f7811a205c393e36165ea4c893a73b`, `92d11e3724b759516241771ea7be0669aa955735`, `878a4323ebe03f109902e0d763e8fd8f955a77f2`.
- Android CI [run 45211341253](https://github.com/damianoavvocato-star/SuperIA/actions/runs/45211341253): **SUCCESS**, solo `testDebugUnitTest`. Backend CI [run 45211341376](https://github.com/damianoavvocato-star/SuperIA/actions/runs/45211341376): **SUCCESS**.
- **La micro-fase 29 resta in attesa di verifica pratica:** i test aggiunti sono sotto `androidTest` e non sono stati eseguiti dalla CI unit; mancano emulator/device, force-stop/reopen, retry con request ID invariato, sospensione e perdita/ripristino rete. Gate 36 resta bloccato. Nessun APK e nessun servizio esterno attivato.
- Rapporto: [CHAT_STREAM_PERSISTENCE_HARDENING_2026-11-23.md](CHAT_STREAM_PERSISTENCE_HARDENING_2026-11-23.md).

### Micro-fase 29 — test prima inizializzazione Keystore concorrente — 23 novembre 2026
Aggiunta al test instrumented `concurrentStoreInstancesSerializeAtomicTranscriptWrites` la rimozione preventiva della chiave Android Keystore dedicata, così due istanze partono senza chiave e tentano il primo salvataggio simultaneamente. Commit test `f459de5fe9a5756b688f4acafa2caab91b810cab`. CI Android [run 45213497131](https://github.com/damianoavvocato-star/SuperIA/actions/runs/45213497131) **SUCCESS** (`testDebugUnitTest`) e backend [run 45213496563](https://github.com/damianoavvocato-star/SuperIA/actions/runs/45213496563) **SUCCESS**. Il test è instrumented: la CI unit non lo esegue e non equivale a una prova su device. Micro-fase 29 ancora in attesa di verifica pratica; nessun APK.


### Micro-fase 29 — perdita della chiave Keystore — 23 novembre 2026
- Corretto il test di migrazione legacy affinché inizializzi esplicitamente la chiave prima della cifratura di prova.
- Android CI [run 45213885568](https://github.com/damianoavvocato-star/SuperIA/actions/runs/45213885568): **SUCCESS**; backend [run 45213885468](https://github.com/damianoavvocato-star/SuperIA/actions/runs/45213885468): **SUCCESS**.
- Aggiunto nel commit `76cd14a285d610f8b38ab40703e349890c895d0e` un test instrumented per perdita della chiave: la cronologia deve fallire chiusa e l'archivio cifrato deve restare invariato. CI Android [run 45214332436](https://github.com/damianoavvocato-star/SuperIA/actions/runs/45214332436) e backend [run 45214332705](https://github.com/damianoavvocato-star/SuperIA/actions/runs/45214332705) avviate, esito da verificare.
- Il test instrumented non è eseguito da `testDebugUnitTest`; serve ancora emulatore/dispositivo. Fase 29 aperta; nessun APK.


### Micro-fase 29 — lettura senza ricreazione della chiave persa — 23 novembre 2026
- Android CI [run 45214332436](https://github.com/damianoavvocato-star/SuperIA/actions/runs/45214332436) e backend [run 45214332705](https://github.com/damianoavvocato-star/SuperIA/actions/runs/45214332705): **SUCCESS** sul commit `76cd14a`.
- La decifratura usa ora `getExistingKey()`: se la chiave Android Keystore manca, la lettura fallisce esplicitamente e non genera una chiave incompatibile. La creazione resta ammessa soltanto per nuove scritture.
- Test instrumented esteso: verifica che la chiave non venga ricreata e che il file cifrato non venga modificato dopo il fallimento.
- Commit codice `13a2770`, test `bac1cbb`. CI di `bac1cbb`: Android [run 45214619189](https://github.com/damianoavvocato-star/SuperIA/actions/runs/45214619189) **SUCCESS** (`testDebugUnitTest`); backend [run 45214619136](https://github.com/damianoavvocato-star/SuperIA/actions/runs/45214619136) **SUCCESS** (`pytest`).
- La fase 29 resta aperta: i test sono instrumented e non sono stati eseguiti su emulatore/dispositivo. Nessun APK.


### Esito CI finale — micro-fase 29, commit bac1cbb — 23 novembre 2026
Android unit CI e backend CI sono entrambe **SUCCESS**. Il workflow Android esegue esclusivamente `gradle --no-daemon testDebugUnitTest`; non genera APK. Il test che manipola la chiave Keystore è instrumented (`androidTest`) e non è eseguito da questa CI. Micro-fase 29 resta in attesa del collaudo su emulatore/dispositivo, incluse perdita chiave, integrità archivio, force-stop/reopen e recupero rete. Gate 36 bloccato; nessun APK o servizio esterno attivato.


### Micro-fase 29 — coerenza fixture test instrumented — 23 novembre 2026
In revisione di `ChatHistoryStoreInstrumentedTest` è stata corretta la fixture `persistsMoreThanOneHundredMessagesAndPendingState`: il messaggio pending finale ora ha ruolo `user`, conforme alla validazione di archivio (pending consentito soltanto per user); gli altri messaggi mantengono l'alternanza dei ruoli. Commit `ed650a4af63e7bb4cb242fee6832e7a11b03327b`. La modifica è in `androidTest`, quindi non viene compilata/eseguita dal task CI unitario `testDebugUnitTest`; nessuna evidenza di run dedicata disponibile al momento. La micro-fase 29 resta aperta per collaudo strumentale reale. Nessun APK.


### Micro-fase 29 — recupero backup AtomicFile — 23 novembre 2026
Individuato e corretto il percorso di lettura: ChatHistoryStore ora chiama AtomicFile.openRead() anche quando il file principale non esiste, così AtomicFile può ripristinare l'unica copia valida dal backup .bak. Aggiunto test instrumented che simula backup-only e verifica contenuto, ripristino del file principale e rimozione del backup. Commit codice 40a9e712ae8efd3c1d7ab971e44ccb95b445daf2; commit test 409fb3703372bfee2d587118a61e013246e0497f. Il test è in androidTest e richiede esecuzione strumentale su device/emulatore; non è coperto da testDebugUnitTest. Micro-fase 29 resta in attesa di verifica pratica. Nessun APK.


### Micro-fase 29 — recupero AtomicFile anche per memoria progetto — 23 novembre 2026
L'audit ha trovato lo stesso caso limite nel caricamento della memoria di progetto: il controllo preliminare di esistenza del file principale poteva impedire il recupero del backup. loadProjectMemory() ora tenta direttamente AtomicFile.openRead() e tratta come memoria vuota soltanto FileNotFoundException; gli errori di decifratura non vengono mascherati. Aggiunto test instrumented backup-only per la memoria oltre a quello per la cronologia. Commit codice 3b68cdec62d0b657f411b050da75b062db0d74bc; test 6af06776deb6ff4dc6d7ac5f9e75fbfd0b231fee. Test non eseguiti da testDebugUnitTest: micro-fase 29 resta in attesa di collaudo Android. Nessun APK.


### Verifica CI — recupero AtomicFile cronologia e memoria — 23 novembre 2026
- Backend CI sul commit `7732dbf040b32fc45c49d8fdddacfc64bce45345`: **SUCCESS** ([run 45216360181](https://github.com/damianoavvocato-star/SuperIA/actions/runs/45216360181)).
- Android CI sul commit `6af06776deb6ff4dc6d7ac5f9e75fbfd0b231fee`: lo step `Run Android unit tests` risulta **SUCCESS** ([run 45216321285](https://github.com/damianoavvocato-star/SuperIA/actions/runs/45216321285)); al momento della verifica il job stava ancora completando gli step post-job. La CI non esegue `androidTest`, quindi non convalida i due nuovi test backup-only.
- Il test Android unitario non genera APK: workflow confermato limitato a `gradle --no-daemon testDebugUnitTest`. Branch presente: solo `main`.
- La micro-fase 29 resta aperta fino all'esecuzione dei test strumentali su emulatore/dispositivo. Nessun APK; nessun backend/provider/servizio esterno attivato.


### Micro-fase 29 — test aggiuntivi di integrità e cancellazione — 23 novembre 2026
- CI del commit `74201a0ad2996f561931b6bab4eb3a1c06b62ad8`: Android unit tests SUCCESS ([45265214148](https://github.com/damianoavvocato-star/SuperIA/actions/runs/45265214148)); Backend tests SUCCESS ([45265214131](https://github.com/damianoavvocato-star/SuperIA/actions/runs/45265214131)).
- Aggiunti test instrumented per cancellazione anche dei backup AtomicFile, assenza di resurrezione dei dati, memoria corrotta (fail-closed) e chiave Keystore mancante senza ricreazione né perdita dell'archivio.
- Commit test `271e913e78e90aeb51eb21a55171af28f3d986c9`; commit documentazione `6393a5007ae5346ad9444f9eeca0b07e387a1d52`.
- I nuovi test instrumented non sono coperti dal workflow CI ordinario; micro-fase 29 resta aperta in attesa di test su emulatore/dispositivo. Nessun APK.


### Micro-fase 29 — memoria cifrata: corruzione, perdita chiave e cancellazione backup — 23 novembre 2026
Aggiunti test instrumented che verificano: memoria alterata rifiutata; chiave Keystore mancante senza ricreazione e senza modifica dell'archivio cifrato; cancellazione dei backup AtomicFile della cronologia e della memoria senza resurrezione dei dati. Commit test `271e913e78e90aeb51eb21a55171af28f3d986c9`. Android CI [run 45265475942](https://github.com/damianoavvocato-star/SuperIA/actions/runs/45265475942) e backend CI [run 45265476027](https://github.com/damianoavvocato-star/SuperIA/actions/runs/45265476027) risultano ancora in esecuzione all'aggiornamento. I test instrumented non sono coperti dal workflow `testDebugUnitTest`; micro-fase 29 resta aperta in attesa di emulatore/dispositivo. Nessun APK.


### Micro-fase 29 — segnalazione errori di lettura memoria cifrata — 23 novembre 2026
Il client Android non converte più silenziosamente gli errori di `loadProjectMemory()` in una memoria apparentemente vuota: conserva il risultato del caricamento e inizializza `memoryError` con l'errore effettivo, così corruzione/perdita chiave è distinguibile da memoria vuota. Commit `82ca6606083bb5b656e4935f6eb174fa8ed477fa`. Android CI [run 45265714340](https://github.com/damianoavvocato-star/SuperIA/actions/runs/45265714340) e Backend CI [run 45265714497](https://github.com/damianoavvocato-star/SuperIA/actions/runs/45265714497) ancora in esecuzione al momento dell'annotazione. I test instrumented restano da eseguire su emulatore/dispositivo; nessun APK.


### Micro-fase 29 — stabilità dell'identificativo nei retry — 23 novembre 2026
Verificato il successo Android+Backend sul commit `82ca6606083bb5b656e4935f6eb174fa8ed477fa` (run [45265714340](https://github.com/damianoavvocato-star/SuperIA/actions/runs/45265714340), [45265714497](https://github.com/damianoavvocato-star/SuperIA/actions/runs/45265714497)). Introdotta `requestIdForRetry`: riutilizza sempre lo stesso UUID salvato per i retry; genera e rende persistente un UUID soltanto per richieste legacy senza ID. Aggiunti test unitari di riuso ripetuto e generazione legacy. Commit `eccdef8fa7fa2d0a76cd45fb083bb7476d4e691a`; CI finale Android [45265956708](https://github.com/damianoavvocato-star/SuperIA/actions/runs/45265956708) e Backend [45265956651](https://github.com/damianoavvocato-star/SuperIA/actions/runs/45265956651) in coda al momento dell'annotazione. Restano necessari test strumentali su dispositivo/emulatore; nessun APK.


### Continuità chat — disconnessione SSE
Corretto il percorso server quando il client interrompe la connessione: la cancellazione asyncio rilascia subito il lease idempotente come `failed`, consentendo un nuovo claim con lo stesso request ID senza attendere i 30 minuti di timeout. Il lease token mantiene il fencing. La funzione di retry `failed` è già coperta da `test_failed_request_can_be_retried_once`; resta da aggiungere/eseguire una prova E2E di disconnessione ASGI e rete reale. Commit `96dc9e943864b328cc0f3dd5ff4d5b8ef68fd939`; Backend CI [45267609593](https://github.com/damianoavvocato-star/SuperIA/actions/runs/45267609593) completata con esito **SUCCESS**.


### Micro-fase 29 — payload esatto conservato per retry idempotente — 23 novembre 2026
- Audit del percorso di ripresa: prima della correzione Android conservava il request ID ma ricostruiva il payload usando memoria/documenti correnti. Una modifica del contesto dopo l'interruzione poteva causare HTTP 409 perché lo stesso ID sarebbe stato riutilizzato con hash diverso.
- `ChatLine` ora può conservare `requestMessages` completi; il payload viene serializzato nell'archivio AES-GCM/AtomicFile insieme alla cronologia. Le richieste nuove salvano il payload costruito prima della rete; i retry usano il payload salvato, senza ricostruirlo. Per le vecchie richieste pendenti prive di payload viene costruito una sola volta e salvato prima del retry.
- Dopo completamento il payload temporaneo viene rimosso dalla riga, mantenendo la cronologia conversazionale ordinaria.
- Validazione aggiunta: payload solo su righe user pendenti, ruoli/contenuti ammessi, limite totale 32.000 caratteri e ultimo messaggio user coerente con il testo pendente.
- Commit codice: store `94fff4ca0e915fce66f85c2e7b1af98a198def8f`; UI `b4192e29b29b4aca2ce579753f0a0d79b9c81838`; test unitari `5b1a139dd3e28c096e889d4e0b55a6332e791438`; test instrumented persistenza `b5df43041238c39893b54cafdd04a6c85e77dca1`.
- Stato test: in attesa della nuova CI Android; il test instrumented di ricreazione archivio ora verifica anche il round-trip del payload, ma non è eseguito da `testDebugUnitTest` e resta da eseguire su emulatore/dispositivo. Nessun test di force-stop reale, nessun APK.
- Gate 36 resta bloccato; nessun backend/provider/database/WAF esterno attivato.


- Rifinitura finale della persistenza payload: al completamento di una richiesta nuova il campo temporaneo `requestMessages` viene azzerato, come già avviene nel percorso di retry. Commit UI `542af37dca194db2bc9ecfd6e12943ef9b9d867c`. Android CI run [45268304090](https://github.com/damianoavvocato-star/SuperIA/actions/runs/45268304090) in esecuzione al momento dell'annotazione; Backend CI run [45268304495](https://github.com/damianoavvocato-star/SuperIA/actions/runs/45268304495) in esecuzione. Nessun APK.


- Esito della prima CI Android: run [45268304090](https://github.com/damianoavvocato-star/SuperIA/actions/runs/45268304090) **FAILURE** in compilazione Kotlin, per due dichiarazioni locali con lo stesso nome `pendingIndex` nel blocco di invio iniziale (non per i test di persistenza). Corretto rinominando la variabile dedicata al salvataggio del payload in `payloadPendingIndex`. Commit fix `da713b3b3c4ddd938e410563815fbf92fc4d8af8`. Nuove CI Android [45268526027](https://github.com/damianoavvocato-star/SuperIA/actions/runs/45268526027) e Backend [45268526344](https://github.com/damianoavvocato-star/SuperIA/actions/runs/45268526344) avviate; esito ancora da verificare.


- Verifica finale dopo fix `da713b3b3c4ddd938e410563815fbf92fc4d8af8`: Android unit tests [run 45268526027](https://github.com/damianoavvocato-star/SuperIA/actions/runs/45268526027) **SUCCESS**; Backend tests [run 45268526344](https://github.com/damianoavvocato-star/SuperIA/actions/runs/45268526344) **SUCCESS**. Il task Android è esclusivamente `gradle --no-daemon testDebugUnitTest`: nessun APK assemblato. La CI conferma la compilazione Kotlin e i test unitari, non esegue `androidTest`; il round-trip del payload cifrato, il force-stop/reopen e la ripresa rete reale restano da provare su emulatore/dispositivo. Gate 36 ancora bloccato.

### Micro-fase 29 — audit ripresa dopo riapertura e payload immutabile — 23 novembre 2026
- Revisione statica del percorso UI “Richiesta non completata” / “Riprendi richiesta”: la cronologia iniziale viene caricata dallo store cifrato; la ripresa è esplicita e non automatica; il retry riutilizza request ID e payload salvato; il placeholder assistant viene riutilizzato e il primo delta del replay sostituisce il testo parziale precedente.
- Verificato il round-trip request ID + payload nel test strumentale `pendingRequestIdSurvivesStoreRecreationForSafeRetry`, ma il test non è stato eseguito: il workflow ordinario lancia soltanto `testDebugUnitTest`.
- Android unit CI [45268526027](https://github.com/damianoavvocato-star/SuperIA/actions/runs/45268526027) e Backend CI [45268526344](https://github.com/damianoavvocato-star/SuperIA/actions/runs/45268526344) SUCCESS. Nessuna prova di force-stop reale, rete reale o dispositivo; nessun APK.
- Rapporto: [ANDROID_RECOVERY_REVIEW_2026-11-23.md](ANDROID_RECOVERY_REVIEW_2026-11-23.md), commit `0f28518a2a1da5b863ab94d5d6c7e96e08163cfc`.
- La micro-fase resta aperta finché non viene eseguita la suite instrumented su emulatore/dispositivo e completato il test E2E con backend/provider autorizzati. Gate 36 resta bloccato.

### Streaming SSE — validazione rigorosa eventi — 23 novembre 2026
- Audit del parser Android: i frammenti `delta` con JSON malformato o campo `text` non stringa venivano ignorati tramite estrazione permissiva, con rischio di accettare una risposta apparentemente completata ma incompleta.
- Il parser ora richiede un oggetto JSON valido per `delta` e `done`; `delta.text` deve essere stringa. Anche l'evento `error` richiede JSON valido e usa un messaggio stringa valido, altrimenti produce un errore esplicito. I frammenti precedenti restano già persistiti dal persister e la richiesta resta pendente per il retry.
- Aggiunti test per delta malformato, campo text non stringa e evento done malformato. Test ancora da eseguire nella CI successiva; non dichiarare il fix validato fino a esito verde.
- Commit parser a248b47c73054781a9c803ea636cacc5fa883be6; commit test 992f6cdee2b12ce8dc8fe36ce0628d3910096dff.
- Confermato che il repository espone solo il branch `main`. Nessun APK; nessuna modifica a provider o servizi esterni. Micro-fase 29 e gate 36 restano aperti/bloccati.

### SSE Android — hardening parser e CI — 23 novembre 2026
- Audit statico conferma: EOF senza `done` genera errore; delta ricevute sono persistite; la UI mantiene la richiesta pendente e il retry riusa request ID/payload congelato. La prima delta del retry sostituisce il parziale, evitando duplicazioni.
- Parser irrigidito: JSON valido richiesto per `delta`, `done`, `error`; `delta.text` deve essere stringa. Test negativi aggiunti.
- Prima CI Android fallita: `org.json` Android è stub non implementato nei test JVM locali. Correzione: aggiunta dipendenza `testImplementation("org.json:json:20250517")` nel commit `20b33283961322f1adae8df2d29aae3cc98ef543`.
- Run 45269768768 (Android) e 45269768629 (backend) erano ancora in corso all'ultimo controllo; non conteggiare la modifica come validata finché Android non è verde. Report: `docs/ANDROID_SSE_STREAM_RELIABILITY_2026-11-23.md`.
- Nessun test rete reale/device; micro-fase 29 resta aperta e gate 36 bloccato. Nessun APK o provisioning esterno.

### SSE multiline framing — 23 novembre 2026
- Parser aggiornato per accumulare più righe `data:` nello stesso evento e dispatch soltanto alla riga vuota; heartbeat ignorati; un evento incompleto a EOF non viene consegnato.
- Aggiunti test per evento JSON multilinea e EOF senza delimitatore; i test precedenti coprono errori JSON, heartbeat, errore dopo delta e assenza di `done`.
- Commit parser `772f711040c1930eaa25d27883903b7122d1b3e8`; test `5edf07e801c326f0eb98d44dcdaa187c479580d2`. CI Android run 45270145822 e backend run 45270145607 ancora in corso all'ultimo controllo.
- Report `docs/SSE_MULTILINE_FRAMING_HARDENING_2026-11-23.md`. Test in memoria, non E2E rete/device. Micro-fase 29 aperta; gate 36 bloccato; nessun APK.

### Correzione fixture SSE — 23 novembre 2026
- Prima CI Android sui test multilinea: 6 test falliti perché `trimIndent()` rimuoveva i delimitatori SSE finali dalle fixture; compilazione Kotlin riuscita. Aggiornate le fixture per terminare esplicitamente gli eventi completi e distinguere EOF su evento completo da EOF su evento incompleto.
- Commit test `547b6bb8e9ed9dd074ef0ba88fdbdfc05ddcafb2`. Android run 45270440049 e backend run 45270440091 ancora in corso all'ultimo controllo; non dichiarare validazione completata.
- Report `docs/SSE_MULTILINE_FRAMING_HARDENING_2026-11-23.md`. Micro-fase 29 resta aperta, gate 36 bloccato, nessun APK.

### Esito CI SSE e test delta parziale — 23 novembre 2026
- Android run 45270440049 e backend run 45270440091: SUCCESS sul commit `547b6bb8e9ed9dd074ef0ba88fdbdfc05ddcafb2`.
- Aggiunto test per conservare il delta precedente se l'evento successivo è malformato; commit `e083de6094fab41afe21fd7c04cf05d3f344af2d`, CI da verificare.
- Verificato staticamente che la cancellazione coroutine chiude la connessione HTTP con `disconnect()`; manca prova su rete reale/device. Micro-fase 29 aperta, gate 36 bloccato, nessun APK.


### SSE Android — CRLF, data vuoti e campi di estensione — 23 novembre 2026
- CI Android [45271269847](https://github.com/damianoavvocato-star/SuperIA/actions/runs/45271269847) e Backend [45271269817](https://github.com/damianoavvocato-star/SuperIA/actions/runs/45271269817): **SUCCESS** sul commit `0b84d9fa662f847ec3e87a9581afc7ab45df4a70`.
- Parser ora dispatcha anche un campo `data:` esplicitamente vuoto (distinto da evento privo di data); un `done` vuoto viene rifiutato come JSON non valido. Test CRLF e dati vuoti inclusi.
- Aggiunto test per campi SSE `id`, `retry`, campi sconosciuti e tipo evento non gestito, verificando che il delta e il completamento successivi siano comunque elaborati. Commit test `46ebb5a6376bb048c5e4a391a6b7a29056f310ae`; CI Android [45271516710](https://github.com/damianoavvocato-star/SuperIA/actions/runs/45271516710) e Backend [45271516892](https://github.com/damianoavvocato-star/SuperIA/actions/runs/45271516892) avviate, esito da verificare.
- Nessun test instrumented/device o rete reale eseguito; micro-fase 29 resta aperta. Gate 36 bloccato. Nessun APK, provisioning o provider attivato.


### Esito CI finale hardening SSE — 23 novembre 2026
- Verificati gli esiti delle run Android [45271516710](https://github.com/damianoavvocato-star/SuperIA/actions/runs/45271516710) e backend [45271516892](https://github.com/damianoavvocato-star/SuperIA/actions/runs/45271516892): **SUCCESS** per il test sui campi di estensione SSE.
- Anche le run di controllo documentazione [45271549194](https://github.com/damianoavvocato-star/SuperIA/actions/runs/45271549194) e [45271565435](https://github.com/damianoavvocato-star/SuperIA/actions/runs/45271565435): **SUCCESS**.
- Hardening parser SSE e relativi test JVM validati in CI; non equivale a test instrumented/device o E2E su rete reale.
- Micro-fase 29 resta aperta; gate 36 bloccato dalle dipendenze esterne e dal collaudo reale. Nessun APK, provider o infrastruttura esterna attivati.
- Report: `docs/SSE_MULTILINE_FRAMING_HARDENING_2026-11-23.md`.

### Integrità archivio retry Android — 23 novembre 2026
- Commit test strumentali 13c3f3e7d5781f1779d324477c71a617f83eaf7e: rifiuto di UUID duplicati tra richieste pendenti, payload associato a messaggio completato e payload non coerente con il messaggio pendente. Il test sul duplicato verifica anche che l'archivio precedente resti intatto.
- I test appartengono ad androidTest e non sono eseguiti da testDebugUnitTest. Non dichiarare questi casi superati finché non girano su emulatore/dispositivo.
- Chiarimento: pendingRequestIdSurvivesStoreRecreationForSafeRetry verifica una nuova istanza dello store nello stesso processo, non un vero force-stop/riavvio del processo Android.
- Micro-fase 29 aperta; prove su processo reale/device e rete ancora necessarie. Gate 36 bloccato; nessun APK.
- Report: docs/ANDROID_RECOVERY_REVIEW_2026-11-23.md.


### CI confermata — integrità archivio retry Android — 23 novembre 2026
- Android unit tests [45272097900](https://github.com/damianoavvocato-star/SuperIA/actions/runs/45272097900) e backend tests [45272097827](https://github.com/damianoavvocato-star/SuperIA/actions/runs/45272097827): **SUCCESS**.
- Controlli documentazione [45272126971](https://github.com/damianoavvocato-star/SuperIA/actions/runs/45272126971) e tracker [45272141250](https://github.com/damianoavvocato-star/SuperIA/actions/runs/45272141250): **SUCCESS**.
- La CI Android esegue `testDebugUnitTest`, non `androidTest`: i tre test strumentali aggiunti restano da eseguire su emulatore/dispositivo. Nessun force-stop o riavvio reale verificato.
- Micro-fase 29 resta aperta; gate 36 resta bloccato. Nessun APK, deploy o provisioning esterno.
- Dettagli: `docs/ANDROID_RECOVERY_REVIEW_2026-11-23.md`.


### Revisione test strumentali e vincolo APK — 23 novembre 2026
- Corretto il commento del test di ripristino: nuova istanza dello store nello stesso processo, non simulazione process death. Commit `90fc1150650278b78f5e14fb5516d18cf58a6b26`.
- Audit statico della suite androidTest completato senza individuare una regressione certa da correggere.
- Il workflow Android resta limitato a `testDebugUnitTest`. La task `connectedDebugAndroidTest` richiede build/installazione degli APK debug e test, vietati dal gate attuale che impedisce qualsiasi assemblaggio APK prima del completamento funzionale. Nessuna task di assemblaggio avviata.
- Microfase 29 resta aperta: serve autorizzazione esplicita futura per build strumentale non distribuibile, oltre a force-stop/process death, riavvio, rete interrotta e test su dispositivo fisico. Non dichiarare prove eseguite.
- Report: `docs/ANDROID_RECOVERY_REVIEW_2026-11-23.md`.


## Verifica CI e stato micro-fase 29 — 24 novembre 2026
- Android unit tests [45273970255](https://github.com/damianoavvocato-star/SuperIA/actions/runs/45273970255): **SUCCESS**.
- Backend tests [45273970258](https://github.com/damianoavvocato-star/SuperIA/actions/runs/45273970258): **SUCCESS**.
- Controllo report/documentazione [45273993198](https://github.com/damianoavvocato-star/SuperIA/actions/runs/45273993198): **SUCCESS**.
- Branch `main`, HEAD verificato: `1331a58f87c9abcf423602d1ba34b2d99b89ddc0`.
- Questi esiti non includono `androidTest`: nessuna build/installazione APK, force-stop, process death, emulatore o prova su dispositivo fisico. Il workflow continua a eseguire soltanto `gradle --no-daemon testDebugUnitTest`.
- Micro-fase 29 resta aperta; gate 36 resta bloccato. Nessun servizio esterno o provider attivato.


## Audit aggiuntivo del flusso di ripresa e CI — 24 novembre 2026
- Riesaminati il percorso UI “Riprendi richiesta”, la costruzione del payload immutabile, il riuso del request ID e il `StreamHistoryPersister`: il retry usa il payload cifrato già salvato quando presente, conserva lo stesso UUID e persiste placeholder/risposta parziale prima della conclusione. Il flush finale e quello su errore/cancellazione sono presenti. Nessuna modifica al codice è stata giustificata dall'audit statico.
- Ricontrollati i test JVM `ChatHistoryValidationTest` e `OnlineAssistantClientTest`: coprono validazione ruoli/ID/payload, ID stabile e legacy, limiti messaggi e parser SSE (framing, CRLF, heartbeat, errori, EOF e campi sconosciuti).
- Backend/documentation CI [45288035460](https://github.com/damianoavvocato-star/SuperIA/actions/runs/45288035460) sul commit `d970de1dc97c1375f678c4913be61544250b391d`: **SUCCESS**. Tracker CI [45288042336](https://github.com/damianoavvocato-star/SuperIA/actions/runs/45288042336) sul commit `cc665f9bc5d8aaae278f921c517f8e08d2b7d004`: **SUCCESS**.
- Limite della verifica: si tratta di audit statico e CI; non equivale a `androidTest`, force-stop/process death, test su dispositivo o E2E di rete. Microfase 29 resta aperta e gate 36 bloccato. Nessun APK o servizio esterno attivato.


## Preparazione recovery Android — 24 novembre 2026
- Aggiornato `docs/DEVICE_SMOKE_TEST.md` con una sequenza riproducibile per process death reale, ripresa con lo stesso request ID/payload, Wi-Fi/mobile, sospensione, riavvio, cancellazione e controlli fail-closed.
- Audit statico della suite `ChatHistoryStoreInstrumentedTest`: sono presenti test per cifratura AES-GCM, chiave Keystore mancante, archivio corrotto, AtomicFile backup, cancellazione senza resurrection, migrazione legacy, concorrenza e payload pendente.
- Il test di ricreazione dello store è esplicitamente limitato allo stesso processo e non viene contato come simulazione di process death.
- Nessuna build o installazione APK è stata avviata; `connectedDebugAndroidTest` resta non eseguito perché genera/installa APK e il blocco APK è ancora in vigore.
- Microfase 29 resta **In attesa di verifica**; il protocollo è preparato, ma i test strumentali e le prove su telefono non sono stati eseguiti.


## Audit e correzione archivio documenti — 24 novembre 2026
- Audit statico di `LocalDocumentRepository` ha rilevato che `list()` ignorava gli archivi illeggibili (`mapNotNull`/`runCatching`) e usava una nuova chiave Keystore in lettura. In caso di chiave mancante i documenti potevano sparire dall'interfaccia e restare irrecuperabili con una chiave appena creata.
- Corretto: la lettura usa esclusivamente la chiave Keystore già esistente; un archivio illeggibile interrompe il caricamento con errore esplicito senza cancellare o nascondere i file. Nuovi import non creano una chiave sostitutiva se esistono già archivi.
- Corretto il recupero AtomicFile: `list()` considera anche backup `.enc.bak` e legge tramite `AtomicFile.openRead()`, consentendo il ripristino del backup dopo scrittura interrotta.
- La UI carica l'archivio su dispatcher IO e mostra l'errore di recupero invece di fallire in composizione. La cancellazione verifica che il file appartenga alla directory privata e corrisponda all'ID del documento.
- Aggiunti `LocalDocumentRepositoryInstrumentedTest` per lettura cifrata, backup-only, chiave mancante, archivio corrotto e rifiuto di path esterni. Sono test Android strumentali predisposti, **non eseguiti**: nessun APK di test generato/installato.
- Backend CI [45288625663](https://github.com/damianoavvocato-star/SuperIA/actions/runs/45288625663) sul commit `78f1d9e`: SUCCESS. Android unit CI sui commit successivi e backend CI recenti sono in coda/in corso al momento dell'aggiornamento; vedere [run Android 45288717504](https://github.com/damianoavvocato-star/SuperIA/actions/runs/45288717504) e [run Backend 45288717639](https://github.com/damianoavvocato-star/SuperIA/actions/runs/45288717639).
- Microfase 30 resta **parziale/in attesa di verifica runtime**: i test strumentali e OCR/import/export reali su dispositivo non sono stati eseguiti. Microfase 29 e gate 36 invariati.


### Autorizzazione test APK temporanei e avvio collaudo microfase 29 — 24 novembre 2026
- Su esplicita autorizzazione dell'utente, revocato il divieto limitatamente alla generazione/installazione di APK debug temporanei in CI per i test strumentali. Resta vietata la build release e la distribuzione dell'APK finale prima del gate 36.
- Aggiunta ProcessRestartRecoveryInstrumentedTest: due invocazioni separate verificano scrittura e lettura della cronologia pendente, request UUID, payload immutabile e memoria progetto.
- Aggiornato .github/workflows/android-build.yml: job JVM invariato; aggiunto job con emulatore Android API 35 che esegue i test strumentali di chat/documenti, poi il test di scrittura, adb shell am force-stop e il test di recupero in una nuova invocazione.
- Commit test 3b5c43b4b48df0d3652c0863d7584da5987f4186; commit workflow 22b54c6c2c75c530004d4d80ac0011481949538a.
- Run Android sul workflow aggiornato: [45289452674](https://github.com/damianoavvocato-star/SuperIA/actions/runs/45289452674), in esecuzione al momento dell'aggiornamento. Run JVM separata [45289429271](https://github.com/damianoavvocato-star/SuperIA/actions/runs/45289429271), in esecuzione.
- Fino all'esito delle run non dichiarare superati i test strumentali. La prova su telefono fisico, Wi-Fi/rete mobile e riavvio dispositivo resta distinta e non viene simulata dall'emulatore.


## Aggiornamento CI e documentazione — 24 novembre 2026
- Allineato `docs/DEVICE_SMOKE_TEST.md`: la precedente frase che vietava ogni APK intermedio è stata sostituita con l'autorizzazione circoscritta per APK debug temporanei in CI/emulatore. Commit documentazione: `2328406f798179c70dd8d0df3b5aafc36f1793d9`.
- Run Android [45289452674](https://github.com/damianoavvocato-star/SuperIA/actions/runs/45289452674), tentativo rilanciato: job `android-unit-tests` **SUCCESS**; job `android-instrumented-tests` ancora **IN_PROGRESS** all'ultimo controllo, step emulatore/test in esecuzione. Il recupero log GitHub ha restituito 404 BlobNotFound; non è quindi disponibile il dettaglio dei test in corso.
- Non conteggiare ancora la sequenza instrumented/process-restart come superata. Microfase 29 resta aperta; microfase 30 resta in attesa di verifica runtime. Nessuna prova su telefono fisico è stata eseguita. Nessun APK release, distribuzione, deploy, provider o servizio esterno è stato attivato.


### Correzione controllo process-death CI — 24 novembre 2026
- Corretto il controllo successivo a `adb shell am force-stop`: ora verifica la presenza di un PID numerico con `grep`, evitando il parsing CRLF fragile della precedente pipeline `tr`.
- Commit: `96c867ef84ec120eeccde3794de5121bcdc37265`.
- Backend CI [45403971830](https://github.com/damianoavvocato-star/SuperIA/actions/runs/45403971830): **SUCCESS**.
- Backend CI [45403894403](https://github.com/damianoavvocato-star/SuperIA/actions/runs/45403894403): **SUCCESS**.
- Android CI [45404458992](https://github.com/damianoavvocato-star/SuperIA/actions/runs/45404458992): **IN_PROGRESS** al controllo; entrambi i job erano in preparazione Gradle, test strumentali non ancora iniziati.
- La precedente run Android [45289452674](https://github.com/damianoavvocato-star/SuperIA/actions/runs/45289452674) risulta ancora bloccata nello step emulator/test; log non disponibili (404 BlobNotFound). Non conteggiare come successo.
- Microfase 29 aperta; microfase 30 in attesa di verifica runtime; nessun test su telefono fisico, release APK o servizio esterno.


### Aggiornamento 24 novembre 2026 — prima esecuzione test strumentali 29–30
- Commit CI esaminato: `783637a9b2877bcf3ebe94b31d8aad507d1a6744`.
- Android JVM: job `android-unit-tests` **SUCCESS**.
- Emulator API 35: job `android-instrumented-tests` **FAILURE**. Il report XML indica **0 test eseguiti** e `Instrumentation run failed due to Process crashed`; non è quindi un fallimento di asserzioni e non prova né smentisce il comportamento delle classi sotto test.
- Diagnostica caricata come artifact GitHub Actions `android-instrumented-test-reports` (ID `14939369301`). Il log UTP conferma installazione dei due APK debug temporanei e crash del processo instrumentation; non contiene lo stack trace nativo/Java necessario per attribuire la causa.
- Commit `c6a7bba04e9a49a3b58045690f2cb27bc93d02e1`: il workflow ora raccoglie logcat, stato instrumentation e lista dei runner installati in caso di crash e li allega all'artifact. In attesa della nuova run per identificare la causa.
- Micro-fasi 29 e 30 **restano aperte**: nessun test strumentale è ancora stato eseguito con esito verificabile. Nessun test su telefono fisico, nessuna build release o distribuzione.


### Correzione workflow emulatore — 24 novembre 2026
- Esaminati i log completi della run Android [45483033138](https://github.com/damianoavvocato-star/SuperIA/actions/runs/45483033138): il runner emulatore si avvia correttamente, ma lo script si interrompe prima di Gradle con errore shell `Syntax error: end of file unexpected (expecting "}")` sulla definizione di funzione `run_instrumented_tests()`.
- Causa identificata: l'azione emulator-runner esegue le righe dello script tramite invocazioni shell separate; la definizione multilinea della funzione non persiste tra le invocazioni. Nessun test strumentale è stato eseguito in questa run; l'artifact contiene solo la lista instrumentation vuota.
- Corretto il workflow eliminando la funzione e rendendo ogni chiamata Gradle e la relativa raccolta diagnostica un singolo comando shell. Il controllo force-stop resta separato.
- Commit fix: `a3302498c9b460f3a334ab0d24e4e157c980d701`. Nuova run automatica da verificare.
- Android JVM: **SUCCESS**; backend: **SUCCESS**. Micro-fasi 29 e 30 restano aperte: nessuna prova strumentale completata. Nessun test su telefono fisico, nessuna build release/distribuzione e nessun servizio esterno attivato.


## Aggiornamento hosting — 24 novembre 2026
- Verificata la struttura effettiva del backend: `services/api/index.py` esporta già l'istanza FastAPI `app`; `services/api/requirements.txt` dichiara le dipendenze runtime e il test `test_vercel_entrypoint.py` controlla l'entrypoint.
- Le istruzioni ufficiali Vercel confermano che `index.py` è un entrypoint FastAPI riconosciuto; con Root Directory `services/api` non serve creare un wrapper aggiuntivo o un `vercel.json` catch-all.
- Aggiunta checklist di configurazione Preview, variabili server-side, test health/readiness, SSE, PostgreSQL e firewall nel documento `docs/VERCEL_HOBBY_PREPARATION.md`.
- Confermato da Prisma che Free prevede 200.000 operazioni/mese, 2 GB e nessuna carta; non include backup automatici e al limite le query si fermano. Non è stato creato alcun database.
- Vercel Hobby è gratuito per uso personale ma non è stata verificata la registrazione senza carta per l'account/paese dell'utente. Questo resta un passaggio manuale obbligatorio; non fare trial Pro, non inserire carta e non effettuare deploy senza verifica.
- Nessun account, progetto Vercel, database, segreto, provider AI o deployment è stato creato/attivato. Backend online e chat Android restano non operativi.
- Microfasi backend/staging non chiuse: necessarie registrazione Hobby senza carta, import Preview, PostgreSQL, segreti, firewall rate-limit pubblicato e testato, SSE end-to-end e provider gratuito reale approvato.



### Correzione preventiva ambiente Vercel — 25 novembre 2026
- Rilevamento automatico del runtime tramite `VERCEL=1` e `VERCEL_ENV`: Production viene trattato come production, Preview come staging, anche senza `SUPERIA_ENVIRONMENT` personalizzata.
- In entrambi gli ambienti il backend rifiuta SQLite e richiede `SUPERIA_DATABASE_URL` PostgreSQL; la presenza di `SUPERIA_AUTH_DB` non consente più il fallback a storage effimero.
- In locale, fuori da Vercel, resta invariata la modalità development per SQLite.
- Commit codice: `739a9a3ae5fb16e71b96eb6192ff574525b57f80`; commit test: `9b2d19065e3a0a7fbafe00d4567cbb074437d579`; commit documentazione: `20de12c2f4c74849139f48413b5d570cd96c863d`.
- Aggiunti test per Vercel Production senza configurazione custom, Preview e PostgreSQL configurato. Esito CI non ancora verificato.
- Nessun account, database, segreto, provider o deployment è stato creato. Il pairing resta disabilitato finché non è confermato il rate limit gateway effettivo.


### Rafforzamento fail-closed Vercel — 25 novembre 2026
- Revisione del controllo precedente: la variabile di piattaforma `VERCEL=1` ora prevale sempre su `SUPERIA_ENVIRONMENT`, così un valore custom `development` non può riabilitare SQLite in Preview/Production.
- Aggiunti test specifici per downgrade tentato sia in Production sia in Preview.
- Commit logica: `b290eb875dfb633acbb67393590fd76924c3fba0`; commit test: `c30e5ff5c076ba66b5d0a8412ddfc2185d446156`.
- Stato CI non verificabile tramite i controlli disponibili al momento; non dichiarare i test superati finché GitHub Actions non mostra un'esecuzione completata.


### Isolamento dei test Vercel — 25 novembre 2026
- Il fixture helper dei test rimuove anche `VERCEL` e `VERCEL_ENV` prima di impostare i valori specifici di ciascun test, evitando dipendenze dall'ambiente del runner.
- Commit: `2c7882ada509b686174cbfcacf2ef7bb20e23902`. Esito CI non ancora disponibile tramite i controlli consultabili.


### Hardening stato router su Vercel — 25 novembre 2026
- Audit ha rilevato che `FreeOnlyRouter` determinava l'ambiente solo da `SUPERIA_ENVIRONMENT`: una variabile custom `development` avrebbe potuto consentire `SUPERIA_ROUTER_STATE_DB=/tmp/...` anche su Vercel.
- Corretto: `VERCEL=1` prevale sempre; Preview è staging e Production è production. PostgreSQL è richiesto anche per lo stato del router; nessun fallback SQLite temporaneo in quei runtime.
- Test aggiunti: Preview/Production senza PostgreSQL e Production con override development ma stato router SQLite vengono rifiutati.
- Codice: `ca5a7e9c6b1a575e370ba3c332a72358e441a725`; test: `e44d38af7535778664ab615e943b7ad819d3077e`. CI da verificare.


### Verifica backend — idempotenza concorrente e hardening SSE — 25 novembre 2026
- Run Backend tests [45650079235](https://github.com/damianoavvocato-star/SuperIA/actions/runs/45650079235): **SUCCESS**. La suite completa ha verificato il claim concorrente: due chiamate simultanee con lo stesso dispositivo/ID producono un solo lease `claimed` e un risultato `processing`.
- Correzione del test introdotta nel commit `e3cea74238fb2b11e250f45175f2fc0092033406`; non sono stati modificati i vincoli di produzione.
- Hardening SSE: commit codice `0446d0dcdfc2c2f009fd1fb8ac465e25994a8c83`; commit test `b137a8601bfd4b1cd394a485719253900876e7ea`.
- Il backend ora accetta soltanto i nomi evento `delta` e `done`; un evento provider non previsto viene trattato come errore retryable. Dopo `done` interrompe il consumo dello stream e chiude l'iteratore, senza elaborare eventi successivi.
- Run Backend tests [45687252959](https://github.com/damianoavvocato-star/SuperIA/actions/runs/45687252959): **SUCCESS**, inclusi i test contro event injection e dati successivi a `done`.
- Questi risultati validano la suite backend in CI, non il provider AI reale, il deploy HTTPS, il database persistente di produzione, il pairing protetto da WAF o l'esperienza Android end-to-end.
- Micro-fase 36 resta **bloccata** dai prerequisiti esterni già elencati. Microfasi Android 29–30 restano aperte per le verifiche strumentali/device non completate. Nessun APK release, provider, hosting o database esterno attivato.



### Correzione fixture SSE e verifica cancellazione stream — 25 novembre 2026
- Il test anti-iniezione SSE è stato corretto per includere un vero carattere di nuova riga nel valore evento; Backend tests [45687491112](https://github.com/damianoavvocato-star/SuperIA/actions/runs/45687491112): **SUCCESS**, suite completa superata.
- Precisazione sull'idempotenza: `test_stream_request_id_rejects_an_already_processing_duplicate` prepara un claim già in stato `processing` e verifica il rifiuto HTTP 409; separatamente, `test_concurrent_claims_only_grant_one_lease` usa `Barrier` e `ThreadPoolExecutor` per avviare due claim simultanei e verifica un solo lease `claimed` e l'altro `processing`. Il test di race reale è presente nel commit `e3cea74238fb2b11e250f45175f2fc0092033406` e nella suite Backend tests [45650079235](https://github.com/damianoavvocato-star/SuperIA): **SUCCESS**.
- Aggiunto `test_cancelled_chat_stream_releases_lease_and_closes_provider`: consuma un delta, simula la cancellazione del client durante l'attesa del provider e verifica chiusura dell'iteratore e rilascio del lease allo stato `failed`. Commit test: `e82ec2fb5e5b727c9f97f2bbe8ddda976b79acb8`; commit di chiarimento asserzioni: `8ae3322f7a5a91c927b487a661cd4062d6132aab`.
- La verifica CI del nuovo test di cancellazione è in attesa di un riscontro GitHub Actions consultabile; non dichiarare il test superato fino al completamento del workflow.
- I test backend in CI non dimostrano ancora pairing pubblico, provider AI reale, PostgreSQL di produzione, deploy HTTPS o chat Android end-to-end. Gate 36 resta bloccato dai prerequisiti esterni; microfasi Android 29–30 restano aperte per i test strumentali non completati. Nessun APK release, servizio esterno, database o provider è stato attivato.

- Estensione successiva del test di cancellazione: dopo aver verificato `failed` e chiusura dell'iteratore, il test prova a reclamare immediatamente lo stesso `request_id` con lo stesso payload e verifica un nuovo lease. Commit: `5c228d2a392335b7d45fcfeb8662dd9d300e2d88`. Il wrapper GitHub disponibile non espone l'elenco completo dei workflow push; lo stato CI di questo commit non è stato quindi confermato e resta da verificare dalla pagina Actions.


## Nuova funzionalità approvata — chat multiple, progetti separati e cancellazione completa — 25 novembre 2026
- L'utente ha approvato la possibilità di creare più chat/progetti indipendenti, passare da un progetto all'altro e conservare separatamente cronologia, memoria, documenti e file.
- Requisito di eliminazione: cancellare definitivamente i dati della chat e gli output attribuiti ad essa, incluse copie private dell'app e copie esportate nella Galleria quando Android consente la rimozione.
- Specifica dettagliata aggiunta in `docs/MULTI_CHAT_PROJECTS_AND_DELETION_PLAN.md` (commit `0a2d38de32cf2cdc701d81e4dd920d09939eb7bc`).
- Vincoli Android: le copie in MediaStore create da SuperIA saranno tracciate per chat; se il sistema richiede consenso, la cancellazione attende il dialogo Android. Non si eliminano file preesistenti/importati o copie esterne non più controllabili; gli esiti parziali devono essere espliciti.
- Audit iniziale: l'archivio corrente `ChatHistoryStore` conserva una sola cronologia cifrata e una memoria progetto globale; `LocalDocumentRepository` conserva documenti in un archivio privato condiviso. Non esiste ancora un'associazione per chat ID sufficiente per cancellare selettivamente.
- Stato: **specifica approvata, implementazione da avviare**. Prossimo passo: audit completo delle dipendenze di persistenza/UI, poi modello multi-chat cifrato con migrazione legacy atomica. Nessun test nuovo eseguito, nessun APK, deploy, provider o servizio esterno attivato.


### Audit iniziale multi-chat e cancellazione — 25 novembre 2026
- Verificati staticamente `ChatHistoryStore.kt`, `AssistantChatPanel.kt`, `LocalDocumentRepository.kt` e `MainActivity.kt`.
- Confermato: una sola cronologia cifrata `conversation_history.enc`, una sola memoria globale `project_memory.enc`, documenti condivisi in `filesDir/documents`, UI senza elenco conversazioni né ID chat.
- Il pulsante attuale `Svuota` elimina soltanto la cronologia globale, non è ancora una cancellazione completa chat/progetto.
- L'import documenti conserva una copia cifrata globale e la UI la rende consultabile nelle chat successive; non attribuire retroattivamente tali file a una nuova chat né cancellarli automaticamente.
- L'esportazione TXT usa un URI scelto dall'utente e non è attualmente tracciata; non dichiarare che SuperIA possa cancellare copie esterne già esportate.
- Audit dettagliato: `docs/MULTI_CHAT_INITIAL_AUDIT_2026-11-25.md` (commit `0d1b7036856f204ed3bec9a0782940c67ec3ed94`).
- Prossimo step implementativo: progettare/aggiungere archivio cifrato multi-chat con migrazione legacy atomica, preservando memoria e richieste pendenti. Nessuna modifica runtime né test sono stati eseguiti in questo audit.


### Primo incremento implementativo — indice chat/progetti cifrato — 25 novembre 2026
- Aggiunto `ChatWorkspaceStore.kt`: indice locale cifrato AES-GCM con chiave dedicata Android Keystore e scrittura AtomicFile; supporta creazione di chat/progetti con UUID, elenco, rinomina e archiviazione/ripristino.
- Aggiunti test strumentali per persistenza tra istanze, ID distinti, isolamento rinomina/archiviazione, cifratura a riposo, rifiuto indice corrotto e input non valido.
- Commit codice: `004b9cb2fbc331c3ef5c56e5c8c366515da2d1bf`; commit test: `1d155cfbdaac328129258bfc083f1c8d0c3ce730`.
- **Limite esplicito:** il registro è soltanto il primo livello dati. Non è ancora collegato alla UI, alla cronologia/memoria per chat o ai documenti. La vecchia cronologia `conversation_history.enc` e la memoria `project_memory.enc` restano intatte e non vengono migrate o cancellate. Non esporre ancora la cancellazione chat: prima occorre implementare archivi separati e cancellazione coordinata per ID.
- Test strumentali aggiunti ma non ancora eseguiti/confermati in CI; nessun APK generato, nessun test su telefono, nessun servizio esterno attivato.


### Architettura isolamento cronologia/memoria — 25 novembre 2026
- Tracciato il flusso reale in `AssistantChatPanel`: store singolo, stato Compose caricato una volta, memoria globale, persister streaming e retry legati allo store iniziale; il repository documenti è condiviso.
- Definita migrazione conservativa: workspace legacy stabile, copia byte-per-byte degli archivi già cifrati con la chiave esistente, verifica destinazioni e marker durevole prima di trattare i vecchi percorsi come obsoleti. Nessuna cancellazione dei vecchi archivi nella prima migrazione.
- Specificati i requisiti per coroutine/stream: ID workspace immutabile per ogni richiesta; navigazione bloccata durante generazione o job sempre vincolato al workspace d'origine; mai cambiare il target di scrittura di un retry pendente.
- Definito isolamento futuro documenti sotto directory per workspace e cancellazione coordinata prima della rimozione dall'indice.
- Documento: `docs/MULTI_CHAT_DATA_ISOLATION_ARCHITECTURE.md`, commit `2e255fa9d89037103efbdd5333f5950588ba0f5c`.
- Nessuna modifica runtime in questo incremento; nessuna migrazione eseguita, nessun dato legacy toccato, nessun test o APK dichiarato. Il registro cifrato e i test strumentali del precedente incremento restano in attesa di CI verificabile.


### Isolamento archivio cronologia e memoria per workspace — 25 novembre 2026
- `ChatHistoryStore(context, workspaceId)` ora supporta percorsi AtomicFile e SharedPreferences distinti per UUID workspace; l'uso senza ID mantiene i nomi e il comportamento legacy esistenti.
- La cifratura AES-GCM continua a usare la chiave non esportabile Android Keystore già esistente: gli archivi dei workspace sono separati ma restano cifrati a riposo.
- `clearLegacyLocalHistoryOnce()` rifiuta esplicitamente qualsiasi store associato a un workspace, impedendo che la pulizia del vecchio archivio venga invocata accidentalmente da una nuova chat.
- Codice: commit `38f03b20ca5c0ddca52f8defb57b77f2b1d2789b`.
- Test strumentali aggiunti per verificare isolamento di due cronologie e due memorie, persistenza dopo ricreazione dello store, preservazione dell'archivio legacy e blocco della pulizia legacy da workspace: commit `8b3309bde33950c6f25f0e418cc51f1b6049ff97`.
- **Test non ancora eseguiti/confermati**. Nessuna migrazione automatica è stata eseguita; i dati legacy restano nei percorsi originali. La UI non usa ancora il nuovo costruttore e non espone ancora chat/progetti multipli.
- Prossimo passo: migrazione legacy idempotente e verificata, poi isolamento documenti e collegamento UI. Nessun APK, deploy, provider o servizio esterno attivato.


### Migrazione non distruttiva del workspace legacy — 25 novembre 2026
- Aggiunto workspace stabile `00000000-0000-4000-8000-000000000001` per la conversazione preesistente.
- Migrazione copia byte-per-byte gli archivi AES-GCM di cronologia e memoria e verifica la lettura della destinazione; conserva intatti i file sorgente e interrompe se rileva contenuti di destinazione differenti.
- Marker di completamento durevole, migrazione ripetibile e chiamata integrata prima del caricamento della chat.
- Rimosso dal percorso di avvio il richiamo a `clearLegacyLocalHistoryOnce()`: non deve cancellare la cronologia esistente durante l'avvio multi-chat.
- Test strumentale aggiunto per verificare contenuti, payload pendenti `requestId`/`requestMessages`, uguaglianza byte-per-byte e retry della migrazione.
- Codice: `4a072312`, `452fe5ff`, `29728fa`, `9447cdaf`; test: `fec715e4`.
- Test CI ancora da verificare. Nessun APK rilasciato; nessun dato sorgente cancellato.


### Directory documenti isolate per workspace — 25 novembre 2026
- `LocalDocumentRepository` accetta un UUID workspace e usa `filesDir/documents/<UUID>/`; il costruttore senza ID conserva esattamente il percorso legacy.
- Cifratura AES-GCM, chiave Keystore, AtomicFile e controlli dimensione restano invariati. I documenti esistenti non vengono spostati né duplicati.
- Test strumentale aggiunto per isolamento tra due workspace e archivio legacy.
- Codice: `77dc9701`; test: `d5568d7c`. CI Android in attesa.
- La UI continua a usare il repository legacy fino al collegamento della selezione chat. Nessuna cancellazione documenti o media eseguita.



### Verifica CI e correzione compilazione — 25 novembre 2026
- Il workflow Android sul commit `fec715e4` ha rilevato un errore Kotlin: il nuovo ID legacy era stato inserito in un secondo `companion object`. Corretto spostando la costante nel companion già esistente: commit `5154181e1e757b7f5be2132201d9f2cfe83adb58`.
- Il precedente run Android `45691128529` è fallito per crash del processo instrumentation/emulatore prima dell'esecuzione dei test (`INSTRUMENTATION_FAILED`, `Process crashed`); non è un esito di test funzionali superati né una prova di bug applicativo. Run: https://github.com/damianoavvocato-star/SuperIA/actions/runs/45691128529
- I nuovi workflow Android sul commit `5154181e` sono in coda; compilazione e test della migrazione e dell'isolamento documenti restano non confermati fino alla conclusione.

- Correzione successiva: il companion del `ChatWorkspaceStore` è privato e il test Android non poteva accedere alla costante. L'ID stabile è ora una costante top-level `internal`, usata anche dai test: commit `7479c4e4`, `0ac4e4f7`, `ba2ba00b`.
- Il run Android `45693657335` ha confermato il problema di visibilità nel target `compileDebugAndroidTestKotlin`; non è ancora una verifica dei test di migrazione. La correzione è in attesa del nuovo workflow.


 
### Primo collegamento UI multi-chat — 25 novembre 2026
- `AssistantChatPanel` ora carica la migrazione legacy prima di costruire lo store attivo e usa `ChatHistoryStore(context, selectedWorkspaceId)`; il workspace storico è selezionato inizialmente.
- Aggiunti comandi «Nuova chat» e «Progetto», selettore delle chat/progetti non archiviati, rinomina e archiviazione. Il cambio workspace è disabilitato durante generazione o importazione; la selezione azzera il contesto allegato temporaneo.
- Cronologia e memoria si ricaricano dallo store del workspace selezionato; il repository documenti viene chiamato con lo stesso UUID. Nuovi documenti vengono salvati nella directory dedicata.
- Aggiornati i testi UI per non promettere più che gli allegati siano condivisi tra chat.
- Commit UI `035b3dbd`; testi `daa60f10`; commenti store `cb41ead9`.
- Android CI sul commit UI iniziale era in corso al momento dell'aggiornamento; le modifiche successive hanno generato nuove run. Non dichiarare compilazione o test superati finché non è disponibile il risultato sul commit aggiornato.
- Limiti noti: archiviate non ancora consultabili/ripristinabili dalla UI; eliminazione definitiva con pulizia coordinata dei documenti/media non ancora implementata. Nessun dato viene cancellato automaticamente.



### Navigazione archivio chat — 25 novembre 2026
- Aggiunti filtro «Archiviate» e azione «Ripristina»; il ripristino riporta la chat nell'elenco attivo senza ricreare o spostare i dati.
- Commit UI archivio: `422f5f05`.
- La run Android `45694203120` sul commit `daa60f10` ha completato con successo il job `android-unit-tests`; i job strumentali risultavano ancora in corso. Questo esito non copre le modifiche successive né equivale a test su telefono fisico.
- Run Android per il commit più recente `422f5f05`: `https://github.com/damianoavvocato-star/SuperIA/actions/runs/45694345545` (in coda al momento della verifica).
- Restano da implementare eliminazione definitiva coordinata e pulizia dei media generati. Nessun contenuto è stato eliminato.

- Correzione di isolamento UI: le liste Compose di messaggi e memoria sono ora chiave anche per l'identità dello store attivo, non soltanto per il contenuto caricato. Questo evita che due chat entrambe vuote riutilizzino accidentalmente lo stesso stato Compose. Commit `69c0d817`.
- Nuova CI Android sul commit `69c0d817`: `https://github.com/damianoavvocato-star/SuperIA/actions/runs/45694421403` in coda al momento della verifica.

### Cancellazione definitiva per chat/progetto — primo incremento
- Aggiunto coordinatore fail-closed ChatWorkspaceDeletion: preflight cronologia, memoria e documenti; pulizia UUID-scoped; rimozione dell'indice come ultimo passo; workspace legacy protetto; creazione di chat vuota alternativa se si elimina l'ultima attiva.
- Aggiunto pulsante «Elimina» con conferma esplicita nella UI. Il comando è disabilitato durante generazione/importazione/salvataggio memoria.
- Pulizia cronologia/memoria include AtomicFile e .bak, e preferenze private del solo workspace. Pulizia documenti è confinata alla cartella UUID; file sconosciuti bloccano la cancellazione.
- Test strumentali aggiunti: eliminazione di A preservando B e legacy, blocco eliminazione legacy, verifica backup, blocco su file sconosciuti.
- Audit media: nessuna generazione/salvataggio MediaStore nativa rilevata; Renderforest è un servizio web esterno; esportazioni CreateDocument sono esterne e non vengono rimosse. La Galleria non viene modificata.
- Commit principali: 4448a09c, 26a7058f, 93e69650, 467c3328, 7f255d87, 439e71a6, a4fae5c3, c5f26c98.
- CI Android più recente al momento della nota: 45695040036 (f29c14de) in coda; nessuna prova strumentale conclusa per questo incremento. Non distribuire APK sulla base del solo codice committato.

- Ulteriore correzione di usabilità: la selezione del workspace attivo viene ora salvata nelle preferenze locali e ripristinata all'avvio; se il workspace non esiste più, la UI ripiega su uno spazio valido. Commit b12d14e8.
- CI Android sul commit codice/test b12d14e8 in attesa di esecuzione: verificare la run più recente prima di considerare conclusa la fase.

- Isolato anche il contesto scelto da Documenti: la MainActivity lo indicizza per workspace e AssistantChatPanel lo accetta soltanto quando l'ID proprietario coincide con quello selezionato. Il contesto in memoria viene rimosso alla cancellazione del workspace. Commit UI: b29e3f1f, 4ad45d02, a4e3f495, 2302fb76, e0c2d07d.
- La conversazione legacy è eliminabile dopo che il marker di migrazione è verificato; le copie storiche globali vengono eliminate insieme alla chat, mentre la raccolta Documenti generale/OCR rimane separata e non attribuita al workspace. La migrazione non ricrea una conversazione legacy già eliminata. Commit: 0d78b5c3, 4e85c811, 10f92d2a, 8f5121dc, 37a4bca7, e7207601, f894155e, 31fd2633.
- Run Android per il commit di test più recente 31fd2633: https://github.com/damianoavvocato-star/SuperIA/actions/runs/45696080470 (in coda al momento dell'ultimo controllo). Alcune run precedenti hanno completato i job unitari e di build APK debug, ma il job strumentale emulator è rimasto in corso; nessuna validazione completa dell'incremento è ancora dichiarata.

### Ultime correzioni di sicurezza e isolamento — 25 novembre 2026
- La cancellazione della conversazione legacy è consentita soltanto dopo marker di migrazione verificato; rimuove anche le copie sorgente storiche e le preferenze legacy, senza ricreare la chat al successivo avvio. Il flusso è idempotente anche se la cronologia legacy sorgente è più vecchia della conversazione attuale.
- Il contesto documentale temporaneo scelto dal pannello Documenti è indicizzato per ID workspace; la chat lo usa solo se il proprietario coincide con il workspace attivo e la cancellazione rimuove la relativa voce in memoria.
- La raccolta generale Documenti e il dizionario OCR restano globali e non attribuiti a una chat; non vengono cancellati eliminando un progetto. File esportati dall'utente in altre app e contenuti di servizi esterni (es. Renderforest) non sono controllabili da SuperIA.
- Commit recenti di correzione: 5e35d939, f8faa195, 2bb86be9; documentazione architettura aggiornata in c7a6e6b6.
- Run Android sul commit più recente con modifiche Android: https://github.com/damianoavvocato-star/SuperIA/actions/runs/45696319701 (in coda). Run precedenti hanno completato unit test e build temporanea APK in alcuni commit, ma i job emulator strumentali sono rimasti in corso; l'incremento attuale non è ancora validato completamente.


### Verifica CI Android aggiornata — 26 novembre 2026
- Controllato il run Android `45696319701` sul commit `2bb86be98171a70a11a1acf7ac257598422ba818`.
- `android-unit-tests`: **success**. Compilazione Kotlin app e test Android è arrivata a termine; il job unitario è superato.
- `android-physical-device-test-apks`: **success** nella sola generazione degli APK temporanei di test. Non è stato avviato alcun rilascio né distribuzione; nessun nuovo APK è stato consegnato o installato sul telefono.
- `android-instrumented-tests`: **failure infrastrutturale/emulatore**. Gradle ha compilato app e test, ma il runner ha avviato 0 test e ha terminato con `Instrumentation run failed due to Process crashed`; non è quindi un fallimento attribuibile a un test funzionale specifico, né una validazione positiva dell'incremento.
- Workflow backend sul commit documentale `ff4cf6278b9fe6202ff1a1ae6ae3cb491c1902dc`: **success** (`45696378360`).
- Stato: codice multi-chat presente su `main`; unit test e compilazione superati; suite strumentale emulator ancora non verificata. Non dichiarare completata la verifica end-to-end né la cancellazione reale sul dispositivo. Prossimo passo: isolare il crash dell'instrumentation runner e ripetere la suite senza modificare dati utente o attivare servizi esterni.


### Rifinitura recupero dopo cancellazione parziale — 26 novembre 2026
- In caso di errore durante la cancellazione, la UI rilegge ora l'indice workspace prima di mostrare l'errore. Se il coordinatore aveva già creato una chat di fallback prima di interrompersi, questa compare subito nell'elenco e l'utente può riprovare senza riavviare l'app.
- Modifica su `main`: commit `2dea1b02f2ba68c944394ae6c4249b979f61cf30`.
- Verifica Android della modifica appena inviata: in attesa della nuova run CI. La suite emulator precedente resta non verificata per crash del processo instrumentation prima dell'avvio dei test.


### Diagnosi terzo tentativo emulatore Android — 26 novembre 2026
- Run Android `45802841443` sul commit `f2e6e73e1675aeffa051c2862d8cc7b889aab8ff`: `android-unit-tests` **success**, `android-physical-device-test-apks` **success** (solo APK debug temporanei), `android-instrumented-tests` **failure**.
- Il report XML conferma `tests=0`, `failures=0` e `Instrumentation run failed due to Process crashed`: nessun test strumentale è stato eseguito.
- Analisi dell'artefatto diagnostico `15109107059`: il logcat registra `SIGABRT` nel thread `bt_stack_manage` del processo `com.android.bluetooth`; il device UTP inoltre segnala permesso negato per `/sdcard/Android/media/it.superiaprivata.app/additional_test_output`. Non vi è evidenza sufficiente per attribuire il crash al codice SuperIA.
- Correzione CI su `main`, commit `b1d0f02c3d962ae80b4a68b4048f83bb073d2871`: immagine emulatore ridotta da API 35 Google APIs a API 34 AOSP default per isolare i crash dei servizi Google/Bluetooth nell'emulazione TCG. La correzione è sperimentale; richiede nuova CI.
- Backend run `45802841352`: **success**. Nessun APK distribuito/installato e nessun test su telefono fisico.


### Verifica strumentale Android 14 AOSP — 26 novembre 2026
- Run Android `45811087356` sul commit `b1d0f02c3d962ae80b4a68b4048f83bb073d2871`: `android-unit-tests` **success**, compilazione e APK temporanei di test **success**; backend run `45811087165` **success**.
- La suite strumentale è partita ed ha eseguito **38 test**: 34 superati e 4 falliti. Non è stato un crash dell'emulatore: i test sono stati eseguiti.
- L'analisi dei fallimenti evidenzia un test di concorrenza che supera il timeout di 30 secondi su TCG; il test condivideva inoltre l'archivio legacy globale con gli altri test, quindi un worker lento poteva contaminare i test successivi. Correzione: archivio workspace UUID isolato, carico concorrente ridotto e timeout più realistico.
- Correzione UI: l'importazione documentale conserva l'ID del workspace che ha aperto il selettore; la navigazione tra workspace è bloccata mentre il selettore è aperto o l'importazione è in corso. Questo evita di salvare il documento nel progetto sbagliato.
- Nessun APK è stato consegnato o installato sul telefono; nessun test fisico o rilascio eseguito.


### Verifica test strumentali e correzione script CI — 26 novembre 2026
- Run Android `45827701798` sul commit `a51bb61268d3de997a59f4ac50879f9a1baabd14`: unit test **success**; build degli APK debug/test temporanei **success**; backend run `45827701660` **success**.
- La suite emulator Android 14 AOSP ha eseguito **38/38 test: 0 falliti, 0 saltati**. Il test separato `writePendingStateForProcessRestart` ha completato **1/1** senza errori.
- Il job complessivo è tuttavia terminato **failure dopo i test**: lo shell step di verifica post-`force-stop` ha restituito `Syntax error: end of file unexpected (expecting "fi")`. Il log mostra che i test erano già terminati correttamente; non si tratta di un test applicativo fallito.
- Correzione in corso su `main`: rimosso il blocco condizionale shell ridondante dopo `adb shell am force-stop`. Il test successivo di recovery verifica direttamente il recupero del processo/stato; il comando force-stop rimane.
- Nessun APK consegnato/installato, nessun test su telefono fisico, nessun rilascio o attivazione backend/provider.


### Diagnosi e correzione verifica process-restart — 27 novembre 2026
- Run Android `45837855804` sul commit `9dc9e73679b7a872bcfef7c91c4a8398e33e64d6`: unit test **success**; build APK temporanei **success**; backend run `45837855673` **success**.
- Test strumentali emulator API 34: suite principale **38/38 passati**; `writePendingStateForProcessRestart` **1/1 passato**; `verifyPendingStateAfterProcessRestart` **1/1 fallito** con archivio vuoto dopo force-stop. Il job è quindi correttamente fallito; il controllo shell non era più il problema.
- Il workflow eseguiva la verifica finale richiamando una seconda volta `connectedDebugAndroidTest`, che può reinstallare i pacchetti di test/app e interferire con la persistenza tra le due invocazioni. Modificato il flusso: dopo il force-stop del solo package app, la verifica viene lanciata direttamente con `adb shell am instrument`, senza un nuovo task Gradle/installazione; output controllato esplicitamente per `OK (1 test)` e `FAILURES!!!`.
- La nuova esecuzione deve confermare la persistenza reale tra processi; non considerare ancora superato il test fino al suo esito.
- Nessun APK consegnato/installato sul telefono, nessun test fisico, nessun rilascio o attivazione backend/provider.

### Verifica CI process-restart — 27 novembre 2026 (run 45954167172)
- Sul commit `bff3fedc4f6024363841e218766cb7ea0d18e9bf`: unit test Android **success**; build degli APK debug/test temporanei **success**; backend run `45954167131` **success**.
- Suite strumentale principale **38/38 passati**; `writePendingStateForProcessRestart` **1/1 passato**.
- La verifica diretta finale non ha raggiunto il test: `adb shell am instrument` ha restituito `INSTRUMENTATION_FAILED`. L'artefatto mostra che `pm list instrumentation` iniziale era vuoto; il task Gradle precedente non aveva lasciato installato il package runner per la chiamata diretta. Non è un fallimento dell'asserzione di recupero: il test finale non è stato eseguito.
- Correzione su `main`, commit `1f5067bf0d7134dcfbf5173d43ad9da4db5f31f1`: reinstallazione esplicita del solo APK `app-debug-androidTest.apk` con `adb install -r` (senza rimuovere i dati dell'app), controllo che il runner risulti registrato tramite `pm list instrumentation`, poi force-stop dell'app e verifica diretta.
- Nuova CI necessaria per convalidare la correzione. Nessun APK consegnato/installato sul telefono, nessun test fisico, nessun deploy o provider attivato.


### Diagnosi e correzione installazione runner process-restart — 27 novembre 2026
- Run Android `46017581505` sul commit `1f5067bf0d7134dcfbf5173d43ad9da4db5f31f1`: unit test **success**; build APK temporanei **success**; backend run `46017581474` **success**.
- Il report conferma la suite principale eseguita e il test writer `writePendingStateForProcessRestart` **1/1 passato**. La verifica finale non è stata eseguita: dopo l'installazione del solo APK androidTest il runner compare in `pm list instrumentation`, ma `am instrument` restituisce `INSTRUMENTATION_FAILED`. Non è un errore dell'asserzione di recovery.
- Correzione CI su `main`: installare esplicitamente entrambi gli APK (app e androidTest) una sola volta con `adb install -r`, quindi eseguire direttamente writer, force-stop e verifier con `adb shell am instrument`. Si elimina la seconda invocazione Gradle e si impedisce che Gradle disinstalli/reinstalli i pacchetti tra le due prove. Il nuovo run dovrà verificare entrambi i risultati `OK (1 test)`.
- Nessun APK consegnato/installato sul telefono fisico; nessun deploy o provider attivato.


### Correzione controllo shell test process-restart — 27 novembre 2026
- Run Android `46020798071` sul commit `d21008c1e59fb0d7d15d71706621449baf9e0164`: suite emulator principale **38/38 superati** (XML: 0 failure, 0 error, 0 skipped); test writer `writePendingStateForProcessRestart` **1/1 superato**.
- Il workflow si è interrotto dopo il writer, prima del force-stop e della verifica finale, per un errore sintattico shell: l'action esegue ogni riga dello script separatamente e non supporta blocchi `if/then/fi` distribuiti su più righe.
- Correzione su `main`: controlli writer e verifier riscritti come singole righe shell con `test`, `grep` e blocco di diagnostica inline. Il test di recovery non è ancora convalidato; attendere il prossimo run.
- Android unit test, APK temporanei di test e backend **success**. Nessun APK consegnato/installato sul telefono fisico, nessun rilascio o servizio esterno attivato.


### Correzione finale isolamento shell process-restart — 27 novembre 2026
- Analizzato l'artefatto del run Android `46032584074`: report Gradle **38/38 test passati**, 0 fallimenti e 0 saltati; il test writer `writePendingStateForProcessRestart` **1/1 passato**.
- Causa esatta del job failure: l'emulator-runner esegue ogni riga dello script in un processo shell separato. Le variabili `write_status` e `verification_status` venivano assegnate su righe precedenti e risultavano vuote nel controllo successivo (`test: Illegal number`). Il verifier non era stato avviato.
- Correzione su `main`, commit `af0e2a6343895c5071896fd122d413d816543118`: ogni invocazione `adb shell am instrument`, cattura exit status, stampa output e controllo `OK (1 test)`/assenza `FAILURES!!!` sono ora nello stesso comando shell. Il force-stop resta tra writer e verifier.
- Nuovi run avviati: Android `46058183460`, backend `46058183407`. Entrambi erano in coda al momento dell'aggiornamento. Non dichiarare ancora superata la verifica di process restart finché il verifier non restituisce `OK (1 test)`.
- Nessun APK consegnato/installato sul telefono fisico, nessun test fisico, nessun rilascio o attivazione backend/provider.


### Verifica completa CI Android e recupero dopo arresto processo — 27 novembre 2026
- Run Android `46058183460` sul commit applicativo `af0e2a6343895c5071896fd122d413d816543118`: tutti e tre i job **success** (`android-unit-tests`, `android-instrumented-tests`, `android-physical-device-test-apks`).
- Report XML emulator API 34: **38 test, 0 failures, 0 errors, 0 skipped**.
- Diagnostica `process-restart-write.txt`: `OK (1 test)`; `process-restart-verification.txt`: `OK (1 test)`. La verifica finale è stata effettivamente eseguita dopo `adb shell am force-stop it.superiaprivata.app`, senza nuova installazione Gradle tra writer e verifier.
- Run backend `46058183407`: **success**; suite pytest backend superata.
- La causa precedente è risolta: le variabili shell venivano perse tra righe eseguite in shell separate; cattura status e controllo output sono stati accorpati nello stesso comando.
- Artefatto report emulator: `15227843683`; artefatto APK debug/test temporanei: `15227755914` (non installati sul telefono fisico, non distribuiti e con scadenza breve).
- Stato: test automatici Android unitari, strumentali e backend superati per questo commit. La prova non sostituisce test sul telefono fisico né valida l'invio chat con backend reale/provider. Nessun deploy, provisioning, APK release o attivazione provider effettuati.


### Rifinitura selezione workspace dopo archiviazione — 27 novembre 2026
- Audit della UI multi-chat: creazione chat/progetto, selezione, rinomina, archiviazione, filtro archiviate/ripristino ed eliminazione sono presenti nello stesso pannello, senza richiedere schermate separate.
- Corretto il caso limite in cui l'utente archivia l'ultima chat attiva rimasta (possibile dopo la rimozione del workspace legacy): la UI crea automaticamente una nuova chat vuota e la seleziona, evitando una schermata senza workspace attivo.
- Commit su `main`: `adbc2197c19020a0c6bd887bb60a454e5b870d3c`.
- CI avviata: Android run `46060796600`, backend run `46060796611`; entrambi ancora in esecuzione al momento della nota. Non dichiarare la modifica validata fino al completamento dei job.
- La modifica non tocca archivi delle altre chat e non cambia la policy di cancellazione. Nessun APK consegnato/installato sul telefono fisico, nessun deploy o provider attivato.

## Metodo di sviluppo aggiornato — priorità chat online
- Su richiesta dell'utente, le verifiche strumentali lente su emulatore sono rinviate al collaudo finale della chat online.
- Il workflow Android su push/PR esegue soltanto i test JVM rapidi. La suite emulator/process-restart è sospesa fino al completamento della chat online perché genera APK di test.
- Rimosso il job che assemblava e caricava APK debug temporanei a ogni modifica. Nessun APK viene generato durante lo sviluppo ordinario.
- Modifica workflow: commit `0e51309855c2f2dcbd9444ccf38a8d67d03f02f7`.
- Diagnosi operativa: Android dispone già del client HTTPS/SSE e del pairing individuale. La chat reale resta bloccata da backend non pubblicato/configurato e assenza di provider gratuiti attivi con verifiche account-level di no-card, hard-stop e privacy. Non aggirare i guard-rail né inventare un endpoint o credenziali.
- Hosting/database e provider richiedono ancora approvazione e configurazione esplicita; nessun account, servizio, chiave o pagamento è stato creato/attivato. Prossimo lavoro: preparare l'integrazione e rendere trasparente lo stato di connessione, poi eseguire un unico collaudo end-to-end quando l'infrastruttura autorizzata sarà disponibile.

## Aggiornamento provider prioritario — 27 novembre 2026
- Verificate le fonti ufficiali Cloudflare Workers AI aggiornate a novembre 2026. Workers Free dispone di 10.000 Neurons/giorno e le richieste oltre quota falliscono; il passaggio a Workers Paid comporta costi ed è escluso.
- Zero retention e no-training sono documentati per inferenza standard stateless; log, cache e funzionalità stateful restano esclusi dal progetto.
- Candidati da verificare a livello account: `@cf/zai-org/glm-4.7-flash` e `@cf/google/gemma-4-26b-a4b-it`; nessuno dei due è stato attivato. Non assumere che la presenza nel catalogo equivalga a conferma no-card/account Free.
- Rapporto aggiornato: [AI_PROVIDER_FREE_TIER_AUDIT_2026-11-23.md](AI_PROVIDER_FREE_TIER_AUDIT_2026-11-23.md), commit `efcf2a3b7f9f785b2d34e2f563b78595f621bcaf`.
- Fonti ufficiali: https://developers.cloudflare.com/workers-ai/platform/pricing/ ; https://developers.cloudflare.com/workers-ai/platform/data-usage/ ; https://developers.cloudflare.com/workers-ai/models/glm-4.7-flash/ ; https://developers.cloudflare.com/workers-ai/models/gemma-4-26b-a4b-it/ ; https://developers.cloudflare.com/changelog/post/2026-11-05-planned-model-deprecations/.
- Blocco ancora aperto: verifica no-card, hard-stop effettivo e creazione autorizzata del token; nessun account o segreto creato, nessun servizio attivato.

## Diagnostica connessione Android — 27 novembre 2026
- Aggiunto in Impostazioni il pulsante `Verifica indirizzo backend`, utilizzabile prima del pairing. Richiama `GET /health` via HTTPS e mostra se il processo backend risponde; il messaggio chiarisce che questo controllo non certifica database, pairing o provider IA.
- Il pulsante evita di inserire un codice pairing quando l'endpoint è scritto male o il servizio non è raggiungibile.
- Commit Android: `d205ae3a9d04fe44e370ac908db6000595fc96cd`.
- Non è stato eseguito alcun test su backend remoto, perché non esiste ancora un endpoint di staging autorizzato. La suite emulator è rinviata; i test JVM rapidi sono il solo controllo automatico ordinario.


## Hard-stop quota gratuita Cloudflare — 27 novembre 2026
- Verificato il codice reale del router: prima della correzione ogni HTTP 429 applicava solo un cooldown temporaneo. Per Cloudflare questo non distingueva l'esaurimento definitivo della quota giornaliera gratuita dagli altri limiti temporanei.
- Corretto `services/api/app/providers/free_router.py`: riconosce l'errore Cloudflare `3036` (quota gratuita giornaliera di 10.000 Neurons esaurita) sia nel flusso SSE sia nella richiesta non-streaming; disabilita persistentemente il provider nel database di stato, invece di riprovare ogni minuto. Nessun fallback verso piani/modelli a pagamento; un eventuale altro provider viene considerato solo se è configurato e attestato separatamente come gratuito.
- Aggiunti test automatici per entrambe le modalità: provider disabilitato dopo errore 3036, stato persistente dopo ricreazione del router e nessuna seconda chiamata al provider.
- Commit router: `9dc1d8f92e68dcbda92e14be12b89bbe9c6d5056`.
- Commit test: `b00f6b68e42f9b70c34afbdee4a9c04e66843fe6`.
- CI backend avviata sul commit test: run `46061807173` (queued al momento dell'aggiornamento). Il run precedente sul solo router `46061796374` era ancora in corso. Non dichiarare i test superati finché il run sul commit test non termina con successo.
- Nessun provider attivato, token creato, account Cloudflare collegato, backend pubblicato o costo autorizzato. La configurazione rimane disabilitata per impostazione predefinita.


### Allowlist rigida modelli Cloudflare Workers Free — 27 novembre 2026
- Rafforzata la configurazione Cloudflare: il router accetta esclusivamente i due modelli identificati nella documentazione ufficiale come disponibili sul piano Workers Free: `@cf/zai-org/glm-4.7-flash` e `@cf/google/gemma-4-26b-a4b-it`.
- La lista configurabile `SUPERIA_PROVIDER_CLOUDFLARE_FREE_MODEL_IDS` non può più autorizzare da sola un modello fuori da questa allowlist; il modello scelto deve essere presente sia nella lista esplicita sia nell'allowlist del codice.
- Aggiunti test per entrambi i modelli ammessi e per il rifiuto di un modello Cloudflare che richiede piano/crediti a pagamento.
- Commit router: `75725acf0d62868961ff9642634957d84760ecb7`.
- Commit test: `4e171aa58a340ba6deca5f01c1a7777f84d9120b`.
- Il test automatico precedente sul commit `b00f6b6` era ancora in esecuzione al momento della verifica; il nuovo commit test avvia un ulteriore run. Stato CI da confermare prima di dichiarare i test superati.
- Fonti ufficiali modello e piano gratuito: https://developers.cloudflare.com/changelog/post/2026-07-28-models-require-workers-paid/ e https://developers.cloudflare.com/workers-ai/platform/pricing/ .


## Readiness backend più rigorosa — 27 novembre 2026
- Audit del codice ha individuato un falso positivo: `/api/v1/readiness` restituiva `ready` anche con database e autenticazione funzionanti ma nessun provider AI configurato. La chat non avrebbe comunque potuto generare risposte.
- Corretto: ora `ready` richiede database operativo, schema autenticazione presente e almeno un provider gratuito configurato e validato dal router. In assenza di provider, restituisce HTTP 503 e stato `degraded`. Il campo `provider_configuration` resta esplicito.
- Test aggiornato per il caso senza provider e aggiunto test con provider Cloudflare configurato tramite credenziali fittizie: verifica che il readiness sia positivo senza esporre chiavi o account ID.
- Commit backend: `e58a587916dbce007f0e45b0be21d20feda27bc7`.
- Commit test: `746ff0bc9d98e46c200576f63dbf15691f65833a`.
- Run backend sul commit test: `46062054725`, in coda/in esecuzione al momento della registrazione. Non dichiarare superati questi nuovi test fino al completamento con successo.
- Il readiness verifica la configurazione, non la raggiungibilità effettiva del provider né la quota residua; il primo messaggio reale resta il test end-to-end decisivo.


## Aggiornamento audit Multi-Provider — 27 novembre 2026
- Esteso l'audit dei provider oltre Cloudflare/Groq: valutati NVIDIA Build, Mistral, Cohere, SambaNova, Gemini, OpenRouter, Z.ai e SiliconFlow.
- Decisione: non aggiungere provider alla rotazione privata sulla sola base di un badge 'free'. NVIDIA Build trial dichiara registrazione input/output e uso per migliorare i servizi; Mistral Labs non offre opt-out/ZDR e ZDR è documentato per pay-as-you-go; Cohere resta trial/prototipazione senza evidenza sufficiente di garanzie privacy e idoneità produzione; SambaNova richiede metodo di pagamento/acquisto crediti; Gemini/OpenRouter non approvati per chat privata per le ragioni già documentate.
- Pool candidati per la chat privata: Cloudflare Workers AI e GroqCloud, entrambi ancora subordinati a verifica account-level no-card, hard-stop e policy dati. Nessun provider attivo, nessuna chiave/account creati.
- Z.ai e SiliconFlow restano in valutazione: servono prove ufficiali sufficienti su piano gratuito permanente, no-card, hard-stop e trattamento prompt prima di qualsiasi integrazione.
- Documento dettagliato: docs/AI_PROVIDER_FREE_TIER_AUDIT_2026-11-23.md.
- Fonti pubbliche: https://build.nvidia.com/fastino/gliner2-pii ; https://docs.mistral.ai/inference/model-lifecycle ; https://docs.mistral.ai/admin/monitor-comply/zero-data-retention ; https://docs.cohere.com/docs/rate-limits ; https://cloud.sambanova.ai/plans ; https://ai.google.dev/gemini-api/docs/pricing.
- Questa è una verifica documentale; non è un test account-level né un'integrazione runtime.


## Decisione utente sui provider gratuiti — 27 novembre 2026
- L'utente accetta che i provider gratuiti possano utilizzare prompt/risposte per migliorare i propri prodotti. Tale uso dei dati non è più motivo automatico di esclusione; le condizioni restano da comunicare.
- Priorità aggiornata: zero costi e nessuna possibilità di addebito; API Free realmente utilizzabile; hard-stop prima di qualsiasi piano a pagamento; compatibilità e stabilità; informativa sull'uso dei dati.
- Gemini Free e OpenRouter modelli `:free` possono essere considerati nel pool; il router già supporta Gemini/OpenRouter/Groq/Cloudflare. OpenRouter resta strettamente limitato a ID `:free`; non acquistare mai crediti per aumentare il limite.
- Cohere Trial API è candidato aggiuntivo (trial gratuito limitato; adapter API/streaming da implementare e testare). Mistral API non è attualmente gratuito: la documentazione dichiara che Free mode non include API access e che API richiede billing activation/pay-as-you-go. SambaNova resta escluso finché richiede pagamento.
- Audit dettagliato e fonti ufficiali aggiornate in `docs/AI_PROVIDER_FREE_TIER_AUDIT_2026-11-23.md`.
- Non sono stati creati account, API key, metodi di pagamento, crediti o servizi. Nessun provider è attivo fino a configurazione autorizzata.


## Ricognizione estesa provider AI — 27 novembre 2026
- Ricerca web ampliata a provider globali e regionali: Gemini, Groq, Cloudflare, OpenRouter, Cohere, Z.AI, SenseNova, SEA-LION, Synap/Linkrra, Novita AI/Apodex, SiliconFlow, SambaNova, Cerebras, NVIDIA, Mistral, DeepSeek, Hugging Face, GitHub Models, OpenAI, Anthropic, Together, Fireworks, Replicate, Nebius e altri.
- Evidenza di API gratuite pubbliche trovata per Gemini Free, Groq Free, Cloudflare Workers AI Free, OpenRouter modelli `:free`, Cohere Trial, Z.AI Flash, SenseNova Token Plan beta, SEA-LION POC, Synap free tier; Novita espone Apodex 1.1 Mini a prezzo Free ma quota/account/hard-stop non sono ancora dimostrati.
- Distinzione mantenuta tra gratuità ricorrente, quota trial, prezzo modello $0, crediti promozionali e accesso web/chat: non sono equivalenti.
- Mistral API Free mode non include API access; GitHub Models è ritirato dal 30 luglio 2026; Cerebras è emerso come trial a crediti con metodo di pagamento verificato; DeepSeek e altri servizi non hanno dimostrato una quota ricorrente gratuita no-card; SiliconFlow e SambaNova richiedono ulteriore verifica ufficiale.
- Graduatoria: Cloudflare/Groq prioritari; Gemini/OpenRouter :free già supportati; Cohere richiede adapter; Z.AI/SenseNova da verificare; SEA-LION/Synap sperimentali; Novita da verificare prima di qualsiasi integrazione.
- Nessun account, chiave, credito, metodo di pagamento, deploy o provider attivato. Nessun test API reale con credenziali.
- Rapporto completo: `docs/AI_PROVIDER_FREE_TIER_AUDIT_2026-11-23.md`.
- Fonti ufficiali principali: https://ai.google.dev/gemini-api/docs/pricing ; https://console.groq.com/docs/rate-limits ; https://developers.cloudflare.com/workers-ai/platform/pricing/ ; https://openrouter.ai/collections/free-models/ ; https://docs.cohere.com/v2/docs/rate-limits ; https://docs.mistral.ai/admin/billing-usage/usage-limits/ ; https://docs.github.com/en/github-models ; https://novita.ai/pricing ; https://sea-lion.ai/try-sea-lion/ ; https://sensetime.com/en/faq ; https://synap.linkrra.com/free .
- Stato: audit documentale esteso registrato; verifiche account-level, termini per regione e test compatibilità restano aperti. Nessuna integrazione runtime autorizzata automaticamente.


## Cohere adapter implementation — 27 November 2026
- Added Cohere to `services/api/app/providers/free_router.py` provider order and environment validation.
- Added Cohere v2 endpoint `https://api.cohere.com/v2/chat` with Bearer authentication.
- Added non-streaming parser for `message.content[]` text blocks and streaming SSE parser for `delta.message.content.text` events.
- Preserved free-only attestation requirements and fail-closed behavior: 401/402/403 persistently disables the provider; 429 enters cooldown; no paid fallback.
- Added tests for Cohere non-streaming, SSE streaming, 402 hard-disable/no retry, and mandatory no-payment attestation in `services/api/tests/test_free_router.py`.
- Official docs: https://docs.cohere.com/v2/reference/chat-stream ; https://docs.cohere.com/v2/docs/chat-api ; https://docs.cohere.com/v2/docs/rate-limits
- Cohere official trial keys: free but limited; 1,000 calls/month and 20 req/min for listed Chat models. Account-level no-card, model eligibility and hard-stop still require verification.
- No account/key created, no provider activated, no live API call. Tests are added but have not yet been executed/CI verified.


## Z.AI adapter implementation — 27 November 2026
- Official pricing page confirms input and output prices of Free for `glm-4.7-flash`, `glm-4.5-flash`, and `glm-4.6v-flash`: https://docs.z.ai/guides/overview/pricing
- Added Z.AI OpenAI-compatible adapter using `https://api.z.ai/api/paas/v4/chat/completions`.
- Added hard-coded allowlist for the three official zero-price model IDs; paid and non-listed models are rejected before HTTP calls.
- Added tests for all three allowed model IDs, rejection of paid model IDs, normalized chat response and persistent disable on HTTP 402 / insufficient balance.
- Z.AI API developer terms say End User Content is not used to improve services unless explicitly agreed; disclose applicable terms. Public docs do not settle no-card requirement or public rate limits for every account/region.
- No account/key created, no provider activated, no live request. Account-level no-card and quota hard-stop verification remains mandatory.


### Synap free-tier adapter — 27 novembre 2026
- Aggiunto `synap` al router backend con endpoint OpenAI-compatible `https://synap402.com/v1/chat/completions`.
- Allowlist rigida: solo `qwen3-coder-30b`; ogni altro modello viene rifiutato in fase di configurazione.
- Chat non-streaming e SSE standard normalizzati nel formato SuperIA.
- HTTP 402 disabilita il provider; per sicurezza anche HTTP 429 lo disabilita persistentemente, senza retry automatico. Nessun fallback verso crediti/modelli a pagamento.
- Le cinque attestazioni free-only restano obbligatorie. Nessun account o token creato e nessun provider attivato.
- Test aggiunti per allowlist, chat, streaming, 402/429, persistenza della disattivazione e assenza di seconda chiamata.
- Fonte provider: https://synap.linkrra.com/free.html ; privacy: https://synap.linkrra.com/privacy.html ; termini: https://synap.linkrra.com/terms.html.
- Commit codice: `2770c7c11f0a3b0b20df2aae2cca64ecde726b90`; commit test: `a66c7297b1724abd5af007b3b28d572a2305318c`.
- CI backend sul commit test da confermare. L'adapter resta non configurato finché non viene verificato il singolo account Free/no-card.


### Esito suite backend Synap — 27 novembre 2026
- Il primo run test sul commit `a66c7297` ha rilevato un difetto esclusivamente nel fixture SSE: il testo di test conteneva escape letterali anziché newline. Nessun errore nella logica dell'adapter; 158 test erano già passati.
- Fixture corretto nel commit `5959c4664f8e1615a1bbcb19f8d2107eefb13ba3`.
- Run GitHub Actions `46063864065`: **success**; pytest **159 passed, 1 warning**, in 1,80 s.
- Il risultato convalida i test mock del router e dell'adapter; non è una chiamata API reale e non attiva Synap. Restano necessari verifica account Free/no-card e test end-to-end dopo autorizzazione di credenziali e backend.


### SambaNova Cloud Free Tier — adapter aggiunto, 27 novembre 2026
- Verificata la documentazione ufficiale: il Free Tier si applica senza metodo di pagamento collegato; Developer Tier solo con metodo collegato.
- Limiti pubblicati per ciascun modello Free Tier di produzione: 20 RPM, 20 RPD, 200.000 TPD.
- Allowlist in codice limitata a `DeepSeek-V3.1`, `Meta-Llama-3.3-70B-Instruct`, `gpt-oss-120b`. Esclusi i modelli Preview, perché non raccomandati per produzione.
- Endpoint OpenAI-compatible `https://api.sambanova.ai/v1/chat/completions`, Bearer key, supporto streaming SSE.
- HTTP 402 disabilita il provider; HTTP 429 disabilita persistentemente il provider per evitare retry automatici oltre la quota gratuita.
- Restano obbligatorie tutte le attestazioni free-only. Nessun account o token creato; nessun provider attivato.
- Privacy documentata: Customer Content trattato per erogare il servizio; query log e dati d'uso non contenenti Customer Content possono essere usati per migliorare i servizi. Disclosure necessaria nell'app.
- Fonti ufficiali: https://docs.sambanova.ai/docs/en/models/rate-limits ; https://cloud.sambanova.ai/dashboard ; https://sambanova.ai/cloud-end-user-license-agreement.
- CI backend sul commit dei test da confermare.


### Chiusura verifica SambaNova e audit candidati — 27 novembre 2026
- Suite backend sul commit `72f0249f4968e44ce0272b34a5c569fbb93335ae`: **172 passed, 1 warning**, GitHub Actions run `46064211110` concluso `success`.
- I fallimenti precedenti sui commit intermedi erano dovuti a un test obsoleto che ancora si aspettava l'esclusione di SambaNova; aggiornato il test per richiedere invece tutte le attestazioni account Free. Nessun errore residuo nella suite sul commit di test corretto.
- Provider esclusi o non integrati dopo verifica: Aion Labs (carta richiesta per attivare API key), Typhoon (ricerca/prototipazione e produzione indirizzata al partner a pagamento; termini consentono training sugli input), Regolo (solo trial gratuito di 30 giorni poi PAYG), Novita (prezzi/referral credit, non quota ricorrente), LLM7 (no downstream gateway senza autorizzazione scritta), NVIDIA NIM hosted (limiti/hard-stop/produzione non sufficientemente verificati).
- Documentazione completa nell'audit `docs/AI_PROVIDER_FREE_TIER_AUDIT_2026-11-23.md`.
- SambaNova resta spento fino a verifica account individuale e inserimento manuale delle attestazioni; nessun account/API key creati. La CI sul successivo commit documentale è indipendente dai test codice già superati.


### Verifica provider SenseNova e riconciliazione audit — 27 novembre 2026
- Verificata la pagina ufficiale Token Plan: piano Free pubblico in beta, 1.500 chiamate per modello ogni 5 ore; la pagina consultata elenca SenseNova 6.7 Flash-Lite e U1 Fast. La FAQ ufficiale conferma che occorre registrazione e creazione di API key.
- Una comunicazione ufficiale successiva promuove U1.5 Lite, mentre la documentazione API pubblica reperita descrive altre generazioni di modelli/endpoint. Non è ancora dimostrata l'idoneità dell'account dall'Italia, l'assenza di carta/metodo di pagamento né il blocco economico al termine della beta.
- Decisione: SenseNova resta candidato sperimentale, non integrato e non attivato; nessun account, token o test API reale creato.
- Rettificato l'audit provider: le precedenti righe che escludevano SambaNova per carta/acquisto crediti erano obsolete. L'adapter SambaNova è presente e i test sono superati; il provider resta disattivato fino alla verifica account-level e alle attestazioni free-only.
- CI backend: commit test `72f0249f4968e44ce0272b34a5c569fbb93335ae` — 172 passed, 1 warning; workflow sul commit documentale `2777188867f335c59c3ae0f6a6f2762593144548` — run `46064312749` success.
- Fonti: https://www.sensenova.ai/token-plan ; https://sensetime.com/en/faq ; https://sensetime.com/en/news/sensenova-u1-5-lite-token-plan-20260911-1741.


### Verifica SEA-LION API hosted — 27 novembre 2026
- La pagina ufficiale riserva l'API gratuita al POC (10 RPM) e indirizza la produzione ai cloud partner; la guida richiede una trial key dal Playground.
- L'annuncio SEA-LION v5 specifica che le trial key non sono destinate alla produzione. I pesi open source non equivalgono a un endpoint API hosted gratuito per un gateway multiutente.
- Decisione: SEA-LION escluso dalla rotazione automatica di produzione; nessun account/chiave/test reale creato.
- Fonti: https://sea-lion.ai/try-sea-lion/ ; https://docs.sea-lion.ai/guides/inferencing/api ; https://sea-lion.ai/blog/announcing-sea-lion-v5-our-largest-model-frontier-level-performance-and-open/.


## Ricognizione provider aggiuntivi — 27 novembre 2026
- Requesty: piano Free pubblico $0, 200 richieste/giorno, senza carta e modelli a costo zero. Non integrato: i termini vietano rivendita/sublicenza senza consenso scritto; l'uso multiutente di SuperIA richiede autorizzazione specifica. Training Permitted Models possono trattenere e addestrare sui prompt; logging self-serve è attivo per default fino a 30 giorni. Fonti: https://www.requesty.ai/pricing ; https://www.requesty.ai/terms ; https://www.requesty.ai/privacy.
- AxForge: escluso perché i termini richiedono un controllo carta Stripe per sbloccare i 3M token/30 giorni, nonostante nessun addebito per il controllo; quota lancio modificabile. Fonte: https://axforge.ai/terms.html.
- Hugging Face Inference Providers: escluso come free tier stabile; utenti Free senza crediti mensili inclusi nella documentazione attuale, con possibilità di pay-as-you-go/acquisto crediti. Fonte: https://huggingface.co/docs/inference-providers/en/pricing.
- Nessun account/chiave/API call creati; nessun provider aggiunto al router o attivato.


### Verifica micro-fase 26 — heartbeat SSE e rinnovo lease — 27 novembre 2026
- Commit `c066ed8faf2bd6ab06d6a02fc224bf87a14360ee`: aggiunto test con provider lento che verifica heartbeat SSE (`: keep-alive`), emissione degli eventi `delta` e `done` e rinnovo ripetuto della lease associata allo stesso request ID.
- GitHub Actions Backend tests run `46075657157`: **completed / success**.
- Il test dimostra il comportamento backend in ambiente CI; non dimostra ancora il comportamento dietro un proxy di staging né su un telefono Android fisico.
- Micro-fase 26 resta quindi **In attesa di verifica pratica**. Non sono stati attivati hosting, database esterno, provider o pairing pubblico; nessun APK creato.


### Cancellazione stream e recupero immediato — 27 novembre 2026
- Commit `a676fe67fe0bdfcca5ee542221160cae7b9e86d2`: test backend verifica la propagazione della cancellazione al provider quando il consumer interrompe lo stream.
- Verificato che la richiesta non completata viene rilasciata e che lo stesso request ID può essere reclamato subito con un nuovo fencing token, senza attendere la lease scaduta.
- GitHub Actions Backend tests run `46075950792`: **completed / success**.
- Lato Android esiste già la disconnessione di `HttpURLConnection` in risposta a `CancellationException`; non è ancora stata verificata contro un server staging reale. I test unitari Android correnti non simulano ancora un server SSE lento/interrotto.
- Micro-fase 26 resta in attesa per proxy reale e verifica pratica Android/dispositivo fisico. Nessun APK o deploy.


### Verifica unit test Android — hook di cancellazione HTTP — 27 novembre 2026
- Commit `f900f2e5bc885c6484372f2305324609fb3870b0`: isolata la registrazione del callback che chiude `HttpURLConnection` quando la coroutine viene cancellata.
- Commit `dfe75ac17b358ec3d5ef1266709bdce9751a7b02`: aggiunti due test unitari, uno per la disconnessione in caso di cancellazione e uno per il completamento normale.
- Android unit tests run [46076365329](https://github.com/damianoavvocato-star/SuperIA/actions/runs/46076365329): **completed / success**. Backend tests run [46076365260](https://github.com/damianoavvocato-star/SuperIA/actions/runs/46076365260): **completed / success**.
- Limite della prova: il test esercita direttamente l'hook con una connessione finta; non simula ancora una richiesta SSE reale bloccata su rete. Servono ancora test d'integrazione dietro proxy/staging e prova su dispositivo Android fisico.
- Micro-fase 26 resta **In attesa di verifica pratica**. Nessun hosting/database/provider esterno attivato; nessun APK creato.


### Aggiornamento verifica cancellazione SSE Android — 28 novembre 2026
- Commit `a35a1ed27dbade13c6964f31aaf2cbd00bc252eb`: quando la chiusura HTTP provocata dalla cancellazione sblocca la lettura SSE, il client ora controlla lo stato della coroutine e rilancia una `CancellationException` invece di classificare la chiusura come errore di stream.
- GitHub Actions Android fast checks run [46112002868](https://github.com/damianoavvocato-star/SuperIA/actions/runs/46112002868): **completed / success**. Il job unit test è verde; i test strumentali sono stati saltati.
- GitHub Actions Backend tests run [46112002856](https://github.com/damianoavvocato-star/SuperIA/actions/runs/46112002856): **completed / success**.
- Evidenza limitata alla CI automatica. Mancano ancora prova attraverso hosting/proxy reale e test su telefono fisico; micro-fase 26 e gate 36 non sono chiusi. Nessun servizio esterno o APK attivato.


### Retry stream Android — 28 novembre 2026
- Estratta e testata la regola di ripresa: il primo delta del nuovo stream sostituisce il testo parziale obsoleto; i delta seguenti si aggiungono al nuovo testo.
- Test JVM: `retryFirstDeltaReplacesStalePartialOutput`, `retrySubsequentDeltasAppendToNewOutput`.
- Integrazione su `AssistantChatPanel.kt`, commit finale `1e7a4d4f7bc9c30960d46c2b41c90aea2469f26c`.
- Android fast checks [run 46114110421](https://github.com/damianoavvocato-star/SuperIA/actions/runs/46114110421): **SUCCESS**; unit test superati, test strumentali saltati.
- Backend tests [run 46114110434](https://github.com/damianoavvocato-star/SuperIA/actions/runs/46114110434): **SUCCESS**.
- La micro-fase 28 non è chiusa: resta da eseguire il collaudo strumentale di riavvio del processo e la ripresa end-to-end con backend/rete reali. Nessun APK.


### Audit test di riavvio processo Android — 28 novembre 2026
- Verificato il test esistente `ProcessRestartRecoveryInstrumentedTest.kt`: prima invocazione salva una richiesta pendente, il workflow esegue `adb shell am force-stop it.superiaprivata.app`, seconda invocazione verifica ripristino di request ID, payload, messaggio pendente e memoria cifrata.
- Il workflow `.github/workflows/android-build.yml` contiene ancora una modalità manuale strumentale, ma non deve essere avviata finché genera APK e la chat online non è completa.
- Il percorso strumentale usa `connectedDebugAndroidTest` e installa i pacchetti debug/app-test. Questo comporta la generazione di APK temporanei di test. In base al vincolo corrente di non generare APK intermedi, il workflow non è stato avviato.
- Il test esistente verifica il ripristino dello storage dopo force-stop, ma non dimostra il riavvio completo dell'interfaccia, il retry automatico/manuale fino al backend, né una connessione SSE reale. La ripresa resta esplicitamente manuale e richiede una verifica end-to-end separata.
- Esito: audit statico completato; prova strumentale non eseguita per rispettare il blocco APK. Micro-fase 28 resta **In attesa di verifica pratica**; nessun APK, deploy, provider o servizio esterno creato.


## Verifica CI — hardening risposta readiness free-only — 29 novembre 2026

- Commit applicativo `6bb830b7bb181cde6b6ec091dfd967635b97578e`: il client Android ora rifiuta una risposta `/api/v1/providers` che non dichiari esplicitamente `mode=free-only`, `paid_fallback=false` e un elenco provider valido.
- Commit test `fb252c84bd9357828ddf46dd05ce6e2b6d86cec2`: aggiunti test unitari per rifiuto di modalità non gratuita, fallback a pagamento, elenco provider mancante e accettazione del contratto free-only.
- Backend CI [run 46309203639](https://github.com/damianoavvocato-star/SuperIA/actions/runs/46309203639): SUCCESS sul commit `fb252c84bd9357828ddf46dd05ce6e2b6d86cec2`.
- Android unit CI [run 46309203601](https://github.com/damianoavvocato-star/SuperIA/actions/runs/46309203601): SUCCESS sul medesimo commit; job strumentale saltato, quindi nessuna prova su emulatore o telefono.
- Test router Cloudflare con corpo 429 in streaming: [run 46309048805](https://github.com/damianoavvocato-star/SuperIA/actions/runs/46309048805) SUCCESS sul commit `63ee0f7e77ed2b12944263a7657228103b337783`.
- Nessun APK creato. Nessun backend pubblicato, database persistente provisionato o provider reale attivato. Il gate chat online resta non superato fino a deploy HTTPS, PostgreSQL persistente, rate limiting reale, provider gratuito autorizzato e collaudo E2E su dispositivo.

## Verifica CI — hardening eventi SSE Android — 29 novembre 2026
- Commit verificato: `31efa66dec0eee06518f7421f9ec79335e2628c2` (test per il rifiuto degli eventi SSE non supportati; modifica client introdotta nel commit precedente `f1cc1551bbaa36e6a2d0407052edc3e0f0b777c9`).
- Backend GitHub Actions run `46309461924`: SUCCESS; job `test` completato, suite `services/api/tests` superata.
- Android GitHub Actions run `46309461911`: SUCCESS; job `android-unit-tests` completato, inclusi i test del parser SSE aggiornati.
- Job `android-instrumented-tests`: SKIPPED intenzionalmente. Nessun APK generato in questa verifica.
- La suite ora verifica che campi SSE sconosciuti non-evento (ad es. `id`, `retry`, campi custom) siano ignorati, mentre un tipo evento non previsto venga rifiutato. Il protocollo applicativo resta limitato a `delta`, `done` ed `error`.
- Limite: CI unitario non dimostra il funzionamento su backend pubblicato, provider reale o telefono fisico. Micro-fasi 31–36 restano aperte/bloccate secondo le dipendenze già elencate; non dichiarare pronta la chat online.

## Verifica CI — readiness provider effettivamente selezionabile — 29 novembre 2026
- Commit backend `3e8096ed79d0ef4a5fb29e912613294f86a99afa`: l'endpoint amministrativo `/api/v1/readiness` non considera più sufficiente la sola presenza di modelli configurati. Controlla ora lo stato operativo locale del router e richiede almeno un provider configurato, non disabilitato e fuori cooldown; se tutti i provider sono disabilitati/in cooldown, risponde 503 e `degraded`.
- Commit test `ee15239b76c661dffad14d995f5fc3869faf1757`: aggiornata l'aspettativa del caso provider disponibile e aggiunta regressione per provider configurato ma disabilitato.
- Backend CI run [46309903736](https://github.com/damianoavvocato-star/SuperIA/actions/runs/46309903736): SUCCESS sul commit test; suite completa superata (180 test).
- La run [46309899807](https://github.com/damianoavvocato-star/SuperIA/actions/runs/46309899807), partita sul commit intermedio tra modifica e test, ha fallito unicamente perché si aspettava il vecchio valore `configured` invece del nuovo `available`; il successivo commit di test ha aggiornato il contratto e la run finale è verde.
- Limite importante: `available` indica che un provider è configurato e non risulta disabilitato/in cooldown nel router; non verifica la validità live della chiave, la raggiungibilità del provider o il completamento di una risposta. Non equivale a test E2E né a produzione pronta.
- Nessun APK, deploy, account provider o servizio esterno creato. Gate chat online ancora aperto.

### Regressione readiness senza provider gratuiti — 29 novembre 2026
- Commit test `87f38986399233e90d2312a5ef47438ed068e92b`: aggiunto il caso in cui nessun provider free è configurato; il readiness amministrativo deve rispondere 503/degraded con `provider_configuration=none_configured`.
- Backend CI [run 46310139701](https://github.com/damianoavvocato-star/SuperIA/actions/runs/46310139701): **SUCCESS — 182 passed, 1 warning**.
- La run di documentazione [46310049425](https://github.com/damianoavvocato-star/SuperIA/actions/runs/46310049425) è anch'essa SUCCESS.
- Copertura readiness ora include provider disponibile, provider configurato ma disabilitato e nessun provider configurato. La prova non valida credenziali/endpoint reali; deployment e collaudo E2E restano bloccati.
- Nessun APK o servizio esterno creato.


## Verifica CI e audit hosting — 29 novembre 2026
- Android readiness-state tests: workflow [run 46310415759](https://github.com/damianoavvocato-star/SuperIA/actions/runs/46310415759) **SUCCESS**; job `android-unit-tests` completato con successo. Il job `android-instrumented-tests` è stato saltato intenzionalmente: non è stato avviato alcun test che produca APK.
- Backend: workflow [run 46310415721](https://github.com/damianoavvocato-star/SuperIA/actions/runs/46310415721) **SUCCESS**.
- Audit hosting aggiornato nel commit `e8db17cd2a8d60ddcdd041947fee85c0bb61ad3b`; relativa CI backend [run 46310469290](https://github.com/damianoavvocato-star/SuperIA/actions/runs/46310469290) **SUCCESS**.
- Prisma Postgres Free resta il candidato prioritario da verificare per staging; Aiven PostgreSQL Free è alternativa con limiti di inattività/connessioni; Vercel Hobby non è approvato per produzione finché il rate limiting condiviso richiesto non è dimostrato. Nessun account o database è stato creato, nessun servizio è stato attivato.
- Queste evidenze confermano test automatici e documentazione, non deploy, provider reale o chat end-to-end. Micro-fasi 31–36 e gate chat online restano aperti; nessun APK generato.


## Verifica CI — 29 novembre 2026
- Commit `cf223c0c2e76bfd4149c549eddbf99ea6556eebe`: test unitari Android **success** (GitHub Actions run `46311603403`); test backend **success** (run `46311603309`).
- I test Android confermano anche il rifiuto di una riga SSE oltre 128 KiB prima di accumularla interamente; restano i limiti esistenti su evento SSE e risposta complessiva.
- Il primo tentativo del test Android aveva fallito per un riferimento Kotlin non risolto alla costante; il test è stato corretto usando il limite esplicito e la nuova esecuzione è riuscita.
- I test strumentali sono stati intenzionalmente saltati. Nessun APK è stato generato o distribuito.
- Questa verifica CI non chiude i gate di deploy HTTPS, PostgreSQL persistente, rate limiting edge, provider reale e collaudo end-to-end su telefono.

## Aggiornamento — limite risposta SSE in byte UTF-8 (29 novembre 2026)
- Backend: limite cumulativo di 128 KiB misurato sui byte UTF-8; il frammento che supera il limite non viene aggiunto alla risposta accumulata.
- Android: il parser SSE applica lo stesso limite sui byte UTF-8, mantenendo i limiti separati su riga ed evento.
- Test backend: rifiuto oltre limite, rilascio del claim dopo errore, accettazione al limite esatto e superamento tramite caratteri multibyte.
- Test Android: accettazione di 128 KiB esatti e rifiuto del testo Unicode che supera 128 KiB in byte pur avendo meno caratteri.
- Commit Android/backend: `c45b536569156e0453b4e30511d48551b8541b3d`.
- Backend CI run `46318832733`: **completed / success**.
- Android fast checks run `46318833003`: **completed / success**; job unitari verde. Il job strumentale è stato **skipped** intenzionalmente: nessun APK o test su emulatore/telefono.
- Questo controllo verifica i limiti di memoria del flusso, non dimostra ancora la disponibilità di un provider reale né il completamento end-to-end della chat online.

## Ulteriore protezione — stream SSE in ingresso dai provider (29 novembre 2026)
- Il router backend rifiuta le righe SSE dei provider superiori a 64 KiB prima di tentare il parsing JSON; in assenza di testo già inviato può proseguire verso un altro provider gratuito approvato, senza mai ricorrere a provider a pagamento.
- Test di regressione: una riga SSE upstream oltre il limite viene rifiutata e non viene interpretata come JSON.
- Commit verificato: `de027ef7060c8dacaae968603c31cf3d60f8248d`.
- Backend CI run `46319038387`: **completed / success**.
- Nota tecnica: il limite protegge la fase di parsing/interpretazione; il decoder HTTPX costruisce la singola riga prima che il router possa misurarla. Non va descritto come limite assoluto della memoria di rete.




## Aggiornamento — readiness completa per la chat idempotente (30 novembre 2026)
- Il controllo amministrativo `/api/v1/readiness` ora verifica anche il segreto `SUPERIA_CHAT_IDEMPOTENCY_KEY` (minimo 32 caratteri) e inizializza/verifica la tabella persistente `chat_requests`.
- La readiness resta **degraded / HTTP 503** se il segreto manca o è troppo corto, oppure se la tabella non è disponibile; non basta più avere un database raggiungibile, un dispositivo registrato e un provider configurato.
- Il nuovo campo operativo `chat_idempotency` distingue `ok`, `not_configured` e `unavailable`. Non espone segreti né contenuti delle conversazioni.
- Test aggiunti: readiness positiva solo con provider gratuito configurato e archivio idempotenza pronto; readiness negativa quando il provider è disponibile ma manca il segreto di idempotenza.
- Commit codice: `65822a334550032ecc63abc21e0049be6ff7f339`; commit test: `c03420d5a4f42d0502cb2c58a7c8192802ad2819`. CI backend da verificare.
- Nessun provider reale è stato attivato; nessun servizio esterno è stato creato; nessun APK è stato generato.



## Sicurezza configurazione — modalità gratuita predefinita (30 novembre 2026)
- Corretto `render.yaml`: lo staging predisposto non deve impostare `SUPERIA_FREE_ONLY=false`; ora il valore predefinito è `true`.
- Corretto anche `services/api/.env.example`: i nuovi ambienti locali partono in modalità gratuita. Ogni provider resta comunque disabilitato finché non sono presenti tutte le attestazioni, la chiave e il modello esplicitamente ammesso.
- La modalità gratuita non abilita automaticamente provider né crea account o credenziali. Il router continua a rifiutare configurazioni incomplete o non approvate.
- Commit configurazione Render: `c13e9c39405e5d963dd8a3391b127f08b16e0c7f`; commit template ambiente: `bfa420c707bccbc74b7897a46666bbf6d0d4c990`. Test CI da verificare.
- Nessun deploy o APK eseguito.



## Correzione modalità gratuita predefinita — 30 novembre 2026
- Il manifest di staging `render.yaml` ora imposta `SUPERIA_FREE_ONLY=true`; il template `services/api/.env.example` adotta lo stesso default.
- Aggiunto test di regressione: se vengono configurate credenziali provider con `SUPERIA_FREE_ONLY=false`, il router rifiuta l'avvio/configurazione. Questo impedisce che una futura configurazione staging disattivi accidentalmente il vincolo gratuito.
- Commit Render: `c13e9c39405e5d963dd8a3391b127f08b16e0c7f`; template: `bfa420c707bccbc74b7897a46666bbf6d0d4c990`; test: `f4341f0ecc7a0ffbc5f6a907fcd1890ade40ae34`.
- Verificato sul branch `main`: entrambi i file di configurazione contengono il valore `true` e il test di regressione è presente. Il connettore GitHub non ha restituito status CI per il commit più recente: esito dei test ancora da confermare.
- Nessun provider abilitato, nessun deploy, nessun account/chiave creati e nessun APK generato.


## Audit readiness provider — 30 novembre 2026
- Verificato il commit di testa `7b68ef815f92cc0eb79df56625c17241a2458ae7`; il controllo combinato CI restituisce nessuno status pubblicato per questo commit. La ricerca delle run collegate non restituisce run: non dichiarare quindi CI superata.
- Audit del codice: `/api/v1/readiness` usa `provider_status()` e il campo `available`, che in `free_router.py` significa soltanto provider configurato, non disabilitato e fuori cooldown locale. Non esegue una richiesta di prova al servizio upstream. Quindi non equivale a verifica di connettività, credenziali ancora valide, quota gratuita residua o disponibilità effettiva del modello.
- Conseguenza: la readiness attuale è un controllo di configurazione, database e stato locale; non va presentata come prova che la chat online sia operativa. Prima del gate finale occorre un controllo upstream esplicito, deliberato e documentato, da eseguire soltanto dopo configurazione autorizzata di un provider gratuito reale, evitando probe automatici che consumino quota.
- Nessun provider contattato, nessun segreto modificato, nessun servizio esterno attivato e nessun APK creato durante questo audit.


## Probe upstream esplicita e readiness fail-closed — 30 novembre 2026
- Aggiunto endpoint amministrativo `POST /api/v1/admin/provider-probe`: invia una sola richiesta breve al provider attualmente selezionato. È intenzionale e può consumare quota gratuita; richiede token amministratore. Risposte ed errori sono minimizzati e non espongono credenziali.
- `/api/v1/readiness` non interpreta lo stato locale `ready` del router come prova upstream. Richiede una prova amministrativa riuscita, persistita nel database condiviso e ancora valida (15 minuti), associata a provider, modello, endpoint e impronta della chiave correnti. Una modifica di configurazione o credenziali rende la prova precedente non valida.
- Test aggiunti: probe amministrativa autorizzata, rifiuto senza token admin, readiness che non confonde configurazione/cooldown con connettività upstream; il test della probe verifica una sola chiamata non-streaming.
- Commit codice: `49a04df242d6a49d7268559076cb608129d93a9d`; test: `63932f416a4bb1314ba7f03b266c1c0e7239abf3`, rifinitura test: `ca0adf2b31bf1df6f539e0a49812a2393bfa92e3`.
- La probe non è stata eseguita su provider reale: nessun provider o account esterno è configurato/attivato da questo intervento. CI per questi commit non ancora verificata.


## Aggiornamento 30 novembre 2026 — readiness e rate limiting condiviso
- CI backend sul commit `81ba429909cb715389db2984ffac10ea0333d8c2`: run `46367057035` conclusa con successo. La correzione del test readiness tramite la factory provider effettiva è verificata.
- Aggiunto `services/api/app/rate_limits.py`: contatore a finestra fissa, condiviso tramite database configurato, con UPSERT atomico e una sola riga per chiave/dispositivo. Compatibile con SQLite per sviluppo/test e PostgreSQL per ambienti distribuiti.
- `POST /api/v1/chat/stream` applica un limite iniziale di 30 richieste per dispositivo autenticato ogni 60 secondi. Il superamento restituisce HTTP 429 con `Retry-After`; se il database del limiter non è disponibile, la richiesta fallisce chiusa con HTTP 503. Non usa IP o header di forwarding per identificare il dispositivo.
- Test aggiunti per limite, reset della finestra, comportamento fail-closed e integrazione PostgreSQL. Backend CI run `46367619335` sul commit `ea6ced791627af57121abcae8352debe665437aa`: **success**, 196 test superati, 1 warning; il test PostgreSQL è incluso nella suite.
- Il pairing resta intenzionalmente bloccato senza conferma della protezione edge/WAF effettiva. Il rate limit per dispositivo non sostituisce la difesa IP sul gateway per l'endpoint pubblico di pairing.
- Il rate limiting non risolve da solo abuso distribuito di più dispositivi; le soglie sono iniziali e andranno calibrate con telemetria minimizzata prima del rilascio.
- Nessun PostgreSQL persistente di produzione è stato provisionato o collegato; il PostgreSQL CI è effimero e serve solo per test. Nessun provider reale è stato interrogato o attivato.
- Vincolo aggiornato: nessun APK, nemmeno debug/CI, prima che la chat online sia completa e pronta per il collaudo concordato.


## Chiarimento vincolante — 30 novembre 2026
Le autorizzazioni storiche del 24 novembre per APK debug temporanei in CI sono revocate. Da questa data non avviare workflow Android che generano APK, build debug/release o test strumentali che li impacchettano, fino a quando la chat online non sarà completa e pronta per il collaudo concordato.


## Verifica CI — 30 novembre 2026
- Backend tests run `46367619335`, commit codice `ea6ced791627af57121abcae8352debe665437aa`: **success**.
- Risultato pytest: **196 passed, 1 warning**. Il job ha avviato il servizio PostgreSQL CI e completato la suite; il test del contatore rate limit PostgreSQL è incluso.
- La documentazione è stata poi allineata al vincolo attuale: commit `f09f7be8fcf2f11ebdf7d0c36481b41b068dcd8a`. Le vecchie autorizzazioni per APK debug temporanei del 24 novembre sono revocate.


- Stato Fase 14 aggiornato: il rate limit condiviso per chat è presente e testato in CI; restano da calibrare le soglie e da configurare/provare la protezione edge/IP del pairing.


## Probe upstream persistente e readiness vincolata alla configurazione — 30 novembre 2026
- Aggiunto `services/api/app/provider_probe_state.py`: archivio condiviso `provider_probe_results` nel database applicativo, con provider, modello, fingerprint della configurazione e timestamp. Nessuna chiave API in chiaro viene memorizzata.
- Il fingerprint è calcolato dal backend usando provider, endpoint, modello e digest della chiave attuale. Una rotazione della chiave, un cambio endpoint o modello rende non valida la vecchia probe.
- `POST /api/v1/admin/provider-probe` persiste il risultato soltanto dopo una risposta non vuota con identità provider/modello verificabile. Errori o assenza di provider invalidano le probe precedenti. La validità scade dopo 15 minuti; non ci sono probe automatiche.
- `/api/v1/readiness` richiede ora una probe persistita e recente per un provider ancora disponibile e configurato. La vecchia variabile manuale `SUPERIA_UPSTREAM_PROVIDER_PROBE_CONFIRMED` non è più usata.
- Test aggiunti per scadenza, mismatch modello/fingerprint e timestamp futuri; test probe API aggiornato con identità fake verificabile.
- CI intermedia sul commit `c7dba83beb7cfc8919957d3a2469f763f2678593`: run `46368036030` **success**, 196 passed, 1 warning. Questa run precede l'ultimo test database e la correzione finale del gate readiness.
- CI sul commit codice `61f28fb23a716260d33008491006dcbe51e3fc0d`: run `46368092119` **success**, 198 passed, 1 warning; include i test di persistenza, scadenza e binding della probe.
- La probe non è stata eseguita su alcun provider reale. Nessun provider/account/chiave o servizio esterno è stato creato o attivato.


## Ottimizzazione inizializzazione archivi condivisi — 30 novembre 2026
- Il rate limiter chat non esegue più `CREATE TABLE IF NOT EXISTS` a ogni richiesta. La tabella `rate_limit_counters` viene predisposta dal controllo amministrativo `/api/v1/readiness`; se la predisposizione non riesce, il readiness resta degradato e le richieste chat continuano a fallire chiuse.
- Anche la tabella `provider_probe_results` viene predisposta durante readiness; la verifica di freschezza della probe è ora sola lettura e non esegue DDL nel percorso di controllo.
- Il readiness espone `shared_stores` e lo richiede per dichiarare `ready`. I test API inizializzano esplicitamente il rate limiter nel fixture e il test PostgreSQL prepara lo schema prima di usarlo.
- Commit: `474d6f4185768aae8673754dca25aa67f928a24b`, `7f8cc29229d41802cc206dffe27b3c6d0a289791`, `2d6090f13c5f7444a9b0357783d73d26e64e3fb3`, `557e7c983a32f3affefe4d9ec9d9214f9819098d`, `f0a6cadb3d26d2bf8aeb59f030503f3327418c12`, `6e3af44cb6ca9bff84b2ddb5694e503dbbadcc76`.
- Stato CI dei commit più recenti: al momento della registrazione non risultano status pubblicati; non dichiarare i test superati finché la run backend non è verificata.
- Nessun PostgreSQL persistente provisionato, nessun deploy, nessun provider reale interrogato/attivato e nessun APK generato.


## Idempotenza chat senza DDL nel percorso di invio — 30 novembre 2026
- `claim_chat_request()` non crea più tabelle né applica migrazioni durante ogni messaggio: lo schema e la migrazione compatibile di `chat_requests` sono predisposti dal controllo amministrativo `/api/v1/readiness`.
- Se l'archivio idempotenza non è disponibile, `POST /api/v1/chat/stream` restituisce HTTP 503 con messaggio sanitizzato invece di propagare un errore database non gestito.
- I test unitari inizializzano esplicitamente lo schema prima dei claim; aggiunta regressione API per il 503 fail-closed. Nessun test CI del nuovo insieme di commit è ancora confermato: status GitHub non pubblicati al momento dell'aggiornamento.
- Commit aggiuntivi: `c2f4347d4fc3207afd8c7785e247e1bc5459f388`, `071b7572d2252ea5882e4196215861c345ae89a3`, `8dcf8a0048b1c334526cd92486253a6eaa974d64`, `ac82a886c439aa2893be7d851a32c0d1ca6478f8`, `9301d1f5338968e4146c6545a073f0caaa0949bf`.
- Il readiness ora prepara tutti e tre gli archivi condivisi: `chat_requests`, `rate_limit_counters`, `provider_probe_results`. PostgreSQL persistente reale e deploy restano non configurati.
- Nessun APK generato; nessun provider o servizio esterno attivato.


## Audit persistenza PostgreSQL e test readiness — 30 novembre 2026
- Verificato che `services/api/requirements.txt` include `psycopg[binary]` e che la CI backend avvia PostgreSQL 16 come servizio temporaneo, impostando `SUPERIA_TEST_POSTGRES_URL`; i test d'integrazione PostgreSQL sono quindi eseguiti in CI quando il workflow parte.
- Verificato il vincolo di ambiente: `_auth_database_path()` usa `validate_deployment_database_url()`; staging/production richiedono PostgreSQL e su Vercel l'ambiente di piattaforma prevale su `SUPERIA_ENVIRONMENT`. `render.yaml` dichiara `SUPERIA_ENVIRONMENT=staging` e richiede `SUPERIA_DATABASE_URL` come variabile esterna non sincronizzata.
- Audit transazioni: le operazioni di claim/lease/completamento/fallimento, rate limit e probe effettuano commit espliciti dopo la mutazione; PostgreSQL usa UPSERT atomici e il rate limiter legge il conteggio con `RETURNING`. Le connessioni vengono chiuse a fine operazione; non è stato introdotto pooling.
- Corretto il set di test readiness dopo l'aggiunta del campo `shared_stores`: gli assert JSON ora verificano lo stato dei tre archivi in tutti gli scenari (provider configurato, disabilitato o assente). Commit test: `308a054a14b235a8d262c7f4f216bfe752319e3a`, `2f3f3071db21142aa6527cebf2584763fb8a84ab`.
- CI sul commit più recente: GitHub non espone ancora status associati al commit; non dichiarare i test superati finché non viene verificata una run conclusa.
- Limiti residui: il database PostgreSQL di staging/produzione non è stato provisionato né collegato; il servizio PostgreSQL CI è effimero e non sostituisce la persistenza reale. La tabella rate-limit mantiene una riga per scope/dispositivo e non è stata ancora definita una politica di retention per dispositivi dismessi.
- Nessun deploy, nessun provider reale interrogato/attivato, nessun APK generato.


## Retention contatori anti-abuso — 30 novembre 2026
- Aggiunta `prune_rate_limit_store()`: elimina scope/dispositivi inattivi da oltre 24 ore; il controllo viene eseguito solo durante la readiness amministrativa, mai sul percorso di ogni messaggio.
- La retention è validata (durata positiva) e usa una DELETE parametrizzata con commit esplicito. Aggiunti test SQLite per conservare gli scope attivi e test d'integrazione PostgreSQL nel servizio temporaneo della CI.
- Commit: `54b4a3fb29f472424a0324cfd34b1536f660b68d`, `a50cc6ab46a5fdf4d8cdb597197fb06e16d40713`, `bde612a7d65df354693f53ea527f216a82014e2d`, `e65b79650b31f874aae0e37f051abf13e3a75f8c`.
- Stato CI del commit più recente: nessuno status pubblicato al momento della verifica; non dichiarare i test verdi senza run conclusa.
- Nessun database PostgreSQL persistente collegato, nessun deploy, nessun provider reale interrogato/attivato, nessun APK generato.


## Rafforzamento test PostgreSQL retention — 30 novembre 2026
- Il test d'integrazione PostgreSQL della retention ora crea uno scope attivo e uno inattivo con chiavi univoche, esegue la pulizia e verifica direttamente che il primo resti e il secondo venga eliminato.
- La verifica non si limita più al conteggio globale delle righe cancellate, che poteva essere influenzato da dati lasciati da altri test nello stesso database effimero.
- Commit test: `2c6b82a116c589050fccde2c92f3b077421cf717`.
- Stato CI: nessuno status o workflow run associato al commit è attualmente visibile tramite GitHub; test non dichiarati superati.
- Nessun PostgreSQL persistente collegato, nessun deploy, nessun provider reale interrogato/attivato e nessun APK generato.


## Test regressione gate pairing fail-closed — 30 novembre 2026
- Aggiunto un test API che invia un codice pairing valido ma rimuove `SUPERIA_PAIRING_EDGE_RATE_LIMIT_CONFIRMED`; l'endpoint deve restituire HTTP 503 prima di verificare il codice o emettere un token.
- Il test documenta e protegge il comportamento sicuro predefinito: la variabile di conferma non è un rate limiter, e il pairing resta chiuso finché il gateway/WAF condiviso non è configurato e collaudato realmente.
- Commit test: `16e9275416b04c911fc7d42912eacfae8d5232fa`.
- Nessun gateway/WAF è stato configurato, nessun flag di produzione è stato impostato e nessun pairing pubblico è stato abilitato.
- Stato CI: da verificare; nessuno stato di esecuzione è ancora confermato.
- Nessun deploy, database persistente, provider reale o APK attivato/generato.


## Verifica CI e correzione import retention — 30 novembre 2026
- La run GitHub Actions `Backend tests` #1292 sul commit `009d6be029e35bf704d0c4a09dda16aea557638e` è terminata con esito `success`.
- La suite completa `PYTHONPATH=services/api pytest -q services/api/tests` è stata eseguita dopo l'installazione delle dipendenze e l'avvio del servizio PostgreSQL 16 della CI; tutti gli step del job sono conclusi con successo.
- Corretto l'import mancante di `connect_database` in `services/api/tests/test_api.py`, che impediva la raccolta/esecuzione del test PostgreSQL retention.
- La CI verde verifica il backend su PostgreSQL temporaneo CI, non dimostra la persistenza di un database reale di staging/produzione.
- Il gate pairing resta chiuso: `SUPERIA_PAIRING_EDGE_RATE_LIMIT_CONFIRMED` rimane `false` in `render.yaml`; nessun WAF/gateway è stato configurato o testato con HTTP 429.
- Nessun account o servizio hosting/database/provider attivato, nessun deploy, nessun APK generato.


## Aggiornamento audit hosting/database — 30 novembre 2026
- Aggiornato `docs/FREE_HOSTING_AUDIT.md` con verifica delle fonti ufficiali: Prisma Postgres Free conferma 200.000 operazioni/mese, 2 GB, nessuna carta e stop query al limite; backup non inclusi. Aiven conferma 1 GB, 20 connessioni e spegnimento per inattività.
- Valutati nuovi candidati: Reverhost non approvato (beta, 256 MB RAM, database 128 MB, dati non cifrati dal provider a riposo e localizzazione non sufficientemente chiara); Enzonic Deploy escluso per pausa dopo inattività, regione USA e piano/saldo con opzioni a pagamento.
- Il documento registra solo valutazioni: nessun account, servizio, database, credenziale, collegamento GitHub o deploy è stato creato.
- Commit audit hosting/database: `b161a1c1ab74927901c7a81c235674525d9c4436`.
- La micro-fase 31 resta bloccata fino a una piattaforma approvata e a una verifica manuale senza metodo di pagamento; il gate 36 resta NON SUPERATO.


## Verifica CI successiva all'audit hosting — 30 novembre 2026
- La run GitHub Actions `Backend tests` #1295 sul commit `1b52f69970df535403643ef22f2ca6dfb7cc7b5a` è terminata con esito `success`.
- Job `test`: installazione `services/api/requirements-dev.txt` e comando `PYTHONPATH=services/api pytest -q services/api/tests` completati con successo; servizio PostgreSQL 16 temporaneo inizializzato e arrestato correttamente.
- Questo risultato conferma la suite backend sul commit indicato, ma non costituisce test end-to-end con provider reale né verifica un database persistente di staging.
- Audit statico del router: il pool resta free-only e richiede attestazioni esplicite; 429, 401, 402 e 403 disabilitano il provider fino a verifica manuale; il failover è consentito solo prima del primo delta visibile. Nessuna credenziale reale è stata fornita e nessuna chiamata a provider esterni è stata eseguita.
- Pairing resta chiuso finché il gateway/WAF non sarà configurato e verificato realmente. Hosting, PostgreSQL persistente e segreti di produzione restano dipendenze esterne.
- Run CI: https://github.com/damianoavvocato-star/SuperIA/actions/runs/46439873715
- Nessun deploy, nessun account/servizio esterno attivato, nessun APK generato.


## Allineamento del protocollo Android al blocco APK — 30 novembre 2026
- Verificato che `docs/DEVICE_SMOKE_TEST.md` conteneva ancora autorizzazioni e istruzioni operative del 24 novembre per APK debug temporanei, ormai revocate.
- Sostituita la sezione iniziale con la regola prevalente: nessun APK intermedio, strumentale o debug e nessun workflow che li impacchetti prima del completamento delle funzioni online e della successiva autorizzazione alla build definitiva.
- Rimosso anche il residuo finale che dichiarava ancora attiva l'autorizzazione temporanea del 24 novembre; la sequenza di recovery è ora esplicitamente solo un piano futuro.
- Commit documentali: `d0c440c69e53371935c0b9300e8e3c755a7dbe40`, `5cfd4defe7f97c7e70b229556c6d371d04092ee2`.
- Nessun codice applicativo modificato, nessun APK generato, nessun test di packaging o strumentale avviato. Questi commit documentali non hanno una nuova CI da dichiarare.


## Recupero sicuro credenziali backend Android — 30 novembre 2026
- Corretto `OnlineConnectionStore.load()`: se la configurazione cifrata è corrotta, incompleta o non può essere decifrata, l'app non la trasforma più silenziosamente in una configurazione vuota e non crea una nuova chiave Keystore durante il tentativo di lettura.
- La lettura usa ora esclusivamente la chiave Keystore già esistente; l'assenza della chiave e gli errori di decifratura vengono segnalati in modo esplicito. La creazione della chiave resta riservata al salvataggio/nuovo collegamento.
- `AssistantChatPanel` intercetta l'errore di caricamento e lo mostra nello stato della connessione, lasciando possibile ripetere l'associazione senza avviare richieste con credenziali vuote.
- Commit codice: `bcce8d175daee9d5537fbd948447c0ef8c18275c` e `c2b4f8165b272c2349f37dfa58df0deb6b0a5064`.
- Verifica effettuata: rilettura dei due file aggiornati su `main` e controllo dei commit. GitHub non espone ancora status CI per questi commit; nessun test Kotlin è dichiarato superato.
- Nessun APK, test strumentale, deploy, account esterno, provider reale o credenziale nuova è stato creato/attivato.


## Blocco preventivo workflow Android strumentale/APK — 30 novembre 2026
- Audit di `.github/workflows/android-build.yml`: oltre ai test unitari, il file esponeva un dispatch manuale che eseguiva `connectedDebugAndroidTest`, installava APK debug e androidTest nell'emulatore e raccoglieva artefatti. Anche se manuale, quel percorso era incompatibile con il vincolo attuale di non generare APK né eseguire test strumentali prima del completamento della chat online.
- Rimosso il trigger `workflow_dispatch` e l'intero job strumentale. Il workflow ora esegue soltanto `testDebugUnitTest` e `compileDebugAndroidTestKotlin` su push/PR; nessun assemble, install, firma o upload APK.
- Commit: `3ee96756f6b31c269575cc920822e2d256e38cbb`.
- Nessuna run CI è stata avviata o dichiarata per questo commit. La compilazione Kotlin degli androidTest non equivale all'esecuzione di test strumentali.
- Il workflow strumentale potrà essere reintrodotto solo dopo che la chat online sarà pronta e secondo autorizzazione esplicita dell'utente.

## Correzione dimensione frame SSE Android — 30 novembre 2026
- Individuata un'incompatibilità nel percorso di recupero: il replay idempotente inviava l'intera risposta completata in un singolo evento SSE, mentre il parser Android limita ogni evento a 64 KiB; inoltre un adapter provider poteva inoltrare un singolo delta molto grande.
- Il backend ora suddivide sia i delta live sia il replay in frame con contenuto UTF-8 massimo di 8 KiB, preservando l'ordine e senza spezzare caratteri multibyte. Il limite più prudente tiene conto anche dell'espansione dovuta all'escaping JSON.
- Aggiunto test di regressione con una risposta Unicode da 80 KiB: verifica ricostruzione esatta sia dello stream iniziale sia del replay, dimensione massima dei frame e singola chiamata al provider.
- Commit backend: `feafbd1298b0d1ffce7336548a544674ec4b1016`, `b562f20e01b0407412c00e10d0e47f68cdc4cfb9`, `0b4c5e73002d3cddbf047493ead3c2dd423344cd`, `d39fa9f842b41332651d172276f10c9e5c9eb518`, `66f4310ed194402bce3f320fac81f937be461eea`.
- Commit test: `c7c4970681d2f39ded4166ea54547d9641781d65`, `0e024c31f3b8acb274b3fc203875a4f07c7392c8`.
- Verificato su GitHub che il codice e il test sono presenti su `main`. Al momento della verifica non risultano status CI associati all'ultimo commit: il test è aggiunto ma **non dichiarato superato**.
- Nessun APK, test strumentale, deploy, account esterno, provider reale o credenziale è stato creato/attivato.

## Validazione contratto HTTP dello streaming Android — 30 novembre 2026
- Il client Android ora controlla il Content-Type prima di passare il body al parser: accetta solo `text/event-stream` (con eventuali parametri come charset); risposte HTTP 2xx HTML/JSON o senza Content-Type vengono rifiutate con un errore esplicito, anziché apparire come stream SSE malformati.
- Aggiunto test JVM per risposta HTTP 200 con `text/html`, e aggiornato il fixture del test di streaming positivo per dichiarare `text/event-stream; charset=utf-8`.
- Commit client: `ab0f72bf2cc69a55cd9d7ea9a03fc3f1b4b3a6d9`.
- Commit test: `f88fb50cdbad996f1cf3ab4f325cb9e1b1f1e4a9`, fixture corretto in `889074ace6c2de29227463c032a8169ff59235ef`.
- Codice e test verificati su GitHub. Nessun risultato CI disponibile al momento del controllo: test non dichiarato superato.
- Nessun APK o test strumentale eseguito; nessun servizio esterno attivato.

## Limite lettura errori HTTP Android — 30 novembre 2026
- Il client online leggeva per intero il corpo delle risposte HTTP non-2xx prima di estrarre il campo `detail`. Un gateway o proxy difettoso avrebbe potuto restituire un body molto grande e causare un consumo di memoria non necessario.
- La lettura degli errori del flusso chat è ora limitata a 16 KiB prima del parsing JSON; gli errori più grandi vengono troncati e ricadono sul messaggio HTTP generico.
- Aggiunto test JVM che verifica il limite esatto e che il client non consumi i byte oltre il limite.
- Commit Android: `d3cc517b03daac8f79bf6dd2a0316e1ec69c832d`.
- Commit test: `8d495e557988b6c16bf2c58ec7ac1cff58b17115`.
- Modifica e test verificati su GitHub; nessun esito CI dichiarato. Nessun APK o test strumentale eseguito; nessun servizio esterno attivato.

## Sanitizzazione messaggi di errore backend Android — 30 novembre 2026
- Il client limitava già il corpo HTTP di errore a 16 KiB, ma il campo `detail` ricevuto dal backend/proxy veniva mostrato senza un limite dedicato.
- Ora il testo mostrato viene limitato a 300 caratteri e vengono rimossi i caratteri di controllo, mantenendo tabulazioni e a capo leggibili.
- Aggiunto test JVM per caratteri di controllo e limite massimo.
- Commit codice: `a92364ddc1a4f6c1070a67e83f5b744339b4a1c4`.
- Commit test: `c9e2a51a0cc57158e424fc424006c86c1ec47225`.
- Verifica finale e stato CI da controllare; nessun APK o test strumentale eseguito.


## Verifica protetta del provider reale — test aggiunti (30 novembre 2026)
- Aggiunti test API per `POST /api/v1/admin/provider-probe`: risposta positiva registrata con identità non esposta al client e prova negativa quando nessun provider gratuito è disponibile.
- Il test usa un provider fittizio: verifica il contratto dell'endpoint, **non** dimostra che un provider reale sia configurato o funzionante.
- Nessun provider reale contattato e nessuna quota consumata.
- Commit test: `ece73d6d325d180525edd06357818fb1422782ee`.


## CI backend — verifica provider probe (30 novembre 2026)
- Commit test `ece73d6d325d180525edd06357818fb1422782ee`: GitHub Actions run `46512616698` (run #1323, Backend tests) conclusa con `success`.
- Commit registro `9ad4f6eda81b56fc8b0fd0260afbf03c01b04235`: GitHub Actions run `46512634226` (run #1324, Backend tests) conclusa con `success`.
- Questo conferma il superamento della suite backend nel runner CI con PostgreSQL 16 effimero; non è un test contro provider reale, hosting pubblico o database persistente di produzione.
- Link run test: https://github.com/damianoavvocato-star/SuperIA/actions/runs/46512616698


## Scadenza e vincolo di configurazione della prova provider — 30 novembre 2026
- Aggiunti test dedicati allo stato persistente della prova provider: validità solo per provider/modello/fingerprint corrispondenti, scadenza oltre 15 minuti, rifiuto di timestamp futuri e TTL non positivo.
- Commit test: `2876262b1608919683f87460f6b4a82216b315f5`.
- I test sono stati aggiunti al workflow backend esistente; l'esito verrà verificato dopo l'esecuzione CI.
- Non è stata inviata alcuna richiesta a provider reale e non è stata consumata quota. Nessun deploy o APK.


## CI e ulteriori test dello stato probe — 30 novembre 2026
- GitHub Actions run `46513007208` per il commit `2876262b1608919683f87460f6b4a82216b315f5` conclusa con `success`.
- Aggiunti altri due casi: rifiuto di identità incompleta e sostituzione del record precedente quando cambia la configurazione dello stesso provider.
- Commit test aggiuntivi: `4566c3652915f18ced9557dd8700cabe941068e1`.
- La CI positiva copre i test presenti nel commit precedente; i due nuovi casi sono in attesa della propria esecuzione CI.
- Nessun provider reale contattato, nessuna quota consumata, nessun servizio esterno attivato e nessun APK creato.


## Invalidazione della prova provider dopo errore — 30 novembre 2026
- Aggiunto test API che registra una prova valida precedente, simula un errore upstream e verifica che la prova precedente venga invalidata.
- Evita che un precedente esito positivo continui a rendere apparentemente pronto il backend dopo una verifica fallita.
- Commit test: `6e58d7882bbfff8a16e1476950480f7c036a0f77`.
- I test aggiuntivi per identità incompleta/sostituzione e invalidazione attendono l'esito CI.
- CI precedente per commit `4566c3652915f18ced9557dd8700cabe941068e1`: run `46513163107` conclusa con `success`.
- Nessun provider reale contattato, nessuna quota consumata, nessun deploy o APK.


## CI invalidazione probe e protezione database Vercel — 30 novembre 2026
- CI run `46513361883` per il test di invalidazione della prova provider dopo errore: `success`.
- Aggiunti test per garantire che Vercel Preview/Production non possano essere degradati a development tramite `SUPERIA_ENVIRONMENT`, e che SQLite venga rifiutato in entrambi gli ambienti.
- Aggiunti test complementari che accettano PostgreSQL condiviso anche quando la variabile applicativa dichiara development: prevale l'ambiente effettivo della piattaforma Vercel.
- Commit test: `abb30fa966d56368719480d6cd8d3526e003b417`.
- Nuova CI in attesa; nessun database remoto contattato, nessun account/servizio creato, nessun deploy o APK.


## Controlli token senza DDL nel percorso di richiesta — 30 novembre 2026
- CI run `46513361883` (invalidazione probe dopo errore) conclusa con successo.
- Individuato un punto da correggere: `validate_device_token` e `device_id_for_token` richiamavano l'inizializzazione dello schema a ogni autenticazione, potenzialmente eseguendo DDL sul percorso caldo delle richieste.
- Rimosso il DDL da entrambe le letture di autenticazione; lo schema resta responsabilità del pairing/setup amministrativo.
- Aggiunto test che rende l'inizializzatore incompatibile durante le verifiche e dimostra che entrambi i controlli token continuano a funzionare senza invocarlo.
- Commit codice: `ca2f022c7a777c8917e13d2a725786eb9ab0da5d`.
- Commit test: `53446d344d53434ad7fedb5ffac4dc63c1d44088`.
- CI dei test Vercel `46513631766` ancora in corso al momento dell'aggiornamento; nuova CI per il test no-DDL attesa.
- Nessun provider reale contattato, nessun DB remoto o servizio creato, nessun deploy o APK.


## Provisioning schema autenticazione in readiness protetta — 30 novembre 2026
- Verificato che la rimozione del DDL dalle letture token è coperta da CI: run `46513798053` e `46513812880` concluse con successo.
- Individuato un problema di bootstrap: il controllo readiness verificava `device_tokens` ma non inizializzava la tabella; su un database PostgreSQL appena creato, l'associazione sarebbe rimasta bloccata anche dopo la manutenzione iniziale.
- Corretto il flusso: la readiness amministrativa protetta inizializza ora lo schema autenticazione; il percorso di ogni richiesta continua a non eseguire DDL.
- Aggiunto test API che verifica il provisioning e conferma che readiness resta degradata se il provider non ha una prova upstream valida.
- Commit provisioning: `abace16f02029a3930abd691095da666ccfb6d8b`.
- Commit correzione indentazione: `b97c8733bc56643f6b0389e69f4f1c56cdbc407f`.
- Commit test: `2c121fa10f4f3899e798878808e6e1429e03e3e3`.
- CI dei nuovi test readiness ancora in corso al momento dell'aggiornamento; verificare il risultato prima di considerare conclusa la microfase.
- Nessun database remoto creato, nessun provider reale contattato, nessun deploy o APK.


## Bootstrap autenticazione e rollback transazioni — 30 novembre 2026
- CI run `46514004838` per il test di provisioning dello schema autenticazione in readiness: **success**.
- CI run `46513977440` per la correzione della struttura readiness: **success**.
- La run `46513961242` sul commit intermedio `abace16` era fallita per un errore di indentazione introdotto nella modifica successiva; la correzione è nel commit `b97c8733bc56643f6b0389e69f4f1c56cdbc407f`, verificato con CI verde.
- Aggiunti test SQLite e PostgreSQL (quest'ultimo eseguito quando è configurato il servizio CI) per garantire che le operazioni non confermate vengano annullate quando una connessione viene chiusa dopo un'eccezione.
- Commit test rollback: `b112e1efddd07f71a29a18f004dfc52cac42cce5`.
- La gestione connessioni resta intenzionalmente una connessione breve per operazione: non introdotto un pool globale, che sarebbe rischioso da condividere tra istanze/serverless e non è giustificato senza dati di carico e limiti del database remoto.
- Nessun provider reale contattato, nessun DB remoto o servizio creato, nessun deploy o APK.


## Rollback esplicito delle connessioni — 30 novembre 2026
- Rafforzato il context manager del database: quando un'operazione esce con eccezione, esegue esplicitamente `rollback()` prima di chiudere la connessione; la chiusura avviene comunque tramite `finally`, anche se il rollback solleva un errore.
- La modifica rende esplicito e uniforme il comportamento già coperto dai test di rollback SQLite e PostgreSQL, evitando di affidarsi soltanto al rollback implicito del driver alla chiusura.
- Commit codice: `f6622dc7fe30be999a52c137f0da0e217c744c17`.
- I test esistenti di rollback sono già presenti; esito CI per questo nuovo commit da verificare. Nessun test viene dichiarato superato in questa fase.
- Nessun pool globale introdotto; nessun database remoto, provider reale, deploy o APK attivato/generato.


## Test chiusura connessione se rollback fallisce — 30 novembre 2026
- Aggiunto un test unitario con connessione simulata: se il rollback solleva un'eccezione, il context manager deve comunque chiamare `close()` e propagare l'errore.
- Il test copre il ramo `finally` introdotto nel context manager e completa i test d'integrazione rollback SQLite/PostgreSQL già presenti.
- Commit test: `177feee42e6c904aadb105a4b0778bf61f306d50`.
- Stato CI non ancora pubblicato al momento dell'aggiornamento; nessun esito viene dichiarato.
- Nessun provider reale, database remoto, deploy o APK attivato/generato.


## Idempotenza concorrente PostgreSQL — 30 novembre 2026
- Aggiunto un test d'integrazione PostgreSQL che apre due worker concorrenti con connessioni distinte e prova a reclamare la stessa coppia dispositivo/request ID nello stesso momento.
- Criterio: un solo worker deve ottenere `claimed` e un lease token; l'altro deve ricevere `processing`. Il test usa il database PostgreSQL effimero del workflow CI quando configurato e viene saltato localmente se `SUPERIA_TEST_POSTGRES_URL` non è disponibile.
- Commit test: `9c14a215209d17b760c85838d54e6c5db05109d9`.
- CI non ancora verificata per questo commit. Il test non dimostra ancora la persistenza su un database remoto di produzione né il recupero dopo riavvio reale del backend.
- Nessun provider reale contattato, nessun servizio remoto creato, nessun deploy o APK.


## Recupero richiesta persistente dopo riavvio backend — 30 novembre 2026
- Aggiunto un test che simula la perdita dello stato di processo ricaricando il modulo backend, mantenendo intatto il database SQLite su file.
- Dopo la scadenza della lease, il nuovo processo logico recupera la richiesta con un token di proprietà nuovo; il vecchio proprietario non può completarla, mentre il nuovo può registrare la risposta cifrata e riprodurla tramite un nuovo accesso al database.
- Commit test: `f39de7f4b1bf9974a1374f734e6899bfa9cf58d1`.
- Il test verifica la persistenza locale su file e il recupero della lease; non sostituisce un test su PostgreSQL remoto condiviso né un riavvio reale del servizio distribuito. In caso di crash, una richiesta resta in stato processing fino alla scadenza della lease (2 minuti dall'ultimo heartbeat); la generazione può quindi dover essere ripetuta. Exactly-once con provider esterno non è garantibile nella finestra tra risposta upstream e commit sul database.
- CI per questo commit non ancora verificata. Nessun provider reale contattato, nessun servizio remoto creato, nessun deploy o APK.


## Recupero concorrente delle lease scadute — 30 novembre 2026
- Aggiunti test concorrenti per due worker che tentano di recuperare la stessa richiesta dopo la scadenza della lease, sia su SQLite sia sul servizio PostgreSQL effimero della CI.
- Criterio: un solo worker ottiene la nuova lease e un token di fencing; l'altro osserva la richiesta già in elaborazione. Il token del precedente proprietario resta distinto.
- Commit test: `199a47afa3dd11d9eb8dd7089f9d9b89a78d9690`.
- I test non sono ancora dichiarati superati: CI da verificare. Nessuna chiamata a provider reali, nessuna infrastruttura remota o APK.


## Riduzione del tempo di recupero delle richieste abbandonate — 30 novembre 2026
- Ridotta la durata della lease di elaborazione da 30 a 2 minuti. Lo stream attivo continua a rinnovarla ogni 15 secondi tramite heartbeat SSE e durante l'arrivo dei delta.
- Dopo un arresto improvviso del backend, una nuova istanza può quindi recuperare una richiesta abbandonata dopo circa 2 minuti dall'ultimo heartbeat, invece di attendere 30 minuti. Il token di fencing impedisce al vecchio proprietario di completare la richiesta dopo il recupero.
- La modifica non risolve la finestra di incertezza del provider esterno: in caso di crash prima del salvataggio, la generazione può essere ripetuta. Il timeout più breve va verificato sotto carico reale prima della produzione.
- Commit codice: `3cbf5bc12bc3340cebbad05dbc30e33e2e42c0a8`. CI da verificare; nessun provider reale, deploy, database remoto o APK.


## Coerenza timeout lease e documentazione — 30 novembre 2026
- Allineato il commento del percorso di cancellazione SSE al timeout effettivo di 2 minuti.
- Aggiornati i riepiloghi operativi duplicati che riportavano ancora erroneamente 30 minuti.
- Aggiunto un test esplicito che blocca regressioni del valore `PROCESSING_LEASE_SECONDS` rispetto a 120 secondi.
- Commit codice/commento e test registrati nei commit successivi; CI non ancora verificata.


## Coerenza risposta vuota tra backend e Android — 30 novembre 2026
- Il backend ora rifiuta l'evento done se il provider non ha prodotto testo non vuoto: la richiesta viene marcata failed, non archiviata come risposta completata.
- Aggiunto test di regressione che verifica evento SSE error, stato persistente failed e recupero riuscito con lo stesso request ID e payload.
- La modifica allinea il contratto backend al parser Android, che già rifiuta le risposte vuote. CI da verificare dopo il push.


## Recupero Android di output parziale dopo process death — 30 novembre 2026
- Esteso il test strumentale a due invocazioni già predisposto per il riavvio: ora salva insieme la richiesta utente pendente, il request ID, il payload immutabile, il testo parziale dell'assistente e la memoria di progetto cifrata.
- La seconda invocazione verifica che tutti questi dati, incluso il testo parziale e il suo identificativo, siano riletti dall'archivio cifrato dopo il force-stop del processo.
- Il test verifica la persistenza del transcript, non l'esecuzione automatica del retry né una connessione a un backend/provider reale. La suite strumentale resta disattivata e non è stata eseguita.
- Nessun APK, deploy, provider reale o servizio esterno creato/attivato.


## Copertura aggiuntiva parser SSE Android — 30 novembre 2026
- Aggiunti test JVM per separatori SSE con soli carriage return (CR), oltre ai casi LF/CRLF già presenti, e per il limite massimo della risposta misurato in byte UTF-8 anziché nel numero di caratteri.
- Il secondo caso usa testo multibyte: impedisce regressioni che consentirebbero risposte oltre 128 KiB pur restando sotto il limite contando soltanto i caratteri.
- Test aggiunti al repository ma non dichiarati eseguiti: status CI non disponibile al momento del commit. Nessun APK o test strumentale eseguito.


## Limiti di lettura degli archivi cifrati Android — 30 novembre 2026
- Audit: la cronologia usava letture `readBytes()` e decompressione GZIP senza limiti, consentendo allocazioni eccessive da un archivio locale corrotto o sostituito.
- Correzione: archivio compresso massimo 8 MiB, transcript decompresso massimo 32 MiB e memoria progetto massimo 256 KiB; i salvataggi applicano gli stessi limiti e il formato legacy Base64 viene controllato prima della decodifica.
- Test JVM aggiunti per lettura oltre soglia e decompressione GZIP oltre soglia.
- Test non eseguiti in questa sessione; CI non ancora verificata. Nessun APK creato.


## Protezione cancellazione durante lo streaming — 1 dicembre 2026
- Audit della UI: la conferma di eliminazione progetto era disponibile anche mentre la richiesta online stava aggiornando e persistendo la cronologia. Questo poteva cancellare gli archivi e consentire allo stream ancora attivo di riscriverli.
- Correzione: la conferma di eliminazione resta disabilitata durante la generazione; la finestra spiega che occorre attendere la fine o l'interruzione della risposta. La cancellazione torna disponibile quando lo stato di generazione è terminato.
- Verifica effettuata sul codice e commit GitHub; test Android/CI non eseguiti in questa sessione. Nessun APK, provider reale o deploy.


## Invariante singola richiesta pendente — 1 dicembre 2026
- L'invio UI blocca già nuovi messaggi finché esiste una richiesta pendente; la validazione dell'archivio ora applica la stessa regola e rifiuta transcript corrotti con più richieste pendenti contemporanee.
- Aggiunti test per rifiutare due richieste pendenti e accettare invece una richiesta pendente con il relativo output parziale dell'assistente.
- Modifica e test salvati su main; test non eseguiti in questa sessione e CI da verificare. Nessun APK, provider reale o deploy.


## Limite byte UTF-8 sulle righe SSE dei provider — 1 dicembre 2026
- L'audit ha rilevato che il limite delle righe SSE upstream era contato in caratteri Python: una riga composta da caratteri multibyte poteva occupare oltre 64 KiB pur restando sotto 64 Ki caratteri.
- Correzione: il router misura ora la lunghezza effettiva in byte UTF-8 e rifiuta la riga oltre 64 KiB prima del parsing JSON.
- Aggiunto un test di regressione con caratteri UTF-8 a due byte: il numero di caratteri resta sotto soglia, ma la dimensione in byte la supera.
- Modifica e test salvati su main; test non eseguiti in questa sessione e CI da verificare. Nessun provider reale contattato, nessun servizio remoto, deploy o APK.


## Limite lettura archivi documentali cifrati — 1 dicembre 2026
- Audit della micro-fase 30: la lettura degli archivi documentali usava `readBytes()` senza limite, anche se l'importazione applica già soglie alla dimensione del file e all'archivio complessivo.
- Correzione: la lettura tramite `AtomicFile` è ora limitata a 1 MiB per documento; il controllo avviene durante la lettura, prima di allocare l'intero contenuto. Gli archivi oltre soglia causano errore fail-closed e non vengono cancellati.
- Aggiunto test strumentale Android che crea un archivio oltre 1 MiB e verifica sia il rifiuto sia la conservazione del file originale.
- Modifica e test salvati su main; test strumentale non eseguito. Nessun APK, provider reale o deploy.


## Pulizia risultati documentali dopo modifiche all'archivio — 1 dicembre 2026
- Audit privacy dell'interfaccia documenti: dopo una ricerca, i risultati recuperati restavano in memoria UI anche se il documento selezionato veniva eliminato; potevano quindi essere riaggiunti al contesto della chat.
- Correzione: la cancellazione di un documento azzera query e risultati recuperati. Inoltre, una ricerca completata in ritardo viene scartata se nel frattempo cambia la query o l'insieme dei documenti dell'archivio.
- Verifica statica del blocco UI e aggiornamento della documentazione; nessun test Compose eseguito e CI non verificata.


## Limite SSE applicato durante la lettura del provider — 1 dicembre 2026
- Audit del router: il precedente controllo verificava la lunghezza della riga soltanto dopo `httpx.aiter_lines()`; il client aveva quindi già accumulato la riga completa in memoria prima del controllo, rendendo inefficace la protezione contro una riga senza limite.
- Correzione: parser SSE incrementale su blocchi da 8 KiB, limite di 64 KiB UTF-8 applicato al buffer prima di completare la riga, supporto delimitatori LF/CRLF/CR e rifiuto di UTF-8 non valido. L'errore resta gestito secondo la regola failover solo prima del primo token.
- Aggiunto test con stream upstream continuo senza delimitatore: verifica che il router interrompa la lettura vicino al limite invece di consumare tutto il flusso.
- Codice e test salvati su main; test non eseguiti localmente, CI non verificata. Nessun provider reale contattato e nessuna quota consumata.

## Efficienza e confini dei blocchi nel parser SSE provider — 1 dicembre 2026
- Ottimizzata la ricerca dei delimitatori: usa bytearray.find con un cursore di scansione, così ogni blocco nuovo viene esaminato una sola volta (ri-controllando soltanto l'ultimo byte per delimitatori divisi tra blocchi); evita il costo quadratico sulle righe lunghe.
- Gestito anche un CR finale come delimitatore valido a EOF; CRLF diviso tra due blocchi resta un singolo delimitatore.
- Aggiunti test mirati per CRLF diviso tra blocchi, CR finale a EOF e carattere UTF-8 multibyte diviso tra letture.
- Modifiche salvate su main; test non eseguiti localmente e CI da verificare. Nessun provider reale contattato, nessuna quota consumata, nessun servizio esterno attivato e nessun APK creato.

## Retry-After dei provider — 1 dicembre 2026
- Il router ora rispetta l'header HTTP `Retry-After` sui 408/5xx sia in chat streaming sia non-streaming; accetta delta-secondi e data HTTP, usa 15 secondi se assente/non valido e limita l'attesa a un'ora.
- Il comportamento 429 resta volutamente distinto: disabilitazione persistente e failover solo verso altri provider gratuiti già autorizzati, perché il 429 può rappresentare quota giornaliera o account-wide.
- Aggiunti test per ritardo 120 secondi, data HTTP, header non valido e limite superiore.
- Nessun provider reale contattato e nessuna quota consumata. Test da verificare tramite CI.

## Streaming SSE senza buffering artificiale — 1 dicembre 2026
- La CI aveva individuato una regressione: `aiter_bytes(chunk_size=8192)` poteva attendere il riempimento del blocco prima di consegnare dati già ricevuti, impedendo al router di rilevare correttamente una disconnessione dopo un delta parziale.
- Il parser usa ora `aiter_bytes()` senza chunk_size e processa immediatamente i byte disponibili in sottoblocchi da 8 KiB, mantenendo il limite di 64 KiB per riga e la scansione lineare con cursore.
- Il test esistente che interrompe lo stream dopo il primo token verifica che il testo parziale venga emesso e che non avvenga failover su un secondo provider. La nuova CI sul commit correttivo è da attendere.
- Il rispetto di `Retry-After` per 408/5xx è stato aggiunto sia al flusso streaming sia non-streaming; i test includono delta-secondi, data HTTP, valore invalido e limite massimo.
- Nessun provider reale contattato, nessuna quota consumata, nessun servizio esterno attivato e nessun APK creato.


## Verifica CI backend — 1 dicembre 2026
- Il workflow GitHub Actions `Backend tests` sul commit `e63baf927c000e76059111f919fe2cfaab51bfe5` è terminato con esito `success`.
- Il job `test` ha completato con successo installazione dipendenze e comando `PYTHONPATH=services/api pytest -q services/api/tests`; tutti i test backend previsti dalla suite sono passati.
- Questo risultato verifica la suite backend automatizzata, non l'integrazione con provider reali, il deploy, il database remoto o il funzionamento su telefono.
- Nessun provider reale contattato, nessuna quota consumata, nessun servizio esterno attivato e nessun APK creato.


## Audit idoneità provider aggiornato — 1 dicembre 2026
- Ricontrollate le fonti ufficiali di Cloudflare Workers AI, GroqCloud, Gemini API, OpenRouter, Cohere, Synap402 e Z.AI.
- Candidati condizionati per il pool privato: Cloudflare Workers AI (10.000 Neurons/giorno sul piano Free, hard-stop oltre quota), GroqCloud (Free tier con limiti per modello; Developer richiede metodo di pagamento) e Gemini API Free (modelli selezionati; Google può usare i prompt per migliorare i prodotti, condizione accettata dall'utente; nessun billing o feature a consumo).
- OpenRouter resta escluso dalla chat privata predefinita finché non viene fissato un provider upstream con policy dati verificata; Cohere Trial non è idoneo all'uso production/commerciale secondo la pagina prezzi; Synap richiede autorizzazione scritta per uso gateway multiutente; Z.AI non ha ancora evidenza documentale sufficiente per tutti i requisiti.
- Aggiornato il registro docs/AI_PROVIDER_FREE_TIER_AUDIT_2026-11-23.md con fonti ufficiali e decisioni. Gli adapter presenti nel codice non sono una certificazione contrattuale né prova di attivazione.
- Nessun account/chiave creati, nessuna chiamata a provider reali, nessuna quota consumata, nessun servizio remoto attivato e nessun APK creato.


## Esclusione Gemini Free per vincolo EEA — 1 dicembre 2026
- Verificate le condizioni aggiuntive ufficiali Google: un API Client reso disponibile a utenti nello Spazio Economico Europeo, Svizzera o Regno Unito può usare soltanto Paid Services. Il piano Free Gemini API non è quindi utilizzabile per la distribuzione di SuperIA in Italia/EEA; il consenso dell'utente all'uso dei prompt per migliorare i prodotti non rimuove il vincolo.
- Rimosso Gemini da `FreeOnlyRouter.PROVIDER_ORDER`; adapter e allowlist restano solo per test isolati. Aggiunto test che verifica che Gemini Free non compaia tra i provider configurati né tra i modelli esposti.
- Aggiornato il registro provider con la correzione e la fonte primaria https://ai.google.dev/gemini-api/terms.
- Nessun piano Paid, billing, account, chiave o chiamata provider attivati; nessun APK creato. Test/CI della nuova modifica ancora da eseguire/verificare.


## SuperIA personale esclusivamente online — 2 dicembre 2026
- Decisione utente confermata: nessun modello locale, nessun Gemma e nessun download di pesi. SuperIA resta una chat online personale sui dispositivi dell'utente.
- Obiettivo: massimizzare provider online gratuiti e continuità lecita, senza abbonamenti, carta obbligatoria, billing, auto-top-up o aggiramento delle quote.
- Audit del router: il pool di produzione è ristretto ai candidati condizionati Groq e Cloudflare. Gemini Free è escluso per il vincolo EEA; Cohere, Synap, Z.AI e OpenRouter restano adapter per test isolati, non provider selezionabili in produzione.
- Separata la lista di test degli adapter dalla allowlist runtime di produzione; aggiunto test dedicato per verificare la allowlist e aggiornato il test status che ancora si aspettava Gemini.
- Nessun provider reale contattato, nessuna chiave/account creati, nessuna quota consumata, nessun servizio remoto attivato e nessun APK creato. CI da verificare.


## Ricognizione provider aggiuntivi — 2 dicembre 2026
- Verificati nuovi servizi tramite documentazione ufficiale: NVIDIA NIM, Alibaba Cloud Model Studio, Cerebras, SambaNova, Mistral, Hugging Face e GitHub Models.
- NVIDIA NIM espone endpoint gratuiti per sviluppo, ma non sono stati verificati limiti account-level, requisiti carta e hard-stop; rimane candidato da verificare, non integrato.
- Alibaba Model Studio concede quote nuovi utenti soltanto in Singapore, per 90 giorni; alla scadenza/esaurimento passa automaticamente a pay-as-you-go se non è stata attivata manualmente la modalità Free Quota Only. Escluso dalla rotazione continua.
- Cerebras offre soltanto crediti Free Trial da 5 USD con scadenza a 30 giorni; nessuna quota permanente. Escluso.
- SambaNova richiede un metodo di pagamento e l'acquisto di crediti per iniziare le chiamate API. Escluso.
- Mistral La Plateforme Free non include chiamate API; l'API risponde 402 finché non si abilita pay-as-you-go o un piano con API. Escluso.
- Hugging Face Inference Providers non offre crediti agli account Free; occorre acquistare crediti o piano a pagamento. Escluso.
- GitHub Models risulta ritirato dal 30 luglio 2026, inclusa l'API. Escluso.
- Nessun provider aggiunto alla allowlist. Nessun account/chiave/metodo di pagamento creato, nessuna chiamata API e nessuna quota consumata.
- CI per la separazione allowlist/test adapter: workflow Backend tests completato con successo per commit 3957dc2acaabd6a4258d5e864523b238b32fe2d0 e tracker c0cc27f39a530cce69d67910c93aa40c0f1e3da0. Il workflow sul solo commit router 9241a30763a3321e04d4640bc19ffd521bc28ccb era fallito perché il test aggiornato non era ancora presente a quel commit; i commit successivi di test e documentazione hanno superato la suite.


## Esclusione NVIDIA NIM hosted dalla rotazione reale — 2 dicembre 2026
- Verificata la FAQ ufficiale NVIDIA: il Developer Program concede endpoint API hosted gratuiti per prototipazione e accesso NIM per ricerca, sviluppo e test; l'uso in produzione è definito come qualunque attività non di sviluppo/test/ricerca/valutazione, inclusa l'attività non di test che serve utenti finali. Per la produzione NVIDIA richiede una licenza AI Enterprise.
- La chat SuperIA personale, anche se usata da un solo utente, è attività continuativa reale e non test: NVIDIA NIM hosted non è idoneo alla rotazione gratuita. La dicitura “Free Endpoint” non cambia il limite d'uso.
- Aggiornato `docs/FREE_PROVIDER_BILLING_AUDIT.md`; NVIDIA resta escluso dal router. Il self-hosting è incompatibile con la decisione online-only.
- Fonti: https://docs.api.nvidia.com/nim/docs/product e https://docs.api.nvidia.com/nim/docs/run-anywhere.
- Nessun account/API key creati, nessuna chiamata live o quota consumata; nessun servizio remoto attivato e nessun APK creato.


## Rivalutazione Groq e Cloudflare — 2 dicembre 2026
- Groq Services Agreement aggiornato 22 giugno 2026: dichiara espressamente che Cloud Services e AI Model Services non sono per uso consumer. SuperIA è personale e consumer: Groq viene rimosso dalla allowlist produzione, pur mantenendo l'adapter per test isolati. La quota Free e l'assenza di carta non prevalgono sulla restrizione contrattuale.
- Cloudflare Workers AI: documentazione aggiornata conferma 10.000 Neurons/giorno nel piano Free e blocco delle operazioni oltre quota; i modelli con billing obbligatorio restano esclusi. La policy standard promette zero retention e no training, ma logging/caching e storage stateful possono conservare contenuti e dovranno restare disattivati.
- Allowlist produzione ridotta a `("cloudflare",)`; Groq escluso dal runtime. Aggiunto test che verifica sia l'allowlist sia l'impossibilità di configurare Groq quando il router usa la lista produzione.
- Fonti: https://console.groq.com/docs/legal/services-agreement ; https://developers.cloudflare.com/workers-ai/platform/pricing/ ; https://developers.cloudflare.com/workers-ai/platform/data-usage/ .
- Cloudflare resta non attivato finché non sono verificati account Free senza metodo di pagamento, modello senza billing e hard-stop. Nessun account/API key creati, nessuna chiamata live o quota consumata; nessun deploy o APK.


### Riferimenti modifica allowlist — 2 dicembre 2026
- Router: `47079b8c1b8097b5f97544adca292de22ad2f575`.
- Test: `b0379f24943e9a1574ee8e902429ff8544d453a4`.
- Audit provider: `ba11a86baf07d4e9e59a91a3bae9241b9a423814`.
- Tracker: `1c3dfaec5553df4ba2d463e49db4b1594421cee4` (questa annotazione è successiva).
- Verifica successiva: `PRODUCTION_PROVIDER_ORDER` risulta `("cloudflare",)`; test di produzione verifica che Groq non sia configurabile quando viene usata l'allowlist reale.
- I controlli GitHub combinati sui quattro commit hanno restituito `statuses: []`: al momento non è disponibile un esito CI verificabile per queste modifiche. Non dichiarare i test superati finché non compare un run concluso con successo.


## Cloudflare: modello selezionato e cooldown capacità — 2 dicembre 2026
- Selezionato `@cf/zai-org/glm-4.7-flash` come unico modello chat Cloudflare: scheda ufficiale multilingue, dialogo/instruction-following, contesto 131.072 token, reasoning/function calling e ZDR. È inferenza ospitata online, non un modello locale.
- Ristretta la allowlist modello a GLM-4.7-Flash; Gemma 4 rimossa dalla allowlist per tenere un solo modello nella prima integrazione (nessun modello locale viene aggiunto).
- Distinti gli errori Cloudflare 429: `3036` (quota giornaliera) resta disabilitato e richiede verifica manuale; `3040` (capacità temporaneamente esaurita) usa cooldown di 30 secondi o Retry-After valido, senza disabilitazione permanente; gli altri 429 restano fail-closed con disabilitazione manuale.
- Aggiornati i test parametrizzati sia per chat sincrona sia per SSE: quota 3036 non viene ritentata e persiste dopo ricreazione router; capacità 3040 va in cooldown e non richiama Cloudflare durante il cooldown.
- Non è stata automatizzata la riattivazione a mezzanotte: benché la pagina prezzi dichiari reset 00:00 UTC, l'issue ufficiale Cloudflare #34137 segnala casi reali in cui la quota non si è riattivata a mezzanotte. Resta verifica manuale per evitare retry incessanti.
- Fonti: https://developers.cloudflare.com/workers-ai/models/glm-4.7-flash/ ; https://developers.cloudflare.com/workers-ai/platform/errors/ ; https://developers.cloudflare.com/workers-ai/platform/pricing/ ; https://github.com/cloudflare/cloudflare-docs/issues/34137 .
- Nessun provider attivato o chiamato; nessuna chiave/account creati; nessun deploy o APK. CI da verificare.


### Riferimenti Cloudflare e verifica — 2 dicembre 2026
- Router gestione errore capacità `3040`: `3dc7bd045d1d5c4e4070d8817a90715df9b99e50`.
- Test cooldown `3040` per SSE e chat sincrona: `d92e128f28d23ade01e0cfaad10fe6928a2b1b27`.
- Allowlist modello GLM-4.7 Flash: `b4c7a0946e50997ade05e41e6fd364d4606c58ee`.
- Test allowlist GLM-4.7 Flash e rifiuto Gemma 4: `988a5f1d1779cbaf15744116d7c5243e02f635f9`.
- Audit: `f662d258298f481cfc4ac015c9152d07e6a967af`; tracker: `44e7b80f8b5c9445bda4da2e3e5bd4949c646155`.
- Verifica GitHub combined status sui sei commit: `statuses: []` in tutti i casi; nessun esito CI disponibile al momento. I file aggiornati su `main` sono stati riletti e le modifiche chiave risultano presenti; i test non vanno considerati eseguiti.


### Allineamento test API alla allowlist Cloudflare — 2 dicembre 2026
- CI run 46816836344 e 46817047894 ha individuato un test API obsoleto: `test_provider_endpoint_reports_safe_operational_state` cercava ancora Groq nell'elenco runtime, causando StopIteration. Il run 46817047894 riportava 232 test superati e 1 fallito; il fallimento era il test non aggiornato, non un errore dell'adapter Cloudflare.
- Aggiornato `services/api/tests/test_api.py` per configurare Cloudflare con GLM-4.7 Flash e verificare lo stato operativo senza esporre la chiave: commit `34eaaf137a4571fb50fcb5a4cdfb419d143528fb`.
- Nuovo Backend tests run `46817161856` sul commit di correzione avviato; esito ancora in corso al momento dell'annotazione. Non dichiarare la suite superata fino a `completed/success`.


## Ampliamento di tutte le capacità AI gratuite — 2 dicembre 2026
- Nuova decisione utente: è accettabile che i prompt e le risposte siano usati dai provider per addestrare o migliorare i modelli; la condizione essenziale è che SuperIA resti gratuita al 100%.
- La gratuità è definita come costo totale zero: niente carta, billing, abbonamenti, acquisti, ricariche, overage o passaggio automatico a pagamento. Quote gratuite limitate sono ammesse solo con hard-stop e fallback verso un altro servizio già approvato. Vietato aggirare quote o termini.
- Creato `docs/FREE_AI_EXPANSION_PLAN.md`: catalogo delle capacità da coprire (chat, ragionamento, ricerca web, fonti, documenti, OCR, RAG, immagini, audio, voce, traduzione, video, programmazione, dati, calcoli, agenti, automazioni, 3D, didattica, funzioni specialistiche e accessibilità), classi di gratuità, gate di ammissione e piano d'integrazione.
- Aggiornato `docs/AI_CATALOG.md`: le regole storiche local-first sono sostituite dalla priorità online-only e dal nuovo criterio economico; Gemma e LLM locali restano esclusi.
- Prima ricognizione Cloudflare: il catalogo ufficiale mostra modelli per chat, embeddings/reranking, traduzione, ASR, TTS, visione, classificazione e generazione immagini; il catalogo non dimostra che ogni modello sia incluso nella quota Free. Ogni modello va verificato singolarmente. La quota di 10.000 Neurons/giorno è condivisa e deve essere protetta da hard-stop.
- Google pubblica quote gratuite per alcune API (Vision, Speech, Text-to-Speech, Translation, Video Intelligence e Natural Language), ma carta/billing e condizioni per l'account/area devono essere verificate prima di qualunque integrazione. Gemini Free non viene riattivato in Italia/EEA in assenza di una base contrattuale valida.
- La suite backend del run GitHub Actions `46817161856`, commit `34eaaf137a4571fb50fcb5a4cdfb419d143528fb`, è stata verificata: job `test` concluso `success`; pytest backend superato.
- Nessun provider/account/chiave attivato, nessuna chiamata live o quota consumata, nessun deploy, database remoto o APK creato.
- Fonti ufficiali: https://developers.cloudflare.com/workers-ai/models/ ; https://developers.cloudflare.com/workers-ai/platform/pricing/ ; https://ai.google.dev/gemini-api/docs/pricing ; https://ai.google.dev/gemini-api/terms ; https://cloud.google.com/use-cases/free-ai-tools .
- Commit piano: `f39fbfd660ad749f7a869ac728e48f7a8c6f06c1`.

## Ricognizione estesa funzioni gratuite: Cloudflare, ricerca web e strumenti non-AI — 2 dicembre 2026
- Esaminato il catalogo Cloudflare Workers AI e la pagina prezzi riga per riga: 76 modelli, categorie per chat, embeddings, classificazione/reranking, vision/image-to-text, generazione immagini, ASR, TTS, traduzione e voice activity detection.
- Chiarito un punto economico fondamentale: il piano Free offre 10.000 Neurons al giorno condivisi da tutti i modelli, non 10.000 per modello. Ogni modello consuma Neurons secondo il proprio prezzo; superata la quota, il piano Free restituisce errore. Alcuni modelli richiedono metodo di pagamento e sono vietati. Non attivare Workers Paid o AI Gateway prepaid.
- Prezzi ufficiali campione: GLM-4.7-Flash 5.500 Neurons/M input e 36.400/M output; EmbeddingGemma 2 154/M; BGE-M3 1.075/M; Whisper 41,14/minuto audio; Whisper Large v3 Turbo 46,63/minuto; MeloTTS 18,63/minuto. I modelli multimodali restano non abilitati finché account Free, costo e hard-stop non sono verificati.
- Tavily Researcher è candidato forte per ricerca/estrazione web: 1.000 crediti/mese, nessuna carta; documentazione ufficiale dice che le chiamate si fermano quando i crediti finiscono e nessun addebito avviene a meno che Pay As You Go venga attivato. Non è stato creato account o chiave; PAYG dovrà restare disabilitato.
- Exa Starter: 10 crediti mensili più bonus e nessun metodo di pagamento richiesto, ma piano Developer è Pay As You Go. Rimane condizionato finché non è dimostrato il blocco netto Starter a quota zero.
- SearXNG è software AGPL-3.0 gratuito, ma self-hosting richiede server e istanze pubbliche non sono garanzia di servizio. Whisper è MIT, ma i pesi/codice non rendono gratuita l'inferenza cloud e l'esecuzione richiede risorse.
- Elencate nel piano le funzioni non-AI a costo API zero: parsing documenti, estrazione tabelle, calcoli, conversioni, operazioni immagini e video classiche, creazione file, OCR con librerie open source. Non confonderle con inferenza AI e verificare sempre CPU/storage/banda/licenze.
- Aggiornati `docs/FREE_AI_EXPANSION_PLAN.md` e `docs/FREE_PROVIDER_BILLING_AUDIT.md`; nessuna allowlist runtime modificata, nessun provider/account/chiave attivato, nessuna chiamata live o quota consumata.
- CI precedente sul piano di espansione `b2c6a8bb64d7aa69f26d5de9330cd6aa5ffb6ad6`: run 46817529687 concluso `success`.
- Fonti ufficiali: https://developers.cloudflare.com/workers-ai/models/ ; https://developers.cloudflare.com/workers-ai/platform/pricing/ ; https://developers.cloudflare.com/workers-ai/platform/errors/ ; https://www.tavily.com/pricing ; https://help.tavily.com/articles/8298987937-billing-credits-usage-limits ; https://exa.ai/pricing ; https://github.com/searxng/searxng ; https://github.com/openai/whisper .
- Commit piano dettagliato: `9a9b62082235a44607414b70ef038b1cc6ddf0e2`; audit: `581fc66111548086df83386e3ab9667678543d73`.


## Primo strumento di ricerca web: adapter Tavily free-only — 2 dicembre 2026
- Aggiunto `services/api/app/research.py`: client Tavily limitato alla ricerca basic, chiave solo server-side, risposta massima 64 KiB, massimo 5 risultati, solo URL HTTPS, estratti limitati, nessuna risposta AI aggiuntiva e nessun raw content.
- Aggiunta rotta autenticata `POST /api/v1/research/search`. Rimane disabilitata per default e richiede tutte le attestazioni: piano free approvato, nessun metodo di pagamento, hard-stop, Pay As You Go disabilitato, policy dati approvata e API key server-side.
- Aggiunto contatore persistente e condiviso tra dispositivi: 900 crediti/mese come limite prudenziale rispetto ai 1.000 del piano Researcher. Una ricerca basic prenota un credito prima della chiamata; in caso di rete incerta si sacrifica disponibilità per evitare di oltrepassare la quota. Rate limit 10/minuto per device. Risposte provider 402/429/432/433 bloccano la ricerca per il mese corrente.
- Aggiunti test HTTP mock, hard-stop, limiti risposta, autenticazione, disabilitazione senza tutte le attestazioni e budget mensile condiviso. Nessun test live.
- Creato `docs/FREE_WEB_RESEARCH_IMPLEMENTATION.md` con le condizioni di configurazione e il contratto della rotta.
- L'adapter non è ancora collegato all'app Android e non può essere usato finché non esistono endpoint HTTPS, database remoto e chiave Tavily configurata manualmente. Nessun account o chiave creati, nessuna richiesta reale inviata, nessuna quota consumata.
- Prime esecuzioni CI hanno rilevato errori di sintassi/import durante l'aggiunta; le correzioni sono state inviate a `main`. Non dichiarare i test superati finché il run sul commit più recente termina con successo.
- Commit codice iniziale `3e9c0bed84c58cc00dfc3c799836694074833278`; rotta `f79f5c194f4b52a881a39f621a56f560e28d2335`; test client `d35e6766361bdd5caf709883afb53595cbbf43cd`; test API `cb13f2659b943b2f7fa9c73949979d054177d61a`; correzioni successive `5c237904b4ceea4d2793d426caf4b35d7f8b107e`, `21f9805aaaa50166d50fc3537834ad43bbd62717`, `e9bbc433141d9e9039481cdd24dd7a3153d97ff3`, `bf320919dd4d19779dcd2b1d80bd72030b64de22`, `8f47c3ca924c22735d47ecedac109ba578a9e4c6`, `f8dea9d527d00096ccbe51d934ec98358316ff85`.
- Documentazione rotta: `34b7c4affc632cb69b16abd3a6d33adf5097a693`.


## Ricerca web e lettura URL gratuite: primi due adapter backend — 2 dicembre 2026
- Tavily Researcher: candidato ufficiale con 1.000 crediti/mese, senza carta e hard-stop salvo attivazione volontaria Pay As You Go. Implementato adapter backend e rotta autenticata `POST /api/v1/research/search`, disabilitata per default; richiede tutte le attestazioni no-card/hard-stop/PAYG off/data policy e chiave server-side. Budget persistente globale 900 crediti/mese, rate limit per dispositivo, solo ricerca basic, max 5 risultati, risposta limitata e URL HTTPS; su errori quota 402/429/432/433 blocco fino al mese successivo. Nessuna chiave/account creati e nessuna chiamata live.
- Jina Reader: documentazione ufficiale offre lettura URL e PDF via `r.jina.ai`, senza chiave fino a 20 RPM. Implementata rotta autenticata `POST /api/v1/research/read`, disabilitata per default finché non sono approvate gratuitamente condizioni e termini. Nessuna API key. Limite globale 15 RPM, 5 RPM/device, HTTPS soltanto, host locali/IP non pubblici rifiutati, porta solo 443, risposta max 64 KiB, nessun retry su quota.
- Le due rotte non sono ancora collegate all'app Android e il backend non è pubblicato; non sono utilizzabili dal telefono. Nessun provider/account/chiave attivato, nessuna quota consumata e nessun deploy.
- Test GitHub Actions run 46820411573 sul commit `32fd2f1c0f5918df4baa9bc6f61b8d4ff1e068e1`: `258 passed, 1 warning`. Un run intermedio 46820329823 aveva 2 fallimenti solo perché i fake reader dei test non dichiaravano la proprietà `enabled`; i test sono stati corretti e run successivo superato.
- Ulteriori hardening dopo il run 46820411573: rifiuto delle porte diverse da 443, test relativo. CI sui commit `ba3cf410c80370360015c9696671c292fa8281ce`, `5ab949b2a130339c4657833010dc4eaf49ff1e3c` e `2c551c9970db082317a7591baecd6734ed6bfd11` ancora da completare/verificare.
- Documenti aggiornati: `docs/FREE_AI_EXPANSION_PLAN.md`, `docs/FREE_PROVIDER_BILLING_AUDIT.md`, `docs/FREE_WEB_RESEARCH_IMPLEMENTATION.md`.
- Fonti ufficiali: https://www.tavily.com/pricing ; https://help.tavily.com/articles/8298987937-billing-credits-usage-limits ; https://jina.ai/en-US/reader/ ; https://jina.ai/en-US/api-dashboard/rate-limit/ .


## Protezione DNS e redirect per Jina Reader — 2 dicembre 2026
- Rafforzato JinaReaderClient: prima di inoltrare un URL a r.jina.ai, risolve il dominio con timeout di 5 secondi e rifiuta indirizzi non globali, DNS vuoto o errori di risoluzione. La richiesta HTTP non segue redirect.
- Aggiunti test mock per risoluzione DNS mista pubblico/privato, DNS non disponibile e redirect; nessun test esegue richieste DNS o HTTP reali.
- Limite residuo documentato: resta possibile una discrepanza temporale tra DNS verificato dal backend e DNS risolto dal proxy Jina. Il servizio resta disattivato per impostazione predefinita e richiede approvazione esplicita.
- Commit codice: 4d38b65e7d2b113edd69b4fd5dcc6f8c05033ef0; test: 33ee5005f4490b5748cd913ee4c56b9ff3aeb31b; documentazione: 4aa2d2f7386898e51fd5bc06846774817c920606.


## Ricerca bibliografica OpenAlex gratuita e keyless — 2 dicembre 2026
- Aggiunto OpenAlex per ricerca scientifica/metadati (non ricerca web generale): API base gratuita senza chiave o account, dati CC0. Nessuna API key, account o metodo di pagamento creato; il percorso con chiave/prepaid resta escluso.
- Backend: adapter OpenAlex, endpoint autenticato POST /api/v1/research/scholarly, fino a 5 risultati, risposta massima 64 KiB, rate limit 5/min per dispositivo e 20/min globale, budget prudenziale persistente 80 richieste/giorno UTC; HTTP 429 esaurisce il budget fino al reset UTC.
- Test mock per richiesta keyless, output metadata, validazione query, risposta 429, dimensione massima, budget giornaliero condiviso e autenticazione/route.
- Nessuna richiesta live e nessuna quota consumata; endpoint non ancora collegato ad Android e non utilizzabile dall'app sul telefono.
- Fonti ufficiali: https://help.openalex.org/api/authentication/ ; https://help.openalex.org/api/ .
- Commit adapter: 0094f5903bb708bd475c1f92ad861f7e38729457; route: 46dc4d325fb22c88b90156d5f90ed63bf06fe1bd; hardening metadata: 8b90ec67353cacfe8b119936343c0062cccaf21f; test client: 9035d556adfaca7f1226f8f52c0163d65d44cd2c; test API: 3ca716066413253bb18c157df2da58665cc97dd7; docs implementation: 81ad81b6ce24466a12e92de887735bd5a3e89956; plan: 0bef650e1c1e084f8ed1c984e8acd0b4843ca86b; audit: 6743cf1ee489e60ceb2b615155cc3b985e92eb70.


## Client Android e pannello Ricerca online — 2 dicembre 2026
- Aggiunto OnlineResearchClient nel client Android: chiamate autenticate a ricerca web Tavily, lettura URL Jina e ricerca scientifica OpenAlex; solo HTTPS, token dispositivo, nessun redirect, risposta massima 64 KiB, nessuna chiave provider sul telefono.
- Aggiunto pannello Ricerca alla schermata chat con query web, ricerca pubblicazioni e lettura URL HTTPS. I risultati restano visualizzati nel pannello e non vengono iniettati automaticamente nella conversazione.
- Aggiunti test JVM per rifiuto HTTP, token mancante e query troppo breve. Non eseguiti build/test Android; nessun APK creato.
- Commit client: 5b5c648bf584185b21183cf88516530c33f684ed; UI: 35dc89fe4388cd082404197eedac44a740dae835; test: 534488a470f6a77db68017f2f60dd576b37cd763; documentazione: 57e870b8b090b3554edd0e306cc12e6f2664aaa7.


## Collegamento strumenti di ricerca alla chat Android — 2 dicembre 2026
- Il pannello Ricerca ora invoca le rotte backend per Tavily (ricerca web, se abilitata), Jina Reader (lettura URL, se abilitata) e OpenAlex keyless (ricerca bibliografica gratuita).
- I risultati sono mostrati in un pannello separato e non vengono ancora inseriti automaticamente nel contesto della conversazione; il collegamento al backend richiede pairing e servizio HTTPS/database effettivamente attivi.
- Corretto il riferimento Kotlin alla funzione condivisa di lettura limitata dei corpi HTTP di errore: dentro OnlineAssistantClient è richiamata come membro, dall'oggetto OnlineResearchClient è qualificata come OnlineAssistantClient.readBoundedHttpErrorBody.
- CI backend: suite Python completata con successo sul commit 76575294 (run 46848391396). CI Android del commit 514479db in corso al momento dell'aggiornamento; precedenti run Android hanno rilevato errori di qualificazione Kotlin poi corretti. Non dichiarare ancora superata la CI Android.
- Nessun APK creato; nessun provider live contattato, nessuna quota consumata, nessun account/chiave o servizio attivato.
- Commit Android fix: 514479dbadb9754a9f2b61e580eaeeed773ce1ab.


## Ricerca Crossref e Wikipedia integrate — 2 dicembre 2026
- Backend: nuovi adapter Crossref (pool Public anonimo, nessuna chiave) e Wikipedia italiana (API pubblica, User-Agent identificativo), endpoint autenticati `/api/v1/research/crossref` e `/api/v1/research/wikipedia`.
- Limiti: Crossref 1 richiesta/s globale e 5/min/device; Wikipedia 8/min globale e 5/min/device; entrambi massimo 5 risultati e 64 KiB di risposta upstream, redirect disabilitati, HTTP 429 gestito con pausa.
- Android: aggiunti client e pulsanti Crossref/Wikipedia nel pannello Ricerca; i risultati mostrano link e metadati e non sono inseriti automaticamente nella chat.
- Test aggiunti: adapter mock, assenza chiave Crossref, User-Agent, 429, route autenticate e validazione input Android.
- Commit backend adapter: 01c04d3c7ea24e8ed59d939503388463eb4c2bdc; route: 1caa2f9853b5e50d02701a24dfa9fe1bab50dc70; test adapter: c34d7e6643edc716f0b1104b2ef1e0289ad46518; test route: fb0348c2063fb2fc702f3dd5b183908e2d8c032f; client Android: 8c26360fa40cf01d6a824081d3820a1375d28618; UI: 52827c127b10f10eb8b317b8ab4fbdec9fb81006; test Android: 81d0eb3a8f8ae941c5c796800a50c531b63db2fa.
- CI avviata dai commit; esito da verificare. Nessuna build APK, nessuna chiamata provider live, nessuna quota consumata.


### Verifica CI strumenti Crossref/Wikipedia — aggiornamento 2 dicembre 2026
- Suite backend `test_research.py` completata con successo sul commit test adapter `c34d7e66` (run 46848929773).
- Test endpoint/route Crossref e Wikipedia completati con successo sul commit `fb0348c2` (run 46848951569).
- Test route commit `1caa2f98` e adapter commit `01c04d3c` hanno completato con successo i rispettivi workflow (run 46848912111 e 46848887752).
- Workflow Android per i nuovi client/UI/test è ancora in esecuzione (run 46848969704, 46848990870, 46849003582); non dichiarare completata la verifica Android finché non termina.
- Nessuna chiamata reale ai provider, nessun account/chiave/pagamento, nessun APK o deploy.


## Integrazione arXiv — 2 dicembre 2026
- Backend: adapter Atom arXiv keyless e endpoint autenticato `/api/v1/research/arxiv`; massimo 5 risultati e 64 KiB, User-Agent identificativo, HTTPS, redirect disabilitati, parser XML che rifiuta DOCTYPE/ENTITY.
- Limite condiviso globale 1 richiesta ogni 3 secondi (non distribuito tra macchine) e 5/minuto per dispositivo; non scarica PDF.
- Android: client, pulsante arXiv e visualizzazione titolo, abstract, autori, data e link nel pannello Ricerca.
- Test mock per parsing Atom, User-Agent, assenza credenziali, XML non sicuro, 429 e route autenticata; test Android di validazione input.
- Commit adapter: 8ca2da213db675e1719f352577163db4e79d8653; endpoint: 5ffef1821df357dac22c7ba8d3072306987e5581; test adapter: 43f6cecffb2e0d26911b27c9186bb1e033285b44; test route: bed908d56d866485bc9623b1715ac5a232c5dcdd; client Android: ef826c4231c3bef54987ed3aac509613364d2742; UI: 6dbe0d25bc5aaa8b327fac77106008e06331aff2; test Android: 39d71344c93ed8e008fe7ab2c54ffd438d118451.
- CI Android/backend ancora in corso; nessun APK, nessuna chiamata live, nessuna quota consumata.


### CI arXiv e correzione fixture SSE — 2 dicembre 2026
- Backend: tutti i workflow verificati per adapter, endpoint e test arXiv sono riusciti (run 46853044599, 46853066281, 46853082022, 46853096540 e 46853185945).
- Corretto un test Android preesistente: la connessione fittizia del test di cancellazione SSE non dichiarava `Content-Type: text/event-stream`, quindi il client la rifiutava prima di raggiungere la lettura bloccata. La fixture ora dichiara il tipo SSE corretto.
- La CI backend del commit fixture `122159ab` è riuscita; CI Android per lo stesso commit è ancora in esecuzione (run 46853185765). I precedenti workflow Android hanno rilevato quel difetto di fixture, non errori di compilazione delle nuove schermate.
- Nessun APK creato, nessun servizio esterno contattato dal vivo, nessuna quota consumata.


### CI Android completata per la ricerca arXiv — 2 dicembre 2026
- Workflow Android fast checks completato con successo sul commit `122159ab590ec034fa4c606bc794ee327ed72a1d`, run `46853185765`.
- Il workflow include `Run Android unit tests` concluso con successo dopo la correzione della fixture SSE. Le integrazioni Android Crossref/Wikipedia/arXiv sono quindi compilate e la suite JVM è superata nel commit verificato.
- Workflow backend sullo stesso commit completato con successo (run `46853185945`). I test specifici arXiv backend sono passati anche nei run `46853082022` e `46853096540`.
- Restano da fare deployment HTTPS/database, pairing con un dispositivo, almeno un provider LLM gratuito effettivamente autorizzato e test end-to-end su telefono. Nessun APK creato.


## Audit infrastruttura gratuita Cloudflare — 2 dicembre 2026
- Escluso Render Postgres Free come archivio permanente: scade dopo 30 giorni; il Web Service Free va in sleep dopo 15 minuti e il filesystem è effimero. Inoltre il traffico outbound oltre la quota inclusa può essere fatturato. Non è compatibile con il requisito di gratuità senza addebiti automatici.
- Individuata una possibile architettura più coerente: Cloudflare Workers Free + Python Workers/FastAPI ASGI + D1. La documentazione Cloudflare supporta FastAPI su Python Workers e l'accesso ai binding tramite FFI Python/JavaScript.
- Limiti ufficiali Workers Free: 100.000 richieste/giorno, 10 ms CPU per invocazione e 128 MB RAM. D1 Free: 5 milioni righe lette/giorno, 100.000 righe scritte/giorno, 500 MB per database e 5 GB complessivi; al superamento delle quote Free le query vengono rifiutate, senza addebito automatico. Cloudflare dichiara che il piano Workers Free non richiede carta.
- Workers AI: pool condiviso di 10.000 Neurons/giorno; GLM-4.7-Flash resta tra i modelli accessibili su Free. I diversi modelli non sono provider indipendenti e condividono la stessa quota: al suo esaurimento si deve fermare la generazione, non aggirare il limite cambiando modello.
- Pairing: WAF Free consente una sola regola, conteggio per IP, percorso come campo di match, finestra di 10 secondi e blocco di 10 secondi. La regola WAF richiede però un dominio/zone controllato; il sottodominio workers.dev è gestito da Cloudflare e non dà controllo della propria zona WAF. Il Rate Limiting binding Worker è approssimativo e separato per località Cloudflare, quindi non basta da solo come protezione globale rigorosa.
- Percorso da prototipare: rate limiter IP globale e persistente su D1, eseguito nel Worker prima di inoltrare la richiesta all'app FastAPI; fail-closed in caso di errore/limite D1. Solo test locali/CI e verifica del comportamento 429/429 equivalente, nessun deploy.
- Blocco tecnico da risolvere: il database attuale è sincrono SQLite/PostgreSQL; D1 è un binding asincrono JavaScript e non espone una connessione sqlite3 standard. Serve un adattatore D1 dedicato e test di concorrenza/idempotenza, non è una sostituzione di URL. Va inoltre verificata la compatibilità delle dipendenze Python (in particolare cryptography/httpx) e dello streaming SSE entro i limiti Workers.
- Stato: candidatura tecnica, non infrastruttura attivata. Nessun account, token o servizio creato; nessun deploy, nessuna chiamata a provider, nessun APK.

## Aggiornamento stato ricerca — 2 dicembre 2026
- La Fase 4 non è più “non integrata”: OpenAlex, Crossref, Wikipedia italiana e arXiv sono collegate al backend e al pannello Ricerca Android; ricerca Tavily e lettura Jina sono presenti ma disabilitate finché non vengono approvate e configurate. I risultati restano separati dalla chat e non vengono iniettati automaticamente nel prompt.
- Le integrazioni di ricerca sono codice verificato da CI, non servizi già operativi sul telefono: richiedono backend HTTPS, database e pairing.


## Prototipo Cloudflare edge per il pairing — 2 dicembre 2026
- Aggiunto `services/cloudflare-edge`: Worker indipendente con Service Binding verso il futuro backend `superia-api`, migrazione D1 e configurazione Wrangler senza credenziali.
- Protegge esclusivamente `POST /api/v1/device/pair`: massimo 5 tentativi per IP ogni 10 secondi; finestra fissa.
- Il contatore usa un singolo UPSERT D1 con `RETURNING`; il client IP è letto da `CF-Connecting-IP` e trasformato in HMAC-SHA-256 con segreto server-side. L'IP grezzo non viene persistito.
- Superata la soglia: HTTP 429 + `Retry-After`. D1/secret/header mancanti o errore DB: HTTP 503 e pairing non inoltrato (fail-closed). Le altre route vengono inoltrate senza consumare il contatore.
- Pulizia pianificata delle righe inattive da 24 ore.
- Verifiche locali: 11 test Node superati; query UPSERT/RETURNING verificata anche con SQLite locale. I test di concorrenza usano un mock e non equivalgono a una prova su D1 reale.
- Workflow GitHub Actions dedicato aggiunto; stato remoto non ancora verificato. Il CI non va dichiarato superato finché non si acquisisce il run.
- Non è stato creato database D1, non è stato impostato alcun segreto, il binding backend è un riferimento futuro e non è stato eseguito alcun deploy. Il gate pairing del backend esistente resta disabilitato.


## Revisione hosting: Neon + Hyperdrive — 2 dicembre 2026
- Nuova evidenza ufficiale: Cloudflare Hyperdrive supporta Python Workers e documenta psycopg come driver PostgreSQL testato. Questo può mantenere il backend SuperIA su PostgreSQL, evitando la migrazione sincrona/asincrona completa a D1.
- Neon Free: 100 CU-hours/mese, 1 GB storage/progetto, 5 GB egress, scale-to-zero dopo 5 minuti; al limite compute/egress il compute viene sospeso e al limite storage le scritture vengono rifiutate. Piano Free dichiarato senza carta; non abilitare upgrade o billing.
- Hyperdrive Free: 100.000 query/giorno e circa 20 connessioni origin per configurazione. Python Workers/Hyperdrive Python sono Beta.
- Blocco da misurare: Workers Free ha 10 ms CPU per richiesta; FastAPI/Pydantic/crypto potrebbero superare il limite. Se l'overrun diventa costante, si scarta la soluzione senza passare a Workers Paid.
- Le operazioni DB sincrone su Python Workers devono essere serializzate secondo la documentazione Cloudflare. Da implementare un adattamento per-request dei parametri Hyperdrive e test di concorrenza.
- Architettura aggiornata: Neon+Hyperdrive candidato per DB principale; D1 resta dedicato al rate limit edge pairing. Nessun account, DB, Hyperdrive, secret o deployment creato.
- CI edge guard: run 46857540170 concluso SUCCESS sul commit c600b4e33de9eb0582493f4111a2833bcac3712c; job pairing-edge-tests e step Run isolated edge guard tests entrambi SUCCESS. I test Node locali (11) e la verifica SQL SQLite locale sono superati; non è ancora una prova D1 reale.


## Python Workers: runtime e backend FastAPI — 2 dicembre 2026
- Cloudflare Python runtime compatibility probe run 46859101996 SUCCESS: FastAPI, httpx, psycopg 3.3.5 e PyCryptodome AES-GCM caricati nel runtime locale; nessun DB o servizio esterno chiamato.
- Rimosso cryptography, che causava crash Pyodide; sostituito con PyCryptodome AES-GCM. Formato dati compatibile con il precedente AES-GCM: 12-byte nonce + ciphertext + 16-byte tag. Test round-trip, troncamento e manomissione tag aggiunti.
- psycopg senza componente binary non caricava libpq; il runtime probe ora usa psycopg[binary], verificato nel runtime locale.
- Aggiunto services/api/worker.py come entrypoint root del Worker: importa l'app FastAPI esistente. Aggiunto ContextVar per i parametri Hyperdrive per-request e connessione psycopg tramite binding (senza URL o password globali).
- Le richieste Worker vengono serializzate con asyncio.Lock per rispettare la cautela Cloudflare sulle operazioni psycopg sincrone. La serializzazione comprende lo stream SSE e impedisce richieste parallele durante la generazione; limite accettato provvisoriamente per l'uso personale.
- Senza binding Hyperdrive le route /api/v1/* rispondono 503 fail-closed; /health e OpenAPI restano disponibili.
- Cloudflare SuperIA API runtime tests run 46860322968 SUCCESS: FastAPI reale avviato localmente, 17 route caricate (incluse chat SSE e ricerca OpenAlex), 503 senza DB verificato.
- Backend tests run 46860322758 SUCCESS: suite backend e PostgreSQL effimero superati, inclusi test di iniezione Hyperdrive.
- Dipendenze centralizzate in services/api/pyproject.toml; workflow backend migrato a uv. Rimossi requirements.txt/requirements-dev.txt legacy; rimosso render.yaml obsoleto; guida Vercel archiviata.
- Nessun account/database/Hyperdrive/secret Cloudflare o Neon creato; nessun deploy, nessuna chiamata provider reale, nessun APK.
- Gate ancora aperti: misura del budget CPU Free reale (10 ms), connessione Hyperdrive/Neon vera, quote e scale-to-zero Neon, concorrenza SSE con DB vero, rate limit D1 reale e test sul dispositivo Android.


## Verifica end-to-end locale Python Worker + PostgreSQL — 2 dicembre 2026
- Il workflow Cloudflare SuperIA API runtime tests run 46861592128 è concluso SUCCESS sul commit 9410403c39134342f5163a056f95a5169746a9af.
- Il workflow avvia il Worker Python con l'app FastAPI esistente, carica 17 route (chat SSE e ricerca incluse) e interroga /health e /openapi.json.
- Hyperdrive binding in modalità locale collegato al PostgreSQL effimero del job tramite CLOUDFLARE_HYPERDRIVE_LOCAL_CONNECTION_STRING_HYPERDRIVE; la route admin /api/v1/readiness verifica database, tabelle auth, idempotenza e store condivisi. La risposta HTTP resta 503 perché non è configurato alcun provider AI, condizione prevista e verificata.
- Il workflow Backend tests run 46861592107 è concluso SUCCESS sullo stesso commit.
- Questi risultati verificano il runtime locale Wrangler/Pyodide e il percorso DB simulato localmente; non sono una prova su Cloudflare remoto, Neon o Hyperdrive reale.
- Nessun account o servizio attivato, nessun DB persistente creato, nessun provider contattato, nessun APK generato.


## Workers AI binding gratuito senza API key — 2 dicembre 2026
- Integrato il binding nativo Cloudflare Workers AI nell'entrypoint Python; Wrangler di produzione dichiara AI binding e SUPERIA_FREE_ONLY=true. Nessun API key/account token Cloudflare viene inserito nell'app o nel repository.
- Router attiva il binding soltanto quando il binding runtime è presente e free-only è true; modello fissato e allowlistato: @cf/zai-org/glm-4.7-flash.
- Implementata risposta dal binding, esposizione del modello nella lista modelli e stato provider. Errore quota 3036 disabilita il provider fino a verifica manuale; 3040 applica cooldown; errore 5035/piano a pagamento disabilita senza upgrade.
- Test mock risposta e hard-stop quota superati: Backend tests run 46862402088 SUCCESS sul commit 0ea08fe8ae5088ca715fc89d67233e7152e94abc.
- Il runtime Worker con nuovo entrypoint è stato verificato in CI run 46862320016 SUCCESS; il binding AI è configurato ma non è stata inviata alcuna inferenza reale.
- Streaming nativo integrato: il binding usa stream=true; il reader JS ReadableStream viene consumato da Python tramite Pyodide, i byte passano dal parser SSE con limite riga 64 KiB e i delta vengono inoltrati progressivamente. Richiesti [DONE] e almeno un delta non vuoto.
- Test mock streaming SSE superati: Backend tests run 46862830768 SUCCESS sul commit 2351157c019e19ca81749c08eaa7469fcef6eabd.
- Runtime Python Worker dopo la modifica superato: run 46862816252 SUCCESS sul commit fd8e5a5e4269363afe02eec370f46b4a8a6dc441. Il runtime test carica l'app completa ma non invoca il modello AI; la compatibilità live del flusso AI resta da verificare con autorizzazione esplicita e quota disponibile.
- Nessun account, servizio, database o segreto creato/attivato; nessuna quota consumata; nessun deploy o APK.


## Streaming Workers AI — 2 dicembre 2026
- Implementato consumo del ReadableStream nativo del binding AI tramite reader.read() Python/Pyodide; i chunk sono convertiti in byte e passati al parser SSE già limitato a 64 KiB per riga.
- SuperIA inoltra i delta progressivi e richiede terminatore [DONE] e testo non vuoto; flussi incompleti o errori provider restano retryable e non vengono salvati come completati.
- Test simulati del parser/reader superati nel backend run 46862830768; runtime Python Worker completo superato run 46862816252. Nessuna inferenza live inviata, nessuna quota consumata.
- Rimane da verificare il flusso contro il binding AI reale, solo dopo autorizzazione, e la compatibilità/tempo CPU su Cloudflare Free remoto.


## Verifica stream JS reale nel runtime Python Worker — 2 dicembre 2026
- Cloudflare SuperIA API runtime tests run 46864439341 SUCCESS sul commit f68186c19bc8a374f2d32a447c093463f8030133.
- Il test usa un JavaScript ReadableStream creato senza eval/dynamic code generation, lo legge dal Python Worker tramite Pyodide, lo inoltra attraverso una route FastAPI StreamingResponse e verifica due delta SSE e il terminatore done.
- Il test verifica anche che il ContextVar del binding AI sia disponibile durante l'iterazione differita del body ASGI, dopo la creazione della Response.
- Backend tests run 46864439344 SUCCESS sullo stesso commit.
- Corretto il ciclo di vita delle variabili d'ambiente Worker: i valori immutabili di deployment vengono mantenuti nell'isolate, perché il corpo SSE può essere eseguito dopo la creazione della Response. Non sono valori specifici dell'utente o della singola richiesta.
- Questa è una prova locale Pyodide/ASGI con binding AI simulato; nessuna inferenza Workers AI reale, nessuna quota consumata e nessun test su Cloudflare remoto.


## Hosting PostgreSQL gratuito — Neon Free idoneo, non attivato — 2 dicembre 2026
- Audit ufficiale: piano Free permanente, $0 e senza carta; 100 CU-hours/progetto/mese, 1 GB storage, 5 GB egress, 10 branch, max 2 CU, scale-to-zero dopo 5 minuti.
- Hard-stop documentato: compute sospeso al raggiungimento di CU-hours o egress fino al mese successivo; storage oltre il limite blocca nuove scritture. Nessun passaggio automatico al piano a pagamento.
- Neon è compatibile con il percorso PostgreSQL/Hyperdrive già implementato. Regione UE da scegliere prima della creazione del progetto.
- Escluso Neon AI Gateway perché richiede carta e crediti prepagati.
- Nessun account/progetto/secret/DB creato o attivato. Prossimo gate hosting: dry-run bundle Workers, verifica limite CPU Free 10 ms, poi solo con autorizzazione esplicita collegare Neon e Hyperdrive reali.


## Refactor src e dimensione Worker entro limite — 2 dicembre 2026
- Spostati tutti i moduli backend in services/api/src/app e l'entrypoint in services/api/src/worker.py; i probe runtime in src/ai_stream_probe.py. Rimossi i vecchi duplicati root e l'entrypoint/test Vercel ormai superati.
- Backend tests run 46866943272 SUCCESS sul commit 45f9f4dc5be568d97c751adf66c36f69ef0b5423.
- Cloudflare SuperIA API runtime tests run 46866943308 SUCCESS sullo stesso commit: 17 route FastAPI caricate, Hyperdrive locale/PostgreSQL effimero inizializzato, bridge JS ReadableStream → Pyodide → FastAPI SSE verificato.
- Dry-run Wrangler senza deploy: Total Upload 29.515,64 KiB (28,82 MiB non compresso), gzip 7,21 MiB; sotto il limite di 64 MiB.
- La precedente dimensione di 65 MiB era causata da .venv/.venv-workers e file di test inclusi con entrypoint root. Il layout src risolve il problema.
- Nessun deploy, nessun account/secret/DB reale creato, nessuna inferenza AI live o quota consumata.
- Gate ancora aperto: limite 10 ms CPU del piano Workers Free da verificare su Cloudflare remoto; non passare a un piano Paid se non basta.


## Hyperdrive Free quota audit — 2 dicembre 2026
- Hyperdrive disponibile sul piano Workers Free: 100.000 query DB/giorno, reset UTC 00:00; superata la quota, le query successive falliscono (hard-stop). Egress gratuito.
- Neon Free + Hyperdrive Free sono compatibili come percorso PostgreSQL gratuito; query cache-hit contano comunque nella quota.
- Nessun binding Hyperdrive reale o progetto Neon attivato. Fonti ufficiali Cloudflare pricing/limits verificate.


## Conferma build Worker dopo regole ignore — 2 dicembre 2026
- Aggiunto `services/api/.wranglerignore` per escludere l'ambiente virtuale host e i test dal pacchetto, mantenendo i moduli Pyodide necessari al runtime.
- Cloudflare SuperIA API runtime tests run 46867357927 SUCCESS sul commit a14b134391d6114893a74fa206157a0e609378bc.
- Il test ha caricato 17 route FastAPI, inizializzato gli store PostgreSQL effimeri tramite Hyperdrive locale e verificato lo stream JavaScript ReadableStream → Python/Pyodide → FastAPI SSE.
- Dry-run Wrangler: Total Upload 29.515,64 KiB (28,82 MiB non compresso), gzip 7,21 MiB; sotto il limite Free di 64 MiB.
- Backend tests run 46867358030 SUCCESS sullo stesso commit.
- Il precedente superamento dei 64 MiB era relativo a una build precedente al riordino src; non è un limite attuale del pacchetto.
- Nessun deploy, nessun account/secret/DB reale creato, nessuna inferenza AI live o quota consumata. Il limite CPU remoto Workers Free (10 ms) resta da verificare.


## Limite test locale AI binding — 2 dicembre 2026
- Il binding AI in Wrangler viene esposto come risorsa remote anche in locale; Wrangler richiede CLOUDFLARE_API_TOKEN per avviare il proxy remoto.
- Nessun token è stato creato o fornito e non è stata effettuata alcuna chiamata/inferenza remota. Il binding AI è presente soltanto nella configurazione di produzione; il probe CI resta offline e usa un binding mock per verificare il flusso SSE.
- L'integrazione Python/AI binding è coperta da test mock e la compatibilità del runtime locale/streaming è verificata; il binding Cloudflare reale, la quota e il CPU time remoto restano da verificare dopo autorizzazione esplicita e disponibilità di un account Free.


## Riconferma CI dopo isolamento del binding AI remoto — 2 dicembre 2026
- Backend tests run 46867723019 SUCCESS e Cloudflare SuperIA API runtime tests run 46867722772 SUCCESS sul commit e9b74185585d4566514a050df7d6da90bc03c3d7.
- Test runtime: 17 route FastAPI, PostgreSQL/Hyperdrive locale, SSE bridge JS ReadableStream → Pyodide → FastAPI e dry-run bundle 28,82 MiB.
- Il probe locale non include il binding AI reale: Wrangler lo classifica come remote e richiede CLOUDFLARE_API_TOKEN per aprire il proxy. Per mantenere il test offline e non usare token, è stato escluso dal probe; resta presente solo nella configurazione di produzione.
- Nessun token, account, deploy, inferenza remota o quota consumata.


## Protezione pairing edge e runtime Worker — 2 dicembre 2026
- Rafforzato il segreto HMAC per l'hash IP: ora deve essere presente e contenere almeno 32 byte; in caso contrario il pairing risponde 503 fail-closed.
- Aggiunti test per segreto mancante e segreto debole. Cloudflare edge guard tests run 46867985289 SUCCESS sul commit 41aa7608c37a9b32b4c56e02b6f922777ce066cc.
- Backend tests run 46867985235 SUCCESS sullo stesso commit.
- Corretto il test runtime readiness: un binding Workers AI locale presente ma non ancora sondato è uno stato valido (`configured_not_probed`), non equivale a provider live verificato.
- Cloudflare SuperIA API runtime tests run 46867903534 SUCCESS sul commit 58eb8210fa423146ba02a7e0fad687befebde50a: 17 route FastAPI, PostgreSQL locale via Hyperdrive, streaming ReadableStream/Pyodide/FastAPI SSE e dry-run bundle 28,82 MiB.
- Nessun deploy Cloudflare, database D1/Neon reale, segreto, account o inferenza AI live attivati. Restano da autorizzare e verificare su account reale: pairing edge HTTP 429/D1 fail-closed, CPU 10 ms del piano Workers Free, quota AI live e dispositivo Android.


## Pairing edge guard e D1 Free — 2 dicembre 2026
- Worker edge dedicato protegge POST /api/v1/device/pair: 5 tentativi per IP ogni 10 secondi, finestra atomica condivisa D1; IP memorizzato solo come HMAC-SHA-256, mai in chiaro.
- D1 mancante, secret mancante/corto, IP header mancante, errori o quota D1 esaurita bloccano il pairing con 503 (fail-closed); soglia superata produce 429 e Retry-After.
- Test CI edge guard run 46867985289 SUCCESS: concorrenza, quota, 429, reset finestra, privacy IP, fail-closed, pass-through route.
- D1 Free: 5M righe lette/giorno, 100k scritte/giorno, 5GB storage totale e 500MB per database; al superamento delle quote daily, query rifiutate fino a mezzanotte UTC. Nessun costo automatico.
- Worker edge non ancora distribuito: D1 database ID, secret HMAC, Service Binding API e URL backend reale da configurare e verificare su Cloudflare.
- La configurazione backend e probe imposta limits.cpu_ms=10; il runtime locale passa con questo cap, ma non equivale a una misura CPU su Cloudflare remoto.


## Contexto Hyperdrive durante streaming SSE — 2 dicembre 2026
- Esteso il probe Python Worker con una route FastAPI StreamingResponse che legge il ContextVar Hyperdrive soltanto quando il body viene effettivamente consumato, dopo il ritorno di `asgi.fetch` e il reset del contesto nel Worker entrypoint.
- Verificato che host, porta, utente e database restano disponibili nel contesto differito; la route risponde con evento SSE di conferma. Nessuna credenziale reale usata: valori fittizi di test.
- Cloudflare SuperIA API runtime tests run 46868282137 SUCCESS sul commit 8d80efb69697336699ee70edefbe9480aebb1fcf.
- Backend tests run 46868281896 SUCCESS sullo stesso commit.
- Dry-run Worker: 29.516,41 KiB (28,82 MiB) non compresso, sotto il limite 64 MiB.
- Nessun deploy o collegamento a Hyperdrive/Neon reale. Il test dimostra il ciclo di vita del contesto nel runtime locale, non la connettività al database remoto.


## Backend non esposto direttamente — 2 dicembre 2026
- Impostato workers_dev=false sul Worker superia-api: il backend non deve avere un endpoint pubblico diretto che aggiri il pairing edge guard.
- Il Worker edge superia-pairing-edge resta pubblico su workers.dev e inoltra al backend esclusivamente tramite Service Binding API.
- CI verifica staticamente: backend privato, edge pubblico, Service Binding coerente, Workers AI binding configurato, SUPERIA_FREE_ONLY=true e limits.cpu_ms=10.
- Nessun deploy effettuato; il Service Binding e D1 restano placeholder fino all'attivazione autorizzata.


## Verifica configurazione privata e cap CPU Free — 2 dicembre 2026
- Cloudflare API runtime run 46868646664 SUCCESS e backend tests run 46868646551 SUCCESS sul commit fdfb12737c058e5c64599162136a868c15b622e7.
- CI verifica 17 route FastAPI, PostgreSQL/Hyperdrive locale, SSE bridge JS ReadableStream/Pyodide/FastAPI, configurazione privata del backend, edge pubblico, Workers AI binding dichiarato, SUPERIA_FREE_ONLY=true, limits.cpu_ms=10 e bundle dry-run 28,82 MiB.
- API backend ha workers_dev=false: non può essere raggiunta direttamente da Internet; il solo Worker pubblico è l'edge guard, che inoltra tramite Service Binding.
- Il runtime locale passa con il cap CPU configurato a 10 ms; ciò non misura il CPU time reale su Cloudflare remoto e non sostituisce la prova remota.
- Edge guard test run 46867985289 SUCCESS; D1 Free hard-stop verificato documentalmente. D1, Service Binding, Neon e AI binding reali non sono ancora attivati.
- Nessun deploy, nessun account/secret/DB reale creato, nessuna inferenza live, nessuna quota consumata e nessun APK generato.


## Pairing backend mantenuto disabilitato — 2 dicembre 2026
- In wrangler.jsonc è impostato esplicitamente SUPERIA_PAIRING_EDGE_RATE_LIMIT_CONFIRMED=false.
- Il pairing backend resta in 503 fail-closed finché D1 edge guard non sarà distribuito e verificato da Cloudflare con 429, fail-closed su errore/quota, Service Binding e IP header affidabile.
- La CI verifica che il flag resti false; non attivarlo prima del test remoto.


## Microfase 37 — checklist provisioning stack gratuito — 2 dicembre 2026
- Creato `docs/FREE_STACK_PROVISIONING_CHECKLIST.md` con sequenza operativa controllata per Cloudflare Workers Free/Python Workers/Workers AI, Neon Free, Hyperdrive Free e D1 Free.
- La checklist distingue test CI/locali da prove remote e stabilisce gate espliciti: nessun deployment senza ID/secret reali; pairing sempre disabilitato fino a test edge remoto; nessuna chat dichiarata online prima di inferenza reale; nessun APK prima dei test end-to-end.
- Ordine di attivazione: verifica account Cloudflare senza carta → Neon Free in regione UE → Hyperdrive → D1/migrazione → Worker API privato e AI binding → edge guard pubblico → prove 429/fail-closed → inferenza reale → test Android.
- Vincolo economico ribadito: interrompere se un servizio richiede carta, trial, upgrade, ricarica o billing; nessun fallback a pagamento.
- Stato: documentazione di provisioning pronta; account, database, secret, binding remoti e deployment non creati/attivati. La prossima dipendenza è l'accesso esplicito agli account/servizi reali e la verifica senza metodo di pagamento.


## Microfase 38 — preflight Cloudflare free-only — 2 dicembre 2026
- Creato `scripts/check_cloudflare_free_config.py`: controllo statico fail-closed della configurazione API/edge, private API, Workers AI binding, cap CPU 10 ms, free-only, pairing non confermato, Service Binding, placeholder Hyperdrive/D1 e URL database sentinella. Non legge segreti, non chiama servizi remoti e non esegue deploy.
- Integrato il controllo nel workflow `cloudflare-api-runtime-tests.yml` e aggiunti i percorsi dello script/configurazione edge ai trigger CI.
- La configurazione resta volutamente bloccata al deploy: gli ID Hyperdrive e D1 sono ancora placeholder. Nessun account o risorsa reale attivata.
- Audit ufficiale Cloudflare aggiornato: Workers Free prevede 100.000 richieste/giorno e 10 ms CPU per richiesta; Workers AI include 10.000 Neurons/giorno gratuite. Oltre la quota AI, sul piano Free le richieste falliscono; l'uso oltre soglia richiede Workers Paid, quindi SuperIA deve fermarsi o passare soltanto a un altro provider gratuito approvato. `@cf/zai-org/glm-4.7-flash` risulta elencato tra i modelli accessibili sul piano Free, ma l'abilitazione dell'account e l'inferenza reale restano da verificare.
- Fonte ufficiale: https://developers.cloudflare.com/workers/platform/limits/ ; https://developers.cloudflare.com/workers-ai/platform/pricing/ ; https://developers.cloudflare.com/changelog/product/workers-ai/ . Rapporto: [MICROFASE_38_PREFLIGHT_AND_FREE_QUOTA.md](MICROFASE_38_PREFLIGHT_AND_FREE_QUOTA.md).
- Stato: controllo aggiunto; run CI del nuovo commit da verificare. Nessun deploy, nessuna inferenza live, nessun APK. Obiettivo invariato: prima risposta reale dell'AI nella chat online.


## Microfase 39 — runbook prima risposta AI reale — 2 dicembre 2026
- Verificati i workflow della microfase 38: Backend tests e Cloudflare API runtime tests completati con successo sul commit `204d7ee`; i run successivi dei backend tests sui commit `d80450d` e `6138f68` sono anch'essi SUCCESS.
- Creato `docs/LIVE_CHAT_FIRST_RESPONSE_RUNBOOK.md` con la sequenza operativa account gratuiti → Neon/Hyperdrive/D1 → deploy privato API + edge pubblico → readiness → singola probe Workers AI → test pairing edge → pairing Android → prima risposta SSE reale → seconda domanda nella stessa chat.
- Il runbook chiarisce che la probe consuma una piccola quota reale, che il binding Workers AI è nativo (`env.AI`) e che non va inventata una API key per esso.
- Criterio APK invariato: probe reale superata, readiness ready, pairing edge verificato, risposta Android con delta/done e seconda domanda riuscita; nessun pagamento.
- Stato: documentazione pronta; account/risorse/deploy/probe reale non eseguiti. Nessun APK.
- Rapporto: [LIVE_CHAT_FIRST_RESPONSE_RUNBOOK.md](LIVE_CHAT_FIRST_RESPONSE_RUNBOOK.md).


## Microfase 40 — probe live protetta per la prima risposta AI — 2 dicembre 2026
- Aggiunto `scripts/probe_live_free_chat.py`: verifica HTTPS/health, readiness DB e store, configurazione provider e, solo con flag esplicito `--run-inference`, invia una singola probe breve al provider gratuito.
- Token admin e URL sono letti esclusivamente da variabili d'ambiente; mai stampati o salvati nel repository. Redirect rifiutati, risposta limitata a 256 KiB, nessun retry e nessun fallback a pagamento.
- La probe richiede infrastruttura operativa e provider `configured_not_probed`; dopo l'inferenza verifica `status=ready` e `fresh_probe_passed`.
- Documentazione: [MICROFASE_40_LIVE_PROBE.md](MICROFASE_40_LIVE_PROBE.md).
- Stato: codice e procedura preparati; non eseguiti su servizi remoti, nessuna quota consumata, nessun pairing/deploy e nessun APK. Il test Android con risposta SSE e seconda domanda resta obbligatorio.


## Microfase 41 — nuova regola: nessun account esterno — 2 dicembre 2026
- L'utente ha stabilito che SuperIA deve poter essere aperta e usata senza creare account presso provider/hosting/database, senza installare altre app, senza inserire API key e senza pagare.
- Verifica iniziale: UsingOpen offre chat guest con 10 prompt/giorno ma non documenta un'API pubblica; ROK offre chat guest ma l'API richiede una chiave rilasciata manualmente e le funzioni avanzate richiedono account; Carpathian offre chat guest senza quota messaggi dichiarata ma la sua API è a pagamento per token e richiede chiave; Duck.ai offre chat consumer gratuita senza account ma non è stata trovata un'API pubblica ufficiale.
- Decisione: sospendere il provisioning Cloudflare/Neon/D1/Hyperdrive, perché richiede account esterni. Escludere API a pagamento, chiavi da inserire, scraping e bridge non ufficiali dei siti consumer.
- Prossimo passo: verificare la fattibilità di schermate guest/WebView dentro SuperIA. Questo percorso non va confuso con un'integrazione API nativa: cookie, CSP/X-Frame-Options, login, limiti e termini del provider possono impedirlo.
- Nessun account creato, nessuna chiave richiesta, nessun deploy, nessuna inferenza live e nessun APK.
- Rapporto: [MICROFASE_41_NO_EXTERNAL_ACCOUNTS.md](MICROFASE_41_NO_EXTERNAL_ACCOUNTS.md).


## Microfase 42 — catalogo provider e collegamenti autorizzati — 2 dicembre 2026
- Nuova regola: account SuperIA unico; provider anonimi prima scelta; quando un provider richiede un account, collegamento una tantum solo tramite OAuth/delega ufficiale oppure, se inevitabile e scelto esplicitamente dall'utente, credenziale API key fornita una volta e conservata cifrata lato server.
- Chiarito che OAuth per il pannello web non equivale a OAuth per API inference. Non estrarre chiavi dai browser, non riutilizzare cookie consumer, non fare scraping o reverse engineering.
- Kilo AI Gateway riammesso come candidato anonimo: documenta accesso senza autenticazione ai modelli :free, limite 200 richieste/ora/IP.
- AI Horde candidato anonimo per testo/immagini con priorità e capacità variabili.
- OpenRouter, Google Gemini API, Groq, Cloudflare Workers AI, Cohere e SambaNova riammessi alla valutazione in quanto esistono quote gratuite documentate, ma le API richiedono credenziali tecniche; non è stato dimostrato un OAuth delegato adatto per ciascuno.
- Pollinations resta sperimentale; Duck.ai/UsingOpen non integrabili come API native finché non esiste API pubblica ufficiale. Cerebras escluso per trial con carta; Hugging Face escluso dalla quota Free ricorrente attuale; GitHub Models ritirato; Alibaba starter quota non dimostrata ricorrente.
- Creato `docs/MICROFASE_42_PROVIDER_CATALOG_AND_ACCOUNT_LINKING.md` con catalogo, criteri di ammissione, architettura OAuth/PKCE, vault cifrato, isolamento multi-tenant, revoca e hard-stop gratuito.
- Nessun OAuth implementato, nessun provider attivato, nessuna credenziale raccolta, nessun account/servizio creato, nessuna inferenza live, nessun APK.
- Stato: documentazione/policy completata; prossimo passo è audit delle modalità ufficiali di autenticazione e test anonimi Kilo/AI Horde. Il gate resta la prima risposta AI reale nella chat.
- Commit catalogo: `c8defc612fffac6c9350eb1e4e4ba8c45df5e67f`.


## Microfase 43 — audit autenticazione provider — 2 dicembre 2026
- Verificata documentazione ufficiale Kilo: endpoint anonimi consentiti per modelli `:free`, limite 200 richieste/ora/IP, catalogo modelli accessibile senza autenticazione. Prima scelta per test anonimo.
- Verificato flusso OAuth/PKCE ufficiale OpenRouter per generare una API key controllata dall'utente dopo consenso. Modelli `:free`: 20 RPM e 50 richieste/giorno; l'aumento richiede acquisto crediti, vietato. Candidato per collegamento una tantum solo con hard-stop sui modelli gratuiti.
- Corretto Pollinations: API correnti richiedono secret key; App Key + PKCE produce una chiave scoped per BYOP, ma l'utente può pagare il proprio utilizzo. Non è automaticamente gratuito e resta escluso dal pool finché non è provata quota $0 senza carta/ricarica.
- AI Horde: API asincrona per chat/testo/immagini senza account con chiave pubblica anonima; priorità bassa e worker volontari. I termini prevedono condivisione con LAION di prompt/metadati delle richieste text-to-image anonime: vietare contenuti sensibili.
- Groq quickstart richiede API key; OAuth delegato non verificato. Candidato secondario solo dopo verifica.
- Creato `docs/MICROFASE_43_AUTH_AUDIT_KILO_OPENROUTER_HORDE.md`.
- Nessuna inferenza live, nessun provider attivato, nessun account/chiave creati, nessun deploy o APK. Prossimo gate: testare Kilo anonimo con singola richiesta gratuita, poi test PKCE OpenRouter.
- Commit documento: `293378158a835820e68dff43eb43cbff15f2e697`.


## Microfase 44 — probe anonima Kilo e test di sicurezza — 2 dicembre 2026
- Aggiunto `scripts/probe_kilo_anonymous.py`: catalogo pubblico, selezione deterministica di un solo modello `:free` con prezzi input/output esplicitamente zero e una sola richiesta anonima senza Authorization.
- Hardening: rifiuta prezzi mancanti/ambigui e valori booleani, redirect, payload oltre i limiti e risposte vuote; nessun retry, fallback, credenziale o log del prompt.
- Aggiunti test offline `tests/test_probe_kilo_anonymous.py`: selezione modello, prezzi ambigui, header assente, singola POST e stop senza POST quando non c'è un modello gratuito dimostrabile.
- Il workflow manuale esegue prima i test offline e poi la singola probe live.
- Verificata la documentazione Kilo aggiornata: catalogo `GET /models` pubblico e prezzi inclusi; modelli `:free` disponibili anche anonimamente; limite 200 richieste/ora/IP. Kilo segnala che alcuni modelli gratuiti possono registrare prompt/output e usarli per migliorare i servizi: non inviare dati personali o riservati.
- Fonti ufficiali: https://kilo.ai/docs/gateway/models-and-providers ; https://kilo.ai/docs/gateway/authentication ; https://kilo.ai/docs/gateway/api-reference ; https://kilo.ai/docs/gateway/usage-and-billing .
- **Stato:** implementazione e test offline aggiunti; workflow non ancora dispatchato e inferenza live non confermata. Nessun provider attivo in produzione, nessun deploy e nessun APK.
- Commit script: `2d61d25fd556a139117b22cba001ec2930ba4bb0`; commit test: `11259d19dc86ee7e7b085ca3f22021cb0482b9f8`.


## Microfase 45 — adapter backend Kilo anonimo (prototipo isolato) — 2 dicembre 2026
- Creato `services/api/src/app/providers/kilo_anonymous.py`: client asincrono verso il solo endpoint HTTPS ufficiale Kilo.
- Ogni turno legge il catalogo pubblico e seleziona un solo modello `:free` con prezzi prompt/completion esplicitamente zero; esegue una sola richiesta chat senza Authorization, account o API key.
- Fail-closed: nessun modello gratuito dimostrabile, prezzi ambigui, errori HTTP o quota 429 comportano stop; nessun retry, secondo modello o fallback a pagamento.
- Aggiunti test offline mock in `services/api/tests/test_kilo_anonymous.py` per catalogo, prezzi, assenza credenziali, richieste e gestione errori.
- **Non attivato nel router di produzione** e non inserito in `PRODUCTION_PROVIDER_ORDER`: attendere probe live riuscita, audit privacy del modello selezionato e test streaming/quota prima dell'eventuale attivazione.
- Workflow Backend tests configurato per push su main; risultato CI del commit non ancora acquisito in questa sessione. Nessuna inferenza live, nessun deploy, nessun account/chiave e nessun APK.
- Rapporto: [MICROFASE_46_KILO_ANONYMOUS_SSE_STREAMING.md](MICROFASE_46_KILO_ANONYMOUS_SSE_STREAMING.md).
- Commit adapter: `32926e542f6cbf871858a05da344bd485276a686`; commit test: `6a984694edbd94fb48326d07ad1f8846e4c1fb7a`.


## Microfase 46 — streaming SSE Kilo e test di protocollo — 2 dicembre 2026
- Esteso il prototipo isolato `services/api/src/app/providers/kilo_anonymous.py` con `stream_chat()`: legge il catalogo gratuito, invia una sola richiesta SSE anonima e produce eventi `delta` progressivi seguiti da `done` solo dopo il terminatore `[DONE]` e almeno un token testuale.
- Riutilizza il parser SSE bounded già presente nel router per limitare la dimensione delle righe; nessun Authorization, retry, modello alternativo o fallback a pagamento.
- Aggiunti test mock per delta multipli, header assente, modalità streaming e stop su stream vuoto/incompleto. Corrette le fixture SSE con terminatori newline reali.
- **Limite:** test aggiunti ma non eseguiti in questa sessione; la CI Backend tests si avvia al push su main ma il relativo esito non è stato letto. La probe anonima live della microfase 44 resta da eseguire.
- Kilo resta escluso dal router di produzione: streaming implementato nel prototipo, ma non ancora collegato al router né verificato contro un'inferenza live.
- Nessun deploy, nessun account/chiave e nessun APK. Gate invariato: risposta AI reale in SuperIA, poi secondo turno nella stessa chat.
- Commit adapter streaming: `6592aab830406e9eee6d1cbff6b98bc937bd1fba`; commit test streaming: `de70d4cbdfdd7b8027710bf8716c7a9e429d2f5c` (fixture newline corretta in commit successivo).
- Rapporto: [MICROFASE_45_KILO_BACKEND_ADAPTER_PROTOTYPE.md](MICROFASE_45_KILO_BACKEND_ADAPTER_PROTOTYPE.md).


## Microfase 47 — hardening test streaming Kilo — 2 dicembre 2026
- Estesi i test mock di `KiloAnonymousClient.stream_chat()` per HTTP 401/402/403/429/500: un solo GET catalogo e una sola POST, senza Authorization e senza retry.
- Aggiunto test che verifica lo stop prima della POST quando il catalogo non espone entrambi i prezzi esplicitamente pari a zero.
- I test usano `httpx.MockTransport`, quindi non dimostrano disponibilità live né risposta del modello.
- Test aggiunti ma non eseguiti in questa sessione; CI non verificata. Probe live della microfase 44 ancora da eseguire.
- Kilo resta fuori dal router di produzione; nessun deploy, nessun provider attivo e nessun APK.
- Commit test: `44a3d00fbcbab05ff54c1cb37db82e15c5bda43a`.
- Rapporto: [MICROFASE_47_KILO_STREAM_FAIL_CLOSED_TESTS.md](MICROFASE_47_KILO_STREAM_FAIL_CLOSED_TESTS.md).


## Microfase 48 — parser SSE condiviso — 2 dicembre 2026
- Estratto il decoder SSE bounded in `services/api/src/app/providers/sse.py` per renderlo indipendente dagli adapter.
- `free_router.py` e `kilo_anonymous.py` usano ora il modulo comune; eliminato l'import di Kilo da un helper privato del router, prevenendo accoppiamento e rischio di import circolare durante la futura integrazione.
- Aggiornato il test router per importare il parser condiviso; restano validi i test esistenti su frammentazione SSE e limite 64 KiB.
- Nessuna modifica alla allowlist: Kilo resta escluso dalla produzione. Nessuna chiamata live, nessun account/chiave, deploy o APK.
- I test non sono stati eseguiti in questa sessione; CI da verificare.
- Rapporto: [MICROFASE_48_SHARED_SSE_DECODER.md](MICROFASE_48_SHARED_SSE_DECODER.md).



## Microfase 49 — CI e probe Kilo controllata — 2 dicembre 2026
- Verificata la run backend precedente: `46907301150`, job `test` e step `Run backend tests` conclusi `success`.
- Eseguita una probe anonima Kilo in GitHub Actions (`46913162929`): i 5 test offline sono passati, ma l'unica richiesta di inferenza ha ricevuto HTTP 429. Probe complessiva FAIL; nessuna risposta AI reale.
- Nessun retry, nessun secondo modello, nessun cambio IP/account e nessun fallback a pagamento.
- Rimosso il trigger push temporaneo subito dopo il 429; workflow ripristinato a `workflow_dispatch` soltanto, evitando altre richieste automatiche.
- Kilo resta escluso dalla produzione. Nessun deploy o APK.
- Rapporto: [MICROFASE_49_CI_AND_KILO_PROBE.md](MICROFASE_49_CI_AND_KILO_PROBE.md).

## Microfase 50 — probe chat anonima AI Horde — 2 dicembre 2026
- Audit ufficiale AI Horde API 2.6: endpoint chat asincrono, header `apikey` opzionale nello schema, catalogo modelli chat attivi e status polling.
- Creato script one-shot `scripts/probe_ai_horde_anonymous.py`: una sola inferenza sintetica senza chiave; massimo 1 kudos interno, fail-fast, polling limitato e cancellazione best-effort al timeout.
- Aggiunti 5 test offline e workflow GitHub Actions manuale con trigger push limitato allo script per una prima prova controllata.
- Probe live non eseguita: nessuna inferenza AI Horde inviata. AI Horde non è approvato né incluso nel router di produzione; Kilo resta escluso dopo HTTP 429.
- Privacy: i job sono eseguiti da worker volontari che possono potenzialmente vedere i prompt; nessun dato riservato nella probe.
- Rapporto: [MICROFASE_50_AI_HORDE_ANONYMOUS_PROBE.md](MICROFASE_50_AI_HORDE_ANONYMOUS_PROBE.md).


## Microfase 51 — vault cifrato per credenziali provider — 2 dicembre 2026
- Verificata la struttura backend esistente: autenticazione dispositivo con ID separati, database SQLite/PostgreSQL e dipendenza PyCryptodome già presente. Non esisteva ancora un archivio cifrato per credenziali provider per singolo dispositivo.
- Aggiunto `services/api/src/app/provider_credentials.py`: vault AES-256-GCM con chiave master `SUPERIA_PROVIDER_VAULT_KEY` (32 byte/64 caratteri esadecimali), AAD vincolata a device ID e provider, chiave OpenRouter cifrata nel database, isolamento per dispositivo, sostituzione e cancellazione per disconnessione.
- Il vault si blocca se la chiave master manca o è malformata; non memorizza la chiave OpenRouter in chiaro e non registra segreti nei log. Per ora accetta esclusivamente il provider `openrouter` e credenziali con prefisso `sk-or-v1-`.
- Aggiunti test in `services/api/tests/test_provider_credentials.py` per cifratura a riposo, round-trip, isolamento tra dispositivi, upsert, cancellazione, chiave master errata/mancante, autenticazione AAD e PostgreSQL opzionale.
- Creato `docs/MICROFASE_51_ENCRYPTED_PROVIDER_CREDENTIAL_VAULT.md`.
- Commit vault: `45b5319232a5c2cb438155d25b59e14705268fc6`; test: `0b3e668a5f21b59e30d12968f56dfc8b7c9649e5`; rapporto: `c7f49b42f5bda05afea70831700ae6ded0c4e1c1`.
- I test non sono ancora dichiarati superati: i controlli GitHub del commit documentale non riportavano status. Il vault non è ancora collegato agli endpoint OAuth né al router chat; nessuna chiave/account è stata creata, nessuna inferenza live, nessun deploy e nessun APK.
- Nota economica: OpenRouter PKCE collega un account e restituisce una chiave utente, ma non rende gratuita l'inferenza. SuperIA dovrà restare limitata ai modelli `:free` e interrompere il servizio alla fine della quota, senza acquisti o fallback a pagamento.


## Microfase 52 — collegamento OpenRouter PKCE backend — 2 dicembre 2026
- Verificata la guida ufficiale OpenRouter: il flusso PKCE richiede code_challenge S256 e verifier; il callback riceve un code monouso e lo scambio avviene con POST `/api/v1/auth/keys` senza Authorization header, passando code, code_verifier e code_challenge_method. La chiave risultante può spendere i crediti dell'utente; il collegamento non equivale a inferenza gratuita.
- Aggiunto `services/api/src/app/provider_oauth.py`: verifier generato casualmente, challenge S256, state CSRF hashato, verifier cifrato AES-GCM e associato al device ID, scadenza 10 minuti, consumo atomico one-time, exchange HTTPS senza redirect e salvataggio della chiave nel vault cifrato per dispositivo.
- Aggiunte route backend: POST `/api/v1/providers/openrouter/connect` autenticata; GET `/api/v1/providers/openrouter/callback` per code/state e redirect al deep link `superia://oauth/openrouter?status=connected`; GET status e DELETE connect autenticati.
- Il callback HTTPS deve essere configurato in `SUPERIA_OPENROUTER_CALLBACK_URL` e deve corrispondere esattamente all'URL registrato nel flusso. Il filtro Android per il deep link non è ancora stato aggiunto; la UI Android non avvia ancora il collegamento.
- Aggiunti test unitari PKCE e test API per start, callback, status, disconnect e autenticazione. File: `services/api/src/app/provider_oauth.py`, `services/api/tests/test_provider_oauth.py`, aggiornamenti a `services/api/src/app/main.py` e `services/api/tests/test_api.py`.
- Commit servizio: `b95bf3854e52ae95cea0abc926478dbe93463f4e`; test servizio: `093200ac99d3910a0d421d294cba15e00e248aa6`; route API: `500174194673b27b1effce9e994d9a85e6af0932`; correzione disconnect: `f1675727357b96fc4a404c81c589b867b53a77f1`; test route: `20a2d62ed5a1d5c65ad58f919af1ef35590306a0`; rapporto aggiornato nel commit dedicato.
- I controlli GitHub combined status dei commit verificati hanno restituito `statuses: []`; non dichiarare CI/test superati. Nessun account OpenRouter, chiave, credito o metodo di pagamento creato; nessuna richiesta live, deploy, chat reale o APK.
- Vincolo: OpenRouter free variants `:free` hanno limiti dichiarati 20 richieste/minuto e 50/giorno senza acquisti. L'aumento a 1.000/giorno richiede acquisto di crediti ed è vietato. L'integrazione con il router dovrà rifiutare ogni modello non terminante esattamente in `:free` e bloccare su quota esaurita.
- Fonti ufficiali: https://openrouter.ai/docs/guides/overview/auth/oauth ; https://openrouter.ai/collections/free-models/ .


## Microfase 53 — adapter OpenRouter per dispositivo (2 dicembre 2026)
- Aggiunto adapter server-side per credenziale OpenRouter legata al device autenticato; la chiave viene letta dal vault cifrato e non raggiunge Android.
- Il catalogo viene ricontrollato a ogni richiesta; ammessi soltanto ID concreti con suffisso `:free` e prezzi prompt/completion esplicitamente pari a zero. Alias dinamico e modelli a pagamento esclusi.
- Collegato l'adapter al flusso `/api/v1/chat/stream` quando il dispositivo ha una credenziale OpenRouter collegata.
- Hard-stop su 401/402/403/429 e rete; nessun retry e nessun fallback a pagamento.
- Test automatici aggiunti, ma non ancora eseguiti né verificati da CI. La ricerca di run sul commit di test non ha restituito workflow.
- Nessun OAuth reale, nessuna chiamata AI live, backend non pubblicato, Android deep-link/UI non ancora completati. Nessuna APK creata.
- Report: `docs/MICROFASE_53_OPENROUTER_DEVICE_CHAT_ADAPTER.md`.


## Microfase 54 — collegamento OpenRouter da Android (2 dicembre 2026)
- Android: aggiunte API HTTPS autenticate per avvio OAuth PKCE, lettura stato e disconnessione; apertura del solo URL ufficiale OpenRouter restituito dal backend.
- Aggiunto pannello nel menu SuperIA per collegare/aggiornare/scollegare il provider.
- Registrato il deep link `superia://oauth/openrouter`; MainActivity riceve il ritorno browser e verifica lo stato lato server.
- Aggiunti test Android per precondizioni HTTPS e credenziali dispositivo; corretto controllo JSON null-safe.
- Android CI run `46917746148`: job completato con successo, inclusi test unitari e compilazione Kotlin degli Android test.
- Corrette tre cause dei test backend: aggiunto `pytest-asyncio` e impostata una chiave vault deterministica isolata nel test PostgreSQL.
- Backend CI run `46917932099`: completata con successo dopo le correzioni.
- Runtime Worker CI run `46917923693`: completata con successo, inclusi test runtime, guardie free-only e dry-run del bundle senza deploy.
- Le run precedenti fallite erano anteriori alle correzioni; i successivi controlli sono verdi.
- Backend non pubblicato, callback HTTPS reale non configurata, nessun OAuth/inferenza reale. Nessuna APK creata.
- Report: `docs/MICROFASE_54_ANDROID_OPENROUTER_OAUTH_LINK.md`.


## Microfase 55 — inizializzazione stato OpenRouter (2 dicembre 2026)
- Risolto il caso in cui il pannello chiedeva lo stato prima del primo collegamento e la tabella vault non esisteva ancora.
- Gli endpoint di stato/disconnessione inizializzano il vault prima di leggere o cancellare; nessuna chiave viene creata e nessun account è richiesto.
- Aggiunto test per stato iniziale non collegato.
- Commit backend `a03d084`, test `437773e`.
- Backend run `46918416626` e Worker runtime run `46918416527` in corso all'ultimo controllo.
- Report: `docs/MICROFASE_55_OPENROUTER_STATUS_INITIALIZATION.md`.


## Microfase 56 — verifica CI e stato della chat online (3 dicembre 2026)
- Sul commit `a24e1bae982f677bcbc8b977e527c215037401ea` i tre workflow sono risultati superati: Backend `47127234700`, SuperIA Android `47127234656`, Android fast checks `47127234778`.
- Corretto il test Android aggiungendo l'import mancante di `assertFalse`.
- Il gate di inferenza end-to-end sul dispositivo resta aperto; nessun APK creato.
- Report: `docs/MICROFASE_56_CI_AND_CHAT_READINESS_2026-12-03.md`.

## Microfase 57 — cancellazione corretta dello streaming anonimo (3 dicembre 2026)
- Il client AI Horde converte le eccezioni di chiusura connessione in cancellazione coroutine solo se la coroutine è effettivamente annullata, sia durante il catalogo modelli sia durante lo stream SSE.
- Commit: `7479fd6d877c6e60dafebab867c40f264041ff4d`.
- SuperIA Android tests `47189280889`, Android fast checks `47189281433`, Backend tests `47189280976`: tutti **success**.
- La costruzione della cronologia multi-turno e del payload è coperta da test unitari; la risposta AI reale su due turni resta da verificare sul telefono.
- Nessun APK creato; nessun account o metodo di pagamento aggiunto.
- Report: `docs/MICROFASE_57_ANONYMOUS_STREAM_CANCELLATION_2026-12-03.md`.

## Microfase 58 — audit recupero conversazione e retry (3 dicembre 2026)
- Audit statico di `AssistantChatPanel.kt`, `ChatHistoryStore.kt` e test: verificati UUID stabile, payload completo congelato e cifrato prima della rete, retry con payload invariato, merge corretto dei delta e flush su completamento/errore/cancellazione.
- La persistenza usa AES-GCM/Android Keystore e AtomicFile; validazione e test coprono payload pendente, ID, retry e risposta parziale. Il test strumentato copre il ripristino dopo riavvio del processo.
- Nessuna modifica applicativa necessaria in questa microfase; audit statico superato.
- Android tests `47189280889`, Android fast checks `47189281433` e Backend tests `47189280976` sul commit applicativo `7479fd6d877c6e60dafebab867c40f264041ff4d`: tutti **success**. Backend tests sul successivo commit documentale: `47189622381` **success**.
- Resta aperto il gate di inferenza reale sul telefono: due messaggi consecutivi nella stessa chat e verifica che il secondo ricordi il primo. I test di persistenza non dimostrano l'inferenza live.
- Nessun APK creato; nessun provider aggiunto, account o pagamento richiesto.
- Report: `docs/MICROFASE_58_CHAT_RECOVERY_RETRY_AUDIT_2026-12-03.md`.

## Microfase 59 — test integrato del trasporto anonimo AI Horde (3 dicembre 2026)
- Estratto `streamAnonymousHordeInternal` con factory di connessione iniettabile; il percorso pubblico conserva il trasporto HTTPS reale e le stesse impostazioni.
- Aggiunto test simulato dell'intero flusso: catalogo modelli, scelta del modello gratuito con worker, POST OpenAI-compatible, header anonimi, payload multi-turno con ruoli, opzioni Horde e parsing SSE fino a `[DONE]`.
- Il test non contatta il provider e non consuma richieste reali. Commit trasporto `8a5a85f5981a4d159eb5e47f634e121ba9dc7cbb`; commit test `a93b305621ae43a9d808a6dc7a5314871163b295`.
- CI: Android fast checks `47191402840` **success** (Android unit tests completato); Backend tests `47191402947` **success**. Il workflow separato `SuperIA Android tests` `47191402689` resta `pending` senza job avviati.
- Resta aperto il test live su telefono: due messaggi consecutivi e verifica che la seconda risposta ricordi il primo turno.
- Nessun APK creato; nessun account o metodo di pagamento aggiunto.
- Report: `docs/MICROFASE_59_ANONYMOUS_HORDE_TRANSPORT_TEST_2026-12-03.md`.

## Microfase 60 — messaggi di recupero chat comprensibili (3 dicembre 2026)
- Il client converte timeout, limiti anonimi, assenza di worker/modelli, interruzioni SSE e problemi di rete in messaggi brevi e utili; non mostra dettagli grezzi del provider.
- L'interfaccia mostra lo stesso messaggio sia durante il primo invio sia quando si usa «Continua». Messaggi e testo parziale restano conservati.
- Aggiunti test delle categorie e di non esposizione di token/dettagli interni.
- Commit: classificatore `06cc1b47efa7ef66290d858e3fb649c7e1bdae97`, UI `d920ad64cb711c688860ba54adef8293c2746b83`, test `47c1a6dae7d8f741b21fc1baad31226aa53c435f`, fix Compose `ebf877442f8220537a74f0f1f707ae8991e5ca22`.
- CI sul commit finale: Backend `47192230246`, Android fast checks `47192230185`, SuperIA Android tests `47192230168`: tutti **success**.
- Nessun APK creato. Resta aperto il test reale sul telefono di due turni consecutivi con memoria del primo turno.
- Report: `docs/MICROFASE_60_FRIENDLY_CHAT_RECOVERY_2026-12-03.md`.

## Microfase 61 — recupero retry multi-turno (3 dicembre 2026)
- Esteso il test strumentato del ripristino per conservare payload multi-turno completo (system, user, assistant, user) dopo la ricreazione dello store.
- Aggiunti test per il riuso dell'UUID stabile e per la sostituzione del testo parziale al primo delta del nuovo stream, con append dei delta successivi.
- Audit backend: `test_interrupted_stream_can_retry_same_request_id_and_then_replay` verifica retry recuperabile e replay completato senza seconda chiamata provider sul percorso autenticato.
- Nota: il percorso anonimo AI Horde non dispone della stessa idempotenza backend; il retry può creare una nuova generazione, ma non concatena il testo parziale precedente nella risposta mostrata.
- Commit test: `cbb91a9dcb0cd6739cb0bab1da4b0e1d2f6d792f`.
- CI finale: Backend `47192952481`, Android fast checks `47192952487` e SuperIA Android tests `47192952332`: tutti **success**.
- Nessun APK creato. Resta aperto il test live su telefono di due turni consecutivi con memoria del primo turno.
- Report: `docs/MICROFASE_61_MULTI_TURN_RETRY_RECOVERY_2026-12-03.md`.
## Aggiornamento — Microfase 64, contesto lungo e limite del prompt formattato (4 dicembre 2026)

- Individuata la causa dei test falliti: le etichette dei ruoli e i separatori aggiunti nella serializzazione non erano conteggiati nel budget dei contenuti.
- Commit correttivo `5d762c507d4577267c512fddbe67a1c4481355cb`: il testo finale viene misurato dopo la formattazione; quando supera il limite vengono rimosse prima le voci più vecchie, senza troncare la richiesta utente più recente.
- Tutti i workflow sul commit correttivo sono **success**: Android fast checks `47283625975`, Backend tests `47283626129`, SuperIA Android tests `47283625889`.
- Report: [MICROFASE_64_LONG_CONTEXT_FORMATTED_PROMPT_2026-12-04.md](MICROFASE_64_LONG_CONTEXT_FORMATTED_PROMPT_2026-12-04.md).
- Microfase 64 chiusa per correzione e CI. Resta distinto e aperto il collaudo live su Realme C75: due messaggi consecutivi nella stessa chat e verifica che la seconda risposta ricordi il primo turno.
- Nessun APK creato; nessun provider aggiunto o attivato; UI approvata invariata.

# Registro operativo delle fasi — SuperIA

Aggiornato: 3 dicembre 2026

## Aggiornamento — Microfase 63, priorità dei turni recenti sotto pressione del contesto (3 dicembre 2026)

- Audit di `ChatPromptBuilder.buildMessages`: ruoli user/assistant distinti, nuova richiesta mantenuta in coda, budget cronologia assegnato dai turni più recenti e ordine cronologico preservato.
- Aggiunto `buildMessagesPrioritizesNewestCompleteTurnsWhenContextBudgetIsTight`, che verifica la conservazione dei turni user/assistant recenti quando il nuovo prompt occupa gran parte del budget.
- Commit test: `2a5488b809c4fb22edac323ddeb7cb1823c0c5ef`.
- Workflow del commit test: Android fast checks `47194790968`, Backend tests `47194790977`, SuperIA Android tests `47194791062`; al momento dell'aggiornamento risultano in coda.
- Microfase 62 confermata completa: Android fast checks `47194307434`, Backend tests `47194307428`, SuperIA Android tests `47194307392`: tutti success.
- Nessuna modifica UI, nessun provider aggiunto, nessun APK generato.
- Resta aperto il test live su telefono di due messaggi consecutivi nella stessa chat, con verifica che il secondo turno ricordi il primo.
- Report: [MICROFASE_63_RECENT_TURNS_CONTEXT_PRIORITY_2026-12-03.md](MICROFASE_63_RECENT_TURNS_CONTEXT_PRIORITY_2026-12-03.md).

## Aggiornamento — Microfase 62, confine di completamento SSE AI Horde (3 dicembre 2026)

- Aggiunto il test Android `anonymousHordeSseStopsAtDoneAndIgnoresTrailingProviderData`: dopo il marker SSE `[DONE]` il parser deve terminare e ignorare eventuali eventi successivi.
- Commit test: `fbe43921034c43e009636129c54e162566fcb9b8`.
- Il parser già interrompeva correttamente il ciclo su `[DONE]`; la microfase aggiunge una regressione automatizzata per proteggere questo comportamento.
- Il workflow Android fast checks associato al commit è in esecuzione; non dichiarare superato finché GitHub Actions non restituisce `success`.
- Nessuna modifica UI, nessun provider aggiunto, nessun APK generato.
- Resta aperto il test live su telefono di due messaggi consecutivi nella stessa chat, con verifica che il secondo turno ricordi il primo.
- Report: [MICROFASE_62_SSE_DONE_BOUNDARY_2026-12-03.md](MICROFASE_62_SSE_DONE_BOUNDARY_2026-12-03.md).
Ambito: esclusivamente il repository SuperIA. Questo registro separa codice presente, test CI, collaudo reale e rilascio.


## Aggiornamento — 3 dicembre 2026: CI senza APK e audit provider

- Commit workflow Android: `80f0e59414204e7fa96eb78dc764126d550820d2`.
- Run Android tests `47122003186`: **success**. Superati `testDebugUnitTest` e `compileDebugAndroidTestKotlin`; nessun task assemble, nessun APK e nessun artifact.
- Run Backend tests `47122003220`: **success**. La suite backend è terminata senza errori.
- La micro-fase 06 resta completata e la baseline CI Android è aggiornata; la micro-fase 07 resta completata con nuova conferma CI. Questi esiti non sono test con provider di produzione né collaudo sul telefono.
- Audit documentale provider aggiornato consultando le pagine ufficiali disponibili: Cloudflare Workers AI dichiara una quota gratuita di 10.000 Neurons al giorno e che, superata la quota, le operazioni falliscono; alcuni modelli richiedono comunque un piano o crediti pagati e vanno esclusi. La configurazione SuperIA resta limitata al modello esplicitamente allowlistato e con hard-stop.
- Google Gemini API Free dichiara che i contenuti possono essere usati per migliorare i prodotti; questo è compatibile con la preferenza espressa dall'utente, ma non autorizza mai un upgrade o billing automatico.
- Cohere dichiara che le chiavi Trial gratuite non sono consentite per uso production/commerciale: non considerarle provider di produzione per SuperIA.
- I confronti indipendenti individuano altre API con quote gratuite, ma non sono sufficienti da soli a dichiarare un provider approvato. Restano necessari verifica dei termini ufficiali, assenza di metodo di pagamento, hard-stop e test con credenziale reale.
- Stato invariato: nessun provider di produzione configurato, nessun backend pubblico pronto, micro-fase 36 bloccata. Nessun APK generato.

## Aggiornamento — 3 dicembre 2026: firma stabile e blocco APK ripristinato

- L'utente ha installato sul Realme C75 la build di riferimento del run GitHub Actions `47058263341`, dopo aver disinstallato la precedente build firmata con una chiave diversa.
- Il log del run conferma che il keystore stabile è stato decodificato dal secret `SUPERIA_KEYSTORE_BASE64`; il workflow ha passato a Gradle le variabili dei segreti di firma. Nessun valore segreto è stato esposto.
- Artifact storico di riferimento: `SuperIA-debug-apk`, ID `15695694118`. Questa build serve soltanto come baseline installata per il futuro controllo di aggiornamento; non certifica ancora in modo indipendente il fingerprint del certificato.
- Corretto il workflow Android: dal commit `80f0e59414204e7fa96eb78dc764126d550820d2` esegue soltanto `testDebugUnitTest` e `compileDebugAndroidTestKotlin`. Sono stati rimossi assemblaggio APK, firma temporanea, preparazione keystore nel job CI e caricamento artifact.
- Nessun nuovo APK deve essere generato finché tutti i gate della chat online non sono superati. Il keystore stabile, alias, password e `applicationId` devono restare invariati per la futura build definitiva.
- Criterio del prossimo rilascio: verificare che la build definitiva abbia `versionCode` maggiore e lo stesso certificato della baseline, quindi installarla sopra l'app esistente senza disinstallarla. La compatibilità della firma non è ancora stata verificata confrontando i fingerprint.

## Verifica emulatore Android — 26 novembre 2026
- Run `45796356330` sul commit `2dea1b02`: test unitari Android superati e APK debug temporanei compilati; test strumentali non avviati.
- Diagnosi dai log: il workflow forzava TCG/software emulation tramite `ANDROID_I_WANT_MY_TCG=yes`; l'emulatore ha impiegato circa 479 secondi per il boot e il servizio `settings` ha restituito `Broken pipe`, causando exit code 224 prima dell'esecuzione dello script di test.
- Correzione workflow: rimosso il forcing TCG e impostata accelerazione automatica (`-accel auto`) con opzioni headless/no-snapshot/SwiftShader. La correzione deve essere convalidata da una nuova esecuzione CI; non equivale a test strumentali superati.

## Seconda diagnosi emulatore Android — 26 novembre 2026
- Run `45800116557` sul commit `dd6fa40b`: test unitari Android superati, backend superato, build APK debug temporanea superata; test strumentali non avviati.
- Log: l'action `reactivecircus/android-emulator-runner` disabilita l'accelerazione hardware e aggiunge `-accel off`; l'emulatore termina con `Software CPU emulation (-accel off) is not supported` perché il runner non espone accelerazione hardware.
- Correzione successiva: abilita esplicitamente TCG tramite `ANDROID_I_WANT_MY_TCG=yes` e aumenta il boot timeout a 1200 secondi. Il precedente tentativo TCG ha raggiunto `sys.boot_completed=1` dopo circa 479 secondi ma ha poi avuto `Broken pipe` sul servizio Settings; questa soluzione resta sperimentale e deve essere verificata.

## Regole inderogabili
- SuperIA deve restare gratuita: niente pagamenti, carte, ricariche, acquisti, overage fatturabili o fallback a pagamento.
- I crediti gratuiti dei provider sono ammessi anche se espressi in valuta o token; quando terminano si passa a un provider gratuito approvato oppure si interrompe il servizio senza addebiti.
- Non creare account multipli né ruotare chiavi per aggirare i termini dei fornitori.
- Le chiavi dei provider restano esclusivamente sul backend.
- Inferenza AI esclusivamente online. Gemma/LiteRT-LM e il runtime locale sono stati rimossi dal progetto Android.
- Cronologia e memoria di progetto restano cifrate localmente; al backend si invia soltanto il contesto necessario.
- SuperIA resta indipendente da Editore Foto e Video IA e Imperium_Italia.
- Nota storica: il 24 novembre 2026 era stata autorizzata un'eccezione limitata per APK debug temporanei in CI; tale eccezione è stata revocata il 30 novembre e non è più valida.

## Stato generale verificato
- Repository: https://github.com/damianoavvocato-star/SuperIA, branch predefinito main.
- Android: client HTTPS, chat, pairing individuale, token cifrato tramite Android Keystore, cronologia cifrata, memoria di progetto, ricostruzione del contesto e funzioni documentali presenti nel codice.
- Backend: prototipo FastAPI, autenticazione per dispositivo, pairing, revoca, endpoint chat e stato provider; non è pubblicato in produzione.
- Provider: router free-only presente, provider disabilitati per default; nessun provider di produzione è stato attivato o verificato su account reale.
- Hosting e database: nessun servizio di produzione creato o collegato; i candidati gratuiti restano da verificare prima della registrazione.
- CI Android: workflow ordinario limitato ai test JVM rapidi; la suite strumentale su emulatore è disattivata; non avviare build APK né test che li impacchettano prima del completamento della chat online.
- Non dichiarare un esito CI successivo a tale modifica senza una run verificata. Nessun APK va prodotto durante il completamento della chat online.

## Stato delle 16 fasi

| Fase | Ambito | Stato attuale | Lavoro residuo / criterio di chiusura |
|---|---|---|---|
| 0 | Inventario e progettazione | Documentazione presente, audit incompleto | Verificare individualmente le 182 IA: termini, licenze, prezzi, disponibilità, API e alternative; il catalogo non equivale a integrazione. |
| 1 | Fondamenta Android e connessioni | Parziale | Completare configurazione, pairing/connessione reali, gestione dispositivi e test su hardware. Il pairing backend richiede rate limiting IP effettivo sul gateway/WAF. |
| 2 | Motore AI e chat | Parziale, online-only | Completare e collaudare conversazione multi-turno, streaming, errori, retry, failover, quota esaurita, continuità del contesto e ripresa dopo riavvio. |
| 3 | Documenti e conoscenza | Primo incremento presente | Test pratici PDF/DOCX/TXT/CSV, OCR, archivio cifrato, recupero, citazioni e limiti; migliorare retrieval dove necessario. |
| 4 | Ricerca, navigazione e traduzione | Ricerca web/scientifica parzialmente integrata in backend e Android | Verificare su backend pubblicato; completare traduzione e inserimento controllato delle fonti nel contesto chat, con citazioni e attribution. Tavily/Jina restano disabilitati finché non approvati. |
| 5 | Immagini e grafica | Non implementata | Pipeline generazione/modifica, OCR immagini e verifica licenze/costi. |
| 6 | Video | Non implementata | Import, montaggio, sottotitoli, trascrizione, traduzione e rendering. |
| 7 | Audio, voce e musica | Non implementata | STT/TTS, pulizia, doppiaggio e gestione dei diritti/consensi. |
| 8 | Programmazione e GitHub | Non integrata come funzione prodotto | Agente coding controllato, diff, branch, commit, issue/PR e test con approvazioni. |
| 9 | Produttività e dati | Non implementata | Documenti, fogli, presentazioni, CSV, formule, grafici e database. |
| 10 | Agenti e automazioni | Non implementata | Workflow multi-step, pianificazione, ripresa, audit e conferme per azioni sensibili. |
| 11 | Aree professionali | Non implementata | Moduli specialistici con fonti, limiti e verifiche specifiche. |
| 12 | Ecosistema modelli/componenti | Registry documentale | Gestione operativa di componenti, versioni, dipendenze, licenze e compatibilità. |
| 13 | App unica e interfacce | UI Android di base | Completare interfaccia unificata, conversazione persistente, progetti, accessibilità e gestione dispositivi. |
| 14 | Privacy e sicurezza | Protezioni parziali | Threat model, calibrazione rate limit chat, protezione edge/IP per pairing, retention, export/cancellazione, isolamento, minimizzazione log e test di sicurezza. |
| 15 | Collaudo e distribuzione | Non chiusa; APK bloccato | Test unitari/integrati, prove su telefoni reali, sicurezza, prestazioni e verifica online end-to-end. Solo dopo autorizzare l'unica build APK definitiva. |

## Chat online: checklist obbligatoria prima dell'APK
1. Backend HTTPS pubblicato su hosting gratuito verificato, senza carta, pagamenti o overage.
2. Database persistente configurato e verificato; niente stato di produzione su filesystem temporanei come /tmp.
3. Rate limiting IP reale sul gateway/WAF prima di abilitare il pairing pubblico.
4. Pairing individuale, token cifrato sul dispositivo, hash lato server, scadenza e revoca testati.
5. Almeno un provider AI gratuito verificato su account reale; chiavi solo server-side.
6. Rotazione tra provider gratuiti con cooldown, hard-stop e nessun fallback a pagamento.
7. Streaming della risposta, timeout, errori HTTP, retry e ripresa delle richieste interrotte verificati.
8. Conversazione multi-turno con cronologia, memoria e documenti; contesto pertinente senza inviare tutta la cronologia.
9. Quota esaurita, provider indisponibile, rete assente, riavvio backend e database testati.
10. Privacy: minimizzazione dati/log, retention, revoca dispositivo, export/cancellazione e segreti verificati.
11. Test end-to-end completati su backend e dispositivi Android reali.
12. Documentazione aggiornata e tutti i gate superati.

Finché anche un solo punto obbligatorio resta aperto, non generare né distribuire l'APK definitivo. Non sono consentiti APK debug, release o distribuzione prima del completamento della chat online.

## Sicurezza del backend
- SUPERIA_PAIRING_EDGE_RATE_LIMIT_CONFIRMED=true è soltanto un gate di configurazione: non implementa il rate limiting. Non abilitarlo in produzione finché la protezione effettiva non è configurata e provata sul gateway/WAF.
- /health verifica la disponibilità del processo, non quella dei provider o la piena operatività.
- Il backend non deve esporre chiavi, token o dettagli sensibili di configurazione.
- PostgreSQL persistente è necessario per lo stato condiviso di produzione; SQLite su /tmp è ammesso soltanto per test/sviluppo.
- Non attivare provider o servizi hosting finché gratuità, assenza di carta, assenza di billing automatico e hard-stop non sono verificati.

## Criteri di aggiornamento
- Registrare commit, run CI, test report e dispositivo per ogni verifica.
- Distinguere sempre codice presente, test CI superato, test reale superato e funzione pronta.
- Non attribuire percentuali globali arbitrarie alle fasi.
- Non dichiarare un servizio online operativo finché non è pubblicato e testato.
- Non generare APK release né distribuire build. Non sono consentiti APK debug, release o distribuzione prima del completamento della chat online.

## Aggiornamento 21 novembre 2026 — streaming chat
- Backend: endpoint SSE autenticato `/api/v1/chat/stream` aggiunto.
- Router: parsing dei delta OpenAI-compatible; failover limitato alla fase precedente al primo token; niente cambio silenzioso dopo output parziale.
- Android: client SSE e aggiornamento progressivo della risposta nella chat unica; salvataggio del testo parziale in caso di errore.
- Test: aggiunti test backend e Android. Esito CI ancora non verificato; test end-to-end con provider reale, cancellazione di rete e ripresa completa restano aperti.
- Questa funzione è quindi **implementata a livello iniziale, non ancora validata**. Non sblocca la generazione dell'APK.

- Ulteriore protezione Android: la cancellazione della coroutine chiude la connessione HTTP sottostante; aggiunto test backend che impedisce il failover dopo l'emissione di un frammento.

- Il comando di ripresa conserva nella cronologia il testo parziale già mostrato, ma lo esclude dal contesto della nuova generazione per evitare che venga ripetuto come risposta completa.


- Persistenza durante lo streaming: Android salva snapshot cifrati della conversazione a intervalli limitati (circa 900 ms), con scritture serializzate e controllo versione per impedire che uno snapshot più vecchio sovrascriva uno più recente. Al termine viene forzato un salvataggio completo; in caso di errore/cancellazione resta attivo il salvataggio di recupero già esistente.
- Limite noto: il server non dispone ancora di un registro persistente di idempotenza per richiesta. Un retry dopo perdita della connessione può quindi avviare una nuova generazione, non riprendere quella precedente. Non dichiarare garantita l'esecuzione exactly-once finché request ID, stato e risposta non sono registrati atomicamente nel database persistente condiviso.


## Aggiornamento — identificativi e deduplicazione richieste chat
- Ogni nuovo messaggio Android riceve un UUID stabile, conservato insieme al messaggio nell'archivio cifrato. Il retry riutilizza lo stesso UUID; se recupera una vecchia richiesta senza ID, assegna e salva l'ID prima di inviare.
- Il backend associa ogni richiesta all'ID dispositivo autenticato e salva hash del payload, stato e risposta completata nel database condiviso configurato. La stessa coppia dispositivo/ID con payload differente viene rifiutata (HTTP 409); una richiesta già in elaborazione viene rifiutata (HTTP 409); una richiesta completata viene riprodotta dal registro senza invocare nuovamente il provider.
- Gli errori prima del completamento rendono la richiesta riprovabile; i record in elaborazione hanno una lease di 2 minuti e il recupero della lease usa un aggiornamento condizionale atomico.
- Test backend aggiunti per replay senza seconda chiamata al provider, conflitto di payload e isolamento tra dispositivi. Esito CI non ancora verificato.
- Limite distribuito: questa protezione evita la duplicazione dopo che la risposta completata è stata registrata e blocca i duplicati durante l'elaborazione. Non può garantire exactly-once nel caso estremo in cui il provider abbia già generato la risposta ma il processo server si interrompa prima di registrarla nel database. La ripresa dello stream non riparte dal token interrotto: ritenta la richiesta con lo stesso ID.
- Il registro usa lo stesso database configurato per l'autenticazione. Per produzione deve essere PostgreSQL persistente e condiviso tra tutte le istanze; SQLite locale resta soltanto per sviluppo/test.

- Privacy del registro richieste: le risposte salvate per il replay sono cifrate lato applicazione con AES-256-GCM. Il backend richiede il segreto stabile `SUPERIA_CHAT_IDEMPOTENCY_KEY`; deve essere generato casualmente, custodito solo nel secret manager del backend e condiviso tra le istanze. Non inserirlo nell'app Android, nel repository o nei log. Se manca, l'endpoint con request ID fallisce chiuso con HTTP 503. La rotazione della chiave richiede una procedura di ricifratura dei record esistenti, altrimenti il replay dei record precedenti non sarà decifrabile.

- È stato aggiunto anche un test d'integrazione PostgreSQL che verifica claim, rifiuto del duplicato in elaborazione, completamento e replay della risposta decifrata; il workflow backend dispone già di un servizio PostgreSQL effimero. Il risultato della nuova run CI non è ancora verificabile da qui.


### Aggiornamento — fencing delle richieste chat
- Ogni claim nuovo, recupero di lease scaduta o retry di richiesta fallita assegna un token di proprietà distinto.
- Le operazioni di rinnovo, completamento e fallimento richiedono il token corrente; un worker precedente non può modificare lo stato dopo che un altro worker ha recuperato la richiesta.
- Migrazione compatibile del registro esistente: aggiunta della colonna lease_token sia per SQLite sia per PostgreSQL, senza cancellare risposte cifrate.
- Corretto il primo inserimento: se l'INSERT crea il record, claim_chat_request restituisce immediatamente claimed. Il duplicato simultaneo resta processing.
- Test aggiunti per proprietario precedente, token nuovo, completamento protetto e migrazione di un database SQLite preesistente.
- Stato: codice e test aggiunti al repository; esecuzione CI e verifica PostgreSQL reale ancora non confermate. Non dichiarare la funzione validata end-to-end.


### Verifica CI — 23 novembre 2026
- GitHub Actions Backend tests, run **577**, commit `036a2be916c7828be6c492d43b6b37fcc1dcacd3`: **success**.
- Esito: **60 test superati**, 1 warning, nessun test fallito.
- La run comprende il test PostgreSQL del registro richieste e i test backend di streaming, deduplicazione, recupero lease e fencing token.
- Il precedente run 576 aveva 59 test superati e un test router fallito per newline letterali errati nel fixture SSE; fixture corretto e run 577 superata.
- Questa è una verifica CI backend, non un collaudo end-to-end con provider reale o dispositivo Android. Il blocco APK resta attivo.

### Verifica Android — ripresa dopo chiusura/riapertura
- Aggiunti due test strumentali per l'archivio cifrato: il primo ricrea ChatHistoryStore e verifica che una richiesta pendente conservi lo stesso requestId; il secondo verifica la compatibilità con una vecchia richiesta pendente senza requestId e la sua successiva migrazione.
- Commit test: `978c82fe5b4f9f252abc462bd2925e4f5a7d162e`.
- Stato: test aggiunti, **non eseguiti**. Il workflow corrente esegue test unitari Android e non avvia test strumentali sul dispositivo/emulatore. Serve un successivo collaudo Android dedicato, senza produrre o distribuire APK intermedi.
- La ripresa manuale resta necessaria dopo la riapertura; l'app non riparte automaticamente a generare per evitare invii inattesi e duplicazioni.
- Nessun APK generato.

### Miglioramento ripresa rete e diagnostica errori HTTP — 23 novembre 2026
- Il client Android valida localmente che il requestId dello streaming sia un UUID prima di aprire la connessione, evitando richieste che il backend rifiuterebbe.
- Aggiunta diagnostica specifica per HTTP 401 (riassociazione), 409 (richiesta già in elaborazione/conflitto), 429 (attendere il limite) e 5xx/503 (indisponibilità temporanea e provider gratuiti non pronti).
- L'interfaccia mantiene la richiesta pendente e il testo parziale in cronologia cifrata in caso di errore; il recupero continua a usare lo stesso requestId.
- Aggiunto test unitario per rifiutare un requestId malformato prima di aprire la rete.
- Commit codice: `d59a7f462766c71b2899e2e9da2af6378128fdda`; commit test: `8ca78906102ae74b4612d1d7e1cc5ea51a789ff1`.
- Stato: modifiche e test aggiunti; CI Android non verificata per questi commit. Non è stato eseguito un test end-to-end con rete intermittente e provider reale.
- Nessun APK generato o distribuito.


## Aggiornamento 23 novembre 2026 — heartbeat SSE
- Backend: lo stream chat invia commenti SSE `: keep-alive` ogni 15 secondi mentre il provider non produce nuovi eventi; i commenti non diventano delta e non modificano la risposta visualizzata.
- Durante l'attesa viene rinnovata anche la lease della richiesta idempotente, evitando che una generazione lenta venga recuperata da un secondo worker solo perché non ha ancora prodotto token.
- La lettura asincrona del provider resta pendente tra gli heartbeat; alla chiusura/cancellazione dello stream il task pendente viene cancellato e l'iteratore viene chiuso.
- Aggiunto test backend con provider simulato lento: verifica heartbeat, delta finale, evento done e singola invocazione del provider.
- Esito CI da verificare; il test non è dichiarato superato finché GitHub Actions non termina con successo.
- Nessun APK generato. Hosting, provider reale, PostgreSQL di produzione e collaudo su telefono restano non configurati/non verificati.

### Fase 1 — hardening test client Android (23 novembre 2026)
- Estesa la suite OnlineAssistantClientTest con verifiche pre-rete per lo streaming: rifiuto di endpoint HTTPS contenenti query string, credenziali nell'URL o frammenti, e rifiuto di prompt vuoti.
- Commit test: 045a619b092d93b4da8f132ae3f6479b0f45cc96.
- La modifica al percorso android/** attiva il workflow Android unit tests su push a main; l'esito deve essere controllato prima di considerare verificata la suite.
- La Fase 1 resta aperta: pairing e connessione su backend HTTPS pubblicato, rate limiting effettivo sul gateway/WAF e prova su dispositivo fisico non sono ancora eseguibili perché l'infrastruttura di produzione non è stata configurata. Nessun APK creato.


## Piano dettagliato in 50 micro-fasi — 23 novembre 2026

Il lavoro operativo viene ora suddiviso in 50 micro-fasi numerate, ognuna con criterio di accettazione, stato iniziale e dipendenze. Consultare [docs/MASTER_MICRO_PHASE_PLAN.md](MASTER_MICRO_PHASE_PLAN.md). Le 16 fasi macro restano la mappa generale; le 50 micro-fasi sono l'unità di esecuzione e verifica. Si procede una micro-fase alla volta. Il gate chat online è la micro-fase 36; il blocco APK resta attivo fino al suo superamento e alla verifica completa dei requisiti.

Audit repository del 23 novembre 2026: è presente soltanto il branch `main`; la ricerca pull request non ha restituito PR nel repository. Non sono stati creati rami aggiuntivi.


## Micro-fase 01 completata — 23 novembre 2026

Inventario verificato: 182 record numerati da 1 a 182. La policy online-only è stata applicata all'audit strutturato; 16 riferimenti a inferenza LLM locale sono stati sostituiti e i documenti/matrice storici sono stati marcati come superati dove in conflitto. Il registro componenti marca Ollama e llama.cpp come non integrabili per inferenza. Questo completamento è documentale e strutturale: non certifica termini, prezzi, quote, licenze, provider o hardware dei servizi nominati. L'audit dei provider effettivamente candidati resta nella micro-fase 19.

Commit di riferimento: audit `c3815b8`, matrice `585a2c9`, analisi `08cdd38`, registro `cea44df`.


## Micro-fase 02 completata — 23 novembre 2026

Consolidata la policy online-only: le proposte local-first/local LLM presenti in ROADMAP, decisioni Fase 0 e architettura Android sono marcate come storiche; il registro modelli locali è disattivato come fonte di candidati per l'inferenza corrente. Nessun modello locale deve essere scaricato o integrato. Le elaborazioni non-LLM locali restano valutabili. Verifica documentale, non runtime.


## Micro-fase 03 completata — 23 novembre 2026

Audit statico repository/branch/cronologia/workflow/documenti registrato in [REPOSITORY_AUDIT_2026-11-23.md](REPOSITORY_AUDIT_2026-11-23.md). Branch unico `main`, zero PR. README allineati a SSE; documentazione legacy su token condiviso e prototipo web marcata storica; registry Android online-only. I residui legacy web/Ollama e route non-streaming sono documentati ma non cancellati senza micro-fase specifica e test. Backend CI run 605 SUCCESS sul commit precedente a questo audit; non è CI Android né E2E.


## Allineamento al piano 50 micro-fasi — 23 novembre 2026
Il presente tracker contiene anche una vista macro storica delle 16 fasi. Per la sequenza operativa corrente e lo stato delle singole unità fa fede [MASTER_MICRO_PHASE_PLAN.md](MASTER_MICRO_PHASE_PLAN.md). Stato micro-fasi: 01 Completata; 02 Completata; 03 Completata; 04 Completata; 05–50 secondo gli stati registrati nel piano. La dicitura nelle sezioni macro che riporta streaming o client come mancanti va letta come fotografia storica: il client Android usa POST /api/v1/chat/stream e il backend ha il primo percorso SSE, ma la verifica E2E con provider reale resta aperta.

Ultima evidenza CI backend registrata nell'audit del 23 novembre: run 605 SUCCESS sul commit d168e0b2660fedf6a4fd5a3b3c6923e2fcdcee72. Questo esito riguarda la suite backend PostgreSQL e non dimostra un deploy pubblico, un provider reale o un test Android. Nessun APK è stato generato.


### Esito micro-fase 04 — 23 novembre 2026
- README, ROADMAP, PHASE0_DECISIONS e PHASE_TRACKER aggiornati con la prevalenza del piano da 50 micro-fasi e lo stato reale della chat online.
- Le decisioni obsolete del verbale Fase 0 sono esplicitamente archiviate come storiche; la guida backend con token condiviso resta non operativa.
- I README Android e principale sono stati ricontrollati: pairing individuale, SSE, cifratura, limiti di rilascio e blocco APK sono coerenti.
- Verifica: riletti i file aggiornati da GitHub; nessun test runtime necessario per modifiche solo documentali.
- Limite: la coerenza documentale non certifica hosting, provider o chat E2E.


## Gruppo 01–07 — avanzamento autonomo (23 novembre 2026)

### Micro-fase 05 — Completata
Audit statico del client Android: [ANDROID_CLIENT_AUDIT_2026-11-23.md](ANDROID_CLIENT_AUDIT_2026-11-23.md). Verificati HTTPS, pairing, token cifrato, SSE, request ID, cancellazione, storage cifrato, memoria e limiti prompt. Resta rilevato il metodo legacy non-streaming `send()`, da rimuovere solo dopo ricerca riferimenti e test mirati. Nessun APK.

### Micro-fase 06 — Completata
GitHub Actions Android unit tests, run 222 (ID `45091390966`), commit `739f585b168b24bc817ab0cbcc49babc799ad392`: SUCCESS. Log: `gradle --no-daemon testDebugUnitTest`, task `:app:testDebugUnitTest`, BUILD SUCCESSFUL in 28s. Job esegue checkout, JDK 17, Gradle e test unitari; nessun task assemble/sign/upload APK. Evidenza CI del commit indicato; non è un test su dispositivo fisico.

### Micro-fase 07 — Completata
GitHub Actions Backend tests, run 577 (ID `45089445756`), commit `036a2be916c7828be6c492d43b6b37fcc1dcacd3`: job PostgreSQL SUCCESS; log pytest **60 passed, 1 warning in 1.31s**. Tutti gli step del job hanno conclusione success. Questa è baseline backend automatica, non test E2E con provider reale.

- Micro-fase 06 chiusa con evidenza run Android 222, job SUCCESS, comando unit-test only; nessun APK prodotto.


## Micro-fase 08 — Completata (23 novembre 2026)
Aggiunta validazione fail-closed della configurazione provider in `services/api/app/providers/free_router.py`; test per modalità globale, attestazioni, credenziali parziali, allowlist, OpenRouter e Cloudflare. Rapporto: [BACKEND_CONFIG_VALIDATION_2026-11-23.md](BACKEND_CONFIG_VALIDATION_2026-11-23.md). GitHub Actions Backend tests run 634, commit `a526d3fb69af368a16fe9a3120b7000eed6822e7`: **SUCCESS, 68 passed, 1 warning** con PostgreSQL. Le condizioni contrattuali/account reali non sono certificate dal codice e restano da verificare nella fase provider 19. Nessun APK.


## Micro-fase 09 — Completata (23 novembre 2026)
Verificati token casuali per dispositivo, hash SHA-256 lato server, UUID, TTL 90 giorni, scadenza, revoca selettiva e isolamento tra dispositivi. Test aggiunti e CI backend run 638 SUCCESS: **70 passed, 1 warning** con PostgreSQL. Rapporto: [DEVICE_AUTH_VALIDATION_2026-11-23.md](DEVICE_AUTH_VALIDATION_2026-11-23.md).

## Micro-fase 10 — In corso (23 novembre 2026)
Aggiunti test pairing per segreto server mancante, input fuori range e risposta contenente esclusivamente credenziali individuali. CI run successiva in attesa. Il flag `SUPERIA_PAIRING_EDGE_RATE_LIMIT_CONFIRMED` resta un gate e non prova il rate limiting effettivo; la protezione edge sarà verificata nella micro-fase 12. Nessun APK.


## Micro-fase 10 — Completata (23 novembre 2026)
Pairing server-side verificato: codice segreto con `hmac.compare_digest`, gate fail-closed, vincoli input, token individuale e risposta minimale. Test aggiunti. Backend CI run 639 SUCCESS: **76 passed, 1 warning**. Rapporto: [PAIRING_SECURITY_VALIDATION_2026-11-23.md](PAIRING_SECURITY_VALIDATION_2026-11-23.md). Attenzione: il flag edge non implementa il rate limiting IP; la fase 12 resta obbligatoria prima dell'esposizione pubblica.


## Micro-fase 11 — In corso (23 novembre 2026)
Aggiunti rinnovo token individuale (nuovo token, stesso device ID, vecchio token invalidato) e revoca self-service autenticata. Rotazione protetta da compare-and-swap sul token hash attuale per evitare gare tra richieste concorrenti. Android aggiunge pulsanti per rinnovare e revocare sul server; l'endpoint associato è mantenuto separato dal campo modificabile, così il Bearer token non viene inoltrato a un host digitato successivamente. Test backend e Android in esecuzione. Non segnare completata finché le run finali non sono SUCCESS. Nessun APK.


## Micro-fase 11 — Completata (23 novembre 2026)
Aggiunti rinnovo token compare-and-swap (stesso device ID, token precedente invalidato) e revoca self-service autenticata. Android integra rinnovo e revoca remota; l'endpoint associato è fissato per non inoltrare il Bearer token a un host modificato. CI backend run 661 SUCCESS: **83 passed, 1 warning**; Android run 229 SUCCESS, testDebugUnitTest, BUILD SUCCESSFUL in 36s. Rapporto: [DEVICE_TOKEN_LIFECYCLE_2026-11-23.md](DEVICE_TOKEN_LIFECYCLE_2026-11-23.md). Test su dispositivo reale ancora da svolgere alla fase 35. Nessun APK.


## Micro-fase 12 — Bloccata da dipendenza esterna (23 novembre 2026)
Preparata la regola candidata Cloudflare WAF Free: path `/api/v1/device/pair`, conteggio IP, 5 richieste/10s, block per 10s. Nessuna zone/dominio autorizzato né deploy pubblico; la documentazione Cloudflare segnala ritardo dei contatori. Il flag edge resta false. Rapporto: [EDGE_RATE_LIMIT_PREPARATION_2026-11-23.md](EDGE_RATE_LIMIT_PREPARATION_2026-11-23.md).

## Micro-fase 13 — Completata (selezione staging, non provisioning)
Selezionati Render Free Web Service (staging only) e Aiven PostgreSQL Free (test data only). EthioDeploy escluso per overage wallet; Render Postgres escluso per scadenza 30 giorni. Limiti e fonti: [FREE_STAGING_HOST_SELECTION_2026-11-23.md](FREE_STAGING_HOST_SELECTION_2026-11-23.md). Nessun account o servizio creato.

## Micro-fase 14 — Bloccata da autorizzazione esterna
Preparato `render.yaml` con piano Free, Frankfurt, autoDeploy false, health check, provider AI e pairing disabilitati; segreti solo variabili non sincronizzate nel repository. Guida: [RENDER_STAGING_DEPLOY_GUIDE.md](RENDER_STAGING_DEPLOY_GUIDE.md). Per collegare account Render/Aiven e autorizzare GitHub App serve consenso esplicito. Nessun deploy eseguito.


## Micro-fase 15 — Bloccata da provisioning esterno
Il codice ora rifiuta SQLite e filesystem temporanei in staging/production e richiede PostgreSQL condiviso per auth e router state. CI run 678: **95 passed, 1 warning**. Database esterno non creato; consenso e provisioning Aiven ancora necessari.

## Micro-fase 16 — Completata
Migrazione SQLite/PostgreSQL verificata con conteggi, digest SHA-256, destinazione non vuota, schema errato, rollback completo e sorgente senza provider_state. CI run 680: **99 passed, 1 warning** con PostgreSQL. Rapporto: [DATABASE_PERSISTENCE_AND_MIGRATION_2026-11-23.md](DATABASE_PERSISTENCE_AND_MIGRATION_2026-11-23.md).

## Micro-fase 17 — In corso
Esteso `.gitignore` per .env e segreti; aggiunto template `services/api/.env.example` senza credenziali reali e con provider disabilitati; test di redazione delle API key nelle diagnostiche. Ricerca pattern segreti noti senza match. CI finale da verificare; secret manager reale richiede deploy/consenso esterno.


## Micro-fase 17 — Bloccata da dipendenza esterna (23 novembre 2026)
Completata igiene repository: `.gitignore` esteso, template `services/api/.env.example` senza segreti, provider disabilitati, test che impedisce API key nelle diagnostiche; code search pattern segreti senza match. CI run 683: **100 passed, 1 warning**. Secret manager e rotazione produzione non configurabili senza deploy autorizzato. Rapporto: [SECRET_MANAGEMENT_BASELINE_2026-11-23.md](SECRET_MANAGEMENT_BASELINE_2026-11-23.md).


## Micro-fase 18 — Completata (23 novembre 2026)
Aggiunto `GET /api/v1/readiness` admin-only con stati sintetici process/database/device-auth/provider e nessun segreto in risposta. `/health` resta process-only. CI backend run 691: **102 passed, 1 warning**. Rapporto: [READINESS_DIAGNOSTICS_2026-11-23.md](READINESS_DIAGNOSTICS_2026-11-23.md).
Test di regressione aggiuntivo: richieste readiness senza token o con token amministrativo errato devono restituire 401 senza esporre il segreto. Backend CI run 760 sul commit `53c9a18b1f9c7f833e453c8b30560b28d4a6be40`: **SUCCESS, 116 passed, 1 warning in 1.49s**.


## Micro-fase 19 — Bloccata da verifica account-level
Audit pubblico provider aggiornato: Groq/Cloudflare candidati condizionati; OpenRouter e Gemini non approvati per chat privata; SambaNova escluso. Aggiunta attestazione `DATA_POLICY_APPROVED`, SambaNova rimosso dal router. Nessun provider abilitato; account no-card/ZDR da verificare con consenso. Rapporto: [AI_PROVIDER_FREE_TIER_AUDIT_2026-11-23.md](AI_PROVIDER_FREE_TIER_AUDIT_2026-11-23.md).

## Micro-fase 20 — Bloccata da consenso esterno
Nessun account provider o API key creati. Attivazione del primo provider reale richiede consenso e verifica account no-card/hard-stop/ZDR. Nessuna inferenza reale eseguita.

## Micro-fase 21 — Completata
Guard-rail free-only verificati: allowlist, attestazioni economiche + data policy, esclusione SambaNova, cooldown/failover 429, disabilitazione 401/402/403, cooldown 408/5xx/rete, nessun cambio provider dopo primo token, nessun fallback locale o pagato. CI backend run 705: **104 passed, 1 warning**. Rapporto: [PROVIDER_AUDIT_AND_FREE_GUARDS_2026-11-23.md](PROVIDER_AUDIT_AND_FREE_GUARDS_2026-11-23.md).


## Micro-fasi 22–28 — aggiornamento 23 novembre 2026
- 22 Completata: failover/cooldown solo tra provider free approvati, nessun fallback locale o pagato.
- 23 Completata: schema ruoli/limiti verificato; Android invia ora messaggi strutturati user/assistant separati, contesto memoria/documenti etichettato e nuovo messaggio finale. Retry conserva i ruoli. Limite client: 1–60 messaggi, 32.000 caratteri totali.
- 24 Completata: rimosse route non-streaming, root web prototype, static index, Ollama backend e metodo client send; solo SSE.
- 25 Completata: parser SSE Android testato per delta, heartbeat, done, error, troncamento ed escape JSON.
- 26 In attesa di verifica: heartbeat e lease implementati; test disconnessione reale telefono/rete ancora mancante.
- 27 Completata: idempotenza, replay cifrato, conflitto payload, lease e fencing testati su PostgreSQL CI.
- 28 In attesa di verifica: ID e pending persistono, retry usa lo stesso ID; manca test E2E kill/restart app su dispositivo.

Evidenze: backend CI run 738 **109 passed, 1 warning**; Android CI run 246 SUCCESS, BUILD SUCCESSFUL in 39s. Rapporto: [ONLINE_CHAT_ENGINE_AUDIT_2026-11-23.md](ONLINE_CHAT_ENGINE_AUDIT_2026-11-23.md).


## Micro-fasi 29–35 — aggiornamento 23 novembre 2026
- 29 In attesa: cronologia cifrata, AtomicFile, pending ID, memoria editabile/cancellabile e export TXT; instrumented tests Android presenti ma non eseguiti.
- 30 In attesa: documenti locali cifrati, BM25, fonti, contesto limitato, export testo e cancellazione; OCR e storage reali da provare.
- 31 Bloccata: account/deploy staging non autorizzati.
- 32 Bloccata: nessun provider reale o API key attivato.
- 33 Completata con test simulati: status provider, quote, rete, DB e stop no-paid; CI run 750 **110 passed, 1 warning**.
- 34 In attesa: revoca, rotazione, isolamento cross-device, input oversized, segreti e concorrenza testati; rate limit WAF mancante.
- 35 Bloccata: test fisico Android richiede backend/provider e telefono.

Rapporto: [CONVERSATION_AND_DOCUMENTS_VALIDATION_2026-11-23.md](CONVERSATION_AND_DOCUMENTS_VALIDATION_2026-11-23.md).


## Micro-fase 36 — Gate finale chat online — BLOCCATO (23 novembre 2026)
Non soddisfatti: backend HTTPS pubblico, database PostgreSQL persistente, WAF IP rate limit reale, provider free account-level, secret manager e test E2E su telefono reale. Nessun APK autorizzato o generato. Fasi 37–50 in attesa del gate. Rapporto: [ONLINE_CHAT_FINAL_GATE_2026-11-23.md](ONLINE_CHAT_FINAL_GATE_2026-11-23.md).

## Riepilogo stato piano — 23 novembre 2026
21/50 micro-fasi completate (42%); 10 bloccate da dipendenze esterne; 5 in attesa di verifica pratica; 14 non iniziate (fasi 37–50). Le fasi completate sono supportate da test/documenti/commit indicati nei rapporti; nessun completamento è attribuito a deploy o provider reali non eseguiti.


## Aggiornamento micro-fase 34 — 23 novembre 2026
Aggiunto test di regressione pairing: valori non confermati del flag edge, header proxy falsificati, nessuna emissione token, risposta 503 senza segreto. Backend CI run 45119185491: **115 passed, 1 warning in 1.52s**, SUCCESS. La fase 34 resta in attesa della protezione WAF/gateway reale (micro-fase 12); il gate edge non va abilitato. Rapporto: [SECURITY_PAIRING_ANTI_SPOOFING_TEST_2026-11-23.md](SECURITY_PAIRING_ANTI_SPOOFING_TEST_2026-11-23.md).


### Micro-fase 23 — aggiornamento contratto multi-turno — 23 novembre 2026
Il client Android non appiattisce più la cronologia in un singolo messaggio user: invia array JSON con ruoli originali, contesto memoria/documenti separato e messaggio utente finale. Stesso comportamento per il retry. Test unitari coprono ruoli, budget totale, memoria/documenti e rifiuto di ruolo non supportato. È stato aggiunto anche il rifiuto esplicito di ruoli inattesi nella cronologia cifrata: nessun ruolo sconosciuto viene convertito silenziosamente in `user`. Backend CI [run 771](https://github.com/damianoavvocato-star/SuperIA/actions/runs/45119737059): **116 passed, 1 warning**. Android CI [run 259](https://github.com/damianoavvocato-star/SuperIA/actions/runs/45119737107): **SUCCESS**, BUILD SUCCESSFUL in 36s. Fase 23 completata senza il precedente limite noto. Nessun APK.


### Micro-fase 23 — validazione ruoli della cronologia persistita — 23 novembre 2026
Il builder Android rifiuta ora ruoli storici diversi da `user` e `assistant`, invece di reinterpretarli silenziosamente come messaggi utente. Test Android [run 261](https://github.com/damianoavvocato-star/SuperIA/actions/runs/45124275214): **SUCCESS**, `testDebugUnitTest`, BUILD SUCCESSFUL. Test backend [run 776](https://github.com/damianoavvocato-star/SuperIA/actions/runs/45124275144): **116 passed, 1 warning**. Il workflow Android continua a eseguire soltanto test unitari, nessun APK.


### Micro-fase 29 — hardening validazione archivio cronologia — 23 novembre 2026
Aggiunta validazione condivisa prima del salvataggio e dopo la decodifica dell'archivio cifrato: sono ammessi soltanto i ruoli persistiti `user` e `assistant`; gli eventuali request ID devono essere UUID validi. I record legacy pending senza request ID restano leggibili. Aggiunti test unitari per ruolo anomalo, UUID malformato, ruoli validi e compatibilità legacy. La fase 29 resta **In attesa di verifica** fino al collaudo instrumented su Android reale/emulatore; il test unitario CI non sostituisce tale prova.


### Micro-fase 29 — unicità identificativi cronologia — 23 novembre 2026
La validazione dell'archivio rifiuta ora anche ID messaggio duplicati, request ID duplicati e messaggi assistant marcati pending. Aggiunti tre test unitari di regressione. Android CI [run 263](https://github.com/damianoavvocato-star/SuperIA/actions/runs/45131163579): **SUCCESS**, `testDebugUnitTest`. Backend CI [run 780](https://github.com/damianoavvocato-star/SuperIA/actions/runs/45131163584): **116 passed, 1 warning**. La fase 29 resta **In attesa di verifica** per il collaudo instrumented su dispositivo/emulatore reale. Nessun APK.

## Verifica persistenza chat e CI — 23 novembre 2026
- Commit `ec03c7d`: corretta l'aspettativa del test ID duplicati (candidato 42 con 42/43/44 occupati produce 45).
- Commit `12fe5d1`: salvataggio preventivo del messaggio pending e del segnaposto assistant anche nel normale invio; rimosso un salvataggio duplicato nel percorso di ripresa.
- Android CI [run 45158387411](https://github.com/damianoavvocato-star/SuperIA/actions/runs/45158387411): SUCCESS, solo `testDebugUnitTest`, BUILD SUCCESSFUL in 38s.
- Backend CI [run 45158387265](https://github.com/damianoavvocato-star/SuperIA/actions/runs/45158387265): SUCCESS, **116 passed, 1 warning in 1.57s**.
- La persistenza periodica dei delta resta serializzata e versionata; il test di terminazione forzata, riavvio, sospensione e perdita rete su dispositivo reale non è ancora eseguito. Micro-fasi 26, 28 e 29 restano in attesa di verifica pratica; gate 36 bloccato. Nessun APK.
- Rapporto: [CHAT_STREAM_PERSISTENCE_HARDENING_2026-11-23.md](CHAT_STREAM_PERSISTENCE_HARDENING_2026-11-23.md).


### Verifica successiva — 23 novembre 2026
- Commit `786823c12afee6f4c94c942f4afd1c250f6993bb`: Android unit tests e backend tests **SUCCESS**.
- Commit `827ad1b35e41b00767235dab5a67496c75becad9`: Android run [45161032871](https://github.com/damianoavvocato-star/SuperIA/actions/runs/45161032871) **SUCCESS**; backend run [45161032819](https://github.com/damianoavvocato-star/SuperIA/actions/runs/45161032819) **SUCCESS**.
- Il nuovo test copre collisione ID dopo overflow di `Long.MAX_VALUE`; commento KDoc del persister riallineato alla classe corretta.
- Questi sono test automatici CI; non eseguono instrumented test né provano kill/restart, perdita rete o sospensione su dispositivo. Micro-fasi 26, 28 e 29 restano in attesa di verifica pratica; gate 36 resta bloccato. Nessun APK.


### Verifica persistenza serializzata — commit 790e88d — 23 novembre 2026
- Individuato e corretto un possibile conflitto tra i salvataggi periodici dello streaming e i salvataggi di recupero nei percorsi di errore/cancellazione.
- I percorsi di invio normale e retry creano ora il medesimo `StreamHistoryPersister` prima dello streaming; anche il recupero nei catch passa da `flush()`, così usa mutex e ordinamento per versione condivisi con gli snapshot periodici.
- Il salvataggio iniziale del messaggio utente pending e del segnaposto assistant resta precedente all'apertura della rete.
- Commit: `790e88da53c2e4e9bf649e465f354e85cd7cad0d`.
- Android CI [run 45162213509](https://github.com/damianoavvocato-star/SuperIA/actions/runs/45162213509): **SUCCESS**, job `android-unit-tests` completato.
- Backend CI [run 45162213485](https://github.com/damianoavvocato-star/SuperIA/actions/runs/45162213485): **SUCCESS**, job `test` completato.
- La CI conferma i test automatici del commit; non prova terminazione forzata, riavvio, sospensione o perdita rete su dispositivo reale. Micro-fasi 26, 28 e 29 restano in attesa di verifica pratica; gate 36 resta bloccato. Nessun APK generato.

### Micro-fase 29 — sincronizzazione archivio condivisa tra istanze — 23 novembre 2026
- La sincronizzazione di `ChatHistoryStore` comprende ora il ciclo completo di lettura/scrittura, cifratura AES-GCM e inizializzazione della chiave Android Keystore tramite monitor condiviso `ARCHIVE_WRITE_LOCK`.
- Aggiunti test instrumented per scritture simultanee da due istanze, letture concorrenti durante sostituzione dell'archivio e lettura/scrittura concorrente della memoria di progetto. I task concorrenti propagano gli errori al test chiamante con `Future.get(timeout)`.
- Commit codice: `e811ca6be1f7811a205c393e36165ea4c893a73b`, `92d11e3724b759516241771ea7be0669aa955735`, `878a4323ebe03f109902e0d763e8fd8f955a77f2`.
- Android CI [run 45211341253](https://github.com/damianoavvocato-star/SuperIA/actions/runs/45211341253): **SUCCESS**, solo `testDebugUnitTest`. Backend CI [run 45211341376](https://github.com/damianoavvocato-star/SuperIA/actions/runs/45211341376): **SUCCESS**.
- **La micro-fase 29 resta in attesa di verifica pratica:** i test aggiunti sono sotto `androidTest` e non sono stati eseguiti dalla CI unit; mancano emulator/device, force-stop/reopen, retry con request ID invariato, sospensione e perdita/ripristino rete. Gate 36 resta bloccato. Nessun APK e nessun servizio esterno attivato.
- Rapporto: [CHAT_STREAM_PERSISTENCE_HARDENING_2026-11-23.md](CHAT_STREAM_PERSISTENCE_HARDENING_2026-11-23.md).

### Micro-fase 29 — test prima inizializzazione Keystore concorrente — 23 novembre 2026
Aggiunta al test instrumented `concurrentStoreInstancesSerializeAtomicTranscriptWrites` la rimozione preventiva della chiave Android Keystore dedicata, così due istanze partono senza chiave e tentano il primo salvataggio simultaneamente. Commit test `f459de5fe9a5756b688f4acafa2caab91b810cab`. CI Android [run 45213497131](https://github.com/damianoavvocato-star/SuperIA/actions/runs/45213497131) **SUCCESS** (`testDebugUnitTest`) e backend [run 45213496563](https://github.com/damianoavvocato-star/SuperIA/actions/runs/45213496563) **SUCCESS**. Il test è instrumented: la CI unit non lo esegue e non equivale a una prova su device. Micro-fase 29 ancora in attesa di verifica pratica; nessun APK.


### Micro-fase 29 — perdita della chiave Keystore — 23 novembre 2026
- Corretto il test di migrazione legacy affinché inizializzi esplicitamente la chiave prima della cifratura di prova.
- Android CI [run 45213885568](https://github.com/damianoavvocato-star/SuperIA/actions/runs/45213885568): **SUCCESS**; backend [run 45213885468](https://github.com/damianoavvocato-star/SuperIA/actions/runs/45213885468): **SUCCESS**.
- Aggiunto nel commit `76cd14a285d610f8b38ab40703e349890c895d0e` un test instrumented per perdita della chiave: la cronologia deve fallire chiusa e l'archivio cifrato deve restare invariato. CI Android [run 45214332436](https://github.com/damianoavvocato-star/SuperIA/actions/runs/45214332436) e backend [run 45214332705](https://github.com/damianoavvocato-star/SuperIA/actions/runs/45214332705) avviate, esito da verificare.
- Il test instrumented non è eseguito da `testDebugUnitTest`; serve ancora emulatore/dispositivo. Fase 29 aperta; nessun APK.


### Micro-fase 29 — lettura senza ricreazione della chiave persa — 23 novembre 2026
- Android CI [run 45214332436](https://github.com/damianoavvocato-star/SuperIA/actions/runs/45214332436) e backend [run 45214332705](https://github.com/damianoavvocato-star/SuperIA/actions/runs/45214332705): **SUCCESS** sul commit `76cd14a`.
- La decifratura usa ora `getExistingKey()`: se la chiave Android Keystore manca, la lettura fallisce esplicitamente e non genera una chiave incompatibile. La creazione resta ammessa soltanto per nuove scritture.
- Test instrumented esteso: verifica che la chiave non venga ricreata e che il file cifrato non venga modificato dopo il fallimento.
- Commit codice `13a2770`, test `bac1cbb`. CI di `bac1cbb`: Android [run 45214619189](https://github.com/damianoavvocato-star/SuperIA/actions/runs/45214619189) **SUCCESS** (`testDebugUnitTest`); backend [run 45214619136](https://github.com/damianoavvocato-star/SuperIA/actions/runs/45214619136) **SUCCESS** (`pytest`).
- La fase 29 resta aperta: i test sono instrumented e non sono stati eseguiti su emulatore/dispositivo. Nessun APK.


### Esito CI finale — micro-fase 29, commit bac1cbb — 23 novembre 2026
Android unit CI e backend CI sono entrambe **SUCCESS**. Il workflow Android esegue esclusivamente `gradle --no-daemon testDebugUnitTest`; non genera APK. Il test che manipola la chiave Keystore è instrumented (`androidTest`) e non è eseguito da questa CI. Micro-fase 29 resta in attesa del collaudo su emulatore/dispositivo, incluse perdita chiave, integrità archivio, force-stop/reopen e recupero rete. Gate 36 bloccato; nessun APK o servizio esterno attivato.


### Micro-fase 29 — coerenza fixture test instrumented — 23 novembre 2026
In revisione di `ChatHistoryStoreInstrumentedTest` è stata corretta la fixture `persistsMoreThanOneHundredMessagesAndPendingState`: il messaggio pending finale ora ha ruolo `user`, conforme alla validazione di archivio (pending consentito soltanto per user); gli altri messaggi mantengono l'alternanza dei ruoli. Commit `ed650a4af63e7bb4cb242fee6832e7a11b03327b`. La modifica è in `androidTest`, quindi non viene compilata/eseguita dal task CI unitario `testDebugUnitTest`; nessuna evidenza di run dedicata disponibile al momento. La micro-fase 29 resta aperta per collaudo strumentale reale. Nessun APK.


### Micro-fase 29 — recupero backup AtomicFile — 23 novembre 2026
Individuato e corretto il percorso di lettura: ChatHistoryStore ora chiama AtomicFile.openRead() anche quando il file principale non esiste, così AtomicFile può ripristinare l'unica copia valida dal backup .bak. Aggiunto test instrumented che simula backup-only e verifica contenuto, ripristino del file principale e rimozione del backup. Commit codice 40a9e712ae8efd3c1d7ab971e44ccb95b445daf2; commit test 409fb3703372bfee2d587118a61e013246e0497f. Il test è in androidTest e richiede esecuzione strumentale su device/emulatore; non è coperto da testDebugUnitTest. Micro-fase 29 resta in attesa di verifica pratica. Nessun APK.


### Micro-fase 29 — recupero AtomicFile anche per memoria progetto — 23 novembre 2026
L'audit ha trovato lo stesso caso limite nel caricamento della memoria di progetto: il controllo preliminare di esistenza del file principale poteva impedire il recupero del backup. loadProjectMemory() ora tenta direttamente AtomicFile.openRead() e tratta come memoria vuota soltanto FileNotFoundException; gli errori di decifratura non vengono mascherati. Aggiunto test instrumented backup-only per la memoria oltre a quello per la cronologia. Commit codice 3b68cdec62d0b657f411b050da75b062db0d74bc; test 6af06776deb6ff4dc6d7ac5f9e75fbfd0b231fee. Test non eseguiti da testDebugUnitTest: micro-fase 29 resta in attesa di collaudo Android. Nessun APK.


### Verifica CI — recupero AtomicFile cronologia e memoria — 23 novembre 2026
- Backend CI sul commit `7732dbf040b32fc45c49d8fdddacfc64bce45345`: **SUCCESS** ([run 45216360181](https://github.com/damianoavvocato-star/SuperIA/actions/runs/45216360181)).
- Android CI sul commit `6af06776deb6ff4dc6d7ac5f9e75fbfd0b231fee`: lo step `Run Android unit tests` risulta **SUCCESS** ([run 45216321285](https://github.com/damianoavvocato-star/SuperIA/actions/runs/45216321285)); al momento della verifica il job stava ancora completando gli step post-job. La CI non esegue `androidTest`, quindi non convalida i due nuovi test backup-only.
- Il test Android unitario non genera APK: workflow confermato limitato a `gradle --no-daemon testDebugUnitTest`. Branch presente: solo `main`.
- La micro-fase 29 resta aperta fino all'esecuzione dei test strumentali su emulatore/dispositivo. Nessun APK; nessun backend/provider/servizio esterno attivato.


### Micro-fase 29 — test aggiuntivi di integrità e cancellazione — 23 novembre 2026
- CI del commit `74201a0ad2996f561931b6bab4eb3a1c06b62ad8`: Android unit tests SUCCESS ([45265214148](https://github.com/damianoavvocato-star/SuperIA/actions/runs/45265214148)); Backend tests SUCCESS ([45265214131](https://github.com/damianoavvocato-star/SuperIA/actions/runs/45265214131)).
- Aggiunti test instrumented per cancellazione anche dei backup AtomicFile, assenza di resurrezione dei dati, memoria corrotta (fail-closed) e chiave Keystore mancante senza ricreazione né perdita dell'archivio.
- Commit test `271e913e78e90aeb51eb21a55171af28f3d986c9`; commit documentazione `6393a5007ae5346ad9444f9eeca0b07e387a1d52`.
- I nuovi test instrumented non sono coperti dal workflow CI ordinario; micro-fase 29 resta aperta in attesa di test su emulatore/dispositivo. Nessun APK.


### Micro-fase 29 — memoria cifrata: corruzione, perdita chiave e cancellazione backup — 23 novembre 2026
Aggiunti test instrumented che verificano: memoria alterata rifiutata; chiave Keystore mancante senza ricreazione e senza modifica dell'archivio cifrato; cancellazione dei backup AtomicFile della cronologia e della memoria senza resurrezione dei dati. Commit test `271e913e78e90aeb51eb21a55171af28f3d986c9`. Android CI [run 45265475942](https://github.com/damianoavvocato-star/SuperIA/actions/runs/45265475942) e backend CI [run 45265476027](https://github.com/damianoavvocato-star/SuperIA/actions/runs/45265476027) risultano ancora in esecuzione all'aggiornamento. I test instrumented non sono coperti dal workflow `testDebugUnitTest`; micro-fase 29 resta aperta in attesa di emulatore/dispositivo. Nessun APK.


### Micro-fase 29 — segnalazione errori di lettura memoria cifrata — 23 novembre 2026
Il client Android non converte più silenziosamente gli errori di `loadProjectMemory()` in una memoria apparentemente vuota: conserva il risultato del caricamento e inizializza `memoryError` con l'errore effettivo, così corruzione/perdita chiave è distinguibile da memoria vuota. Commit `82ca6606083bb5b656e4935f6eb174fa8ed477fa`. Android CI [run 45265714340](https://github.com/damianoavvocato-star/SuperIA/actions/runs/45265714340) e Backend CI [run 45265714497](https://github.com/damianoavvocato-star/SuperIA/actions/runs/45265714497) ancora in esecuzione al momento dell'annotazione. I test instrumented restano da eseguire su emulatore/dispositivo; nessun APK.


### Micro-fase 29 — stabilità dell'identificativo nei retry — 23 novembre 2026
Verificato il successo Android+Backend sul commit `82ca6606083bb5b656e4935f6eb174fa8ed477fa` (run [45265714340](https://github.com/damianoavvocato-star/SuperIA/actions/runs/45265714340), [45265714497](https://github.com/damianoavvocato-star/SuperIA/actions/runs/45265714497)). Introdotta `requestIdForRetry`: riutilizza sempre lo stesso UUID salvato per i retry; genera e rende persistente un UUID soltanto per richieste legacy senza ID. Aggiunti test unitari di riuso ripetuto e generazione legacy. Commit `eccdef8fa7fa2d0a76cd45fb083bb7476d4e691a`; CI finale Android [45265956708](https://github.com/damianoavvocato-star/SuperIA/actions/runs/45265956708) e Backend [45265956651](https://github.com/damianoavvocato-star/SuperIA/actions/runs/45265956651) in coda al momento dell'annotazione. Restano necessari test strumentali su dispositivo/emulatore; nessun APK.


### Continuità chat — disconnessione SSE
Corretto il percorso server quando il client interrompe la connessione: la cancellazione asyncio rilascia subito il lease idempotente come `failed`, consentendo un nuovo claim con lo stesso request ID senza attendere i 2 minuti di timeout. Il lease token mantiene il fencing. La funzione di retry `failed` è già coperta da `test_failed_request_can_be_retried_once`; resta da aggiungere/eseguire una prova E2E di disconnessione ASGI e rete reale. Commit `96dc9e943864b328cc0f3dd5ff4d5b8ef68fd939`; Backend CI [45267609593](https://github.com/damianoavvocato-star/SuperIA/actions/runs/45267609593) completata con esito **SUCCESS**.


### Micro-fase 29 — payload esatto conservato per retry idempotente — 23 novembre 2026
- Audit del percorso di ripresa: prima della correzione Android conservava il request ID ma ricostruiva il payload usando memoria/documenti correnti. Una modifica del contesto dopo l'interruzione poteva causare HTTP 409 perché lo stesso ID sarebbe stato riutilizzato con hash diverso.
- `ChatLine` ora può conservare `requestMessages` completi; il payload viene serializzato nell'archivio AES-GCM/AtomicFile insieme alla cronologia. Le richieste nuove salvano il payload costruito prima della rete; i retry usano il payload salvato, senza ricostruirlo. Per le vecchie richieste pendenti prive di payload viene costruito una sola volta e salvato prima del retry.
- Dopo completamento il payload temporaneo viene rimosso dalla riga, mantenendo la cronologia conversazionale ordinaria.
- Validazione aggiunta: payload solo su righe user pendenti, ruoli/contenuti ammessi, limite totale 32.000 caratteri e ultimo messaggio user coerente con il testo pendente.
- Commit codice: store `94fff4ca0e915fce66f85c2e7b1af98a198def8f`; UI `b4192e29b29b4aca2ce579753f0a0d79b9c81838`; test unitari `5b1a139dd3e28c096e889d4e0b55a6332e791438`; test instrumented persistenza `b5df43041238c39893b54cafdd04a6c85e77dca1`.
- Stato test: in attesa della nuova CI Android; il test instrumented di ricreazione archivio ora verifica anche il round-trip del payload, ma non è eseguito da `testDebugUnitTest` e resta da eseguire su emulatore/dispositivo. Nessun test di force-stop reale, nessun APK.
- Gate 36 resta bloccato; nessun backend/provider/database/WAF esterno attivato.


- Rifinitura finale della persistenza payload: al completamento di una richiesta nuova il campo temporaneo `requestMessages` viene azzerato, come già avviene nel percorso di retry. Commit UI `542af37dca194db2bc9ecfd6e12943ef9b9d867c`. Android CI run [45268304090](https://github.com/damianoavvocato-star/SuperIA/actions/runs/45268304090) in esecuzione al momento dell'annotazione; Backend CI run [45268304495](https://github.com/damianoavvocato-star/SuperIA/actions/runs/45268304495) in esecuzione. Nessun APK.


- Esito della prima CI Android: run [45268304090](https://github.com/damianoavvocato-star/SuperIA/actions/runs/45268304090) **FAILURE** in compilazione Kotlin, per due dichiarazioni locali con lo stesso nome `pendingIndex` nel blocco di invio iniziale (non per i test di persistenza). Corretto rinominando la variabile dedicata al salvataggio del payload in `payloadPendingIndex`. Commit fix `da713b3b3c4ddd938e410563815fbf92fc4d8af8`. Nuove CI Android [45268526027](https://github.com/damianoavvocato-star/SuperIA/actions/runs/45268526027) e Backend [45268526344](https://github.com/damianoavvocato-star/SuperIA/actions/runs/45268526344) avviate; esito ancora da verificare.


- Verifica finale dopo fix `da713b3b3c4ddd938e410563815fbf92fc4d8af8`: Android unit tests [run 45268526027](https://github.com/damianoavvocato-star/SuperIA/actions/runs/45268526027) **SUCCESS**; Backend tests [run 45268526344](https://github.com/damianoavvocato-star/SuperIA/actions/runs/45268526344) **SUCCESS**. Il task Android è esclusivamente `gradle --no-daemon testDebugUnitTest`: nessun APK assemblato. La CI conferma la compilazione Kotlin e i test unitari, non esegue `androidTest`; il round-trip del payload cifrato, il force-stop/reopen e la ripresa rete reale restano da provare su emulatore/dispositivo. Gate 36 ancora bloccato.

### Micro-fase 29 — audit ripresa dopo riapertura e payload immutabile — 23 novembre 2026
- Revisione statica del percorso UI “Richiesta non completata” / “Riprendi richiesta”: la cronologia iniziale viene caricata dallo store cifrato; la ripresa è esplicita e non automatica; il retry riutilizza request ID e payload salvato; il placeholder assistant viene riutilizzato e il primo delta del replay sostituisce il testo parziale precedente.
- Verificato il round-trip request ID + payload nel test strumentale `pendingRequestIdSurvivesStoreRecreationForSafeRetry`, ma il test non è stato eseguito: il workflow ordinario lancia soltanto `testDebugUnitTest`.
- Android unit CI [45268526027](https://github.com/damianoavvocato-star/SuperIA/actions/runs/45268526027) e Backend CI [45268526344](https://github.com/damianoavvocato-star/SuperIA/actions/runs/45268526344) SUCCESS. Nessuna prova di force-stop reale, rete reale o dispositivo; nessun APK.
- Rapporto: [ANDROID_RECOVERY_REVIEW_2026-11-23.md](ANDROID_RECOVERY_REVIEW_2026-11-23.md), commit `0f28518a2a1da5b863ab94d5d6c7e96e08163cfc`.
- La micro-fase resta aperta finché non viene eseguita la suite instrumented su emulatore/dispositivo e completato il test E2E con backend/provider autorizzati. Gate 36 resta bloccato.

### Streaming SSE — validazione rigorosa eventi — 23 novembre 2026
- Audit del parser Android: i frammenti `delta` con JSON malformato o campo `text` non stringa venivano ignorati tramite estrazione permissiva, con rischio di accettare una risposta apparentemente completata ma incompleta.
- Il parser ora richiede un oggetto JSON valido per `delta` e `done`; `delta.text` deve essere stringa. Anche l'evento `error` richiede JSON valido e usa un messaggio stringa valido, altrimenti produce un errore esplicito. I frammenti precedenti restano già persistiti dal persister e la richiesta resta pendente per il retry.
- Aggiunti test per delta malformato, campo text non stringa e evento done malformato. Test ancora da eseguire nella CI successiva; non dichiarare il fix validato fino a esito verde.
- Commit parser a248b47c73054781a9c803ea636cacc5fa883be6; commit test 992f6cdee2b12ce8dc8fe36ce0628d3910096dff.
- Confermato che il repository espone solo il branch `main`. Nessun APK; nessuna modifica a provider o servizi esterni. Micro-fase 29 e gate 36 restano aperti/bloccati.

### SSE Android — hardening parser e CI — 23 novembre 2026
- Audit statico conferma: EOF senza `done` genera errore; delta ricevute sono persistite; la UI mantiene la richiesta pendente e il retry riusa request ID/payload congelato. La prima delta del retry sostituisce il parziale, evitando duplicazioni.
- Parser irrigidito: JSON valido richiesto per `delta`, `done`, `error`; `delta.text` deve essere stringa. Test negativi aggiunti.
- Prima CI Android fallita: `org.json` Android è stub non implementato nei test JVM locali. Correzione: aggiunta dipendenza `testImplementation("org.json:json:20250517")` nel commit `20b33283961322f1adae8df2d29aae3cc98ef543`.
- Run 45269768768 (Android) e 45269768629 (backend) erano ancora in corso all'ultimo controllo; non conteggiare la modifica come validata finché Android non è verde. Report: `docs/ANDROID_SSE_STREAM_RELIABILITY_2026-11-23.md`.
- Nessun test rete reale/device; micro-fase 29 resta aperta e gate 36 bloccato. Nessun APK o provisioning esterno.

### SSE multiline framing — 23 novembre 2026
- Parser aggiornato per accumulare più righe `data:` nello stesso evento e dispatch soltanto alla riga vuota; heartbeat ignorati; un evento incompleto a EOF non viene consegnato.
- Aggiunti test per evento JSON multilinea e EOF senza delimitatore; i test precedenti coprono errori JSON, heartbeat, errore dopo delta e assenza di `done`.
- Commit parser `772f711040c1930eaa25d27883903b7122d1b3e8`; test `5edf07e801c326f0eb98d44dcdaa187c479580d2`. CI Android run 45270145822 e backend run 45270145607 ancora in corso all'ultimo controllo.
- Report `docs/SSE_MULTILINE_FRAMING_HARDENING_2026-11-23.md`. Test in memoria, non E2E rete/device. Micro-fase 29 aperta; gate 36 bloccato; nessun APK.

### Correzione fixture SSE — 23 novembre 2026
- Prima CI Android sui test multilinea: 6 test falliti perché `trimIndent()` rimuoveva i delimitatori SSE finali dalle fixture; compilazione Kotlin riuscita. Aggiornate le fixture per terminare esplicitamente gli eventi completi e distinguere EOF su evento completo da EOF su evento incompleto.
- Commit test `547b6bb8e9ed9dd074ef0ba88fdbdfc05ddcafb2`. Android run 45270440049 e backend run 45270440091 ancora in corso all'ultimo controllo; non dichiarare validazione completata.
- Report `docs/SSE_MULTILINE_FRAMING_HARDENING_2026-11-23.md`. Micro-fase 29 resta aperta, gate 36 bloccato, nessun APK.

### Esito CI SSE e test delta parziale — 23 novembre 2026
- Android run 45270440049 e backend run 45270440091: SUCCESS sul commit `547b6bb8e9ed9dd074ef0ba88fdbdfc05ddcafb2`.
- Aggiunto test per conservare il delta precedente se l'evento successivo è malformato; commit `e083de6094fab41afe21fd7c04cf05d3f344af2d`, CI da verificare.
- Verificato staticamente che la cancellazione coroutine chiude la connessione HTTP con `disconnect()`; manca prova su rete reale/device. Micro-fase 29 aperta, gate 36 bloccato, nessun APK.


### SSE Android — CRLF, data vuoti e campi di estensione — 23 novembre 2026
- CI Android [45271269847](https://github.com/damianoavvocato-star/SuperIA/actions/runs/45271269847) e Backend [45271269817](https://github.com/damianoavvocato-star/SuperIA/actions/runs/45271269817): **SUCCESS** sul commit `0b84d9fa662f847ec3e87a9581afc7ab45df4a70`.
- Parser ora dispatcha anche un campo `data:` esplicitamente vuoto (distinto da evento privo di data); un `done` vuoto viene rifiutato come JSON non valido. Test CRLF e dati vuoti inclusi.
- Aggiunto test per campi SSE `id`, `retry`, campi sconosciuti e tipo evento non gestito, verificando che il delta e il completamento successivi siano comunque elaborati. Commit test `46ebb5a6376bb048c5e4a391a6b7a29056f310ae`; CI Android [45271516710](https://github.com/damianoavvocato-star/SuperIA/actions/runs/45271516710) e Backend [45271516892](https://github.com/damianoavvocato-star/SuperIA/actions/runs/45271516892) avviate, esito da verificare.
- Nessun test instrumented/device o rete reale eseguito; micro-fase 29 resta aperta. Gate 36 bloccato. Nessun APK, provisioning o provider attivato.


### Esito CI finale hardening SSE — 23 novembre 2026
- Verificati gli esiti delle run Android [45271516710](https://github.com/damianoavvocato-star/SuperIA/actions/runs/45271516710) e backend [45271516892](https://github.com/damianoavvocato-star/SuperIA/actions/runs/45271516892): **SUCCESS** per il test sui campi di estensione SSE.
- Anche le run di controllo documentazione [45271549194](https://github.com/damianoavvocato-star/SuperIA/actions/runs/45271549194) e [45271565435](https://github.com/damianoavvocato-star/SuperIA/actions/runs/45271565435): **SUCCESS**.
- Hardening parser SSE e relativi test JVM validati in CI; non equivale a test instrumented/device o E2E su rete reale.
- Micro-fase 29 resta aperta; gate 36 bloccato dalle dipendenze esterne e dal collaudo reale. Nessun APK, provider o infrastruttura esterna attivati.
- Report: `docs/SSE_MULTILINE_FRAMING_HARDENING_2026-11-23.md`.

### Integrità archivio retry Android — 23 novembre 2026
- Commit test strumentali 13c3f3e7d5781f1779d324477c71a617f83eaf7e: rifiuto di UUID duplicati tra richieste pendenti, payload associato a messaggio completato e payload non coerente con il messaggio pendente. Il test sul duplicato verifica anche che l'archivio precedente resti intatto.
- I test appartengono ad androidTest e non sono eseguiti da testDebugUnitTest. Non dichiarare questi casi superati finché non girano su emulatore/dispositivo.
- Chiarimento: pendingRequestIdSurvivesStoreRecreationForSafeRetry verifica una nuova istanza dello store nello stesso processo, non un vero force-stop/riavvio del processo Android.
- Micro-fase 29 aperta; prove su processo reale/device e rete ancora necessarie. Gate 36 bloccato; nessun APK.
- Report: docs/ANDROID_RECOVERY_REVIEW_2026-11-23.md.


### CI confermata — integrità archivio retry Android — 23 novembre 2026
- Android unit tests [45272097900](https://github.com/damianoavvocato-star/SuperIA/actions/runs/45272097900) e backend tests [45272097827](https://github.com/damianoavvocato-star/SuperIA/actions/runs/45272097827): **SUCCESS**.
- Controlli documentazione [45272126971](https://github.com/damianoavvocato-star/SuperIA/actions/runs/45272126971) e tracker [45272141250](https://github.com/damianoavvocato-star/SuperIA/actions/runs/45272141250): **SUCCESS**.
- La CI Android esegue `testDebugUnitTest`, non `androidTest`: i tre test strumentali aggiunti restano da eseguire su emulatore/dispositivo. Nessun force-stop o riavvio reale verificato.
- Micro-fase 29 resta aperta; gate 36 resta bloccato. Nessun APK, deploy o provisioning esterno.
- Dettagli: `docs/ANDROID_RECOVERY_REVIEW_2026-11-23.md`.


### Revisione test strumentali e vincolo APK — 23 novembre 2026
- Corretto il commento del test di ripristino: nuova istanza dello store nello stesso processo, non simulazione process death. Commit `90fc1150650278b78f5e14fb5516d18cf58a6b26`.
- Audit statico della suite androidTest completato senza individuare una regressione certa da correggere.
- Il workflow Android resta limitato a `testDebugUnitTest`. La task `connectedDebugAndroidTest` richiede build/installazione degli APK debug e test, vietati dal gate attuale che impedisce qualsiasi assemblaggio APK prima del completamento funzionale. Nessuna task di assemblaggio avviata.
- Microfase 29 resta aperta: serve autorizzazione esplicita futura per build strumentale non distribuibile, oltre a force-stop/process death, riavvio, rete interrotta e test su dispositivo fisico. Non dichiarare prove eseguite.
- Report: `docs/ANDROID_RECOVERY_REVIEW_2026-11-23.md`.


## Verifica CI e stato micro-fase 29 — 24 novembre 2026
- Android unit tests [45273970255](https://github.com/damianoavvocato-star/SuperIA/actions/runs/45273970255): **SUCCESS**.
- Backend tests [45273970258](https://github.com/damianoavvocato-star/SuperIA/actions/runs/45273970258): **SUCCESS**.
- Controllo report/documentazione [45273993198](https://github.com/damianoavvocato-star/SuperIA/actions/runs/45273993198): **SUCCESS**.
- Branch `main`, HEAD verificato: `1331a58f87c9abcf423602d1ba34b2d99b89ddc0`.
- Questi esiti non includono `androidTest`: nessuna build/installazione APK, force-stop, process death, emulatore o prova su dispositivo fisico. Il workflow continua a eseguire soltanto `gradle --no-daemon testDebugUnitTest`.
- Micro-fase 29 resta aperta; gate 36 resta bloccato. Nessun servizio esterno o provider attivato.


## Audit aggiuntivo del flusso di ripresa e CI — 24 novembre 2026
- Riesaminati il percorso UI “Riprendi richiesta”, la costruzione del payload immutabile, il riuso del request ID e il `StreamHistoryPersister`: il retry usa il payload cifrato già salvato quando presente, conserva lo stesso UUID e persiste placeholder/risposta parziale prima della conclusione. Il flush finale e quello su errore/cancellazione sono presenti. Nessuna modifica al codice è stata giustificata dall'audit statico.
- Ricontrollati i test JVM `ChatHistoryValidationTest` e `OnlineAssistantClientTest`: coprono validazione ruoli/ID/payload, ID stabile e legacy, limiti messaggi e parser SSE (framing, CRLF, heartbeat, errori, EOF e campi sconosciuti).
- Backend/documentation CI [45288035460](https://github.com/damianoavvocato-star/SuperIA/actions/runs/45288035460) sul commit `d970de1dc97c1375f678c4913be61544250b391d`: **SUCCESS**. Tracker CI [45288042336](https://github.com/damianoavvocato-star/SuperIA/actions/runs/45288042336) sul commit `cc665f9bc5d8aaae278f921c517f8e08d2b7d004`: **SUCCESS**.
- Limite della verifica: si tratta di audit statico e CI; non equivale a `androidTest`, force-stop/process death, test su dispositivo o E2E di rete. Microfase 29 resta aperta e gate 36 bloccato. Nessun APK o servizio esterno attivato.


## Preparazione recovery Android — 24 novembre 2026
- Aggiornato `docs/DEVICE_SMOKE_TEST.md` con una sequenza riproducibile per process death reale, ripresa con lo stesso request ID/payload, Wi-Fi/mobile, sospensione, riavvio, cancellazione e controlli fail-closed.
- Audit statico della suite `ChatHistoryStoreInstrumentedTest`: sono presenti test per cifratura AES-GCM, chiave Keystore mancante, archivio corrotto, AtomicFile backup, cancellazione senza resurrection, migrazione legacy, concorrenza e payload pendente.
- Il test di ricreazione dello store è esplicitamente limitato allo stesso processo e non viene contato come simulazione di process death.
- Nessuna build o installazione APK è stata avviata; `connectedDebugAndroidTest` resta non eseguito perché genera/installa APK e il blocco APK è ancora in vigore.
- Microfase 29 resta **In attesa di verifica**; il protocollo è preparato, ma i test strumentali e le prove su telefono non sono stati eseguiti.


## Audit e correzione archivio documenti — 24 novembre 2026
- Audit statico di `LocalDocumentRepository` ha rilevato che `list()` ignorava gli archivi illeggibili (`mapNotNull`/`runCatching`) e usava una nuova chiave Keystore in lettura. In caso di chiave mancante i documenti potevano sparire dall'interfaccia e restare irrecuperabili con una chiave appena creata.
- Corretto: la lettura usa esclusivamente la chiave Keystore già esistente; un archivio illeggibile interrompe il caricamento con errore esplicito senza cancellare o nascondere i file. Nuovi import non creano una chiave sostitutiva se esistono già archivi.
- Corretto il recupero AtomicFile: `list()` considera anche backup `.enc.bak` e legge tramite `AtomicFile.openRead()`, consentendo il ripristino del backup dopo scrittura interrotta.
- La UI carica l'archivio su dispatcher IO e mostra l'errore di recupero invece di fallire in composizione. La cancellazione verifica che il file appartenga alla directory privata e corrisponda all'ID del documento.
- Aggiunti `LocalDocumentRepositoryInstrumentedTest` per lettura cifrata, backup-only, chiave mancante, archivio corrotto e rifiuto di path esterni. Sono test Android strumentali predisposti, **non eseguiti**: nessun APK di test generato/installato.
- Backend CI [45288625663](https://github.com/damianoavvocato-star/SuperIA/actions/runs/45288625663) sul commit `78f1d9e`: SUCCESS. Android unit CI sui commit successivi e backend CI recenti sono in coda/in corso al momento dell'aggiornamento; vedere [run Android 45288717504](https://github.com/damianoavvocato-star/SuperIA/actions/runs/45288717504) e [run Backend 45288717639](https://github.com/damianoavvocato-star/SuperIA/actions/runs/45288717639).
- Microfase 30 resta **parziale/in attesa di verifica runtime**: i test strumentali e OCR/import/export reali su dispositivo non sono stati eseguiti. Microfase 29 e gate 36 invariati.


### Autorizzazione test APK temporanei e avvio collaudo microfase 29 — 24 novembre 2026
- Su esplicita autorizzazione dell'utente, revocato il divieto limitatamente alla generazione/installazione di APK debug temporanei in CI per i test strumentali. Resta vietata la build release e la distribuzione dell'APK finale prima del gate 36.
- Aggiunta ProcessRestartRecoveryInstrumentedTest: due invocazioni separate verificano scrittura e lettura della cronologia pendente, request UUID, payload immutabile e memoria progetto.
- Aggiornato .github/workflows/android-build.yml: job JVM invariato; aggiunto job con emulatore Android API 35 che esegue i test strumentali di chat/documenti, poi il test di scrittura, adb shell am force-stop e il test di recupero in una nuova invocazione.
- Commit test 3b5c43b4b48df0d3652c0863d7584da5987f4186; commit workflow 22b54c6c2c75c530004d4d80ac0011481949538a.
- Run Android sul workflow aggiornato: [45289452674](https://github.com/damianoavvocato-star/SuperIA/actions/runs/45289452674), in esecuzione al momento dell'aggiornamento. Run JVM separata [45289429271](https://github.com/damianoavvocato-star/SuperIA/actions/runs/45289429271), in esecuzione.
- Fino all'esito delle run non dichiarare superati i test strumentali. La prova su telefono fisico, Wi-Fi/rete mobile e riavvio dispositivo resta distinta e non viene simulata dall'emulatore.


## Aggiornamento CI e documentazione — 24 novembre 2026
- Allineato `docs/DEVICE_SMOKE_TEST.md`: la precedente frase che vietava ogni APK intermedio è stata sostituita con l'autorizzazione circoscritta per APK debug temporanei in CI/emulatore. Commit documentazione: `2328406f798179c70dd8d0df3b5aafc36f1793d9`.
- Run Android [45289452674](https://github.com/damianoavvocato-star/SuperIA/actions/runs/45289452674), tentativo rilanciato: job `android-unit-tests` **SUCCESS**; job `android-instrumented-tests` ancora **IN_PROGRESS** all'ultimo controllo, step emulatore/test in esecuzione. Il recupero log GitHub ha restituito 404 BlobNotFound; non è quindi disponibile il dettaglio dei test in corso.
- Non conteggiare ancora la sequenza instrumented/process-restart come superata. Microfase 29 resta aperta; microfase 30 resta in attesa di verifica runtime. Nessuna prova su telefono fisico è stata eseguita. Nessun APK release, distribuzione, deploy, provider o servizio esterno è stato attivato.


### Correzione controllo process-death CI — 24 novembre 2026
- Corretto il controllo successivo a `adb shell am force-stop`: ora verifica la presenza di un PID numerico con `grep`, evitando il parsing CRLF fragile della precedente pipeline `tr`.
- Commit: `96c867ef84ec120eeccde3794de5121bcdc37265`.
- Backend CI [45403971830](https://github.com/damianoavvocato-star/SuperIA/actions/runs/45403971830): **SUCCESS**.
- Backend CI [45403894403](https://github.com/damianoavvocato-star/SuperIA/actions/runs/45403894403): **SUCCESS**.
- Android CI [45404458992](https://github.com/damianoavvocato-star/SuperIA/actions/runs/45404458992): **IN_PROGRESS** al controllo; entrambi i job erano in preparazione Gradle, test strumentali non ancora iniziati.
- La precedente run Android [45289452674](https://github.com/damianoavvocato-star/SuperIA/actions/runs/45289452674) risulta ancora bloccata nello step emulator/test; log non disponibili (404 BlobNotFound). Non conteggiare come successo.
- Microfase 29 aperta; microfase 30 in attesa di verifica runtime; nessun test su telefono fisico, release APK o servizio esterno.


### Aggiornamento 24 novembre 2026 — prima esecuzione test strumentali 29–30
- Commit CI esaminato: `783637a9b2877bcf3ebe94b31d8aad507d1a6744`.
- Android JVM: job `android-unit-tests` **SUCCESS**.
- Emulator API 35: job `android-instrumented-tests` **FAILURE**. Il report XML indica **0 test eseguiti** e `Instrumentation run failed due to Process crashed`; non è quindi un fallimento di asserzioni e non prova né smentisce il comportamento delle classi sotto test.
- Diagnostica caricata come artifact GitHub Actions `android-instrumented-test-reports` (ID `14939369301`). Il log UTP conferma installazione dei due APK debug temporanei e crash del processo instrumentation; non contiene lo stack trace nativo/Java necessario per attribuire la causa.
- Commit `c6a7bba04e9a49a3b58045690f2cb27bc93d02e1`: il workflow ora raccoglie logcat, stato instrumentation e lista dei runner installati in caso di crash e li allega all'artifact. In attesa della nuova run per identificare la causa.
- Micro-fasi 29 e 30 **restano aperte**: nessun test strumentale è ancora stato eseguito con esito verificabile. Nessun test su telefono fisico, nessuna build release o distribuzione.


### Correzione workflow emulatore — 24 novembre 2026
- Esaminati i log completi della run Android [45483033138](https://github.com/damianoavvocato-star/SuperIA/actions/runs/45483033138): il runner emulatore si avvia correttamente, ma lo script si interrompe prima di Gradle con errore shell `Syntax error: end of file unexpected (expecting "}")` sulla definizione di funzione `run_instrumented_tests()`.
- Causa identificata: l'azione emulator-runner esegue le righe dello script tramite invocazioni shell separate; la definizione multilinea della funzione non persiste tra le invocazioni. Nessun test strumentale è stato eseguito in questa run; l'artifact contiene solo la lista instrumentation vuota.
- Corretto il workflow eliminando la funzione e rendendo ogni chiamata Gradle e la relativa raccolta diagnostica un singolo comando shell. Il controllo force-stop resta separato.
- Commit fix: `a3302498c9b460f3a334ab0d24e4e157c980d701`. Nuova run automatica da verificare.
- Android JVM: **SUCCESS**; backend: **SUCCESS**. Micro-fasi 29 e 30 restano aperte: nessuna prova strumentale completata. Nessun test su telefono fisico, nessuna build release/distribuzione e nessun servizio esterno attivato.


## Aggiornamento hosting — 24 novembre 2026
- Verificata la struttura effettiva del backend: `services/api/index.py` esporta già l'istanza FastAPI `app`; `services/api/requirements.txt` dichiara le dipendenze runtime e il test `test_vercel_entrypoint.py` controlla l'entrypoint.
- Le istruzioni ufficiali Vercel confermano che `index.py` è un entrypoint FastAPI riconosciuto; con Root Directory `services/api` non serve creare un wrapper aggiuntivo o un `vercel.json` catch-all.
- Aggiunta checklist di configurazione Preview, variabili server-side, test health/readiness, SSE, PostgreSQL e firewall nel documento `docs/VERCEL_HOBBY_PREPARATION.md`.
- Confermato da Prisma che Free prevede 200.000 operazioni/mese, 2 GB e nessuna carta; non include backup automatici e al limite le query si fermano. Non è stato creato alcun database.
- Vercel Hobby è gratuito per uso personale ma non è stata verificata la registrazione senza carta per l'account/paese dell'utente. Questo resta un passaggio manuale obbligatorio; non fare trial Pro, non inserire carta e non effettuare deploy senza verifica.
- Nessun account, progetto Vercel, database, segreto, provider AI o deployment è stato creato/attivato. Backend online e chat Android restano non operativi.
- Microfasi backend/staging non chiuse: necessarie registrazione Hobby senza carta, import Preview, PostgreSQL, segreti, firewall rate-limit pubblicato e testato, SSE end-to-end e provider gratuito reale approvato.



### Correzione preventiva ambiente Vercel — 25 novembre 2026
- Rilevamento automatico del runtime tramite `VERCEL=1` e `VERCEL_ENV`: Production viene trattato come production, Preview come staging, anche senza `SUPERIA_ENVIRONMENT` personalizzata.
- In entrambi gli ambienti il backend rifiuta SQLite e richiede `SUPERIA_DATABASE_URL` PostgreSQL; la presenza di `SUPERIA_AUTH_DB` non consente più il fallback a storage effimero.
- In locale, fuori da Vercel, resta invariata la modalità development per SQLite.
- Commit codice: `739a9a3ae5fb16e71b96eb6192ff574525b57f80`; commit test: `9b2d19065e3a0a7fbafe00d4567cbb074437d579`; commit documentazione: `20de12c2f4c74849139f48413b5d570cd96c863d`.
- Aggiunti test per Vercel Production senza configurazione custom, Preview e PostgreSQL configurato. Esito CI non ancora verificato.
- Nessun account, database, segreto, provider o deployment è stato creato. Il pairing resta disabilitato finché non è confermato il rate limit gateway effettivo.


### Rafforzamento fail-closed Vercel — 25 novembre 2026
- Revisione del controllo precedente: la variabile di piattaforma `VERCEL=1` ora prevale sempre su `SUPERIA_ENVIRONMENT`, così un valore custom `development` non può riabilitare SQLite in Preview/Production.
- Aggiunti test specifici per downgrade tentato sia in Production sia in Preview.
- Commit logica: `b290eb875dfb633acbb67393590fd76924c3fba0`; commit test: `c30e5ff5c076ba66b5d0a8412ddfc2185d446156`.
- Stato CI non verificabile tramite i controlli disponibili al momento; non dichiarare i test superati finché GitHub Actions non mostra un'esecuzione completata.


### Isolamento dei test Vercel — 25 novembre 2026
- Il fixture helper dei test rimuove anche `VERCEL` e `VERCEL_ENV` prima di impostare i valori specifici di ciascun test, evitando dipendenze dall'ambiente del runner.
- Commit: `2c7882ada509b686174cbfcacf2ef7bb20e23902`. Esito CI non ancora disponibile tramite i controlli consultabili.


### Hardening stato router su Vercel — 25 novembre 2026
- Audit ha rilevato che `FreeOnlyRouter` determinava l'ambiente solo da `SUPERIA_ENVIRONMENT`: una variabile custom `development` avrebbe potuto consentire `SUPERIA_ROUTER_STATE_DB=/tmp/...` anche su Vercel.
- Corretto: `VERCEL=1` prevale sempre; Preview è staging e Production è production. PostgreSQL è richiesto anche per lo stato del router; nessun fallback SQLite temporaneo in quei runtime.
- Test aggiunti: Preview/Production senza PostgreSQL e Production con override development ma stato router SQLite vengono rifiutati.
- Codice: `ca5a7e9c6b1a575e370ba3c332a72358e441a725`; test: `e44d38af7535778664ab615e943b7ad819d3077e`. CI da verificare.


### Verifica backend — idempotenza concorrente e hardening SSE — 25 novembre 2026
- Run Backend tests [45650079235](https://github.com/damianoavvocato-star/SuperIA/actions/runs/45650079235): **SUCCESS**. La suite completa ha verificato il claim concorrente: due chiamate simultanee con lo stesso dispositivo/ID producono un solo lease `claimed` e un risultato `processing`.
- Correzione del test introdotta nel commit `e3cea74238fb2b11e250f45175f2fc0092033406`; non sono stati modificati i vincoli di produzione.
- Hardening SSE: commit codice `0446d0dcdfc2c2f009fd1fb8ac465e25994a8c83`; commit test `b137a8601bfd4b1cd394a485719253900876e7ea`.
- Il backend ora accetta soltanto i nomi evento `delta` e `done`; un evento provider non previsto viene trattato come errore retryable. Dopo `done` interrompe il consumo dello stream e chiude l'iteratore, senza elaborare eventi successivi.
- Run Backend tests [45687252959](https://github.com/damianoavvocato-star/SuperIA/actions/runs/45687252959): **SUCCESS**, inclusi i test contro event injection e dati successivi a `done`.
- Questi risultati validano la suite backend in CI, non il provider AI reale, il deploy HTTPS, il database persistente di produzione, il pairing protetto da WAF o l'esperienza Android end-to-end.
- Micro-fase 36 resta **bloccata** dai prerequisiti esterni già elencati. Microfasi Android 29–30 restano aperte per le verifiche strumentali/device non completate. Nessun APK release, provider, hosting o database esterno attivato.



### Correzione fixture SSE e verifica cancellazione stream — 25 novembre 2026
- Il test anti-iniezione SSE è stato corretto per includere un vero carattere di nuova riga nel valore evento; Backend tests [45687491112](https://github.com/damianoavvocato-star/SuperIA/actions/runs/45687491112): **SUCCESS**, suite completa superata.
- Precisazione sull'idempotenza: `test_stream_request_id_rejects_an_already_processing_duplicate` prepara un claim già in stato `processing` e verifica il rifiuto HTTP 409; separatamente, `test_concurrent_claims_only_grant_one_lease` usa `Barrier` e `ThreadPoolExecutor` per avviare due claim simultanei e verifica un solo lease `claimed` e l'altro `processing`. Il test di race reale è presente nel commit `e3cea74238fb2b11e250f45175f2fc0092033406` e nella suite Backend tests [45650079235](https://github.com/damianoavvocato-star/SuperIA): **SUCCESS**.
- Aggiunto `test_cancelled_chat_stream_releases_lease_and_closes_provider`: consuma un delta, simula la cancellazione del client durante l'attesa del provider e verifica chiusura dell'iteratore e rilascio del lease allo stato `failed`. Commit test: `e82ec2fb5e5b727c9f97f2bbe8ddda976b79acb8`; commit di chiarimento asserzioni: `8ae3322f7a5a91c927b487a661cd4062d6132aab`.
- La verifica CI del nuovo test di cancellazione è in attesa di un riscontro GitHub Actions consultabile; non dichiarare il test superato fino al completamento del workflow.
- I test backend in CI non dimostrano ancora pairing pubblico, provider AI reale, PostgreSQL di produzione, deploy HTTPS o chat Android end-to-end. Gate 36 resta bloccato dai prerequisiti esterni; microfasi Android 29–30 restano aperte per i test strumentali non completati. Nessun APK release, servizio esterno, database o provider è stato attivato.

- Estensione successiva del test di cancellazione: dopo aver verificato `failed` e chiusura dell'iteratore, il test prova a reclamare immediatamente lo stesso `request_id` con lo stesso payload e verifica un nuovo lease. Commit: `5c228d2a392335b7d45fcfeb8662dd9d300e2d88`. Il wrapper GitHub disponibile non espone l'elenco completo dei workflow push; lo stato CI di questo commit non è stato quindi confermato e resta da verificare dalla pagina Actions.


## Nuova funzionalità approvata — chat multiple, progetti separati e cancellazione completa — 25 novembre 2026
- L'utente ha approvato la possibilità di creare più chat/progetti indipendenti, passare da un progetto all'altro e conservare separatamente cronologia, memoria, documenti e file.
- Requisito di eliminazione: cancellare definitivamente i dati della chat e gli output attribuiti ad essa, incluse copie private dell'app e copie esportate nella Galleria quando Android consente la rimozione.
- Specifica dettagliata aggiunta in `docs/MULTI_CHAT_PROJECTS_AND_DELETION_PLAN.md` (commit `0a2d38de32cf2cdc701d81e4dd920d09939eb7bc`).
- Vincoli Android: le copie in MediaStore create da SuperIA saranno tracciate per chat; se il sistema richiede consenso, la cancellazione attende il dialogo Android. Non si eliminano file preesistenti/importati o copie esterne non più controllabili; gli esiti parziali devono essere espliciti.
- Audit iniziale: l'archivio corrente `ChatHistoryStore` conserva una sola cronologia cifrata e una memoria progetto globale; `LocalDocumentRepository` conserva documenti in un archivio privato condiviso. Non esiste ancora un'associazione per chat ID sufficiente per cancellare selettivamente.
- Stato: **specifica approvata, implementazione da avviare**. Prossimo passo: audit completo delle dipendenze di persistenza/UI, poi modello multi-chat cifrato con migrazione legacy atomica. Nessun test nuovo eseguito, nessun APK, deploy, provider o servizio esterno attivato.


### Audit iniziale multi-chat e cancellazione — 25 novembre 2026
- Verificati staticamente `ChatHistoryStore.kt`, `AssistantChatPanel.kt`, `LocalDocumentRepository.kt` e `MainActivity.kt`.
- Confermato: una sola cronologia cifrata `conversation_history.enc`, una sola memoria globale `project_memory.enc`, documenti condivisi in `filesDir/documents`, UI senza elenco conversazioni né ID chat.
- Il pulsante attuale `Svuota` elimina soltanto la cronologia globale, non è ancora una cancellazione completa chat/progetto.
- L'import documenti conserva una copia cifrata globale e la UI la rende consultabile nelle chat successive; non attribuire retroattivamente tali file a una nuova chat né cancellarli automaticamente.
- L'esportazione TXT usa un URI scelto dall'utente e non è attualmente tracciata; non dichiarare che SuperIA possa cancellare copie esterne già esportate.
- Audit dettagliato: `docs/MULTI_CHAT_INITIAL_AUDIT_2026-11-25.md` (commit `0d1b7036856f204ed3bec9a0782940c67ec3ed94`).
- Prossimo step implementativo: progettare/aggiungere archivio cifrato multi-chat con migrazione legacy atomica, preservando memoria e richieste pendenti. Nessuna modifica runtime né test sono stati eseguiti in questo audit.
# Registro operativo delle fasi — SuperIA

Aggiornato: 25 novembre 2026
Ambito: esclusivamente il repository SuperIA. Questo registro separa codice presente, test CI, collaudo reale e rilascio.

## Regole inderogabili
- SuperIA deve restare gratuita: niente pagamenti, carte, ricariche, acquisti, overage fatturabili o fallback a pagamento.
- I crediti gratuiti dei provider sono ammessi anche se espressi in valuta o token; quando terminano si passa a un provider gratuito approvato oppure si interrompe il servizio senza addebiti.
- Non creare account multipli né ruotare chiavi per aggirare i termini dei fornitori.
- Le chiavi dei provider restano esclusivamente sul backend.
- Inferenza AI esclusivamente online. Gemma/LiteRT-LM e il runtime locale sono stati rimossi dal progetto Android.
- Cronologia e memoria di progetto restano cifrate localmente; al backend si invia soltanto il contesto necessario.
- SuperIA resta indipendente da Editore Foto e Video IA e Imperium_Italia.
- Nota storica: il 24 novembre 2026 era stata autorizzata un'eccezione limitata per APK debug temporanei in CI; tale eccezione è stata revocata il 30 novembre e non è più valida.

## Stato generale verificato
- Repository: https://github.com/damianoavvocato-star/SuperIA, branch predefinito main.
- Android: client HTTPS, chat, pairing individuale, token cifrato tramite Android Keystore, cronologia cifrata, memoria di progetto, ricostruzione del contesto e funzioni documentali presenti nel codice.
- Backend: prototipo FastAPI, autenticazione per dispositivo, pairing, revoca, endpoint chat e stato provider; non è pubblicato in produzione.
- Provider: router free-only presente, provider disabilitati per default; nessun provider di produzione è stato attivato o verificato su account reale.
- Hosting e database: nessun servizio di produzione creato o collegato; i candidati gratuiti restano da verificare prima della registrazione.
- CI Android: workflow con job JVM testDebugUnitTest e job strumentale su emulatore API 35. Il secondo può assemblare/installare soltanto APK debug temporanei non firmati per prove; non carica né distribuisce APK.
- Non dichiarare un esito CI successivo a tale modifica senza una run verificata. Nessun APK va prodotto durante il completamento della chat online.

## Stato delle 16 fasi

| Fase | Ambito | Stato attuale | Lavoro residuo / criterio di chiusura |
|---|---|---|---|
| 0 | Inventario e progettazione | Documentazione presente, audit incompleto | Verificare individualmente le 182 IA: termini, licenze, prezzi, disponibilità, API e alternative; il catalogo non equivale a integrazione. |
| 1 | Fondamenta Android e connessioni | Parziale | Completare configurazione, pairing/connessione reali, gestione dispositivi e test su hardware. Il pairing backend richiede rate limiting IP effettivo sul gateway/WAF. |
| 2 | Motore AI e chat | Parziale, online-only | Completare e collaudare conversazione multi-turno, streaming, errori, retry, failover, quota esaurita, continuità del contesto e ripresa dopo riavvio. |
| 3 | Documenti e conoscenza | Primo incremento presente | Test pratici PDF/DOCX/TXT/CSV, OCR, archivio cifrato, recupero, citazioni e limiti; migliorare retrieval dove necessario. |
| 4 | Ricerca, navigazione e traduzione | Non integrata nell'app | Ricerca web esplicita, analisi link, estrazione contenuti, traduzione e citazioni. |
| 5 | Immagini e grafica | Non implementata | Pipeline generazione/modifica, OCR immagini e verifica licenze/costi. |
| 6 | Video | Non implementata | Import, montaggio, sottotitoli, trascrizione, traduzione e rendering. |
| 7 | Audio, voce e musica | Non implementata | STT/TTS, pulizia, doppiaggio e gestione dei diritti/consensi. |
| 8 | Programmazione e GitHub | Non integrata come funzione prodotto | Agente coding controllato, diff, branch, commit, issue/PR e test con approvazioni. |
| 9 | Produttività e dati | Non implementata | Documenti, fogli, presentazioni, CSV, formule, grafici e database. |
| 10 | Agenti e automazioni | Non implementata | Workflow multi-step, pianificazione, ripresa, audit e conferme per azioni sensibili. |
| 11 | Aree professionali | Non implementata | Moduli specialistici con fonti, limiti e verifiche specifiche. |
| 12 | Ecosistema modelli/componenti | Registry documentale | Gestione operativa di componenti, versioni, dipendenze, licenze e compatibilità. |
| 13 | App unica e interfacce | UI Android di base | Completare interfaccia unificata, conversazione persistente, progetti, accessibilità e gestione dispositivi. |
| 14 | Privacy e sicurezza | Protezioni parziali | Threat model, rate limiting, retention, export/cancellazione, isolamento, minimizzazione log e test di sicurezza. |
| 15 | Collaudo e distribuzione | Non chiusa; APK bloccato | Test unitari/integrati, prove su telefoni reali, sicurezza, prestazioni e verifica online end-to-end. Solo dopo autorizzare l'unica build APK definitiva. |

## Chat online: checklist obbligatoria prima dell'APK
1. Backend HTTPS pubblicato su hosting gratuito verificato, senza carta, pagamenti o overage.
2. Database persistente configurato e verificato; niente stato di produzione su filesystem temporanei come /tmp.
3. Rate limiting IP reale sul gateway/WAF prima di abilitare il pairing pubblico.
4. Pairing individuale, token cifrato sul dispositivo, hash lato server, scadenza e revoca testati.
5. Almeno un provider AI gratuito verificato su account reale; chiavi solo server-side.
6. Rotazione tra provider gratuiti con cooldown, hard-stop e nessun fallback a pagamento.
7. Streaming della risposta, timeout, errori HTTP, retry e ripresa delle richieste interrotte verificati.
8. Conversazione multi-turno con cronologia, memoria e documenti; contesto pertinente senza inviare tutta la cronologia.
9. Quota esaurita, provider indisponibile, rete assente, riavvio backend e database testati.
10. Privacy: minimizzazione dati/log, retention, revoca dispositivo, export/cancellazione e segreti verificati.
11. Test end-to-end completati su backend e dispositivi Android reali.
12. Documentazione aggiornata e tutti i gate superati.

Finché anche un solo punto obbligatorio resta aperto, non generare né distribuire l'APK definitivo. Non sono consentiti APK debug, release o distribuzione prima del completamento della chat online.

## Sicurezza del backend
- SUPERIA_PAIRING_EDGE_RATE_LIMIT_CONFIRMED=true è soltanto un gate di configurazione: non implementa il rate limiting. Non abilitarlo in produzione finché la protezione effettiva non è configurata e provata sul gateway/WAF.
- /health verifica la disponibilità del processo, non quella dei provider o la piena operatività.
- Il backend non deve esporre chiavi, token o dettagli sensibili di configurazione.
- PostgreSQL persistente è necessario per lo stato condiviso di produzione; SQLite su /tmp è ammesso soltanto per test/sviluppo.
- Non attivare provider o servizi hosting finché gratuità, assenza di carta, assenza di billing automatico e hard-stop non sono verificati.

## Criteri di aggiornamento
- Registrare commit, run CI, test report e dispositivo per ogni verifica.
- Distinguere sempre codice presente, test CI superato, test reale superato e funzione pronta.
- Non attribuire percentuali globali arbitrarie alle fasi.
- Non dichiarare un servizio online operativo finché non è pubblicato e testato.
- Non generare APK release né distribuire build. Le precedenti autorizzazioni per APK debug temporanei sono revocate dal 30 novembre 2026.

## Aggiornamento 21 novembre 2026 — streaming chat
- Backend: endpoint SSE autenticato `/api/v1/chat/stream` aggiunto.
- Router: parsing dei delta OpenAI-compatible; failover limitato alla fase precedente al primo token; niente cambio silenzioso dopo output parziale.
- Android: client SSE e aggiornamento progressivo della risposta nella chat unica; salvataggio del testo parziale in caso di errore.
- Test: aggiunti test backend e Android. Esito CI ancora non verificato; test end-to-end con provider reale, cancellazione di rete e ripresa completa restano aperti.
- Questa funzione è quindi **implementata a livello iniziale, non ancora validata**. Non sblocca la generazione dell'APK.

- Ulteriore protezione Android: la cancellazione della coroutine chiude la connessione HTTP sottostante; aggiunto test backend che impedisce il failover dopo l'emissione di un frammento.

- Il comando di ripresa conserva nella cronologia il testo parziale già mostrato, ma lo esclude dal contesto della nuova generazione per evitare che venga ripetuto come risposta completa.


- Persistenza durante lo streaming: Android salva snapshot cifrati della conversazione a intervalli limitati (circa 900 ms), con scritture serializzate e controllo versione per impedire che uno snapshot più vecchio sovrascriva uno più recente. Al termine viene forzato un salvataggio completo; in caso di errore/cancellazione resta attivo il salvataggio di recupero già esistente.
- Limite noto: il server non dispone ancora di un registro persistente di idempotenza per richiesta. Un retry dopo perdita della connessione può quindi avviare una nuova generazione, non riprendere quella precedente. Non dichiarare garantita l'esecuzione exactly-once finché request ID, stato e risposta non sono registrati atomicamente nel database persistente condiviso.


## Aggiornamento — identificativi e deduplicazione richieste chat
- Ogni nuovo messaggio Android riceve un UUID stabile, conservato insieme al messaggio nell'archivio cifrato. Il retry riutilizza lo stesso UUID; se recupera una vecchia richiesta senza ID, assegna e salva l'ID prima di inviare.
- Il backend associa ogni richiesta all'ID dispositivo autenticato e salva hash del payload, stato e risposta completata nel database condiviso configurato. La stessa coppia dispositivo/ID con payload differente viene rifiutata (HTTP 409); una richiesta già in elaborazione viene rifiutata (HTTP 409); una richiesta completata viene riprodotta dal registro senza invocare nuovamente il provider.
- Gli errori prima del completamento rendono la richiesta riprovabile; i record in elaborazione hanno una lease di 30 minuti e il recupero della lease usa un aggiornamento condizionale atomico.
- Test backend aggiunti per replay senza seconda chiamata al provider, conflitto di payload e isolamento tra dispositivi. Esito CI non ancora verificato.
- Limite distribuito: questa protezione evita la duplicazione dopo che la risposta completata è stata registrata e blocca i duplicati durante l'elaborazione. Non può garantire exactly-once nel caso estremo in cui il provider abbia già generato la risposta ma il processo server si interrompa prima di registrarla nel database. La ripresa dello stream non riparte dal token interrotto: ritenta la richiesta con lo stesso ID.
- Il registro usa lo stesso database configurato per l'autenticazione. Per produzione deve essere PostgreSQL persistente e condiviso tra tutte le istanze; SQLite locale resta soltanto per sviluppo/test.

- Privacy del registro richieste: le risposte salvate per il replay sono cifrate lato applicazione con AES-256-GCM. Il backend richiede il segreto stabile `SUPERIA_CHAT_IDEMPOTENCY_KEY`; deve essere generato casualmente, custodito solo nel secret manager del backend e condiviso tra le istanze. Non inserirlo nell'app Android, nel repository o nei log. Se manca, l'endpoint con request ID fallisce chiuso con HTTP 503. La rotazione della chiave richiede una procedura di ricifratura dei record esistenti, altrimenti il replay dei record precedenti non sarà decifrabile.

- È stato aggiunto anche un test d'integrazione PostgreSQL che verifica claim, rifiuto del duplicato in elaborazione, completamento e replay della risposta decifrata; il workflow backend dispone già di un servizio PostgreSQL effimero. Il risultato della nuova run CI non è ancora verificabile da qui.


### Aggiornamento — fencing delle richieste chat
- Ogni claim nuovo, recupero di lease scaduta o retry di richiesta fallita assegna un token di proprietà distinto.
- Le operazioni di rinnovo, completamento e fallimento richiedono il token corrente; un worker precedente non può modificare lo stato dopo che un altro worker ha recuperato la richiesta.
- Migrazione compatibile del registro esistente: aggiunta della colonna lease_token sia per SQLite sia per PostgreSQL, senza cancellare risposte cifrate.
- Corretto il primo inserimento: se l'INSERT crea il record, claim_chat_request restituisce immediatamente claimed. Il duplicato simultaneo resta processing.
- Test aggiunti per proprietario precedente, token nuovo, completamento protetto e migrazione di un database SQLite preesistente.
- Stato: codice e test aggiunti al repository; esecuzione CI e verifica PostgreSQL reale ancora non confermate. Non dichiarare la funzione validata end-to-end.


### Verifica CI — 23 novembre 2026
- GitHub Actions Backend tests, run **577**, commit `036a2be916c7828be6c492d43b6b37fcc1dcacd3`: **success**.
- Esito: **60 test superati**, 1 warning, nessun test fallito.
- La run comprende il test PostgreSQL del registro richieste e i test backend di streaming, deduplicazione, recupero lease e fencing token.
- Il precedente run 576 aveva 59 test superati e un test router fallito per newline letterali errati nel fixture SSE; fixture corretto e run 577 superata.
- Questa è una verifica CI backend, non un collaudo end-to-end con provider reale o dispositivo Android. Il blocco APK resta attivo.

### Verifica Android — ripresa dopo chiusura/riapertura
- Aggiunti due test strumentali per l'archivio cifrato: il primo ricrea ChatHistoryStore e verifica che una richiesta pendente conservi lo stesso requestId; il secondo verifica la compatibilità con una vecchia richiesta pendente senza requestId e la sua successiva migrazione.
- Commit test: `978c82fe5b4f9f252abc462bd2925e4f5a7d162e`.
- Stato: test aggiunti, **non eseguiti**. Il workflow corrente esegue test unitari Android e non avvia test strumentali sul dispositivo/emulatore. Serve un successivo collaudo Android dedicato, senza produrre o distribuire APK intermedi.
- La ripresa manuale resta necessaria dopo la riapertura; l'app non riparte automaticamente a generare per evitare invii inattesi e duplicazioni.
- Nessun APK generato.

### Miglioramento ripresa rete e diagnostica errori HTTP — 23 novembre 2026
- Il client Android valida localmente che il requestId dello streaming sia un UUID prima di aprire la connessione, evitando richieste che il backend rifiuterebbe.
- Aggiunta diagnostica specifica per HTTP 401 (riassociazione), 409 (richiesta già in elaborazione/conflitto), 429 (attendere il limite) e 5xx/503 (indisponibilità temporanea e provider gratuiti non pronti).
- L'interfaccia mantiene la richiesta pendente e il testo parziale in cronologia cifrata in caso di errore; il recupero continua a usare lo stesso requestId.
- Aggiunto test unitario per rifiutare un requestId malformato prima di aprire la rete.
- Commit codice: `d59a7f462766c71b2899e2e9da2af6378128fdda`; commit test: `8ca78906102ae74b4612d1d7e1cc5ea51a789ff1`.
- Stato: modifiche e test aggiunti; CI Android non verificata per questi commit. Non è stato eseguito un test end-to-end con rete intermittente e provider reale.
- Nessun APK generato o distribuito.


## Aggiornamento 23 novembre 2026 — heartbeat SSE
- Backend: lo stream chat invia commenti SSE `: keep-alive` ogni 15 secondi mentre il provider non produce nuovi eventi; i commenti non diventano delta e non modificano la risposta visualizzata.
- Durante l'attesa viene rinnovata anche la lease della richiesta idempotente, evitando che una generazione lenta venga recuperata da un secondo worker solo perché non ha ancora prodotto token.
- La lettura asincrona del provider resta pendente tra gli heartbeat; alla chiusura/cancellazione dello stream il task pendente viene cancellato e l'iteratore viene chiuso.
- Aggiunto test backend con provider simulato lento: verifica heartbeat, delta finale, evento done e singola invocazione del provider.
- Esito CI da verificare; il test non è dichiarato superato finché GitHub Actions non termina con successo.
- Nessun APK generato. Hosting, provider reale, PostgreSQL di produzione e collaudo su telefono restano non configurati/non verificati.

### Fase 1 — hardening test client Android (23 novembre 2026)
- Estesa la suite OnlineAssistantClientTest con verifiche pre-rete per lo streaming: rifiuto di endpoint HTTPS contenenti query string, credenziali nell'URL o frammenti, e rifiuto di prompt vuoti.
- Commit test: 045a619b092d93b4da8f132ae3f6479b0f45cc96.
- La modifica al percorso android/** attiva il workflow Android unit tests su push a main; l'esito deve essere controllato prima di considerare verificata la suite.
- La Fase 1 resta aperta: pairing e connessione su backend HTTPS pubblicato, rate limiting effettivo sul gateway/WAF e prova su dispositivo fisico non sono ancora eseguibili perché l'infrastruttura di produzione non è stata configurata. Nessun APK creato.


## Piano dettagliato in 50 micro-fasi — 23 novembre 2026

Il lavoro operativo viene ora suddiviso in 50 micro-fasi numerate, ognuna con criterio di accettazione, stato iniziale e dipendenze. Consultare [docs/MASTER_MICRO_PHASE_PLAN.md](MASTER_MICRO_PHASE_PLAN.md). Le 16 fasi macro restano la mappa generale; le 50 micro-fasi sono l'unità di esecuzione e verifica. Si procede una micro-fase alla volta. Il gate chat online è la micro-fase 36; il blocco APK resta attivo fino al suo superamento e alla verifica completa dei requisiti.

Audit repository del 23 novembre 2026: è presente soltanto il branch `main`; la ricerca pull request non ha restituito PR nel repository. Non sono stati creati rami aggiuntivi.


## Micro-fase 01 completata — 23 novembre 2026

Inventario verificato: 182 record numerati da 1 a 182. La policy online-only è stata applicata all'audit strutturato; 16 riferimenti a inferenza LLM locale sono stati sostituiti e i documenti/matrice storici sono stati marcati come superati dove in conflitto. Il registro componenti marca Ollama e llama.cpp come non integrabili per inferenza. Questo completamento è documentale e strutturale: non certifica termini, prezzi, quote, licenze, provider o hardware dei servizi nominati. L'audit dei provider effettivamente candidati resta nella micro-fase 19.

Commit di riferimento: audit `c3815b8`, matrice `585a2c9`, analisi `08cdd38`, registro `cea44df`.


## Micro-fase 02 completata — 23 novembre 2026

Consolidata la policy online-only: le proposte local-first/local LLM presenti in ROADMAP, decisioni Fase 0 e architettura Android sono marcate come storiche; il registro modelli locali è disattivato come fonte di candidati per l'inferenza corrente. Nessun modello locale deve essere scaricato o integrato. Le elaborazioni non-LLM locali restano valutabili. Verifica documentale, non runtime.


## Micro-fase 03 completata — 23 novembre 2026

Audit statico repository/branch/cronologia/workflow/documenti registrato in [REPOSITORY_AUDIT_2026-11-23.md](REPOSITORY_AUDIT_2026-11-23.md). Branch unico `main`, zero PR. README allineati a SSE; documentazione legacy su token condiviso e prototipo web marcata storica; registry Android online-only. I residui legacy web/Ollama e route non-streaming sono documentati ma non cancellati senza micro-fase specifica e test. Backend CI run 605 SUCCESS sul commit precedente a questo audit; non è CI Android né E2E.


## Allineamento al piano 50 micro-fasi — 23 novembre 2026
Il presente tracker contiene anche una vista macro storica delle 16 fasi. Per la sequenza operativa corrente e lo stato delle singole unità fa fede [MASTER_MICRO_PHASE_PLAN.md](MASTER_MICRO_PHASE_PLAN.md). Stato micro-fasi: 01 Completata; 02 Completata; 03 Completata; 04 Completata; 05–50 secondo gli stati registrati nel piano. La dicitura nelle sezioni macro che riporta streaming o client come mancanti va letta come fotografia storica: il client Android usa POST /api/v1/chat/stream e il backend ha il primo percorso SSE, ma la verifica E2E con provider reale resta aperta.

Ultima evidenza CI backend registrata nell'audit del 23 novembre: run 605 SUCCESS sul commit d168e0b2660fedf6a4fd5a3b3c6923e2fcdcee72. Questo esito riguarda la suite backend PostgreSQL e non dimostra un deploy pubblico, un provider reale o un test Android. Nessun APK è stato generato.


### Esito micro-fase 04 — 23 novembre 2026
- README, ROADMAP, PHASE0_DECISIONS e PHASE_TRACKER aggiornati con la prevalenza del piano da 50 micro-fasi e lo stato reale della chat online.
- Le decisioni obsolete del verbale Fase 0 sono esplicitamente archiviate come storiche; la guida backend con token condiviso resta non operativa.
- I README Android e principale sono stati ricontrollati: pairing individuale, SSE, cifratura, limiti di rilascio e blocco APK sono coerenti.
- Verifica: riletti i file aggiornati da GitHub; nessun test runtime necessario per modifiche solo documentali.
- Limite: la coerenza documentale non certifica hosting, provider o chat E2E.


## Gruppo 01–07 — avanzamento autonomo (23 novembre 2026)

### Micro-fase 05 — Completata
Audit statico del client Android: [ANDROID_CLIENT_AUDIT_2026-11-23.md](ANDROID_CLIENT_AUDIT_2026-11-23.md). Verificati HTTPS, pairing, token cifrato, SSE, request ID, cancellazione, storage cifrato, memoria e limiti prompt. Resta rilevato il metodo legacy non-streaming `send()`, da rimuovere solo dopo ricerca riferimenti e test mirati. Nessun APK.

### Micro-fase 06 — Completata
GitHub Actions Android unit tests, run 222 (ID `45091390966`), commit `739f585b168b24bc817ab0cbcc49babc799ad392`: SUCCESS. Log: `gradle --no-daemon testDebugUnitTest`, task `:app:testDebugUnitTest`, BUILD SUCCESSFUL in 28s. Job esegue checkout, JDK 17, Gradle e test unitari; nessun task assemble/sign/upload APK. Evidenza CI del commit indicato; non è un test su dispositivo fisico.

### Micro-fase 07 — Completata
GitHub Actions Backend tests, run 577 (ID `45089445756`), commit `036a2be916c7828be6c492d43b6b37fcc1dcacd3`: job PostgreSQL SUCCESS; log pytest **60 passed, 1 warning in 1.31s**. Tutti gli step del job hanno conclusione success. Questa è baseline backend automatica, non test E2E con provider reale.

- Micro-fase 06 chiusa con evidenza run Android 222, job SUCCESS, comando unit-test only; nessun APK prodotto.


## Micro-fase 08 — Completata (23 novembre 2026)
Aggiunta validazione fail-closed della configurazione provider in `services/api/app/providers/free_router.py`; test per modalità globale, attestazioni, credenziali parziali, allowlist, OpenRouter e Cloudflare. Rapporto: [BACKEND_CONFIG_VALIDATION_2026-11-23.md](BACKEND_CONFIG_VALIDATION_2026-11-23.md). GitHub Actions Backend tests run 634, commit `a526d3fb69af368a16fe9a3120b7000eed6822e7`: **SUCCESS, 68 passed, 1 warning** con PostgreSQL. Le condizioni contrattuali/account reali non sono certificate dal codice e restano da verificare nella fase provider 19. Nessun APK.


## Micro-fase 09 — Completata (23 novembre 2026)
Verificati token casuali per dispositivo, hash SHA-256 lato server, UUID, TTL 90 giorni, scadenza, revoca selettiva e isolamento tra dispositivi. Test aggiunti e CI backend run 638 SUCCESS: **70 passed, 1 warning** con PostgreSQL. Rapporto: [DEVICE_AUTH_VALIDATION_2026-11-23.md](DEVICE_AUTH_VALIDATION_2026-11-23.md).

## Micro-fase 10 — In corso (23 novembre 2026)
Aggiunti test pairing per segreto server mancante, input fuori range e risposta contenente esclusivamente credenziali individuali. CI run successiva in attesa. Il flag `SUPERIA_PAIRING_EDGE_RATE_LIMIT_CONFIRMED` resta un gate e non prova il rate limiting effettivo; la protezione edge sarà verificata nella micro-fase 12. Nessun APK.


## Micro-fase 10 — Completata (23 novembre 2026)
Pairing server-side verificato: codice segreto con `hmac.compare_digest`, gate fail-closed, vincoli input, token individuale e risposta minimale. Test aggiunti. Backend CI run 639 SUCCESS: **76 passed, 1 warning**. Rapporto: [PAIRING_SECURITY_VALIDATION_2026-11-23.md](PAIRING_SECURITY_VALIDATION_2026-11-23.md). Attenzione: il flag edge non implementa il rate limiting IP; la fase 12 resta obbligatoria prima dell'esposizione pubblica.


## Micro-fase 11 — In corso (23 novembre 2026)
Aggiunti rinnovo token individuale (nuovo token, stesso device ID, vecchio token invalidato) e revoca self-service autenticata. Rotazione protetta da compare-and-swap sul token hash attuale per evitare gare tra richieste concorrenti. Android aggiunge pulsanti per rinnovare e revocare sul server; l'endpoint associato è mantenuto separato dal campo modificabile, così il Bearer token non viene inoltrato a un host digitato successivamente. Test backend e Android in esecuzione. Non segnare completata finché le run finali non sono SUCCESS. Nessun APK.


## Micro-fase 11 — Completata (23 novembre 2026)
Aggiunti rinnovo token compare-and-swap (stesso device ID, token precedente invalidato) e revoca self-service autenticata. Android integra rinnovo e revoca remota; l'endpoint associato è fissato per non inoltrare il Bearer token a un host modificato. CI backend run 661 SUCCESS: **83 passed, 1 warning**; Android run 229 SUCCESS, testDebugUnitTest, BUILD SUCCESSFUL in 36s. Rapporto: [DEVICE_TOKEN_LIFECYCLE_2026-11-23.md](DEVICE_TOKEN_LIFECYCLE_2026-11-23.md). Test su dispositivo reale ancora da svolgere alla fase 35. Nessun APK.


## Micro-fase 12 — Bloccata da dipendenza esterna (23 novembre 2026)
Preparata la regola candidata Cloudflare WAF Free: path `/api/v1/device/pair`, conteggio IP, 5 richieste/10s, block per 10s. Nessuna zone/dominio autorizzato né deploy pubblico; la documentazione Cloudflare segnala ritardo dei contatori. Il flag edge resta false. Rapporto: [EDGE_RATE_LIMIT_PREPARATION_2026-11-23.md](EDGE_RATE_LIMIT_PREPARATION_2026-11-23.md).

## Micro-fase 13 — Completata (selezione staging, non provisioning)
Selezionati Render Free Web Service (staging only) e Aiven PostgreSQL Free (test data only). EthioDeploy escluso per overage wallet; Render Postgres escluso per scadenza 30 giorni. Limiti e fonti: [FREE_STAGING_HOST_SELECTION_2026-11-23.md](FREE_STAGING_HOST_SELECTION_2026-11-23.md). Nessun account o servizio creato.

## Micro-fase 14 — Bloccata da autorizzazione esterna
Preparato `render.yaml` con piano Free, Frankfurt, autoDeploy false, health check, provider AI e pairing disabilitati; segreti solo variabili non sincronizzate nel repository. Guida: [RENDER_STAGING_DEPLOY_GUIDE.md](RENDER_STAGING_DEPLOY_GUIDE.md). Per collegare account Render/Aiven e autorizzare GitHub App serve consenso esplicito. Nessun deploy eseguito.


## Micro-fase 15 — Bloccata da provisioning esterno
Il codice ora rifiuta SQLite e filesystem temporanei in staging/production e richiede PostgreSQL condiviso per auth e router state. CI run 678: **95 passed, 1 warning**. Database esterno non creato; consenso e provisioning Aiven ancora necessari.

## Micro-fase 16 — Completata
Migrazione SQLite/PostgreSQL verificata con conteggi, digest SHA-256, destinazione non vuota, schema errato, rollback completo e sorgente senza provider_state. CI run 680: **99 passed, 1 warning** con PostgreSQL. Rapporto: [DATABASE_PERSISTENCE_AND_MIGRATION_2026-11-23.md](DATABASE_PERSISTENCE_AND_MIGRATION_2026-11-23.md).

## Micro-fase 17 — In corso
Esteso `.gitignore` per .env e segreti; aggiunto template `services/api/.env.example` senza credenziali reali e con provider disabilitati; test di redazione delle API key nelle diagnostiche. Ricerca pattern segreti noti senza match. CI finale da verificare; secret manager reale richiede deploy/consenso esterno.


## Micro-fase 17 — Bloccata da dipendenza esterna (23 novembre 2026)
Completata igiene repository: `.gitignore` esteso, template `services/api/.env.example` senza segreti, provider disabilitati, test che impedisce API key nelle diagnostiche; code search pattern segreti senza match. CI run 683: **100 passed, 1 warning**. Secret manager e rotazione produzione non configurabili senza deploy autorizzato. Rapporto: [SECRET_MANAGEMENT_BASELINE_2026-11-23.md](SECRET_MANAGEMENT_BASELINE_2026-11-23.md).


## Micro-fase 18 — Completata (23 novembre 2026)
Aggiunto `GET /api/v1/readiness` admin-only con stati sintetici process/database/device-auth/provider e nessun segreto in risposta. `/health` resta process-only. CI backend run 691: **102 passed, 1 warning**. Rapporto: [READINESS_DIAGNOSTICS_2026-11-23.md](READINESS_DIAGNOSTICS_2026-11-23.md).
Test di regressione aggiuntivo: richieste readiness senza token o con token amministrativo errato devono restituire 401 senza esporre il segreto. Backend CI run 760 sul commit `53c9a18b1f9c7f833e453c8b30560b28d4a6be40`: **SUCCESS, 116 passed, 1 warning in 1.49s**.


## Micro-fase 19 — Bloccata da verifica account-level
Audit pubblico provider aggiornato: Groq/Cloudflare candidati condizionati; OpenRouter e Gemini non approvati per chat privata; SambaNova escluso. Aggiunta attestazione `DATA_POLICY_APPROVED`, SambaNova rimosso dal router. Nessun provider abilitato; account no-card/ZDR da verificare con consenso. Rapporto: [AI_PROVIDER_FREE_TIER_AUDIT_2026-11-23.md](AI_PROVIDER_FREE_TIER_AUDIT_2026-11-23.md).

## Micro-fase 20 — Bloccata da consenso esterno
Nessun account provider o API key creati. Attivazione del primo provider reale richiede consenso e verifica account no-card/hard-stop/ZDR. Nessuna inferenza reale eseguita.

## Micro-fase 21 — Completata
Guard-rail free-only verificati: allowlist, attestazioni economiche + data policy, esclusione SambaNova, cooldown/failover 429, disabilitazione 401/402/403, cooldown 408/5xx/rete, nessun cambio provider dopo primo token, nessun fallback locale o pagato. CI backend run 705: **104 passed, 1 warning**. Rapporto: [PROVIDER_AUDIT_AND_FREE_GUARDS_2026-11-23.md](PROVIDER_AUDIT_AND_FREE_GUARDS_2026-11-23.md).


## Micro-fasi 22–28 — aggiornamento 23 novembre 2026
- 22 Completata: failover/cooldown solo tra provider free approvati, nessun fallback locale o pagato.
- 23 Completata: schema ruoli/limiti verificato; Android invia ora messaggi strutturati user/assistant separati, contesto memoria/documenti etichettato e nuovo messaggio finale. Retry conserva i ruoli. Limite client: 1–60 messaggi, 32.000 caratteri totali.
- 24 Completata: rimosse route non-streaming, root web prototype, static index, Ollama backend e metodo client send; solo SSE.
- 25 Completata: parser SSE Android testato per delta, heartbeat, done, error, troncamento ed escape JSON.
- 26 In attesa di verifica: heartbeat e lease implementati; test disconnessione reale telefono/rete ancora mancante.
- 27 Completata: idempotenza, replay cifrato, conflitto payload, lease e fencing testati su PostgreSQL CI.
- 28 In attesa di verifica: ID e pending persistono, retry usa lo stesso ID; manca test E2E kill/restart app su dispositivo.

Evidenze: backend CI run 738 **109 passed, 1 warning**; Android CI run 246 SUCCESS, BUILD SUCCESSFUL in 39s. Rapporto: [ONLINE_CHAT_ENGINE_AUDIT_2026-11-23.md](ONLINE_CHAT_ENGINE_AUDIT_2026-11-23.md).


## Micro-fasi 29–35 — aggiornamento 23 novembre 2026
- 29 In attesa: cronologia cifrata, AtomicFile, pending ID, memoria editabile/cancellabile e export TXT; instrumented tests Android presenti ma non eseguiti.
- 30 In attesa: documenti locali cifrati, BM25, fonti, contesto limitato, export testo e cancellazione; OCR e storage reali da provare.
- 31 Bloccata: account/deploy staging non autorizzati.
- 32 Bloccata: nessun provider reale o API key attivato.
- 33 Completata con test simulati: status provider, quote, rete, DB e stop no-paid; CI run 750 **110 passed, 1 warning**.
- 34 In attesa: revoca, rotazione, isolamento cross-device, input oversized, segreti e concorrenza testati; rate limit WAF mancante.
- 35 Bloccata: test fisico Android richiede backend/provider e telefono.

Rapporto: [CONVERSATION_AND_DOCUMENTS_VALIDATION_2026-11-23.md](CONVERSATION_AND_DOCUMENTS_VALIDATION_2026-11-23.md).


## Micro-fase 36 — Gate finale chat online — BLOCCATO (23 novembre 2026)
Non soddisfatti: backend HTTPS pubblico, database PostgreSQL persistente, WAF IP rate limit reale, provider free account-level, secret manager e test E2E su telefono reale. Nessun APK autorizzato o generato. Fasi 37–50 in attesa del gate. Rapporto: [ONLINE_CHAT_FINAL_GATE_2026-11-23.md](ONLINE_CHAT_FINAL_GATE_2026-11-23.md).

## Riepilogo stato piano — 23 novembre 2026
21/50 micro-fasi completate (42%); 10 bloccate da dipendenze esterne; 5 in attesa di verifica pratica; 14 non iniziate (fasi 37–50). Le fasi completate sono supportate da test/documenti/commit indicati nei rapporti; nessun completamento è attribuito a deploy o provider reali non eseguiti.


## Aggiornamento micro-fase 34 — 23 novembre 2026
Aggiunto test di regressione pairing: valori non confermati del flag edge, header proxy falsificati, nessuna emissione token, risposta 503 senza segreto. Backend CI run 45119185491: **115 passed, 1 warning in 1.52s**, SUCCESS. La fase 34 resta in attesa della protezione WAF/gateway reale (micro-fase 12); il gate edge non va abilitato. Rapporto: [SECURITY_PAIRING_ANTI_SPOOFING_TEST_2026-11-23.md](SECURITY_PAIRING_ANTI_SPOOFING_TEST_2026-11-23.md).


### Micro-fase 23 — aggiornamento contratto multi-turno — 23 novembre 2026
Il client Android non appiattisce più la cronologia in un singolo messaggio user: invia array JSON con ruoli originali, contesto memoria/documenti separato e messaggio utente finale. Stesso comportamento per il retry. Test unitari coprono ruoli, budget totale, memoria/documenti e rifiuto di ruolo non supportato. È stato aggiunto anche il rifiuto esplicito di ruoli inattesi nella cronologia cifrata: nessun ruolo sconosciuto viene convertito silenziosamente in `user`. Backend CI [run 771](https://github.com/damianoavvocato-star/SuperIA/actions/runs/45119737059): **116 passed, 1 warning**. Android CI [run 259](https://github.com/damianoavvocato-star/SuperIA/actions/runs/45119737107): **SUCCESS**, BUILD SUCCESSFUL in 36s. Fase 23 completata senza il precedente limite noto. Nessun APK.


### Micro-fase 23 — validazione ruoli della cronologia persistita — 23 novembre 2026
Il builder Android rifiuta ora ruoli storici diversi da `user` e `assistant`, invece di reinterpretarli silenziosamente come messaggi utente. Test Android [run 261](https://github.com/damianoavvocato-star/SuperIA/actions/runs/45124275214): **SUCCESS**, `testDebugUnitTest`, BUILD SUCCESSFUL. Test backend [run 776](https://github.com/damianoavvocato-star/SuperIA/actions/runs/45124275144): **116 passed, 1 warning**. Il workflow Android continua a eseguire soltanto test unitari, nessun APK.


### Micro-fase 29 — hardening validazione archivio cronologia — 23 novembre 2026
Aggiunta validazione condivisa prima del salvataggio e dopo la decodifica dell'archivio cifrato: sono ammessi soltanto i ruoli persistiti `user` e `assistant`; gli eventuali request ID devono essere UUID validi. I record legacy pending senza request ID restano leggibili. Aggiunti test unitari per ruolo anomalo, UUID malformato, ruoli validi e compatibilità legacy. La fase 29 resta **In attesa di verifica** fino al collaudo instrumented su Android reale/emulatore; il test unitario CI non sostituisce tale prova.


### Micro-fase 29 — unicità identificativi cronologia — 23 novembre 2026
La validazione dell'archivio rifiuta ora anche ID messaggio duplicati, request ID duplicati e messaggi assistant marcati pending. Aggiunti tre test unitari di regressione. Android CI [run 263](https://github.com/damianoavvocato-star/SuperIA/actions/runs/45131163579): **SUCCESS**, `testDebugUnitTest`. Backend CI [run 780](https://github.com/damianoavvocato-star/SuperIA/actions/runs/45131163584): **116 passed, 1 warning**. La fase 29 resta **In attesa di verifica** per il collaudo instrumented su dispositivo/emulatore reale. Nessun APK.

## Verifica persistenza chat e CI — 23 novembre 2026
- Commit `ec03c7d`: corretta l'aspettativa del test ID duplicati (candidato 42 con 42/43/44 occupati produce 45).
- Commit `12fe5d1`: salvataggio preventivo del messaggio pending e del segnaposto assistant anche nel normale invio; rimosso un salvataggio duplicato nel percorso di ripresa.
- Android CI [run 45158387411](https://github.com/damianoavvocato-star/SuperIA/actions/runs/45158387411): SUCCESS, solo `testDebugUnitTest`, BUILD SUCCESSFUL in 38s.
- Backend CI [run 45158387265](https://github.com/damianoavvocato-star/SuperIA/actions/runs/45158387265): SUCCESS, **116 passed, 1 warning in 1.57s**.
- La persistenza periodica dei delta resta serializzata e versionata; il test di terminazione forzata, riavvio, sospensione e perdita rete su dispositivo reale non è ancora eseguito. Micro-fasi 26, 28 e 29 restano in attesa di verifica pratica; gate 36 bloccato. Nessun APK.
- Rapporto: [CHAT_STREAM_PERSISTENCE_HARDENING_2026-11-23.md](CHAT_STREAM_PERSISTENCE_HARDENING_2026-11-23.md).


### Verifica successiva — 23 novembre 2026
- Commit `786823c12afee6f4c94c942f4afd1c250f6993bb`: Android unit tests e backend tests **SUCCESS**.
- Commit `827ad1b35e41b00767235dab5a67496c75becad9`: Android run [45161032871](https://github.com/damianoavvocato-star/SuperIA/actions/runs/45161032871) **SUCCESS**; backend run [45161032819](https://github.com/damianoavvocato-star/SuperIA/actions/runs/45161032819) **SUCCESS**.
- Il nuovo test copre collisione ID dopo overflow di `Long.MAX_VALUE`; commento KDoc del persister riallineato alla classe corretta.
- Questi sono test automatici CI; non eseguono instrumented test né provano kill/restart, perdita rete o sospensione su dispositivo. Micro-fasi 26, 28 e 29 restano in attesa di verifica pratica; gate 36 resta bloccato. Nessun APK.


### Verifica persistenza serializzata — commit 790e88d — 23 novembre 2026
- Individuato e corretto un possibile conflitto tra i salvataggi periodici dello streaming e i salvataggi di recupero nei percorsi di errore/cancellazione.
- I percorsi di invio normale e retry creano ora il medesimo `StreamHistoryPersister` prima dello streaming; anche il recupero nei catch passa da `flush()`, così usa mutex e ordinamento per versione condivisi con gli snapshot periodici.
- Il salvataggio iniziale del messaggio utente pending e del segnaposto assistant resta precedente all'apertura della rete.
- Commit: `790e88da53c2e4e9bf649e465f354e85cd7cad0d`.
- Android CI [run 45162213509](https://github.com/damianoavvocato-star/SuperIA/actions/runs/45162213509): **SUCCESS**, job `android-unit-tests` completato.
- Backend CI [run 45162213485](https://github.com/damianoavvocato-star/SuperIA/actions/runs/45162213485): **SUCCESS**, job `test` completato.
- La CI conferma i test automatici del commit; non prova terminazione forzata, riavvio, sospensione o perdita rete su dispositivo reale. Micro-fasi 26, 28 e 29 restano in attesa di verifica pratica; gate 36 resta bloccato. Nessun APK generato.

### Micro-fase 29 — sincronizzazione archivio condivisa tra istanze — 23 novembre 2026
- La sincronizzazione di `ChatHistoryStore` comprende ora il ciclo completo di lettura/scrittura, cifratura AES-GCM e inizializzazione della chiave Android Keystore tramite monitor condiviso `ARCHIVE_WRITE_LOCK`.
- Aggiunti test instrumented per scritture simultanee da due istanze, letture concorrenti durante sostituzione dell'archivio e lettura/scrittura concorrente della memoria di progetto. I task concorrenti propagano gli errori al test chiamante con `Future.get(timeout)`.
- Commit codice: `e811ca6be1f7811a205c393e36165ea4c893a73b`, `92d11e3724b759516241771ea7be0669aa955735`, `878a4323ebe03f109902e0d763e8fd8f955a77f2`.
- Android CI [run 45211341253](https://github.com/damianoavvocato-star/SuperIA/actions/runs/45211341253): **SUCCESS**, solo `testDebugUnitTest`. Backend CI [run 45211341376](https://github.com/damianoavvocato-star/SuperIA/actions/runs/45211341376): **SUCCESS**.
- **La micro-fase 29 resta in attesa di verifica pratica:** i test aggiunti sono sotto `androidTest` e non sono stati eseguiti dalla CI unit; mancano emulator/device, force-stop/reopen, retry con request ID invariato, sospensione e perdita/ripristino rete. Gate 36 resta bloccato. Nessun APK e nessun servizio esterno attivato.
- Rapporto: [CHAT_STREAM_PERSISTENCE_HARDENING_2026-11-23.md](CHAT_STREAM_PERSISTENCE_HARDENING_2026-11-23.md).

### Micro-fase 29 — test prima inizializzazione Keystore concorrente — 23 novembre 2026
Aggiunta al test instrumented `concurrentStoreInstancesSerializeAtomicTranscriptWrites` la rimozione preventiva della chiave Android Keystore dedicata, così due istanze partono senza chiave e tentano il primo salvataggio simultaneamente. Commit test `f459de5fe9a5756b688f4acafa2caab91b810cab`. CI Android [run 45213497131](https://github.com/damianoavvocato-star/SuperIA/actions/runs/45213497131) **SUCCESS** (`testDebugUnitTest`) e backend [run 45213496563](https://github.com/damianoavvocato-star/SuperIA/actions/runs/45213496563) **SUCCESS**. Il test è instrumented: la CI unit non lo esegue e non equivale a una prova su device. Micro-fase 29 ancora in attesa di verifica pratica; nessun APK.


### Micro-fase 29 — perdita della chiave Keystore — 23 novembre 2026
- Corretto il test di migrazione legacy affinché inizializzi esplicitamente la chiave prima della cifratura di prova.
- Android CI [run 45213885568](https://github.com/damianoavvocato-star/SuperIA/actions/runs/45213885568): **SUCCESS**; backend [run 45213885468](https://github.com/damianoavvocato-star/SuperIA/actions/runs/45213885468): **SUCCESS**.
- Aggiunto nel commit `76cd14a285d610f8b38ab40703e349890c895d0e` un test instrumented per perdita della chiave: la cronologia deve fallire chiusa e l'archivio cifrato deve restare invariato. CI Android [run 45214332436](https://github.com/damianoavvocato-star/SuperIA/actions/runs/45214332436) e backend [run 45214332705](https://github.com/damianoavvocato-star/SuperIA/actions/runs/45214332705) avviate, esito da verificare.
- Il test instrumented non è eseguito da `testDebugUnitTest`; serve ancora emulatore/dispositivo. Fase 29 aperta; nessun APK.


### Micro-fase 29 — lettura senza ricreazione della chiave persa — 23 novembre 2026
- Android CI [run 45214332436](https://github.com/damianoavvocato-star/SuperIA/actions/runs/45214332436) e backend [run 45214332705](https://github.com/damianoavvocato-star/SuperIA/actions/runs/45214332705): **SUCCESS** sul commit `76cd14a`.
- La decifratura usa ora `getExistingKey()`: se la chiave Android Keystore manca, la lettura fallisce esplicitamente e non genera una chiave incompatibile. La creazione resta ammessa soltanto per nuove scritture.
- Test instrumented esteso: verifica che la chiave non venga ricreata e che il file cifrato non venga modificato dopo il fallimento.
- Commit codice `13a2770`, test `bac1cbb`. CI di `bac1cbb`: Android [run 45214619189](https://github.com/damianoavvocato-star/SuperIA/actions/runs/45214619189) **SUCCESS** (`testDebugUnitTest`); backend [run 45214619136](https://github.com/damianoavvocato-star/SuperIA/actions/runs/45214619136) **SUCCESS** (`pytest`).
- La fase 29 resta aperta: i test sono instrumented e non sono stati eseguiti su emulatore/dispositivo. Nessun APK.


### Esito CI finale — micro-fase 29, commit bac1cbb — 23 novembre 2026
Android unit CI e backend CI sono entrambe **SUCCESS**. Il workflow Android esegue esclusivamente `gradle --no-daemon testDebugUnitTest`; non genera APK. Il test che manipola la chiave Keystore è instrumented (`androidTest`) e non è eseguito da questa CI. Micro-fase 29 resta in attesa del collaudo su emulatore/dispositivo, incluse perdita chiave, integrità archivio, force-stop/reopen e recupero rete. Gate 36 bloccato; nessun APK o servizio esterno attivato.


### Micro-fase 29 — coerenza fixture test instrumented — 23 novembre 2026
In revisione di `ChatHistoryStoreInstrumentedTest` è stata corretta la fixture `persistsMoreThanOneHundredMessagesAndPendingState`: il messaggio pending finale ora ha ruolo `user`, conforme alla validazione di archivio (pending consentito soltanto per user); gli altri messaggi mantengono l'alternanza dei ruoli. Commit `ed650a4af63e7bb4cb242fee6832e7a11b03327b`. La modifica è in `androidTest`, quindi non viene compilata/eseguita dal task CI unitario `testDebugUnitTest`; nessuna evidenza di run dedicata disponibile al momento. La micro-fase 29 resta aperta per collaudo strumentale reale. Nessun APK.


### Micro-fase 29 — recupero backup AtomicFile — 23 novembre 2026
Individuato e corretto il percorso di lettura: ChatHistoryStore ora chiama AtomicFile.openRead() anche quando il file principale non esiste, così AtomicFile può ripristinare l'unica copia valida dal backup .bak. Aggiunto test instrumented che simula backup-only e verifica contenuto, ripristino del file principale e rimozione del backup. Commit codice 40a9e712ae8efd3c1d7ab971e44ccb95b445daf2; commit test 409fb3703372bfee2d587118a61e013246e0497f. Il test è in androidTest e richiede esecuzione strumentale su device/emulatore; non è coperto da testDebugUnitTest. Micro-fase 29 resta in attesa di verifica pratica. Nessun APK.


### Micro-fase 29 — recupero AtomicFile anche per memoria progetto — 23 novembre 2026
L'audit ha trovato lo stesso caso limite nel caricamento della memoria di progetto: il controllo preliminare di esistenza del file principale poteva impedire il recupero del backup. loadProjectMemory() ora tenta direttamente AtomicFile.openRead() e tratta come memoria vuota soltanto FileNotFoundException; gli errori di decifratura non vengono mascherati. Aggiunto test instrumented backup-only per la memoria oltre a quello per la cronologia. Commit codice 3b68cdec62d0b657f411b050da75b062db0d74bc; test 6af06776deb6ff4dc6d7ac5f9e75fbfd0b231fee. Test non eseguiti da testDebugUnitTest: micro-fase 29 resta in attesa di collaudo Android. Nessun APK.


### Verifica CI — recupero AtomicFile cronologia e memoria — 23 novembre 2026
- Backend CI sul commit `7732dbf040b32fc45c49d8fdddacfc64bce45345`: **SUCCESS** ([run 45216360181](https://github.com/damianoavvocato-star/SuperIA/actions/runs/45216360181)).
- Android CI sul commit `6af06776deb6ff4dc6d7ac5f9e75fbfd0b231fee`: lo step `Run Android unit tests` risulta **SUCCESS** ([run 45216321285](https://github.com/damianoavvocato-star/SuperIA/actions/runs/45216321285)); al momento della verifica il job stava ancora completando gli step post-job. La CI non esegue `androidTest`, quindi non convalida i due nuovi test backup-only.
- Il test Android unitario non genera APK: workflow confermato limitato a `gradle --no-daemon testDebugUnitTest`. Branch presente: solo `main`.
- La micro-fase 29 resta aperta fino all'esecuzione dei test strumentali su emulatore/dispositivo. Nessun APK; nessun backend/provider/servizio esterno attivato.


### Micro-fase 29 — test aggiuntivi di integrità e cancellazione — 23 novembre 2026
- CI del commit `74201a0ad2996f561931b6bab4eb3a1c06b62ad8`: Android unit tests SUCCESS ([45265214148](https://github.com/damianoavvocato-star/SuperIA/actions/runs/45265214148)); Backend tests SUCCESS ([45265214131](https://github.com/damianoavvocato-star/SuperIA/actions/runs/45265214131)).
- Aggiunti test instrumented per cancellazione anche dei backup AtomicFile, assenza di resurrezione dei dati, memoria corrotta (fail-closed) e chiave Keystore mancante senza ricreazione né perdita dell'archivio.
- Commit test `271e913e78e90aeb51eb21a55171af28f3d986c9`; commit documentazione `6393a5007ae5346ad9444f9eeca0b07e387a1d52`.
- I nuovi test instrumented non sono coperti dal workflow CI ordinario; micro-fase 29 resta aperta in attesa di test su emulatore/dispositivo. Nessun APK.


### Micro-fase 29 — memoria cifrata: corruzione, perdita chiave e cancellazione backup — 23 novembre 2026
Aggiunti test instrumented che verificano: memoria alterata rifiutata; chiave Keystore mancante senza ricreazione e senza modifica dell'archivio cifrato; cancellazione dei backup AtomicFile della cronologia e della memoria senza resurrezione dei dati. Commit test `271e913e78e90aeb51eb21a55171af28f3d986c9`. Android CI [run 45265475942](https://github.com/damianoavvocato-star/SuperIA/actions/runs/45265475942) e backend CI [run 45265476027](https://github.com/damianoavvocato-star/SuperIA/actions/runs/45265476027) risultano ancora in esecuzione all'aggiornamento. I test instrumented non sono coperti dal workflow `testDebugUnitTest`; micro-fase 29 resta aperta in attesa di emulatore/dispositivo. Nessun APK.


### Micro-fase 29 — segnalazione errori di lettura memoria cifrata — 23 novembre 2026
Il client Android non converte più silenziosamente gli errori di `loadProjectMemory()` in una memoria apparentemente vuota: conserva il risultato del caricamento e inizializza `memoryError` con l'errore effettivo, così corruzione/perdita chiave è distinguibile da memoria vuota. Commit `82ca6606083bb5b656e4935f6eb174fa8ed477fa`. Android CI [run 45265714340](https://github.com/damianoavvocato-star/SuperIA/actions/runs/45265714340) e Backend CI [run 45265714497](https://github.com/damianoavvocato-star/SuperIA/actions/runs/45265714497) ancora in esecuzione al momento dell'annotazione. I test instrumented restano da eseguire su emulatore/dispositivo; nessun APK.


### Micro-fase 29 — stabilità dell'identificativo nei retry — 23 novembre 2026
Verificato il successo Android+Backend sul commit `82ca6606083bb5b656e4935f6eb174fa8ed477fa` (run [45265714340](https://github.com/damianoavvocato-star/SuperIA/actions/runs/45265714340), [45265714497](https://github.com/damianoavvocato-star/SuperIA/actions/runs/45265714497)). Introdotta `requestIdForRetry`: riutilizza sempre lo stesso UUID salvato per i retry; genera e rende persistente un UUID soltanto per richieste legacy senza ID. Aggiunti test unitari di riuso ripetuto e generazione legacy. Commit `eccdef8fa7fa2d0a76cd45fb083bb7476d4e691a`; CI finale Android [45265956708](https://github.com/damianoavvocato-star/SuperIA/actions/runs/45265956708) e Backend [45265956651](https://github.com/damianoavvocato-star/SuperIA/actions/runs/45265956651) in coda al momento dell'annotazione. Restano necessari test strumentali su dispositivo/emulatore; nessun APK.


### Continuità chat — disconnessione SSE
Corretto il percorso server quando il client interrompe la connessione: la cancellazione asyncio rilascia subito il lease idempotente come `failed`, consentendo un nuovo claim con lo stesso request ID senza attendere i 30 minuti di timeout. Il lease token mantiene il fencing. La funzione di retry `failed` è già coperta da `test_failed_request_can_be_retried_once`; resta da aggiungere/eseguire una prova E2E di disconnessione ASGI e rete reale. Commit `96dc9e943864b328cc0f3dd5ff4d5b8ef68fd939`; Backend CI [45267609593](https://github.com/damianoavvocato-star/SuperIA/actions/runs/45267609593) completata con esito **SUCCESS**.


### Micro-fase 29 — payload esatto conservato per retry idempotente — 23 novembre 2026
- Audit del percorso di ripresa: prima della correzione Android conservava il request ID ma ricostruiva il payload usando memoria/documenti correnti. Una modifica del contesto dopo l'interruzione poteva causare HTTP 409 perché lo stesso ID sarebbe stato riutilizzato con hash diverso.
- `ChatLine` ora può conservare `requestMessages` completi; il payload viene serializzato nell'archivio AES-GCM/AtomicFile insieme alla cronologia. Le richieste nuove salvano il payload costruito prima della rete; i retry usano il payload salvato, senza ricostruirlo. Per le vecchie richieste pendenti prive di payload viene costruito una sola volta e salvato prima del retry.
- Dopo completamento il payload temporaneo viene rimosso dalla riga, mantenendo la cronologia conversazionale ordinaria.
- Validazione aggiunta: payload solo su righe user pendenti, ruoli/contenuti ammessi, limite totale 32.000 caratteri e ultimo messaggio user coerente con il testo pendente.
- Commit codice: store `94fff4ca0e915fce66f85c2e7b1af98a198def8f`; UI `b4192e29b29b4aca2ce579753f0a0d79b9c81838`; test unitari `5b1a139dd3e28c096e889d4e0b55a6332e791438`; test instrumented persistenza `b5df43041238c39893b54cafdd04a6c85e77dca1`.
- Stato test: in attesa della nuova CI Android; il test instrumented di ricreazione archivio ora verifica anche il round-trip del payload, ma non è eseguito da `testDebugUnitTest` e resta da eseguire su emulatore/dispositivo. Nessun test di force-stop reale, nessun APK.
- Gate 36 resta bloccato; nessun backend/provider/database/WAF esterno attivato.


- Rifinitura finale della persistenza payload: al completamento di una richiesta nuova il campo temporaneo `requestMessages` viene azzerato, come già avviene nel percorso di retry. Commit UI `542af37dca194db2bc9ecfd6e12943ef9b9d867c`. Android CI run [45268304090](https://github.com/damianoavvocato-star/SuperIA/actions/runs/45268304090) in esecuzione al momento dell'annotazione; Backend CI run [45268304495](https://github.com/damianoavvocato-star/SuperIA/actions/runs/45268304495) in esecuzione. Nessun APK.


- Esito della prima CI Android: run [45268304090](https://github.com/damianoavvocato-star/SuperIA/actions/runs/45268304090) **FAILURE** in compilazione Kotlin, per due dichiarazioni locali con lo stesso nome `pendingIndex` nel blocco di invio iniziale (non per i test di persistenza). Corretto rinominando la variabile dedicata al salvataggio del payload in `payloadPendingIndex`. Commit fix `da713b3b3c4ddd938e410563815fbf92fc4d8af8`. Nuove CI Android [45268526027](https://github.com/damianoavvocato-star/SuperIA/actions/runs/45268526027) e Backend [45268526344](https://github.com/damianoavvocato-star/SuperIA/actions/runs/45268526344) avviate; esito ancora da verificare.


- Verifica finale dopo fix `da713b3b3c4ddd938e410563815fbf92fc4d8af8`: Android unit tests [run 45268526027](https://github.com/damianoavvocato-star/SuperIA/actions/runs/45268526027) **SUCCESS**; Backend tests [run 45268526344](https://github.com/damianoavvocato-star/SuperIA/actions/runs/45268526344) **SUCCESS**. Il task Android è esclusivamente `gradle --no-daemon testDebugUnitTest`: nessun APK assemblato. La CI conferma la compilazione Kotlin e i test unitari, non esegue `androidTest`; il round-trip del payload cifrato, il force-stop/reopen e la ripresa rete reale restano da provare su emulatore/dispositivo. Gate 36 ancora bloccato.

### Micro-fase 29 — audit ripresa dopo riapertura e payload immutabile — 23 novembre 2026
- Revisione statica del percorso UI “Richiesta non completata” / “Riprendi richiesta”: la cronologia iniziale viene caricata dallo store cifrato; la ripresa è esplicita e non automatica; il retry riutilizza request ID e payload salvato; il placeholder assistant viene riutilizzato e il primo delta del replay sostituisce il testo parziale precedente.
- Verificato il round-trip request ID + payload nel test strumentale `pendingRequestIdSurvivesStoreRecreationForSafeRetry`, ma il test non è stato eseguito: il workflow ordinario lancia soltanto `testDebugUnitTest`.
- Android unit CI [45268526027](https://github.com/damianoavvocato-star/SuperIA/actions/runs/45268526027) e Backend CI [45268526344](https://github.com/damianoavvocato-star/SuperIA/actions/runs/45268526344) SUCCESS. Nessuna prova di force-stop reale, rete reale o dispositivo; nessun APK.
- Rapporto: [ANDROID_RECOVERY_REVIEW_2026-11-23.md](ANDROID_RECOVERY_REVIEW_2026-11-23.md), commit `0f28518a2a1da5b863ab94d5d6c7e96e08163cfc`.
- La micro-fase resta aperta finché non viene eseguita la suite instrumented su emulatore/dispositivo e completato il test E2E con backend/provider autorizzati. Gate 36 resta bloccato.

### Streaming SSE — validazione rigorosa eventi — 23 novembre 2026
- Audit del parser Android: i frammenti `delta` con JSON malformato o campo `text` non stringa venivano ignorati tramite estrazione permissiva, con rischio di accettare una risposta apparentemente completata ma incompleta.
- Il parser ora richiede un oggetto JSON valido per `delta` e `done`; `delta.text` deve essere stringa. Anche l'evento `error` richiede JSON valido e usa un messaggio stringa valido, altrimenti produce un errore esplicito. I frammenti precedenti restano già persistiti dal persister e la richiesta resta pendente per il retry.
- Aggiunti test per delta malformato, campo text non stringa e evento done malformato. Test ancora da eseguire nella CI successiva; non dichiarare il fix validato fino a esito verde.
- Commit parser a248b47c73054781a9c803ea636cacc5fa883be6; commit test 992f6cdee2b12ce8dc8fe36ce0628d3910096dff.
- Confermato che il repository espone solo il branch `main`. Nessun APK; nessuna modifica a provider o servizi esterni. Micro-fase 29 e gate 36 restano aperti/bloccati.

### SSE Android — hardening parser e CI — 23 novembre 2026
- Audit statico conferma: EOF senza `done` genera errore; delta ricevute sono persistite; la UI mantiene la richiesta pendente e il retry riusa request ID/payload congelato. La prima delta del retry sostituisce il parziale, evitando duplicazioni.
- Parser irrigidito: JSON valido richiesto per `delta`, `done`, `error`; `delta.text` deve essere stringa. Test negativi aggiunti.
- Prima CI Android fallita: `org.json` Android è stub non implementato nei test JVM locali. Correzione: aggiunta dipendenza `testImplementation("org.json:json:20250517")` nel commit `20b33283961322f1adae8df2d29aae3cc98ef543`.
- Run 45269768768 (Android) e 45269768629 (backend) erano ancora in corso all'ultimo controllo; non conteggiare la modifica come validata finché Android non è verde. Report: `docs/ANDROID_SSE_STREAM_RELIABILITY_2026-11-23.md`.
- Nessun test rete reale/device; micro-fase 29 resta aperta e gate 36 bloccato. Nessun APK o provisioning esterno.

### SSE multiline framing — 23 novembre 2026
- Parser aggiornato per accumulare più righe `data:` nello stesso evento e dispatch soltanto alla riga vuota; heartbeat ignorati; un evento incompleto a EOF non viene consegnato.
- Aggiunti test per evento JSON multilinea e EOF senza delimitatore; i test precedenti coprono errori JSON, heartbeat, errore dopo delta e assenza di `done`.
- Commit parser `772f711040c1930eaa25d27883903b7122d1b3e8`; test `5edf07e801c326f0eb98d44dcdaa187c479580d2`. CI Android run 45270145822 e backend run 45270145607 ancora in corso all'ultimo controllo.
- Report `docs/SSE_MULTILINE_FRAMING_HARDENING_2026-11-23.md`. Test in memoria, non E2E rete/device. Micro-fase 29 aperta; gate 36 bloccato; nessun APK.

### Correzione fixture SSE — 23 novembre 2026
- Prima CI Android sui test multilinea: 6 test falliti perché `trimIndent()` rimuoveva i delimitatori SSE finali dalle fixture; compilazione Kotlin riuscita. Aggiornate le fixture per terminare esplicitamente gli eventi completi e distinguere EOF su evento completo da EOF su evento incompleto.
- Commit test `547b6bb8e9ed9dd074ef0ba88fdbdfc05ddcafb2`. Android run 45270440049 e backend run 45270440091 ancora in corso all'ultimo controllo; non dichiarare validazione completata.
- Report `docs/SSE_MULTILINE_FRAMING_HARDENING_2026-11-23.md`. Micro-fase 29 resta aperta, gate 36 bloccato, nessun APK.

### Esito CI SSE e test delta parziale — 23 novembre 2026
- Android run 45270440049 e backend run 45270440091: SUCCESS sul commit `547b6bb8e9ed9dd074ef0ba88fdbdfc05ddcafb2`.
- Aggiunto test per conservare il delta precedente se l'evento successivo è malformato; commit `e083de6094fab41afe21fd7c04cf05d3f344af2d`, CI da verificare.
- Verificato staticamente che la cancellazione coroutine chiude la connessione HTTP con `disconnect()`; manca prova su rete reale/device. Micro-fase 29 aperta, gate 36 bloccato, nessun APK.


### SSE Android — CRLF, data vuoti e campi di estensione — 23 novembre 2026
- CI Android [45271269847](https://github.com/damianoavvocato-star/SuperIA/actions/runs/45271269847) e Backend [45271269817](https://github.com/damianoavvocato-star/SuperIA/actions/runs/45271269817): **SUCCESS** sul commit `0b84d9fa662f847ec3e87a9581afc7ab45df4a70`.
- Parser ora dispatcha anche un campo `data:` esplicitamente vuoto (distinto da evento privo di data); un `done` vuoto viene rifiutato come JSON non valido. Test CRLF e dati vuoti inclusi.
- Aggiunto test per campi SSE `id`, `retry`, campi sconosciuti e tipo evento non gestito, verificando che il delta e il completamento successivi siano comunque elaborati. Commit test `46ebb5a6376bb048c5e4a391a6b7a29056f310ae`; CI Android [45271516710](https://github.com/damianoavvocato-star/SuperIA/actions/runs/45271516710) e Backend [45271516892](https://github.com/damianoavvocato-star/SuperIA/actions/runs/45271516892) avviate, esito da verificare.
- Nessun test instrumented/device o rete reale eseguito; micro-fase 29 resta aperta. Gate 36 bloccato. Nessun APK, provisioning o provider attivato.


### Esito CI finale hardening SSE — 23 novembre 2026
- Verificati gli esiti delle run Android [45271516710](https://github.com/damianoavvocato-star/SuperIA/actions/runs/45271516710) e backend [45271516892](https://github.com/damianoavvocato-star/SuperIA/actions/runs/45271516892): **SUCCESS** per il test sui campi di estensione SSE.
- Anche le run di controllo documentazione [45271549194](https://github.com/damianoavvocato-star/SuperIA/actions/runs/45271549194) e [45271565435](https://github.com/damianoavvocato-star/SuperIA/actions/runs/45271565435): **SUCCESS**.
- Hardening parser SSE e relativi test JVM validati in CI; non equivale a test instrumented/device o E2E su rete reale.
- Micro-fase 29 resta aperta; gate 36 bloccato dalle dipendenze esterne e dal collaudo reale. Nessun APK, provider o infrastruttura esterna attivati.
- Report: `docs/SSE_MULTILINE_FRAMING_HARDENING_2026-11-23.md`.

### Integrità archivio retry Android — 23 novembre 2026
- Commit test strumentali 13c3f3e7d5781f1779d324477c71a617f83eaf7e: rifiuto di UUID duplicati tra richieste pendenti, payload associato a messaggio completato e payload non coerente con il messaggio pendente. Il test sul duplicato verifica anche che l'archivio precedente resti intatto.
- I test appartengono ad androidTest e non sono eseguiti da testDebugUnitTest. Non dichiarare questi casi superati finché non girano su emulatore/dispositivo.
- Chiarimento: pendingRequestIdSurvivesStoreRecreationForSafeRetry verifica una nuova istanza dello store nello stesso processo, non un vero force-stop/riavvio del processo Android.
- Micro-fase 29 aperta; prove su processo reale/device e rete ancora necessarie. Gate 36 bloccato; nessun APK.
- Report: docs/ANDROID_RECOVERY_REVIEW_2026-11-23.md.


### CI confermata — integrità archivio retry Android — 23 novembre 2026
- Android unit tests [45272097900](https://github.com/damianoavvocato-star/SuperIA/actions/runs/45272097900) e backend tests [45272097827](https://github.com/damianoavvocato-star/SuperIA/actions/runs/45272097827): **SUCCESS**.
- Controlli documentazione [45272126971](https://github.com/damianoavvocato-star/SuperIA/actions/runs/45272126971) e tracker [45272141250](https://github.com/damianoavvocato-star/SuperIA/actions/runs/45272141250): **SUCCESS**.
- La CI Android esegue `testDebugUnitTest`, non `androidTest`: i tre test strumentali aggiunti restano da eseguire su emulatore/dispositivo. Nessun force-stop o riavvio reale verificato.
- Micro-fase 29 resta aperta; gate 36 resta bloccato. Nessun APK, deploy o provisioning esterno.
- Dettagli: `docs/ANDROID_RECOVERY_REVIEW_2026-11-23.md`.


### Revisione test strumentali e vincolo APK — 23 novembre 2026
- Corretto il commento del test di ripristino: nuova istanza dello store nello stesso processo, non simulazione process death. Commit `90fc1150650278b78f5e14fb5516d18cf58a6b26`.
- Audit statico della suite androidTest completato senza individuare una regressione certa da correggere.
- Il workflow Android resta limitato a `testDebugUnitTest`. La task `connectedDebugAndroidTest` richiede build/installazione degli APK debug e test, vietati dal gate attuale che impedisce qualsiasi assemblaggio APK prima del completamento funzionale. Nessuna task di assemblaggio avviata.
- Microfase 29 resta aperta: serve autorizzazione esplicita futura per build strumentale non distribuibile, oltre a force-stop/process death, riavvio, rete interrotta e test su dispositivo fisico. Non dichiarare prove eseguite.
- Report: `docs/ANDROID_RECOVERY_REVIEW_2026-11-23.md`.


## Verifica CI e stato micro-fase 29 — 24 novembre 2026
- Android unit tests [45273970255](https://github.com/damianoavvocato-star/SuperIA/actions/runs/45273970255): **SUCCESS**.
- Backend tests [45273970258](https://github.com/damianoavvocato-star/SuperIA/actions/runs/45273970258): **SUCCESS**.
- Controllo report/documentazione [45273993198](https://github.com/damianoavvocato-star/SuperIA/actions/runs/45273993198): **SUCCESS**.
- Branch `main`, HEAD verificato: `1331a58f87c9abcf423602d1ba34b2d99b89ddc0`.
- Questi esiti non includono `androidTest`: nessuna build/installazione APK, force-stop, process death, emulatore o prova su dispositivo fisico. Il workflow continua a eseguire soltanto `gradle --no-daemon testDebugUnitTest`.
- Micro-fase 29 resta aperta; gate 36 resta bloccato. Nessun servizio esterno o provider attivato.


## Audit aggiuntivo del flusso di ripresa e CI — 24 novembre 2026
- Riesaminati il percorso UI “Riprendi richiesta”, la costruzione del payload immutabile, il riuso del request ID e il `StreamHistoryPersister`: il retry usa il payload cifrato già salvato quando presente, conserva lo stesso UUID e persiste placeholder/risposta parziale prima della conclusione. Il flush finale e quello su errore/cancellazione sono presenti. Nessuna modifica al codice è stata giustificata dall'audit statico.
- Ricontrollati i test JVM `ChatHistoryValidationTest` e `OnlineAssistantClientTest`: coprono validazione ruoli/ID/payload, ID stabile e legacy, limiti messaggi e parser SSE (framing, CRLF, heartbeat, errori, EOF e campi sconosciuti).
- Backend/documentation CI [45288035460](https://github.com/damianoavvocato-star/SuperIA/actions/runs/45288035460) sul commit `d970de1dc97c1375f678c4913be61544250b391d`: **SUCCESS**. Tracker CI [45288042336](https://github.com/damianoavvocato-star/SuperIA/actions/runs/45288042336) sul commit `cc665f9bc5d8aaae278f921c517f8e08d2b7d004`: **SUCCESS**.
- Limite della verifica: si tratta di audit statico e CI; non equivale a `androidTest`, force-stop/process death, test su dispositivo o E2E di rete. Microfase 29 resta aperta e gate 36 bloccato. Nessun APK o servizio esterno attivato.


## Preparazione recovery Android — 24 novembre 2026
- Aggiornato `docs/DEVICE_SMOKE_TEST.md` con una sequenza riproducibile per process death reale, ripresa con lo stesso request ID/payload, Wi-Fi/mobile, sospensione, riavvio, cancellazione e controlli fail-closed.
- Audit statico della suite `ChatHistoryStoreInstrumentedTest`: sono presenti test per cifratura AES-GCM, chiave Keystore mancante, archivio corrotto, AtomicFile backup, cancellazione senza resurrection, migrazione legacy, concorrenza e payload pendente.
- Il test di ricreazione dello store è esplicitamente limitato allo stesso processo e non viene contato come simulazione di process death.
- Nessuna build o installazione APK è stata avviata; `connectedDebugAndroidTest` resta non eseguito perché genera/installa APK e il blocco APK è ancora in vigore.
- Microfase 29 resta **In attesa di verifica**; il protocollo è preparato, ma i test strumentali e le prove su telefono non sono stati eseguiti.


## Audit e correzione archivio documenti — 24 novembre 2026
- Audit statico di `LocalDocumentRepository` ha rilevato che `list()` ignorava gli archivi illeggibili (`mapNotNull`/`runCatching`) e usava una nuova chiave Keystore in lettura. In caso di chiave mancante i documenti potevano sparire dall'interfaccia e restare irrecuperabili con una chiave appena creata.
- Corretto: la lettura usa esclusivamente la chiave Keystore già esistente; un archivio illeggibile interrompe il caricamento con errore esplicito senza cancellare o nascondere i file. Nuovi import non creano una chiave sostitutiva se esistono già archivi.
- Corretto il recupero AtomicFile: `list()` considera anche backup `.enc.bak` e legge tramite `AtomicFile.openRead()`, consentendo il ripristino del backup dopo scrittura interrotta.
- La UI carica l'archivio su dispatcher IO e mostra l'errore di recupero invece di fallire in composizione. La cancellazione verifica che il file appartenga alla directory privata e corrisponda all'ID del documento.
- Aggiunti `LocalDocumentRepositoryInstrumentedTest` per lettura cifrata, backup-only, chiave mancante, archivio corrotto e rifiuto di path esterni. Sono test Android strumentali predisposti, **non eseguiti**: nessun APK di test generato/installato.
- Backend CI [45288625663](https://github.com/damianoavvocato-star/SuperIA/actions/runs/45288625663) sul commit `78f1d9e`: SUCCESS. Android unit CI sui commit successivi e backend CI recenti sono in coda/in corso al momento dell'aggiornamento; vedere [run Android 45288717504](https://github.com/damianoavvocato-star/SuperIA/actions/runs/45288717504) e [run Backend 45288717639](https://github.com/damianoavvocato-star/SuperIA/actions/runs/45288717639).
- Microfase 30 resta **parziale/in attesa di verifica runtime**: i test strumentali e OCR/import/export reali su dispositivo non sono stati eseguiti. Microfase 29 e gate 36 invariati.


### Autorizzazione test APK temporanei e avvio collaudo microfase 29 — 24 novembre 2026
- Su esplicita autorizzazione dell'utente, revocato il divieto limitatamente alla generazione/installazione di APK debug temporanei in CI per i test strumentali. Resta vietata la build release e la distribuzione dell'APK finale prima del gate 36.
- Aggiunta ProcessRestartRecoveryInstrumentedTest: due invocazioni separate verificano scrittura e lettura della cronologia pendente, request UUID, payload immutabile e memoria progetto.
- Aggiornato .github/workflows/android-build.yml: job JVM invariato; aggiunto job con emulatore Android API 35 che esegue i test strumentali di chat/documenti, poi il test di scrittura, adb shell am force-stop e il test di recupero in una nuova invocazione.
- Commit test 3b5c43b4b48df0d3652c0863d7584da5987f4186; commit workflow 22b54c6c2c75c530004d4d80ac0011481949538a.
- Run Android sul workflow aggiornato: [45289452674](https://github.com/damianoavvocato-star/SuperIA/actions/runs/45289452674), in esecuzione al momento dell'aggiornamento. Run JVM separata [45289429271](https://github.com/damianoavvocato-star/SuperIA/actions/runs/45289429271), in esecuzione.
- Fino all'esito delle run non dichiarare superati i test strumentali. La prova su telefono fisico, Wi-Fi/rete mobile e riavvio dispositivo resta distinta e non viene simulata dall'emulatore.


## Aggiornamento CI e documentazione — 24 novembre 2026
- Allineato `docs/DEVICE_SMOKE_TEST.md`: la precedente frase che vietava ogni APK intermedio è stata sostituita con l'autorizzazione circoscritta per APK debug temporanei in CI/emulatore. Commit documentazione: `2328406f798179c70dd8d0df3b5aafc36f1793d9`.
- Run Android [45289452674](https://github.com/damianoavvocato-star/SuperIA/actions/runs/45289452674), tentativo rilanciato: job `android-unit-tests` **SUCCESS**; job `android-instrumented-tests` ancora **IN_PROGRESS** all'ultimo controllo, step emulatore/test in esecuzione. Il recupero log GitHub ha restituito 404 BlobNotFound; non è quindi disponibile il dettaglio dei test in corso.
- Non conteggiare ancora la sequenza instrumented/process-restart come superata. Microfase 29 resta aperta; microfase 30 resta in attesa di verifica runtime. Nessuna prova su telefono fisico è stata eseguita. Nessun APK release, distribuzione, deploy, provider o servizio esterno è stato attivato.


### Correzione controllo process-death CI — 24 novembre 2026
- Corretto il controllo successivo a `adb shell am force-stop`: ora verifica la presenza di un PID numerico con `grep`, evitando il parsing CRLF fragile della precedente pipeline `tr`.
- Commit: `96c867ef84ec120eeccde3794de5121bcdc37265`.
- Backend CI [45403971830](https://github.com/damianoavvocato-star/SuperIA/actions/runs/45403971830): **SUCCESS**.
- Backend CI [45403894403](https://github.com/damianoavvocato-star/SuperIA/actions/runs/45403894403): **SUCCESS**.
- Android CI [45404458992](https://github.com/damianoavvocato-star/SuperIA/actions/runs/45404458992): **IN_PROGRESS** al controllo; entrambi i job erano in preparazione Gradle, test strumentali non ancora iniziati.
- La precedente run Android [45289452674](https://github.com/damianoavvocato-star/SuperIA/actions/runs/45289452674) risulta ancora bloccata nello step emulator/test; log non disponibili (404 BlobNotFound). Non conteggiare come successo.
- Microfase 29 aperta; microfase 30 in attesa di verifica runtime; nessun test su telefono fisico, release APK o servizio esterno.


### Aggiornamento 24 novembre 2026 — prima esecuzione test strumentali 29–30
- Commit CI esaminato: `783637a9b2877bcf3ebe94b31d8aad507d1a6744`.
- Android JVM: job `android-unit-tests` **SUCCESS**.
- Emulator API 35: job `android-instrumented-tests` **FAILURE**. Il report XML indica **0 test eseguiti** e `Instrumentation run failed due to Process crashed`; non è quindi un fallimento di asserzioni e non prova né smentisce il comportamento delle classi sotto test.
- Diagnostica caricata come artifact GitHub Actions `android-instrumented-test-reports` (ID `14939369301`). Il log UTP conferma installazione dei due APK debug temporanei e crash del processo instrumentation; non contiene lo stack trace nativo/Java necessario per attribuire la causa.
- Commit `c6a7bba04e9a49a3b58045690f2cb27bc93d02e1`: il workflow ora raccoglie logcat, stato instrumentation e lista dei runner installati in caso di crash e li allega all'artifact. In attesa della nuova run per identificare la causa.
- Micro-fasi 29 e 30 **restano aperte**: nessun test strumentale è ancora stato eseguito con esito verificabile. Nessun test su telefono fisico, nessuna build release o distribuzione.


### Correzione workflow emulatore — 24 novembre 2026
- Esaminati i log completi della run Android [45483033138](https://github.com/damianoavvocato-star/SuperIA/actions/runs/45483033138): il runner emulatore si avvia correttamente, ma lo script si interrompe prima di Gradle con errore shell `Syntax error: end of file unexpected (expecting "}")` sulla definizione di funzione `run_instrumented_tests()`.
- Causa identificata: l'azione emulator-runner esegue le righe dello script tramite invocazioni shell separate; la definizione multilinea della funzione non persiste tra le invocazioni. Nessun test strumentale è stato eseguito in questa run; l'artifact contiene solo la lista instrumentation vuota.
- Corretto il workflow eliminando la funzione e rendendo ogni chiamata Gradle e la relativa raccolta diagnostica un singolo comando shell. Il controllo force-stop resta separato.
- Commit fix: `a3302498c9b460f3a334ab0d24e4e157c980d701`. Nuova run automatica da verificare.
- Android JVM: **SUCCESS**; backend: **SUCCESS**. Micro-fasi 29 e 30 restano aperte: nessuna prova strumentale completata. Nessun test su telefono fisico, nessuna build release/distribuzione e nessun servizio esterno attivato.


## Aggiornamento hosting — 24 novembre 2026
- Verificata la struttura effettiva del backend: `services/api/index.py` esporta già l'istanza FastAPI `app`; `services/api/requirements.txt` dichiara le dipendenze runtime e il test `test_vercel_entrypoint.py` controlla l'entrypoint.
- Le istruzioni ufficiali Vercel confermano che `index.py` è un entrypoint FastAPI riconosciuto; con Root Directory `services/api` non serve creare un wrapper aggiuntivo o un `vercel.json` catch-all.
- Aggiunta checklist di configurazione Preview, variabili server-side, test health/readiness, SSE, PostgreSQL e firewall nel documento `docs/VERCEL_HOBBY_PREPARATION.md`.
- Confermato da Prisma che Free prevede 200.000 operazioni/mese, 2 GB e nessuna carta; non include backup automatici e al limite le query si fermano. Non è stato creato alcun database.
- Vercel Hobby è gratuito per uso personale ma non è stata verificata la registrazione senza carta per l'account/paese dell'utente. Questo resta un passaggio manuale obbligatorio; non fare trial Pro, non inserire carta e non effettuare deploy senza verifica.
- Nessun account, progetto Vercel, database, segreto, provider AI o deployment è stato creato/attivato. Backend online e chat Android restano non operativi.
- Microfasi backend/staging non chiuse: necessarie registrazione Hobby senza carta, import Preview, PostgreSQL, segreti, firewall rate-limit pubblicato e testato, SSE end-to-end e provider gratuito reale approvato.



### Correzione preventiva ambiente Vercel — 25 novembre 2026
- Rilevamento automatico del runtime tramite `VERCEL=1` e `VERCEL_ENV`: Production viene trattato come production, Preview come staging, anche senza `SUPERIA_ENVIRONMENT` personalizzata.
- In entrambi gli ambienti il backend rifiuta SQLite e richiede `SUPERIA_DATABASE_URL` PostgreSQL; la presenza di `SUPERIA_AUTH_DB` non consente più il fallback a storage effimero.
- In locale, fuori da Vercel, resta invariata la modalità development per SQLite.
- Commit codice: `739a9a3ae5fb16e71b96eb6192ff574525b57f80`; commit test: `9b2d19065e3a0a7fbafe00d4567cbb074437d579`; commit documentazione: `20de12c2f4c74849139f48413b5d570cd96c863d`.
- Aggiunti test per Vercel Production senza configurazione custom, Preview e PostgreSQL configurato. Esito CI non ancora verificato.
- Nessun account, database, segreto, provider o deployment è stato creato. Il pairing resta disabilitato finché non è confermato il rate limit gateway effettivo.


### Rafforzamento fail-closed Vercel — 25 novembre 2026
- Revisione del controllo precedente: la variabile di piattaforma `VERCEL=1` ora prevale sempre su `SUPERIA_ENVIRONMENT`, così un valore custom `development` non può riabilitare SQLite in Preview/Production.
- Aggiunti test specifici per downgrade tentato sia in Production sia in Preview.
- Commit logica: `b290eb875dfb633acbb67393590fd76924c3fba0`; commit test: `c30e5ff5c076ba66b5d0a8412ddfc2185d446156`.
- Stato CI non verificabile tramite i controlli disponibili al momento; non dichiarare i test superati finché GitHub Actions non mostra un'esecuzione completata.


### Isolamento dei test Vercel — 25 novembre 2026
- Il fixture helper dei test rimuove anche `VERCEL` e `VERCEL_ENV` prima di impostare i valori specifici di ciascun test, evitando dipendenze dall'ambiente del runner.
- Commit: `2c7882ada509b686174cbfcacf2ef7bb20e23902`. Esito CI non ancora disponibile tramite i controlli consultabili.


### Hardening stato router su Vercel — 25 novembre 2026
- Audit ha rilevato che `FreeOnlyRouter` determinava l'ambiente solo da `SUPERIA_ENVIRONMENT`: una variabile custom `development` avrebbe potuto consentire `SUPERIA_ROUTER_STATE_DB=/tmp/...` anche su Vercel.
- Corretto: `VERCEL=1` prevale sempre; Preview è staging e Production è production. PostgreSQL è richiesto anche per lo stato del router; nessun fallback SQLite temporaneo in quei runtime.
- Test aggiunti: Preview/Production senza PostgreSQL e Production con override development ma stato router SQLite vengono rifiutati.
- Codice: `ca5a7e9c6b1a575e370ba3c332a72358e441a725`; test: `e44d38af7535778664ab615e943b7ad819d3077e`. CI da verificare.


### Verifica backend — idempotenza concorrente e hardening SSE — 25 novembre 2026
- Run Backend tests [45650079235](https://github.com/damianoavvocato-star/SuperIA/actions/runs/45650079235): **SUCCESS**. La suite completa ha verificato il claim concorrente: due chiamate simultanee con lo stesso dispositivo/ID producono un solo lease `claimed` e un risultato `processing`.
- Correzione del test introdotta nel commit `e3cea74238fb2b11e250f45175f2fc0092033406`; non sono stati modificati i vincoli di produzione.
- Hardening SSE: commit codice `0446d0dcdfc2c2f009fd1fb8ac465e25994a8c83`; commit test `b137a8601bfd4b1cd394a485719253900876e7ea`.
- Il backend ora accetta soltanto i nomi evento `delta` e `done`; un evento provider non previsto viene trattato come errore retryable. Dopo `done` interrompe il consumo dello stream e chiude l'iteratore, senza elaborare eventi successivi.
- Run Backend tests [45687252959](https://github.com/damianoavvocato-star/SuperIA/actions/runs/45687252959): **SUCCESS**, inclusi i test contro event injection e dati successivi a `done`.
- Questi risultati validano la suite backend in CI, non il provider AI reale, il deploy HTTPS, il database persistente di produzione, il pairing protetto da WAF o l'esperienza Android end-to-end.
- Micro-fase 36 resta **bloccata** dai prerequisiti esterni già elencati. Microfasi Android 29–30 restano aperte per le verifiche strumentali/device non completate. Nessun APK release, provider, hosting o database esterno attivato.



### Correzione fixture SSE e verifica cancellazione stream — 25 novembre 2026
- Il test anti-iniezione SSE è stato corretto per includere un vero carattere di nuova riga nel valore evento; Backend tests [45687491112](https://github.com/damianoavvocato-star/SuperIA/actions/runs/45687491112): **SUCCESS**, suite completa superata.
- Precisazione sull'idempotenza: `test_stream_request_id_rejects_an_already_processing_duplicate` prepara un claim già in stato `processing` e verifica il rifiuto HTTP 409; separatamente, `test_concurrent_claims_only_grant_one_lease` usa `Barrier` e `ThreadPoolExecutor` per avviare due claim simultanei e verifica un solo lease `claimed` e l'altro `processing`. Il test di race reale è presente nel commit `e3cea74238fb2b11e250f45175f2fc0092033406` e nella suite Backend tests [45650079235](https://github.com/damianoavvocato-star/SuperIA): **SUCCESS**.
- Aggiunto `test_cancelled_chat_stream_releases_lease_and_closes_provider`: consuma un delta, simula la cancellazione del client durante l'attesa del provider e verifica chiusura dell'iteratore e rilascio del lease allo stato `failed`. Commit test: `e82ec2fb5e5b727c9f97f2bbe8ddda976b79acb8`; commit di chiarimento asserzioni: `8ae3322f7a5a91c927b487a661cd4062d6132aab`.
- La verifica CI del nuovo test di cancellazione è in attesa di un riscontro GitHub Actions consultabile; non dichiarare il test superato fino al completamento del workflow.
- I test backend in CI non dimostrano ancora pairing pubblico, provider AI reale, PostgreSQL di produzione, deploy HTTPS o chat Android end-to-end. Gate 36 resta bloccato dai prerequisiti esterni; microfasi Android 29–30 restano aperte per i test strumentali non completati. Nessun APK release, servizio esterno, database o provider è stato attivato.

- Estensione successiva del test di cancellazione: dopo aver verificato `failed` e chiusura dell'iteratore, il test prova a reclamare immediatamente lo stesso `request_id` con lo stesso payload e verifica un nuovo lease. Commit: `5c228d2a392335b7d45fcfeb8662dd9d300e2d88`. Il wrapper GitHub disponibile non espone l'elenco completo dei workflow push; lo stato CI di questo commit non è stato quindi confermato e resta da verificare dalla pagina Actions.


## Nuova funzionalità approvata — chat multiple, progetti separati e cancellazione completa — 25 novembre 2026
- L'utente ha approvato la possibilità di creare più chat/progetti indipendenti, passare da un progetto all'altro e conservare separatamente cronologia, memoria, documenti e file.
- Requisito di eliminazione: cancellare definitivamente i dati della chat e gli output attribuiti ad essa, incluse copie private dell'app e copie esportate nella Galleria quando Android consente la rimozione.
- Specifica dettagliata aggiunta in `docs/MULTI_CHAT_PROJECTS_AND_DELETION_PLAN.md` (commit `0a2d38de32cf2cdc701d81e4dd920d09939eb7bc`).
- Vincoli Android: le copie in MediaStore create da SuperIA saranno tracciate per chat; se il sistema richiede consenso, la cancellazione attende il dialogo Android. Non si eliminano file preesistenti/importati o copie esterne non più controllabili; gli esiti parziali devono essere espliciti.
- Audit iniziale: l'archivio corrente `ChatHistoryStore` conserva una sola cronologia cifrata e una memoria progetto globale; `LocalDocumentRepository` conserva documenti in un archivio privato condiviso. Non esiste ancora un'associazione per chat ID sufficiente per cancellare selettivamente.
- Stato: **specifica approvata, implementazione da avviare**. Prossimo passo: audit completo delle dipendenze di persistenza/UI, poi modello multi-chat cifrato con migrazione legacy atomica. Nessun test nuovo eseguito, nessun APK, deploy, provider o servizio esterno attivato.


### Audit iniziale multi-chat e cancellazione — 25 novembre 2026
- Verificati staticamente `ChatHistoryStore.kt`, `AssistantChatPanel.kt`, `LocalDocumentRepository.kt` e `MainActivity.kt`.
- Confermato: una sola cronologia cifrata `conversation_history.enc`, una sola memoria globale `project_memory.enc`, documenti condivisi in `filesDir/documents`, UI senza elenco conversazioni né ID chat.
- Il pulsante attuale `Svuota` elimina soltanto la cronologia globale, non è ancora una cancellazione completa chat/progetto.
- L'import documenti conserva una copia cifrata globale e la UI la rende consultabile nelle chat successive; non attribuire retroattivamente tali file a una nuova chat né cancellarli automaticamente.
- L'esportazione TXT usa un URI scelto dall'utente e non è attualmente tracciata; non dichiarare che SuperIA possa cancellare copie esterne già esportate.
- Audit dettagliato: `docs/MULTI_CHAT_INITIAL_AUDIT_2026-11-25.md` (commit `0d1b7036856f204ed3bec9a0782940c67ec3ed94`).
- Prossimo step implementativo: progettare/aggiungere archivio cifrato multi-chat con migrazione legacy atomica, preservando memoria e richieste pendenti. Nessuna modifica runtime né test sono stati eseguiti in questo audit.


### Primo incremento implementativo — indice chat/progetti cifrato — 25 novembre 2026
- Aggiunto `ChatWorkspaceStore.kt`: indice locale cifrato AES-GCM con chiave dedicata Android Keystore e scrittura AtomicFile; supporta creazione di chat/progetti con UUID, elenco, rinomina e archiviazione/ripristino.
- Aggiunti test strumentali per persistenza tra istanze, ID distinti, isolamento rinomina/archiviazione, cifratura a riposo, rifiuto indice corrotto e input non valido.
- Commit codice: `004b9cb2fbc331c3ef5c56e5c8c366515da2d1bf`; commit test: `1d155cfbdaac328129258bfc083f1c8d0c3ce730`.
- **Limite esplicito:** il registro è soltanto il primo livello dati. Non è ancora collegato alla UI, alla cronologia/memoria per chat o ai documenti. La vecchia cronologia `conversation_history.enc` e la memoria `project_memory.enc` restano intatte e non vengono migrate o cancellate. Non esporre ancora la cancellazione chat: prima occorre implementare archivi separati e cancellazione coordinata per ID.
- Test strumentali aggiunti ma non ancora eseguiti/confermati in CI; nessun APK generato, nessun test su telefono, nessun servizio esterno attivato.


### Architettura isolamento cronologia/memoria — 25 novembre 2026
- Tracciato il flusso reale in `AssistantChatPanel`: store singolo, stato Compose caricato una volta, memoria globale, persister streaming e retry legati allo store iniziale; il repository documenti è condiviso.
- Definita migrazione conservativa: workspace legacy stabile, copia byte-per-byte degli archivi già cifrati con la chiave esistente, verifica destinazioni e marker durevole prima di trattare i vecchi percorsi come obsoleti. Nessuna cancellazione dei vecchi archivi nella prima migrazione.
- Specificati i requisiti per coroutine/stream: ID workspace immutabile per ogni richiesta; navigazione bloccata durante generazione o job sempre vincolato al workspace d'origine; mai cambiare il target di scrittura di un retry pendente.
- Definito isolamento futuro documenti sotto directory per workspace e cancellazione coordinata prima della rimozione dall'indice.
- Documento: `docs/MULTI_CHAT_DATA_ISOLATION_ARCHITECTURE.md`, commit `2e255fa9d89037103efbdd5333f5950588ba0f5c`.
- Nessuna modifica runtime in questo incremento; nessuna migrazione eseguita, nessun dato legacy toccato, nessun test o APK dichiarato. Il registro cifrato e i test strumentali del precedente incremento restano in attesa di CI verificabile.


### Isolamento archivio cronologia e memoria per workspace — 25 novembre 2026
- `ChatHistoryStore(context, workspaceId)` ora supporta percorsi AtomicFile e SharedPreferences distinti per UUID workspace; l'uso senza ID mantiene i nomi e il comportamento legacy esistenti.
- La cifratura AES-GCM continua a usare la chiave non esportabile Android Keystore già esistente: gli archivi dei workspace sono separati ma restano cifrati a riposo.
- `clearLegacyLocalHistoryOnce()` rifiuta esplicitamente qualsiasi store associato a un workspace, impedendo che la pulizia del vecchio archivio venga invocata accidentalmente da una nuova chat.
- Codice: commit `38f03b20ca5c0ddca52f8defb57b77f2b1d2789b`.
- Test strumentali aggiunti per verificare isolamento di due cronologie e due memorie, persistenza dopo ricreazione dello store, preservazione dell'archivio legacy e blocco della pulizia legacy da workspace: commit `8b3309bde33950c6f25f0e418cc51f1b6049ff97`.
- **Test non ancora eseguiti/confermati**. Nessuna migrazione automatica è stata eseguita; i dati legacy restano nei percorsi originali. La UI non usa ancora il nuovo costruttore e non espone ancora chat/progetti multipli.
- Prossimo passo: migrazione legacy idempotente e verificata, poi isolamento documenti e collegamento UI. Nessun APK, deploy, provider o servizio esterno attivato.


### Migrazione non distruttiva del workspace legacy — 25 novembre 2026
- Aggiunto workspace stabile `00000000-0000-4000-8000-000000000001` per la conversazione preesistente.
- Migrazione copia byte-per-byte gli archivi AES-GCM di cronologia e memoria e verifica la lettura della destinazione; conserva intatti i file sorgente e interrompe se rileva contenuti di destinazione differenti.
- Marker di completamento durevole, migrazione ripetibile e chiamata integrata prima del caricamento della chat.
- Rimosso dal percorso di avvio il richiamo a `clearLegacyLocalHistoryOnce()`: non deve cancellare la cronologia esistente durante l'avvio multi-chat.
- Test strumentale aggiunto per verificare contenuti, payload pendenti `requestId`/`requestMessages`, uguaglianza byte-per-byte e retry della migrazione.
- Codice: `4a072312`, `452fe5ff`, `29728fa`, `9447cdaf`; test: `fec715e4`.
- Test CI ancora da verificare. Nessun APK rilasciato; nessun dato sorgente cancellato.


### Directory documenti isolate per workspace — 25 novembre 2026
- `LocalDocumentRepository` accetta un UUID workspace e usa `filesDir/documents/<UUID>/`; il costruttore senza ID conserva esattamente il percorso legacy.
- Cifratura AES-GCM, chiave Keystore, AtomicFile e controlli dimensione restano invariati. I documenti esistenti non vengono spostati né duplicati.
- Test strumentale aggiunto per isolamento tra due workspace e archivio legacy.
- Codice: `77dc9701`; test: `d5568d7c`. CI Android in attesa.
- La UI continua a usare il repository legacy fino al collegamento della selezione chat. Nessuna cancellazione documenti o media eseguita.



### Verifica CI e correzione compilazione — 25 novembre 2026
- Il workflow Android sul commit `fec715e4` ha rilevato un errore Kotlin: il nuovo ID legacy era stato inserito in un secondo `companion object`. Corretto spostando la costante nel companion già esistente: commit `5154181e1e757b7f5be2132201d9f2cfe83adb58`.
- Il precedente run Android `45691128529` è fallito per crash del processo instrumentation/emulatore prima dell'esecuzione dei test (`INSTRUMENTATION_FAILED`, `Process crashed`); non è un esito di test funzionali superati né una prova di bug applicativo. Run: https://github.com/damianoavvocato-star/SuperIA/actions/runs/45691128529
- I nuovi workflow Android sul commit `5154181e` sono in coda; compilazione e test della migrazione e dell'isolamento documenti restano non confermati fino alla conclusione.

- Correzione successiva: il companion del `ChatWorkspaceStore` è privato e il test Android non poteva accedere alla costante. L'ID stabile è ora una costante top-level `internal`, usata anche dai test: commit `7479c4e4`, `0ac4e4f7`, `ba2ba00b`.
- Il run Android `45693657335` ha confermato il problema di visibilità nel target `compileDebugAndroidTestKotlin`; non è ancora una verifica dei test di migrazione. La correzione è in attesa del nuovo workflow.


 
### Primo collegamento UI multi-chat — 25 novembre 2026
- `AssistantChatPanel` ora carica la migrazione legacy prima di costruire lo store attivo e usa `ChatHistoryStore(context, selectedWorkspaceId)`; il workspace storico è selezionato inizialmente.
- Aggiunti comandi «Nuova chat» e «Progetto», selettore delle chat/progetti non archiviati, rinomina e archiviazione. Il cambio workspace è disabilitato durante generazione o importazione; la selezione azzera il contesto allegato temporaneo.
- Cronologia e memoria si ricaricano dallo store del workspace selezionato; il repository documenti viene chiamato con lo stesso UUID. Nuovi documenti vengono salvati nella directory dedicata.
- Aggiornati i testi UI per non promettere più che gli allegati siano condivisi tra chat.
- Commit UI `035b3dbd`; testi `daa60f10`; commenti store `cb41ead9`.
- Android CI sul commit UI iniziale era in corso al momento dell'aggiornamento; le modifiche successive hanno generato nuove run. Non dichiarare compilazione o test superati finché non è disponibile il risultato sul commit aggiornato.
- Limiti noti: archiviate non ancora consultabili/ripristinabili dalla UI; eliminazione definitiva con pulizia coordinata dei documenti/media non ancora implementata. Nessun dato viene cancellato automaticamente.



### Navigazione archivio chat — 25 novembre 2026
- Aggiunti filtro «Archiviate» e azione «Ripristina»; il ripristino riporta la chat nell'elenco attivo senza ricreare o spostare i dati.
- Commit UI archivio: `422f5f05`.
- La run Android `45694203120` sul commit `daa60f10` ha completato con successo il job `android-unit-tests`; i job strumentali risultavano ancora in corso. Questo esito non copre le modifiche successive né equivale a test su telefono fisico.
- Run Android per il commit più recente `422f5f05`: `https://github.com/damianoavvocato-star/SuperIA/actions/runs/45694345545` (in coda al momento della verifica).
- Restano da implementare eliminazione definitiva coordinata e pulizia dei media generati. Nessun contenuto è stato eliminato.

- Correzione di isolamento UI: le liste Compose di messaggi e memoria sono ora chiave anche per l'identità dello store attivo, non soltanto per il contenuto caricato. Questo evita che due chat entrambe vuote riutilizzino accidentalmente lo stesso stato Compose. Commit `69c0d817`.
- Nuova CI Android sul commit `69c0d817`: `https://github.com/damianoavvocato-star/SuperIA/actions/runs/45694421403` in coda al momento della verifica.

### Cancellazione definitiva per chat/progetto — primo incremento
- Aggiunto coordinatore fail-closed ChatWorkspaceDeletion: preflight cronologia, memoria e documenti; pulizia UUID-scoped; rimozione dell'indice come ultimo passo; workspace legacy protetto; creazione di chat vuota alternativa se si elimina l'ultima attiva.
- Aggiunto pulsante «Elimina» con conferma esplicita nella UI. Il comando è disabilitato durante generazione/importazione/salvataggio memoria.
- Pulizia cronologia/memoria include AtomicFile e .bak, e preferenze private del solo workspace. Pulizia documenti è confinata alla cartella UUID; file sconosciuti bloccano la cancellazione.
- Test strumentali aggiunti: eliminazione di A preservando B e legacy, blocco eliminazione legacy, verifica backup, blocco su file sconosciuti.
- Audit media: nessuna generazione/salvataggio MediaStore nativa rilevata; Renderforest è un servizio web esterno; esportazioni CreateDocument sono esterne e non vengono rimosse. La Galleria non viene modificata.
- Commit principali: 4448a09c, 26a7058f, 93e69650, 467c3328, 7f255d87, 439e71a6, a4fae5c3, c5f26c98.
- CI Android più recente al momento della nota: 45695040036 (f29c14de) in coda; nessuna prova strumentale conclusa per questo incremento. Non distribuire APK sulla base del solo codice committato.

- Ulteriore correzione di usabilità: la selezione del workspace attivo viene ora salvata nelle preferenze locali e ripristinata all'avvio; se il workspace non esiste più, la UI ripiega su uno spazio valido. Commit b12d14e8.
- CI Android sul commit codice/test b12d14e8 in attesa di esecuzione: verificare la run più recente prima di considerare conclusa la fase.

- Isolato anche il contesto scelto da Documenti: la MainActivity lo indicizza per workspace e AssistantChatPanel lo accetta soltanto quando l'ID proprietario coincide con quello selezionato. Il contesto in memoria viene rimosso alla cancellazione del workspace. Commit UI: b29e3f1f, 4ad45d02, a4e3f495, 2302fb76, e0c2d07d.
- La conversazione legacy è eliminabile dopo che il marker di migrazione è verificato; le copie storiche globali vengono eliminate insieme alla chat, mentre la raccolta Documenti generale/OCR rimane separata e non attribuita al workspace. La migrazione non ricrea una conversazione legacy già eliminata. Commit: 0d78b5c3, 4e85c811, 10f92d2a, 8f5121dc, 37a4bca7, e7207601, f894155e, 31fd2633.
- Run Android per il commit di test più recente 31fd2633: https://github.com/damianoavvocato-star/SuperIA/actions/runs/45696080470 (in coda al momento dell'ultimo controllo). Alcune run precedenti hanno completato i job unitari e di build APK debug, ma il job strumentale emulator è rimasto in corso; nessuna validazione completa dell'incremento è ancora dichiarata.

### Ultime correzioni di sicurezza e isolamento — 25 novembre 2026
- La cancellazione della conversazione legacy è consentita soltanto dopo marker di migrazione verificato; rimuove anche le copie sorgente storiche e le preferenze legacy, senza ricreare la chat al successivo avvio. Il flusso è idempotente anche se la cronologia legacy sorgente è più vecchia della conversazione attuale.
- Il contesto documentale temporaneo scelto dal pannello Documenti è indicizzato per ID workspace; la chat lo usa solo se il proprietario coincide con il workspace attivo e la cancellazione rimuove la relativa voce in memoria.
- La raccolta generale Documenti e il dizionario OCR restano globali e non attribuiti a una chat; non vengono cancellati eliminando un progetto. File esportati dall'utente in altre app e contenuti di servizi esterni (es. Renderforest) non sono controllabili da SuperIA.
- Commit recenti di correzione: 5e35d939, f8faa195, 2bb86be9; documentazione architettura aggiornata in c7a6e6b6.
- Run Android sul commit più recente con modifiche Android: https://github.com/damianoavvocato-star/SuperIA/actions/runs/45696319701 (in coda). Run precedenti hanno completato unit test e build temporanea APK in alcuni commit, ma i job emulator strumentali sono rimasti in corso; l'incremento attuale non è ancora validato completamente.


### Verifica CI Android aggiornata — 26 novembre 2026
- Controllato il run Android `45696319701` sul commit `2bb86be98171a70a11a1acf7ac257598422ba818`.
- `android-unit-tests`: **success**. Compilazione Kotlin app e test Android è arrivata a termine; il job unitario è superato.
- `android-physical-device-test-apks`: **success** nella sola generazione degli APK temporanei di test. Non è stato avviato alcun rilascio né distribuzione; nessun nuovo APK è stato consegnato o installato sul telefono.
- `android-instrumented-tests`: **failure infrastrutturale/emulatore**. Gradle ha compilato app e test, ma il runner ha avviato 0 test e ha terminato con `Instrumentation run failed due to Process crashed`; non è quindi un fallimento attribuibile a un test funzionale specifico, né una validazione positiva dell'incremento.
- Workflow backend sul commit documentale `ff4cf6278b9fe6202ff1a1ae6ae3cb491c1902dc`: **success** (`45696378360`).
- Stato: codice multi-chat presente su `main`; unit test e compilazione superati; suite strumentale emulator ancora non verificata. Non dichiarare completata la verifica end-to-end né la cancellazione reale sul dispositivo. Prossimo passo: isolare il crash dell'instrumentation runner e ripetere la suite senza modificare dati utente o attivare servizi esterni.


### Rifinitura recupero dopo cancellazione parziale — 26 novembre 2026
- In caso di errore durante la cancellazione, la UI rilegge ora l'indice workspace prima di mostrare l'errore. Se il coordinatore aveva già creato una chat di fallback prima di interrompersi, questa compare subito nell'elenco e l'utente può riprovare senza riavviare l'app.
- Modifica su `main`: commit `2dea1b02f2ba68c944394ae6c4249b979f61cf30`.
- Verifica Android della modifica appena inviata: in attesa della nuova run CI. La suite emulator precedente resta non verificata per crash del processo instrumentation prima dell'avvio dei test.


### Diagnosi terzo tentativo emulatore Android — 26 novembre 2026
- Run Android `45802841443` sul commit `f2e6e73e1675aeffa051c2862d8cc7b889aab8ff`: `android-unit-tests` **success**, `android-physical-device-test-apks` **success** (solo APK debug temporanei), `android-instrumented-tests` **failure**.
- Il report XML conferma `tests=0`, `failures=0` e `Instrumentation run failed due to Process crashed`: nessun test strumentale è stato eseguito.
- Analisi dell'artefatto diagnostico `15109107059`: il logcat registra `SIGABRT` nel thread `bt_stack_manage` del processo `com.android.bluetooth`; il device UTP inoltre segnala permesso negato per `/sdcard/Android/media/it.superiaprivata.app/additional_test_output`. Non vi è evidenza sufficiente per attribuire il crash al codice SuperIA.
- Correzione CI su `main`, commit `b1d0f02c3d962ae80b4a68b4048f83bb073d2871`: immagine emulatore ridotta da API 35 Google APIs a API 34 AOSP default per isolare i crash dei servizi Google/Bluetooth nell'emulazione TCG. La correzione è sperimentale; richiede nuova CI.
- Backend run `45802841352`: **success**. Nessun APK distribuito/installato e nessun test su telefono fisico.


### Verifica strumentale Android 14 AOSP — 26 novembre 2026
- Run Android `45811087356` sul commit `b1d0f02c3d962ae80b4a68b4048f83bb073d2871`: `android-unit-tests` **success**, compilazione e APK temporanei di test **success**; backend run `45811087165` **success**.
- La suite strumentale è partita ed ha eseguito **38 test**: 34 superati e 4 falliti. Non è stato un crash dell'emulatore: i test sono stati eseguiti.
- L'analisi dei fallimenti evidenzia un test di concorrenza che supera il timeout di 30 secondi su TCG; il test condivideva inoltre l'archivio legacy globale con gli altri test, quindi un worker lento poteva contaminare i test successivi. Correzione: archivio workspace UUID isolato, carico concorrente ridotto e timeout più realistico.
- Correzione UI: l'importazione documentale conserva l'ID del workspace che ha aperto il selettore; la navigazione tra workspace è bloccata mentre il selettore è aperto o l'importazione è in corso. Questo evita di salvare il documento nel progetto sbagliato.
- Nessun APK è stato consegnato o installato sul telefono; nessun test fisico o rilascio eseguito.


### Verifica test strumentali e correzione script CI — 26 novembre 2026
- Run Android `45827701798` sul commit `a51bb61268d3de997a59f4ac50879f9a1baabd14`: unit test **success**; build degli APK debug/test temporanei **success**; backend run `45827701660` **success**.
- La suite emulator Android 14 AOSP ha eseguito **38/38 test: 0 falliti, 0 saltati**. Il test separato `writePendingStateForProcessRestart` ha completato **1/1** senza errori.
- Il job complessivo è tuttavia terminato **failure dopo i test**: lo shell step di verifica post-`force-stop` ha restituito `Syntax error: end of file unexpected (expecting "fi")`. Il log mostra che i test erano già terminati correttamente; non si tratta di un test applicativo fallito.
- Correzione in corso su `main`: rimosso il blocco condizionale shell ridondante dopo `adb shell am force-stop`. Il test successivo di recovery verifica direttamente il recupero del processo/stato; il comando force-stop rimane.
- Nessun APK consegnato/installato, nessun test su telefono fisico, nessun rilascio o attivazione backend/provider.


### Diagnosi e correzione verifica process-restart — 27 novembre 2026
- Run Android `45837855804` sul commit `9dc9e73679b7a872bcfef7c91c4a8398e33e64d6`: unit test **success**; build APK temporanei **success**; backend run `45837855673` **success**.
- Test strumentali emulator API 34: suite principale **38/38 passati**; `writePendingStateForProcessRestart` **1/1 passato**; `verifyPendingStateAfterProcessRestart` **1/1 fallito** con archivio vuoto dopo force-stop. Il job è quindi correttamente fallito; il controllo shell non era più il problema.
- Il workflow eseguiva la verifica finale richiamando una seconda volta `connectedDebugAndroidTest`, che può reinstallare i pacchetti di test/app e interferire con la persistenza tra le due invocazioni. Modificato il flusso: dopo il force-stop del solo package app, la verifica viene lanciata direttamente con `adb shell am instrument`, senza un nuovo task Gradle/installazione; output controllato esplicitamente per `OK (1 test)` e `FAILURES!!!`.
- La nuova esecuzione deve confermare la persistenza reale tra processi; non considerare ancora superato il test fino al suo esito.
- Nessun APK consegnato/installato sul telefono, nessun test fisico, nessun rilascio o attivazione backend/provider.

### Verifica CI process-restart — 27 novembre 2026 (run 45954167172)
- Sul commit `bff3fedc4f6024363841e218766cb7ea0d18e9bf`: unit test Android **success**; build degli APK debug/test temporanei **success**; backend run `45954167131` **success**.
- Suite strumentale principale **38/38 passati**; `writePendingStateForProcessRestart` **1/1 passato**.
- La verifica diretta finale non ha raggiunto il test: `adb shell am instrument` ha restituito `INSTRUMENTATION_FAILED`. L'artefatto mostra che `pm list instrumentation` iniziale era vuoto; il task Gradle precedente non aveva lasciato installato il package runner per la chiamata diretta. Non è un fallimento dell'asserzione di recupero: il test finale non è stato eseguito.
- Correzione su `main`, commit `1f5067bf0d7134dcfbf5173d43ad9da4db5f31f1`: reinstallazione esplicita del solo APK `app-debug-androidTest.apk` con `adb install -r` (senza rimuovere i dati dell'app), controllo che il runner risulti registrato tramite `pm list instrumentation`, poi force-stop dell'app e verifica diretta.
- Nuova CI necessaria per convalidare la correzione. Nessun APK consegnato/installato sul telefono, nessun test fisico, nessun deploy o provider attivato.


### Diagnosi e correzione installazione runner process-restart — 27 novembre 2026
- Run Android `46017581505` sul commit `1f5067bf0d7134dcfbf5173d43ad9da4db5f31f1`: unit test **success**; build APK temporanei **success**; backend run `46017581474` **success**.
- Il report conferma la suite principale eseguita e il test writer `writePendingStateForProcessRestart` **1/1 passato**. La verifica finale non è stata eseguita: dopo l'installazione del solo APK androidTest il runner compare in `pm list instrumentation`, ma `am instrument` restituisce `INSTRUMENTATION_FAILED`. Non è un errore dell'asserzione di recovery.
- Correzione CI su `main`: installare esplicitamente entrambi gli APK (app e androidTest) una sola volta con `adb install -r`, quindi eseguire direttamente writer, force-stop e verifier con `adb shell am instrument`. Si elimina la seconda invocazione Gradle e si impedisce che Gradle disinstalli/reinstalli i pacchetti tra le due prove. Il nuovo run dovrà verificare entrambi i risultati `OK (1 test)`.
- Nessun APK consegnato/installato sul telefono fisico; nessun deploy o provider attivato.


### Correzione controllo shell test process-restart — 27 novembre 2026
- Run Android `46020798071` sul commit `d21008c1e59fb0d7d15d71706621449baf9e0164`: suite emulator principale **38/38 superati** (XML: 0 failure, 0 error, 0 skipped); test writer `writePendingStateForProcessRestart` **1/1 superato**.
- Il workflow si è interrotto dopo il writer, prima del force-stop e della verifica finale, per un errore sintattico shell: l'action esegue ogni riga dello script separatamente e non supporta blocchi `if/then/fi` distribuiti su più righe.
- Correzione su `main`: controlli writer e verifier riscritti come singole righe shell con `test`, `grep` e blocco di diagnostica inline. Il test di recovery non è ancora convalidato; attendere il prossimo run.
- Android unit test, APK temporanei di test e backend **success**. Nessun APK consegnato/installato sul telefono fisico, nessun rilascio o servizio esterno attivato.


### Correzione finale isolamento shell process-restart — 27 novembre 2026
- Analizzato l'artefatto del run Android `46032584074`: report Gradle **38/38 test passati**, 0 fallimenti e 0 saltati; il test writer `writePendingStateForProcessRestart` **1/1 passato**.
- Causa esatta del job failure: l'emulator-runner esegue ogni riga dello script in un processo shell separato. Le variabili `write_status` e `verification_status` venivano assegnate su righe precedenti e risultavano vuote nel controllo successivo (`test: Illegal number`). Il verifier non era stato avviato.
- Correzione su `main`, commit `af0e2a6343895c5071896fd122d413d816543118`: ogni invocazione `adb shell am instrument`, cattura exit status, stampa output e controllo `OK (1 test)`/assenza `FAILURES!!!` sono ora nello stesso comando shell. Il force-stop resta tra writer e verifier.
- Nuovi run avviati: Android `46058183460`, backend `46058183407`. Entrambi erano in coda al momento dell'aggiornamento. Non dichiarare ancora superata la verifica di process restart finché il verifier non restituisce `OK (1 test)`.
- Nessun APK consegnato/installato sul telefono fisico, nessun test fisico, nessun rilascio o attivazione backend/provider.


### Verifica completa CI Android e recupero dopo arresto processo — 27 novembre 2026
- Run Android `46058183460` sul commit applicativo `af0e2a6343895c5071896fd122d413d816543118`: tutti e tre i job **success** (`android-unit-tests`, `android-instrumented-tests`, `android-physical-device-test-apks`).
- Report XML emulator API 34: **38 test, 0 failures, 0 errors, 0 skipped**.
- Diagnostica `process-restart-write.txt`: `OK (1 test)`; `process-restart-verification.txt`: `OK (1 test)`. La verifica finale è stata effettivamente eseguita dopo `adb shell am force-stop it.superiaprivata.app`, senza nuova installazione Gradle tra writer e verifier.
- Run backend `46058183407`: **success**; suite pytest backend superata.
- La causa precedente è risolta: le variabili shell venivano perse tra righe eseguite in shell separate; cattura status e controllo output sono stati accorpati nello stesso comando.
- Artefatto report emulator: `15227843683`; artefatto APK debug/test temporanei: `15227755914` (non installati sul telefono fisico, non distribuiti e con scadenza breve).
- Stato: test automatici Android unitari, strumentali e backend superati per questo commit. La prova non sostituisce test sul telefono fisico né valida l'invio chat con backend reale/provider. Nessun deploy, provisioning, APK release o attivazione provider effettuati.


### Rifinitura selezione workspace dopo archiviazione — 27 novembre 2026
- Audit della UI multi-chat: creazione chat/progetto, selezione, rinomina, archiviazione, filtro archiviate/ripristino ed eliminazione sono presenti nello stesso pannello, senza richiedere schermate separate.
- Corretto il caso limite in cui l'utente archivia l'ultima chat attiva rimasta (possibile dopo la rimozione del workspace legacy): la UI crea automaticamente una nuova chat vuota e la seleziona, evitando una schermata senza workspace attivo.
- Commit su `main`: `adbc2197c19020a0c6bd887bb60a454e5b870d3c`.
- CI avviata: Android run `46060796600`, backend run `46060796611`; entrambi ancora in esecuzione al momento della nota. Non dichiarare la modifica validata fino al completamento dei job.
- La modifica non tocca archivi delle altre chat e non cambia la policy di cancellazione. Nessun APK consegnato/installato sul telefono fisico, nessun deploy o provider attivato.

## Metodo di sviluppo aggiornato — priorità chat online
- Su richiesta dell'utente, le verifiche strumentali lente su emulatore sono rinviate al collaudo finale della chat online.
- Il workflow Android su push/PR esegue soltanto i test JVM rapidi. La suite emulator/process-restart è sospesa fino al completamento della chat online perché genera APK di test.
- Rimosso il job che assemblava e caricava APK debug temporanei a ogni modifica. Nessun APK viene generato durante lo sviluppo ordinario.
- Modifica workflow: commit `0e51309855c2f2dcbd9444ccf38a8d67d03f02f7`.
- Diagnosi operativa: Android dispone già del client HTTPS/SSE e del pairing individuale. La chat reale resta bloccata da backend non pubblicato/configurato e assenza di provider gratuiti attivi con verifiche account-level di no-card, hard-stop e privacy. Non aggirare i guard-rail né inventare un endpoint o credenziali.
- Hosting/database e provider richiedono ancora approvazione e configurazione esplicita; nessun account, servizio, chiave o pagamento è stato creato/attivato. Prossimo lavoro: preparare l'integrazione e rendere trasparente lo stato di connessione, poi eseguire un unico collaudo end-to-end quando l'infrastruttura autorizzata sarà disponibile.

## Aggiornamento provider prioritario — 27 novembre 2026
- Verificate le fonti ufficiali Cloudflare Workers AI aggiornate a novembre 2026. Workers Free dispone di 10.000 Neurons/giorno e le richieste oltre quota falliscono; il passaggio a Workers Paid comporta costi ed è escluso.
- Zero retention e no-training sono documentati per inferenza standard stateless; log, cache e funzionalità stateful restano esclusi dal progetto.
- Candidati da verificare a livello account: `@cf/zai-org/glm-4.7-flash` e `@cf/google/gemma-4-26b-a4b-it`; nessuno dei due è stato attivato. Non assumere che la presenza nel catalogo equivalga a conferma no-card/account Free.
- Rapporto aggiornato: [AI_PROVIDER_FREE_TIER_AUDIT_2026-11-23.md](AI_PROVIDER_FREE_TIER_AUDIT_2026-11-23.md), commit `efcf2a3b7f9f785b2d34e2f563b78595f621bcaf`.
- Fonti ufficiali: https://developers.cloudflare.com/workers-ai/platform/pricing/ ; https://developers.cloudflare.com/workers-ai/platform/data-usage/ ; https://developers.cloudflare.com/workers-ai/models/glm-4.7-flash/ ; https://developers.cloudflare.com/workers-ai/models/gemma-4-26b-a4b-it/ ; https://developers.cloudflare.com/changelog/post/2026-11-05-planned-model-deprecations/.
- Blocco ancora aperto: verifica no-card, hard-stop effettivo e creazione autorizzata del token; nessun account o segreto creato, nessun servizio attivato.

## Diagnostica connessione Android — 27 novembre 2026
- Aggiunto in Impostazioni il pulsante `Verifica indirizzo backend`, utilizzabile prima del pairing. Richiama `GET /health` via HTTPS e mostra se il processo backend risponde; il messaggio chiarisce che questo controllo non certifica database, pairing o provider IA.
- Il pulsante evita di inserire un codice pairing quando l'endpoint è scritto male o il servizio non è raggiungibile.
- Commit Android: `d205ae3a9d04fe44e370ac908db6000595fc96cd`.
- Non è stato eseguito alcun test su backend remoto, perché non esiste ancora un endpoint di staging autorizzato. La suite emulator è rinviata; i test JVM rapidi sono il solo controllo automatico ordinario.


## Hard-stop quota gratuita Cloudflare — 27 novembre 2026
- Verificato il codice reale del router: prima della correzione ogni HTTP 429 applicava solo un cooldown temporaneo. Per Cloudflare questo non distingueva l'esaurimento definitivo della quota giornaliera gratuita dagli altri limiti temporanei.
- Corretto `services/api/app/providers/free_router.py`: riconosce l'errore Cloudflare `3036` (quota gratuita giornaliera di 10.000 Neurons esaurita) sia nel flusso SSE sia nella richiesta non-streaming; disabilita persistentemente il provider nel database di stato, invece di riprovare ogni minuto. Nessun fallback verso piani/modelli a pagamento; un eventuale altro provider viene considerato solo se è configurato e attestato separatamente come gratuito.
- Aggiunti test automatici per entrambe le modalità: provider disabilitato dopo errore 3036, stato persistente dopo ricreazione del router e nessuna seconda chiamata al provider.
- Commit router: `9dc1d8f92e68dcbda92e14be12b89bbe9c6d5056`.
- Commit test: `b00f6b68e42f9b70c34afbdee4a9c04e66843fe6`.
- CI backend avviata sul commit test: run `46061807173` (queued al momento dell'aggiornamento). Il run precedente sul solo router `46061796374` era ancora in corso. Non dichiarare i test superati finché il run sul commit test non termina con successo.
- Nessun provider attivato, token creato, account Cloudflare collegato, backend pubblicato o costo autorizzato. La configurazione rimane disabilitata per impostazione predefinita.


### Allowlist rigida modelli Cloudflare Workers Free — 27 novembre 2026
- Rafforzata la configurazione Cloudflare: il router accetta esclusivamente i due modelli identificati nella documentazione ufficiale come disponibili sul piano Workers Free: `@cf/zai-org/glm-4.7-flash` e `@cf/google/gemma-4-26b-a4b-it`.
- La lista configurabile `SUPERIA_PROVIDER_CLOUDFLARE_FREE_MODEL_IDS` non può più autorizzare da sola un modello fuori da questa allowlist; il modello scelto deve essere presente sia nella lista esplicita sia nell'allowlist del codice.
- Aggiunti test per entrambi i modelli ammessi e per il rifiuto di un modello Cloudflare che richiede piano/crediti a pagamento.
- Commit router: `75725acf0d62868961ff9642634957d84760ecb7`.
- Commit test: `4e171aa58a340ba6deca5f01c1a7777f84d9120b`.
- Il test automatico precedente sul commit `b00f6b6` era ancora in esecuzione al momento della verifica; il nuovo commit test avvia un ulteriore run. Stato CI da confermare prima di dichiarare i test superati.
- Fonti ufficiali modello e piano gratuito: https://developers.cloudflare.com/changelog/post/2026-07-28-models-require-workers-paid/ e https://developers.cloudflare.com/workers-ai/platform/pricing/ .


## Readiness backend più rigorosa — 27 novembre 2026
- Audit del codice ha individuato un falso positivo: `/api/v1/readiness` restituiva `ready` anche con database e autenticazione funzionanti ma nessun provider AI configurato. La chat non avrebbe comunque potuto generare risposte.
- Corretto: ora `ready` richiede database operativo, schema autenticazione presente e almeno un provider gratuito configurato e validato dal router. In assenza di provider, restituisce HTTP 503 e stato `degraded`. Il campo `provider_configuration` resta esplicito.
- Test aggiornato per il caso senza provider e aggiunto test con provider Cloudflare configurato tramite credenziali fittizie: verifica che il readiness sia positivo senza esporre chiavi o account ID.
- Commit backend: `e58a587916dbce007f0e45b0be21d20feda27bc7`.
- Commit test: `746ff0bc9d98e46c200576f63dbf15691f65833a`.
- Run backend sul commit test: `46062054725`, in coda/in esecuzione al momento della registrazione. Non dichiarare superati questi nuovi test fino al completamento con successo.
- Il readiness verifica la configurazione, non la raggiungibilità effettiva del provider né la quota residua; il primo messaggio reale resta il test end-to-end decisivo.


## Aggiornamento audit Multi-Provider — 27 novembre 2026
- Esteso l'audit dei provider oltre Cloudflare/Groq: valutati NVIDIA Build, Mistral, Cohere, SambaNova, Gemini, OpenRouter, Z.ai e SiliconFlow.
- Decisione: non aggiungere provider alla rotazione privata sulla sola base di un badge 'free'. NVIDIA Build trial dichiara registrazione input/output e uso per migliorare i servizi; Mistral Labs non offre opt-out/ZDR e ZDR è documentato per pay-as-you-go; Cohere resta trial/prototipazione senza evidenza sufficiente di garanzie privacy e idoneità produzione; SambaNova richiede metodo di pagamento/acquisto crediti; Gemini/OpenRouter non approvati per chat privata per le ragioni già documentate.
- Pool candidati per la chat privata: Cloudflare Workers AI e GroqCloud, entrambi ancora subordinati a verifica account-level no-card, hard-stop e policy dati. Nessun provider attivo, nessuna chiave/account creati.
- Z.ai e SiliconFlow restano in valutazione: servono prove ufficiali sufficienti su piano gratuito permanente, no-card, hard-stop e trattamento prompt prima di qualsiasi integrazione.
- Documento dettagliato: docs/AI_PROVIDER_FREE_TIER_AUDIT_2026-11-23.md.
- Fonti pubbliche: https://build.nvidia.com/fastino/gliner2-pii ; https://docs.mistral.ai/inference/model-lifecycle ; https://docs.mistral.ai/admin/monitor-comply/zero-data-retention ; https://docs.cohere.com/docs/rate-limits ; https://cloud.sambanova.ai/plans ; https://ai.google.dev/gemini-api/docs/pricing.
- Questa è una verifica documentale; non è un test account-level né un'integrazione runtime.


## Decisione utente sui provider gratuiti — 27 novembre 2026
- L'utente accetta che i provider gratuiti possano utilizzare prompt/risposte per migliorare i propri prodotti. Tale uso dei dati non è più motivo automatico di esclusione; le condizioni restano da comunicare.
- Priorità aggiornata: zero costi e nessuna possibilità di addebito; API Free realmente utilizzabile; hard-stop prima di qualsiasi piano a pagamento; compatibilità e stabilità; informativa sull'uso dei dati.
- Gemini Free e OpenRouter modelli `:free` possono essere considerati nel pool; il router già supporta Gemini/OpenRouter/Groq/Cloudflare. OpenRouter resta strettamente limitato a ID `:free`; non acquistare mai crediti per aumentare il limite.
- Cohere Trial API è candidato aggiuntivo (trial gratuito limitato; adapter API/streaming da implementare e testare). Mistral API non è attualmente gratuito: la documentazione dichiara che Free mode non include API access e che API richiede billing activation/pay-as-you-go. SambaNova resta escluso finché richiede pagamento.
- Audit dettagliato e fonti ufficiali aggiornate in `docs/AI_PROVIDER_FREE_TIER_AUDIT_2026-11-23.md`.
- Non sono stati creati account, API key, metodi di pagamento, crediti o servizi. Nessun provider è attivo fino a configurazione autorizzata.


## Ricognizione estesa provider AI — 27 novembre 2026
- Ricerca web ampliata a provider globali e regionali: Gemini, Groq, Cloudflare, OpenRouter, Cohere, Z.AI, SenseNova, SEA-LION, Synap/Linkrra, Novita AI/Apodex, SiliconFlow, SambaNova, Cerebras, NVIDIA, Mistral, DeepSeek, Hugging Face, GitHub Models, OpenAI, Anthropic, Together, Fireworks, Replicate, Nebius e altri.
- Evidenza di API gratuite pubbliche trovata per Gemini Free, Groq Free, Cloudflare Workers AI Free, OpenRouter modelli `:free`, Cohere Trial, Z.AI Flash, SenseNova Token Plan beta, SEA-LION POC, Synap free tier; Novita espone Apodex 1.1 Mini a prezzo Free ma quota/account/hard-stop non sono ancora dimostrati.
- Distinzione mantenuta tra gratuità ricorrente, quota trial, prezzo modello $0, crediti promozionali e accesso web/chat: non sono equivalenti.
- Mistral API Free mode non include API access; GitHub Models è ritirato dal 30 luglio 2026; Cerebras è emerso come trial a crediti con metodo di pagamento verificato; DeepSeek e altri servizi non hanno dimostrato una quota ricorrente gratuita no-card; SiliconFlow e SambaNova richiedono ulteriore verifica ufficiale.
- Graduatoria: Cloudflare/Groq prioritari; Gemini/OpenRouter :free già supportati; Cohere richiede adapter; Z.AI/SenseNova da verificare; SEA-LION/Synap sperimentali; Novita da verificare prima di qualsiasi integrazione.
- Nessun account, chiave, credito, metodo di pagamento, deploy o provider attivato. Nessun test API reale con credenziali.
- Rapporto completo: `docs/AI_PROVIDER_FREE_TIER_AUDIT_2026-11-23.md`.
- Fonti ufficiali principali: https://ai.google.dev/gemini-api/docs/pricing ; https://console.groq.com/docs/rate-limits ; https://developers.cloudflare.com/workers-ai/platform/pricing/ ; https://openrouter.ai/collections/free-models/ ; https://docs.cohere.com/v2/docs/rate-limits ; https://docs.mistral.ai/admin/billing-usage/usage-limits/ ; https://docs.github.com/en/github-models ; https://novita.ai/pricing ; https://sea-lion.ai/try-sea-lion/ ; https://sensetime.com/en/faq ; https://synap.linkrra.com/free .
- Stato: audit documentale esteso registrato; verifiche account-level, termini per regione e test compatibilità restano aperti. Nessuna integrazione runtime autorizzata automaticamente.


## Cohere adapter implementation — 27 November 2026
- Added Cohere to `services/api/app/providers/free_router.py` provider order and environment validation.
- Added Cohere v2 endpoint `https://api.cohere.com/v2/chat` with Bearer authentication.
- Added non-streaming parser for `message.content[]` text blocks and streaming SSE parser for `delta.message.content.text` events.
- Preserved free-only attestation requirements and fail-closed behavior: 401/402/403 persistently disables the provider; 429 enters cooldown; no paid fallback.
- Added tests for Cohere non-streaming, SSE streaming, 402 hard-disable/no retry, and mandatory no-payment attestation in `services/api/tests/test_free_router.py`.
- Official docs: https://docs.cohere.com/v2/reference/chat-stream ; https://docs.cohere.com/v2/docs/chat-api ; https://docs.cohere.com/v2/docs/rate-limits
- Cohere official trial keys: free but limited; 1,000 calls/month and 20 req/min for listed Chat models. Account-level no-card, model eligibility and hard-stop still require verification.
- No account/key created, no provider activated, no live API call. Tests are added but have not yet been executed/CI verified.


## Z.AI adapter implementation — 27 November 2026
- Official pricing page confirms input and output prices of Free for `glm-4.7-flash`, `glm-4.5-flash`, and `glm-4.6v-flash`: https://docs.z.ai/guides/overview/pricing
- Added Z.AI OpenAI-compatible adapter using `https://api.z.ai/api/paas/v4/chat/completions`.
- Added hard-coded allowlist for the three official zero-price model IDs; paid and non-listed models are rejected before HTTP calls.
- Added tests for all three allowed model IDs, rejection of paid model IDs, normalized chat response and persistent disable on HTTP 402 / insufficient balance.
- Z.AI API developer terms say End User Content is not used to improve services unless explicitly agreed; disclose applicable terms. Public docs do not settle no-card requirement or public rate limits for every account/region.
- No account/key created, no provider activated, no live request. Account-level no-card and quota hard-stop verification remains mandatory.


### Synap free-tier adapter — 27 novembre 2026
- Aggiunto `synap` al router backend con endpoint OpenAI-compatible `https://synap402.com/v1/chat/completions`.
- Allowlist rigida: solo `qwen3-coder-30b`; ogni altro modello viene rifiutato in fase di configurazione.
- Chat non-streaming e SSE standard normalizzati nel formato SuperIA.
- HTTP 402 disabilita il provider; per sicurezza anche HTTP 429 lo disabilita persistentemente, senza retry automatico. Nessun fallback verso crediti/modelli a pagamento.
- Le cinque attestazioni free-only restano obbligatorie. Nessun account o token creato e nessun provider attivato.
- Test aggiunti per allowlist, chat, streaming, 402/429, persistenza della disattivazione e assenza di seconda chiamata.
- Fonte provider: https://synap.linkrra.com/free.html ; privacy: https://synap.linkrra.com/privacy.html ; termini: https://synap.linkrra.com/terms.html.
- Commit codice: `2770c7c11f0a3b0b20df2aae2cca64ecde726b90`; commit test: `a66c7297b1724abd5af007b3b28d572a2305318c`.
- CI backend sul commit test da confermare. L'adapter resta non configurato finché non viene verificato il singolo account Free/no-card.


### Esito suite backend Synap — 27 novembre 2026
- Il primo run test sul commit `a66c7297` ha rilevato un difetto esclusivamente nel fixture SSE: il testo di test conteneva escape letterali anziché newline. Nessun errore nella logica dell'adapter; 158 test erano già passati.
- Fixture corretto nel commit `5959c4664f8e1615a1bbcb19f8d2107eefb13ba3`.
- Run GitHub Actions `46063864065`: **success**; pytest **159 passed, 1 warning**, in 1,80 s.
- Il risultato convalida i test mock del router e dell'adapter; non è una chiamata API reale e non attiva Synap. Restano necessari verifica account Free/no-card e test end-to-end dopo autorizzazione di credenziali e backend.


### SambaNova Cloud Free Tier — adapter aggiunto, 27 novembre 2026
- Verificata la documentazione ufficiale: il Free Tier si applica senza metodo di pagamento collegato; Developer Tier solo con metodo collegato.
- Limiti pubblicati per ciascun modello Free Tier di produzione: 20 RPM, 20 RPD, 200.000 TPD.
- Allowlist in codice limitata a `DeepSeek-V3.1`, `Meta-Llama-3.3-70B-Instruct`, `gpt-oss-120b`. Esclusi i modelli Preview, perché non raccomandati per produzione.
- Endpoint OpenAI-compatible `https://api.sambanova.ai/v1/chat/completions`, Bearer key, supporto streaming SSE.
- HTTP 402 disabilita il provider; HTTP 429 disabilita persistentemente il provider per evitare retry automatici oltre la quota gratuita.
- Restano obbligatorie tutte le attestazioni free-only. Nessun account o token creato; nessun provider attivato.
- Privacy documentata: Customer Content trattato per erogare il servizio; query log e dati d'uso non contenenti Customer Content possono essere usati per migliorare i servizi. Disclosure necessaria nell'app.
- Fonti ufficiali: https://docs.sambanova.ai/docs/en/models/rate-limits ; https://cloud.sambanova.ai/dashboard ; https://sambanova.ai/cloud-end-user-license-agreement.
- CI backend sul commit dei test da confermare.


### Chiusura verifica SambaNova e audit candidati — 27 novembre 2026
- Suite backend sul commit `72f0249f4968e44ce0272b34a5c569fbb93335ae`: **172 passed, 1 warning**, GitHub Actions run `46064211110` concluso `success`.
- I fallimenti precedenti sui commit intermedi erano dovuti a un test obsoleto che ancora si aspettava l'esclusione di SambaNova; aggiornato il test per richiedere invece tutte le attestazioni account Free. Nessun errore residuo nella suite sul commit di test corretto.
- Provider esclusi o non integrati dopo verifica: Aion Labs (carta richiesta per attivare API key), Typhoon (ricerca/prototipazione e produzione indirizzata al partner a pagamento; termini consentono training sugli input), Regolo (solo trial gratuito di 30 giorni poi PAYG), Novita (prezzi/referral credit, non quota ricorrente), LLM7 (no downstream gateway senza autorizzazione scritta), NVIDIA NIM hosted (limiti/hard-stop/produzione non sufficientemente verificati).
- Documentazione completa nell'audit `docs/AI_PROVIDER_FREE_TIER_AUDIT_2026-11-23.md`.
- SambaNova resta spento fino a verifica account individuale e inserimento manuale delle attestazioni; nessun account/API key creati. La CI sul successivo commit documentale è indipendente dai test codice già superati.


### Verifica provider SenseNova e riconciliazione audit — 27 novembre 2026
- Verificata la pagina ufficiale Token Plan: piano Free pubblico in beta, 1.500 chiamate per modello ogni 5 ore; la pagina consultata elenca SenseNova 6.7 Flash-Lite e U1 Fast. La FAQ ufficiale conferma che occorre registrazione e creazione di API key.
- Una comunicazione ufficiale successiva promuove U1.5 Lite, mentre la documentazione API pubblica reperita descrive altre generazioni di modelli/endpoint. Non è ancora dimostrata l'idoneità dell'account dall'Italia, l'assenza di carta/metodo di pagamento né il blocco economico al termine della beta.
- Decisione: SenseNova resta candidato sperimentale, non integrato e non attivato; nessun account, token o test API reale creato.
- Rettificato l'audit provider: le precedenti righe che escludevano SambaNova per carta/acquisto crediti erano obsolete. L'adapter SambaNova è presente e i test sono superati; il provider resta disattivato fino alla verifica account-level e alle attestazioni free-only.
- CI backend: commit test `72f0249f4968e44ce0272b34a5c569fbb93335ae` — 172 passed, 1 warning; workflow sul commit documentale `2777188867f335c59c3ae0f6a6f2762593144548` — run `46064312749` success.
- Fonti: https://www.sensenova.ai/token-plan ; https://sensetime.com/en/faq ; https://sensetime.com/en/news/sensenova-u1-5-lite-token-plan-20260911-1741.


### Verifica SEA-LION API hosted — 27 novembre 2026
- La pagina ufficiale riserva l'API gratuita al POC (10 RPM) e indirizza la produzione ai cloud partner; la guida richiede una trial key dal Playground.
- L'annuncio SEA-LION v5 specifica che le trial key non sono destinate alla produzione. I pesi open source non equivalgono a un endpoint API hosted gratuito per un gateway multiutente.
- Decisione: SEA-LION escluso dalla rotazione automatica di produzione; nessun account/chiave/test reale creato.
- Fonti: https://sea-lion.ai/try-sea-lion/ ; https://docs.sea-lion.ai/guides/inferencing/api ; https://sea-lion.ai/blog/announcing-sea-lion-v5-our-largest-model-frontier-level-performance-and-open/.


## Ricognizione provider aggiuntivi — 27 novembre 2026
- Requesty: piano Free pubblico $0, 200 richieste/giorno, senza carta e modelli a costo zero. Non integrato: i termini vietano rivendita/sublicenza senza consenso scritto; l'uso multiutente di SuperIA richiede autorizzazione specifica. Training Permitted Models possono trattenere e addestrare sui prompt; logging self-serve è attivo per default fino a 30 giorni. Fonti: https://www.requesty.ai/pricing ; https://www.requesty.ai/terms ; https://www.requesty.ai/privacy.
- AxForge: escluso perché i termini richiedono un controllo carta Stripe per sbloccare i 3M token/30 giorni, nonostante nessun addebito per il controllo; quota lancio modificabile. Fonte: https://axforge.ai/terms.html.
- Hugging Face Inference Providers: escluso come free tier stabile; utenti Free senza crediti mensili inclusi nella documentazione attuale, con possibilità di pay-as-you-go/acquisto crediti. Fonte: https://huggingface.co/docs/inference-providers/en/pricing.
- Nessun account/chiave/API call creati; nessun provider aggiunto al router o attivato.


### Verifica micro-fase 26 — heartbeat SSE e rinnovo lease — 27 novembre 2026
- Commit `c066ed8faf2bd6ab06d6a02fc224bf87a14360ee`: aggiunto test con provider lento che verifica heartbeat SSE (`: keep-alive`), emissione degli eventi `delta` e `done` e rinnovo ripetuto della lease associata allo stesso request ID.
- GitHub Actions Backend tests run `46075657157`: **completed / success**.
- Il test dimostra il comportamento backend in ambiente CI; non dimostra ancora il comportamento dietro un proxy di staging né su un telefono Android fisico.
- Micro-fase 26 resta quindi **In attesa di verifica pratica**. Non sono stati attivati hosting, database esterno, provider o pairing pubblico; nessun APK creato.


### Cancellazione stream e recupero immediato — 27 novembre 2026
- Commit `a676fe67fe0bdfcca5ee542221160cae7b9e86d2`: test backend verifica la propagazione della cancellazione al provider quando il consumer interrompe lo stream.
- Verificato che la richiesta non completata viene rilasciata e che lo stesso request ID può essere reclamato subito con un nuovo fencing token, senza attendere la lease scaduta.
- GitHub Actions Backend tests run `46075950792`: **completed / success**.
- Lato Android esiste già la disconnessione di `HttpURLConnection` in risposta a `CancellationException`; non è ancora stata verificata contro un server staging reale. I test unitari Android correnti non simulano ancora un server SSE lento/interrotto.
- Micro-fase 26 resta in attesa per proxy reale e verifica pratica Android/dispositivo fisico. Nessun APK o deploy.


### Verifica unit test Android — hook di cancellazione HTTP — 27 novembre 2026
- Commit `f900f2e5bc885c6484372f2305324609fb3870b0`: isolata la registrazione del callback che chiude `HttpURLConnection` quando la coroutine viene cancellata.
- Commit `dfe75ac17b358ec3d5ef1266709bdce9751a7b02`: aggiunti due test unitari, uno per la disconnessione in caso di cancellazione e uno per il completamento normale.
- Android unit tests run [46076365329](https://github.com/damianoavvocato-star/SuperIA/actions/runs/46076365329): **completed / success**. Backend tests run [46076365260](https://github.com/damianoavvocato-star/SuperIA/actions/runs/46076365260): **completed / success**.
- Limite della prova: il test esercita direttamente l'hook con una connessione finta; non simula ancora una richiesta SSE reale bloccata su rete. Servono ancora test d'integrazione dietro proxy/staging e prova su dispositivo Android fisico.
- Micro-fase 26 resta **In attesa di verifica pratica**. Nessun hosting/database/provider esterno attivato; nessun APK creato.


### Aggiornamento verifica cancellazione SSE Android — 28 novembre 2026
- Commit `a35a1ed27dbade13c6964f31aaf2cbd00bc252eb`: quando la chiusura HTTP provocata dalla cancellazione sblocca la lettura SSE, il client ora controlla lo stato della coroutine e rilancia una `CancellationException` invece di classificare la chiusura come errore di stream.
- GitHub Actions Android fast checks run [46112002868](https://github.com/damianoavvocato-star/SuperIA/actions/runs/46112002868): **completed / success**. Il job unit test è verde; i test strumentali sono stati saltati.
- GitHub Actions Backend tests run [46112002856](https://github.com/damianoavvocato-star/SuperIA/actions/runs/46112002856): **completed / success**.
- Evidenza limitata alla CI automatica. Mancano ancora prova attraverso hosting/proxy reale e test su telefono fisico; micro-fase 26 e gate 36 non sono chiusi. Nessun servizio esterno o APK attivato.


### Retry stream Android — 28 novembre 2026
- Estratta e testata la regola di ripresa: il primo delta del nuovo stream sostituisce il testo parziale obsoleto; i delta seguenti si aggiungono al nuovo testo.
- Test JVM: `retryFirstDeltaReplacesStalePartialOutput`, `retrySubsequentDeltasAppendToNewOutput`.
- Integrazione su `AssistantChatPanel.kt`, commit finale `1e7a4d4f7bc9c30960d46c2b41c90aea2469f26c`.
- Android fast checks [run 46114110421](https://github.com/damianoavvocato-star/SuperIA/actions/runs/46114110421): **SUCCESS**; unit test superati, test strumentali saltati.
- Backend tests [run 46114110434](https://github.com/damianoavvocato-star/SuperIA/actions/runs/46114110434): **SUCCESS**.
- La micro-fase 28 non è chiusa: resta da eseguire il collaudo strumentale di riavvio del processo e la ripresa end-to-end con backend/rete reali. Nessun APK.


### Audit test di riavvio processo Android — 28 novembre 2026
- Verificato il test esistente `ProcessRestartRecoveryInstrumentedTest.kt`: prima invocazione salva una richiesta pendente, il workflow esegue `adb shell am force-stop it.superiaprivata.app`, seconda invocazione verifica ripristino di request ID, payload, messaggio pendente e memoria cifrata.
- Il workflow `.github/workflows/android-build.yml` contiene ancora una modalità manuale strumentale, ma non deve essere avviata finché genera APK e la chat online non è completa.
- Il percorso strumentale usa `connectedDebugAndroidTest` e installa i pacchetti debug/app-test. Questo comporta la generazione di APK temporanei di test. In base al vincolo corrente di non generare APK intermedi, il workflow non è stato avviato.
- Il test esistente verifica il ripristino dello storage dopo force-stop, ma non dimostra il riavvio completo dell'interfaccia, il retry automatico/manuale fino al backend, né una connessione SSE reale. La ripresa resta esplicitamente manuale e richiede una verifica end-to-end separata.
- Esito: audit statico completato; prova strumentale non eseguita per rispettare il blocco APK. Micro-fase 28 resta **In attesa di verifica pratica**; nessun APK, deploy, provider o servizio esterno creato.


## Verifica CI — hardening risposta readiness free-only — 29 novembre 2026

- Commit applicativo `6bb830b7bb181cde6b6ec091dfd967635b97578e`: il client Android ora rifiuta una risposta `/api/v1/providers` che non dichiari esplicitamente `mode=free-only`, `paid_fallback=false` e un elenco provider valido.
- Commit test `fb252c84bd9357828ddf46dd05ce6e2b6d86cec2`: aggiunti test unitari per rifiuto di modalità non gratuita, fallback a pagamento, elenco provider mancante e accettazione del contratto free-only.
- Backend CI [run 46309203639](https://github.com/damianoavvocato-star/SuperIA/actions/runs/46309203639): SUCCESS sul commit `fb252c84bd9357828ddf46dd05ce6e2b6d86cec2`.
- Android unit CI [run 46309203601](https://github.com/damianoavvocato-star/SuperIA/actions/runs/46309203601): SUCCESS sul medesimo commit; job strumentale saltato, quindi nessuna prova su emulatore o telefono.
- Test router Cloudflare con corpo 429 in streaming: [run 46309048805](https://github.com/damianoavvocato-star/SuperIA/actions/runs/46309048805) SUCCESS sul commit `63ee0f7e77ed2b12944263a7657228103b337783`.
- Nessun APK creato. Nessun backend pubblicato, database persistente provisionato o provider reale attivato. Il gate chat online resta non superato fino a deploy HTTPS, PostgreSQL persistente, rate limiting reale, provider gratuito autorizzato e collaudo E2E su dispositivo.

## Verifica CI — hardening eventi SSE Android — 29 novembre 2026
- Commit verificato: `31efa66dec0eee06518f7421f9ec79335e2628c2` (test per il rifiuto degli eventi SSE non supportati; modifica client introdotta nel commit precedente `f1cc1551bbaa36e6a2d0407052edc3e0f0b777c9`).
- Backend GitHub Actions run `46309461924`: SUCCESS; job `test` completato, suite `services/api/tests` superata.
- Android GitHub Actions run `46309461911`: SUCCESS; job `android-unit-tests` completato, inclusi i test del parser SSE aggiornati.
- Job `android-instrumented-tests`: SKIPPED intenzionalmente. Nessun APK generato in questa verifica.
- La suite ora verifica che campi SSE sconosciuti non-evento (ad es. `id`, `retry`, campi custom) siano ignorati, mentre un tipo evento non previsto venga rifiutato. Il protocollo applicativo resta limitato a `delta`, `done` ed `error`.
- Limite: CI unitario non dimostra il funzionamento su backend pubblicato, provider reale o telefono fisico. Micro-fasi 31–36 restano aperte/bloccate secondo le dipendenze già elencate; non dichiarare pronta la chat online.

## Verifica CI — readiness provider effettivamente selezionabile — 29 novembre 2026
- Commit backend `3e8096ed79d0ef4a5fb29e912613294f86a99afa`: l'endpoint amministrativo `/api/v1/readiness` non considera più sufficiente la sola presenza di modelli configurati. Controlla ora lo stato operativo locale del router e richiede almeno un provider configurato, non disabilitato e fuori cooldown; se tutti i provider sono disabilitati/in cooldown, risponde 503 e `degraded`.
- Commit test `ee15239b76c661dffad14d995f5fc3869faf1757`: aggiornata l'aspettativa del caso provider disponibile e aggiunta regressione per provider configurato ma disabilitato.
- Backend CI run [46309903736](https://github.com/damianoavvocato-star/SuperIA/actions/runs/46309903736): SUCCESS sul commit test; suite completa superata (180 test).
- La run [46309899807](https://github.com/damianoavvocato-star/SuperIA/actions/runs/46309899807), partita sul commit intermedio tra modifica e test, ha fallito unicamente perché si aspettava il vecchio valore `configured` invece del nuovo `available`; il successivo commit di test ha aggiornato il contratto e la run finale è verde.
- Limite importante: `available` indica che un provider è configurato e non risulta disabilitato/in cooldown nel router; non verifica la validità live della chiave, la raggiungibilità del provider o il completamento di una risposta. Non equivale a test E2E né a produzione pronta.
- Nessun APK, deploy, account provider o servizio esterno creato. Gate chat online ancora aperto.

### Regressione readiness senza provider gratuiti — 29 novembre 2026
- Commit test `87f38986399233e90d2312a5ef47438ed068e92b`: aggiunto il caso in cui nessun provider free è configurato; il readiness amministrativo deve rispondere 503/degraded con `provider_configuration=none_configured`.
- Backend CI [run 46310139701](https://github.com/damianoavvocato-star/SuperIA/actions/runs/46310139701): **SUCCESS — 182 passed, 1 warning**.
- La run di documentazione [46310049425](https://github.com/damianoavvocato-star/SuperIA/actions/runs/46310049425) è anch'essa SUCCESS.
- Copertura readiness ora include provider disponibile, provider configurato ma disabilitato e nessun provider configurato. La prova non valida credenziali/endpoint reali; deployment e collaudo E2E restano bloccati.
- Nessun APK o servizio esterno creato.


## Verifica CI e audit hosting — 29 novembre 2026
- Android readiness-state tests: workflow [run 46310415759](https://github.com/damianoavvocato-star/SuperIA/actions/runs/46310415759) **SUCCESS**; job `android-unit-tests` completato con successo. Il job `android-instrumented-tests` è stato saltato intenzionalmente: non è stato avviato alcun test che produca APK.
- Backend: workflow [run 46310415721](https://github.com/damianoavvocato-star/SuperIA/actions/runs/46310415721) **SUCCESS**.
- Audit hosting aggiornato nel commit `e8db17cd2a8d60ddcdd041947fee85c0bb61ad3b`; relativa CI backend [run 46310469290](https://github.com/damianoavvocato-star/SuperIA/actions/runs/46310469290) **SUCCESS**.
- Prisma Postgres Free resta il candidato prioritario da verificare per staging; Aiven PostgreSQL Free è alternativa con limiti di inattività/connessioni; Vercel Hobby non è approvato per produzione finché il rate limiting condiviso richiesto non è dimostrato. Nessun account o database è stato creato, nessun servizio è stato attivato.
- Queste evidenze confermano test automatici e documentazione, non deploy, provider reale o chat end-to-end. Micro-fasi 31–36 e gate chat online restano aperti; nessun APK generato.


## Verifica CI — 29 novembre 2026
- Commit `cf223c0c2e76bfd4149c549eddbf99ea6556eebe`: test unitari Android **success** (GitHub Actions run `46311603403`); test backend **success** (run `46311603309`).
- I test Android confermano anche il rifiuto di una riga SSE oltre 128 KiB prima di accumularla interamente; restano i limiti esistenti su evento SSE e risposta complessiva.
- Il primo tentativo del test Android aveva fallito per un riferimento Kotlin non risolto alla costante; il test è stato corretto usando il limite esplicito e la nuova esecuzione è riuscita.
- I test strumentali sono stati intenzionalmente saltati. Nessun APK è stato generato o distribuito.
- Questa verifica CI non chiude i gate di deploy HTTPS, PostgreSQL persistente, rate limiting edge, provider reale e collaudo end-to-end su telefono.

## Aggiornamento — limite risposta SSE in byte UTF-8 (29 novembre 2026)
- Backend: limite cumulativo di 128 KiB misurato sui byte UTF-8; il frammento che supera il limite non viene aggiunto alla risposta accumulata.
- Android: il parser SSE applica lo stesso limite sui byte UTF-8, mantenendo i limiti separati su riga ed evento.
- Test backend: rifiuto oltre limite, rilascio del claim dopo errore, accettazione al limite esatto e superamento tramite caratteri multibyte.
- Test Android: accettazione di 128 KiB esatti e rifiuto del testo Unicode che supera 128 KiB in byte pur avendo meno caratteri.
- Commit Android/backend: `c45b536569156e0453b4e30511d48551b8541b3d`.
- Backend CI run `46318832733`: **completed / success**.
- Android fast checks run `46318833003`: **completed / success**; job unitari verde. Il job strumentale è stato **skipped** intenzionalmente: nessun APK o test su emulatore/telefono.
- Questo controllo verifica i limiti di memoria del flusso, non dimostra ancora la disponibilità di un provider reale né il completamento end-to-end della chat online.

## Ulteriore protezione — stream SSE in ingresso dai provider (29 novembre 2026)
- Il router backend rifiuta le righe SSE dei provider superiori a 64 KiB prima di tentare il parsing JSON; in assenza di testo già inviato può proseguire verso un altro provider gratuito approvato, senza mai ricorrere a provider a pagamento.
- Test di regressione: una riga SSE upstream oltre il limite viene rifiutata e non viene interpretata come JSON.
- Commit verificato: `de027ef7060c8dacaae968603c31cf3d60f8248d`.
- Backend CI run `46319038387`: **completed / success**.
- Nota tecnica: il limite protegge la fase di parsing/interpretazione; il decoder HTTPX costruisce la singola riga prima che il router possa misurarla. Non va descritto come limite assoluto della memoria di rete.




## Aggiornamento — readiness completa per la chat idempotente (30 novembre 2026)
- Il controllo amministrativo `/api/v1/readiness` ora verifica anche il segreto `SUPERIA_CHAT_IDEMPOTENCY_KEY` (minimo 32 caratteri) e inizializza/verifica la tabella persistente `chat_requests`.
- La readiness resta **degraded / HTTP 503** se il segreto manca o è troppo corto, oppure se la tabella non è disponibile; non basta più avere un database raggiungibile, un dispositivo registrato e un provider configurato.
- Il nuovo campo operativo `chat_idempotency` distingue `ok`, `not_configured` e `unavailable`. Non espone segreti né contenuti delle conversazioni.
- Test aggiunti: readiness positiva solo con provider gratuito configurato e archivio idempotenza pronto; readiness negativa quando il provider è disponibile ma manca il segreto di idempotenza.
- Commit codice: `65822a334550032ecc63abc21e0049be6ff7f339`; commit test: `c03420d5a4f42d0502cb2c58a7c8192802ad2819`. CI backend da verificare.
- Nessun provider reale è stato attivato; nessun servizio esterno è stato creato; nessun APK è stato generato.



## Sicurezza configurazione — modalità gratuita predefinita (30 novembre 2026)
- Corretto `render.yaml`: lo staging predisposto non deve impostare `SUPERIA_FREE_ONLY=false`; ora il valore predefinito è `true`.
- Corretto anche `services/api/.env.example`: i nuovi ambienti locali partono in modalità gratuita. Ogni provider resta comunque disabilitato finché non sono presenti tutte le attestazioni, la chiave e il modello esplicitamente ammesso.
- La modalità gratuita non abilita automaticamente provider né crea account o credenziali. Il router continua a rifiutare configurazioni incomplete o non approvate.
- Commit configurazione Render: `c13e9c39405e5d963dd8a3391b127f08b16e0c7f`; commit template ambiente: `bfa420c707bccbc74b7897a46666bbf6d0d4c990`. Test CI da verificare.
- Nessun deploy o APK eseguito.



## Correzione modalità gratuita predefinita — 30 novembre 2026
- Il manifest di staging `render.yaml` ora imposta `SUPERIA_FREE_ONLY=true`; il template `services/api/.env.example` adotta lo stesso default.
- Aggiunto test di regressione: se vengono configurate credenziali provider con `SUPERIA_FREE_ONLY=false`, il router rifiuta l'avvio/configurazione. Questo impedisce che una futura configurazione staging disattivi accidentalmente il vincolo gratuito.
- Commit Render: `c13e9c39405e5d963dd8a3391b127f08b16e0c7f`; template: `bfa420c707bccbc74b7897a46666bbf6d0d4c990`; test: `f4341f0ecc7a0ffbc5f6a907fcd1890ade40ae34`.
- Verificato sul branch `main`: entrambi i file di configurazione contengono il valore `true` e il test di regressione è presente. Il connettore GitHub non ha restituito status CI per il commit più recente: esito dei test ancora da confermare.
- Nessun provider abilitato, nessun deploy, nessun account/chiave creati e nessun APK generato.


## Audit readiness provider — 30 novembre 2026
- Verificato il commit di testa `7b68ef815f92cc0eb79df56625c17241a2458ae7`; il controllo combinato CI restituisce nessuno status pubblicato per questo commit. La ricerca delle run collegate non restituisce run: non dichiarare quindi CI superata.
- Audit del codice: `/api/v1/readiness` usa `provider_status()` e il campo `available`, che in `free_router.py` significa soltanto provider configurato, non disabilitato e fuori cooldown locale. Non esegue una richiesta di prova al servizio upstream. Quindi non equivale a verifica di connettività, credenziali ancora valide, quota gratuita residua o disponibilità effettiva del modello.
- Conseguenza: la readiness attuale è un controllo di configurazione, database e stato locale; non va presentata come prova che la chat online sia operativa. Prima del gate finale occorre un controllo upstream esplicito, deliberato e documentato, da eseguire soltanto dopo configurazione autorizzata di un provider gratuito reale, evitando probe automatici che consumino quota.
- Nessun provider contattato, nessun segreto modificato, nessun servizio esterno attivato e nessun APK creato durante questo audit.


## Probe upstream esplicita e readiness fail-closed — 30 novembre 2026
- Aggiunto endpoint amministrativo `POST /api/v1/admin/provider-probe`: invia una sola richiesta breve al provider attualmente selezionato. È intenzionale e può consumare quota gratuita; richiede token amministratore. Risposte ed errori sono minimizzati e non espongono credenziali.
- `/api/v1/readiness` non interpreta lo stato locale `ready` del router come prova upstream. Richiede una prova amministrativa riuscita, persistita nel database condiviso e ancora valida (15 minuti), associata a provider, modello, endpoint e impronta della chiave correnti. Una modifica di configurazione o credenziali rende la prova precedente non valida.
- Test aggiunti: probe amministrativa autorizzata, rifiuto senza token admin, readiness che non confonde configurazione/cooldown con connettività upstream; il test della probe verifica una sola chiamata non-streaming.
- Commit codice: `49a04df242d6a49d7268559076cb608129d93a9d`; test: `63932f416a4bb1314ba7f03b266c1c0e7239abf3`, rifinitura test: `ca0adf2b31bf1df6f539e0a49812a2393bfa92e3`.
- La probe non è stata eseguita su provider reale: nessun provider o account esterno è configurato/attivato da questo intervento. CI per questi commit non ancora verificata.


## Aggiornamento 30 novembre 2026 — readiness e rate limiting condiviso
- CI backend sul commit `81ba429909cb715389db2984ffac10ea0333d8c2`: run `46367057035` conclusa con successo. La correzione del test readiness tramite la factory provider effettiva è verificata.
- Aggiunto `services/api/app/rate_limits.py`: contatore a finestra fissa, condiviso tramite database configurato, con UPSERT atomico e una sola riga per chiave/dispositivo. Compatibile con SQLite per sviluppo/test e PostgreSQL per ambienti distribuiti.
- `POST /api/v1/chat/stream` applica un limite iniziale di 30 richieste per dispositivo autenticato ogni 60 secondi. Il superamento restituisce HTTP 429 con `Retry-After`; se il database del limiter non è disponibile, la richiesta fallisce chiusa con HTTP 503. Non usa IP o header di forwarding per identificare il dispositivo.
- Test aggiunti per limite, reset della finestra, comportamento fail-closed e integrazione PostgreSQL. Backend CI run `46367619335` sul commit `ea6ced791627af57121abcae8352debe665437aa`: **success**, 196 test superati, 1 warning; il test PostgreSQL è incluso nella suite.
- Il pairing resta intenzionalmente bloccato senza conferma della protezione edge/WAF effettiva. Il rate limit per dispositivo non sostituisce la difesa IP sul gateway per l'endpoint pubblico di pairing.
- Il rate limiting non risolve da solo abuso distribuito di più dispositivi; le soglie sono iniziali e andranno calibrate con telemetria minimizzata prima del rilascio.
- Nessun PostgreSQL persistente di produzione è stato provisionato o collegato; il PostgreSQL CI è effimero e serve solo per test. Nessun provider reale è stato interrogato o attivato.
- Vincolo aggiornato: nessun APK, nemmeno debug/CI, prima che la chat online sia completa e pronta per il collaudo concordato.


## Chiarimento vincolante — 30 novembre 2026
Le autorizzazioni storiche del 24 novembre per APK debug temporanei in CI sono revocate. Da questa data non avviare workflow Android che generano APK, build debug/release o test strumentali che li impacchettano, fino a quando la chat online non sarà completa e pronta per il collaudo concordato.


## Verifica CI — 30 novembre 2026
- Backend tests run `46367619335`, commit codice `ea6ced791627af57121abcae8352debe665437aa`: **success**.
- Risultato pytest: **196 passed, 1 warning**. Il job ha avviato il servizio PostgreSQL CI e completato la suite; il test del contatore rate limit PostgreSQL è incluso.
- La documentazione è stata poi allineata al vincolo attuale: commit `f09f7be8fcf2f11ebdf7d0c36481b41b068dcd8a`. Le vecchie autorizzazioni per APK debug temporanei del 24 novembre sono revocate.


- Stato Fase 14 aggiornato: il rate limit condiviso per chat è presente e testato in CI; restano da calibrare le soglie e da configurare/provare la protezione edge/IP del pairing.


## Probe upstream persistente e readiness vincolata alla configurazione — 30 novembre 2026
- Aggiunto `services/api/app/provider_probe_state.py`: archivio condiviso `provider_probe_results` nel database applicativo, con provider, modello, fingerprint della configurazione e timestamp. Nessuna chiave API in chiaro viene memorizzata.
- Il fingerprint è calcolato dal backend usando provider, endpoint, modello e digest della chiave attuale. Una rotazione della chiave, un cambio endpoint o modello rende non valida la vecchia probe.
- `POST /api/v1/admin/provider-probe` persiste il risultato soltanto dopo una risposta non vuota con identità provider/modello verificabile. Errori o assenza di provider invalidano le probe precedenti. La validità scade dopo 15 minuti; non ci sono probe automatiche.
- `/api/v1/readiness` richiede ora una probe persistita e recente per un provider ancora disponibile e configurato. La vecchia variabile manuale `SUPERIA_UPSTREAM_PROVIDER_PROBE_CONFIRMED` non è più usata.
- Test aggiunti per scadenza, mismatch modello/fingerprint e timestamp futuri; test probe API aggiornato con identità fake verificabile.
- CI intermedia sul commit `c7dba83beb7cfc8919957d3a2469f763f2678593`: run `46368036030` **success**, 196 passed, 1 warning. Questa run precede l'ultimo test database e la correzione finale del gate readiness.
- CI sul commit codice `61f28fb23a716260d33008491006dcbe51e3fc0d`: run `46368092119` **success**, 198 passed, 1 warning; include i test di persistenza, scadenza e binding della probe.
- La probe non è stata eseguita su alcun provider reale. Nessun provider/account/chiave o servizio esterno è stato creato o attivato.


## Ottimizzazione inizializzazione archivi condivisi — 30 novembre 2026
- Il rate limiter chat non esegue più `CREATE TABLE IF NOT EXISTS` a ogni richiesta. La tabella `rate_limit_counters` viene predisposta dal controllo amministrativo `/api/v1/readiness`; se la predisposizione non riesce, il readiness resta degradato e le richieste chat continuano a fallire chiuse.
- Anche la tabella `provider_probe_results` viene predisposta durante readiness; la verifica di freschezza della probe è ora sola lettura e non esegue DDL nel percorso di controllo.
- Il readiness espone `shared_stores` e lo richiede per dichiarare `ready`. I test API inizializzano esplicitamente il rate limiter nel fixture e il test PostgreSQL prepara lo schema prima di usarlo.
- Commit: `474d6f4185768aae8673754dca25aa67f928a24b`, `7f8cc29229d41802cc206dffe27b3c6d0a289791`, `2d6090f13c5f7444a9b0357783d73d26e64e3fb3`, `557e7c983a32f3affefe4d9ec9d9214f9819098d`, `f0a6cadb3d26d2bf8aeb59f030503f3327418c12`, `6e3af44cb6ca9bff84b2ddb5694e503dbbadcc76`.
- Stato CI dei commit più recenti: al momento della registrazione non risultano status pubblicati; non dichiarare i test superati finché la run backend non è verificata.
- Nessun PostgreSQL persistente provisionato, nessun deploy, nessun provider reale interrogato/attivato e nessun APK generato.


## Idempotenza chat senza DDL nel percorso di invio — 30 novembre 2026
- `claim_chat_request()` non crea più tabelle né applica migrazioni durante ogni messaggio: lo schema e la migrazione compatibile di `chat_requests` sono predisposti dal controllo amministrativo `/api/v1/readiness`.
- Se l'archivio idempotenza non è disponibile, `POST /api/v1/chat/stream` restituisce HTTP 503 con messaggio sanitizzato invece di propagare un errore database non gestito.
- I test unitari inizializzano esplicitamente lo schema prima dei claim; aggiunta regressione API per il 503 fail-closed. Nessun test CI del nuovo insieme di commit è ancora confermato: status GitHub non pubblicati al momento dell'aggiornamento.
- Commit aggiuntivi: `c2f4347d4fc3207afd8c7785e247e1bc5459f388`, `071b7572d2252ea5882e4196215861c345ae89a3`, `8dcf8a0048b1c334526cd92486253a6eaa974d64`, `ac82a886c439aa2893be7d851a32c0d1ca6478f8`, `9301d1f5338968e4146c6545a073f0caaa0949bf`.
- Il readiness ora prepara tutti e tre gli archivi condivisi: `chat_requests`, `rate_limit_counters`, `provider_probe_results`. PostgreSQL persistente reale e deploy restano non configurati.
- Nessun APK generato; nessun provider o servizio esterno attivato.


## Audit persistenza PostgreSQL e test readiness — 30 novembre 2026
- Verificato che `services/api/requirements.txt` include `psycopg[binary]` e che la CI backend avvia PostgreSQL 16 come servizio temporaneo, impostando `SUPERIA_TEST_POSTGRES_URL`; i test d'integrazione PostgreSQL sono quindi eseguiti in CI quando il workflow parte.
- Verificato il vincolo di ambiente: `_auth_database_path()` usa `validate_deployment_database_url()`; staging/production richiedono PostgreSQL e su Vercel l'ambiente di piattaforma prevale su `SUPERIA_ENVIRONMENT`. `render.yaml` dichiara `SUPERIA_ENVIRONMENT=staging` e richiede `SUPERIA_DATABASE_URL` come variabile esterna non sincronizzata.
- Audit transazioni: le operazioni di claim/lease/completamento/fallimento, rate limit e probe effettuano commit espliciti dopo la mutazione; PostgreSQL usa UPSERT atomici e il rate limiter legge il conteggio con `RETURNING`. Le connessioni vengono chiuse a fine operazione; non è stato introdotto pooling.
- Corretto il set di test readiness dopo l'aggiunta del campo `shared_stores`: gli assert JSON ora verificano lo stato dei tre archivi in tutti gli scenari (provider configurato, disabilitato o assente). Commit test: `308a054a14b235a8d262c7f4f216bfe752319e3a`, `2f3f3071db21142aa6527cebf2584763fb8a84ab`.
- CI sul commit più recente: GitHub non espone ancora status associati al commit; non dichiarare i test superati finché non viene verificata una run conclusa.
- Limiti residui: il database PostgreSQL di staging/produzione non è stato provisionato né collegato; il servizio PostgreSQL CI è effimero e non sostituisce la persistenza reale. La tabella rate-limit mantiene una riga per scope/dispositivo e non è stata ancora definita una politica di retention per dispositivi dismessi.
- Nessun deploy, nessun provider reale interrogato/attivato, nessun APK generato.


## Retention contatori anti-abuso — 30 novembre 2026
- Aggiunta `prune_rate_limit_store()`: elimina scope/dispositivi inattivi da oltre 24 ore; il controllo viene eseguito solo durante la readiness amministrativa, mai sul percorso di ogni messaggio.
- La retention è validata (durata positiva) e usa una DELETE parametrizzata con commit esplicito. Aggiunti test SQLite per conservare gli scope attivi e test d'integrazione PostgreSQL nel servizio temporaneo della CI.
- Commit: `54b4a3fb29f472424a0324cfd34b1536f660b68d`, `a50cc6ab46a5fdf4d8cdb597197fb06e16d40713`, `bde612a7d65df354693f53ea527f216a82014e2d`, `e65b79650b31f874aae0e37f051abf13e3a75f8c`.
- Stato CI del commit più recente: nessuno status pubblicato al momento della verifica; non dichiarare i test verdi senza run conclusa.
- Nessun database PostgreSQL persistente collegato, nessun deploy, nessun provider reale interrogato/attivato, nessun APK generato.


## Rafforzamento test PostgreSQL retention — 30 novembre 2026
- Il test d'integrazione PostgreSQL della retention ora crea uno scope attivo e uno inattivo con chiavi univoche, esegue la pulizia e verifica direttamente che il primo resti e il secondo venga eliminato.
- La verifica non si limita più al conteggio globale delle righe cancellate, che poteva essere influenzato da dati lasciati da altri test nello stesso database effimero.
- Commit test: `2c6b82a116c589050fccde2c92f3b077421cf717`.
- Stato CI: nessuno status o workflow run associato al commit è attualmente visibile tramite GitHub; test non dichiarati superati.
- Nessun PostgreSQL persistente collegato, nessun deploy, nessun provider reale interrogato/attivato e nessun APK generato.


## Test regressione gate pairing fail-closed — 30 novembre 2026
- Aggiunto un test API che invia un codice pairing valido ma rimuove `SUPERIA_PAIRING_EDGE_RATE_LIMIT_CONFIRMED`; l'endpoint deve restituire HTTP 503 prima di verificare il codice o emettere un token.
- Il test documenta e protegge il comportamento sicuro predefinito: la variabile di conferma non è un rate limiter, e il pairing resta chiuso finché il gateway/WAF condiviso non è configurato e collaudato realmente.
- Commit test: `16e9275416b04c911fc7d42912eacfae8d5232fa`.
- Nessun gateway/WAF è stato configurato, nessun flag di produzione è stato impostato e nessun pairing pubblico è stato abilitato.
- Stato CI: da verificare; nessuno stato di esecuzione è ancora confermato.
- Nessun deploy, database persistente, provider reale o APK attivato/generato.


## Verifica CI e correzione import retention — 30 novembre 2026
- La run GitHub Actions `Backend tests` #1292 sul commit `009d6be029e35bf704d0c4a09dda16aea557638e` è terminata con esito `success`.
- La suite completa `PYTHONPATH=services/api pytest -q services/api/tests` è stata eseguita dopo l'installazione delle dipendenze e l'avvio del servizio PostgreSQL 16 della CI; tutti gli step del job sono conclusi con successo.
- Corretto l'import mancante di `connect_database` in `services/api/tests/test_api.py`, che impediva la raccolta/esecuzione del test PostgreSQL retention.
- La CI verde verifica il backend su PostgreSQL temporaneo CI, non dimostra la persistenza di un database reale di staging/produzione.
- Il gate pairing resta chiuso: `SUPERIA_PAIRING_EDGE_RATE_LIMIT_CONFIRMED` rimane `false` in `render.yaml`; nessun WAF/gateway è stato configurato o testato con HTTP 429.
- Nessun account o servizio hosting/database/provider attivato, nessun deploy, nessun APK generato.


## Aggiornamento audit hosting/database — 30 novembre 2026
- Aggiornato `docs/FREE_HOSTING_AUDIT.md` con verifica delle fonti ufficiali: Prisma Postgres Free conferma 200.000 operazioni/mese, 2 GB, nessuna carta e stop query al limite; backup non inclusi. Aiven conferma 1 GB, 20 connessioni e spegnimento per inattività.
- Valutati nuovi candidati: Reverhost non approvato (beta, 256 MB RAM, database 128 MB, dati non cifrati dal provider a riposo e localizzazione non sufficientemente chiara); Enzonic Deploy escluso per pausa dopo inattività, regione USA e piano/saldo con opzioni a pagamento.
- Il documento registra solo valutazioni: nessun account, servizio, database, credenziale, collegamento GitHub o deploy è stato creato.
- Commit audit hosting/database: `b161a1c1ab74927901c7a81c235674525d9c4436`.
- La micro-fase 31 resta bloccata fino a una piattaforma approvata e a una verifica manuale senza metodo di pagamento; il gate 36 resta NON SUPERATO.


## Verifica CI successiva all'audit hosting — 30 novembre 2026
- La run GitHub Actions `Backend tests` #1295 sul commit `1b52f69970df535403643ef22f2ca6dfb7cc7b5a` è terminata con esito `success`.
- Job `test`: installazione `services/api/requirements-dev.txt` e comando `PYTHONPATH=services/api pytest -q services/api/tests` completati con successo; servizio PostgreSQL 16 temporaneo inizializzato e arrestato correttamente.
- Questo risultato conferma la suite backend sul commit indicato, ma non costituisce test end-to-end con provider reale né verifica un database persistente di staging.
- Audit statico del router: il pool resta free-only e richiede attestazioni esplicite; 429, 401, 402 e 403 disabilitano il provider fino a verifica manuale; il failover è consentito solo prima del primo delta visibile. Nessuna credenziale reale è stata fornita e nessuna chiamata a provider esterni è stata eseguita.
- Pairing resta chiuso finché il gateway/WAF non sarà configurato e verificato realmente. Hosting, PostgreSQL persistente e segreti di produzione restano dipendenze esterne.
- Run CI: https://github.com/damianoavvocato-star/SuperIA/actions/runs/46439873715
- Nessun deploy, nessun account/servizio esterno attivato, nessun APK generato.


## Allineamento del protocollo Android al blocco APK — 30 novembre 2026
- Verificato che `docs/DEVICE_SMOKE_TEST.md` conteneva ancora autorizzazioni e istruzioni operative del 24 novembre per APK debug temporanei, ormai revocate.
- Sostituita la sezione iniziale con la regola prevalente: nessun APK intermedio, strumentale o debug e nessun workflow che li impacchetti prima del completamento delle funzioni online e della successiva autorizzazione alla build definitiva.
- Rimosso anche il residuo finale che dichiarava ancora attiva l'autorizzazione temporanea del 24 novembre; la sequenza di recovery è ora esplicitamente solo un piano futuro.
- Commit documentali: `d0c440c69e53371935c0b9300e8e3c755a7dbe40`, `5cfd4defe7f97c7e70b229556c6d371d04092ee2`.
- Nessun codice applicativo modificato, nessun APK generato, nessun test di packaging o strumentale avviato. Questi commit documentali non hanno una nuova CI da dichiarare.


## Recupero sicuro credenziali backend Android — 30 novembre 2026
- Corretto `OnlineConnectionStore.load()`: se la configurazione cifrata è corrotta, incompleta o non può essere decifrata, l'app non la trasforma più silenziosamente in una configurazione vuota e non crea una nuova chiave Keystore durante il tentativo di lettura.
- La lettura usa ora esclusivamente la chiave Keystore già esistente; l'assenza della chiave e gli errori di decifratura vengono segnalati in modo esplicito. La creazione della chiave resta riservata al salvataggio/nuovo collegamento.
- `AssistantChatPanel` intercetta l'errore di caricamento e lo mostra nello stato della connessione, lasciando possibile ripetere l'associazione senza avviare richieste con credenziali vuote.
- Commit codice: `bcce8d175daee9d5537fbd948447c0ef8c18275c` e `c2b4f8165b272c2349f37dfa58df0deb6b0a5064`.
- Verifica effettuata: rilettura dei due file aggiornati su `main` e controllo dei commit. GitHub non espone ancora status CI per questi commit; nessun test Kotlin è dichiarato superato.
- Nessun APK, test strumentale, deploy, account esterno, provider reale o credenziale nuova è stato creato/attivato.


## Blocco preventivo workflow Android strumentale/APK — 30 novembre 2026
- Audit di `.github/workflows/android-build.yml`: oltre ai test unitari, il file esponeva un dispatch manuale che eseguiva `connectedDebugAndroidTest`, installava APK debug e androidTest nell'emulatore e raccoglieva artefatti. Anche se manuale, quel percorso era incompatibile con il vincolo attuale di non generare APK né eseguire test strumentali prima del completamento della chat online.
- Rimosso il trigger `workflow_dispatch` e l'intero job strumentale. Il workflow ora esegue soltanto `testDebugUnitTest` e `compileDebugAndroidTestKotlin` su push/PR; nessun assemble, install, firma o upload APK.
- Commit: `3ee96756f6b31c269575cc920822e2d256e38cbb`.
- Nessuna run CI è stata avviata o dichiarata per questo commit. La compilazione Kotlin degli androidTest non equivale all'esecuzione di test strumentali.
- Il workflow strumentale potrà essere reintrodotto solo dopo che la chat online sarà pronta e secondo autorizzazione esplicita dell'utente.

## Correzione dimensione frame SSE Android — 30 novembre 2026
- Individuata un'incompatibilità nel percorso di recupero: il replay idempotente inviava l'intera risposta completata in un singolo evento SSE, mentre il parser Android limita ogni evento a 64 KiB; inoltre un adapter provider poteva inoltrare un singolo delta molto grande.
- Il backend ora suddivide sia i delta live sia il replay in frame con contenuto UTF-8 massimo di 8 KiB, preservando l'ordine e senza spezzare caratteri multibyte. Il limite più prudente tiene conto anche dell'espansione dovuta all'escaping JSON.
- Aggiunto test di regressione con una risposta Unicode da 80 KiB: verifica ricostruzione esatta sia dello stream iniziale sia del replay, dimensione massima dei frame e singola chiamata al provider.
- Commit backend: `feafbd1298b0d1ffce7336548a544674ec4b1016`, `b562f20e01b0407412c00e10d0e47f68cdc4cfb9`, `0b4c5e73002d3cddbf047493ead3c2dd423344cd`, `d39fa9f842b41332651d172276f10c9e5c9eb518`, `66f4310ed194402bce3f320fac81f937be461eea`.
- Commit test: `c7c4970681d2f39ded4166ea54547d9641781d65`, `0e024c31f3b8acb274b3fc203875a4f07c7392c8`.
- Verificato su GitHub che il codice e il test sono presenti su `main`. Al momento della verifica non risultano status CI associati all'ultimo commit: il test è aggiunto ma **non dichiarato superato**.
- Nessun APK, test strumentale, deploy, account esterno, provider reale o credenziale è stato creato/attivato.

## Validazione contratto HTTP dello streaming Android — 30 novembre 2026
- Il client Android ora controlla il Content-Type prima di passare il body al parser: accetta solo `text/event-stream` (con eventuali parametri come charset); risposte HTTP 2xx HTML/JSON o senza Content-Type vengono rifiutate con un errore esplicito, anziché apparire come stream SSE malformati.
- Aggiunto test JVM per risposta HTTP 200 con `text/html`, e aggiornato il fixture del test di streaming positivo per dichiarare `text/event-stream; charset=utf-8`.
- Commit client: `ab0f72bf2cc69a55cd9d7ea9a03fc3f1b4b3a6d9`.
- Commit test: `f88fb50cdbad996f1cf3ab4f325cb9e1b1f1e4a9`, fixture corretto in `889074ace6c2de29227463c032a8169ff59235ef`.
- Codice e test verificati su GitHub. Nessun risultato CI disponibile al momento del controllo: test non dichiarato superato.
- Nessun APK o test strumentale eseguito; nessun servizio esterno attivato.

## Limite lettura errori HTTP Android — 30 novembre 2026
- Il client online leggeva per intero il corpo delle risposte HTTP non-2xx prima di estrarre il campo `detail`. Un gateway o proxy difettoso avrebbe potuto restituire un body molto grande e causare un consumo di memoria non necessario.
- La lettura degli errori del flusso chat è ora limitata a 16 KiB prima del parsing JSON; gli errori più grandi vengono troncati e ricadono sul messaggio HTTP generico.
- Aggiunto test JVM che verifica il limite esatto e che il client non consumi i byte oltre il limite.
- Commit Android: `d3cc517b03daac8f79bf6dd2a0316e1ec69c832d`.
- Commit test: `8d495e557988b6c16bf2c58ec7ac1cff58b17115`.
- Modifica e test verificati su GitHub; nessun esito CI dichiarato. Nessun APK o test strumentale eseguito; nessun servizio esterno attivato.

## Sanitizzazione messaggi di errore backend Android — 30 novembre 2026
- Il client limitava già il corpo HTTP di errore a 16 KiB, ma il campo `detail` ricevuto dal backend/proxy veniva mostrato senza un limite dedicato.
- Ora il testo mostrato viene limitato a 300 caratteri e vengono rimossi i caratteri di controllo, mantenendo tabulazioni e a capo leggibili.
- Aggiunto test JVM per caratteri di controllo e limite massimo.
- Commit codice: `a92364ddc1a4f6c1070a67e83f5b744339b4a1c4`.
- Commit test: `c9e2a51a0cc57158e424fc424006c86c1ec47225`.
- Verifica finale e stato CI da controllare; nessun APK o test strumentale eseguito.


## Verifica protetta del provider reale — test aggiunti (30 novembre 2026)
- Aggiunti test API per `POST /api/v1/admin/provider-probe`: risposta positiva registrata con identità non esposta al client e prova negativa quando nessun provider gratuito è disponibile.
- Il test usa un provider fittizio: verifica il contratto dell'endpoint, **non** dimostra che un provider reale sia configurato o funzionante.
- Nessun provider reale contattato e nessuna quota consumata.
- Commit test: `ece73d6d325d180525edd06357818fb1422782ee`.


## CI backend — verifica provider probe (30 novembre 2026)
- Commit test `ece73d6d325d180525edd06357818fb1422782ee`: GitHub Actions run `46512616698` (run #1323, Backend tests) conclusa con `success`.
- Commit registro `9ad4f6eda81b56fc8b0fd0260afbf03c01b04235`: GitHub Actions run `46512634226` (run #1324, Backend tests) conclusa con `success`.
- Questo conferma il superamento della suite backend nel runner CI con PostgreSQL 16 effimero; non è un test contro provider reale, hosting pubblico o database persistente di produzione.
- Link run test: https://github.com/damianoavvocato-star/SuperIA/actions/runs/46512616698


## Scadenza e vincolo di configurazione della prova provider — 30 novembre 2026
- Aggiunti test dedicati allo stato persistente della prova provider: validità solo per provider/modello/fingerprint corrispondenti, scadenza oltre 15 minuti, rifiuto di timestamp futuri e TTL non positivo.
- Commit test: `2876262b1608919683f87460f6b4a82216b315f5`.
- I test sono stati aggiunti al workflow backend esistente; l'esito verrà verificato dopo l'esecuzione CI.
- Non è stata inviata alcuna richiesta a provider reale e non è stata consumata quota. Nessun deploy o APK.


## CI e ulteriori test dello stato probe — 30 novembre 2026
- GitHub Actions run `46513007208` per il commit `2876262b1608919683f87460f6b4a82216b315f5` conclusa con `success`.
- Aggiunti altri due casi: rifiuto di identità incompleta e sostituzione del record precedente quando cambia la configurazione dello stesso provider.
- Commit test aggiuntivi: `4566c3652915f18ced9557dd8700cabe941068e1`.
- La CI positiva copre i test presenti nel commit precedente; i due nuovi casi sono in attesa della propria esecuzione CI.
- Nessun provider reale contattato, nessuna quota consumata, nessun servizio esterno attivato e nessun APK creato.


## Invalidazione della prova provider dopo errore — 30 novembre 2026
- Aggiunto test API che registra una prova valida precedente, simula un errore upstream e verifica che la prova precedente venga invalidata.
- Evita che un precedente esito positivo continui a rendere apparentemente pronto il backend dopo una verifica fallita.
- Commit test: `6e58d7882bbfff8a16e1476950480f7c036a0f77`.
- I test aggiuntivi per identità incompleta/sostituzione e invalidazione attendono l'esito CI.
- CI precedente per commit `4566c3652915f18ced9557dd8700cabe941068e1`: run `46513163107` conclusa con `success`.
- Nessun provider reale contattato, nessuna quota consumata, nessun deploy o APK.


## CI invalidazione probe e protezione database Vercel — 30 novembre 2026
- CI run `46513361883` per il test di invalidazione della prova provider dopo errore: `success`.
- Aggiunti test per garantire che Vercel Preview/Production non possano essere degradati a development tramite `SUPERIA_ENVIRONMENT`, e che SQLite venga rifiutato in entrambi gli ambienti.
- Aggiunti test complementari che accettano PostgreSQL condiviso anche quando la variabile applicativa dichiara development: prevale l'ambiente effettivo della piattaforma Vercel.
- Commit test: `abb30fa966d56368719480d6cd8d3526e003b417`.
- Nuova CI in attesa; nessun database remoto contattato, nessun account/servizio creato, nessun deploy o APK.


## Controlli token senza DDL nel percorso di richiesta — 30 novembre 2026
- CI run `46513361883` (invalidazione probe dopo errore) conclusa con successo.
- Individuato un punto da correggere: `validate_device_token` e `device_id_for_token` richiamavano l'inizializzazione dello schema a ogni autenticazione, potenzialmente eseguendo DDL sul percorso caldo delle richieste.
- Rimosso il DDL da entrambe le letture di autenticazione; lo schema resta responsabilità del pairing/setup amministrativo.
- Aggiunto test che rende l'inizializzatore incompatibile durante le verifiche e dimostra che entrambi i controlli token continuano a funzionare senza invocarlo.
- Commit codice: `ca2f022c7a777c8917e13d2a725786eb9ab0da5d`.
- Commit test: `53446d344d53434ad7fedb5ffac4dc63c1d44088`.
- CI dei test Vercel `46513631766` ancora in corso al momento dell'aggiornamento; nuova CI per il test no-DDL attesa.
- Nessun provider reale contattato, nessun DB remoto o servizio creato, nessun deploy o APK.


## Provisioning schema autenticazione in readiness protetta — 30 novembre 2026
- Verificato che la rimozione del DDL dalle letture token è coperta da CI: run `46513798053` e `46513812880` concluse con successo.
- Individuato un problema di bootstrap: il controllo readiness verificava `device_tokens` ma non inizializzava la tabella; su un database PostgreSQL appena creato, l'associazione sarebbe rimasta bloccata anche dopo la manutenzione iniziale.
- Corretto il flusso: la readiness amministrativa protetta inizializza ora lo schema autenticazione; il percorso di ogni richiesta continua a non eseguire DDL.
- Aggiunto test API che verifica il provisioning e conferma che readiness resta degradata se il provider non ha una prova upstream valida.
- Commit provisioning: `abace16f02029a3930abd691095da666ccfb6d8b`.
- Commit correzione indentazione: `b97c8733bc56643f6b0389e69f4f1c56cdbc407f`.
- Commit test: `2c121fa10f4f3899e798878808e6e1429e03e3e3`.
- CI dei nuovi test readiness ancora in corso al momento dell'aggiornamento; verificare il risultato prima di considerare conclusa la microfase.
- Nessun database remoto creato, nessun provider reale contattato, nessun deploy o APK.


## Bootstrap autenticazione e rollback transazioni — 30 novembre 2026
- CI run `46514004838` per il test di provisioning dello schema autenticazione in readiness: **success**.
- CI run `46513977440` per la correzione della struttura readiness: **success**.
- La run `46513961242` sul commit intermedio `abace16` era fallita per un errore di indentazione introdotto nella modifica successiva; la correzione è nel commit `b97c8733bc56643f6b0389e69f4f1c56cdbc407f`, verificato con CI verde.
- Aggiunti test SQLite e PostgreSQL (quest'ultimo eseguito quando è configurato il servizio CI) per garantire che le operazioni non confermate vengano annullate quando una connessione viene chiusa dopo un'eccezione.
- Commit test rollback: `b112e1efddd07f71a29a18f004dfc52cac42cce5`.
- La gestione connessioni resta intenzionalmente una connessione breve per operazione: non introdotto un pool globale, che sarebbe rischioso da condividere tra istanze/serverless e non è giustificato senza dati di carico e limiti del database remoto.
- Nessun provider reale contattato, nessun DB remoto o servizio creato, nessun deploy o APK.


## Rollback esplicito delle connessioni — 30 novembre 2026
- Rafforzato il context manager del database: quando un'operazione esce con eccezione, esegue esplicitamente `rollback()` prima di chiudere la connessione; la chiusura avviene comunque tramite `finally`, anche se il rollback solleva un errore.
- La modifica rende esplicito e uniforme il comportamento già coperto dai test di rollback SQLite e PostgreSQL, evitando di affidarsi soltanto al rollback implicito del driver alla chiusura.
- Commit codice: `f6622dc7fe30be999a52c137f0da0e217c744c17`.
- I test esistenti di rollback sono già presenti; esito CI per questo nuovo commit da verificare. Nessun test viene dichiarato superato in questa fase.
- Nessun pool globale introdotto; nessun database remoto, provider reale, deploy o APK attivato/generato.


## Test chiusura connessione se rollback fallisce — 30 novembre 2026
- Aggiunto un test unitario con connessione simulata: se il rollback solleva un'eccezione, il context manager deve comunque chiamare `close()` e propagare l'errore.
- Il test copre il ramo `finally` introdotto nel context manager e completa i test d'integrazione rollback SQLite/PostgreSQL già presenti.
- Commit test: `177feee42e6c904aadb105a4b0778bf61f306d50`.
- Stato CI non ancora pubblicato al momento dell'aggiornamento; nessun esito viene dichiarato.
- Nessun provider reale, database remoto, deploy o APK attivato/generato.


## Idempotenza concorrente PostgreSQL — 30 novembre 2026
- Aggiunto un test d'integrazione PostgreSQL che apre due worker concorrenti con connessioni distinte e prova a reclamare la stessa coppia dispositivo/request ID nello stesso momento.
- Criterio: un solo worker deve ottenere `claimed` e un lease token; l'altro deve ricevere `processing`. Il test usa il database PostgreSQL effimero del workflow CI quando configurato e viene saltato localmente se `SUPERIA_TEST_POSTGRES_URL` non è disponibile.
- Commit test: `9c14a215209d17b760c85838d54e6c5db05109d9`.
- CI non ancora verificata per questo commit. Il test non dimostra ancora la persistenza su un database remoto di produzione né il recupero dopo riavvio reale del backend.
- Nessun provider reale contattato, nessun servizio remoto creato, nessun deploy o APK.


## Recupero richiesta persistente dopo riavvio backend — 30 novembre 2026
- Aggiunto un test che simula la perdita dello stato di processo ricaricando il modulo backend, mantenendo intatto il database SQLite su file.
- Dopo la scadenza della lease, il nuovo processo logico recupera la richiesta con un token di proprietà nuovo; il vecchio proprietario non può completarla, mentre il nuovo può registrare la risposta cifrata e riprodurla tramite un nuovo accesso al database.
- Commit test: `f39de7f4b1bf9974a1374f734e6899bfa9cf58d1`.
- Il test verifica la persistenza locale su file e il recupero della lease; non sostituisce un test su PostgreSQL remoto condiviso né un riavvio reale del servizio distribuito. In caso di crash, una richiesta resta in stato processing fino alla scadenza della lease (2 minuti dall'ultimo heartbeat); la generazione può quindi dover essere ripetuta. Exactly-once con provider esterno non è garantibile nella finestra tra risposta upstream e commit sul database.
- CI per questo commit non ancora verificata. Nessun provider reale contattato, nessun servizio remoto creato, nessun deploy o APK.


## Recupero concorrente delle lease scadute — 30 novembre 2026
- Aggiunti test concorrenti per due worker che tentano di recuperare la stessa richiesta dopo la scadenza della lease, sia su SQLite sia sul servizio PostgreSQL effimero della CI.
- Criterio: un solo worker ottiene la nuova lease e un token di fencing; l'altro osserva la richiesta già in elaborazione. Il token del precedente proprietario resta distinto.
- Commit test: `199a47afa3dd11d9eb8dd7089f9d9b89a78d9690`.
- I test non sono ancora dichiarati superati: CI da verificare. Nessuna chiamata a provider reali, nessuna infrastruttura remota o APK.


## Riduzione del tempo di recupero delle richieste abbandonate — 30 novembre 2026
- Ridotta la durata della lease di elaborazione da 30 a 2 minuti. Lo stream attivo continua a rinnovarla ogni 15 secondi tramite heartbeat SSE e durante l'arrivo dei delta.
- Dopo un arresto improvviso del backend, una nuova istanza può quindi recuperare una richiesta abbandonata dopo circa 2 minuti dall'ultimo heartbeat, invece di attendere 30 minuti. Il token di fencing impedisce al vecchio proprietario di completare la richiesta dopo il recupero.
- La modifica non risolve la finestra di incertezza del provider esterno: in caso di crash prima del salvataggio, la generazione può essere ripetuta. Il timeout più breve va verificato sotto carico reale prima della produzione.
- Commit codice: `3cbf5bc12bc3340cebbad05dbc30e33e2e42c0a8`. CI da verificare; nessun provider reale, deploy, database remoto o APK.


## Coerenza timeout lease e documentazione — 30 novembre 2026
- Allineato il commento del percorso di cancellazione SSE al timeout effettivo di 2 minuti.
- Aggiornati i riepiloghi operativi duplicati che riportavano ancora erroneamente 30 minuti.
- Aggiunto un test esplicito che blocca regressioni del valore `PROCESSING_LEASE_SECONDS` rispetto a 120 secondi.
- Commit codice/commento e test registrati nei commit successivi; CI non ancora verificata.


## Coerenza risposta vuota tra backend e Android — 30 novembre 2026
- Il backend ora rifiuta l'evento done se il provider non ha prodotto testo non vuoto: la richiesta viene marcata failed, non archiviata come risposta completata.
- Aggiunto test di regressione che verifica evento SSE error, stato persistente failed e recupero riuscito con lo stesso request ID e payload.
- La modifica allinea il contratto backend al parser Android, che già rifiuta le risposte vuote. CI da verificare dopo il push.


## Recupero Android di output parziale dopo process death — 30 novembre 2026
- Esteso il test strumentale a due invocazioni già predisposto per il riavvio: ora salva insieme la richiesta utente pendente, il request ID, il payload immutabile, il testo parziale dell'assistente e la memoria di progetto cifrata.
- La seconda invocazione verifica che tutti questi dati, incluso il testo parziale e il suo identificativo, siano riletti dall'archivio cifrato dopo il force-stop del processo.
- Il test verifica la persistenza del transcript, non l'esecuzione automatica del retry né una connessione a un backend/provider reale. La suite strumentale resta disattivata e non è stata eseguita.
- Nessun APK, deploy, provider reale o servizio esterno creato/attivato.


## Copertura aggiuntiva parser SSE Android — 30 novembre 2026
- Aggiunti test JVM per separatori SSE con soli carriage return (CR), oltre ai casi LF/CRLF già presenti, e per il limite massimo della risposta misurato in byte UTF-8 anziché nel numero di caratteri.
- Il secondo caso usa testo multibyte: impedisce regressioni che consentirebbero risposte oltre 128 KiB pur restando sotto il limite contando soltanto i caratteri.
- Test aggiunti al repository ma non dichiarati eseguiti: status CI non disponibile al momento del commit. Nessun APK o test strumentale eseguito.


## Limiti di lettura degli archivi cifrati Android — 30 novembre 2026
- Audit: la cronologia usava letture `readBytes()` e decompressione GZIP senza limiti, consentendo allocazioni eccessive da un archivio locale corrotto o sostituito.
- Correzione: archivio compresso massimo 8 MiB, transcript decompresso massimo 32 MiB e memoria progetto massimo 256 KiB; i salvataggi applicano gli stessi limiti e il formato legacy Base64 viene controllato prima della decodifica.
- Test JVM aggiunti per lettura oltre soglia e decompressione GZIP oltre soglia.
- Test non eseguiti in questa sessione; CI non ancora verificata. Nessun APK creato.


## Protezione cancellazione durante lo streaming — 1 dicembre 2026
- Audit della UI: la conferma di eliminazione progetto era disponibile anche mentre la richiesta online stava aggiornando e persistendo la cronologia. Questo poteva cancellare gli archivi e consentire allo stream ancora attivo di riscriverli.
- Correzione: la conferma di eliminazione resta disabilitata durante la generazione; la finestra spiega che occorre attendere la fine o l'interruzione della risposta. La cancellazione torna disponibile quando lo stato di generazione è terminato.
- Verifica effettuata sul codice e commit GitHub; test Android/CI non eseguiti in questa sessione. Nessun APK, provider reale o deploy.


## Invariante singola richiesta pendente — 1 dicembre 2026
- L'invio UI blocca già nuovi messaggi finché esiste una richiesta pendente; la validazione dell'archivio ora applica la stessa regola e rifiuta transcript corrotti con più richieste pendenti contemporanee.
- Aggiunti test per rifiutare due richieste pendenti e accettare invece una richiesta pendente con il relativo output parziale dell'assistente.
- Modifica e test salvati su main; test non eseguiti in questa sessione e CI da verificare. Nessun APK, provider reale o deploy.


## Limite byte UTF-8 sulle righe SSE dei provider — 1 dicembre 2026
- L'audit ha rilevato che il limite delle righe SSE upstream era contato in caratteri Python: una riga composta da caratteri multibyte poteva occupare oltre 64 KiB pur restando sotto 64 Ki caratteri.
- Correzione: il router misura ora la lunghezza effettiva in byte UTF-8 e rifiuta la riga oltre 64 KiB prima del parsing JSON.
- Aggiunto un test di regressione con caratteri UTF-8 a due byte: il numero di caratteri resta sotto soglia, ma la dimensione in byte la supera.
- Modifica e test salvati su main; test non eseguiti in questa sessione e CI da verificare. Nessun provider reale contattato, nessun servizio remoto, deploy o APK.


## Limite lettura archivi documentali cifrati — 1 dicembre 2026
- Audit della micro-fase 30: la lettura degli archivi documentali usava `readBytes()` senza limite, anche se l'importazione applica già soglie alla dimensione del file e all'archivio complessivo.
- Correzione: la lettura tramite `AtomicFile` è ora limitata a 1 MiB per documento; il controllo avviene durante la lettura, prima di allocare l'intero contenuto. Gli archivi oltre soglia causano errore fail-closed e non vengono cancellati.
- Aggiunto test strumentale Android che crea un archivio oltre 1 MiB e verifica sia il rifiuto sia la conservazione del file originale.
- Modifica e test salvati su main; test strumentale non eseguito. Nessun APK, provider reale o deploy.


## Pulizia risultati documentali dopo modifiche all'archivio — 1 dicembre 2026
- Audit privacy dell'interfaccia documenti: dopo una ricerca, i risultati recuperati restavano in memoria UI anche se il documento selezionato veniva eliminato; potevano quindi essere riaggiunti al contesto della chat.
- Correzione: la cancellazione di un documento azzera query e risultati recuperati. Inoltre, una ricerca completata in ritardo viene scartata se nel frattempo cambia la query o l'insieme dei documenti dell'archivio.
- Verifica statica del blocco UI e aggiornamento della documentazione; nessun test Compose eseguito e CI non verificata.


## Limite SSE applicato durante la lettura del provider — 1 dicembre 2026
- Audit del router: il precedente controllo verificava la lunghezza della riga soltanto dopo `httpx.aiter_lines()`; il client aveva quindi già accumulato la riga completa in memoria prima del controllo, rendendo inefficace la protezione contro una riga senza limite.
- Correzione: parser SSE incrementale su blocchi da 8 KiB, limite di 64 KiB UTF-8 applicato al buffer prima di completare la riga, supporto delimitatori LF/CRLF/CR e rifiuto di UTF-8 non valido. L'errore resta gestito secondo la regola failover solo prima del primo token.
- Aggiunto test con stream upstream continuo senza delimitatore: verifica che il router interrompa la lettura vicino al limite invece di consumare tutto il flusso.
- Codice e test salvati su main; test non eseguiti localmente, CI non verificata. Nessun provider reale contattato e nessuna quota consumata.

## Efficienza e confini dei blocchi nel parser SSE provider — 1 dicembre 2026
- Ottimizzata la ricerca dei delimitatori: usa bytearray.find con un cursore di scansione, così ogni blocco nuovo viene esaminato una sola volta (ri-controllando soltanto l'ultimo byte per delimitatori divisi tra blocchi); evita il costo quadratico sulle righe lunghe.
- Gestito anche un CR finale come delimitatore valido a EOF; CRLF diviso tra due blocchi resta un singolo delimitatore.
- Aggiunti test mirati per CRLF diviso tra blocchi, CR finale a EOF e carattere UTF-8 multibyte diviso tra letture.
- Modifiche salvate su main; test non eseguiti localmente e CI da verificare. Nessun provider reale contattato, nessuna quota consumata, nessun servizio esterno attivato e nessun APK creato.

## Retry-After dei provider — 1 dicembre 2026
- Il router ora rispetta l'header HTTP `Retry-After` sui 408/5xx sia in chat streaming sia non-streaming; accetta delta-secondi e data HTTP, usa 15 secondi se assente/non valido e limita l'attesa a un'ora.
- Il comportamento 429 resta volutamente distinto: disabilitazione persistente e failover solo verso altri provider gratuiti già autorizzati, perché il 429 può rappresentare quota giornaliera o account-wide.
- Aggiunti test per ritardo 120 secondi, data HTTP, header non valido e limite superiore.
- Nessun provider reale contattato e nessuna quota consumata. Test da verificare tramite CI.

## Streaming SSE senza buffering artificiale — 1 dicembre 2026
- La CI aveva individuato una regressione: `aiter_bytes(chunk_size=8192)` poteva attendere il riempimento del blocco prima di consegnare dati già ricevuti, impedendo al router di rilevare correttamente una disconnessione dopo un delta parziale.
- Il parser usa ora `aiter_bytes()` senza chunk_size e processa immediatamente i byte disponibili in sottoblocchi da 8 KiB, mantenendo il limite di 64 KiB per riga e la scansione lineare con cursore.
- Il test esistente che interrompe lo stream dopo il primo token verifica che il testo parziale venga emesso e che non avvenga failover su un secondo provider. La nuova CI sul commit correttivo è da attendere.
- Il rispetto di `Retry-After` per 408/5xx è stato aggiunto sia al flusso streaming sia non-streaming; i test includono delta-secondi, data HTTP, valore invalido e limite massimo.
- Nessun provider reale contattato, nessuna quota consumata, nessun servizio esterno attivato e nessun APK creato.


## Verifica CI backend — 1 dicembre 2026
- Il workflow GitHub Actions `Backend tests` sul commit `e63baf927c000e76059111f919fe2cfaab51bfe5` è terminato con esito `success`.
- Il job `test` ha completato con successo installazione dipendenze e comando `PYTHONPATH=services/api pytest -q services/api/tests`; tutti i test backend previsti dalla suite sono passati.
- Questo risultato verifica la suite backend automatizzata, non l'integrazione con provider reali, il deploy, il database remoto o il funzionamento su telefono.
- Nessun provider reale contattato, nessuna quota consumata, nessun servizio esterno attivato e nessun APK creato.


## Audit idoneità provider aggiornato — 1 dicembre 2026
- Ricontrollate le fonti ufficiali di Cloudflare Workers AI, GroqCloud, Gemini API, OpenRouter, Cohere, Synap402 e Z.AI.
- Candidati condizionati per il pool privato: Cloudflare Workers AI (10.000 Neurons/giorno sul piano Free, hard-stop oltre quota), GroqCloud (Free tier con limiti per modello; Developer richiede metodo di pagamento) e Gemini API Free (modelli selezionati; Google può usare i prompt per migliorare i prodotti, condizione accettata dall'utente; nessun billing o feature a consumo).
- OpenRouter resta escluso dalla chat privata predefinita finché non viene fissato un provider upstream con policy dati verificata; Cohere Trial non è idoneo all'uso production/commerciale secondo la pagina prezzi; Synap richiede autorizzazione scritta per uso gateway multiutente; Z.AI non ha ancora evidenza documentale sufficiente per tutti i requisiti.
- Aggiornato il registro docs/AI_PROVIDER_FREE_TIER_AUDIT_2026-11-23.md con fonti ufficiali e decisioni. Gli adapter presenti nel codice non sono una certificazione contrattuale né prova di attivazione.
- Nessun account/chiave creati, nessuna chiamata a provider reali, nessuna quota consumata, nessun servizio remoto attivato e nessun APK creato.


## Esclusione Gemini Free per vincolo EEA — 1 dicembre 2026
- Verificate le condizioni aggiuntive ufficiali Google: un API Client reso disponibile a utenti nello Spazio Economico Europeo, Svizzera o Regno Unito può usare soltanto Paid Services. Il piano Free Gemini API non è quindi utilizzabile per la distribuzione di SuperIA in Italia/EEA; il consenso dell'utente all'uso dei prompt per migliorare i prodotti non rimuove il vincolo.
- Rimosso Gemini da `FreeOnlyRouter.PROVIDER_ORDER`; adapter e allowlist restano solo per test isolati. Aggiunto test che verifica che Gemini Free non compaia tra i provider configurati né tra i modelli esposti.
- Aggiornato il registro provider con la correzione e la fonte primaria https://ai.google.dev/gemini-api/terms.
- Nessun piano Paid, billing, account, chiave o chiamata provider attivati; nessun APK creato. Test/CI della nuova modifica ancora da eseguire/verificare.


## SuperIA personale esclusivamente online — 2 dicembre 2026
- Decisione utente confermata: nessun modello locale, nessun Gemma e nessun download di pesi. SuperIA resta una chat online personale sui dispositivi dell'utente.
- Obiettivo: massimizzare provider online gratuiti e continuità lecita, senza abbonamenti, carta obbligatoria, billing, auto-top-up o aggiramento delle quote.
- Audit del router: il pool di produzione è ristretto ai candidati condizionati Groq e Cloudflare. Gemini Free è escluso per il vincolo EEA; Cohere, Synap, Z.AI e OpenRouter restano adapter per test isolati, non provider selezionabili in produzione.
- Separata la lista di test degli adapter dalla allowlist runtime di produzione; aggiunto test dedicato per verificare la allowlist e aggiornato il test status che ancora si aspettava Gemini.
- Nessun provider reale contattato, nessuna chiave/account creati, nessuna quota consumata, nessun servizio remoto attivato e nessun APK creato. CI da verificare.


## Ricognizione provider aggiuntivi — 2 dicembre 2026
- Verificati nuovi servizi tramite documentazione ufficiale: NVIDIA NIM, Alibaba Cloud Model Studio, Cerebras, SambaNova, Mistral, Hugging Face e GitHub Models.
- NVIDIA NIM espone endpoint gratuiti per sviluppo, ma non sono stati verificati limiti account-level, requisiti carta e hard-stop; rimane candidato da verificare, non integrato.
- Alibaba Model Studio concede quote nuovi utenti soltanto in Singapore, per 90 giorni; alla scadenza/esaurimento passa automaticamente a pay-as-you-go se non è stata attivata manualmente la modalità Free Quota Only. Escluso dalla rotazione continua.
- Cerebras offre soltanto crediti Free Trial da 5 USD con scadenza a 30 giorni; nessuna quota permanente. Escluso.
- SambaNova richiede un metodo di pagamento e l'acquisto di crediti per iniziare le chiamate API. Escluso.
- Mistral La Plateforme Free non include chiamate API; l'API risponde 402 finché non si abilita pay-as-you-go o un piano con API. Escluso.
- Hugging Face Inference Providers non offre crediti agli account Free; occorre acquistare crediti o piano a pagamento. Escluso.
- GitHub Models risulta ritirato dal 30 luglio 2026, inclusa l'API. Escluso.
- Nessun provider aggiunto alla allowlist. Nessun account/chiave/metodo di pagamento creato, nessuna chiamata API e nessuna quota consumata.
- CI per la separazione allowlist/test adapter: workflow Backend tests completato con successo per commit 3957dc2acaabd6a4258d5e864523b238b32fe2d0 e tracker c0cc27f39a530cce69d67910c93aa40c0f1e3da0. Il workflow sul solo commit router 9241a30763a3321e04d4640bc19ffd521bc28ccb era fallito perché il test aggiornato non era ancora presente a quel commit; i commit successivi di test e documentazione hanno superato la suite.


## Esclusione NVIDIA NIM hosted dalla rotazione reale — 2 dicembre 2026
- Verificata la FAQ ufficiale NVIDIA: il Developer Program concede endpoint API hosted gratuiti per prototipazione e accesso NIM per ricerca, sviluppo e test; l'uso in produzione è definito come qualunque attività non di sviluppo/test/ricerca/valutazione, inclusa l'attività non di test che serve utenti finali. Per la produzione NVIDIA richiede una licenza AI Enterprise.
- La chat SuperIA personale, anche se usata da un solo utente, è attività continuativa reale e non test: NVIDIA NIM hosted non è idoneo alla rotazione gratuita. La dicitura “Free Endpoint” non cambia il limite d'uso.
- Aggiornato `docs/FREE_PROVIDER_BILLING_AUDIT.md`; NVIDIA resta escluso dal router. Il self-hosting è incompatibile con la decisione online-only.
- Fonti: https://docs.api.nvidia.com/nim/docs/product e https://docs.api.nvidia.com/nim/docs/run-anywhere.
- Nessun account/API key creati, nessuna chiamata live o quota consumata; nessun servizio remoto attivato e nessun APK creato.


## Rivalutazione Groq e Cloudflare — 2 dicembre 2026
- Groq Services Agreement aggiornato 22 giugno 2026: dichiara espressamente che Cloud Services e AI Model Services non sono per uso consumer. SuperIA è personale e consumer: Groq viene rimosso dalla allowlist produzione, pur mantenendo l'adapter per test isolati. La quota Free e l'assenza di carta non prevalgono sulla restrizione contrattuale.
- Cloudflare Workers AI: documentazione aggiornata conferma 10.000 Neurons/giorno nel piano Free e blocco delle operazioni oltre quota; i modelli con billing obbligatorio restano esclusi. La policy standard promette zero retention e no training, ma logging/caching e storage stateful possono conservare contenuti e dovranno restare disattivati.
- Allowlist produzione ridotta a `("cloudflare",)`; Groq escluso dal runtime. Aggiunto test che verifica sia l'allowlist sia l'impossibilità di configurare Groq quando il router usa la lista produzione.
- Fonti: https://console.groq.com/docs/legal/services-agreement ; https://developers.cloudflare.com/workers-ai/platform/pricing/ ; https://developers.cloudflare.com/workers-ai/platform/data-usage/ .
- Cloudflare resta non attivato finché non sono verificati account Free senza metodo di pagamento, modello senza billing e hard-stop. Nessun account/API key creati, nessuna chiamata live o quota consumata; nessun deploy o APK.


### Riferimenti modifica allowlist — 2 dicembre 2026
- Router: `47079b8c1b8097b5f97544adca292de22ad2f575`.
- Test: `b0379f24943e9a1574ee8e902429ff8544d453a4`.
- Audit provider: `ba11a86baf07d4e9e59a91a3bae9241b9a423814`.
- Tracker: `1c3dfaec5553df4ba2d463e49db4b1594421cee4` (questa annotazione è successiva).
- Verifica successiva: `PRODUCTION_PROVIDER_ORDER` risulta `("cloudflare",)`; test di produzione verifica che Groq non sia configurabile quando viene usata l'allowlist reale.
- I controlli GitHub combinati sui quattro commit hanno restituito `statuses: []`: al momento non è disponibile un esito CI verificabile per queste modifiche. Non dichiarare i test superati finché non compare un run concluso con successo.


## Cloudflare: modello selezionato e cooldown capacità — 2 dicembre 2026
- Selezionato `@cf/zai-org/glm-4.7-flash` come unico modello chat Cloudflare: scheda ufficiale multilingue, dialogo/instruction-following, contesto 131.072 token, reasoning/function calling e ZDR. È inferenza ospitata online, non un modello locale.
- Ristretta la allowlist modello a GLM-4.7-Flash; Gemma 4 rimossa dalla allowlist per tenere un solo modello nella prima integrazione (nessun modello locale viene aggiunto).
- Distinti gli errori Cloudflare 429: `3036` (quota giornaliera) resta disabilitato e richiede verifica manuale; `3040` (capacità temporaneamente esaurita) usa cooldown di 30 secondi o Retry-After valido, senza disabilitazione permanente; gli altri 429 restano fail-closed con disabilitazione manuale.
- Aggiornati i test parametrizzati sia per chat sincrona sia per SSE: quota 3036 non viene ritentata e persiste dopo ricreazione router; capacità 3040 va in cooldown e non richiama Cloudflare durante il cooldown.
- Non è stata automatizzata la riattivazione a mezzanotte: benché la pagina prezzi dichiari reset 00:00 UTC, l'issue ufficiale Cloudflare #34137 segnala casi reali in cui la quota non si è riattivata a mezzanotte. Resta verifica manuale per evitare retry incessanti.
- Fonti: https://developers.cloudflare.com/workers-ai/models/glm-4.7-flash/ ; https://developers.cloudflare.com/workers-ai/platform/errors/ ; https://developers.cloudflare.com/workers-ai/platform/pricing/ ; https://github.com/cloudflare/cloudflare-docs/issues/34137 .
- Nessun provider attivato o chiamato; nessuna chiave/account creati; nessun deploy o APK. CI da verificare.


### Riferimenti Cloudflare e verifica — 2 dicembre 2026
- Router gestione errore capacità `3040`: `3dc7bd045d1d5c4e4070d8817a90715df9b99e50`.
- Test cooldown `3040` per SSE e chat sincrona: `d92e128f28d23ade01e0cfaad10fe6928a2b1b27`.
- Allowlist modello GLM-4.7 Flash: `b4c7a0946e50997ade05e41e6fd364d4606c58ee`.
- Test allowlist GLM-4.7 Flash e rifiuto Gemma 4: `988a5f1d1779cbaf15744116d7c5243e02f635f9`.
- Audit: `f662d258298f481cfc4ac015c9152d07e6a967af`; tracker: `44e7b80f8b5c9445bda4da2e3e5bd4949c646155`.
- Verifica GitHub combined status sui sei commit: `statuses: []` in tutti i casi; nessun esito CI disponibile al momento. I file aggiornati su `main` sono stati riletti e le modifiche chiave risultano presenti; i test non vanno considerati eseguiti.


### Allineamento test API alla allowlist Cloudflare — 2 dicembre 2026
- CI run 46816836344 e 46817047894 ha individuato un test API obsoleto: `test_provider_endpoint_reports_safe_operational_state` cercava ancora Groq nell'elenco runtime, causando StopIteration. Il run 46817047894 riportava 232 test superati e 1 fallito; il fallimento era il test non aggiornato, non un errore dell'adapter Cloudflare.
- Aggiornato `services/api/tests/test_api.py` per configurare Cloudflare con GLM-4.7 Flash e verificare lo stato operativo senza esporre la chiave: commit `34eaaf137a4571fb50fcb5a4cdfb419d143528fb`.
- Nuovo Backend tests run `46817161856` sul commit di correzione avviato; esito ancora in corso al momento dell'annotazione. Non dichiarare la suite superata fino a `completed/success`.


## Ampliamento di tutte le capacità AI gratuite — 2 dicembre 2026
- Nuova decisione utente: è accettabile che i prompt e le risposte siano usati dai provider per addestrare o migliorare i modelli; la condizione essenziale è che SuperIA resti gratuita al 100%.
- La gratuità è definita come costo totale zero: niente carta, billing, abbonamenti, acquisti, ricariche, overage o passaggio automatico a pagamento. Quote gratuite limitate sono ammesse solo con hard-stop e fallback verso un altro servizio già approvato. Vietato aggirare quote o termini.
- Creato `docs/FREE_AI_EXPANSION_PLAN.md`: catalogo delle capacità da coprire (chat, ragionamento, ricerca web, fonti, documenti, OCR, RAG, immagini, audio, voce, traduzione, video, programmazione, dati, calcoli, agenti, automazioni, 3D, didattica, funzioni specialistiche e accessibilità), classi di gratuità, gate di ammissione e piano d'integrazione.
- Aggiornato `docs/AI_CATALOG.md`: le regole storiche local-first sono sostituite dalla priorità online-only e dal nuovo criterio economico; Gemma e LLM locali restano esclusi.
- Prima ricognizione Cloudflare: il catalogo ufficiale mostra modelli per chat, embeddings/reranking, traduzione, ASR, TTS, visione, classificazione e generazione immagini; il catalogo non dimostra che ogni modello sia incluso nella quota Free. Ogni modello va verificato singolarmente. La quota di 10.000 Neurons/giorno è condivisa e deve essere protetta da hard-stop.
- Google pubblica quote gratuite per alcune API (Vision, Speech, Text-to-Speech, Translation, Video Intelligence e Natural Language), ma carta/billing e condizioni per l'account/area devono essere verificate prima di qualunque integrazione. Gemini Free non viene riattivato in Italia/EEA in assenza di una base contrattuale valida.
- La suite backend del run GitHub Actions `46817161856`, commit `34eaaf137a4571fb50fcb5a4cdfb419d143528fb`, è stata verificata: job `test` concluso `success`; pytest backend superato.
- Nessun provider/account/chiave attivato, nessuna chiamata live o quota consumata, nessun deploy, database remoto o APK creato.
- Fonti ufficiali: https://developers.cloudflare.com/workers-ai/models/ ; https://developers.cloudflare.com/workers-ai/platform/pricing/ ; https://ai.google.dev/gemini-api/docs/pricing ; https://ai.google.dev/gemini-api/terms ; https://cloud.google.com/use-cases/free-ai-tools .
- Commit piano: `f39fbfd660ad749f7a869ac728e48f7a8c6f06c1`.

## Ricognizione estesa funzioni gratuite: Cloudflare, ricerca web e strumenti non-AI — 2 dicembre 2026
- Esaminato il catalogo Cloudflare Workers AI e la pagina prezzi riga per riga: 76 modelli, categorie per chat, embeddings, classificazione/reranking, vision/image-to-text, generazione immagini, ASR, TTS, traduzione e voice activity detection.
- Chiarito un punto economico fondamentale: il piano Free offre 10.000 Neurons al giorno condivisi da tutti i modelli, non 10.000 per modello. Ogni modello consuma Neurons secondo il proprio prezzo; superata la quota, il piano Free restituisce errore. Alcuni modelli richiedono metodo di pagamento e sono vietati. Non attivare Workers Paid o AI Gateway prepaid.
- Prezzi ufficiali campione: GLM-4.7-Flash 5.500 Neurons/M input e 36.400/M output; EmbeddingGemma 2 154/M; BGE-M3 1.075/M; Whisper 41,14/minuto audio; Whisper Large v3 Turbo 46,63/minuto; MeloTTS 18,63/minuto. I modelli multimodali restano non abilitati finché account Free, costo e hard-stop non sono verificati.
- Tavily Researcher è candidato forte per ricerca/estrazione web: 1.000 crediti/mese, nessuna carta; documentazione ufficiale dice che le chiamate si fermano quando i crediti finiscono e nessun addebito avviene a meno che Pay As You Go venga attivato. Non è stato creato account o chiave; PAYG dovrà restare disabilitato.
- Exa Starter: 10 crediti mensili più bonus e nessun metodo di pagamento richiesto, ma piano Developer è Pay As You Go. Rimane condizionato finché non è dimostrato il blocco netto Starter a quota zero.
- SearXNG è software AGPL-3.0 gratuito, ma self-hosting richiede server e istanze pubbliche non sono garanzia di servizio. Whisper è MIT, ma i pesi/codice non rendono gratuita l'inferenza cloud e l'esecuzione richiede risorse.
- Elencate nel piano le funzioni non-AI a costo API zero: parsing documenti, estrazione tabelle, calcoli, conversioni, operazioni immagini e video classiche, creazione file, OCR con librerie open source. Non confonderle con inferenza AI e verificare sempre CPU/storage/banda/licenze.
- Aggiornati `docs/FREE_AI_EXPANSION_PLAN.md` e `docs/FREE_PROVIDER_BILLING_AUDIT.md`; nessuna allowlist runtime modificata, nessun provider/account/chiave attivato, nessuna chiamata live o quota consumata.
- CI precedente sul piano di espansione `b2c6a8bb64d7aa69f26d5de9330cd6aa5ffb6ad6`: run 46817529687 concluso `success`.
- Fonti ufficiali: https://developers.cloudflare.com/workers-ai/models/ ; https://developers.cloudflare.com/workers-ai/platform/pricing/ ; https://developers.cloudflare.com/workers-ai/platform/errors/ ; https://www.tavily.com/pricing ; https://help.tavily.com/articles/8298987937-billing-credits-usage-limits ; https://exa.ai/pricing ; https://github.com/searxng/searxng ; https://github.com/openai/whisper .
- Commit piano dettagliato: `9a9b62082235a44607414b70ef038b1cc6ddf0e2`; audit: `581fc66111548086df83386e3ab9667678543d73`.


## Primo strumento di ricerca web: adapter Tavily free-only — 2 dicembre 2026
- Aggiunto `services/api/app/research.py`: client Tavily limitato alla ricerca basic, chiave solo server-side, risposta massima 64 KiB, massimo 5 risultati, solo URL HTTPS, estratti limitati, nessuna risposta AI aggiuntiva e nessun raw content.
- Aggiunta rotta autenticata `POST /api/v1/research/search`. Rimane disabilitata per default e richiede tutte le attestazioni: piano free approvato, nessun metodo di pagamento, hard-stop, Pay As You Go disabilitato, policy dati approvata e API key server-side.
- Aggiunto contatore persistente e condiviso tra dispositivi: 900 crediti/mese come limite prudenziale rispetto ai 1.000 del piano Researcher. Una ricerca basic prenota un credito prima della chiamata; in caso di rete incerta si sacrifica disponibilità per evitare di oltrepassare la quota. Rate limit 10/minuto per device. Risposte provider 402/429/432/433 bloccano la ricerca per il mese corrente.
- Aggiunti test HTTP mock, hard-stop, limiti risposta, autenticazione, disabilitazione senza tutte le attestazioni e budget mensile condiviso. Nessun test live.
- Creato `docs/FREE_WEB_RESEARCH_IMPLEMENTATION.md` con le condizioni di configurazione e il contratto della rotta.
- L'adapter non è ancora collegato all'app Android e non può essere usato finché non esistono endpoint HTTPS, database remoto e chiave Tavily configurata manualmente. Nessun account o chiave creati, nessuna richiesta reale inviata, nessuna quota consumata.
- Prime esecuzioni CI hanno rilevato errori di sintassi/import durante l'aggiunta; le correzioni sono state inviate a `main`. Non dichiarare i test superati finché il run sul commit più recente termina con successo.
- Commit codice iniziale `3e9c0bed84c58cc00dfc3c799836694074833278`; rotta `f79f5c194f4b52a881a39f621a56f560e28d2335`; test client `d35e6766361bdd5caf709883afb53595cbbf43cd`; test API `cb13f2659b943b2f7fa9c73949979d054177d61a`; correzioni successive `5c237904b4ceea4d2793d426caf4b35d7f8b107e`, `21f9805aaaa50166d50fc3537834ad43bbd62717`, `e9bbc433141d9e9039481cdd24dd7a3153d97ff3`, `bf320919dd4d19779dcd2b1d80bd72030b64de22`, `8f47c3ca924c22735d47ecedac109ba578a9e4c6`, `f8dea9d527d00096ccbe51d934ec98358316ff85`.
- Documentazione rotta: `34b7c4affc632cb69b16abd3a6d33adf5097a693`.


## Ricerca web e lettura URL gratuite: primi due adapter backend — 2 dicembre 2026
- Tavily Researcher: candidato ufficiale con 1.000 crediti/mese, senza carta e hard-stop salvo attivazione volontaria Pay As You Go. Implementato adapter backend e rotta autenticata `POST /api/v1/research/search`, disabilitata per default; richiede tutte le attestazioni no-card/hard-stop/PAYG off/data policy e chiave server-side. Budget persistente globale 900 crediti/mese, rate limit per dispositivo, solo ricerca basic, max 5 risultati, risposta limitata e URL HTTPS; su errori quota 402/429/432/433 blocco fino al mese successivo. Nessuna chiave/account creati e nessuna chiamata live.
- Jina Reader: documentazione ufficiale offre lettura URL e PDF via `r.jina.ai`, senza chiave fino a 20 RPM. Implementata rotta autenticata `POST /api/v1/research/read`, disabilitata per default finché non sono approvate gratuitamente condizioni e termini. Nessuna API key. Limite globale 15 RPM, 5 RPM/device, HTTPS soltanto, host locali/IP non pubblici rifiutati, porta solo 443, risposta max 64 KiB, nessun retry su quota.
- Le due rotte non sono ancora collegate all'app Android e il backend non è pubblicato; non sono utilizzabili dal telefono. Nessun provider/account/chiave attivato, nessuna quota consumata e nessun deploy.
- Test GitHub Actions run 46820411573 sul commit `32fd2f1c0f5918df4baa9bc6f61b8d4ff1e068e1`: `258 passed, 1 warning`. Un run intermedio 46820329823 aveva 2 fallimenti solo perché i fake reader dei test non dichiaravano la proprietà `enabled`; i test sono stati corretti e run successivo superato.
- Ulteriori hardening dopo il run 46820411573: rifiuto delle porte diverse da 443, test relativo. CI sui commit `ba3cf410c80370360015c9696671c292fa8281ce`, `5ab949b2a130339c4657833010dc4eaf49ff1e3c` e `2c551c9970db082317a7591baecd6734ed6bfd11` ancora da completare/verificare.
- Documenti aggiornati: `docs/FREE_AI_EXPANSION_PLAN.md`, `docs/FREE_PROVIDER_BILLING_AUDIT.md`, `docs/FREE_WEB_RESEARCH_IMPLEMENTATION.md`.
- Fonti ufficiali: https://www.tavily.com/pricing ; https://help.tavily.com/articles/8298987937-billing-credits-usage-limits ; https://jina.ai/en-US/reader/ ; https://jina.ai/en-US/api-dashboard/rate-limit/ .


## Protezione DNS e redirect per Jina Reader — 2 dicembre 2026
- Rafforzato JinaReaderClient: prima di inoltrare un URL a r.jina.ai, risolve il dominio con timeout di 5 secondi e rifiuta indirizzi non globali, DNS vuoto o errori di risoluzione. La richiesta HTTP non segue redirect.
- Aggiunti test mock per risoluzione DNS mista pubblico/privato, DNS non disponibile e redirect; nessun test esegue richieste DNS o HTTP reali.
- Limite residuo documentato: resta possibile una discrepanza temporale tra DNS verificato dal backend e DNS risolto dal proxy Jina. Il servizio resta disattivato per impostazione predefinita e richiede approvazione esplicita.
- Commit codice: 4d38b65e7d2b113edd69b4fd5dcc6f8c05033ef0; test: 33ee5005f4490b5748cd913ee4c56b9ff3aeb31b; documentazione: 4aa2d2f7386898e51fd5bc06846774817c920606.


## Ricerca bibliografica OpenAlex gratuita e keyless — 2 dicembre 2026
- Aggiunto OpenAlex per ricerca scientifica/metadati (non ricerca web generale): API base gratuita senza chiave o account, dati CC0. Nessuna API key, account o metodo di pagamento creato; il percorso con chiave/prepaid resta escluso.
- Backend: adapter OpenAlex, endpoint autenticato POST /api/v1/research/scholarly, fino a 5 risultati, risposta massima 64 KiB, rate limit 5/min per dispositivo e 20/min globale, budget prudenziale persistente 80 richieste/giorno UTC; HTTP 429 esaurisce il budget fino al reset UTC.
- Test mock per richiesta keyless, output metadata, validazione query, risposta 429, dimensione massima, budget giornaliero condiviso e autenticazione/route.
- Nessuna richiesta live e nessuna quota consumata; endpoint non ancora collegato ad Android e non utilizzabile dall'app sul telefono.
- Fonti ufficiali: https://help.openalex.org/api/authentication/ ; https://help.openalex.org/api/ .
- Commit adapter: 0094f5903bb708bd475c1f92ad861f7e38729457; route: 46dc4d325fb22c88b90156d5f90ed63bf06fe1bd; hardening metadata: 8b90ec67353cacfe8b119936343c0062cccaf21f; test client: 9035d556adfaca7f1226f8f52c0163d65d44cd2c; test API: 3ca716066413253bb18c157df2da58665cc97dd7; docs implementation: 81ad81b6ce24466a12e92de887735bd5a3e89956; plan: 0bef650e1c1e084f8ed1c984e8acd0b4843ca86b; audit: 6743cf1ee489e60ceb2b615155cc3b985e92eb70.


## Client Android e pannello Ricerca online — 2 dicembre 2026
- Aggiunto OnlineResearchClient nel client Android: chiamate autenticate a ricerca web Tavily, lettura URL Jina e ricerca scientifica OpenAlex; solo HTTPS, token dispositivo, nessun redirect, risposta massima 64 KiB, nessuna chiave provider sul telefono.
- Aggiunto pannello Ricerca alla schermata chat con query web, ricerca pubblicazioni e lettura URL HTTPS. I risultati restano visualizzati nel pannello e non vengono iniettati automaticamente nella conversazione.
- Aggiunti test JVM per rifiuto HTTP, token mancante e query troppo breve. Non eseguiti build/test Android; nessun APK creato.
- Commit client: 5b5c648bf584185b21183cf88516530c33f684ed; UI: 35dc89fe4388cd082404197eedac44a740dae835; test: 534488a470f6a77db68017f2f60dd576b37cd763; documentazione: 57e870b8b090b3554edd0e306cc12e6f2664aaa7.


## Collegamento strumenti di ricerca alla chat Android — 2 dicembre 2026
- Il pannello Ricerca ora invoca le rotte backend per Tavily (ricerca web, se abilitata), Jina Reader (lettura URL, se abilitata) e OpenAlex keyless (ricerca bibliografica gratuita).
- I risultati sono mostrati in un pannello separato e non vengono ancora inseriti automaticamente nel contesto della conversazione; il collegamento al backend richiede pairing e servizio HTTPS/database effettivamente attivi.
- Corretto il riferimento Kotlin alla funzione condivisa di lettura limitata dei corpi HTTP di errore: dentro OnlineAssistantClient è richiamata come membro, dall'oggetto OnlineResearchClient è qualificata come OnlineAssistantClient.readBoundedHttpErrorBody.
- CI backend: suite Python completata con successo sul commit 76575294 (run 46848391396). CI Android del commit 514479db in corso al momento dell'aggiornamento; precedenti run Android hanno rilevato errori di qualificazione Kotlin poi corretti. Non dichiarare ancora superata la CI Android.
- Nessun APK creato; nessun provider live contattato, nessuna quota consumata, nessun account/chiave o servizio attivato.
- Commit Android fix: 514479dbadb9754a9f2b61e580eaeeed773ce1ab.


## Ricerca Crossref e Wikipedia integrate — 2 dicembre 2026
- Backend: nuovi adapter Crossref (pool Public anonimo, nessuna chiave) e Wikipedia italiana (API pubblica, User-Agent identificativo), endpoint autenticati `/api/v1/research/crossref` e `/api/v1/research/wikipedia`.
- Limiti: Crossref 1 richiesta/s globale e 5/min/device; Wikipedia 8/min globale e 5/min/device; entrambi massimo 5 risultati e 64 KiB di risposta upstream, redirect disabilitati, HTTP 429 gestito con pausa.
- Android: aggiunti client e pulsanti Crossref/Wikipedia nel pannello Ricerca; i risultati mostrano link e metadati e non sono inseriti automaticamente nella chat.
- Test aggiunti: adapter mock, assenza chiave Crossref, User-Agent, 429, route autenticate e validazione input Android.
- Commit backend adapter: 01c04d3c7ea24e8ed59d939503388463eb4c2bdc; route: 1caa2f9853b5e50d02701a24dfa9fe1bab50dc70; test adapter: c34d7e6643edc716f0b1104b2ef1e0289ad46518; test route: fb0348c2063fb2fc702f3dd5b183908e2d8c032f; client Android: 8c26360fa40cf01d6a824081d3820a1375d28618; UI: 52827c127b10f10eb8b317b8ab4fbdec9fb81006; test Android: 81d0eb3a8f8ae941c5c796800a50c531b63db2fa.
- CI avviata dai commit; esito da verificare. Nessuna build APK, nessuna chiamata provider live, nessuna quota consumata.


### Verifica CI strumenti Crossref/Wikipedia — aggiornamento 2 dicembre 2026
- Suite backend `test_research.py` completata con successo sul commit test adapter `c34d7e66` (run 46848929773).
- Test endpoint/route Crossref e Wikipedia completati con successo sul commit `fb0348c2` (run 46848951569).
- Test route commit `1caa2f98` e adapter commit `01c04d3c` hanno completato con successo i rispettivi workflow (run 46848912111 e 46848887752).
- Workflow Android per i nuovi client/UI/test è ancora in esecuzione (run 46848969704, 46848990870, 46849003582); non dichiarare completata la verifica Android finché non termina.
- Nessuna chiamata reale ai provider, nessun account/chiave/pagamento, nessun APK o deploy.


## Integrazione arXiv — 2 dicembre 2026
- Backend: adapter Atom arXiv keyless e endpoint autenticato `/api/v1/research/arxiv`; massimo 5 risultati e 64 KiB, User-Agent identificativo, HTTPS, redirect disabilitati, parser XML che rifiuta DOCTYPE/ENTITY.
- Limite condiviso globale 1 richiesta ogni 3 secondi (non distribuito tra macchine) e 5/minuto per dispositivo; non scarica PDF.
- Android: client, pulsante arXiv e visualizzazione titolo, abstract, autori, data e link nel pannello Ricerca.
- Test mock per parsing Atom, User-Agent, assenza credenziali, XML non sicuro, 429 e route autenticata; test Android di validazione input.
- Commit adapter: 8ca2da213db675e1719f352577163db4e79d8653; endpoint: 5ffef1821df357dac22c7ba8d3072306987e5581; test adapter: 43f6cecffb2e0d26911b27c9186bb1e033285b44; test route: bed908d56d866485bc9623b1715ac5a232c5dcdd; client Android: ef826c4231c3bef54987ed3aac509613364d2742; UI: 6dbe0d25bc5aaa8b327fac77106008e06331aff2; test Android: 39d71344c93ed8e008fe7ab2c54ffd438d118451.
- CI Android/backend ancora in corso; nessun APK, nessuna chiamata live, nessuna quota consumata.


### CI arXiv e correzione fixture SSE — 2 dicembre 2026
- Backend: tutti i workflow verificati per adapter, endpoint e test arXiv sono riusciti (run 46853044599, 46853066281, 46853082022, 46853096540 e 46853185945).
- Corretto un test Android preesistente: la connessione fittizia del test di cancellazione SSE non dichiarava `Content-Type: text/event-stream`, quindi il client la rifiutava prima di raggiungere la lettura bloccata. La fixture ora dichiara il tipo SSE corretto.
- La CI backend del commit fixture `122159ab` è riuscita; CI Android per lo stesso commit è ancora in esecuzione (run 46853185765). I precedenti workflow Android hanno rilevato quel difetto di fixture, non errori di compilazione delle nuove schermate.
- Nessun APK creato, nessun servizio esterno contattato dal vivo, nessuna quota consumata.


### CI Android completata per la ricerca arXiv — 2 dicembre 2026
- Workflow Android fast checks completato con successo sul commit `122159ab590ec034fa4c606bc794ee327ed72a1d`, run `46853185765`.
- Il workflow include `Run Android unit tests` concluso con successo dopo la correzione della fixture SSE. Le integrazioni Android Crossref/Wikipedia/arXiv sono quindi compilate e la suite JVM è superata nel commit verificato.
- Workflow backend sullo stesso commit completato con successo (run `46853185945`). I test specifici arXiv backend sono passati anche nei run `46853082022` e `46853096540`.
- Restano da fare deployment HTTPS/database, pairing con un dispositivo, almeno un provider LLM gratuito effettivamente autorizzato e test end-to-end su telefono. Nessun APK creato.


## Audit infrastruttura gratuita Cloudflare — 2 dicembre 2026
- Escluso Render Postgres Free come archivio permanente: scade dopo 30 giorni; il Web Service Free va in sleep dopo 15 minuti e il filesystem è effimero. Inoltre il traffico outbound oltre la quota inclusa può essere fatturato. Non è compatibile con il requisito di gratuità senza addebiti automatici.
- Individuata una possibile architettura più coerente: Cloudflare Workers Free + Python Workers/FastAPI ASGI + D1. La documentazione Cloudflare supporta FastAPI su Python Workers e l'accesso ai binding tramite FFI Python/JavaScript.
- Limiti ufficiali Workers Free: 100.000 richieste/giorno, 10 ms CPU per invocazione e 128 MB RAM. D1 Free: 5 milioni righe lette/giorno, 100.000 righe scritte/giorno, 500 MB per database e 5 GB complessivi; al superamento delle quote Free le query vengono rifiutate, senza addebito automatico. Cloudflare dichiara che il piano Workers Free non richiede carta.
- Workers AI: pool condiviso di 10.000 Neurons/giorno; GLM-4.7-Flash resta tra i modelli accessibili su Free. I diversi modelli non sono provider indipendenti e condividono la stessa quota: al suo esaurimento si deve fermare la generazione, non aggirare il limite cambiando modello.
- Pairing: WAF Free consente una sola regola, conteggio per IP, percorso come campo di match, finestra di 10 secondi e blocco di 10 secondi. La regola WAF richiede però un dominio/zone controllato; il sottodominio workers.dev è gestito da Cloudflare e non dà controllo della propria zona WAF. Il Rate Limiting binding Worker è approssimativo e separato per località Cloudflare, quindi non basta da solo come protezione globale rigorosa.
- Percorso da prototipare: rate limiter IP globale e persistente su D1, eseguito nel Worker prima di inoltrare la richiesta all'app FastAPI; fail-closed in caso di errore/limite D1. Solo test locali/CI e verifica del comportamento 429/429 equivalente, nessun deploy.
- Blocco tecnico da risolvere: il database attuale è sincrono SQLite/PostgreSQL; D1 è un binding asincrono JavaScript e non espone una connessione sqlite3 standard. Serve un adattatore D1 dedicato e test di concorrenza/idempotenza, non è una sostituzione di URL. Va inoltre verificata la compatibilità delle dipendenze Python (in particolare cryptography/httpx) e dello streaming SSE entro i limiti Workers.
- Stato: candidatura tecnica, non infrastruttura attivata. Nessun account, token o servizio creato; nessun deploy, nessuna chiamata a provider, nessun APK.

## Aggiornamento stato ricerca — 2 dicembre 2026
- La Fase 4 non è più “non integrata”: OpenAlex, Crossref, Wikipedia italiana e arXiv sono collegate al backend e al pannello Ricerca Android; ricerca Tavily e lettura Jina sono presenti ma disabilitate finché non vengono approvate e configurate. I risultati restano separati dalla chat e non vengono iniettati automaticamente nel prompt.
- Le integrazioni di ricerca sono codice verificato da CI, non servizi già operativi sul telefono: richiedono backend HTTPS, database e pairing.


## Prototipo Cloudflare edge per il pairing — 2 dicembre 2026
- Aggiunto `services/cloudflare-edge`: Worker indipendente con Service Binding verso il futuro backend `superia-api`, migrazione D1 e configurazione Wrangler senza credenziali.
- Protegge esclusivamente `POST /api/v1/device/pair`: massimo 5 tentativi per IP ogni 10 secondi; finestra fissa.
- Il contatore usa un singolo UPSERT D1 con `RETURNING`; il client IP è letto da `CF-Connecting-IP` e trasformato in HMAC-SHA-256 con segreto server-side. L'IP grezzo non viene persistito.
- Superata la soglia: HTTP 429 + `Retry-After`. D1/secret/header mancanti o errore DB: HTTP 503 e pairing non inoltrato (fail-closed). Le altre route vengono inoltrate senza consumare il contatore.
- Pulizia pianificata delle righe inattive da 24 ore.
- Verifiche locali: 11 test Node superati; query UPSERT/RETURNING verificata anche con SQLite locale. I test di concorrenza usano un mock e non equivalgono a una prova su D1 reale.
- Workflow GitHub Actions dedicato aggiunto; stato remoto non ancora verificato. Il CI non va dichiarato superato finché non si acquisisce il run.
- Non è stato creato database D1, non è stato impostato alcun segreto, il binding backend è un riferimento futuro e non è stato eseguito alcun deploy. Il gate pairing del backend esistente resta disabilitato.


## Revisione hosting: Neon + Hyperdrive — 2 dicembre 2026
- Nuova evidenza ufficiale: Cloudflare Hyperdrive supporta Python Workers e documenta psycopg come driver PostgreSQL testato. Questo può mantenere il backend SuperIA su PostgreSQL, evitando la migrazione sincrona/asincrona completa a D1.
- Neon Free: 100 CU-hours/mese, 1 GB storage/progetto, 5 GB egress, scale-to-zero dopo 5 minuti; al limite compute/egress il compute viene sospeso e al limite storage le scritture vengono rifiutate. Piano Free dichiarato senza carta; non abilitare upgrade o billing.
- Hyperdrive Free: 100.000 query/giorno e circa 20 connessioni origin per configurazione. Python Workers/Hyperdrive Python sono Beta.
- Blocco da misurare: Workers Free ha 10 ms CPU per richiesta; FastAPI/Pydantic/crypto potrebbero superare il limite. Se l'overrun diventa costante, si scarta la soluzione senza passare a Workers Paid.
- Le operazioni DB sincrone su Python Workers devono essere serializzate secondo la documentazione Cloudflare. Da implementare un adattamento per-request dei parametri Hyperdrive e test di concorrenza.
- Architettura aggiornata: Neon+Hyperdrive candidato per DB principale; D1 resta dedicato al rate limit edge pairing. Nessun account, DB, Hyperdrive, secret o deployment creato.
- CI edge guard: run 46857540170 concluso SUCCESS sul commit c600b4e33de9eb0582493f4111a2833bcac3712c; job pairing-edge-tests e step Run isolated edge guard tests entrambi SUCCESS. I test Node locali (11) e la verifica SQL SQLite locale sono superati; non è ancora una prova D1 reale.


## Python Workers: runtime e backend FastAPI — 2 dicembre 2026
- Cloudflare Python runtime compatibility probe run 46859101996 SUCCESS: FastAPI, httpx, psycopg 3.3.5 e PyCryptodome AES-GCM caricati nel runtime locale; nessun DB o servizio esterno chiamato.
- Rimosso cryptography, che causava crash Pyodide; sostituito con PyCryptodome AES-GCM. Formato dati compatibile con il precedente AES-GCM: 12-byte nonce + ciphertext + 16-byte tag. Test round-trip, troncamento e manomissione tag aggiunti.
- psycopg senza componente binary non caricava libpq; il runtime probe ora usa psycopg[binary], verificato nel runtime locale.
- Aggiunto services/api/worker.py come entrypoint root del Worker: importa l'app FastAPI esistente. Aggiunto ContextVar per i parametri Hyperdrive per-request e connessione psycopg tramite binding (senza URL o password globali).
- Le richieste Worker vengono serializzate con asyncio.Lock per rispettare la cautela Cloudflare sulle operazioni psycopg sincrone. La serializzazione comprende lo stream SSE e impedisce richieste parallele durante la generazione; limite accettato provvisoriamente per l'uso personale.
- Senza binding Hyperdrive le route /api/v1/* rispondono 503 fail-closed; /health e OpenAPI restano disponibili.
- Cloudflare SuperIA API runtime tests run 46860322968 SUCCESS: FastAPI reale avviato localmente, 17 route caricate (incluse chat SSE e ricerca OpenAlex), 503 senza DB verificato.
- Backend tests run 46860322758 SUCCESS: suite backend e PostgreSQL effimero superati, inclusi test di iniezione Hyperdrive.
- Dipendenze centralizzate in services/api/pyproject.toml; workflow backend migrato a uv. Rimossi requirements.txt/requirements-dev.txt legacy; rimosso render.yaml obsoleto; guida Vercel archiviata.
- Nessun account/database/Hyperdrive/secret Cloudflare o Neon creato; nessun deploy, nessuna chiamata provider reale, nessun APK.
- Gate ancora aperti: misura del budget CPU Free reale (10 ms), connessione Hyperdrive/Neon vera, quote e scale-to-zero Neon, concorrenza SSE con DB vero, rate limit D1 reale e test sul dispositivo Android.


## Verifica end-to-end locale Python Worker + PostgreSQL — 2 dicembre 2026
- Il workflow Cloudflare SuperIA API runtime tests run 46861592128 è concluso SUCCESS sul commit 9410403c39134342f5163a056f95a5169746a9af.
- Il workflow avvia il Worker Python con l'app FastAPI esistente, carica 17 route (chat SSE e ricerca incluse) e interroga /health e /openapi.json.
- Hyperdrive binding in modalità locale collegato al PostgreSQL effimero del job tramite CLOUDFLARE_HYPERDRIVE_LOCAL_CONNECTION_STRING_HYPERDRIVE; la route admin /api/v1/readiness verifica database, tabelle auth, idempotenza e store condivisi. La risposta HTTP resta 503 perché non è configurato alcun provider AI, condizione prevista e verificata.
- Il workflow Backend tests run 46861592107 è concluso SUCCESS sullo stesso commit.
- Questi risultati verificano il runtime locale Wrangler/Pyodide e il percorso DB simulato localmente; non sono una prova su Cloudflare remoto, Neon o Hyperdrive reale.
- Nessun account o servizio attivato, nessun DB persistente creato, nessun provider contattato, nessun APK generato.


## Workers AI binding gratuito senza API key — 2 dicembre 2026
- Integrato il binding nativo Cloudflare Workers AI nell'entrypoint Python; Wrangler di produzione dichiara AI binding e SUPERIA_FREE_ONLY=true. Nessun API key/account token Cloudflare viene inserito nell'app o nel repository.
- Router attiva il binding soltanto quando il binding runtime è presente e free-only è true; modello fissato e allowlistato: @cf/zai-org/glm-4.7-flash.
- Implementata risposta dal binding, esposizione del modello nella lista modelli e stato provider. Errore quota 3036 disabilita il provider fino a verifica manuale; 3040 applica cooldown; errore 5035/piano a pagamento disabilita senza upgrade.
- Test mock risposta e hard-stop quota superati: Backend tests run 46862402088 SUCCESS sul commit 0ea08fe8ae5088ca715fc89d67233e7152e94abc.
- Il runtime Worker con nuovo entrypoint è stato verificato in CI run 46862320016 SUCCESS; il binding AI è configurato ma non è stata inviata alcuna inferenza reale.
- Streaming nativo integrato: il binding usa stream=true; il reader JS ReadableStream viene consumato da Python tramite Pyodide, i byte passano dal parser SSE con limite riga 64 KiB e i delta vengono inoltrati progressivamente. Richiesti [DONE] e almeno un delta non vuoto.
- Test mock streaming SSE superati: Backend tests run 46862830768 SUCCESS sul commit 2351157c019e19ca81749c08eaa7469fcef6eabd.
- Runtime Python Worker dopo la modifica superato: run 46862816252 SUCCESS sul commit fd8e5a5e4269363afe02eec370f46b4a8a6dc441. Il runtime test carica l'app completa ma non invoca il modello AI; la compatibilità live del flusso AI resta da verificare con autorizzazione esplicita e quota disponibile.
- Nessun account, servizio, database o segreto creato/attivato; nessuna quota consumata; nessun deploy o APK.


## Streaming Workers AI — 2 dicembre 2026
- Implementato consumo del ReadableStream nativo del binding AI tramite reader.read() Python/Pyodide; i chunk sono convertiti in byte e passati al parser SSE già limitato a 64 KiB per riga.
- SuperIA inoltra i delta progressivi e richiede terminatore [DONE] e testo non vuoto; flussi incompleti o errori provider restano retryable e non vengono salvati come completati.
- Test simulati del parser/reader superati nel backend run 46862830768; runtime Python Worker completo superato run 46862816252. Nessuna inferenza live inviata, nessuna quota consumata.
- Rimane da verificare il flusso contro il binding AI reale, solo dopo autorizzazione, e la compatibilità/tempo CPU su Cloudflare Free remoto.


## Verifica stream JS reale nel runtime Python Worker — 2 dicembre 2026
- Cloudflare SuperIA API runtime tests run 46864439341 SUCCESS sul commit f68186c19bc8a374f2d32a447c093463f8030133.
- Il test usa un JavaScript ReadableStream creato senza eval/dynamic code generation, lo legge dal Python Worker tramite Pyodide, lo inoltra attraverso una route FastAPI StreamingResponse e verifica due delta SSE e il terminatore done.
- Il test verifica anche che il ContextVar del binding AI sia disponibile durante l'iterazione differita del body ASGI, dopo la creazione della Response.
- Backend tests run 46864439344 SUCCESS sullo stesso commit.
- Corretto il ciclo di vita delle variabili d'ambiente Worker: i valori immutabili di deployment vengono mantenuti nell'isolate, perché il corpo SSE può essere eseguito dopo la creazione della Response. Non sono valori specifici dell'utente o della singola richiesta.
- Questa è una prova locale Pyodide/ASGI con binding AI simulato; nessuna inferenza Workers AI reale, nessuna quota consumata e nessun test su Cloudflare remoto.


## Hosting PostgreSQL gratuito — Neon Free idoneo, non attivato — 2 dicembre 2026
- Audit ufficiale: piano Free permanente, $0 e senza carta; 100 CU-hours/progetto/mese, 1 GB storage, 5 GB egress, 10 branch, max 2 CU, scale-to-zero dopo 5 minuti.
- Hard-stop documentato: compute sospeso al raggiungimento di CU-hours o egress fino al mese successivo; storage oltre il limite blocca nuove scritture. Nessun passaggio automatico al piano a pagamento.
- Neon è compatibile con il percorso PostgreSQL/Hyperdrive già implementato. Regione UE da scegliere prima della creazione del progetto.
- Escluso Neon AI Gateway perché richiede carta e crediti prepagati.
- Nessun account/progetto/secret/DB creato o attivato. Prossimo gate hosting: dry-run bundle Workers, verifica limite CPU Free 10 ms, poi solo con autorizzazione esplicita collegare Neon e Hyperdrive reali.


## Refactor src e dimensione Worker entro limite — 2 dicembre 2026
- Spostati tutti i moduli backend in services/api/src/app e l'entrypoint in services/api/src/worker.py; i probe runtime in src/ai_stream_probe.py. Rimossi i vecchi duplicati root e l'entrypoint/test Vercel ormai superati.
- Backend tests run 46866943272 SUCCESS sul commit 45f9f4dc5be568d97c751adf66c36f69ef0b5423.
- Cloudflare SuperIA API runtime tests run 46866943308 SUCCESS sullo stesso commit: 17 route FastAPI caricate, Hyperdrive locale/PostgreSQL effimero inizializzato, bridge JS ReadableStream → Pyodide → FastAPI SSE verificato.
- Dry-run Wrangler senza deploy: Total Upload 29.515,64 KiB (28,82 MiB non compresso), gzip 7,21 MiB; sotto il limite di 64 MiB.
- La precedente dimensione di 65 MiB era causata da .venv/.venv-workers e file di test inclusi con entrypoint root. Il layout src risolve il problema.
- Nessun deploy, nessun account/secret/DB reale creato, nessuna inferenza AI live o quota consumata.
- Gate ancora aperto: limite 10 ms CPU del piano Workers Free da verificare su Cloudflare remoto; non passare a un piano Paid se non basta.


## Hyperdrive Free quota audit — 2 dicembre 2026
- Hyperdrive disponibile sul piano Workers Free: 100.000 query DB/giorno, reset UTC 00:00; superata la quota, le query successive falliscono (hard-stop). Egress gratuito.
- Neon Free + Hyperdrive Free sono compatibili come percorso PostgreSQL gratuito; query cache-hit contano comunque nella quota.
- Nessun binding Hyperdrive reale o progetto Neon attivato. Fonti ufficiali Cloudflare pricing/limits verificate.


## Conferma build Worker dopo regole ignore — 2 dicembre 2026
- Aggiunto `services/api/.wranglerignore` per escludere l'ambiente virtuale host e i test dal pacchetto, mantenendo i moduli Pyodide necessari al runtime.
- Cloudflare SuperIA API runtime tests run 46867357927 SUCCESS sul commit a14b134391d6114893a74fa206157a0e609378bc.
- Il test ha caricato 17 route FastAPI, inizializzato gli store PostgreSQL effimeri tramite Hyperdrive locale e verificato lo stream JavaScript ReadableStream → Python/Pyodide → FastAPI SSE.
- Dry-run Wrangler: Total Upload 29.515,64 KiB (28,82 MiB non compresso), gzip 7,21 MiB; sotto il limite Free di 64 MiB.
- Backend tests run 46867358030 SUCCESS sullo stesso commit.
- Il precedente superamento dei 64 MiB era relativo a una build precedente al riordino src; non è un limite attuale del pacchetto.
- Nessun deploy, nessun account/secret/DB reale creato, nessuna inferenza AI live o quota consumata. Il limite CPU remoto Workers Free (10 ms) resta da verificare.


## Limite test locale AI binding — 2 dicembre 2026
- Il binding AI in Wrangler viene esposto come risorsa remote anche in locale; Wrangler richiede CLOUDFLARE_API_TOKEN per avviare il proxy remoto.
- Nessun token è stato creato o fornito e non è stata effettuata alcuna chiamata/inferenza remota. Il binding AI è presente soltanto nella configurazione di produzione; il probe CI resta offline e usa un binding mock per verificare il flusso SSE.
- L'integrazione Python/AI binding è coperta da test mock e la compatibilità del runtime locale/streaming è verificata; il binding Cloudflare reale, la quota e il CPU time remoto restano da verificare dopo autorizzazione esplicita e disponibilità di un account Free.


## Riconferma CI dopo isolamento del binding AI remoto — 2 dicembre 2026
- Backend tests run 46867723019 SUCCESS e Cloudflare SuperIA API runtime tests run 46867722772 SUCCESS sul commit e9b74185585d4566514a050df7d6da90bc03c3d7.
- Test runtime: 17 route FastAPI, PostgreSQL/Hyperdrive locale, SSE bridge JS ReadableStream → Pyodide → FastAPI e dry-run bundle 28,82 MiB.
- Il probe locale non include il binding AI reale: Wrangler lo classifica come remote e richiede CLOUDFLARE_API_TOKEN per aprire il proxy. Per mantenere il test offline e non usare token, è stato escluso dal probe; resta presente solo nella configurazione di produzione.
- Nessun token, account, deploy, inferenza remota o quota consumata.


## Protezione pairing edge e runtime Worker — 2 dicembre 2026
- Rafforzato il segreto HMAC per l'hash IP: ora deve essere presente e contenere almeno 32 byte; in caso contrario il pairing risponde 503 fail-closed.
- Aggiunti test per segreto mancante e segreto debole. Cloudflare edge guard tests run 46867985289 SUCCESS sul commit 41aa7608c37a9b32b4c56e02b6f922777ce066cc.
- Backend tests run 46867985235 SUCCESS sullo stesso commit.
- Corretto il test runtime readiness: un binding Workers AI locale presente ma non ancora sondato è uno stato valido (`configured_not_probed`), non equivale a provider live verificato.
- Cloudflare SuperIA API runtime tests run 46867903534 SUCCESS sul commit 58eb8210fa423146ba02a7e0fad687befebde50a: 17 route FastAPI, PostgreSQL locale via Hyperdrive, streaming ReadableStream/Pyodide/FastAPI SSE e dry-run bundle 28,82 MiB.
- Nessun deploy Cloudflare, database D1/Neon reale, segreto, account o inferenza AI live attivati. Restano da autorizzare e verificare su account reale: pairing edge HTTP 429/D1 fail-closed, CPU 10 ms del piano Workers Free, quota AI live e dispositivo Android.


## Pairing edge guard e D1 Free — 2 dicembre 2026
- Worker edge dedicato protegge POST /api/v1/device/pair: 5 tentativi per IP ogni 10 secondi, finestra atomica condivisa D1; IP memorizzato solo come HMAC-SHA-256, mai in chiaro.
- D1 mancante, secret mancante/corto, IP header mancante, errori o quota D1 esaurita bloccano il pairing con 503 (fail-closed); soglia superata produce 429 e Retry-After.
- Test CI edge guard run 46867985289 SUCCESS: concorrenza, quota, 429, reset finestra, privacy IP, fail-closed, pass-through route.
- D1 Free: 5M righe lette/giorno, 100k scritte/giorno, 5GB storage totale e 500MB per database; al superamento delle quote daily, query rifiutate fino a mezzanotte UTC. Nessun costo automatico.
- Worker edge non ancora distribuito: D1 database ID, secret HMAC, Service Binding API e URL backend reale da configurare e verificare su Cloudflare.
- La configurazione backend e probe imposta limits.cpu_ms=10; il runtime locale passa con questo cap, ma non equivale a una misura CPU su Cloudflare remoto.


## Contexto Hyperdrive durante streaming SSE — 2 dicembre 2026
- Esteso il probe Python Worker con una route FastAPI StreamingResponse che legge il ContextVar Hyperdrive soltanto quando il body viene effettivamente consumato, dopo il ritorno di `asgi.fetch` e il reset del contesto nel Worker entrypoint.
- Verificato che host, porta, utente e database restano disponibili nel contesto differito; la route risponde con evento SSE di conferma. Nessuna credenziale reale usata: valori fittizi di test.
- Cloudflare SuperIA API runtime tests run 46868282137 SUCCESS sul commit 8d80efb69697336699ee70edefbe9480aebb1fcf.
- Backend tests run 46868281896 SUCCESS sullo stesso commit.
- Dry-run Worker: 29.516,41 KiB (28,82 MiB) non compresso, sotto il limite 64 MiB.
- Nessun deploy o collegamento a Hyperdrive/Neon reale. Il test dimostra il ciclo di vita del contesto nel runtime locale, non la connettività al database remoto.


## Backend non esposto direttamente — 2 dicembre 2026
- Impostato workers_dev=false sul Worker superia-api: il backend non deve avere un endpoint pubblico diretto che aggiri il pairing edge guard.
- Il Worker edge superia-pairing-edge resta pubblico su workers.dev e inoltra al backend esclusivamente tramite Service Binding API.
- CI verifica staticamente: backend privato, edge pubblico, Service Binding coerente, Workers AI binding configurato, SUPERIA_FREE_ONLY=true e limits.cpu_ms=10.
- Nessun deploy effettuato; il Service Binding e D1 restano placeholder fino all'attivazione autorizzata.


## Verifica configurazione privata e cap CPU Free — 2 dicembre 2026
- Cloudflare API runtime run 46868646664 SUCCESS e backend tests run 46868646551 SUCCESS sul commit fdfb12737c058e5c64599162136a868c15b622e7.
- CI verifica 17 route FastAPI, PostgreSQL/Hyperdrive locale, SSE bridge JS ReadableStream/Pyodide/FastAPI, configurazione privata del backend, edge pubblico, Workers AI binding dichiarato, SUPERIA_FREE_ONLY=true, limits.cpu_ms=10 e bundle dry-run 28,82 MiB.
- API backend ha workers_dev=false: non può essere raggiunta direttamente da Internet; il solo Worker pubblico è l'edge guard, che inoltra tramite Service Binding.
- Il runtime locale passa con il cap CPU configurato a 10 ms; ciò non misura il CPU time reale su Cloudflare remoto e non sostituisce la prova remota.
- Edge guard test run 46867985289 SUCCESS; D1 Free hard-stop verificato documentalmente. D1, Service Binding, Neon e AI binding reali non sono ancora attivati.
- Nessun deploy, nessun account/secret/DB reale creato, nessuna inferenza live, nessuna quota consumata e nessun APK generato.


## Pairing backend mantenuto disabilitato — 2 dicembre 2026
- In wrangler.jsonc è impostato esplicitamente SUPERIA_PAIRING_EDGE_RATE_LIMIT_CONFIRMED=false.
- Il pairing backend resta in 503 fail-closed finché D1 edge guard non sarà distribuito e verificato da Cloudflare con 429, fail-closed su errore/quota, Service Binding e IP header affidabile.
- La CI verifica che il flag resti false; non attivarlo prima del test remoto.


## Microfase 37 — checklist provisioning stack gratuito — 2 dicembre 2026
- Creato `docs/FREE_STACK_PROVISIONING_CHECKLIST.md` con sequenza operativa controllata per Cloudflare Workers Free/Python Workers/Workers AI, Neon Free, Hyperdrive Free e D1 Free.
- La checklist distingue test CI/locali da prove remote e stabilisce gate espliciti: nessun deployment senza ID/secret reali; pairing sempre disabilitato fino a test edge remoto; nessuna chat dichiarata online prima di inferenza reale; nessun APK prima dei test end-to-end.
- Ordine di attivazione: verifica account Cloudflare senza carta → Neon Free in regione UE → Hyperdrive → D1/migrazione → Worker API privato e AI binding → edge guard pubblico → prove 429/fail-closed → inferenza reale → test Android.
- Vincolo economico ribadito: interrompere se un servizio richiede carta, trial, upgrade, ricarica o billing; nessun fallback a pagamento.
- Stato: documentazione di provisioning pronta; account, database, secret, binding remoti e deployment non creati/attivati. La prossima dipendenza è l'accesso esplicito agli account/servizi reali e la verifica senza metodo di pagamento.


## Microfase 38 — preflight Cloudflare free-only — 2 dicembre 2026
- Creato `scripts/check_cloudflare_free_config.py`: controllo statico fail-closed della configurazione API/edge, private API, Workers AI binding, cap CPU 10 ms, free-only, pairing non confermato, Service Binding, placeholder Hyperdrive/D1 e URL database sentinella. Non legge segreti, non chiama servizi remoti e non esegue deploy.
- Integrato il controllo nel workflow `cloudflare-api-runtime-tests.yml` e aggiunti i percorsi dello script/configurazione edge ai trigger CI.
- La configurazione resta volutamente bloccata al deploy: gli ID Hyperdrive e D1 sono ancora placeholder. Nessun account o risorsa reale attivata.
- Audit ufficiale Cloudflare aggiornato: Workers Free prevede 100.000 richieste/giorno e 10 ms CPU per richiesta; Workers AI include 10.000 Neurons/giorno gratuite. Oltre la quota AI, sul piano Free le richieste falliscono; l'uso oltre soglia richiede Workers Paid, quindi SuperIA deve fermarsi o passare soltanto a un altro provider gratuito approvato. `@cf/zai-org/glm-4.7-flash` risulta elencato tra i modelli accessibili sul piano Free, ma l'abilitazione dell'account e l'inferenza reale restano da verificare.
- Fonte ufficiale: https://developers.cloudflare.com/workers/platform/limits/ ; https://developers.cloudflare.com/workers-ai/platform/pricing/ ; https://developers.cloudflare.com/changelog/product/workers-ai/ . Rapporto: [MICROFASE_38_PREFLIGHT_AND_FREE_QUOTA.md](MICROFASE_38_PREFLIGHT_AND_FREE_QUOTA.md).
- Stato: controllo aggiunto; run CI del nuovo commit da verificare. Nessun deploy, nessuna inferenza live, nessun APK. Obiettivo invariato: prima risposta reale dell'AI nella chat online.


## Microfase 39 — runbook prima risposta AI reale — 2 dicembre 2026
- Verificati i workflow della microfase 38: Backend tests e Cloudflare API runtime tests completati con successo sul commit `204d7ee`; i run successivi dei backend tests sui commit `d80450d` e `6138f68` sono anch'essi SUCCESS.
- Creato `docs/LIVE_CHAT_FIRST_RESPONSE_RUNBOOK.md` con la sequenza operativa account gratuiti → Neon/Hyperdrive/D1 → deploy privato API + edge pubblico → readiness → singola probe Workers AI → test pairing edge → pairing Android → prima risposta SSE reale → seconda domanda nella stessa chat.
- Il runbook chiarisce che la probe consuma una piccola quota reale, che il binding Workers AI è nativo (`env.AI`) e che non va inventata una API key per esso.
- Criterio APK invariato: probe reale superata, readiness ready, pairing edge verificato, risposta Android con delta/done e seconda domanda riuscita; nessun pagamento.
- Stato: documentazione pronta; account/risorse/deploy/probe reale non eseguiti. Nessun APK.
- Rapporto: [LIVE_CHAT_FIRST_RESPONSE_RUNBOOK.md](LIVE_CHAT_FIRST_RESPONSE_RUNBOOK.md).


## Microfase 40 — probe live protetta per la prima risposta AI — 2 dicembre 2026
- Aggiunto `scripts/probe_live_free_chat.py`: verifica HTTPS/health, readiness DB e store, configurazione provider e, solo con flag esplicito `--run-inference`, invia una singola probe breve al provider gratuito.
- Token admin e URL sono letti esclusivamente da variabili d'ambiente; mai stampati o salvati nel repository. Redirect rifiutati, risposta limitata a 256 KiB, nessun retry e nessun fallback a pagamento.
- La probe richiede infrastruttura operativa e provider `configured_not_probed`; dopo l'inferenza verifica `status=ready` e `fresh_probe_passed`.
- Documentazione: [MICROFASE_40_LIVE_PROBE.md](MICROFASE_40_LIVE_PROBE.md).
- Stato: codice e procedura preparati; non eseguiti su servizi remoti, nessuna quota consumata, nessun pairing/deploy e nessun APK. Il test Android con risposta SSE e seconda domanda resta obbligatorio.


## Microfase 41 — nuova regola: nessun account esterno — 2 dicembre 2026
- L'utente ha stabilito che SuperIA deve poter essere aperta e usata senza creare account presso provider/hosting/database, senza installare altre app, senza inserire API key e senza pagare.
- Verifica iniziale: UsingOpen offre chat guest con 10 prompt/giorno ma non documenta un'API pubblica; ROK offre chat guest ma l'API richiede una chiave rilasciata manualmente e le funzioni avanzate richiedono account; Carpathian offre chat guest senza quota messaggi dichiarata ma la sua API è a pagamento per token e richiede chiave; Duck.ai offre chat consumer gratuita senza account ma non è stata trovata un'API pubblica ufficiale.
- Decisione: sospendere il provisioning Cloudflare/Neon/D1/Hyperdrive, perché richiede account esterni. Escludere API a pagamento, chiavi da inserire, scraping e bridge non ufficiali dei siti consumer.
- Prossimo passo: verificare la fattibilità di schermate guest/WebView dentro SuperIA. Questo percorso non va confuso con un'integrazione API nativa: cookie, CSP/X-Frame-Options, login, limiti e termini del provider possono impedirlo.
- Nessun account creato, nessuna chiave richiesta, nessun deploy, nessuna inferenza live e nessun APK.
- Rapporto: [MICROFASE_41_NO_EXTERNAL_ACCOUNTS.md](MICROFASE_41_NO_EXTERNAL_ACCOUNTS.md).


## Microfase 42 — catalogo provider e collegamenti autorizzati — 2 dicembre 2026
- Nuova regola: account SuperIA unico; provider anonimi prima scelta; quando un provider richiede un account, collegamento una tantum solo tramite OAuth/delega ufficiale oppure, se inevitabile e scelto esplicitamente dall'utente, credenziale API key fornita una volta e conservata cifrata lato server.
- Chiarito che OAuth per il pannello web non equivale a OAuth per API inference. Non estrarre chiavi dai browser, non riutilizzare cookie consumer, non fare scraping o reverse engineering.
- Kilo AI Gateway riammesso come candidato anonimo: documenta accesso senza autenticazione ai modelli :free, limite 200 richieste/ora/IP.
- AI Horde candidato anonimo per testo/immagini con priorità e capacità variabili.
- OpenRouter, Google Gemini API, Groq, Cloudflare Workers AI, Cohere e SambaNova riammessi alla valutazione in quanto esistono quote gratuite documentate, ma le API richiedono credenziali tecniche; non è stato dimostrato un OAuth delegato adatto per ciascuno.
- Pollinations resta sperimentale; Duck.ai/UsingOpen non integrabili come API native finché non esiste API pubblica ufficiale. Cerebras escluso per trial con carta; Hugging Face escluso dalla quota Free ricorrente attuale; GitHub Models ritirato; Alibaba starter quota non dimostrata ricorrente.
- Creato `docs/MICROFASE_42_PROVIDER_CATALOG_AND_ACCOUNT_LINKING.md` con catalogo, criteri di ammissione, architettura OAuth/PKCE, vault cifrato, isolamento multi-tenant, revoca e hard-stop gratuito.
- Nessun OAuth implementato, nessun provider attivato, nessuna credenziale raccolta, nessun account/servizio creato, nessuna inferenza live, nessun APK.
- Stato: documentazione/policy completata; prossimo passo è audit delle modalità ufficiali di autenticazione e test anonimi Kilo/AI Horde. Il gate resta la prima risposta AI reale nella chat.
- Commit catalogo: `c8defc612fffac6c9350eb1e4e4ba8c45df5e67f`.


## Microfase 43 — audit autenticazione provider — 2 dicembre 2026
- Verificata documentazione ufficiale Kilo: endpoint anonimi consentiti per modelli `:free`, limite 200 richieste/ora/IP, catalogo modelli accessibile senza autenticazione. Prima scelta per test anonimo.
- Verificato flusso OAuth/PKCE ufficiale OpenRouter per generare una API key controllata dall'utente dopo consenso. Modelli `:free`: 20 RPM e 50 richieste/giorno; l'aumento richiede acquisto crediti, vietato. Candidato per collegamento una tantum solo con hard-stop sui modelli gratuiti.
- Corretto Pollinations: API correnti richiedono secret key; App Key + PKCE produce una chiave scoped per BYOP, ma l'utente può pagare il proprio utilizzo. Non è automaticamente gratuito e resta escluso dal pool finché non è provata quota $0 senza carta/ricarica.
- AI Horde: API asincrona per chat/testo/immagini senza account con chiave pubblica anonima; priorità bassa e worker volontari. I termini prevedono condivisione con LAION di prompt/metadati delle richieste text-to-image anonime: vietare contenuti sensibili.
- Groq quickstart richiede API key; OAuth delegato non verificato. Candidato secondario solo dopo verifica.
- Creato `docs/MICROFASE_43_AUTH_AUDIT_KILO_OPENROUTER_HORDE.md`.
- Nessuna inferenza live, nessun provider attivato, nessun account/chiave creati, nessun deploy o APK. Prossimo gate: testare Kilo anonimo con singola richiesta gratuita, poi test PKCE OpenRouter.
- Commit documento: `293378158a835820e68dff43eb43cbff15f2e697`.


## Microfase 44 — probe anonima Kilo e test di sicurezza — 2 dicembre 2026
- Aggiunto `scripts/probe_kilo_anonymous.py`: catalogo pubblico, selezione deterministica di un solo modello `:free` con prezzi input/output esplicitamente zero e una sola richiesta anonima senza Authorization.
- Hardening: rifiuta prezzi mancanti/ambigui e valori booleani, redirect, payload oltre i limiti e risposte vuote; nessun retry, fallback, credenziale o log del prompt.
- Aggiunti test offline `tests/test_probe_kilo_anonymous.py`: selezione modello, prezzi ambigui, header assente, singola POST e stop senza POST quando non c'è un modello gratuito dimostrabile.
- Il workflow manuale esegue prima i test offline e poi la singola probe live.
- Verificata la documentazione Kilo aggiornata: catalogo `GET /models` pubblico e prezzi inclusi; modelli `:free` disponibili anche anonimamente; limite 200 richieste/ora/IP. Kilo segnala che alcuni modelli gratuiti possono registrare prompt/output e usarli per migliorare i servizi: non inviare dati personali o riservati.
- Fonti ufficiali: https://kilo.ai/docs/gateway/models-and-providers ; https://kilo.ai/docs/gateway/authentication ; https://kilo.ai/docs/gateway/api-reference ; https://kilo.ai/docs/gateway/usage-and-billing .
- **Stato:** implementazione e test offline aggiunti; workflow non ancora dispatchato e inferenza live non confermata. Nessun provider attivo in produzione, nessun deploy e nessun APK.
- Commit script: `2d61d25fd556a139117b22cba001ec2930ba4bb0`; commit test: `11259d19dc86ee7e7b085ca3f22021cb0482b9f8`.


## Microfase 45 — adapter backend Kilo anonimo (prototipo isolato) — 2 dicembre 2026
- Creato `services/api/src/app/providers/kilo_anonymous.py`: client asincrono verso il solo endpoint HTTPS ufficiale Kilo.
- Ogni turno legge il catalogo pubblico e seleziona un solo modello `:free` con prezzi prompt/completion esplicitamente zero; esegue una sola richiesta chat senza Authorization, account o API key.
- Fail-closed: nessun modello gratuito dimostrabile, prezzi ambigui, errori HTTP o quota 429 comportano stop; nessun retry, secondo modello o fallback a pagamento.
- Aggiunti test offline mock in `services/api/tests/test_kilo_anonymous.py` per catalogo, prezzi, assenza credenziali, richieste e gestione errori.
- **Non attivato nel router di produzione** e non inserito in `PRODUCTION_PROVIDER_ORDER`: attendere probe live riuscita, audit privacy del modello selezionato e test streaming/quota prima dell'eventuale attivazione.
- Workflow Backend tests configurato per push su main; risultato CI del commit non ancora acquisito in questa sessione. Nessuna inferenza live, nessun deploy, nessun account/chiave e nessun APK.
- Rapporto: [MICROFASE_46_KILO_ANONYMOUS_SSE_STREAMING.md](MICROFASE_46_KILO_ANONYMOUS_SSE_STREAMING.md).
- Commit adapter: `32926e542f6cbf871858a05da344bd485276a686`; commit test: `6a984694edbd94fb48326d07ad1f8846e4c1fb7a`.


## Microfase 46 — streaming SSE Kilo e test di protocollo — 2 dicembre 2026
- Esteso il prototipo isolato `services/api/src/app/providers/kilo_anonymous.py` con `stream_chat()`: legge il catalogo gratuito, invia una sola richiesta SSE anonima e produce eventi `delta` progressivi seguiti da `done` solo dopo il terminatore `[DONE]` e almeno un token testuale.
- Riutilizza il parser SSE bounded già presente nel router per limitare la dimensione delle righe; nessun Authorization, retry, modello alternativo o fallback a pagamento.
- Aggiunti test mock per delta multipli, header assente, modalità streaming e stop su stream vuoto/incompleto. Corrette le fixture SSE con terminatori newline reali.
- **Limite:** test aggiunti ma non eseguiti in questa sessione; la CI Backend tests si avvia al push su main ma il relativo esito non è stato letto. La probe anonima live della microfase 44 resta da eseguire.
- Kilo resta escluso dal router di produzione: streaming implementato nel prototipo, ma non ancora collegato al router né verificato contro un'inferenza live.
- Nessun deploy, nessun account/chiave e nessun APK. Gate invariato: risposta AI reale in SuperIA, poi secondo turno nella stessa chat.
- Commit adapter streaming: `6592aab830406e9eee6d1cbff6b98bc937bd1fba`; commit test streaming: `de70d4cbdfdd7b8027710bf8716c7a9e429d2f5c` (fixture newline corretta in commit successivo).
- Rapporto: [MICROFASE_45_KILO_BACKEND_ADAPTER_PROTOTYPE.md](MICROFASE_45_KILO_BACKEND_ADAPTER_PROTOTYPE.md).


## Microfase 47 — hardening test streaming Kilo — 2 dicembre 2026
- Estesi i test mock di `KiloAnonymousClient.stream_chat()` per HTTP 401/402/403/429/500: un solo GET catalogo e una sola POST, senza Authorization e senza retry.
- Aggiunto test che verifica lo stop prima della POST quando il catalogo non espone entrambi i prezzi esplicitamente pari a zero.
- I test usano `httpx.MockTransport`, quindi non dimostrano disponibilità live né risposta del modello.
- Test aggiunti ma non eseguiti in questa sessione; CI non verificata. Probe live della microfase 44 ancora da eseguire.
- Kilo resta fuori dal router di produzione; nessun deploy, nessun provider attivo e nessun APK.
- Commit test: `44a3d00fbcbab05ff54c1cb37db82e15c5bda43a`.
- Rapporto: [MICROFASE_47_KILO_STREAM_FAIL_CLOSED_TESTS.md](MICROFASE_47_KILO_STREAM_FAIL_CLOSED_TESTS.md).


## Microfase 48 — parser SSE condiviso — 2 dicembre 2026
- Estratto il decoder SSE bounded in `services/api/src/app/providers/sse.py` per renderlo indipendente dagli adapter.
- `free_router.py` e `kilo_anonymous.py` usano ora il modulo comune; eliminato l'import di Kilo da un helper privato del router, prevenendo accoppiamento e rischio di import circolare durante la futura integrazione.
- Aggiornato il test router per importare il parser condiviso; restano validi i test esistenti su frammentazione SSE e limite 64 KiB.
- Nessuna modifica alla allowlist: Kilo resta escluso dalla produzione. Nessuna chiamata live, nessun account/chiave, deploy o APK.
- I test non sono stati eseguiti in questa sessione; CI da verificare.
- Rapporto: [MICROFASE_48_SHARED_SSE_DECODER.md](MICROFASE_48_SHARED_SSE_DECODER.md).



## Microfase 49 — CI e probe Kilo controllata — 2 dicembre 2026
- Verificata la run backend precedente: `46907301150`, job `test` e step `Run backend tests` conclusi `success`.
- Eseguita una probe anonima Kilo in GitHub Actions (`46913162929`): i 5 test offline sono passati, ma l'unica richiesta di inferenza ha ricevuto HTTP 429. Probe complessiva FAIL; nessuna risposta AI reale.
- Nessun retry, nessun secondo modello, nessun cambio IP/account e nessun fallback a pagamento.
- Rimosso il trigger push temporaneo subito dopo il 429; workflow ripristinato a `workflow_dispatch` soltanto, evitando altre richieste automatiche.
- Kilo resta escluso dalla produzione. Nessun deploy o APK.
- Rapporto: [MICROFASE_49_CI_AND_KILO_PROBE.md](MICROFASE_49_CI_AND_KILO_PROBE.md).

## Microfase 50 — probe chat anonima AI Horde — 2 dicembre 2026
- Audit ufficiale AI Horde API 2.6: endpoint chat asincrono, header `apikey` opzionale nello schema, catalogo modelli chat attivi e status polling.
- Creato script one-shot `scripts/probe_ai_horde_anonymous.py`: una sola inferenza sintetica senza chiave; massimo 1 kudos interno, fail-fast, polling limitato e cancellazione best-effort al timeout.
- Aggiunti 5 test offline e workflow GitHub Actions manuale con trigger push limitato allo script per una prima prova controllata.
- Probe live non eseguita: nessuna inferenza AI Horde inviata. AI Horde non è approvato né incluso nel router di produzione; Kilo resta escluso dopo HTTP 429.
- Privacy: i job sono eseguiti da worker volontari che possono potenzialmente vedere i prompt; nessun dato riservato nella probe.
- Rapporto: [MICROFASE_50_AI_HORDE_ANONYMOUS_PROBE.md](MICROFASE_50_AI_HORDE_ANONYMOUS_PROBE.md).


## Microfase 51 — vault cifrato per credenziali provider — 2 dicembre 2026
- Verificata la struttura backend esistente: autenticazione dispositivo con ID separati, database SQLite/PostgreSQL e dipendenza PyCryptodome già presente. Non esisteva ancora un archivio cifrato per credenziali provider per singolo dispositivo.
- Aggiunto `services/api/src/app/provider_credentials.py`: vault AES-256-GCM con chiave master `SUPERIA_PROVIDER_VAULT_KEY` (32 byte/64 caratteri esadecimali), AAD vincolata a device ID e provider, chiave OpenRouter cifrata nel database, isolamento per dispositivo, sostituzione e cancellazione per disconnessione.
- Il vault si blocca se la chiave master manca o è malformata; non memorizza la chiave OpenRouter in chiaro e non registra segreti nei log. Per ora accetta esclusivamente il provider `openrouter` e credenziali con prefisso `sk-or-v1-`.
- Aggiunti test in `services/api/tests/test_provider_credentials.py` per cifratura a riposo, round-trip, isolamento tra dispositivi, upsert, cancellazione, chiave master errata/mancante, autenticazione AAD e PostgreSQL opzionale.
- Creato `docs/MICROFASE_51_ENCRYPTED_PROVIDER_CREDENTIAL_VAULT.md`.
- Commit vault: `45b5319232a5c2cb438155d25b59e14705268fc6`; test: `0b3e668a5f21b59e30d12968f56dfc8b7c9649e5`; rapporto: `c7f49b42f5bda05afea70831700ae6ded0c4e1c1`.
- I test non sono ancora dichiarati superati: i controlli GitHub del commit documentale non riportavano status. Il vault non è ancora collegato agli endpoint OAuth né al router chat; nessuna chiave/account è stata creata, nessuna inferenza live, nessun deploy e nessun APK.
- Nota economica: OpenRouter PKCE collega un account e restituisce una chiave utente, ma non rende gratuita l'inferenza. SuperIA dovrà restare limitata ai modelli `:free` e interrompere il servizio alla fine della quota, senza acquisti o fallback a pagamento.


## Microfase 52 — collegamento OpenRouter PKCE backend — 2 dicembre 2026
- Verificata la guida ufficiale OpenRouter: il flusso PKCE richiede code_challenge S256 e verifier; il callback riceve un code monouso e lo scambio avviene con POST `/api/v1/auth/keys` senza Authorization header, passando code, code_verifier e code_challenge_method. La chiave risultante può spendere i crediti dell'utente; il collegamento non equivale a inferenza gratuita.
- Aggiunto `services/api/src/app/provider_oauth.py`: verifier generato casualmente, challenge S256, state CSRF hashato, verifier cifrato AES-GCM e associato al device ID, scadenza 10 minuti, consumo atomico one-time, exchange HTTPS senza redirect e salvataggio della chiave nel vault cifrato per dispositivo.
- Aggiunte route backend: POST `/api/v1/providers/openrouter/connect` autenticata; GET `/api/v1/providers/openrouter/callback` per code/state e redirect al deep link `superia://oauth/openrouter?status=connected`; GET status e DELETE connect autenticati.
- Il callback HTTPS deve essere configurato in `SUPERIA_OPENROUTER_CALLBACK_URL` e deve corrispondere esattamente all'URL registrato nel flusso. Il filtro Android per il deep link non è ancora stato aggiunto; la UI Android non avvia ancora il collegamento.
- Aggiunti test unitari PKCE e test API per start, callback, status, disconnect e autenticazione. File: `services/api/src/app/provider_oauth.py`, `services/api/tests/test_provider_oauth.py`, aggiornamenti a `services/api/src/app/main.py` e `services/api/tests/test_api.py`.
- Commit servizio: `b95bf3854e52ae95cea0abc926478dbe93463f4e`; test servizio: `093200ac99d3910a0d421d294cba15e00e248aa6`; route API: `500174194673b27b1effce9e994d9a85e6af0932`; correzione disconnect: `f1675727357b96fc4a404c81c589b867b53a77f1`; test route: `20a2d62ed5a1d5c65ad58f919af1ef35590306a0`; rapporto aggiornato nel commit dedicato.
- I controlli GitHub combined status dei commit verificati hanno restituito `statuses: []`; non dichiarare CI/test superati. Nessun account OpenRouter, chiave, credito o metodo di pagamento creato; nessuna richiesta live, deploy, chat reale o APK.
- Vincolo: OpenRouter free variants `:free` hanno limiti dichiarati 20 richieste/minuto e 50/giorno senza acquisti. L'aumento a 1.000/giorno richiede acquisto di crediti ed è vietato. L'integrazione con il router dovrà rifiutare ogni modello non terminante esattamente in `:free` e bloccare su quota esaurita.
- Fonti ufficiali: https://openrouter.ai/docs/guides/overview/auth/oauth ; https://openrouter.ai/collections/free-models/ .


## Microfase 53 — adapter OpenRouter per dispositivo (2 dicembre 2026)
- Aggiunto adapter server-side per credenziale OpenRouter legata al device autenticato; la chiave viene letta dal vault cifrato e non raggiunge Android.
- Il catalogo viene ricontrollato a ogni richiesta; ammessi soltanto ID concreti con suffisso `:free` e prezzi prompt/completion esplicitamente pari a zero. Alias dinamico e modelli a pagamento esclusi.
- Collegato l'adapter al flusso `/api/v1/chat/stream` quando il dispositivo ha una credenziale OpenRouter collegata.
- Hard-stop su 401/402/403/429 e rete; nessun retry e nessun fallback a pagamento.
- Test automatici aggiunti, ma non ancora eseguiti né verificati da CI. La ricerca di run sul commit di test non ha restituito workflow.
- Nessun OAuth reale, nessuna chiamata AI live, backend non pubblicato, Android deep-link/UI non ancora completati. Nessuna APK creata.
- Report: `docs/MICROFASE_53_OPENROUTER_DEVICE_CHAT_ADAPTER.md`.


## Microfase 54 — collegamento OpenRouter da Android (2 dicembre 2026)
- Android: aggiunte API HTTPS autenticate per avvio OAuth PKCE, lettura stato e disconnessione; apertura del solo URL ufficiale OpenRouter restituito dal backend.
- Aggiunto pannello nel menu SuperIA per collegare/aggiornare/scollegare il provider.
- Registrato il deep link `superia://oauth/openrouter`; MainActivity riceve il ritorno browser e verifica lo stato lato server.
- Aggiunti test Android per precondizioni HTTPS e credenziali dispositivo; corretto controllo JSON null-safe.
- Android CI run `46917746148`: job completato con successo, inclusi test unitari e compilazione Kotlin degli Android test.
- Corrette tre cause dei test backend: aggiunto `pytest-asyncio` e impostata una chiave vault deterministica isolata nel test PostgreSQL.
- Backend CI run `46917932099`: completata con successo dopo le correzioni.
- Runtime Worker CI run `46917923693`: completata con successo, inclusi test runtime, guardie free-only e dry-run del bundle senza deploy.
- Le run precedenti fallite erano anteriori alle correzioni; i successivi controlli sono verdi.
- Backend non pubblicato, callback HTTPS reale non configurata, nessun OAuth/inferenza reale. Nessuna APK creata.
- Report: `docs/MICROFASE_54_ANDROID_OPENROUTER_OAUTH_LINK.md`.


## Microfase 55 — inizializzazione stato OpenRouter (2 dicembre 2026)
- Risolto il caso in cui il pannello chiedeva lo stato prima del primo collegamento e la tabella vault non esisteva ancora.
- Gli endpoint di stato/disconnessione inizializzano il vault prima di leggere o cancellare; nessuna chiave viene creata e nessun account è richiesto.
- Aggiunto test per stato iniziale non collegato.
- Commit backend `a03d084`, test `437773e`.
- Backend run `46918416626` e Worker runtime run `46918416527` in corso all'ultimo controllo.
- Report: `docs/MICROFASE_55_OPENROUTER_STATUS_INITIALIZATION.md`.


## Microfase 56 — verifica CI e stato della chat online (3 dicembre 2026)
- Sul commit `a24e1bae982f677bcbc8b977e527c215037401ea` i tre workflow sono risultati superati: Backend `47127234700`, SuperIA Android `47127234656`, Android fast checks `47127234778`.
- Corretto il test Android aggiungendo l'import mancante di `assertFalse`.
- Il gate di inferenza end-to-end sul dispositivo resta aperto; nessun APK creato.
- Report: `docs/MICROFASE_56_CI_AND_CHAT_READINESS_2026-12-03.md`.

## Microfase 57 — cancellazione corretta dello streaming anonimo (3 dicembre 2026)
- Il client AI Horde converte le eccezioni di chiusura connessione in cancellazione coroutine solo se la coroutine è effettivamente annullata, sia durante il catalogo modelli sia durante lo stream SSE.
- Commit: `7479fd6d877c6e60dafebab867c40f264041ff4d`.
- SuperIA Android tests `47189280889`, Android fast checks `47189281433`, Backend tests `47189280976`: tutti **success**.
- La costruzione della cronologia multi-turno e del payload è coperta da test unitari; la risposta AI reale su due turni resta da verificare sul telefono.
- Nessun APK creato; nessun account o metodo di pagamento aggiunto.
- Report: `docs/MICROFASE_57_ANONYMOUS_STREAM_CANCELLATION_2026-12-03.md`.

## Microfase 58 — audit recupero conversazione e retry (3 dicembre 2026)
- Audit statico di `AssistantChatPanel.kt`, `ChatHistoryStore.kt` e test: verificati UUID stabile, payload completo congelato e cifrato prima della rete, retry con payload invariato, merge corretto dei delta e flush su completamento/errore/cancellazione.
- La persistenza usa AES-GCM/Android Keystore e AtomicFile; validazione e test coprono payload pendente, ID, retry e risposta parziale. Il test strumentato copre il ripristino dopo riavvio del processo.
- Nessuna modifica applicativa necessaria in questa microfase; audit statico superato.
- Android tests `47189280889`, Android fast checks `47189281433` e Backend tests `47189280976` sul commit applicativo `7479fd6d877c6e60dafebab867c40f264041ff4d`: tutti **success**. Backend tests sul successivo commit documentale: `47189622381` **success**.
- Resta aperto il gate di inferenza reale sul telefono: due messaggi consecutivi nella stessa chat e verifica che il secondo ricordi il primo. I test di persistenza non dimostrano l'inferenza live.
- Nessun APK creato; nessun provider aggiunto, account o pagamento richiesto.
- Report: `docs/MICROFASE_58_CHAT_RECOVERY_RETRY_AUDIT_2026-12-03.md`.

## Microfase 59 — test integrato del trasporto anonimo AI Horde (3 dicembre 2026)
- Estratto `streamAnonymousHordeInternal` con factory di connessione iniettabile; il percorso pubblico conserva il trasporto HTTPS reale e le stesse impostazioni.
- Aggiunto test simulato dell'intero flusso: catalogo modelli, scelta del modello gratuito con worker, POST OpenAI-compatible, header anonimi, payload multi-turno con ruoli, opzioni Horde e parsing SSE fino a `[DONE]`.
- Il test non contatta il provider e non consuma richieste reali. Commit trasporto `8a5a85f5981a4d159eb5e47f634e121ba9dc7cbb`; commit test `a93b305621ae43a9d808a6dc7a5314871163b295`.
- CI: Android fast checks `47191402840` **success** (Android unit tests completato); Backend tests `47191402947` **success**. Il workflow separato `SuperIA Android tests` `47191402689` resta `pending` senza job avviati.
- Resta aperto il test live su telefono: due messaggi consecutivi e verifica che la seconda risposta ricordi il primo turno.
- Nessun APK creato; nessun account o metodo di pagamento aggiunto.
- Report: `docs/MICROFASE_59_ANONYMOUS_HORDE_TRANSPORT_TEST_2026-12-03.md`.

## Microfase 60 — messaggi di recupero chat comprensibili (3 dicembre 2026)
- Il client converte timeout, limiti anonimi, assenza di worker/modelli, interruzioni SSE e problemi di rete in messaggi brevi e utili; non mostra dettagli grezzi del provider.
- L'interfaccia mostra lo stesso messaggio sia durante il primo invio sia quando si usa «Continua». Messaggi e testo parziale restano conservati.
- Aggiunti test delle categorie e di non esposizione di token/dettagli interni.
- Commit: classificatore `06cc1b47efa7ef66290d858e3fb649c7e1bdae97`, UI `d920ad64cb711c688860ba54adef8293c2746b83`, test `47c1a6dae7d8f741b21fc1baad31226aa53c435f`, fix Compose `ebf877442f8220537a74f0f1f707ae8991e5ca22`.
- CI sul commit finale: Backend `47192230246`, Android fast checks `47192230185`, SuperIA Android tests `47192230168`: tutti **success**.
- Nessun APK creato. Resta aperto il test reale sul telefono di due turni consecutivi con memoria del primo turno.
- Report: `docs/MICROFASE_60_FRIENDLY_CHAT_RECOVERY_2026-12-03.md`.

## Microfase 61 — recupero retry multi-turno (3 dicembre 2026)
- Esteso il test strumentato del ripristino per conservare payload multi-turno completo (system, user, assistant, user) dopo la ricreazione dello store.
- Aggiunti test per il riuso dell'UUID stabile e per la sostituzione del testo parziale al primo delta del nuovo stream, con append dei delta successivi.
- Audit backend: `test_interrupted_stream_can_retry_same_request_id_and_then_replay` verifica retry recuperabile e replay completato senza seconda chiamata provider sul percorso autenticato.
- Nota: il percorso anonimo AI Horde non dispone della stessa idempotenza backend; il retry può creare una nuova generazione, ma non concatena il testo parziale precedente nella risposta mostrata.
- Commit test: `cbb91a9dcb0cd6739cb0bab1da4b0e1d2f6d792f`.
- CI finale: Backend `47192952481`, Android fast checks `47192952487` e SuperIA Android tests `47192952332`: tutti **success**.
- Nessun APK creato. Resta aperto il test live su telefono di due turni consecutivi con memoria del primo turno.
- Report: `docs/MICROFASE_61_MULTI_TURN_RETRY_RECOVERY_2026-12-03.md`.

## Microfase 65 — integrità del contesto fino al payload anonimo (4 dicembre 2026)
- Aggiunto un test che collega ChatPromptBuilder.buildMessages alla serializzazione di buildAnonymousHordeChatPayload, verificando ruoli, contenuti, ordine, domanda più recente, memoria e documenti.
- Commit test: c4bd2535188582d23403a1fdcb4f384a5776ec2b.
- CI sul commit: Backend tests 47288111429, Android fast checks 47288111183 e SuperIA Android tests 47288111144: tutti success.
- Report: docs/MICROFASE_65_PROMPT_TO_ANONYMOUS_PAYLOAD_2026-12-04.md.
- Il test è locale/simulato e non interroga il provider. Resta aperto il test reale su Realme C75 di due messaggi consecutivi con ricordo del primo turno.
- Nessun APK creato; nessun provider aggiunto; nessun account o pagamento richiesto; UI approvata invariata.


## Microfase 66 — selezione robusta dei modelli anonimi AI Horde (4 dicembre 2026)
- Audit e test di `selectAvailableHordeChatModels`: scarta schede malformate, modelli offline e modelli senza `max_tokens` e `temperature`.
- Preferisce i modelli con rapporto coda/worker misurabile; code mancanti o non valide non vengono considerate come carico zero. Elimina ID duplicati e limita la selezione a cinque modelli distinti.
- Aggiunti test per ordinamento, code sconosciute, deduplicazione e limiti del fallback (1–5).
- Commit applicativo: `c8fdbd42791baa153e9cd9d2c9e01df497c6e3a7`.
- CI: Android fast checks `47296097008`, SuperIA Android tests `47296096845`, Backend tests `47296097478`: tutti **success**.
- Test automatizzati senza chiamate reali al provider. Resta aperto il gate live sul Realme C75: due messaggi consecutivi nella stessa chat e verifica che la seconda risposta ricordi il primo turno.
- Nessun APK creato; nessun provider a pagamento, account obbligatorio o metodo di pagamento aggiunto; UI approvata invariata.
- Report: `docs/MICROFASE_66_HORDE_MODEL_SELECTION_GUARDS_2026-12-04.md`.


## Microfase 69 — archivio multimediale privato per chat (4 dicembre 2026)
- CI sul commit precedente al repository media: Android fast checks e Backend tests **success**; SuperIA Android tests **success**.
- Aggiunto `MediaWorkspaceRepository`: copia i file selezionati in un archivio privato specifico del workspace e cifra i contenuti AES-GCM con chiave non esportabile Android Keystore.
- La copia viene eseguita a streaming (limite 500 MB), senza caricare l'intero video in RAM. I metadati sono cifrati separatamente e recuperabili con AtomicFile.
- Aggiunto accesso a stream decifrato per elaborazioni successive; il riferimento URI originale resta metadato di origine, non viene mai cancellato.
- La pulizia è limitata alla cartella UUID del workspace, rifiuta file non riconosciuti e non tocca gli originali della galleria.
- Aggiunti test strumentati per isolamento tra workspace, pulizia selettiva e blocco su file sconosciuti.
- Commit principali: archivio iniziale `e1792cf73c274df2ce97cb77bac454611e145c32`, streaming cifrato `297c14f6f0a1a8b194bf39dbaf0500f6b79c4057`, test `974bc05faf2c1abacf5c617576061eb6f84cfa95`, recupero backup `e3f5ae216f75694a84352c793526dab97db3b1b2`.
- CI sul commit test `974bc05faf2c1abacf5c617576061eb6f84cfa95`: Android fast checks e Backend tests in esecuzione; SuperIA Android tests in attesa. Occorre attendere e correggere eventuali errori prima di dichiarare la microfase verificata.
- Nessun APK creato; nessun provider attivato; UI della chat invariata.


## Microfase 69 — integrazione archivio multimediale nella cancellazione chat (4 dicembre 2026)
- La cancellazione definitiva esegue ora il preflight degli asset multimediali cifrati e invoca la pulizia del solo archivio UUID della chat selezionata prima di rimuovere l'indice.
- Aggiunto un test strumentato che prepara asset di prova cifrati con Android Keystore e verifica che la cancellazione elimini media e metadati della chat target lasciando intatti quelli di un'altra chat.
- Commit integrazione: `964ef995ee422493f01f59557dbdac6577fcbf57`; test con fixture cifrate: `12b68363467b20becfda845014659e066e63dc04 `.
- La verifica CI del commit finale è in corso; nessun APK creato.

## Microfase 70 — selezione e importazione di media dalla chat (4 dicembre 2026)
- Aggiunto al pulsante allegati esistente un menu compatto con tre scelte: foto e video, file audio, documento. La schermata della chat non è stata ridisegnata e non sono stati aggiunti pulsanti permanenti.
- Foto e video usano il Photo Picker Android multiplo (massimo 10 elementi); audio usa il selettore documenti limitato a `audio/*`; i documenti mantengono il flusso esistente.
- Ogni elemento multimediale viene copiato nello spazio privato cifrato del workspace selezionato. Il picker non concede accesso generale alla galleria e gli originali non vengono modificati.
- Corretto il flusso di scrittura streaming affinché la chiusura del CipherOutputStream finalizzi il tag GCM senza chiudere prematuramente il descrittore AtomicFile prima del commit.
- Riferimento Android ufficiale: Photo Picker consente la selezione puntuale di immagini/video e fallback automatico senza permesso generale alla libreria: https://developer.android.com/training/data-storage/shared/photo-picker
- Commit UI/import: `28085f442391efc4f6843e9bfba4fd4cf8254dbb`; source audio: `e409d7bb8819a68279c6082d7c4f22841a38524c`; correzione stream: `f35677cf831bafe84462b8887b090f7779658a52`.
- CI sul commit più recente: in attesa di completamento. Non considerare la microfase verificata finché Android fast checks e SuperIA Android tests non terminano con success.
- Nessun APK creato; nessun permesso generale di lettura galleria aggiunto; nessun provider a pagamento o account aggiunto.


### Aggiornamento verifiche e correzioni — 4 dicembre 2026
- Il test di cancellazione chat ora usa fixture media realmente cifrate con la stessa chiave Android Keystore dell'app, così il preflight verifica metadati autentici e non archivi fittizi.
- La pulizia riconosce e rimuove anche i backup AtomicFile `.bak` dei media; aggiunto test dedicato.
- Commit fixture: `12b68363467b20becfda845014659e066e63dc04`; fix commit streaming GCM/AtomicFile: `f35677cf831bafe84462b8887b090f7779658a52`; cleanup backup: `99605f31eaed643041dd8fb51a1c029029e02d85`; test backup: `71a5a12ffb4c0953cdd8283df236ee05afd7885c`.
- I workflow Android fast checks e SuperIA Android tests sul commit più recente sono ancora da completare; non dichiarare superata la CI finché non termina.


## Microfase 71 — chat unica senza dashboard Funzioni (4 dicembre 2026)
- MainActivity apre direttamente AssistantChatPanel a schermo intero: rimossa la pagina separata “SuperIA · Funzioni” e la relativa intestazione esterna duplicata.
- Non vengono più mostrati nella dashboard separata i pannelli Documenti/OCR, dispositivo, pairing QR, OpenRouter, Renderforest e riepilogo moduli.
- L'importazione documenti e media resta disponibile dal pulsante + della chat; le classi e i repository sottostanti non sono stati eliminati.
- Nessun APK creato. CI Android da verificare sul commit applicativo.
- Commit UI: `ac5a80ed71d2d941a799f8adf2e582d3d9b57146`.
- Report: `docs/MICROFASE_71_UNIFIED_CHAT_NO_FUNCTIONS_DASHBOARD.md`.


## Microfase 72 — selezione universale “Tutti i file” dalla chat (4 dicembre 2026)
- Aggiunta nel menu del pulsante + la voce “Tutti i file”, basata sul selettore documenti Android `OpenMultipleDocuments` con MIME `*/*`.
- L'utente può cercare file da tutte le posizioni rese disponibili dai provider documentali Android, senza dover conoscere estensione o categoria.
- I formati testuali/PDF/DOCX già supportati vengono estratti e aggiunti al contesto della conversazione; gli altri file vengono conservati cifrati nell'archivio privato del workspace per l'elaborazione da parte dei moduli specifici.
- La UI comunica separatamente file letti, file conservati ma non ancora analizzabili e importazioni fallite: non dichiara di aver analizzato formati non supportati.
- Limite importante: Android mostra solo le posizioni rese accessibili dai document provider installati e autorizzate dall'utente; non consente l'accesso indiscriminato alle aree private di altre app. Il file originale non viene modificato.
- Commit applicativo: `a1f0562f813a07da352980ee2f1dd66515a51e6d`.
- Nessun APK creato; CI da verificare.
