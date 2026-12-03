# Microfase 63 — priorità dei turni recenti sotto pressione del contesto

Data: 3 dicembre 2026

## Obiettivo

Proteggere la continuità multi-turno quando la conversazione si avvicina al limite del prompt: i turni recenti devono avere priorità rispetto alla cronologia più vecchia, mantenendo distinti i ruoli user e assistant e senza perdere la nuova richiesta.

## Audit

Esaminato `ChatPromptBuilder.buildMessages`:
- conserva i ruoli originali user/assistant;
- seleziona i turni recenti e può richiamare messaggi più vecchi pertinenti;
- applica il limite complessivo del contesto;
- assegna il budget della cronologia partendo dai turni più recenti, mantenendone l'ordine originale nel payload;
- mantiene sempre la nuova richiesta come ultimo messaggio user.

## Test aggiunto

Aggiunto `buildMessagesPrioritizesNewestCompleteTurnsWhenContextBudgetIsTight` in `ChatPromptBuilderTest.kt`. Il test simula un prompt di 30.000 caratteri e una cronologia precedente più ampia del budget residuo. Verifica che il messaggio user recente e la risposta assistant recente restino presenti come turni separati e che il nuovo prompt rimanga integro e ultimo.

Il test è locale e non invia richieste a provider esterni.

## Commit

- Test: `2a5488b809c4fb22edac323ddeb7cb1823c0c5ef`

## Verifiche

- I tre workflow della Microfase 62 sul commit `fbe43921034c43e009636129c54e162566fcb9b8` hanno terminato con successo:
  - Android fast checks: `47194307434`
  - Backend tests: `47194307428`
  - SuperIA Android tests: `47194307392`
- I workflow della Microfase 63 sono stati avviati sul commit di test; al momento della stesura risultano in coda e non vengono dichiarati superati.

## Limiti e stato

- Il test verifica la costruzione del payload, non dimostra che un modello AI remoto ricordi realmente il primo turno.
- Resta aperto il collaudo live su telefono: almeno due messaggi consecutivi nella stessa chat e verifica della memoria del primo turno.
- Nessuna modifica UI, nessun provider aggiunto, nessun APK generato.
