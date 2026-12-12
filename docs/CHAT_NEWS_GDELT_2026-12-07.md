# Ricerca notizie in chat — GDELT DOC 2.0

## Stato

Implementata nel ramo `integration/magiciaedit-audit`. Il backend espone `POST /api/v1/news/search`; Android riconosce le richieste esplicite del tipo `Ultime notizie su ...` e inserisce gli articoli nel contesto della stessa chat.

## Fonte e funzionamento

- Provider: GDELT DOC 2.0, progetto pubblico di monitoraggio delle notizie globali.
- Endpoint pubblico senza API key o account.
- Ricerca in modalità ArtList, JSON, massimo 5 articoli, ordinati per data, intervallo predefinito ultime 24 ore.
- I risultati contengono titolo, URL originale, dominio, data di rilevamento, lingua e paese della fonte quando disponibili.
- L'app non copia l'articolo completo e non inventa un riassunto: l'assistente riceve i metadati e il link e può chiedere di aprire/leggere la fonte.
- Le richieste esplicite come `Ultime notizie su ...` vengono riconosciute automaticamente nella chat. Le domande generiche non attivano una ricerca.
- Attribuzione GDELT Project e link sono inclusi nei risultati e nel contesto chat.

## Limiti e sicurezza

- 4 richieste/minuto per dispositivo, 1 richiesta ogni 5 secondi globalmente, 1.000 richieste/giorno globali.
- Massimo 256 KiB di risposta upstream; massimo 5 risultati; solo URL HTTPS.
- Se GDELT restituisce HTTP 429 o errore, SuperIA dichiara che la ricerca non è riuscita; non inventa notizie e non usa provider a pagamento.
- GDELT aggrega articoli online: la data di rilevamento non coincide necessariamente con l'ora di pubblicazione.
- La copertura non è esaustiva e i risultati non sostituiscono le fonti primarie.

## File

- `services/api/src/app/news.py`
- `services/api/src/app/main.py`
- `services/api/tests/test_news.py`
- `android/app/src/main/java/it/superiaprivata/app/chat/ChatResearchIntent.kt`
- `android/app/src/main/java/it/superiaprivata/app/chat/OnlineAssistantClient.kt`
- `android/app/src/main/java/it/superiaprivata/app/chat/AssistantChatPanel.kt`

## Fonti

- GDELT Project: https://www.gdeltproject.org/
- DOC 2.0 API: https://blog.gdeltproject.org/gdelt-doc-2-0-api-debuts/
- API endpoint: https://api.gdeltproject.org/api/v2/doc/doc
