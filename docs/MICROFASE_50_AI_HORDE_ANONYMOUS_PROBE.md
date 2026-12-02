# Microfase 50 — adapter probe anonima AI Horde

Data: 2 dicembre 2026

## Audit documentale ufficiale
- API ufficiale AI Horde 2.6: `POST /api/v2/generate/chat/async` accetta il formato OpenAI chat; il parametro header `apikey` è opzionale nello schema dell'endpoint.
- `GET /api/v2/status/models?type=text&chat=true&model_state=known` elenca modelli testuali con almeno un worker chat online e il relativo conteggio.
- La chat è asincrona: la richiesta restituisce un ID e si controlla `GET /api/v2/generate/chat/status/{id}`. Il sistema può rifiutare richieste se non ha worker o se la chat è disabilitata.
- Il payload limita il costo interno a un massimo di 1 kudos, usa `availability_mode=fail_fast` e non contiene chiavi o credenziali.
- Il servizio è volontario: tempi e disponibilità dipendono dai worker online. I worker che ricevono il job possono potenzialmente vedere i prompt; non inviare segreti, dati personali o conversazioni riservate.
- Le condizioni di condivisione LAION esplicitamente sempre attiva per utenti anonimi riguardano le richieste text-to-image; la probe qui è solo chat testuale. La privacy dei worker resta comunque da considerare.

## Implementazione
- Creato `scripts/probe_ai_horde_anonymous.py`: legge i modelli chat attivi, sceglie in modo deterministico quello con più worker (pareggio alfabetico), invia una sola richiesta sintetica senza header `apikey` e attende il risultato con polling limitato.
- Se non esistono worker, il provider rifiuta, la richiesta supera il tetto di un kudos, il job diventa impossibile o il polling scade, la probe fallisce senza ripetere l'invio.
- In caso di timeout, tenta una sola cancellazione best-effort del job; nessuna nuova inferenza.
- Creati cinque test offline in `tests/test_probe_ai_horde_anonymous.py`.
- Creato workflow GitHub Actions `ai-horde-anonymous-probe.yml`, con esecuzione manuale e trigger push limitato allo script della probe per l'avvio controllato iniziale.

## Stato
- L'esito live non è ancora disponibile in questo rapporto; verrà verificato sulla run GitHub Actions.
- AI Horde non è ancora approvato né inserito nel router di produzione.
- Kilo resta escluso dopo HTTP 429; non viene riprovato automaticamente.
- Nessun deploy e nessun APK.

## Fonti ufficiali
- API e schema Swagger: https://aihorde.net/api/ (versione 2.6).
- Termini: https://aihorde.net/terms/.
- Privacy: https://aihorde.net/privacy/.
- Documentazione su worker volontari e code: https://www.aihorde.net/docs/image/learn/concepts_horde/.