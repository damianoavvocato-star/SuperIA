# SuperIA — microfase media 06: classificazione robusta delle tracce

Data: 5 dicembre 2026  
Branch: `integration/magiciaedit-audit`

## Problema corretto

Il piano della preview Media3 classificava le tracce usando soltanto `EditorTrack.kind`. Questo campo descrive l'etichetta della traccia, ma può non corrispondere al contenuto reale dopo importazioni o spostamenti di clip. Una traccia etichettata come immagine poteva contenere una foto valida ma non essere riconosciuta come traccia visiva; analogamente una traccia etichettata video poteva contenere una clip audio valida che non veniva rilevata.

## Modifica

`EditorCompositionPreviewPlan` individua ora:
- tracce visive in base alla presenza di clip `VIDEO` o `IMAGE`;
- tracce audio in base alla presenza di clip `AUDIO`;
- tracce mute escluse come prima.

La validazione continua a rifiutare una traccia mista incompatibile: il cambiamento corregge la classificazione, non autorizza contenuti eterogenei a essere renderizzati silenziosamente.

## Test

Aggiunto `classifiesTracksByClipMediaKindRatherThanTrackLabel`: una traccia foto etichettata IMAGE e una traccia audio etichettata VIDEO vengono riconosciute dal contenuto effettivo. Gli altri test continuano a coprire gap, overlap, transizioni, velocità, offset e overflow.

## Limiti

La preview e l'export Media3 continuano a supportare soltanto il sottoinsieme dichiarato nel piano: una sequenza visiva continua e al massimo una sequenza audio continua. Questa microfase non aggiunge compositing multitraccia, transizioni effettive, mixing audio o rendering GPU. CI e prova su dispositivo vanno verificati separatamente.
