# Microfase 56 — callback OAuth resiliente e gestione annullamento

Data: 2 dicembre 2026

## Obiettivo
Completare la gestione del ritorno dal login ufficiale OpenRouter quando l'utente approva, annulla o quando il callback è incompleto/fallisce. Nessuna credenziale deve finire nel deep link o nei messaggi mostrati.

## Modifiche
- Il callback backend accetta i parametri OAuth opzionali necessari a distinguere approvazione, rifiuto e callback incompleto.
- In caso di rifiuto dell'utente, il backend torna a `superia://oauth/openrouter?status=cancelled`; se mancano codice o state, o lo scambio fallisce, torna con `status=failed`.
- I dettagli di errore ricevuti dal provider non vengono inoltrati al deep link.
- Android riconosce gli stati `connected`, `cancelled` e `failed` e mostra un messaggio comprensibile, mantenendo la possibilità di riprovare.
- Aggiunti test backend per rifiuto e callback incompleto; aggiornato il test dello scambio fallito per non seguire il deep link personalizzato nel client di test.

## Verifiche
- Microfase 55: backend CI run 46918416626 e 46918449412 — SUCCESS.
- Runtime Cloudflare locale run 46918416527 — SUCCESS, inclusi bridge SSE, guardrail free-only e bundle dry-run senza deploy.
- Android run 46963864498: test unitari completati con SUCCESS (il job era ancora in fase di cleanup al controllo).
- Backend run 46963752030 e 46963762442: FAILURE iniziale dovuto al client di test che seguiva automaticamente lo schema URI personalizzato `superia://`. Il test è stato corretto con `follow_redirects=False` nel commit 4d2c32c3fd9641a50ffe6c29f060dfc1325c343b. La nuova esecuzione per tale correzione deve ancora essere confermata.
- Backend run 46963864673, avviata prima della correzione del test, è fallita per lo stesso motivo.

## Limiti e blocchi reali
- Nessun deploy eseguito. Il file `services/api/wrangler.jsonc` contiene ancora placeholder per Hyperdrive e URL database; il Worker richiede un binding Hyperdrive reale e configurazione server.
- Non è stato verificato un dominio callback HTTPS pubblico.
- Nessun segreto è stato letto o mostrato. Non è stato possibile attestare da questa verifica la presenza delle variabili necessarie nel deployment.
- Nessun account OpenRouter è stato collegato, nessuna richiesta di inferenza live è stata inviata.
- La chat online non ha ancora prodotto una risposta AI reale, né è stata verificata la seconda domanda nella stessa conversazione.
- Nessun APK creato.

## Prossimo gate
Individuare un runtime backend persistente già disponibile senza imporre all'utente la creazione di nuovi account, configurare un callback HTTPS reale e le variabili server in modo sicuro, poi eseguire un collegamento OAuth autorizzato e una prova chat live strettamente gratuita. Solo dopo prima e seconda risposta reali sarà consentito creare l'APK.
