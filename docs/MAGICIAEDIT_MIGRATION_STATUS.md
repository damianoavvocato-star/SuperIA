# MagicIAedit → SuperIA: verifica di migrazione

Aggiornato: 14 dicembre 2026  
Branch di lavoro: `integration/magiciaedit-audit`  
Sorgente esaminata: `damianoavvocato-star/editore-foto-video-ia`, branch `feature/magiciaedit-cloud-foundation`, commit `c76957b96e7558e65113937f0748af0cf0b6605b`.

## Esito della ricognizione della sorgente

La sorgente contiene 176 file. Il README descrive il progetto iniziale come prototipo Flutter e precisa che il rendering/export non era completo nel prototipo iniziale. I blocchi successivi hanno aggiunto operazioni timeline, modello progetto, orchestrazione AI e backend Python/FFmpeg. Il backend contiene test d'integrazione specifici per rendering audio, effetti colore, overlay e transizioni. Non va quindi considerato sufficiente trasferire soltanto schermate o metadati: occorre portare o reimplementare il comportamento verificabile del backend.

**Licenza:** nell'albero del commit esaminato non è presente un file LICENSE, COPYING o NOTICE alla radice. Fino a chiarimento dei diritti, non copiare direttamente il codice sorgente nel progetto SuperIA. È possibile progettare/reimplementare funzionalità in modo indipendente, usando componenti con licenze compatibili e registrate.

## Matrice di migrazione

| Area sorgente | Evidenza nella sorgente | Stato SuperIA | Lavoro ancora necessario |
|---|---|---|---|
| Modello progetto, clip, tracce, keyframe, grading | `lib/models/editor_project.dart` | Parziale: modello Kotlin, serializzazione e test presenti | Confronto semantico completo, import/export progetto e compatibilità |
| Operazioni non distruttive | `lib/editor/editing_operations.dart` | Parziale: timeline e modello presenti | Verificare tutte le operazioni UI e i casi limite |
| Timeline/editor | `session_timeline_editor.dart`, `timeline_panel.dart` | Parziale | Verifica end-to-end di selezione, trim, split, move, undo/redo e persistenza |
| Anteprima media | UI Flutter e player sorgente | Parziale | Test dispositivo per multi-traccia, seek, overlay, audio e sincronizzazione |
| Export video | `backend/studio_worker.py`, backend render e test FFmpeg | Parziale: Media3 multi-sequenza in SuperIA | Pipeline reale completa, gestione errori/cancellazione e fixture MP4 |
| Transizioni | `backend/test_render_transitions.py` | Non integrate nell'export SuperIA | Renderer con crossfade/transition reale e test frame-by-frame |
| Effetti/colore/overlay | `backend/test_render_effects.py`, renderer FFmpeg | Parziale: export Media3 con luminosità, contrasto, saturazione, temperatura e tinta; trasformazioni e opacità | Alte luci/ombre con shader dedicato, overlay temporizzati, livelli e verifica output reale |
| Audio | `backend/media_audio.py`, `backend/test_render_audio.py` | Parziale: sequenze audio Media3 | Mix multitraccia, volumi, fade-in/out, trim, sincronizzazione e test audio |
| Testo e sottotitoli | modelli/progetti e test overlay | Parziale: codec SRT/VTT, cue conservate nel progetto e burn-in Media3 implementato | Preview, stili/posizionamento configurabili, sincronizzazione con velocità variabile e verifica MP4 reale |
| AI media | `lib/services/ai_processing_service.dart` | Non integrata come pipeline editor completa | Provider reali gratuiti, limiti, privacy/consenso, upload e risultati |
| Export settings/formati | `lib/models/export_settings.dart`, pannello export | Parziale | Codec/contenitori supportati realmente e test su device |
| Cloud/remote export | `remote_export_panel.dart`, backend/worker | Non portato come servizio render equivalente | Architettura hosting, storage, sicurezza, costi e policy gratuita |

## Cosa è già presente in SuperIA

