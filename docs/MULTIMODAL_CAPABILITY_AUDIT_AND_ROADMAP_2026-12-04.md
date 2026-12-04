# SuperIA — audit multimodale e piano di integrazione

Aggiornato: 4 dicembre 2026  
Ambito: repository SuperIA, branch main. Questo piano non modifica i repository Editore Foto e Video IA o Imperium_Italia.

## Obiettivo prodotto

SuperIA deve diventare un'app Android unica che riunisce chat, strumenti AI e creazione/modifica di contenuti. Le funzionalità delle applicazioni esistenti vanno riprodotte come capacità equivalenti usando API, SDK e componenti leciti; non si copiano codice, marchi, asset o modelli proprietari. Un collegamento a un sito esterno non è considerato integrazione completata.

Vincoli:
- Gratuità per l'utente: nessuna carta, abbonamento, ricarica, addebito automatico o fallback a pagamento.
- Quote gratuite rispettate; hard-stop al limite. Nessun account multiplo, rotazione di chiavi o aggiramento dei limiti.
- Chiavi API solo sul backend, mai nell'APK.
- Preferire provider intercambiabili e API ufficiali; verificare termini, privacy, retention, quota e disponibilità prima di attivare ogni integrazione.
- Nessun APK intermedio durante lo sviluppo; build solo su richiesta esplicita.
- Conservare la chat approvata, evitando toolbar affollate: gli strumenti devono essere contestuali e ordinati.

## Audit del repository al 4 dicembre 2026

Verificato su main, HEAD `158932d1fd29e1e81f051fcd072b3323127451a9`.

### Capacità presenti
- Chat Android Compose con cronologia, contesto e trasporto online.
- Importazione di PDF, DOCX, TXT e CSV, estrazione testo e OCR PDF quando i dati lingua sono disponibili.
- Archivio documenti locale e contesto documentale per la chat.
- `RenderforestPanel.kt`: hub informativo con Intent ACTION_VIEW verso pagine Renderforest. Il codice dichiara espressamente che non esiste ancora un'integrazione API diretta e che crediti/piani dipendono dal servizio.
- UI principale con chat e menu secondario; evitare di aggiungere pulsanti sparsi alla toolbar.

### Mancanze verificate
- Manifest Android: al momento dichiara solo INTERNET; non ci sono permessi/capacità CameraX.
- Dipendenze Gradle: non risultano CameraX, Android Photo Picker dedicato, Media3 editor o SDK multimediali AI.
- Albero sorgenti: la sezione multimedia contiene solo RenderforestPanel.kt.
- Nessuna pipeline interna già presente per generazione immagini, generazione video, editing video, sintesi vocale o musica.
- Il client chat attuale non deve dichiarare di generare file multimediali se il provider selezionato restituisce solo testo.

## Catalogo funzionale di destinazione

### A. Immagini e fotografia
1. Acquisizione foto dalla fotocamera.
2. Importazione immagini da galleria/Photo Picker.
3. Anteprima, ritaglio, rotazione, ridimensionamento e compressione.
4. Analisi visiva e OCR con risposta in chat.
5. Generazione immagini da prompt.
6. Modifica guidata da prompt: sfondo, oggetti, luce, stile, restauro e miglioramento.
7. Esportazione nella cartella/area media di SuperIA e collegamento al messaggio/chat di origine.

### B. Video
1. Registrazione video e audio con fotocamera.
2. Importazione video dalla galleria.
3. Riproduzione e anteprima.
4. Montaggio locale: taglio, ritaglio, riordino clip, unione, proporzioni, volume e tracce.
5. Testo, sottotitoli, transizioni e sovrapposizioni.
6. Analisi video: estrazione fotogrammi e descrizione/riassunto.
7. Generazione video da testo/immagine e trasformazione video con provider che offrano API ufficiali e quota gratuita verificata.
8. Esportazione MP4 e riapertura del progetto.

### C. Audio e voce
Registrazione/importazione, trascrizione, riconoscimento parlato, sintesi vocale, doppiaggio/traduzione, sottotitoli, riduzione rumore e strumenti musicali solo se licenze e API lo consentono.

### D. Documenti e produttività
Estendere il supporto esistente con DOCX/PDF avanzati, fogli di calcolo, presentazioni, conversione, generazione documenti, estrazione tabelle e ricerca sul web con citazioni.

### E. Assistenti e strumenti
Ricerca web, memoria per progetto, strumenti di programmazione, analisi dati, traduzione, apprendimento, pianificazione e automazioni autorizzate.

## Architettura proposta

- Android: un selettore contestuale degli allegati/strumenti nella chat; Photo Picker per importare senza permessi ampi; CameraX per preview, foto e video; Media3 Transformer per operazioni di editing supportate; MediaStore/SAF per esportare e riaprire i file.
- Media workspace: ogni asset ha ID, tipo MIME, dimensioni, URI gestita, chat/progetto proprietario, stato di elaborazione e riferimento al file esportato. Cancellare una chat deve eliminare anche gli asset creati da SuperIA associati, nel rispetto delle autorizzazioni e dei file condivisi.
- Backend: API separate per capabilities, upload controllato, job asincroni, stato e download. Le credenziali provider rimangono server-side.
- Provider registry: capability per provider/modello (text, vision, image_generation, image_edit, video_understanding, video_generation, audio_transcription, text_to_speech), limiti, regione, licenza, privacy, quota e stato. Non assumere che un provider che supporta chat supporti anche immagini/video.
- Routing: seleziona solo provider verificati per la capability richiesta; fallback solo prima che il risultato sia iniziato e solo verso provider gratuiti autorizzati. Se quota esaurita, blocco e messaggio chiaro, senza upgrade o pagamento.
- Trasparenza: UI mostra quando una funzione è locale, cloud, in coda, non disponibile o limitata. Mai simulare un output generato.

