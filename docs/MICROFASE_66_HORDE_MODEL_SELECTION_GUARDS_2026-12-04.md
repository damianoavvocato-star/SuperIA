# Microfase 66 — selezione robusta dei modelli anonimi AI Horde

**Data:** 4 dicembre 2026  
**Commit applicativo:** `c8fdbd42791baa153e9cd9d2c9e01df497c6e3a7`

## Obiettivo
Rendere più affidabile la selezione dei modelli AI Horde utilizzabili nel percorso anonimo gratuito, evitando modelli offline, schede incomplete e fallback non supportati.

## Verifiche e test
- Scartate le schede malformate, i modelli senza worker disponibili e quelli privi dei parametri richiesti `max_tokens` e `temperature`.
- I modelli con rapporto coda/worker misurabile vengono preferiti rispetto a quelli con dati di coda assenti o non validi.
- Gli ID duplicati vengono eliminati e la selezione resta limitata a un massimo di cinque modelli distinti.
- Selezione vuota gestita con un errore comprensibile, senza inventare disponibilità.
- Aggiunti test per ordinamento, code sconosciute, deduplicazione e limiti del fallback (1–5).

## CI
Tutti i workflow sul commit applicativo sono terminati con esito **success**:
- Android fast checks: [47296097008](https://github.com/damianoavvocato-star/SuperIA/actions/runs/47296097008)
- SuperIA Android tests: [47296096845](https://github.com/damianoavvocato-star/SuperIA/actions/runs/47296096845)
- Backend tests: [47296097478](https://github.com/damianoavvocato-star/SuperIA/actions/runs/47296097478)

## Limiti e stato
I test sono automatizzati e non contattano AI Horde: non dimostrano che un worker risponda in tempo reale né che la memoria conversazionale funzioni in inferenza live. Il controllo finale resta sul Realme C75: inviare due messaggi consecutivi nella stessa chat e verificare che la seconda risposta ricordi il primo turno.

Nessun APK generato. Nessun provider a pagamento, account obbligatorio o metodo di pagamento aggiunto. Interfaccia approvata invariata.