- Modello editor nativo Kotlin e codec del progetto.
- Timeline, risoluzione dei clip e istruzioni/schedule di rendering.
- Anteprima Media3 e composizione/export multi-sequenza.
- Velocità clip video/audio, keyframe di trasformazione e opacità nell'export.
- Color grading base nell'export Media3: luminosità, contrasto, saturazione, temperatura e tinta. Le regolazioni alte luci/ombre restano bloccate dal planner.
- Codec SRT/VTT, cue conservate nel progetto e gestione degli asset multimediali.
- Burn-in dei sottotitoli implementato nel percorso di export Media3: mapping tempo clip/timeline, cue sovrapposte su righe separate, testo bianco in grassetto con fondo scuro e ancoraggio nella parte inferiore. Helper e test unitari dedicati coprono mapping, intervalli, cue vuote e overflow. Il rendering MP4 reale e la preview non sono ancora verificati.
- Test unitari per planner, timeline, keyframe, preflight e conversione matematica dei controlli colore.

## Blocchi che impediscono di dichiarare completata la migrazione

1. Il planner Media3 rifiuta ancora le transizioni: i progressi di transizione nella timeline sono soltanto istruzioni matematiche, non un effetto renderizzato.
2. Il planner accetta soltanto il sottoinsieme di color grading base descritto sopra; alte luci/ombre restano escluse dall'export. Il burn-in sottotitoli è implementato ma non ancora verificato su MP4 reale; occorre anche controllare il comportamento con più tracce video e velocità variabile. Il mix audio completo con automazioni di volume non è ancora dimostrato.
3. La preview non equivale all'export e necessita di test su dispositivi Android reali.
4. Le funzioni AI dell'editor non sono ancora collegate a una pipeline di elaborazione completa e gratuita.
5. Il backend FFmpeg della sorgente non può essere trasferito automaticamente al runtime Cloudflare di SuperIA; occorre una scelta architetturale separata, verificando hosting, costi, sicurezza e licenze.
6. I diritti sul codice sorgente devono essere chiariti prima di copiare codice o eliminare il repository originale.

## Regola di completamento e cancellazione sorgente

La migrazione è dichiarabile al 100% soltanto quando ogni riga della matrice è implementata o sostituita da una soluzione equivalente verificata, con test funzionali e output reali. La cancellazione del repository sorgente resta bloccata fino a:
- chiarimento documentato della licenza/diritti;
- backup indipendente verificato;
- assenza di dipendenze operative o riferimenti indispensabili alla sorgente;
- test completi su Android e verifica di import/export;
- conferma esplicita dell'utente prima della cancellazione.

## CI del commit verificato

Sul commit `04cfe87dfe5113b0213af78975cac87eafc0913f` risultano completati con esito positivo: Android unit tests, Android fast checks, Android validation senza APK, backend tests e Cloudflare API runtime tests. Il workflow APK è stato saltato intenzionalmente: non è stato generato alcun APK. I test automatici non sostituiscono ancora il collaudo di rendering con file video reali e su dispositivo Android.


## Aggiornamento CI del 14 dicembre 2026

Sul commit `29918520f6fea19922d60da60ba44e4045c47f33`, Android fast checks (unit test), validazione Android senza APK, backend tests e Cloudflare API runtime tests sono terminati con esito positivo. Un workflow Android separato è fallito durante il download delle dipendenze da Maven Central con HTTP 429 (Too Many Requests), prima della compilazione dei sorgenti; il job è stato riavviato per ripetere il controllo. Il workflow APK firmato è stato saltato intenzionalmente. Nessun APK è stato generato e non è stata eseguita alcuna modifica a `main`.

## Aggiornamento tecnico del 14 dicembre 2026 — transizioni e CI

Il commit `67fc23291d928cd1909be67cc5de6bb836c18b19` aggiorna l'avviso nell'editor: una transizione può essere conservata nel progetto, ma non viene presentata come effetto già applicato al file MP4. Il planner continua a bloccare l'export quando `transitionAfterMs > 0`.

La verifica delle API ufficiali Media3 1.11.1 conferma un limite architetturale importante: gli elementi all'interno di una singola `EditedMediaItemSequence` non si sovrappongono e la documentazione Transformer dichiara non supportato il crossfade tra tracce video o audio. Le sequenze differenti possono invece sovrapporsi e venire composte/mixate. Riferimenti:
- https://developer.android.com/media/media3/transformer/composition
- https://developer.android.com/reference/androidx/media3/transformer/EditedMediaItemSequence

