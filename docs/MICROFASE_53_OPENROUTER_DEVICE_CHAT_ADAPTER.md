# Microfase 53 — Adapter OpenRouter per dispositivo e instradamento chat

Data: 2 dicembre 2026

## Obiettivo
Collegare la credenziale OpenRouter ottenuta tramite OAuth PKCE al motore chat, mantenendo la selezione strettamente limitata a modelli gratuiti e verificati al momento della richiesta.

## Modifiche
- Aggiunto `services/api/src/app/providers/openrouter_device.py`.
- Il backend recupera la credenziale dal vault cifrato usando il device ID autenticato; la chiave non viene inviata ad Android.
- Il catalogo `/api/v1/models` viene consultato a ogni richiesta.
- Sono ammessi solo ID concreti che terminano con `:free`, con prezzo prompt e completion esplicitamente pari a zero; l'alias dinamico `openrouter/free` e modelli a pagamento sono esclusi.
- La richiesta chat usa il modello selezionato e lo streaming OpenAI-compatible.
- HTTP 401/402/403/429 e errori di rete fermano il tentativo; nessun retry e nessun fallback a pagamento.
- `/api/v1/chat/stream` usa l'adapter OpenRouter solo quando il dispositivo autenticato possiede una credenziale collegata; altrimenti mantiene il router già configurato.
- Aggiunti test per selezione prezzo zero, esclusione alias/modelli a pagamento, streaming e hard-stop su 429.

## Commit
- Adapter: `a775433cfd0ba53078b97e5e6dc34b5822816318`
- Integrazione endpoint chat: `35f4c460bd5361ab75b0c2a90af5acb32ccd1b1e`
- Test: `cc98d76f4199c14d664ff19c4a6814e03c308172`
- Correzione asserzione test: `75abcbf3882065aa9a94a7a6a7e46e58ba046edf`

## Verifiche e limiti
- I test sono stati aggiunti ma non eseguiti localmente né con CI verificata.
- La ricerca dei workflow sul commit finale non ha restituito run GitHub Actions.
- Non è stato eseguito OAuth reale, non è stata collegata una credenziale utente, non è stata fatta una chiamata AI live.
- Non è ancora possibile dichiarare una risposta AI reale.
- L'interfaccia Android per avviare OAuth e ricevere il deep link `superia://oauth/openrouter` non è ancora implementata.
- Non è stato pubblicato alcun backend e non è stata creata alcuna APK.

## Prossimo passo
Microfase 54: completare Android connect/deep-link e stato/disconnessione, quindi validare l'intera catena dopo aver configurato un callback HTTPS reale e il backend. In seguito eseguire test automatici e una prova live autorizzata, senza acquistare crediti né aggiungere metodi di pagamento.
