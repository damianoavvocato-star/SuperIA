# MagicIAedit → SuperIA: inventario tecnico di migrazione

Data verifica: 4 dicembre 2026  
Repository sorgente: `damianoavvocato-star/editore-foto-video-ia`  
Branch sorgente esaminato: `feature/magiciaedit-cloud-foundation`  
PR sorgente: #1, aperta e Draft — “Add cloud MagicIAedit planning foundation”  
Repository destinazione: `damianoavvocato-star/SuperIA`  
Branch destinazione: `integration/magiciaedit-audit`

## Esito sintetico

L'inventario della PR sorgente comprende circa 140 percorsi tra backend Python, app Flutter, test, documentazione, workflow e branding. Il progetto sorgente è un prototipo Flutter multipiattaforma; SuperIA è un'app Android nativa Kotlin/Jetpack Compose. Non è quindi una migrazione binaria o una copia diretta: i modelli e i contratti indipendenti dalla UI possono essere adattati, mentre l'interfaccia e l'integrazione dei media devono essere riscritte per Android.

Il README sorgente descrive esplicitamente rendering/export end-to-end, provider AI cloud, account e varie integrazioni come non completati o subordinati a configurazione. Il backend contiene più codice concreto del solo README, ma le sue funzioni non risultano collegate e collaudate end-to-end dall'interfaccia Flutter. Nessuna funzione va presentata all'utente come già disponibile in SuperIA solo perché esiste un contratto o un endpoint nel progetto sorgente.

## Componenti e decisione

| Area sorgente | Evidenza verificata | Decisione per SuperIA |
|---|---|---|
| Modello progetto e timeline (`editor_project.dart`) | Progetti JSON versionati; tracce e clip; trim, sorgente, transizioni, velocità, keyframe, colore; validazione campi e ID | **Adattare in Kotlin** come modello dati Android, con migrazioni schema e test. Non importare codice Dart. |
| Operazioni editing e sessione | Move/trim/split, velocità, mute/lock, undo/redo e timeline UI Flutter | **Riscrivere/adattare** la logica pura in Kotlin; UI Compose solo dopo il modello e i test. |
| Keyframe e grading | Interpolazione lineare clip-local; proprietà posizione, scala, rotazione, opacità; controlli colore persistiti | **Adattare** i modelli e gli algoritmi; il rendering effettivo va verificato separatamente. |
| ProjectStore e ProjectMediaStore | Salvataggio progetti e copie media in cartelle private Flutter | **Sostituire con repository SuperIA**: usare MediaWorkspaceRepository già presente, cifratura e isolamento per chat; non creare una seconda libreria non cifrata. |
| Renderer FFmpeg backend | Backend Python implementa sequenza immagini/video, tagli, transizioni, tracce audio, overlay, testo, correzioni colore, rotazione e preset container/codec | **Riutilizzabile solo come servizio server opzionale**, dopo revisione licenze FFmpeg/build, hardening, deploy e test end-to-end. Non è un renderer locale Android già integrato. |
| Upload asset e job rendering | API FastAPI con upload, stato/progresso, cancellazione e download output; autenticazione bearer e ownership | **Adattare** solo se viene scelto e mantenuto un backend SuperIA; mai incorporare segreti nel client. |
| MagicIAedit vision planner | Provider OpenAI-compatible HTTPS; analizza immagini e fotogrammi video e restituisce un piano JSON validato; fino a 20 media secondo limiti server | **Adattare come modulo opzionale di pianificazione**, non come generatore video. Richiede provider verificato, privacy, costi e disponibilità. Il provider non è configurato nel sorgente. |
| AI processing contracts | Interfacce provider-neutral per background removal, enhancement, captions, scene detection e smart crop | **Adattare come interfacce**, collegando una funzione solo quando esiste un backend reale, testato e conforme al vincolo gratuito. |
| Speech pipeline | Contratti per trascrizione/traduzione, validazione segmenti e generazione SRT/VTT; provider iniettato, nessun provider reale incluso | **Priorità alta da adattare** per sottotitoli/traduzione video. Mancano ancora provider, UI, sincronizzazione voce e rendering del doppiaggio. |
| Audio extraction | Estrazione traccia audio via FFmpeg in WAV mono 16 kHz, con limiti e verifica file | **Adattare lato server** oppure valutare implementazione Android; richiede test su file reali. |
| Studio video da testo/documenti/slide/avatar/foto parlante | Modelli e API per creare bozze e accodare job; capability endpoint dichiara diverse attività come planned | **Non dichiarare funzioni attive**. Riutilizzare i modelli come specifica futura, implementare una funzione alla volta. |
| Studio queue/worker e provider | Coda persistente e worker; adapter Synthesia ufficiale per script/avatar/template. Il codice dichiara esplicitamente che l'adapter non è collegato alle route pubbliche; generazione a pagamento richiede opt-in | **Escludere Synthesia dalla rotazione gratuita** e non attivare paid mode. La coda e l'adapter sono solo riferimento architetturale finché non esiste un provider gratuito verificato. |
| MagicLink | Riconoscimento/classificazione URL; estrazione contenuto, trascrizione, traduzione e doppiaggio dichiarati non disponibili | **Adattare solo il riconoscimento sicuro**. Non fare fetch arbitrario degli URL né promettere analisi del contenuto. |
| Account, Premium, crediti, referral, billing | Backend e UI account, entitlement Premium, quote free/Premium, acquisti e referral | **Escludere da SuperIA**: incompatibili con il requisito di app interamente gratuita e senza abbonamenti/pagamenti interni. |
| Team workspace e condivisione | API account-scoped e workspace | **Rimandare**; non necessario per l'esperienza chat semplice attuale. |
| Branding Flutter | Asset e script branding specifici MagicIAedit | **Escludere**; mantenere nome, icona e identità SuperIA. |
| Test e CI Flutter/Python | Numerosi test unitari/API e workflow; README indica che alcuni test non erano eseguiti nell'ambiente sorgente | **Trasferire/adattare i test pertinenti**; eseguire in CI SuperIA dopo porting. Non assumere che siano passati. |

