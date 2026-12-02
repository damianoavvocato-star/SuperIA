# Microfase 54 — collegamento OpenRouter da Android

Data: 2 dicembre 2026

## Implementato
- Aggiunte funzioni Android per avviare OAuth PKCE, leggere lo stato e scollegare OpenRouter attraverso il backend HTTPS autenticato.
- L'app apre esclusivamente l'URL HTTPS ufficiale `openrouter.ai` restituito dal backend; non chiede né memorizza la password OpenRouter.
- Aggiunto pannello "Provider AI gratuiti" nel menu SuperIA, con stato, collega, aggiorna stato e scollega.
- Registrato il deep link `superia://oauth/openrouter` nel manifest Android e configurata MainActivity `singleTop` per ricevere il ritorno dal browser.
- La callback server completa prima lo scambio PKCE e poi reindirizza all'app; l'app aggiorna lo stato dal backend.
- Aggiunti test Android per verificare che le operazioni OAuth rifiutino HTTP semplice o credenziali dispositivo mancanti.
- Corretto il controllo null-safe del JSON dello stato OpenRouter.

## Verifiche CI
- Workflow Android run `46917746148`: step `Run Android unit tests` concluso con successo. La pulizia finale del job era ancora in corso all'ultima lettura.
- Android run `46917746148`: job completato con successo, inclusi test unitari e compilazione Kotlin degli Android test.
- Backend run `46917573882` aveva 329 test passati e 3 falliti: un test PostgreSQL non impostava la chiave vault di test e due test OAuth async non avevano il plugin pytest-asyncio.
- Correzioni: aggiunto `pytest-asyncio` al gruppo test e impostata la chiave vault deterministica solo nel test PostgreSQL.
- Backend run `46917932099`: job completato con successo dopo le correzioni.
- Runtime Worker run `46917923693`: job completato con successo, inclusi test runtime, guardie free-only e dry-run del bundle senza deploy.
- Le run precedenti `46917923713` e `46917746094` erano fallite prima che le correzioni fossero applicate; le run successive hanno verificato il fix.

## Prerequisiti ancora mancanti per il collegamento reale
- Backend SuperIA pubblicato su un dominio HTTPS reale.
- Variabili server `SUPERIA_PROVIDER_VAULT_KEY` e `SUPERIA_OPENROUTER_CALLBACK_URL` configurate in modo sicuro; callback esatta raggiungibile sul backend.
- Database del backend e tabella del vault inizializzati.
- Nessun account OpenRouter è stato collegato e nessuna chiave o richiesta di inferenza reale è stata usata.
- La sola compilazione/test Android non dimostra che OAuth o chat online funzionino end-to-end.

## Stato prodotto
- Nessuna APK creata.
- Nessun credito acquistato o metodo di pagamento richiesto.
- Nessuna risposta AI reale verificata.

## Prossimo passo
Microfase 55: attendere e correggere i workflow backend/runtime; verificare il deployment backend e i segreti richiesti senza esporli; solo dopo effettuare il collegamento OAuth autorizzato e una prova chat live, fermandosi se il provider non conferma uso gratuito.
