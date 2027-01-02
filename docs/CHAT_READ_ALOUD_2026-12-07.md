# Lettura vocale direttamente nella chat — 7 dicembre 2026

## Comportamento aggiunto

- Ogni risposta di SuperIA mostra il comando **Ascolta** quando il motore vocale Android è pronto.
- Premendo **Ascolta**, il testo della risposta viene letto in italiano tramite Android TextToSpeech; il comando diventa **Ferma** durante la riproduzione.
- Se il messaggio dell'utente chiede esplicitamente di leggere ad alta voce (frasi italiane e inglesi riconosciute), la risposta viene letta automaticamente al termine della generazione.
- Le risposte lunghe vengono suddivise in segmenti da massimo 3.500 caratteri, senza tagliare le parole.
- La lettura viene fermata quando si cambia conversazione o quando si preme Ferma.
- I blocchi di codice sono annunciati brevemente invece di leggere simboli e sorgente grezza; i collegamenti vengono ridotti a etichette/link.

## Privacy e costo

Questa prima funzione usa il motore TextToSpeech già disponibile sul dispositivo Android: non invia il testo a Fish Audio, non richiede un account esterno e non introduce chiamate API o costi server. La disponibilità e la qualità della voce italiana dipendono dal motore e dai pacchetti vocali installati sul telefono.

Il manifest dichiara la visibilità del servizio Android TTS per i dispositivi che applicano la package visibility di Android 11 o successive.

## Distinzione da Fish Audio

L'adapter Fish Audio resta una funzione backend separata e disabilitata fino alla verifica dell'accesso API senza carta e senza rischio di addebiti. La lettura Android non è un'integrazione Fish Audio e non viene presentata come tale. La trascrizione e il doppiaggio sincronizzato dei video non sono inclusi in questa fase.

## Test

- ChatSpeechTextTest: rilevamento dei comandi di lettura in italiano/inglese, pulizia Markdown, segmentazione, gestione di token lunghi e input vuoto.
- I test unitari non simulano un motore TTS reale né sostituiscono la prova sul dispositivo Android.

## Verifica CI — 7 dicembre 2026

Dopo la correzione della spaziatura prima della punteggiatura nella pulizia Markdown, tutti e cinque i workflow associati al commit `ca05752e01ba78b4412dbf46c6494d4a5c82f91c` sono terminati con esito positivo:

- SuperIA Android tests
- Android fast checks
- SuperIA Android validation (no APK)
- Backend tests
- Cloudflare SuperIA API runtime tests

Questi risultati confermano la compilazione/validazione automatica e i test previsti dalla CI. Non sostituiscono ancora la verifica della riproduzione vocale su un telefono Android reale.
