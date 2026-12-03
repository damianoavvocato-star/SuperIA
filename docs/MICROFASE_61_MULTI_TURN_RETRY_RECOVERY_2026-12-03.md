# Microfase 61 — recupero retry multi-turno

Data: 3 dicembre 2026

## Obiettivo
Verificare che una richiesta interrotta conservi la conversazione completa e che il recupero non mescoli il testo parziale della generazione precedente con la nuova risposta.

## Modifiche ai test Android strumentati
- Esteso il test di ripristino della richiesta pendente con cronologia completa: system, primo messaggio utente, risposta assistant e messaggio pendente.
- Dopo la ricreazione dello store vengono verificati UUID, ID della riga, testo e tutti e quattro i messaggi del payload congelato.
- Aggiunto test che verifica il riuso dell'identificativo stabile e la creazione/riuso di un UUID per richieste legacy prive di ID.
- Aggiunto test che verifica che il primo delta del nuovo stream sostituisca il testo parziale precedente e che i delta successivi vengano aggiunti.

## Verifica backend già presente
Il test `test_interrupted_stream_can_retry_same_request_id_and_then_replay` in `services/api/tests/test_api.py` verifica che:
- una prima risposta interrotta lasci la richiesta recuperabile;
- la ripetizione con lo stesso request ID possa completare il flusso;
- una successiva ripetizione riproduca la risposta completata senza una seconda chiamata al provider.

Questa idempotenza riguarda il percorso backend autenticato. Il percorso anonimo AI Horde non espone lo stesso request ID/idempotency store; il retry può quindi avviare una nuova generazione, pur sostituendo correttamente il testo parziale mostrato nella chat.

## Commit
- Test Android strumentati: `cbb91a9dcb0cd6739cb0bab1da4b0e1d2f6d792f`.

## CI
- Backend tests `47192952481`: **success**.
- Android fast checks `47192952487`: **in progress** al momento dell'aggiornamento.
- SuperIA Android tests `47192952332`: **in progress** al momento dell'aggiornamento.

## Limiti e gate aperti
I test non dimostrano l'inferenza live su AI Horde. Rimane necessario il test sul telefono: due messaggi consecutivi nella stessa chat e verifica che la seconda risposta ricordi il primo turno. Nessun APK creato.
