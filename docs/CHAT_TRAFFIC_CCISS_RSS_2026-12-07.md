# Traffico CCISS in chat — integrazione 7 dicembre 2026

## Stato

Implementato nel ramo `integration/magiciaedit-audit` il collegamento al feed RSS ufficiale CCISS. Le domande esplicite come `Traffico su A12 Genova-Rosignano` vengono riconosciute nella chat e inoltrate al backend autenticato.

## Fonte ufficiale

- Feed RSS CCISS: https://www.cciss.it/web/cciss/rss-feed
- Portale CCISS con sezione «Ultimissime sul traffico in tempo reale»: https://www.cciss.it/web/cciss/homepage
- Informazioni sul ruolo del CCISS come National Access Point: https://www.cciss.it/web/cciss/-/bozza

Il feed RSS è stato individuato come collegamento «Feed RSS ufficiale CCISS» dalla pagina che documenta le fonti di traffico; il portale ufficiale CCISS pubblica direttamente avvisi di viabilità con data e ora. La homepage CCISS è stata verificata e pubblica effettivamente segnalazioni aggiornate con orari e descrizioni. L'endpoint RSS diretto non ha potuto essere verificato con una risposta live dal runner di sviluppo; il collegamento è documentato anche da una fonte terza che identifica il feed come RSS ufficiale. I test automatici usano risposte RSS/Atom simulate. La prima verifica end-to-end con il feed reale resta da fare in ambiente backend.

## Funzionamento

- Il backend interroga il feed una volta per richiesta e filtra gli item sul nome della strada/località indicata.
- Il parser supporta RSS 2.0 e Atom con namespace XML, con titolo, descrizione/contenuto, link e data pubblicata.
- Il filtro normalizza maiuscole, accenti e punteggiatura; usa corrispondenze con confini per evitare, ad esempio, che `A12` trovi erroneamente `A120`.
- I test automatici usano feed RSS e Atom simulati; non effettuano chiamate live al provider.
- Nessuna API key, account o carta di credito.
- Massimo 30 segnalazioni per risposta; payload RSS limitato a 512 KiB; timeout e redirect disabilitati.
- Solo link HTTPS appartenenti al dominio ufficiale CCISS vengono restituiti.
- La risposta conserva titolo, descrizione originale, link, data pubblicata e attribuzione CCISS.
- La chat inserisce i risultati nella conversazione, così l'assistente può spiegare gli avvisi trovati.

## Limiti da mostrare sempre

Il feed è una selezione di segnalazioni pubblicate e non è una mappa completa di ogni evento attivo. Può includere lavori o chiusure programmate. Un feed vuoto, una strada senza risultati o un errore di rete NON significano che la strada sia libera. Non vengono calcolati velocità, code o tempi di percorrenza. Per la copertura visiva e la navigazione occorre consultare i servizi ufficiali dei gestori stradali.

## Protezioni

- 3 richieste/minuto per dispositivo.
- 1 richiesta ogni 5 secondi globalmente.
- 1.000 richieste/giorno globali.
- 429, feed non disponibile, XML non valido e limiti di dimensione producono errori espliciti; non si genera una risposta stradale inventata.

## File

- `services/api/src/app/traffic.py`
- `services/api/src/app/main.py`
- `services/api/tests/test_traffic.py`
- `services/api/src/app/providers/media_catalog.py`
- `services/api/tests/test_media_catalog.py`
- `android/app/src/main/java/it/superiaprivata/app/chat/OnlineAssistantClient.kt`
- `android/app/src/main/java/it/superiaprivata/app/chat/AssistantChatPanel.kt`

## TomTom

TomTom resta catalogato come opzione futura. Il piano Freemium ufficiale blocca le richieste quando si esaurisce la quota mensile e non richiede carta; il piano Pay as you grow invece può addebitare credito prepagato e può avere ricariche automatiche. SuperIA non deve mai configurare quest'ultimo. Per il momento non occorre una chiave TomTom perché il feed CCISS non la richiede.