## Compatibilità con l'architettura SuperIA

SuperIA dispone già di:
- chat unica Compose e selettore allegati;
- `MediaWorkspaceRepository` con archivio privato cifrato per workspace/chat;
- importazione immagini/video, audio e “Tutti i file”;
- cancellazione dei soli file creati dall'app per la chat eliminata.

Questi elementi restano la base. I media importati da MagicIAedit dovranno essere collegati al workspace della chat, conservando gli originali sul dispositivo e senza duplicare o indebolire l'archivio cifrato esistente.

## Vincoli e rischi verificati

1. **Licenza:** il fetch del file root `LICENSE` sulla branch esaminata ha restituito 404. La licenza del codice sorgente non è quindi verificata da questo audit. Prima di copiare codice non banale, accertare titolarità e autorizzazione; fino ad allora preferire una reimplementazione indipendente basata sui comportamenti documentati.
2. **Provider e costi:** il provider MagicIAedit richiede `MAGICIA_API_BASE_URL`, `MAGICIA_MODEL` e `MAGICIA_API_KEY` lato server. Il README dice che il provider è inattivo senza configurazione e richiede verifica di costi, conservazione dati e limiti. Non è dimostrato che sia gratuito.
3. **Account e quote:** il backend sorgente richiede account per Studio e usa limiti diversi per piano gratuito/Premium. Questo sistema non va importato in SuperIA.
4. **Rendering:** il renderer FFmpeg è codice concreto, ma l'app Flutter non lo collega end-to-end e la coda non è una coda worker distribuita. Per SuperIA servono deploy sicuro, storage, quote gratuite trasparenti, retention, test carico e controlli privacy.
5. **Speech:** la pipeline prepara e valida trascrizioni/traduzioni e sottotitoli, ma non include un provider STT/traduzione/TTS. Il doppiaggio sincronizzato non è implementato.
6. **Test:** il README sorgente dichiara che alcuni test non sono stati eseguiti nell'ambiente originale; questo inventario non equivale a una build o a test superati.

## Ordine di migrazione raccomandato

- **M1 — Modello editing Kotlin:** progetto/tracce/clip, validazione e JSON versionato, test unitari.
- **M2 — Sessione editing:** move/trim/split, selezione, playhead e undo/redo.
- **M3 — Timeline Compose essenziale:** innestata nel flusso chat, senza dashboard separata.
- **M4 — Preview e rendering:** prima preview locale; poi valutare FFmpeg e export MP4 con test su device.
- **M5 — Audio e sottotitoli:** estrazione audio, trascrizione, traduzione, SRT/VTT; provider gratuito verificato prima di attivare l'IA.
- **M6 — MagicIAedit planner:** proposta automatica di montaggio, sempre rivedibile e modificabile dall'utente.
- **M7 — Altri strumenti:** foto, effetti, keyframe, voce/doppiaggio e studio generativo, solo dopo provider e pipeline reali.

