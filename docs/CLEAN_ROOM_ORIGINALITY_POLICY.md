# Politica clean-room e provenienza — SuperIA

Data: 27 dicembre 2026  
Branch: integration/magiciaedit-audit  
Stato: regola di progetto vincolante per il nuovo sviluppo; richiede revisione tecnica e legale prima della distribuzione.

## 1. Obiettivo

Realizzare in SuperIA implementazioni originali delle capacità funzionali desiderate, senza incorporare codice, modelli, pesi, dataset, asset, template, interfacce distintive o contenuti dei prodotti presi come riferimento.

I nomi commerciali sono esclusivamente riferimenti di ricerca per descrivere categorie di bisogni. Non sono fonti da cui copiare. SuperIA avrà nomi, flussi, architettura, codice, grafica, asset, formati interni e documentazione propri.

## 2. Divieti per il nucleo proprietario

Salvo una futura autorizzazione esplicita e una revisione legale separata, non incorporare:
- sorgenti, snippet, patch, algoritmi espressi nel codice o file binari dei prodotti di riferimento;
- pesi, checkpoint, tokenizer, adapter, embedding, prompt proprietari o runtime distribuiti da MiniMax, DeepSeek o altri fornitori;
- dataset, corpora, immagini, video, audio, voci, font, icone, template, preset, LUT o altri asset di terzi;
- schermate, layout, testi, icone, nomi, marchi o elementi grafici che possano creare confusione con prodotti esistenti;
- API, SDK, account, servizi cloud, crediti o backend di terzi come dipendenza obbligatoria delle funzioni native.

Non usare scraping vietato, reverse engineering non autorizzato, estrazione di dati da account, aggiramento di protezioni o quote, né materiale ottenuto senza provenienza documentata.

## 3. Processo clean-room per ogni funzione

1. **Descrizione astratta:** definire il problema e i risultati attesi in termini generali, senza copiare schermate, testi, sequenze o documentazione proprietaria.
2. **Specifiche originali:** scrivere casi d'uso, requisiti, diagrammi, formati dati e criteri di accettazione SuperIA.
3. **Implementazione indipendente:** sviluppare codice nuovo nel repository SuperIA. Non portare codice da repository di riferimento.
4. **Asset originali:** creare autonomamente icone, grafiche, suoni, template e testi, oppure non inserirli.
5. **Dati di test leciti:** usare file sintetici, dati creati dal team o dataset con provenienza e diritti documentati.
6. **Revisione:** controllare dipendenze, licenze, provenienza, similarità sospette e note di attribuzione.
7. **Test:** test unitari, integrazione, regressione, sicurezza, accessibilità e test pratici sui dispositivi supportati.
8. **Registro:** annotare autore, data, commit, specifica, dipendenze, asset, dataset, licenze e risultati di verifica.

Se un contributo ha provenienza incerta o mostra somiglianze non spiegate, metterlo in quarantena e riscriverlo sulla base della specifica astratta, senza consultare il codice sospetto durante la riscrittura.

## 4. Eccezioni tecniche da dichiarare

Un'app Android non può essere costruita senza interfacciarsi con il sistema operativo e il relativo SDK. Sono ammesse API di piattaforma e standard pubblici documentati, oltre a toolchain necessarie per compilare e testare, purché:
- non vengano copiati implementazioni o asset proprietari;
- le licenze e gli avvisi obbligatori siano rispettati;
- ogni libreria o binario incluso sia registrato e approvato;
- si preferiscano API di piattaforma o implementazioni originali quando praticabile.

Una libreria di terzi non diventa codice SuperIA solo perché è open source. L'obiettivo è scrivere internamente la logica di prodotto e ridurre al minimo le dipendenze, non nascondere le dipendenze inevitabili.

## 5. Modelli di intelligenza artificiale

Per il modello proprietario SuperIA:
- non riutilizzare i pesi di MiniMax H3, DeepSeek o altri modelli terzi;
- non fare fine-tuning, distillazione o adattamento di pesi di terzi per poi dichiararli un modello creato da zero;
- non usare dataset senza provenienza, diritti e condizioni d'uso verificati;
- progettare un percorso di raccolta/creazione dati autorizzati, training, valutazione, sicurezza e documentazione;
- registrare architettura, tokenizer, codice di training, dataset e checkpoint con provenienza verificabile.

