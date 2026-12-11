# Piano di migrazione completa MagicIAedit → SuperIA

Data verifica: 11 dicembre 2026

## Obiettivo e regole

Trasferire in SuperIA le funzionalità effettivamente implementate del progetto **Editore Foto e Video IA / MagicIAedit**, mantenendo una sola app Android e una sola esperienza chat-first. Il repository sorgente resterà disponibile come riferimento fino al completamento della migrazione e della verifica finale.

- Repository sorgente: `damianoavvocato-star/editore-foto-video-ia`
- Branch sorgente esaminato: `feature/magiciaedit-cloud-foundation`
- HEAD sorgente esaminato: `c76957b96e7558e65113937f0748af0cf0b6605b`
- Repository destinazione: `damianoavvocato-star/SuperIA`
- Branch destinazione: `integration/magiciaedit-audit`
- HEAD destinazione di partenza: `6e3e7bc7e751fe6aeef064bdbf8c88d005f7cd4e`

Non modificare `main`, non unire PR e non cancellare il repository sorgente senza autorizzazione esplicita e senza il superamento dei criteri finali. Non generare APK prima che il percorso di migrazione sia implementato e verificato.

## Risultato dell'audit iniziale

Il repository sorgente non è un semplice prototipo grafico: contiene un'app Flutter, un backend Python/FastAPI, rendering FFmpeg, gestione di asset e job, modelli di progetto, timeline, operazioni di editing, orchestrazione AI, account e servizi Studio.

La branch `feature/magiciaedit-cloud-foundation` risulta 894 commit avanti e 0 indietro rispetto a `main`. La branch è quindi la sorgente di riferimento per l'audit, non il vecchio contenuto di `main`.

Nel repository sorgente non è stato trovato un file `LICENSE` alla radice. Prima di riutilizzare codice o dipendenze di terze parti vanno verificati titolarità, licenze e obblighi di attribuzione. Le dipendenze Flutter/Python non diventano automaticamente parte di SuperIA.

## Matrice iniziale di migrazione

| Area | Sorgente MagicIAedit | Stato rilevato in SuperIA | Lavoro necessario |
|---|---|---|---|
| Import immagini/video/audio | Flutter file picker e archivio progetti/media | Import tramite selettore Android e archivio cifrato per chat già presenti | Completare MIME, formati, dimensioni, gestione errori e apertura file dalla chat |
| Modello progetto e timeline | Progetto JSON, tracce, clip, keyframe e proprietà colore | Modello Kotlin, timeline e pianificazione segmenti presenti | Confrontare gli schemi, portare le proprietà mancanti e garantire migrazione/compatibilità |
| Editing non distruttivo | Spostamento, trim, split, duplicazione, eliminazione, velocità, mute/lock, transizioni e keyframe | Operazioni e UI native parziali | Completare tutte le operazioni, undo/redo e interazione touch |
| Preview | Preview Flutter/video e timeline | Preview Media3 presente ma con limiti documentati | Preview multitraccia sincronizzata, sovrapposizioni, gap, effetti e transizioni |
| Export/render | Backend FFmpeg con video, immagini, overlay, testo, transizioni e tracce audio | Export Media3 MP4 multitraccia iniziale | Colmare i limiti: timeline arbitrarie, transizioni, keyframe, grading, testo, mix audio, codec e cancellazione |
| MagicIAedit (piano AI) | Analisi visiva e piano JSON per montaggio, con campionamento di fotogrammi | Router creativo e contesto immagini chat presenti; provider multimediale reale non dimostrato | Collegare proposta AI al progetto, validare piano, mostrare anteprima e chiedere conferma prima di applicare |
| Miglioramento foto/video e strumenti AI | Contratti e orchestrazione job; provider cloud configurabile | Catalogo provider e instradamento parziale | Distinguere API reali da link web; attivare solo API gratuite verificate e senza carta/upgrade automatico |
| Sottotitoli | Strutture e funzioni previste nel progetto | Import/export SRT/VTT presente | Generazione automatica, sincronizzazione, stile e rendering incorporato ancora da completare |
| Audio e voce | Import e mix audio; pipeline speech job nel backend | Import e tracce audio di base | Mix multitraccia, fade/gain e sincronizzazione; ASR/TTS/traduzione solo con provider verificati |
| Job, upload, download e cloud | API FastAPI con upload, ownership, job persistenti e output | Archivio locale cifrato e backend Cloudflare per chat/provider | Progettare un servizio compatibile con l'hosting scelto; Cloudflare Worker non va trattato come host FFmpeg |
| Studio, team, MagicLink | Dashboard e moduli backend/client; alcune capacità dichiarate pianificate | Alcuni strumenti e pannelli SuperIA già esistono | Migrare solo flussi realmente funzionanti; non presentare funzioni pianificate come operative |
| Account, Premium, crediti e referral | Implementazioni account/entitlement/crediti e UI | SuperIA usa un modello di accesso differente | Audit separato: non introdurre abbonamenti o addebiti; riutilizzare solo sicurezza/ownership utili e compatibili |

## Limiti già dichiarati dalla sorgente

La documentazione e il codice sorgente dichiarano che:
- il backend FFmpeg esegue rendering di base, ma l'integrazione Flutter ↔ backend non è verificata end-to-end;
- il provider MagicIAedit non è configurato: richiede `MAGICIA_API_BASE_URL`, `MAGICIA_MODEL` e `MAGICIA_API_KEY` server-side e risponde indisponibile se mancano;
- l'AI corrente propone un piano di montaggio su immagini e fotogrammi campionati, non esegue da sola l'intero montaggio né comprende l'audio;
- traduzione video, ASR, doppiaggio/TTS, diarizzazione, lip-sync e OCR temporale non risultano pipeline operative verificate;
- Studio, avatar, document-to-video, batch multilingua e varie funzioni avanzate sono pianificate o parziali, non vanno conteggiate come già realizzate.

