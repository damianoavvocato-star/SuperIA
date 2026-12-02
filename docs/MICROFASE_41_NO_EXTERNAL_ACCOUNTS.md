# Microfase 41 — cambio architettura: IA online senza account esterni

Data: 2 dicembre 2026

## Regola vincolante dell'utente
SuperIA deve essere utilizzabile senza che l'utente crei account presso provider, hosting o database, senza installare app aggiuntive, senza inserire API key e senza pagare. L'utente vuole installare soltanto SuperIA, aprirla e iniziare a usare l'IA. Priorità ai servizi online gratuiti e accessibili come ospite, anche se hanno limiti.

## Esito della prima verifica pubblica

| Servizio | Uso ospite senza account | Limiti / capacità dichiarate | Integrazione diretta nella chat SuperIA |
|---|---|---|---|
| UsingOpen | Sì | 10 prompt gratuiti al giorno; disponibilità modelli variabile; cronologia locale nel browser | Non risulta documentata un'API pubblica per sviluppatori. Non trattarlo come provider API finché non esiste un'interfaccia ufficiale supportata. |
| ROK | Sì, chat guest | Chat e alcune funzioni guest; ricerca web, esecuzione codice e alcune funzioni file richiedono account. | API gratuita esistente, ma la chiave viene rilasciata manualmente via email: non soddisfa il requisito di zero configurazione/chiavi dell'utente. |
| Carpathian AI Chat | Sì | Chat web senza account, senza quota messaggi dichiarata e senza carta; burst limit per IP. | L'API è a pagamento per token e richiede una chiave; NON è idonea per SuperIA free-only. |
| Duck.ai | Sì, secondo le pagine ufficiali per il servizio consumer | Modelli gratuiti con limiti d'uso; privacy e anonimizzazione dichiarate da DuckDuckGo. | DuckDuckGo dichiara il prodotto consumer; non è stata trovata un'API pubblica ufficiale. Le bridge non ufficiali che automatizzano il sito non sono approvate. |

## Fonti consultate
- UsingOpen FAQ: https://usingopen.com/faq/ — nessun account, 10 prompt/giorno, nessuna API pubblica indicata; cronologia nel browser e prompt inoltrati ai provider upstream.
- UsingOpen chat: https://usingopen.com/free-ai-chat/
- ROK: https://rok.rokteam.org/ — guest chat; API key rilasciata manualmente via email; funzioni avanzate richiedono account.
- Carpathian: https://carpathian.ai/ai/free-ai-chat — chat guest gratuita; le righe 127-152 della pagina chiariscono che l'API è fatturata per token e richiede chiave: esclusa.
- Duck.ai: https://duckduckgo.com/duckduckgo-help-pages/duckai — modelli consumer gratuiti; privacy: https://duckduckgo.com/duckduckgo-help-pages/duckai/ai-chat-privacy — nessuna API pubblica ufficiale individuata.

## Decisione tecnica e limiti onesti
1. Interrompere il percorso di provisioning Cloudflare + Neon + D1 + Hyperdrive: richiede account e configurazione esterni, in conflitto con la nuova regola.
2. Non sostituire quelle dipendenze con un backend anonimo inventato o con chiavi condivise incorporate nell'APK. Una chiave pubblicata nell'app sarebbe estraibile e non protegge l'accesso al provider.
3. Non automatizzare siti consumer tramite scraping, browser headless o endpoint interni non documentati: è fragile e può violare termini/limiti del servizio. Non considerare tali bridge un'integrazione supportata.
4. Distinguere due esperienze: (A) aprire il servizio ufficiale guest dentro una schermata WebView di SuperIA, se il sito consente l'incorporamento e funziona correttamente; (B) chat nativa SuperIA con API. La prima non equivale a una chat unificata nativa e può essere bloccata da CSP/X-Frame-Options, cookie o login; la seconda richiede un endpoint ufficiale gratuito, senza account e senza chiave utente, oppure un'infrastruttura già disponibile e autorizzata.
5. Il prossimo lavoro è verificare in modo tecnico i servizi guest selezionati su Android e la possibilità di visualizzarli in WebView senza installare altro; mantenere una scheda provider con accesso ospite, limiti, funzioni, privacy, disponibilità in Italia e compatibilità di incorporamento.
6. Nessun APK: il vincolo precedente resta. Non dichiarare chat nativa funzionante finché non c'è una vera risposta AI ricevuta dentro la chat SuperIA.

## Stato
- Regola nuova recepita nel piano.
- Prima ricerca web completata.
- Nessun account creato, nessun servizio attivato, nessuna API key richiesta o inserita.
- Nessun deploy, nessuna inferenza automatizzata, nessun APK.
- Prossimo obiettivo: provare il percorso guest in-app senza account, mantenendo chiaro che l'eventuale WebView non è ancora una vera integrazione del motore chat.
