# SuperIA — specifica Universal File Compatibility Engine

Data: 4 dicembre 2026  
Repository: `damianoavvocato-star/SuperIA`, branch `main`

## Obiettivo

Consentire all'utente di allegare alla chat il maggior numero possibile di formati e far sì che SuperIA sappia riconoscerli, conservarli in sicurezza, estrarne il contenuto o convertirli quando esiste una procedura affidabile, quindi passarli alla capability AI corretta. Il caricamento non deve mai essere confuso con l'effettiva comprensione AI del contenuto.

## Vincoli non negoziabili

- Nessun abbonamento, carta, ricarica, overage o fallback a pagamento.
- Preferire librerie open source con licenze compatibili; registrare nome, versione, licenza, dimensione e manutenzione di ogni dipendenza.
- Nessun eseguibile o macro lanciato automaticamente. Archivi e formati attivi vengono ispezionati senza esecuzione.
- Nessun file originale modificato o eliminato. Conversioni e risultati sono copie gestite da SuperIA.
- Isolamento per chat/workspace, cifratura a riposo e cancellazione solo degli asset privati posseduti dall'app.
- Limiti configurabili per dimensione, pagine, elementi, tempo, memoria e rapporto di decompressione; prevenzione ZIP bomb, path traversal, XML external entities, parser bombs e file polyglot.
- Verificare MIME reale e firma del contenuto (magic bytes) oltre all'estensione; rifiutare mismatch sospetti o gestirli in modalità quarantena.
- Non inviare dati a provider cloud senza una capability compatibile, informativa chiara e quota gratuita verificata.
- Se il parser non è disponibile o fallisce, mostrare un messaggio preciso; mai inventare di aver letto il file.
- Proteggere dati personali e metadati; non mostrare chiavi, token o percorsi privati nei log.

## Matrice dei formati da pianificare

### Immagini e fotografia
- Raster: JPG/JPEG, PNG, WEBP, GIF (frame selezionabili), BMP, TIFF/TIF, HEIC/HEIF, AVIF, ICO.
- Fotografia RAW: DNG, CR2/CR3, NEF, NRW, ARW, SRW, RAF, ORF, RW2, PEF.
- Grafica: SVG (sanitizzato), PSD (anteprima/livelli se possibile), AI/EPS solo tramite conversione sicura e non garantita.
- Metadati: EXIF, XMP, IPTC; rispettare orientamento e privacy GPS.

### Documenti, ebook e testo
- Office: DOCX, DOC, ODT, OTT, RTF, WPS; PDF, PDF/A, XPS, OXPS.
- Ebook: EPUB, FB2, MOBI, AZW/AZW3, CBZ, CBR, DJVU.
- Testo e markup: TXT, MD, MARKDOWN, RST, HTML/HTM, XHTML, XML, JSON, JSONL/NDJSON, YAML/YML, TOML, INI, CFG, CONF, LOG, PROPERTIES.
- Sottotitoli e trascrizioni: SRT, VTT, ASS, SSA, LRC.

### Fogli di calcolo e presentazioni
- Fogli: XLSX, XLS, XLSM (mai eseguire macro), XLSB, ODS, CSV, TSV, DIF, SYLK, NUMBERS.
- Presentazioni: PPTX, PPT, PPTM (mai eseguire macro), PPS/PPSX, POT/POTX, ODP, KEY.
- Estrarre testo, note, tabelle e formule dove la libreria lo consente; non promettere la ricostruzione perfetta del layout.

### Audio e video
- Audio: MP3, WAV, M4A, AAC, FLAC, ALAC, OGG, OPUS, WMA, AIFF, AMR, MID/MIDI.
- Video/container: MP4, M4V, MOV, MKV, AVI, WEBM, 3GP, MPEG/MPG, TS/MTS/M2TS, VOB, WMV, FLV.
- Playlist/metadata: M3U/M3U8 (solo parsing sicuro), CUE.
- Capability distinte: importazione, riproduzione, estrazione tracce, trascrizione, traduzione, sottotitoli, doppiaggio, montaggio locale e generazione; non dedurre che il supporto di un container implichi supporto di ogni codec.

### Archivi e pacchetti
- ZIP, 7Z, TAR, TAR.GZ/TGZ, GZ, BZ2, XZ, RAR, CAB, ISO.
- Elencare contenuti, estrarre solo elementi consentiti in directory privata temporanea, impedire path traversal e decompression bomb.
- APK/AAB/JAR/IPA: solo ispezione metadati e contenuto statico; mai installazione o esecuzione automatica.

