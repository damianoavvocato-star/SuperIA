# Verifica limiti risposta streaming — 29 novembre 2026

## Protezione backend 128 KiB

- Commit applicativo: `838ad73dde5a3f2f8eb733176805ead20fc7ffb6`.
- Il backend conta i byte UTF-8 cumulativi dei delta del provider e interrompe lo stream oltre 128 KiB, prima di aggiungere il frammento eccedente alla risposta accumulata.
- Il limite si applica ai byte codificati, non al numero di caratteri Unicode.
- Il test di regressione iniziale è stato corretto per verificare il tipo di errore sanitizzato, senza richiedere che il dettaglio interno del limite venga esposto al client.
- Commit di test: `8b04d78eac78f1dc01b08957524f164b30dc1077`.
- Backend CI run `46312016416`: **SUCCESS**, job `test` completato.

## Test aggiuntivi sui confini UTF-8

- Commit: `8e69d5733057bfc14bc2a20c855c7c76b62b9e44`.
- Aggiunti test per accettare una risposta esattamente pari a 128 KiB e rifiutare un testo multibyte che resta sotto il limite in caratteri ma lo supera in byte UTF-8.
- Backend CI run `46315483126` sul commit `8e69d5733057bfc14bc2a20c855c7c76b62b9e44`: **SUCCESS**; job `test` completato con successo.
- Nessun APK generato. Nessun provider, account, hosting o database esterno attivato.
- Questi test verificano il confine del limite nel backend; non sostituiscono il collaudo con provider reale o su dispositivo Android.
