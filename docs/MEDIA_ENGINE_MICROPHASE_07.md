# Microfase media 07 — preflight unificato degli asset

Data: 5 dicembre 2026

## Obiettivo

Evitare che anteprima ed esportazione applichino regole diverse ai file sorgente. Tutti gli asset referenziati dalla timeline devono essere validati prima di decifrare copie temporanee o avviare Media3.

## Modifiche

- Aggiunto `EditorMediaAssetPreflight`, un validatore Kotlin condiviso da anteprima e MP4 exporter.
- Per ogni clip verifica che esista esattamente un asset con l'ID richiesto.
- Rifiuta asset non nello stato `READY`, MIME type incompatibili, sorgenti immagine con offset non nullo e tagli oltre la durata nota.
- Verifica che tutti gli asset appartengano allo stesso workspace/chat.
- Restituisce una mappa clip → asset, così la costruzione della composizione non ripete ricerche ambigue.
- Preview e exporter eseguono il preflight prima della decifratura temporanea; la costruzione della composizione riutilizza la stessa validazione.
- Aggiunti test unitari per risorsa mancante/duplicata, stato non pronto, MIME errato, workspace misti, tagli fuori durata e offset immagine.

## Limiti non risolti

Questa microfase migliora coerenza e sicurezza dei dati in ingresso, ma non amplia il renderer. Media3 supporta ancora solo il sottoinsieme dichiarato: una sequenza visiva continua (video/foto) e al massimo una sequenza audio continua. Non sono ancora implementati compositing multitraccia, gap visivi, sovrapposizioni, transizioni, keyframe applicati, grading, testo, mixing multitraccia o export arbitrario. Non è stata eseguita una prova su telefono e non è stato creato alcun APK.

## Verifica

I test CI devono essere controllati sul commit finale che include anche questo documento e gli aggiornamenti dell'inventario. I risultati di commit precedenti non vengono riutilizzati come prova del commit finale.
