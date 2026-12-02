# Ricerca web gratuita Tavily — integrazione backend

Aggiornato: 2 dicembre 2026.

## Stato

L'adapter Tavily è stato aggiunto al backend come funzione opzionale e disabilitata per impostazione predefinita. Nessun account o API key è stato creato, nessuna richiesta reale è stata inviata, nessuna quota è stata consumata. L'app Android non è ancora collegata a questa rotta.

## Condizioni obbligatorie per abilitarla

Tutte le seguenti variabili server devono essere impostate esplicitamente a `true`, oltre alla chiave segreta:
- `SUPERIA_TAVILY_APPROVED_FREE`
- `SUPERIA_TAVILY_NO_PAYMENT_METHOD`
- `SUPERIA_TAVILY_HARD_STOP`
- `SUPERIA_TAVILY_PAYG_DISABLED`
- `SUPERIA_TAVILY_DATA_POLICY_APPROVED`
- `SUPERIA_TAVILY_API_KEY` contiene la chiave segreta, solo server-side.

Queste variabili sono attestazioni amministrative e non sostituiscono la verifica manuale del piano Researcher. Tavily dichiara 1.000 crediti al mese, nessuna carta richiesta e arresto delle richieste quando i crediti finiscono, salvo attivazione volontaria di Pay As You Go. Per SuperIA Pay As You Go deve restare disattivato. Non inserire mai la chiave nell'app Android o nel repository.

## Endpoint

`POST /api/v1/research/search` richiede Bearer token di un dispositivo associato.

Corpo:
```json
{
  "query": "argomento da cercare",
  "max_results": 5,
  "topic": "general",
  "time_range": "week"
}
```

- Query: 3–400 caratteri.
- Risultati: massimo 5.
- Ricerca: solo profondità `basic`, una credit per richiesta secondo il listino Tavily.
- Nessuna risposta generata da Tavily, nessun raw page content e nessuna immagine; vengono restituiti titolo, URL HTTPS, estratto e score.
- Risposta upstream limitata a 64 KiB; estratti limitati a 2.400 caratteri.
- Rate limit locale: 10 richieste/minuto per dispositivo.
- Budget prudenziale condiviso tra tutti i dispositivi: 900 crediti/mese, sotto i 1.000 dichiarati dal piano Free. Il contatore persistente si aggiorna prima della chiamata: errori di rete possono consumare un credito locale anche se il provider non lo ha addebitato. È una scelta conservativa.
- Se il provider restituisce 402/429/432/433, la ricerca viene bloccata fino al mese successivo. Non si effettuano retry automatici né upgrade.
- Nessun failover verso servizi a pagamento.

## Test

I test simulano il provider con HTTP mock e verificano:
- disabilitazione se manca anche una sola attestazione;
- autenticazione dispositivo;
- richiesta basic senza raw content/answer;
- filtro degli URL non HTTPS;
- limite dimensione risposta;
- blocco mensile condiviso e blocco persistente dopo risposta quota esaurita.

Non viene eseguito alcun test live.
