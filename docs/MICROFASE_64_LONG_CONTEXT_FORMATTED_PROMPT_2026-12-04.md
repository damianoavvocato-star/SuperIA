# Microfase 64 — audit contesto lungo e limite del prompt formattato

Data: 4 dicembre 2026

## Problema individuato
I test sul prompt combinato mostravano che il limite era rispettato nella costruzione dei contenuti, ma non necessariamente nel testo finale serializzato: etichette dei ruoli ("Utente:", "Assistente:") e separatori aggiungevano caratteri non inclusi nel budget.

Il test di regressione interessato è `combinedHistoryMemoryAndDocumentsNeverExceedBackendPromptLimit` in `ChatPromptBuilderTest.kt`.

## Correzione
- Commit precedente di budget: `9fc15213cb02335a05864d43c8577a6adbd1ff98`.
- Dopo aver letto i log dei workflow falliti, aggiunta una protezione finale in `ChatPromptBuilder.kt`: il testo viene renderizzato e misurato includendo etichette e separatori.
- Se il testo formattato supera `MAX_TOTAL_PROMPT_CHARACTERS`, vengono rimosse prima le voci più vecchie del contesto; la richiesta utente più recente non viene troncata.
- Se resta soltanto la richiesta utente, viene restituita senza etichetta, preservando il comportamento già previsto per il prompt singolo.
- Commit correttivo: `5d762c507d4577267c512fddbe67a1c4481355cb`.

## Verifica CI
Sul commit correttivo tutti e tre i workflow GitHub Actions sono terminati con esito **success**:
- Android fast checks: run `47283625975`, job `144874916729`.
- Backend tests: run `47283626129`, job `144874917300`.
- SuperIA Android tests: run `47283625889`, job `144874917007`.

## Stato e limiti
- Microfase 64: correzione del budget e verifica CI completate.
- La CI non dimostra da sola la qualità della memoria in un'inferenza AI reale.
- Resta aperto il gate sul Realme C75: inviare due messaggi consecutivi nella stessa chat e verificare che la seconda risposta ricordi correttamente il primo turno.
- Il provider anonimo AI Horde resta soggetto a disponibilità e attese dei worker volontari.
- Nessun APK creato; nessun provider aggiunto o attivato; nessun account o pagamento richiesto.
- UI approvata invariata.

