# Microfase 52 — servizio PKCE OpenRouter

Data: 2 dicembre 2026  
Stato: servizio OAuth e route backend collegate; client Android/deep link e router chat ancora da integrare.

## Implementazione

- Creato `services/api/src/app/provider_oauth.py`.
- Genera verifier PKCE casuale, challenge SHA-256 S256 e state CSRF casuale.
- Conserva verifier cifrato AES-GCM e legato al dispositivo autenticato; state hash nel database, scadenza 10 minuti e consumo atomico one-time.
- Costruisce l'URL ufficiale `https://openrouter.ai/auth` con callback HTTPS, challenge S256, state e label SuperIA.
- Scambia il codice con l'endpoint ufficiale `/api/v1/auth/keys` senza Authorization header, usando code, verifier e S256.
- Verifica il prefisso della chiave restituita e la salva immediatamente nel vault cifrato del dispositivo associato allo state.
- Non registra code, verifier o API key; redirect HTTP disabilitati; errori upstream convertiti in messaggi generici.
- Aggiunti test per challenge/state, scadenza, uso singolo, binding al dispositivo, integrità ciphertext, callback HTTPS, exchange riuscito e rifiuto exchange.

## Gate economico

OpenRouter dichiara che le richieste API vengono addebitate ai crediti dell'utente. Il collegamento PKCE non rende gratuito il servizio. La pagina ufficiale distingue le varianti `:free` (20 richieste/minuto e 50/giorno senza acquisti) dai modelli a $0 che possono comunque richiedere credito. L'aumento a 1.000 richieste/giorno richiede un acquisto di crediti ed è vietato a SuperIA. Il router dovrà selezionare solo ID che terminano esattamente in `:free`, non usare il router `openrouter/free` finché non è provato che non selezioni varianti non conformi, e interrompersi a quota esaurita.

## Mancanze / non dichiarato

- Route aggiunte: POST `/api/v1/providers/openrouter/connect` (autenticata), GET callback (codice + state one-time), GET status (autenticata), DELETE connect (autenticata). Il callback reindirizza a `superia://oauth/openrouter?status=connected`; il filtro Android per questo deep link non è ancora stato aggiunto.
- `SUPERIA_PROVIDER_VAULT_KEY`, database condiviso e callback HTTPS devono essere configurati in un deployment reale. Non sono stati creati account, chiavi o deployment.
- Aggiunti test di route per autenticazione, avvio PKCE, callback, status e disconnessione. I controlli GitHub sui commit aggiornati non espongono ancora un esito CI (`statuses: []`); test non dichiarati superati.
- Nessuna chiamata OpenRouter reale, nessuna quota consumata, nessuna chat AI reale, nessun APK.

## Fonti ufficiali

- OAuth PKCE: https://openrouter.ai/docs/guides/overview/auth/oauth
- Modelli gratuiti e limiti: https://openrouter.ai/collections/free-models/
