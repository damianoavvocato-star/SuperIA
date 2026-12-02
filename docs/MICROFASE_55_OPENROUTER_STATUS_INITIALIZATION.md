# Microfase 55 — inizializzazione sicura dello stato OpenRouter

Data: 2 dicembre 2026

## Problema individuato
Il pannello Android verifica lo stato OpenRouter appena viene aperto. Se il dispositivo non aveva mai avviato il collegamento, la tabella del vault poteva non esistere ancora e l'endpoint di stato restituiva un errore invece di indicare correttamente "non collegato".

## Correzione
- Gli endpoint autenticati di stato e disconnessione inizializzano ora il deposito credenziali prima di leggerlo o cancellarlo.
- La creazione della tabella non richiede una credenziale OpenRouter e non crea account né chiavi.
- Aggiunto test API che verifica che lo stato iniziale, prima di qualsiasi avvio OAuth, restituisca `connected: false` e `free_models_only: true`.

## Commit
- Correzione backend: `a03d08483127a9beda33e41c2569814377a92728`
- Test: `437773ed3a420a993c0c1632124e053888179e73`

## Verifiche
- Prima di questa microfase: Android CI, backend CI e Worker runtime CI erano completati con successo (run Android `46917746148`, backend `46917932099`, Worker `46917923693`).
- Per questa correzione, backend run `46918416626` e Worker run `46918416527` risultavano ancora in corso all'ultimo controllo; non vengono dichiarati verdi.

## Limiti
Il backend non è pubblicato e non esiste ancora un callback HTTPS reale configurato. Nessun account OpenRouter collegato, nessuna inferenza live, nessuna APK.
