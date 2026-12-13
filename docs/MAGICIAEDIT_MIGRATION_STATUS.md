# MagicIAedit → SuperIA: verifica di migrazione

Aggiornato: 13 dicembre 2026  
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
| Testo e sottotitoli | modelli/progetti e test overlay | Parziale: codec SRT/VTT e cue conservate nel progetto; nessun burn-in | Overlay temporizzati nell'export, stili/posizionamento, sincronizzazione e verifica MP4 |
| AI media | `lib/services/ai_processing_service.dart` | Non integrata come pipeline editor completa | Provider reali gratuiti, limiti, privacy/consenso, upload e risultati |
| Export settings/formati | `lib/models/export_settings.dart`, pannello export | Parziale | Codec/contenitori supportati realmente e test su device |
| Cloud/remote export | `remote_export_panel.dart`, backend/worker | Non portato come servizio render equivalente | Architettura hosting, storage, sicurezza, costi e policy gratuita |

## Cosa è già presente in SuperIA

- Modello editor nativo Kotlin e codec del progetto.
- Timeline, risoluzione dei clip e istruzioni/schedule di rendering.
- Anteprima Media3 e composizione/export multi-sequenza.
- Velocità clip video/audio, keyframe di trasformazione e opacità nell'export.
- Color grading base nell'export Media3: luminosità, contrasto, saturazione, temperatura e tinta. Le regolazioni alte luci/ombre restano bloccate dal planner.
- Codec SRT/VTT, cue conservate nel progetto e gestione degli asset multimediali; i sottotitoli non sono ancora impressi nel video.
- Test unitari per planner, timeline, keyframe, preflight e conversione matematica dei controlli colore.

## Blocchi che impediscono di dichiarare completata la migrazione

1. Il planner Media3 rifiuta ancora le transizioni: i progressi di transizione nella timeline sono soltanto istruzioni matematiche, non un effetto renderizzato.
2. Il planner accetta soltanto il sottoinsieme di color grading base descritto sopra; alte luci/ombre e testo sono ancora esclusi dall'export. Il burn-in dei sottotitoli e il mix audio completo con automazioni di volume non sono ancora dimostrati.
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