## Stato della migrazione

- [x] Branch di integrazione creato in SuperIA.
- [x] Piano generale di migrazione registrato.
- [x] Inventario PR sorgente e file modificati acquisito.
- [x] README, dipendenze, backend, modelli, speech pipeline e adapter provider esaminati.
- [x] Prima classificazione direct/adapt/rewrite/exclude completata.
- [ ] Licenza e diritti di riuso verificati.
- [x] Operazioni timeline Kotlin aggiunte: spostamento, taglio inizio/fine, divisione, rimozione e cronologia annulla/ripristina.
- [x] Test unitari per operazioni e cronologia aggiunti.
- [x] Prima superficie Compose della timeline aggiunta (`EditorTimelineScreen`): tracce, clip selezionabili, durata, spostamento, taglio finale, divisione, eliminazione e undo/redo in memoria.
- [x] Collegamento iniziale alla chat: l'azione «Apri editor media» legge gli asset cifrati del workspace e crea tracce video/foto e audio; gli import aggiornano l'elenco disponibile.
- [x] Primo modulo Kotlin implementato (modello nativo progetto/tracce/clip, keyframe e grading).
- [ ] Test SuperIA eseguiti (test unitari aggiunti per modello e operazioni; esecuzione CI non ancora rilevata).
- [ ] Backup indipendente del repository sorgente verificato.
- [ ] Repository sorgente eliminabile solo dopo completamento e autorizzazione finale.

- [x] Metadato opzionale `durationMs` aggiunto a `MediaAsset`; l'import tenta la lettura della durata audio/video con `MediaMetadataRetriever` prima della cifratura.
- [x] Compatibilità dei metadati cifrati precedenti: l'assenza del campo durata viene interpretata come valore sconosciuto.
- [x] Timeline aggiornata per usare la durata rilevata e calcolare gli offset in sequenza; durata non rilevata indicata esplicitamente come provvisoria, mentre le foto partono da 5 secondi modificabili.
- [x] Test unitari aggiunti per durata assente, positiva, zero e negativa nel modello `MediaAsset`.
- [x] Progetto editor serializzato con schema versionato e salvato in archivio AES-GCM separato per ogni workspace chat, con `AtomicFile`.
- [x] Apertura editor: carica il progetto salvato; se assente crea e salva la prima timeline dagli asset cifrati disponibili.
- [x] Autosalvataggio dopo ogni modifica, inclusi annulla/ripeti; il salvataggio è serializzato per evitare sovrascritture concorrenti.
- [x] Cancellazione chat: la verifica preventiva legge anche il progetto editor; `ChatHistoryStore.deleteWorkspaceData()` elimina il file progetto e il relativo backup AtomicFile.
- [x] Caricamento fail-closed: un archivio editor illeggibile non viene trattato come progetto vuoto e non viene sovrascritto automaticamente.
- [x] Test strumentali aggiunti per cifratura a riposo, isolamento tra workspace, recupero progetto e cancellazione.
- [x] Test strumentali Android per round-trip del codec JSON e rifiuto di schema non supportati.
- [ ] Esecuzione build/test Android e verifica su dispositivo ancora da effettuare.

**Nessuna modifica è stata effettuata nel repository sorgente. Nessun APK è stato creato. La timeline è apribile dal menu + della chat e usa gli asset cifrati del workspace. La durata audio/video viene rilevata quando Android riesce a decodificarla; altrimenti resta un segnaposto dichiarato. Il progetto editor è ora salvato e ripristinato in forma cifrata per singola chat, con autosalvataggio delle modifiche e cancellazione insieme alla chat. Anteprima, rendering ed esportazione non sono ancora disponibili.**


## Aggiornamento 4 dicembre 2026 — anteprima media nell'editor