## Sequenza di microfasi

1. M68 — Audit multimodale e specifica (questa fase): mappatura delle capacità esistenti, lacune e vincoli.
2. M69 — Modello dati Media Workspace, metadati, proprietà per chat e cancellazione.
3. M70 — Importazione foto/video/audio con Android Photo Picker e allegati nella chat.
4. M71 — Fotocamera CameraX: anteprima e acquisizione foto.
5. M72 — Registrazione video/audio con CameraX e permessi minimi.
6. M73 — Anteprima media, gestione URI, esportazione e ciclo di vita file.
7. M74 — Analisi immagini e OCR tramite provider vision verificati.
8. M75 — Generazione e modifica immagini, solo con endpoint e quote gratuite verificate.
9. M76 — Riproduzione e montaggio video locale con Media3.
10. M77 — Comprensione video, estrazione frame e riassunti.
11. M78 — Generazione video e trasformazione video: valutazione separata per ogni API, senza presumere che esista un piano gratuito utilizzabile.
12. M79 — Trascrizione, sintesi vocale, doppiaggio e sottotitoli.
13. M80 — Documenti, presentazioni, fogli di calcolo e conversioni.
14. M81 — Ricerca web, strumenti, automazioni e assistenti specializzati.
15. M82 — Registry provider/capabilities e router multimodale free-only.
16. M83 — UI unificata, accessibilità, errori, progressi e continuità con la chat.
17. M84 — Test unitari, integrazione, sicurezza, privacy, limiti, cancellazione e collaudo sul telefono.
18. M85 — Rilascio APK soltanto dopo esito positivo e su richiesta esplicita.

## Regole di accettazione per ogni capability
- Demo non basta: deve produrre o modificare davvero il file previsto.
- Test automatici e prova sul dispositivo reale dove applicabile.
- Provider verificato su documentazione ufficiale, termini e quota al momento dell'integrazione.
- Nessun segreto nell'app; upload con limiti di dimensione e MIME; gestione timeout, retry e cancellazione.
- Nessuna falsa dichiarazione di gratuità o disponibilità.
- Verificare che eliminazione chat/progetto elimini gli asset privati associati.
- Aggiornare questo piano e PHASE_TRACKER.md a ogni microfase completata.

## Fonti tecniche iniziali
- Android CameraX: https://developer.android.com/media/camera/camerax/architecture (Preview, ImageCapture, VideoCapture).
- Android Photo Picker: https://developer.android.com/training/data-storage/shared/photopicker
- Android Media3 Transformer: https://developer.android.com/media/media3/transformer
- Gemini API pricing/free tier: https://ai.google.dev/gemini-api/docs/pricing (verificare per singolo modello/capability; il piano free può usare i contenuti per migliorare i prodotti).
- Cloudflare Workers AI limits: https://developers.cloudflare.com/workers-ai/platform/limits/ (quote e limiti per task/modello; non equivale a generazione video gratuita).
- Google AI Studio: https://ai.google.dev/gemini-api/docs (API e modelli effettivamente disponibili).


## Estensione — compatibilità universale dei file (4 dicembre 2026)

La gestione documentale non si limiterà a PDF/DOCX/TXT/CSV. La matrice dettagliata, i requisiti di sicurezza, i formati aggiuntivi e le priorità F0–F10 sono specificati in [UNIVERSAL_FILE_COMPATIBILITY_SPEC_2026-12-04.md](UNIVERSAL_FILE_COMPATIBILITY_SPEC_2026-12-04.md).

La matrice comprende immagini raster/RAW, documenti ed ebook, formati Office, testo/markup/codice, fogli e presentazioni, audio/video/sottotitoli, archivi, email, database, dataset scientifici, GIS, CAD e modelli 3D. Si tratta di obiettivi da implementare e verificare, non di supporto già disponibile.

Nuove regole: rilevare il formato reale tramite MIME e magic bytes; non fidarsi dell'estensione; non eseguire macro, script o binari; proteggere da ZIP bomb, path traversal e parser bomb; conservare l'originale; conversioni solo in copie; isolare e cifrare per workspace; usare provider AI soltanto quando la capability è realmente supportata e la quota gratuita è verificata. In caso di errore o formato non disponibile, mostrare il limite senza inventare risultati.

Priorità successive: F1 fingerprinting/diagnostica; F2 formati testuali e codice; F3 Office Open XML; quindi formati OpenDocument/legacy, PDF/OCR multilingue, immagini RAW, audio/video, archivi/email/database e CAD/3D/GIS. Ogni adapter dovrà superare controlli licenza, sicurezza, dimensione APK, RAM, test e prova sul dispositivo. Nessun APK intermedio.
