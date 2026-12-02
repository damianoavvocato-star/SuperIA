# Microfase 49 — CI e risultato probe anonima Kilo

Data: 2 dicembre 2026

## CI backend
- Commit verificato: `f6befb6bad9a45e57119c18cd257a51ca52e1806`.
- GitHub Actions run `46907301150` (commit `f6befb6`) e run `46913161686` (commit `306aa28`), workflow `Backend tests`: entrambe `completed / success`.
- Job `test`: `completed / success`.
- Step `Run backend tests`: `completed / success`.

## Probe Kilo live
Run GitHub Actions: `46913162929` — workflow `Kilo anonymous free inference probe`.
- Checkout: success.
- Test offline di sicurezza: **5 test superati**.
- Richiesta anonima di inferenza: **HTTP 429**.
- Risultato complessivo probe: **FAIL** (il provider ha rifiutato la richiesta per rate limit).
- Nessun retry, nessuna seconda richiesta, nessuna chiave e nessun fallback a pagamento.

Il programma è arrivato al POST dopo aver selezionato un modello dal catalogo, ma il log non registra il corpo della risposta del provider. Non attribuiamo quindi il 429 a una causa più specifica di quella osservata. L'IP condiviso del runner può avere limiti diversi dall'uso personale, ma non lo assumiamo come spiegazione certa.

## Contenimento
- Il trigger push temporaneo, aggiunto per avviare questa singola prova controllata, è stato rimosso subito dopo il 429.
- Il workflow torna a essere solo manuale (`workflow_dispatch`): nessuna nuova richiesta automatica e nessun retry per aggirare il limite.
- Kilo resta escluso dalla allowlist di produzione.
- Non riprovare automaticamente né cambiare IP/account per eludere il rate limit. Un'eventuale nuova prova richiede una decisione esplicita e il rispetto dei limiti del provider dopo un'attesa appropriata.

## Gate
Kilo **non è approvato** per la chat SuperIA: non abbiamo una risposta AI reale dal provider. Non collegare l'adapter al router di produzione. Continuare con l'audit degli altri provider gratuiti e preparare l'integrazione soltanto per provider che superano i gate di costo, autenticazione, privacy e disponibilità.

Nessun deploy, nessun account/chiave richiesti e nessun APK.