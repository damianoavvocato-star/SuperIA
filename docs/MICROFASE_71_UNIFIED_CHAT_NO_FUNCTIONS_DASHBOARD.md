# Microfase 71 — chat unica, rimozione dashboard Funzioni

Data: 4 dicembre 2026

## Richiesta
La schermata Android mostrava una pagina separata “SuperIA · Funzioni” con importazione documenti, dizionario OCR, dati dispositivo, collegamento tra telefoni, pannello provider, Renderforest e riepilogo moduli. La chat mostrava inoltre un secondo header interno, causando due intestazioni/menu sovrapposti rispetto alla schermata desiderata.

## Modifica applicata
- MainActivity ora apre direttamente AssistantChatPanel a schermo intero.
- Rimossa dalla navigazione principale la pagina separata “Funzioni”.
- Rimossi dalla schermata iniziale i pannelli separati Documenti, dispositivo, pairing QR, OpenRouter, Renderforest e riepilogo moduli.
- Rimossa l'intestazione esterna duplicata: resta l'intestazione gestita dalla chat.
- Nessun nuovo pulsante permanente aggiunto.
- L'importazione documenti resta accessibile dal pulsante + già presente nella chat; la selezione foto/video/audio resta nello stesso menu allegati.
- Non sono stati cancellati i repository, le classi di elaborazione documenti/media o i dati delle chat: è stata rimossa la pagina separata, non le capacità sottostanti.

## Limiti e verifiche
- Modifica sorgente salvata su main nel commit `ac5a80ed71d2d941a799f8adf2e582d3d9b57146`.
- La compilazione Android e i test CI devono ancora essere eseguiti/controllati sul commit.
- Non è stato generato alcun APK.
- Il pannello OpenRouter non è più visibile nella pagina Funzioni rimossa; un punto di accesso adeguato alle impostazioni provider andrà progettato nella chat/menu solo se necessario, senza ripristinare una dashboard ingombrante.
