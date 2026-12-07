# Esportazione di immagini allegate in PDF e DOCX — 7 dicembre 2026

## Comportamento aggiunto

- Quando l'utente salva una risposta della chat in PDF o DOCX, SuperIA consulta gli asset multimediali già importati nel progetto chat attivo.
- Vengono selezionate solo immagini PNG e JPEG nello stato READY, appartenenti allo stesso workspace.
- Le copie cifrate vengono lette tramite `MediaWorkspaceRepository.openDecrypted`; gli URI originali e i file originali sul dispositivo non vengono modificati o cancellati.
- Sono incluse al massimo 10 immagini, con limite di 12 MB per immagine e 32 MB complessivi.
- Il PDF inserisce le immagini in pagine successive al testo, ridimensionandole per rientrare nella pagina.
- Il DOCX incorpora i byte in `word/media`, genera i disegni DrawingML inline e aggiunge le relazioni Open XML e i tipi MIME necessari.

## Formati e limiti

Per questa prima integrazione sono supportate solo immagini JPEG e PNG. Video, audio, GIF, HEIC e altri formati restano nell'archivio privato e non vengono incorporati nel documento. Non vengono ancora inserite immagini nel punto esatto del testo: sono aggiunte dopo il corpo testuale.

## Verifiche

È stato aggiunto un test Android strumentato che genera un PNG e verifica che il DOCX contenga il file immagine, il riferimento DrawingML e la relazione corretta. Sono inoltre presenti test JVM per il rifiuto dei MIME non supportati.

I workflow CI del commit corrente devono ancora terminare; nessun APK è stato generato. Il lavoro resta sul branch `integration/magiciaedit-audit`, senza modifiche a `main`.