- [x] Verificati i workflow CI sul commit precedente: test unitari Android **success** e test backend **success** (run Android `47430700302`, backend `47430700311`).
- [x] Aggiunto `EditorMediaPreview`: quando si seleziona una clip, mostra l'immagine o il primo fotogramma del video associato all'asset della chat.
- [x] L'anteprima legge esclusivamente la copia AES-GCM cifrata del workspace; la decodifica avviene dopo aver letto il flusso fino alla fine, così da verificare il tag di autenticazione.
- [x] I file temporanei in chiaro usati per la decodifica vengono creati nella cache privata dell'app e rimossi in un blocco `finally`.
- [x] Collegato l'elenco degli asset della chat alla timeline dell'editor.
- [ ] Riproduzione video/audio, scrubbing, preview composita della timeline, rendering ed export MP4 restano da implementare.
- [ ] La nuova anteprima deve ancora superare il workflow CI e una prova su dispositivo Android; i successi CI sopra citati riguardano il commit precedente.

**Nota di sicurezza e capacità:** l'anteprima video è un singolo fotogramma, non un player. Per estrarre il fotogramma il file video viene temporaneamente decifrato nella cache privata; il file temporaneo viene eliminato al termine. Non vengono modificati o cancellati gli originali nella galleria.


### Esito CI dell'anteprima — 4 dicembre 2026

