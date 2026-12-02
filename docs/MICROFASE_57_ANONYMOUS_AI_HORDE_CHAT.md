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
- Android fast checks run [46967110014](https://github.com/damianoavvocato-star/SuperIA/actions/runs/46967110014): **SUCCESS** sul commit `d4f18126a54512158733debc0d5bfb9a4a03c5ee`; unit test Android superati. Backend tests run [46967109808](https://github.com/damianoavvocato-star/SuperIA/actions/runs/46967109808): **SUCCESS** sullo stesso commit.
- Corretto il test SSE che costruiva un separatore di riga letterale invece del newline reale; commit `d4f18126a54512158733debc0d5bfb9a4a03c5ee`.
- Aggiornato il probe per usare esattamente il front OpenAI-compatible dell'app (`GET /v1/models`, `POST /v1/chat/completions`, Bearer anonimo e stream SSE), non l'API nativa differente. Commit probe `86f1e243df985ef77aa2158a20a066d49a08e0a8`.
- Prova live a singolo turno [46969204298](https://github.com/damianoavvocato-star/SuperIA/actions/runs/46969204298): **SUCCESS**, modello `koboldcpp/LFM3-1.7B-Q8_0.gguf`, risposta non vuota `SUPER`.
- Prova live a due turni [46969293525](https://github.com/damianoavvocato-star/SuperIA/actions/runs/46969293525): **SUCCESS**. Due richieste distinte allo stesso modello; la seconda ha ricevuto la cronologia con messaggio utente iniziale, risposta AI del primo turno e nuovo messaggio utente. Risposte osservate: `Ciao!` e `SECON`. Questo dimostra che il servizio ha restituito due risposte e accettato il contesto della prima nella seconda richiesta; non dimostra ancora una sessione Android eseguita sul telefono.
- Il probe è stato limitato a due invii, senza retry, rotazione di identità/IP o fallback a pagamento. I test offline del probe sono passati (6 test) nella run 46969293525.
- Limite importante: il test live è un smoke test GitHub Actions che riproduce il contratto HTTP/SSE dell'app, non un test dell'interfaccia Android né del dispositivo Realme C75. La risposta del modello può essere breve o incompleta; la qualità e la stabilità vanno ancora verificate dal client Android.
- AI Horde è un servizio volontario: priorità anonima bassa, disponibilità variabile e operatori worker possono elaborare i prompt. Non inviare password o dati riservati.
- Nessun deploy backend, nessun account Cloudflare/Neon richiesto, nessun APK creato.

## Prossimo gate
1. Eseguire il client Android reale contro il front AI Horde e verificare una prima risposta visibile nell'interfaccia.
2. Inviare un secondo messaggio dalla stessa schermata e verificare che la cronologia precedente venga mantenuta e che arrivi una seconda risposta.
3. Verificare gestione di 429/503, risposta vuota/interrotta e messaggio privacy senza ricorrere a provider a pagamento.
4. Soltanto dopo la prova Android reale dei primi due punti sarà consentito creare l'APK per il test sul Realme C75.
