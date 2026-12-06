# SuperIA — microfase media 04: normalizzazione MIME

Data: 5 dicembre 2026  
Branch: `integration/magiciaedit-audit`

## Modifica

Aggiunto `normalizeEditorMimeType`, che normalizza i MIME type in modo coerente:
- converte il tipo in minuscolo usando Locale.ROOT;
- rimuove spazi iniziali/finali;
- ignora i parametri facoltativi dopo il punto e virgola.

La preview Media3 e l'esportatore MP4 usano ora lo stesso normalizzatore per verificare i tipi video, immagine e audio. Prima, la preview convertiva in minuscolo mentre l'esportatore confrontava il valore originale: un file con MIME scritto come `Video/MP4` o con parametri poteva quindi essere accettato da un percorso e rifiutato dall'altro.

## Test

Aggiunti test unitari per maiuscole/minuscole, spazi, parametri MIME e input vuoto. La conferma finale dipende dalla nuova esecuzione CI sul commit che contiene queste modifiche.

## Limiti

La normalizzazione riguarda solo i metadati MIME: non aggiunge codec, decoder o formati non supportati da Media3/dispositivo e non trasforma l'attuale esportatore a traccia singola in un renderer multitraccia.
