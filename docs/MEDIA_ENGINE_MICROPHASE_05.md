# SuperIA — microfase media 05: clock dei frame CFR

Data: 5 dicembre 2026  
Branch: `integration/magiciaedit-audit`

## Implementazione

Aggiunto `EditorFrameClock`, un generatore lazy dei timestamp per una timeline a frame rate costante (CFR):
- usa il frame index per calcolare ogni timestamp, evitando l'accumulo di arrotondamenti;
- include il frame parziale finale quando la durata non è un multiplo esatto del frame rate;
- non alloca in memoria un array di timestamp proporzionale alla durata;
- valida frame rate (1–120 fps), durata, indici e overflow aritmetici.

Il clock è una base deterministica per un futuro renderer che campiona le istruzioni della timeline a ogni frame. Non decodifica né compone immagini, non miscela audio e non esporta MP4.

## Test

Coperti 30 fps senza deriva, frame finale parziale, durata zero, frame rate e indice non validi, overflow. La conferma della CI è in corso sul commit successivo.