MiniMax H3 e DeepSeek restano solo riferimenti pubblici per confrontare capacità e requisiti. Non sono dipendenze né componenti del runtime SuperIA. Un modello addestrato integralmente da zero richiede infrastruttura, GPU, dati, personale e costi significativi; non si promettono prestazioni equivalenti ai modelli di frontiera né costi infrastrutturali nulli.

## 6. Controlli prima di ogni release

- Inventario SBOM delle dipendenze e licenze.
- Scansione licenze e vulnerabilità, con revisione manuale degli avvisi.
- Registro di provenienza per sorgenti, modelli, dataset e asset.
- Controllo di marchi, nomi, icone e presentazione per evitare confusione commerciale.
- Verifica che i contenuti demo e di test siano autorizzati.
- Verifica che non esistano API o account esterni obbligatori non dichiarati.
- Revisione legale per i rischi residui di copyright, brevetti, marchi, database, privacy e diritto dei consumatori.

Le scansioni automatiche e la scrittura da zero riducono il rischio, ma non possono garantire l'assenza assoluta di contestazioni. Il rispetto di copyright, brevetti, marchi e diritti sui dati dipende anche dalle giurisdizioni e dai fatti concreti.

## 7. Gate di accettazione

Una funzione può essere dichiarata:
- **specificata**: requisiti originali documentati;
- **implementata**: codice originale presente e collegato all'app;
- **testata**: test automatici pertinenti superati;
- **verificata**: prova pratica sul dispositivo/piattaforma dichiarati;
- **rilasciabile**: controlli di provenienza, licenze, sicurezza e qualità completati.

La documentazione o una ricerca di mercato non valgono come implementazione. Non aumentare le percentuali di avanzamento per il solo fatto di aver aggiunto questa politica.

## 8. Ambito

Questa politica si applica a tutte le capacità ispirate a Freevee, Google Docs, Perplexity, Playground, Fotor, CapCut, Anytype, Polarr (se era il prodotto inteso con “Pollar”), MiniMax H3, DeepSeek e ogni altro prodotto analizzato in seguito.

Non modifica main, non unisce pull request e non autorizza la cancellazione del repository sorgente di MagicIAedit. Tali operazioni restano subordinate a verifica e approvazione esplicita.

## 9. Nomenclatura e identità originali

Ogni funzione destinata all'utente deve avere un nome SuperIA originale. I nomi dei prodotti esterni presenti nella documentazione di ricerca servono esclusivamente a identificare la categoria di capacità studiata e non devono diventare nomi di menu, moduli, pulsanti, modalità, preset o funzioni dell'app.

Prima di adottare un nome:
- creare una denominazione originale, semanticamente chiara e non derivata dal nome del prodotto di riferimento;
- evitare imitazioni, varianti ortografiche, traduzioni troppo riconoscibili, assonanze intenzionali o combinazioni che possano suggerire affiliazione;
- verificare i nomi distintivi tramite ricerche di marchi e nomi commerciali nei territori di distribuzione previsti;
- documentare la ricerca, la decisione e l'eventuale parere legale nel registro di provenienza;
- se emerge un rischio concreto di confusione, scartare il nome e sceglierne un altro.

La regola vale per nomi visibili e, quando distintivi o esposti all'esterno, per identificatori di moduli, classi, servizi, pacchetti, API e formati. Gli identificatori tecnici generici e gli standard obbligatori possono mantenere la terminologia tecnica necessaria.

Anche logo, icone, simboli, palette, tipografia, illustrazioni, microtesti, schermate e flussi devono essere progettati autonomamente. Non basta rinominare un elemento copiato: un elemento non originale o di provenienza dubbia va escluso e ricreato da una specifica astratta indipendente.

Nessun nome viene considerato legalmente disponibile per il solo fatto di essere stato inventato internamente o di non comparire in una ricerca rapida. Prima della distribuzione servono verifiche aggiornate di marchi, domini e possibili conflitti nelle giurisdizioni pertinenti.
