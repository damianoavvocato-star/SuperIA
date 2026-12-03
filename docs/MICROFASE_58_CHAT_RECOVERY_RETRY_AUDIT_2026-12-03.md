# Microfase 58 — audit recupero conversazione e retry — 3 dicembre 2026

## Ambito
Revisione statica del percorso Android in `AssistantChatPanel.kt`, della persistenza cifrata in `ChatHistoryStore.kt`, dei test JVM di validazione e del test strumentato di riavvio processo.

## Verifiche
- Prima dell'invio viene creato un UUID stabile per la richiesta e il messaggio utente viene persistito come `pending`.
- Il payload completo (cronologia, memoria e contesto documenti applicabile) viene congelato nel messaggio pendente e salvato cifrato **prima** dell'apertura dello stream di rete.
- Il retry riusa l'UUID e il payload già congelato. Per le vecchie richieste prive di UUID viene generato un identificativo valido e poi persistito.
- La risposta parziale dell'assistente viene conservata; al retry il primo delta sostituisce la parte precedente e i delta successivi vengono concatenati, evitando la duplicazione della risposta parziale.
- La persistenza dello stream usa snapshot versionati e un mutex; completamento, errore e cancellazione eseguono il flush finale. La cronologia usa AES-GCM, Android Keystore e AtomicFile.
- La validazione rifiuta payload non corrispondenti al messaggio pendente, ID duplicati, più richieste pendenti e ruoli non supportati.
- I test JVM coprono ID di retry, merge dei delta e validazione del payload. Il test strumentato `ProcessRestartRecoveryInstrumentedTest` copre il ripristino di messaggio pendente, payload, risposta parziale e memoria dopo il riavvio del processo.

## Esito e limiti
- Audit statico: **superato**, nessuna regressione evidente nel flusso di recupero esaminato; non è stata necessaria una modifica al codice applicativo.
- Android tests e Android fast checks sul commit applicativo `7479fd6d877c6e60dafebab867c40f264041ff4d`: **success** (run `47189280889` e `47189281433`). Backend tests sullo stesso commit: **success** (run `47189280976`).
- Backend tests sul successivo aggiornamento documentale del tracker: **success** (run `47189622381`).
- I test strumentati di riavvio non equivalgono a una prova di inferenza live. Non è stato verificato in questa microfase che il provider risponda correttamente a due turni consecutivi sul telefono.
- Nessun APK creato; nessun provider aggiunto, account creato o metodo di pagamento richiesto.

## Prossimo gate
Dopo l'audit statico, resta indispensabile il test end-to-end sul dispositivo: inviare due messaggi nella stessa chat e verificare che la seconda risposta ricordi il primo turno. Solo dopo tale verifica si rivaluta la generazione APK.
