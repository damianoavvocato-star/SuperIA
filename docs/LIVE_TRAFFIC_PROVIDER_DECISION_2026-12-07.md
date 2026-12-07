# Dati sul traffico: decisione d'integrazione — 7 dicembre 2026

## Decisione attuale

È stato collegato il feed RSS ufficiale CCISS, senza chiave API, account o carta. L'integrazione è documentata in `docs/CHAT_TRAFFIC_CCISS_RSS_2026-12-07.md`. La prima verifica end-to-end con una risposta live del feed dal backend resta da fare.

La chat riconosce le domande esplicite sul traffico e interroga il feed per strada/località. Mostra le ultime segnalazioni pubblicate, non una mappa completa né una garanzia che la strada sia libera. Non inventa incidenti, code, velocità o tempi di percorrenza.

## Fonti esaminate

### CCISS — fonte istituzionale italiana

- Portale ufficiale: https://www.cciss.it/web/cciss/homepage
- Situazione della viabilità: https://www.cciss.it/web/cciss/situazione-della-viabilita
- Il portale pubblica avvisi stradali aggiornati, ma la pagina "Situazione della viabilità" consultata non espone un endpoint JSON pubblico leggibile.
- È presente un collegamento a un feed RSS ufficiale CCISS, ma l'endpoint non è stato verificato in modo ripetibile dal backend; non va quindi codificato sulla base di supposizioni.
- Il portale ufficiale mostra segnalazioni e notiziari, e il servizio telefonico 1518 è indicato per informazioni viabilità.

### TomTom Traffic API

- Documentazione: https://docs.tomtom.com/traffic-api/documentation/tomtom-orbis-maps/v2/traffic-incidents/traffic-incidents-service
- Prezzi ufficiali: https://docs.tomtom.com/pricing
- La pagina prezzi pubblica quote gratuite mensili: 2.500 richieste per Traffic Incidents e 20.000 per Traffic Flow segment data, senza carta di credito.
- Richiede comunque un account sviluppatore e una API key.
- Nessuna chiave TomTom è presente nel repository e non è stata creata né richiesta.
- Prima di attivare occorre configurare un segreto server, fissare limiti giornalieri inferiori alla quota, verificare i termini applicabili all'app e garantire un blocco rigido senza fallback a pagamento.

### Roadscore / Traffico Adesso

- Roadscore: https://roadscore.io/docs — richiede chiave e trial; non verificato come servizio permanentemente gratuito.
- Traffico Adesso: https://trafficoadesso.it/api-pubblica — chiave di prova temporanea di 5 giorni, poi servizio a pagamento. Escluso dal requisito SuperIA gratuito.

## Comportamento richiesto in SuperIA

- non dichiarare di avere una mappa o un flusso completo di traffico in tempo reale;
- non stimare velocità o minuti di ritardo da articoli di giornale;
- indirizzare alle fonti istituzionali CCISS e, per le autostrade, ai portali dei gestori;
- distinguere sempre tra segnalazioni pubblicate, incidenti ancora attivi e traffico effettivo misurato;
- un feed vuoto o non raggiungibile non significa che la strada sia libera.

## Fonti consultate

- TomTom pricing: https://docs.tomtom.com/pricing
- TomTom Traffic Incidents: https://docs.tomtom.com/traffic-api/documentation/tomtom-orbis-maps/v2/traffic-incidents/traffic-incidents-service
- CCISS: https://www.cciss.it/web/cciss/homepage
- CCISS Viabilità: https://www.cciss.it/web/cciss/situazione-della-viabilita
- Roadscore: https://roadscore.io/docs
- Traffico Adesso: https://trafficoadesso.it/api-pubblica
