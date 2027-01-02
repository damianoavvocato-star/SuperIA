# Meteo in chat con Open-Meteo — 7 dicembre 2026

## Stato

Prima integrazione implementata nel ramo `integration/magiciaedit-audit`. I cinque workflow CI sul codice meteo/ricerca/traffico risultano superati al commit `17c7bcb7ed4feb76fe6961113cad97bddd7b6bf4`. Non è ancora verificata su dispositivo: il backend di produzione non è provisionato né distribuito. `services/api/wrangler.jsonc` contiene ancora `REPLACE_WITH_HYPERDRIVE_CONFIG_ID` e `workers_dev` è `false`; i test runtime CI usano un Worker locale e PostgreSQL effimero, non il servizio di produzione.

## Funzionamento

- L'utente scrive in italiano o inglese una domanda meteo che contiene una località, ad esempio `Che tempo fa a Mazara del Vallo?`, `meteo a Roma` o `Previsioni meteo a Monterosso al Mare`.
- Android riconosce l'intento meteo prima della ricerca web generica e della ricerca scientifica.
- L'app chiama il backend autenticato `POST /api/v1/weather`.
- Il backend geocodifica il nome della località e recupera condizioni correnti, dati orari e previsione giornaliera fino a sette giorni.
- I dati vengono aggiunti al contesto della stessa richiesta chat. In caso di errore o backend non collegato, il contesto istruisce l'assistente a dichiarare che non ha verificato dati aggiornati.
- La risposta include località, fuso orario e orario di rilevazione, temperatura, temperatura percepita, umidità, precipitazioni, vento, raffiche, probabilità di pioggia e fonte.
- La chat mostra anche una scheda visuale con icona meteo, condizioni correnti, temperatura, umidità, vento, prossime ore e previsione a 7 giorni.
- La scheda disegna un grafico sintetico dell'andamento delle temperature massime giornaliere e mantiene il dettaglio testuale per accessibilità e lettura.

## Fonte e condizioni d'uso

Provider: [Open-Meteo](https://open-meteo.com/), con geocoding e previsioni senza chiave API o account.

La Free API è limitata a uso non commerciale: meno di 10.000 richieste/giorno, 5.000/ora e 600/minuto; richiede attribuzione CC BY 4.0. I termini Open-Meteo considerano non commerciale, tra gli esempi, un'app privata senza abbonamenti e senza pubblicità. Applicazioni con abbonamenti, pubblicità o uso commerciale richiedono una licenza commerciale. Quindi questa integrazione gratuita è adatta all'uso privato previsto per SuperIA, ma non autorizza una futura distribuzione commerciale senza licenza.

Fonti ufficiali:
- https://open-meteo.com/en/terms
- https://open-meteo.com/en/docs
- https://open-meteo.com/

## Blocco per il test su dispositivo

**Aggiornamento 7 dicembre 2026 — meteo Android senza backend:** la chat Android interroga direttamente le API pubbliche HTTPS di Open-Meteo (geocoding + forecast), senza token, account, chiave o backend SuperIA. Il lookup usa solo la località esplicitamente scritta nella domanda; non legge il GPS. La richiesta ha timeout, redirect disabilitati, risposta JSON limitata a 96 KiB e controlli su coordinate e tipo contenuto. La scheda meteo può quindi essere verificata sul telefono anche senza account Cloudflare/PostgreSQL. La licenza gratuita Open-Meteo è per uso privato/non commerciale e richiede attribuzione; prima di una distribuzione commerciale servirà una licenza commerciale.

Il backend SuperIA resta invece necessario per chat online, pairing, traffico CCISS, ricerca e altre funzioni server. Per queste funzioni occorre ancora un backend HTTPS persistente, non un Worker locale di CI.

## Protezioni implementate

- Endpoint backend richiede il token dispositivo SuperIA.
- Limiti locali: 4 richieste/minuto per dispositivo, 60/minuto globali e 4.000 ricerche meteo/giorno globali. Ogni ricerca esegue al massimo una richiesta geocoding e una previsione, mantenendo il consumo teorico sotto 8.000 chiamate/giorno, al di sotto del limite gratuito di 10.000.
- Timeout di connessione e risposta, niente redirect, massimo 96 KiB per risposta upstream.
- Nessuna API key, carta, account o fallback a provider a pagamento.
- Nessuna localizzazione precisa automatica: la città viene ricavata dalla domanda dell'utente; se manca, la funzione non parte e l'assistente può chiedere la località.
- Errori di località e di servizio non vengono presentati come dati meteo reali.

## File principali

- `services/api/src/app/weather.py`
- `services/api/src/app/main.py`
- `services/api/tests/test_weather.py`
- `android/app/src/main/java/it/superiaprivata/app/chat/OnlineAssistantClient.kt`
- `android/app/src/main/java/it/superiaprivata/app/chat/WeatherForecastCard.kt`
- `android/app/src/main/java/it/superiaprivata/app/chat/ChatResearchIntent.kt`
- `android/app/src/main/java/it/superiaprivata/app/chat/AssistantChatPanel.kt`
- `android/app/src/test/java/it/superiaprivata/app/chat/ChatResearchIntentTest.kt`

## Limiti attuali

- L'intento automatico richiede che la domanda contenga una località esplicita.
- I dati sono previsioni modellistiche e possono cambiare; non sono un bollettino di allerta ufficiale.
- La scheda meteo compare nella chat dopo una richiesta esplicita con località; non è ancora un widget permanente nella schermata iniziale.
- La verifica end-to-end con backend distribuito e telefono Android resta da eseguire.
