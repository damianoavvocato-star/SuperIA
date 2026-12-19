# Multimedia microphase 08 — compositing multitraccia reale in esportazione

## Obiettivo

Superare il limite dell'esportatore che accettava una sola traccia visiva e al massimo una traccia audio, utilizzando le sequenze indipendenti di Media3 Transformer.

## Implementazione

- Aggiunto `EditorMultiTrackCompositionPlan`: classifica le tracce dai tipi effettivi delle clip, ignora quelle silenziate e valida l'intera timeline prima di creare file temporanei in chiaro.
- Aggiunto `buildMultiTrackMedia3Composition`: crea una sequenza Media3 per ogni traccia attiva. Le tracce visive sono indipendenti e possono sovrapporsi; le tracce audio indipendenti vengono fornite al mixer della composizione.
- Aggiornato `EditorCompositionExporter` per utilizzare il nuovo piano e il compositing multi-sequenza.
- Aggiunti test unitari per due livelli visivi sovrapposti, due tracce audio, tracce silenziate, intervalli vuoti, sovrapposizioni nella stessa traccia, audio oltre la durata visiva, livelli testo, tipi misti ed effetti non supportati.

## Limiti dichiarati

Questa fase abilita il compositing multitraccia **nell'esportazione MP4**, non certifica ancora l'anteprima multitraccia in tempo reale. La preview esistente resta limitata a una sequenza visiva e una audio.

Per evitare output falsi o incompleti, il piano rifiuta ancora:
- intervalli vuoti all'interno di una traccia;
- clip sovrapposte sulla stessa traccia (le sovrapposizioni tra tracce distinte sono ammesse);
- audio più lungo della durata visiva;
- livelli di testo, transizioni, velocità diverse da 1x, keyframe e color grading;
- ritaglio temporale di fotografie.

Le tracce devono iniziare da zero e avere clip contigue. La composizione usa le sequenze Media3; non implementa dissolvenze incrociate. L'esportazione va confermata dalla CI e successivamente su dispositivo Android reale. Nessun APK è stato generato in questa fase.

## Verifica

I test automatici per questa microfase sono stati aggiunti ma devono ancora essere eseguiti dalla CI sul commit che contiene l'intera modifica.
