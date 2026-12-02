# Microfase 45 — adapter backend Kilo anonimo (prototipo isolato)

Data: 2 dicembre 2026

## Obiettivo

Preparare l'integrazione tecnica Kilo nel backend SuperIA senza attivarla nel router di produzione prima della conferma della probe live e della valutazione delle condizioni dati.

## Implementazione

- Creato `services/api/src/app/providers/kilo_anonymous.py`.
- Il client usa esclusivamente l'endpoint HTTPS ufficiale `https://ai-gateway.kilo.ai/api/v1`.
- Prima legge il catalogo pubblico `GET /models`; seleziona un solo modello con ID `:free` e prezzi prompt/completion espressamente pari a zero.
- Supporta sia una richiesta non-streaming sia `stream_chat()` con SSE incrementale su `POST /chat/completions`, senza header Authorization, account, API key o credenziali. Lo stream richiede `[DONE]` e almeno un delta testuale.
- Non segue redirect, non ripete richieste, non prova un secondo modello e non effettua fallback a pagamento.
- Gli errori 401/402/403/429/5xx bloccano la richiesta; catalogo ambiguo o prezzi mancanti bloccano prima dell'inferenza.
- Creati test mock offline per selezione modello, prezzi ambigui, header assente, stop senza modello gratuito, errori HTTP senza retry, rifiuto endpoint non ufficiali, delta SSE, terminatore e stream vuoto/incompleto.

## Sicurezza e attivazione

Questo modulo è **isolato e non è inserito in `PRODUCTION_PROVIDER_ORDER`**. Non modifica l'attuale router di produzione e non viene attivato automaticamente. Prima dell'attivazione servono:
1. probe anonima live superata dal workflow manuale;
2. verifica dei termini di trattamento dati del modello effettivamente selezionato;
3. test backend integrato per gestione 429/quota, persistenza stato provider e compatibilità SSE end-to-end;
4. decisione esplicita sul pool gratuito ammesso.

## Stato

- Adapter e test offline aggiunti al repository.
- Il workflow Backend tests è configurato per push su `main`; il risultato CI di questo commit non è ancora stato acquisito in questa sessione.
- Nessuna chiamata live, nessun provider di produzione attivato, nessun account/chiave, nessun deploy e nessun APK.
- Gate invariato: prima risposta AI reale nella chat online e seconda domanda nella stessa conversazione.