**Decisione tecnica:** non attivare il pulsante transizione né rimuovere il blocco planner usando soltanto alpha statico o keyframe non sincronizzati. La strada da valutare è un renderer dedicato che controlli la temporizzazione e la fusione dei frame e, separatamente, il volume audio; in alternativa si può valutare un motore di rendering esterno solo dopo aver verificato licenza, hosting, costi e privacy. Prima di scegliere, servono un prototipo minimo con due clip e fixture MP4/audio, test frame-by-frame e confronto tra preview ed export.

Sul commit `67fc232` i workflow `Android fast checks` e `SuperIA Android tests` sono terminati con esito positivo. La compilazione dei test strumentali è riuscita; non è stato generato alcun APK. Questi risultati CI non sostituiscono ancora il collaudo di file MP4 reali su dispositivo.


## Aggiornamento CI e timeline transizioni — 14 dicembre 2026

Sul commit `0012a41636021ece933c704844c2d3a04aebe52d` sono terminati con esito positivo tutti e quattro i workflow:
- Android unit tests e compilazione dei test strumentali;
- validazione Android senza APK;
- test backend;
- test runtime API Cloudflare.

I test aggiunti verificano l'associazione matematica della transizione in uscita della clip precedente con la transizione in entrata della clip successiva quando l'intervallo dichiarato coincide esattamente, e verificano che un intervallo non corrispondente non venga associato.

**Limite invariato:** `EditorTimelineRenderInstructions` ora espone progresso in entrata e in uscita, ma `EditorMultiTrackCompositionPlan` continua intenzionalmente a rifiutare le transizioni. Il builder Media3 non consuma ancora queste istruzioni per fondere i frame. Non è stato eseguito un export di fixture MP4/audio né un collaudo su dispositivo; non si può quindi dichiarare il crossfade funzionante.

La prossima attività tecnica è un prototipo isolato del renderer: due clip video di prova, sovrapposizione temporale controllata, alpha complementare sui due input, verifica dei frame ai confini e confronto preview/export. L'audio va trattato separatamente con test di volume e continuità. Non rimuovere i blocchi del planner finché il prototipo non supera tali verifiche.

Nessun APK è stato generato, `main` non è stato modificato e il repository sorgente resta conservato.

## Indagine renderer crossfade — 14 dicembre 2026

Verifica aggiuntiva delle API Media3 1.11.1 consultate il 14 dicembre 2026:

- La guida ufficiale Transformer elenca esplicitamente il crossfade video/audio tra le limitazioni correnti delle Composition: https://developer.android.com/media/media3/transformer/composition
- La reference di `EditedMediaItemSequence` precisa che gli elementi all'interno della stessa sequenza non si sovrappongono nel tempo: https://developer.android.com/reference/androidx/media3/transformer/EditedMediaItemSequence
- La reference di `Composition` conferma che gli elementi appartenenti a sequenze differenti e sovrapposti nel tempo vengono mixati nell'output: https://developer.android.com/reference/androidx/media3/transformer/Composition
- `VideoCompositorSettings` permette di fornire impostazioni di overlay per input e timestamp, ma non rimuove il limite di sovrapposizione degli elementi nella stessa sequenza.

**Conseguenza per l'implementazione attuale:** `EditorVideoCompositorSettings.alphaAt` applica soltanto l'opacità keyframe di un input/track; non realizza da sola un crossfade fra due clip consecutive della stessa traccia. Il builder attuale crea una sequenza lineare per traccia e non assegna offset temporali individuali ai clip. Non è corretto quindi collegare i valori incoming/outgoing al solo alpha callback e dichiarare risolta la transizione.

**Prossimo prototipo richiesto, isolato dal percorso di produzione:**
1. Rappresentare ogni clip coinvolta nel test come input/sequence con offset temporale esplicito, oppure usare un compositor/frame processor dedicato se l'API non consente l'offset richiesto.
2. Generare due clip fixture sintetiche con frame facilmente riconoscibili e durata/fps noti.
3. Verificare che entrambe le immagini siano presenti nello stesso intervallo temporale e che i coefficienti alpha siano complementari ai timestamp iniziale, centrale e finale.
4. Esportare e analizzare i frame MP4 risultanti; verificare separatamente il fade audio e la sincronizzazione.
5. Confrontare lo stesso caso in preview e su un dispositivo Android fisico prima di modificare il planner o abilitare la funzione.

