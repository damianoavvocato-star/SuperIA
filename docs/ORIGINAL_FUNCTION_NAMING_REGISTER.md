# Registro nomenclatura originale — SuperIA

Data: 27 dicembre 2026
Branch: integration/magiciaedit-audit
Stato: proposte provvisorie; nessun nome è dichiarato libero o legalmente verificato.

## Regola

I nomi seguenti sono proposte interne create per SuperIA. Non derivano linguisticamente dai nomi dei prodotti analizzati. Prima di usarli pubblicamente devono essere controllati per marchi, app, domini, nomi commerciali, pronuncia e possibili conflitti nei territori di distribuzione. Se un controllo segnala un rischio, il candidato viene scartato.

Le descrizioni delle capacità sono categorie funzionali generiche, non promesse di disponibilità o implementazione.

## Prima rosa di nomi

| Capacità astratta | Nome SuperIA provvisorio | Ambito |
|---|---|---|
| Libreria personale di contenuti multimediali autorizzati e riproduzione | **Arcipelago** | Raccolta e riproduzione dei propri media; non include cataloghi streaming di terzi senza licenza |
| Creazione e modifica di documenti e tabelle | **Cartaia** | Documenti, fogli, versioni, commenti e import/export |
| Ricerca sul web con fonti e confronto | **Traccia** | Ricerca, verifica delle fonti e rapporti citati |
| Area di composizione grafica | **Atelierio** | Tavola di lavoro, livelli, maschere e composizioni |
| Elaborazione e correzione fotografica | **Lùmina** | Regolazioni, ritocco e operazioni fotografiche |
| Montaggio e composizione video | **Movèra** | Sequenza temporale, tracce, titoli, audio e sottotitoli |
| Archivio personale di conoscenza collegata | **Nodaria** | Note, schede, relazioni, collegamenti e archivio |
| Regolazione cromatica e applicazione di stili originali | **Cromìa** | Colore, maschere, curve e preset creati internamente |

## Decisioni di sicurezza

- Questi nomi sono **provvisori** e non devono ancora essere mostrati nell'app o usati in marketing.
- Non sono state eseguite ricerche complete di anteriorità; non si afferma che siano registrabili, disponibili o privi di conflitti.
- I nomi di formati e standard (PDF, DOCX, MP4, AAC, JSON, HTTP, ecc.) restano invariati quando tecnicamente necessari.
- I nomi di provider esterni possono restare in configurazioni tecniche o informative quando indispensabili a identificare una connessione reale; non diventano marchi di funzioni SuperIA.
- Il package Android esistente non viene rinominato in questa fase: cambiare applicationId/package può impedire gli aggiornamenti sopra l'app installata e rompere callback, deep link e dati. La sua eventuale modifica richiede migrazione dedicata.
- I nomi interni descrittivi e generici (ad esempio repository, parser, timeline, exporter) non sono automaticamente conflittuali. Si rinominano solo quando distintivi, derivati da un prodotto terzo o esposti in modo da creare confusione.
- Nessun identificatore persistente viene rinominato senza una migrazione compatibile e test di lettura dei dati esistenti.

## Piano di applicazione

1. Inventariare stringhe UI, risorse, schermate, route, classi, package, servizi, API, asset e identificatori persistenti.
2. Classificare ogni occorrenza: termine tecnico generico, standard necessario, nome SuperIA, marchio/provider necessario, oppure possibile conflitto.
3. Verificare i candidati con ricerche documentate e revisione legale prima della release.
4. Approvare una mappa stabile tra vecchi identificatori e nuovi identificatori.
5. Rinominare in piccoli gruppi, aggiornando riferimenti, test, serializzazione, migrazioni e compatibilità.
6. Eseguire build, test unitari, test strumentali e prove sui dispositivi supportati.
7. Pubblicare un registro finale con commit, esiti e residui.

## Stato dell'audit iniziale

La ricognizione del repository mostra moduli tecnici generici come `documents`, `editor`, `multimedia`, `agent` e classi descrittive come `EditorTimeline...`. Non sono sufficienti da sole a dimostrare una violazione o una somiglianza distintiva. La presenza di riferimenti a provider e prodotti nelle note di ricerca va separata dai nomi esposti nell'app.

Questa prima fase registra candidati e criteri; non dichiara completato l'audit dell'intero codice, delle risorse localizzate, degli asset o dell'interfaccia runtime.