- Android fast checks [run 47431724107](https://github.com/damianoavvocato-star/SuperIA/actions/runs/47431724107): **SUCCESS** sul commit `3027fae43a5affb5fd6f5f39f5870c071d4b3c0b`. Il log riporta `BUILD SUCCESSFUL`; eseguiti `testDebugUnitTest` e `compileDebugAndroidTestKotlin`.
- Backend tests [run 47431723775](https://github.com/damianoavvocato-star/SuperIA/actions/runs/47431723775): **SUCCESS**.
- La compilazione dei test strumentali è riuscita, ma il workflow non li esegue su emulatore: non equivale ancora a una prova su telefono.
- La nuova anteprima è quindi compilata e i test unitari del progetto sono passati in CI; resta necessaria la verifica visiva su un dispositivo Android.


## Microfase successiva — riproduzione audio/video

- [x] Aggiunte le dipendenze AndroidX Media3 ExoPlayer e UI.
- [x] Creato `EditorMediaPlayer` per riprodurre audio e video con controlli standard.
- [x] Il lettore usa una copia temporanea nella cache privata, decifrata dall'archivio AES-GCM specifico della chat.
- [x] La copia viene letta fino a EOF prima dell'avvio: così il tag di autenticazione AES-GCM viene verificato prima che il player apra il file.
- [x] La copia temporanea viene eliminata quando il lettore esce dalla composizione; se la preparazione fallisce viene eliminata subito.
- [x] Collegato il lettore alla preview dell'editor per asset `audio/*` e `video/*`; le immagini mantengono la preview statica.
- [x] Android fast checks [run 47432326648](https://github.com/damianoavvocato-star/SuperIA/actions/runs/47432326648): **SUCCESS**; backend tests [run 47432326600](https://github.com/damianoavvocato-star/SuperIA/actions/runs/47432326600): **SUCCESS**.
- [ ] Prova reale su telefono ancora necessaria.
- [ ] Il lettore riproduce un singolo asset selezionato: non è ancora una preview sincronizzata dell'intera timeline e non esporta MP4.

**Nota:** la riproduzione richiede spazio temporaneo nella cache privata sufficiente per una copia decifrata del media. Se il dispositivo non ha spazio o il formato/codec non è supportato da Android/Media3, il player mostra un errore e non modifica il file cifrato originale.


## Microfase — anteprima concatenata multi-video

- [x] Aggiunto `EditorTimelineVideoSequence`: raccoglie i clip video delle tracce visive non silenziate, li ordina per posizione temporale e prepara una playlist Media3.
- [x] La preview usa i file appartenenti al workspace della chat e decifra ciascun video in cache privata, leggendo fino a EOF per verificare AES-GCM prima della riproduzione.
- [x] Aggiunti controlli Media3 per riprodurre in sequenza i video selezionati.
- [x] Gestita la cancellazione delle copie temporanee in caso di errore, annullamento della preparazione o uscita dalla schermata.
- [x] Collegata la preview concatenata alla schermata timeline.
- [ ] Questa prima sequenza concatena solo video: non rispetta ancora i vuoti temporali, sovrapposizioni, transizioni, velocità, keyframe, foto o tracce audio separate. Non è il rendering finale e non genera MP4.
- [ ] CI e prova su dispositivo per questa microfase ancora da completare.

**Limiti e risorse:** i video vengono temporaneamente decifrati nella cache privata, quindi lo spazio libero richiesto può avvicinarsi alla dimensione complessiva dei video inclusi. Se un formato/codec non è supportato da Media3/Android o la cache è insufficiente, la preview segnala l'errore e conserva gli originali cifrati.


## Microfase — risoluzione temporale della timeline

- [x] Aggiunto `EditorTimelineResolver`, che dato un timestamp individua tutti i clip attivi su ogni traccia non silenziata.
- [x] Gli intervalli sono semiaperti `[inizio, fine)`, evitando che due clip adiacenti risultino attive entrambe sul fotogramma di confine.
- [x] Calcolata la posizione nel sorgente tenendo conto di `sourceStartMs` e della velocità del clip.
- [x] Le sovrapposizioni sono conservate come clip simultaneamente attivi; il resolver non decide ancora come comporli.
- [x] Rilevati i vuoti della traccia visiva; le tracce silenziate non partecipano alla risoluzione.
- [x] Aggiunti test unitari per velocità, intervalli vuoti, sovrapposizioni, tracce silenziate, immagini e timestamp non validi.
- [ ] Il resolver è logica di base testabile, non ancora collegata a un renderer sincronizzato. La preview Media3 rimane una semplice playlist video.


## Microfase — piano di riproduzione segmentato

- [x] Aggiunto `EditorTimelinePlaybackPlan`, che suddivide la timeline in intervalli contigui usando tutti i confini di inizio/fine dei clip non silenziati.
- [x] Ogni segmento conserva i clip attivi raggruppati per traccia, le posizioni iniziali nel sorgente già calcolate con velocità e trim, e l'indicazione di eventuali vuoti visivi.
- [x] Gestiti intervalli semiaperti: al confine tra due clip adiacenti il segmento successivo contiene solo il nuovo clip.
- [x] Le sovrapposizioni restano esplicite nello stesso segmento, così un futuro renderer potrà comporle senza perdere informazioni.
- [x] Le tracce silenziate non creano segmenti né estendono la durata del piano.
- [x] Aggiunti test unitari per segmentazione, vuoti, sovrapposizioni, offset sorgente/velocità, confini adiacenti, tracce silenziate e progetto vuoto.
- [ ] Piano non ancora collegato a Media3: non esegue seeking, compositing, mixing audio o rendering. La preview esistente resta una playlist provvisoria di video.
- [ ] I nuovi test richiedono ancora esecuzione CI e prova su dispositivo; non sono dichiarati superati.

**Nota CI:** il workflow Android è configurato per `pull_request` e per `push` su `main` soltanto. I commit diretti alla branch di integrazione non attivano il trigger push; l'esecuzione deve arrivare dal workflow della PR o essere avviata con un meccanismo supportato. Nessun esito CI viene presunto.


## Microfase — istruzioni per il renderer audio/video

- [x] Aggiunto `EditorTimelineRenderInstructionResolver`: per un timestamp produce un contratto immutabile con i livelli visivi, le sorgenti audio e i clip non ancora supportati.
- [x] I livelli visivi conservano ordine traccia, asset, posizione sorgente, velocità, trasformazioni, opacità e color grading.
- [x] Le proprietà animate X/Y, scala, rotazione e opacità vengono risolte tramite il valutatore dei keyframe; l'opacità viene limitata all'intervallo 0–1.
- [x] Descritta la transizione in uscita e il suo progresso temporale quando il clip entra nella finestra di transizione configurata.
- [x] Le sorgenti audio sono separate dai livelli visivi e conservano offset sorgente e velocità; le tracce silenziate sono escluse.
- [x] I clip testo vengono segnalati come non supportati invece di essere ignorati o rappresentati come già renderizzati.
- [x] Aggiunti test per livelli video/foto/audio, ordine tracce, calcolo sorgente, keyframe, transizioni, mute, testo non supportato e gap visivi.
- [ ] Queste sono istruzioni dati per un renderer futuro: nessuna composizione grafica, transizione, mix audio, decoding sincronizzato o export viene ancora eseguito.
- [ ] CI sul commit che include questa microfase e prova su dispositivo sono ancora da verificare.

**Correzione piano temporale:** il piano segmentato ora include anche un eventuale vuoto iniziale da 0 al primo clip. Sono stati aggiunti test dedicati; il piano copre così l'intero intervallo temporale attivo, senza far partire implicitamente la riproduzione dal primo elemento.


## Correzione CI — due test timeline

- [x] Corretto il test del piano segmentato: le posizioni sorgente contenute in un segmento sono calcolate al suo inizio (2.000 ms nell'esempio), non al timestamp arbitrario usato per cercare il segmento (2.500 ms).
- [x] Corretto il resolver: un clip di testo non supportato non deve far risultare coperta la traccia visiva. Un punto con soli clip testo viene ora classificato come vuoto visivo.
- [ ] Nuova esecuzione CI richiesta dalla PR; il risultato è in attesa.


## Microfase CompositionPlayer (Media3 1.6.1)

- Added `media3-transformer:1.6.1` and connected the timeline screen to a real `CompositionPlayer` preview.
- The supported preview subset is deliberately bounded: one continuous visual track (video and still images), plus at most one audio track. Audio-only gaps are represented as Media3 sequence gaps; source trims are passed to Media3 clipping; imported assets are decrypted into app-private temporary cache files and fully read through AES-GCM verification before playback.
- A pure capability planner and unit tests reject visual gaps, visual overlaps, multiple visual/audio tracks, speed changes, transitions, keyframes, color grading and text layers rather than silently presenting an incorrect preview.
- Media3 CompositionPlayer is experimental. Its documented supported preview cases include one sequential visual sequence and one audio sequence; multiple visual sequences / picture-in-picture remain in active development. Crossfades are not supported by the Composition API. References: [CompositionPlayer preview guide](https://developer.android.com/media/media3/transformer/compositionplayer) and [Composition API guide](https://developer.android.com/media/media3/transformer/composition).
- This is not yet a full timeline renderer: visual gaps, overlapping layers, multiple audio tracks, transitions, effects, subtitles, synchronized dubbing, and MP4 export remain unimplemented. Instrumented playback has not yet been verified on a physical Android device.


### CompositionPlayer constraints verified against Media3 1.6.1 source

- Verified the actual 1.6.1 `CompositionPlayer` implementation: `setComposition` rejects compositions containing gaps, and setting the composition initializes the player; there is no public `prepare()` call to invoke on this Player API.
- Updated the preview capability planner to reject audio gaps as well as visual gaps and overlaps. The preview no longer inserts `addGap` into an audio sequence.
- Each `EditedMediaItem` now declares the trimmed clip duration, not the full original asset duration.
- Player instances are recreated when the immutable project changes; cleanup reads the latest decrypted temporary-file list.
- The previous CI run exposed a Kotlin syntax error (extra trailing brace) in the initial preview component. That syntax issue was corrected. Subsequent CI status for the latest branch head has not yet been returned, so the component must not be described as build-verified.


## Aggiornamento 5 dicembre 2026 — motore media

È stata completata la microfase di hardening del piano Media3. Il documento operativo è `docs/MEDIA_ENGINE_MICROPHASE_01.md`.

- Durata renderizzata derivata dalla sequenza visiva attiva, non dalla durata complessiva che può includere tracce mute.
- Blocco esplicito quando l'audio supera la durata visiva.
- Validazione di offset immagine e overflow degli intervalli sorgente.
- Invalidazione dell'anteprima anche quando cambia lo stato di importazione degli asset.
- Test unitari aggiunti per queste condizioni.

Questo non trasforma Media3 in un renderer multitraccia completo. Gap, sovrapposizioni, livelli visivi, transizioni, effetti, keyframe applicati e mixing audio avanzato restano fuori dal sottoinsieme supportato.


## Aggiornamento 5 dicembre 2026 — microfase motore media 02

Aggiunta la schedule di rendering deterministica `EditorTimelineRenderSchedule` con segmenti per confini clip, avvio transizioni e keyframe. I segmenti conservano layer sovrapposti, gap visivi espliciti e istruzioni ai due estremi; le tracce mute non estendono la timeline. Sono stati aggiunti test unitari dedicati. Dettagli: `docs/MEDIA_ENGINE_MICROPHASE_02.md`.

**Limite:** è una pianificazione renderer-neutral, non ancora compositing GPU, decodifica multitraccia, mixing PCM o export MP4 arbitrario. L'export Media3 continua a usare il sottoinsieme ristretto della microfase 01.


## Aggiornamento — microfase 03 (5 dicembre 2026)

Corretto l'ordine del router multimediale: i formati specifici (Reel/social, presentazioni, dirette, documentari e tutorial) prevalgono ora sulla classificazione generica «crea video/immagine». Aggiunti test di regressione per contenuti Instagram e presentazioni con foto. Dettagli: `docs/MEDIA_ENGINE_MICROPHASE_03.md`.

La precedente CI ha evidenziato un test del router fallito; un job separato ha inoltre ricevuto HTTP 429 da Maven Central durante il download di dipendenze. La correzione è stata inviata, ma la nuova CI deve essere verificata prima di dichiarare i test superati. Il renderer multitraccia reale resta da implementare.


## Microfase media 04 — normalizzazione MIME

- Aggiunto un normalizzatore comune per i MIME type: ignora maiuscole/minuscole, spazi e parametri opzionali (per esempio `Video/MP4 ; codecs=avc1`).
- Anteprima Media3 ed esportatore MP4 ora applicano la stessa normalizzazione prima di verificare video, immagini e audio.
- Aggiunti test unitari per valori con parametri, maiuscole, spazi e valori vuoti.
- Questa correzione evita rifiuti incoerenti di file validi in base al modo in cui Android o un provider documenti scrive il MIME type; non amplia ancora i formati effettivamente decodificabili dal dispositivo.



## Microfase media 05 — clock dei frame CFR

- Aggiunto `EditorFrameClock`: timestamp deterministici calcolati dal numero di frame, senza deriva dovuta all'accumulo di durate arrotondate.
- Generazione lazy, senza allocare un elenco completo di frame; incluso il frame finale parziale e verificati frame rate, indici e overflow.
- Test unitari dedicati a 30 fps, durata non multipla del frame rate, durata zero e limiti.
- Il clock è un componente temporale per il renderer futuro: non esegue ancora decoding, compositing, mixing audio o export.


## Microfase media 06 — classificazione tracce dal contenuto

- La preview Media3 individua ora le tracce visive in base ai clip effettivi `VIDEO`/`IMAGE` e le tracce audio in base ai clip `AUDIO`, senza affidarsi esclusivamente all'etichetta `EditorTrack.kind`.
- Questo evita che una traccia foto o audio importata con etichetta non aggiornata venga ignorata dal piano di preview.
- La validazione continua a rifiutare tracce miste non compatibili; non vengono ignorati clip estranei.
- Aggiunto test di regressione per una traccia immagine etichettata IMAGE e una traccia audio etichettata VIDEO.
- Dettagli: `docs/MEDIA_ENGINE_MICROPHASE_06.md`.
- La CI per questo commit deve essere verificata; non equivale a prova su dispositivo.


## Microfase media 07 — preflight condiviso degli asset (5 dicembre 2026)

- Aggiunto `EditorMediaAssetPreflight`, usato sia dall'anteprima Media3 sia dall'esportatore MP4.
- Prima di creare file temporanei in chiaro, verifica asset mancante o duplicato, stato READY, corrispondenza MIME/clip, workspace unico, offset immagine e limiti di durata del sorgente.
- La composizione usa la mappa clip→asset prodotta dal preflight, evitando lookup duplicati e regole divergenti tra preview ed export.
- Aggiunti test unitari per tutte le condizioni di rifiuto.
- Dettagli: `docs/MEDIA_ENGINE_MICROPHASE_07.md`.
- **Limite:** il renderer resta limitato a una sequenza visiva continua e al massimo una sequenza audio continua. Questa microfase non implementa compositing multitraccia né nuove funzioni creative.
- CI e prova su dispositivo vanno verificati sul commit finale; nessun APK creato.


## Aggiornamento 6 dicembre 2026 — microfase multitraccia 08

La nuova esportazione MP4 utilizza una sequenza Media3 indipendente per ogni traccia attiva: le tracce video/foto possono sovrapporsi e le tracce audio separate vengono composte insieme. Il piano valida prima i media e rifiuta ancora vuoti interni, sovrapposizioni nella stessa traccia, audio oltre la durata visiva, testo, transizioni, velocità, keyframe e grading. L'anteprima in tempo reale resta limitata a una traccia visiva e una audio. Dettagli e limiti: [MEDIA_ENGINE_MICROPHASE_08.md](MEDIA_ENGINE_MICROPHASE_08.md). Test automatici aggiunti; esito CI in attesa.
