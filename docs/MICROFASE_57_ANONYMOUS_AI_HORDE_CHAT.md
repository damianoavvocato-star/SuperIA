# Microfase 57 — chat anonima diretta AI Horde

Data: 2 dicembre 2026

## Obiettivo
Consentire alla schermata principale di provare una chat online gratuita anche quando il backend SuperIA non è configurato, senza imporre account aggiuntivi o installazione di altre app.

## Implementazione
- Aggiunto in `OnlineAssistantClient.kt` un client diretto per il front OpenAI-compatible AI Horde:
  - catalogo modelli live `GET https://oai.aihorde.net/v1/models`;
  - selezione del primo modello pubblicato nel catalogo;
  - invio della conversazione a `POST https://oai.aihorde.net/v1/chat/completions`;
  - chiave anonima pubblica `0000000000`, senza account personale;
  - parsing SSE OpenAI-compatible con limite output 128 KiB;
  - nessun retry, nessuna rotazione di identità/IP, nessun fallback a pagamento.
- Il client richiede soltanto HTTPS e valida i messaggi prima di aprire connessioni.
- La schermata chat ora abilita Invia anche senza pairing backend; quando il backend è configurato continua a usare il percorso backend esistente.
- La ripresa delle richieste pendenti usa lo stesso percorso selezionato.
- Aggiunto avviso visibile: i prompt sono elaborati da volontari AI Horde; non inserire password o dati sensibili.
- Aggiunti test JVM per selezione modello, catalogo malformato, parser SSE, marker `[DONE]`, errori provider, interruzione stream e validazione input.

## Verifiche e limiti
- La prima esecuzione Android CI (run 46965667342 e 46965695825) ha trovato riferimenti non qualificati alle costanti/helper SSE condivisi. La correzione è stata committata in `ffc2b5b4e5ac0d1ec6c7e08f3f2a116007fb23cc`.
- Sono stati aggiunti ulteriori test e corretta la selezione dei record malformati nel catalogo.
- La prima correzione dei riferimenti SSE è stata seguita da una revisione manuale dei test; corretto anche un errore di parentesi nel test del limite prompt. GitHub non ha restituito nuove run associate ai commit successivi; quindi la compilazione/test aggiornati non sono ancora confermati da CI. Non dichiarare la microfase validata.
- La rete del runtime di sviluppo non risolve host esterni; non è stato possibile eseguire qui una richiesta live verso AI Horde.
- Nessuna risposta AI reale è stata ancora ricevuta da SuperIA. Il catalogo live, il formato reale del flusso e la disponibilità di worker vanno verificati da Android/CI con rete abilitata.
- AI Horde è un servizio volontario: priorità anonima bassa, disponibilità variabile e operatori worker possono elaborare/vedere i prompt. Non è adatto a contenuti riservati.
- Nessun deploy backend, nessun account Cloudflare/Neon richiesto, nessun APK creato.

## Prossimo gate
1. Ottenere una run Android CI valida sul commit aggiornato.
2. Verificare su rete reale il catalogo AI Horde e una singola richiesta innocua di prova.
3. Verificare prima risposta e seconda risposta nella stessa conversazione.
4. Soltanto dopo il superamento dei primi tre punti sarà consentito creare l'APK.