## Architettura di destinazione

- SuperIA resta un'app Android nativa Kotlin/Compose: non aggiungere una seconda app Flutter né duplicare il sistema di chat.
- L'utente deve poter chiedere in chat di modificare una foto/video; il router propone l'apertura degli strumenti di editor quando servono controlli precisi.
- Foto, video, audio e documenti restano collegati al workspace/chat e all'archivio cifrato già presente.
- Le proposte AI devono essere revisionabili: nessuna modifica distruttiva o esportazione automatica senza conferma.
- Le operazioni di editing tradizionali devono funzionare senza API AI e senza abbonamenti.
- Le API AI esterne possono essere instradate automaticamente solo dopo verifica documentata di prezzo zero, assenza di metodo di pagamento, hard stop, privacy e limiti. Un piano gratuito del sito web non equivale a un'API gratuita.
- Il rendering deve essere implementabile e testabile con le risorse Android supportate. Un servizio Cloudflare Worker non può essere considerato un sostituto diretto del processo FFmpeg senza un'architettura di rendering esterna verificata.

## Fasi operative

1. **Inventario e contratti** — completare il confronto file-per-file, identificare schemi JSON, API, limiti, dipendenze e licenze; stabilire i confini tra codice riutilizzabile, porting Kotlin e funzioni solo pianificate.
2. **Progetto e media** — completare modello progetto, import, archivio cifrato, compatibilità, autosalvataggio e gestione workspace.
3. **Editing e UI** — completare timeline touch, clip/tracce, trim, split, move, duplicazione, eliminazione, velocità, keyframe, colore, testo e undo/redo.
4. **Preview e rendering** — realizzare un percorso completo su file reali; preview sincronizzata e export con multitraccia, transizioni, overlay, audio, sottotitoli, cancellazione e pulizia sicura.
5. **AI creativa e servizi** — integrare il flusso di proposta MagicIAedit e le sole capacità AI/API realmente disponibili; mantenere chiara la distinzione tra API, app web esterne e funzioni non implementate.
6. **QA e consolidamento** — unit test, test strumentali, test backend, file di riferimento, formati e prestazioni su Realme C75; controllo privacy, storage, crash e compatibilità APK.

## Criteri per considerare completata la migrazione

- Ogni funzionalità effettivamente implementata nella sorgente è mappata a una funzione SuperIA, a una decisione motivata di esclusione oppure a un limite documentato.
- Nessun pulsante o flusso viene presentato come operativo se è solo una bozza o una roadmap.
- Import, salvataggio, riapertura, modifica, preview, export e condivisione funzionano end-to-end con foto, video e audio di prova.
- Le funzioni AI indicano provider, limiti e disponibilità; non consumano servizi a pagamento e non richiedono upgrade automatici.
- I test automatici e strumentali richiesti sono verdi; la prova manuale sul dispositivo è completata.
- La cronologia e il codice sorgente sono conservati in SuperIA e in un backup verificato prima di qualsiasi eliminazione.

## Aggiornamento verifica 11 dicembre 2026 — commit 159f7e4

- HEAD del branch di migrazione: `159f7e440b5db32435ac1b7e4df208d691ab5220`.
- PR #1 resta aperta e in bozza; nessun merge su `main`.
- I cinque workflow associati alla PR sul commit corrente risultano completati con esito `success`: Backend tests, SuperIA Android validation (no APK), Cloudflare SuperIA API runtime tests, Android fast checks e SuperIA Android tests.
- La CI Android esegue test JVM e compilazione dei test strumentali; non equivale all'esecuzione dei test strumentali su emulatore o dispositivo fisico.
- Nessun APK è stato generato.
- Il renderer Media3 attuale supporta sequenze per traccia con compositing/mix delle sequenze, ma il planner rifiuta ancora gap interni alle tracce, transizioni, velocità diverse da 1x, keyframe, grading colore e livelli testo. La presenza delle istruzioni temporali per questi effetti non significa che siano applicate dal renderer.
- Il test d'importazione MagicIAedit verifica la mappatura di sorgenti legacy verso asset cifrati SuperIA e rifiuta progetti con sorgenti non importate.
- La branch sorgente di riferimento resta `feature/magiciaedit-cloud-foundation`, HEAD `c76957b96e7558e65113937f0748af0cf0b6605b`. Il repository sorgente non ha una licenza dichiarata nei metadati GitHub e non va cancellato.

## Prossimo blocco tecnico obbligatorio

1. Rendere il rendering realmente coerente con il piano temporale: transizioni tra clip, velocità, keyframe/trasformazioni, color grading e testo devono essere applicati all'output, non soltanto memorizzati.
2. Gestire gap e sovrapposizioni in una stessa traccia, mantenendo sincronizzazione tra tracce video e audio.
3. Aggiungere test con media campione che confrontino durata, dimensioni, tracce, sincronizzazione e frame di output.
4. Verificare su dispositivo Android reale prestazioni, memoria, annullamento, file temporanei e pulizia.
5. Solo dopo, passare alla parità AI creativa e alla verifica end-to-end importazione → modifica → anteprima → export → condivisione.

## Stato

**Migrazione NON completata.** L'audit iniziale è avviato; SuperIA possiede già una base nativa di archivio multimediale, timeline e export Media3, ma il renderer non supporta ancora tutte le operazioni del progetto sorgente. Nessun APK è stato creato e il repository sorgente non è stato modificato né cancellato.