### Email, dati e database
- Email: EML, MBOX, MSG; PST solo se si trova un parser affidabile e compatibile.
- Database: SQL, DB, SQLITE/SQLITE3, MDB/ACCDB solo tramite parser verificato.
- Dati scientifici: PARQUET, AVRO, ARROW, HDF5, MAT, FITS, NETCDF, DTA, SAV, SAS7BDAT, RDS/RData.
- GIS: GeoJSON, KML/KMZ, GPX, shapefile (insieme completo dei sidecar), GeoPackage.

### CAD, 3D e progetti creativi
- CAD: DXF, DWG (supporto condizionato da licenza/parser), STEP/STP, IGES/IGS, STL, OBJ, PLY, 3MF.
- 3D: FBX, GLTF/GLB, USD/USDZ, BLEND (solo se parser/preview disponibile; mai eseguire script incorporati).
- Progetti: sorgenti Android/Gradle, ZIP di repository, Unity, Unreal, web app e progetti multimediali; analisi statica, non esecuzione automatica.

### Codice e sviluppo
- Linguaggi: Kotlin, Java, JavaScript, TypeScript, Python, C, C++, C#, Go, Rust, Swift, Dart, PHP, Ruby, R, SQL, Shell, PowerShell.
- Configurazioni e infrastruttura: JSON, YAML, TOML, XML, INI, ENV (oscurare segreti), Dockerfile, Compose, Gradle, Maven, Terraform, Kubernetes YAML.
- Repository: ZIP/Git bundle e file diff/patch; rilevare credenziali e segreti prima di mostrare o inviare il contenuto a provider esterni.

## Architettura richiesta

1. **File Intake**: riceve URI da Android SAF/Photo Picker; usa streaming, limiti e cancellazione.
2. **File Fingerprinter**: nome, estensione, MIME dichiarato, MIME rilevato e magic bytes; produce un esito di confidenza.
3. **Capability Registry**: associa ogni formato alle operazioni realmente disponibili: preview, text extraction, OCR, transcription, translation, conversion, editing, AI vision, AI audio/video.
4. **Parser/Converter adapters**: un adapter isolato per ogni famiglia, con versioni/licenze e test di regressione.
5. **Workspace Asset Store**: conserva originali e copie derivate cifrate, con provenienza, hash, formato, dimensione, chat proprietaria e stato.
6. **AI handoff**: invia soltanto estratti o media necessari al provider che supporta quella specifica capability; applica limiti e consenso.
7. **Output manager**: salva risultati in nuovi file, conserva il collegamento al messaggio e consente anteprima/esportazione.
8. **Error taxonomy**: formato sconosciuto, contenuto danneggiato, password richiesta, codec mancante, dimensione eccessiva, parser non disponibile, quota cloud esaurita.

## Priorità di implementazione

- F0 — Specifica, inventario MIME/magic bytes, minacce e licenze.
- F1 — Riconoscimento formato e diagnostica; non fidarsi dell'estensione.
- F2 — Estensione estrazione testo: Markdown, HTML, XML, JSON, YAML, log, codice, sottotitoli e TSV.
- F3 — Office Open XML: DOCX, XLSX, PPTX; protezione da zip bomb e macro.
- F4 — ODT/ODS/ODP, RTF e formati legacy selezionati.
- F5 — PDF avanzati, OCR multilingue e PDF protetti con password fornita dall'utente.
- F6 — Immagini aggiuntive, HEIC/AVIF/TIFF e RAW con anteprime.
- F7 — Audio/video: container, codec, trascrizione, traduzione e doppiaggio.
- F8 — Archivi, email, database e dataset scientifici.
- F9 — CAD/3D/GIS e progetti software.
- F10 — Interfaccia unificata, test end-to-end e collaudo su dispositivo.

Le fasi possono essere suddivise in microfasi ancora più piccole. Non aggiungere dipendenze pesanti tutte insieme; ogni adapter deve essere valutato per licenza, dimensione APK, manutenzione, vulnerabilità e consumo RAM sul dispositivo di riferimento.

## Stato iniziale verificato

Al 4 dicembre 2026, `DocumentTextExtractor` accetta PDF, DOCX, TXT e CSV; PDF usa PDFBox e OCR Tesseract italiano condizionato dalla presenza dei dati lingua. `LocalDocumentRepository` conserva testo estratto cifrato per workspace. Foto/video e audio sono importati nel Media Workspace cifrato, ma l'importazione non equivale ancora ad analisi AI o anteprima completa. Il picker documenti è Android OpenDocument e non limita l'utente a una lista fissa di estensioni, ma l'estrattore rifiuta i formati non implementati.

Questa matrice è un obiettivo di compatibilità, non una dichiarazione che tutti i formati siano già supportati. Le estensioni proprietarie, cifrate, danneggiate o dipendenti da codec/licenze possono restare parziali o non supportate; SuperIA deve dichiararlo chiaramente.
