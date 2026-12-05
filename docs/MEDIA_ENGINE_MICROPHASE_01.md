# Motore multimediale Android — microfase 01

Data: 5 dicembre 2026  
Branch: `integration/magiciaedit-audit`

## Obiettivo

Rafforzare il contratto della composizione Media3 già implementata, impedendo anteprime/esportazioni con durata o intervalli sorgente incoerenti. Questa fase non introduce ancora un renderer multitraccia completo.

## Modifiche applicate

- `EditorCompositionPreviewPlan` calcola la durata resa dalla sequenza visiva attiva; le tracce mute/non renderizzate non allungano la durata.
- La traccia audio è rifiutata se supera la sequenza visiva, perché il renderer Media3 attuale non estende la sequenza visiva per coprirla.
- Sono rifiutati offset sorgente diversi da zero per immagini statiche: il supporto a ritaglio temporale di immagini non è implementato.
- Sono rilevati intervalli sorgente che eccedono il range rappresentabile da Long, senza lasciar fallire inaspettatamente la costruzione del piano.
- La firma degli asset usata per invalidare l'anteprima include workspace, MIME, dimensione, durata e stato di importazione: un file che passa da IMPORTING a READY provoca una nuova preparazione dell'anteprima.
- Aggiunti test unitari per audio più lungo del video, durata esclusa di tracce mute, offset immagini e overflow dell'intervallo sorgente.

## Limiti espliciti

La composizione attuale continua a supportare esclusivamente:
- una sequenza visiva continua, senza gap e senza sovrapposizioni;
- al massimo una sequenza audio continua, che inizi da zero e non superi la durata visiva;
- clip a velocità 1x, senza transizioni, keyframe, grading o testo.

Non sono ancora implementati:
- compositing di più tracce visive e livelli;
- gap e sovrapposizioni temporali;
- transizioni effettivamente renderizzate;
- velocità variabile e keyframe applicati;
- effetti e correzione colore;
- mix audio multitraccia, volumi/keyframe e dissolvenze;
- sottotitoli incorporati nel video;
- export MP4 per timeline arbitrarie.

## Verifica

I test sono stati aggiunti al progetto, ma la loro riuscita deve essere confermata dal workflow GitHub sul commit aggiornato. La compilazione dei test strumentali non equivale alla loro esecuzione su dispositivo fisico. Nessun APK viene generato da questa microfase.

## Prossimo passo

Scegliere e implementare un renderer a segmenti per timeline arbitrarie: compositing visivo per intervalli temporali, poi audio mixer sincronizzato. Prima di dichiararlo pronto, servono test con media campione e verifica Android reale.

- Prima di decrittare i media per la preview, il preflight ora verifica che ogni ID asset sia univoco, che tutti i file siano READY e che appartengano allo stesso workspace chat. Gli asset non validi vengono rifiutati prima della creazione di copie temporanee in chiaro.
