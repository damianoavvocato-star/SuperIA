# Decisione architetturale: SuperIA indipendente e local-first

Data: 27 dicembre 2026  
Stato: decisione approvata per la nuova direzione; implementazione da realizzare per fasi.

## Obiettivo vincolante

SuperIA deve diventare una piattaforma Android autonoma che non richiede account presso provider AI, API commerciali, crediti, abbonamenti o servizi SaaS esterni per le sue funzioni fondamentali. L'elaborazione dei dati personali e l'esecuzione delle funzioni principali devono poter avvenire sul dispositivo, senza inviare automaticamente chat, file o contenuti a terzi.

Questa decisione sostituisce, per le fasi future, la precedente scelta online-only descritta nei documenti storici. Le vecchie note restano come traccia delle decisioni passate, ma non autorizzano nuove dipendenze runtime da provider esterni.

## Significato verificabile di "indipendente"

1. Nessuna API AI esterna obbligatoria.
2. Nessun account o login presso servizi AI terzi.
3. Nessun pagamento, credito, quota o abbonamento richiesto per le funzioni native.
4. Motore di orchestrazione, memoria, pianificazione, permessi, cronologia e strumenti sviluppati e mantenuti nel repository SuperIA.
5. Elaborazioni locali predefinite; rete usata soltanto per funzioni esplicitamente richieste dall'utente (ad esempio ricerca web) e mai come dipendenza nascosta della chat.
6. Nessun codice, peso, asset o servizio proprietario copiato senza diritti.
7. Ogni componente di terze parti eventualmente usato come libreria tecnica deve essere dichiarato nel registro dipendenze con licenza, versione, provenienza e motivazione. Le librerie non devono trasformarsi in servizi remoti obbligatori.

## Limiti tecnici da non nascondere

- Un'app Android non può essere indipendente dal sistema operativo, dai driver, dal processore, dalla memoria e dai codec disponibili o legalmente distribuibili.
- Scrivere da zero un modello fondazionale competitivo con i migliori assistenti commerciali richiede grandi dataset, competenze specialistiche, GPU e costi elevati. Non è realistico promettere subito qualità equivalente e uso illimitato su uno smartphone.
- Un modello eseguito interamente sul Realme C75 deve rispettare RAM fisica, capacità CPU/GPU, spazio, batteria e temperatura. La RAM virtuale non va conteggiata come RAM fisica.
- "Gratuito per l'utente" non significa costo infrastrutturale nullo: la modalità locale elimina il costo per richiesta a un provider, ma addestramento, manutenzione, distribuzione e hardware hanno comunque costi.
- Non dichiarare una funzione autonoma finché non è implementata, testata e verificata sul dispositivo reale.

## Architettura target

### A. SuperIA Core (codice proprietario del progetto)
- Intent understanding e classificazione delle richieste.
- Planner multi-step con stato persistente e ripresa dopo interruzioni.
- Tool registry tipizzato con descrizione, input/output, capacità e permessi.
- Policy engine: autorizzazioni minime, conferma per invio/pubblicazione/acquisto/cancellazione e azioni irreversibili.
- Executor con timeout, retry controllati, annullamento, idempotenza e gestione errori.
- Verificatore dei risultati e registro trasparente delle azioni.
- Memoria conversazionale e di progetto con controlli di visualizzazione, esportazione e cancellazione.

### B. AI Runtime locale
- Interfaccia astratta per modelli, tokenizer, inferenza, streaming e gestione contesto.
- Benchmark automatico di RAM, latenza, token/s, temperatura e batteria.
- Modello selezionato solo dopo verifica di licenza, provenienza, formato, compatibilità e qualità.
- Nessun modello o peso proprietario acquisito senza autorizzazione.
- Percorso di ricerca e sviluppo per un modello SuperIA addestrato da zero, con dataset documentati e diritti verificati. Non promettere equivalenza a modelli di frontiera prima di benchmark indipendenti.
- Modalità degradata esplicita: strumenti deterministici funzionano anche quando il modello non è disponibile; non fingere ragionamento AI.

### C. Strumenti nativi
- File e documenti: importazione, estrazione, ricerca locale, OCR, indicizzazione e citazioni.
- Immagini: analisi, trasformazioni classiche, filtri, ritaglio, compositing e pipeline di editing.
- Video: timeline, taglio, transizioni, compositing, esportazione, sottotitoli e sincronizzazione audio.
- Audio: registrazione autorizzata, waveform, taglio, mix, trascrizione e sintesi solo con motori/modelli legalmente disponibili.
- Produttività: note, tabelle, attività, calendario locale, esportazione documenti.
- Ricerca web: modulo facoltativo, esplicitamente richiesto, non necessario per chat o memoria.

### D. Storage e privacy
- Dati locali cifrati con chiavi custodite da Android Keystore.
- Database versionato, backup esportabile e cancellazione verificabile.
- Nessun upload automatico.
- Log senza segreti e senza contenuti sensibili non necessari.
- Ogni attività dell'agente mostra obiettivo, passaggi, strumenti usati, file modificati e risultato.

## Fasi di implementazione

1. **Fondazioni agentiche:** modelli dati per task, planner, tool registry, policy engine, executor e audit log; test unitari.
2. **Memoria locale:** cronologia, memoria di progetto, ricerca e controlli utente.
3. **Runtime AI:** benchmark sul dispositivo e integrazione di un runtime locale selezionato dopo audit licenze; interfaccia pronta per futuri modelli SuperIA.
4. **Strumenti documentali e produttività:** pipeline native e test con file reali.
5. **Editor foto/video/audio:** completamento delle funzioni MagicIAedit con codice utilizzabile legalmente e test end-to-end.
6. **Agenti specializzati:** coding locale, ricerca, gestione file, creazione contenuti e automazioni.
7. **Modello SuperIA proprietario:** dataset con provenienza verificata, training, valutazione, sicurezza, quantizzazione e distribuzione. Questa fase richiede risorse hardware e finanziarie da pianificare separatamente.
8. **Collaudo:** test automatici, test offline, test su Realme C75 e altri dispositivi, misure prestazionali e verifica privacy.

## Regole di accettazione

- Una voce è "implementata" solo se il codice esiste, è raggiungibile dall'app e i test pertinenti passano.
- Una voce è "verificata" solo dopo test pratico sul dispositivo indicato.
- Una funzione che richiede Internet deve dichiararlo e non deve bloccare le funzioni locali.
- Nessun APK viene prodotto senza autorizzazione esplicita dell'utente.
- Non modificare main né unire la PR di integrazione senza approvazione esplicita.
- Non eliminare il repository sorgente MagicIAedit finché migrazione, licenze, backup e test non sono verificati e l'utente non lo autorizza.
- Le percentuali di avanzamento si aggiornano solo per implementazioni reali verificate, non per documentazione o piani.

## Primo incremento tecnico

Il primo incremento di codice deve essere il nucleo agentico indipendente, privo di chiamate di rete e provider: task state machine, tool registry, policy di autorizzazione e audit log. Va sviluppato come modulo isolato e coperto da test unitari prima di collegarlo all'interfaccia chat.
