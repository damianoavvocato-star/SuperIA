# Fish Audio TTS — integrazione controllata

Data verifica: 6 dicembre 2026.

## Stato tariffario aggiornato

La documentazione ufficiale del 2 dicembre 2026 annuncia `s3-pro-free`, lo stesso modello S3 Pro a $0 sotto Fair Use per test, prototipazione e sviluppo. Sostituisce `s2.1-pro-free`. Il post ufficiale del 2 dicembre indica che la gratuità è disponibile fino al 31 dicembre 2026; la tabella API corrente indica $0 per milione di byte UTF-8. Il piano Pay-as-you-go non ha canone mensile, ma la stessa pagina descrive l'API come fatturata in base all'uso: per questo SuperIA invia sempre il modello gratuito esplicito e non tenta mai fallback a `s3-pro`.

La documentazione non certifica chiaramente che ogni account possa usare l'API senza metodo di pagamento né fornisce un tetto giornaliero rigido per il modello gratuito. Il modello è soggetto a Fair Use e non ha SLA. Quindi Fish Audio non entra ancora nella rotazione automatica generale.

## Implementazione aggiunta

- `services/api/src/app/providers/fish_audio.py`: adapter TTS che invia esclusivamente `model: s3-pro-free` e blocca automaticamente ogni richiesta dal 1° gennaio 2027, salvo nuova verifica ufficiale e modifica esplicita del limite.
- La risposta audio viene letta in streaming con limite rigido di 12 MiB: il backend interrompe la lettura appena il limite viene superato, senza caricare prima l'intero file in memoria.
- Nessun default del provider viene utilizzato: il modello è sempre esplicito.
- Un HTTP 402, 401/403, 429 o qualsiasi risposta inattesa interrompe la richiesta. Nessun fallback verso modelli pagati.
- Il servizio resta disabilitato finché `SUPERIA_FISH_AUDIO_TTS_ENABLED=true` e `FISH_AUDIO_API_KEY` non sono configurati lato server.
- Input massimo 5.000 caratteri; output massimo 12 MiB; formato MP3; lingua esplicita (predefinita italiana).
- Endpoint backend autenticato: `POST /api/v1/media/tts/fish-audio`, con limite locale di 3 richieste/minuto per dispositivo e 30/minuto globale.
- `services/api/tests/test_fish_audio.py`: test con trasporto HTTP simulato; nessuna chiamata reale e nessuna chiave vera.

## Funzioni e limiti

Questo adapter realizza solo sintesi vocale (testo → audio). La trascrizione audio → testo usa endpoint ASR che la tabella ufficiale tariffa separatamente e non viene attivata. Il doppiaggio di un video richiede ancora trascrizione, traduzione, segmentazione temporale, TTS e sincronizzazione/mix: questa fase non lo dichiara completato.

## Configurazione e sicurezza

Non sono state aggiunte chiavi, non è stato eseguito alcun deploy e non sono state create credenziali. Prima di attivare il servizio occorre verificare direttamente sull'account Fish Audio che non sia richiesto un metodo di pagamento e che il modello gratuito sia disponibile. Se questa condizione non è confermata, lasciare il flag disattivato. I contenuti inviati al provider sono trattati secondo la sua policy privacy; non inviare file riservati senza una scelta esplicita dell'utente.

## Fonti ufficiali

- Changelog 2 dicembre 2026: `s3-pro-free` sostituisce `s2.1-pro-free`: https://docs.fish.audio/developer-guide/getting-started/changelog
- Prezzi API e Fair Use: https://docs.fish.audio/developer-guide/models-pricing/pricing-and-rate-limits
- Endpoint TTS, autenticazione e header modello: https://docs.fish.audio/api-reference/endpoint/openapi-v1/text-to-speech
- Prezzo $0, modello `s3-pro-free` e disponibilità fino al 31 dicembre 2026: https://fish.audio/blog/fish-audio-s3-pro/
- Changelog che conferma la sostituzione del vecchio modello free: https://docs.fish.audio/developer-guide/getting-started/changelog

## Test

La suite verifica il modello esplicito, la risposta 402 senza fallback, il blocco se non abilitato, la scadenza del periodo gratuito (incluso il 31 dicembre come ultimo giorno ammesso), il limite di 12 MiB, la validazione input e il rifiuto di risposte non audio. I test non provano credenziali reali, disponibilità dell'account né generazione audio dal vivo.
