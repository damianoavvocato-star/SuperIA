# Microfase 57 — cancellazione corretta dello streaming anonimo (3 dicembre 2026)

## Modifica
- Nel client Android AI Horde, la cancellazione durante la lettura del catalogo modelli o dello stream SSE può causare una IOException/EOF perché la connessione HTTP viene chiusa per sbloccare la lettura.
- Ora il client controlla lo stato della coroutine e converte tali eccezioni in `CancellationException` quando la coroutine è stata effettivamente annullata.
- Gli errori reali del provider, se la coroutine è ancora attiva, continuano a essere propagati come errori e non vengono mascherati.
- Nessun retry automatico, nessun account/IP rotante e nessun fallback a pagamento.

## Verifiche CI sul commit
Commit: `7479fd6d877c6e60dafebab867c40f264041ff4d`

- SuperIA Android tests — run `47189280889`: **success**.
- Android fast checks — run `47189281433`: **success**.
- Backend tests — run `47189280976`: **success**.

## Contesto conversazionale
I test Android esistenti verificano già che `buildMessages` mantenga i ruoli user/assistant come turni distinti e includa il nuovo messaggio, e che il payload AI Horde invii l'intera lista di messaggi con `context_fit=truncate_oldest`. Questo dimostra la costruzione del contesto lato client, non prova una nuova inferenza live.

## Gate ancora aperti
- Verifica end-to-end di due risposte AI consecutive sul dispositivo e conferma che la seconda risposta ricordi il primo turno.
- Verifica fisica di copia/selezione del testo e del recupero con “Continua”.
- Backend di produzione non configurato/pubblicato; nessun provider server-side aggiuntivo attivo.
- Nessun APK creato o distribuito.

## Vincoli mantenuti
UI approvata invariata; nessun account obbligatorio; nessun metodo di pagamento; nessun APK fino al superamento dei test chat e alla decisione dell'utente.