Non è stata modificata la pipeline di produzione né rimosso alcun blocco del planner: la documentazione ufficiale conferma che un semplice collegamento dell'alpha non basta.

## Prototipo isolato crossfade Media3 — 14 dicembre 2026

Dopo la verifica delle API ufficiali è stato aggiunto un prototipo separato dalla pipeline di produzione:

- `EditorCrossfadePrototypePlan` valida una timeline visuale continua composta da almeno due clip, con overlap esattamente uguali alla durata di transizione dichiarata.
- Ogni clip viene rappresentata da una sequenza video indipendente; `EditedMediaItemSequence.Builder.addGap()` colloca la sequenza al timestamp della timeline.
- Le sequenze sono ordinate dalla clip più recente alla più vecchia, seguendo l'esempio ufficiale in cui il primo input è l'overlay superiore.
- I gap iniziali sono trattati come frame neri e ricevono alpha zero. Durante la dissolvenza, la clip entrante aumenta progressivamente l'alpha mentre quella uscente resta opaca sotto: è il blending source-over, che produce la miscela lineare senza applicare due alpha complementari.
- Il prototipo accetta soltanto tracce video/immagine e non realizza dissolvenze audio.

Riferimenti tecnici consultati:
- `EditedMediaItemSequence.Builder.addGap()`: https://developer.android.com/reference/androidx/media3/transformer/EditedMediaItemSequence.Builder
- `VideoCompositorSettings` e overlay per input/timestamp: https://developer.android.com/media/media3/transformer/videocompositorsettings
- Esempio di allineamento con gap e alpha compositing nel repository Media3: https://github.com/androidx/media/issues/2376

Sono stati aggiunti test unitari per alpha iniziale/intermedio/finale, trasparenza dei gap, overlap non corrispondenti, intervalli vuoti e transizioni entrata/uscita sovrapposte sulla stessa clip.

**Stato di verifica:** il codice del prototipo è isolato e non è collegato all'export o alla preview di produzione. I test unitari automatici sono in esecuzione sul branch. Non è ancora stato eseguito un export di fixture MP4, né un'analisi dei frame risultanti, né un test su dispositivo. La regola di blocco del planner di produzione resta invariata; il crossfade non è ancora una funzione disponibile nell'editor.


### Correzione test costruttore clip — 14 dicembre 2026

Il primo controllo CI sul prototipo ha compilato correttamente il codice Android principale, ma la compilazione dei test Kotlin si è fermata perché il test passava esplicitamente `null` al campo `EditorClip.transitionAfter`, che è non-null e dispone già del valore predefinito `fade`. Il test è stato corretto omettendo l'argomento opzionale non necessario. La correzione è nel commit `cda2d9d5a5a795ad828fff48ec5fa415806f4d6a`; il risultato CI sul nuovo commit deve ancora essere verificato. I test backend e runtime API del run precedente sono passati, ma non sostituiscono la nuova validazione Android.

## Verifica CI aggiornata — commit 79dc54b — 14 dicembre 2026

Sul commit `79dc54b543e4ba8d557a87aefe7646b843e95587` risultano completati con esito positivo tutti e cinque i workflow:
- Android fast checks (test unitari);
- SuperIA Android tests (test unitari e compilazione dei test strumentali);
- SuperIA Android validation (no APK);
- Backend tests;
- Cloudflare SuperIA API runtime tests.

La compilazione dei test strumentali Android è quindi riuscita sul commit verificato. Il workflow di validazione non ha generato APK e non è stato eseguito alcun deploy. Questi risultati confermano i controlli CI, ma non costituiscono un test di rendering: il prototipo crossfade resta isolato e non abilitato nell'export o nella preview di produzione.

**Prossimo passaggio obbligatorio:** predisporre fixture video sintetiche con frame riconoscibili, eseguire un export reale tramite il prototipo, estrarre e confrontare i frame prima/durante/dopo l'overlap e verificare separatamente sincronizzazione e audio. Successivamente serve un collaudo su dispositivo Android fisico e confronto preview/export. Fino a quel momento il planner di produzione deve continuare a bloccare le transizioni.

Nessun APK è stato generato; `main` non è stato modificato; la PR resta draft e non unita; il repository sorgente MagicIAedit resta conservato.
