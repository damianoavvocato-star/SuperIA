# Microfase 44 — probe anonima Kilo AI Gateway

Data: 2 dicembre 2026

## Obiettivo

Preparare un test ripetibile per verificare se Kilo risponde davvero senza account, API key o header Authorization, usando esclusivamente un modello presente nel catalogo live con ID terminante in `:free` e prezzi input/output esplicitamente pari a zero.

## Implementazione

- `scripts/probe_kilo_anonymous.py` interroga una sola volta `GET /models`.
- Seleziona in modo deterministico un solo modello `:free` con entrambi i prezzi esplicitamente pari a zero.
- Esegue al massimo una richiesta `POST /chat/completions`, senza autenticazione, retry, fallback o tentativi su modelli alternativi.
- Rifiuta redirect, limita le dimensioni delle risposte e usa timeout brevi.
- Non stampa il prompt né registra chiavi/segreti; non esiste alcuna chiave.
- Workflow GitHub Actions manuale: `.github/workflows/kilo-anonymous-probe.yml`; non viene eseguito automaticamente a ogni commit.

## Criterio di superamento

Il test è PASS soltanto se:
1. il catalogo è raggiungibile;
2. esiste un modello `:free` con prezzo input e output espressamente zero;
3. il POST anonimo risponde HTTP 200;
4. la risposta contiene testo non vuoto.

Un errore 401/402/403/429/5xx o una risposta ambigua è FAIL. Non vengono tentati modelli a pagamento, altre credenziali, altri IP o ulteriori richieste.

## Limiti

- La probe verifica soltanto una singola richiesta anonima da GitHub Actions: non dimostra disponibilità continua, quota garantita, hosting backend, streaming SSE, persistenza o funzionamento Android.
- L'IP del runner può avere limiti o restrizioni differenti dall'uso personale.
- Il catalogo Kilo può cambiare; la selezione è live e non presume che un particolare modello resti disponibile.
- Il contenuto inviato è un prompt tecnico non personale. Prima di usare Kilo per conversazioni reali occorre valutare le policy dati del modello effettivamente selezionato; alcuni endpoint gratuiti possono registrare prompt e output o usarli per migliorare i servizi.

## Stato

- Script, workflow e test automatici offline aggiunti al repository. I test verificano selezione esclusiva dei modelli `:free` con prezzi esplicitamente zero, rifiuto di prezzi ambigui/booleani, assenza dell'header Authorization e massimo una richiesta POST; il workflow esegue questi test prima della probe live.
- **Probe live non ancora eseguita**: il workflow è manuale e questo ambiente non espone l'azione di dispatch GitHub Actions.
- Nessun provider attivato in produzione, nessun account/chiave richiesti, nessun deploy e nessun APK.
- Prossimo gate: eseguire il workflow manuale e acquisire il risultato; solo dopo valutare l'adapter backend e la continuità multi-turno.
