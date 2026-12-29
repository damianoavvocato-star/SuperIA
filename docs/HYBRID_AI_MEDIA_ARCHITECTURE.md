# Architettura AI ibrida per immagini e media — SuperIA

Data: 29 dicembre 2026  
Branch: feature/hybrid-ai-media-architecture  
Stato: specifica architetturale; non equivale a provider o funzioni generative già integrate.

## 1. Decisione di prodotto

SuperIA adotta un'architettura ibrida. Le funzioni possono essere eseguite:
- sul dispositivo Android, con modelli e algoritmi locali compatibili con hardware e licenze;
- tramite provider AI online gratuiti e autorizzati, quando disponibili;
- tramite un altro provider compatibile, se il primo è indisponibile o ha raggiunto una quota consentita.

Non è richiesto un backend proprietario SuperIA per le funzioni media. I provider online sono integrazioni opzionali, non dipendenze obbligatorie. I dati e i risultati prodotti vengono importati nello spazio di lavoro SuperIA sul dispositivo e gestiti secondo le impostazioni di conservazione dell'utente.

L'uso online può trasmettere immagini, prompt e metadati necessari al provider scelto. Prima dell'invio l'app deve indicare quale servizio riceve i dati e rispettarne termini, privacy, limiti e policy. Non promettere che il provider non conservi i dati.

## 2. Obiettivo funzionale del laboratorio immagini

Realizzare capacità originali e componibili per:
1. generazione da testo (text-to-image);
2. modifica guidata di una foto con istruzioni in linguaggio naturale;
3. modifica iterativa in più turni mantenendo il contesto della sessione;
4. inserimento, rimozione, sostituzione e ricollocazione di oggetti;
5. selezione locale di aree, maschere, pennello, inversione e sfumatura dei bordi;
6. sostituzione, estensione e ricostruzione dello sfondo;
7. ritocco selettivo di soggetti, volto, capelli, abbigliamento, materiali e colori;
8. variazioni di illuminazione, meteo, ora del giorno, ambiente e stile;
9. composizione di più immagini e trasferimento di elementi tra immagini;
10. mantenimento della coerenza visiva del soggetto tra variazioni e modifiche successive, quando il modello scelto lo supporta;
11. espansione dell'inquadratura, outpainting, ritaglio intelligente e cambio formato;
12. miglioramento, denoise, deblur, super-risoluzione e restauro;
13. generazione di varianti, confronto prima/dopo, annullamento e ripristino;
14. esportazione nei formati e nelle risoluzioni effettivamente supportati.

La disponibilità di ogni capacità dipende dal modello o provider selezionato. L'interfaccia deve dichiarare quando una funzione è locale, online, limitata o non supportata.

## 3. Architettura dei moduli

### 3.1 Media AI Orchestrator
Componente originale che:
- riceve un'operazione tipizzata e gli asset di input;
- controlla requisiti, formato, dimensioni e permessi;
- valuta i provider compatibili e il motore locale;
- applica priorità e preferenze dell'utente;
- gestisce timeout, annullamento, retry prudente e fallback;
- normalizza output, errori, metadati e capacità;
- registra la provenienza del risultato.

L'orchestratore non deve contenere logiche specifiche di un singolo marchio.

### 3.2 Provider Registry
Ogni adapter dichiara:
- identificativo interno SuperIA e nome leggibile del servizio;
- modalità locale/online;
- endpoint e autenticazione richiesti, senza incorporare segreti nel codice;
- operazioni e formati supportati;
- dimensioni/risoluzioni massime documentate;
- limiti, quota residua se esposta ufficialmente, finestra di reset se documentata;
- condizioni di trattamento dei dati e link ai termini ufficiali;
- licenza dell'SDK, del client e degli eventuali componenti inclusi;
- stato operativo e ultima verifica.

Non simulare quote non esposte dal provider. Non ruotare identità, account, chiavi o indirizzi per eludere limiti.

### 3.3 Adapter API
Contratto indipendente dal provider:
- `capabilities()`
- `validate(request)`
- `estimate(request)` (solo se il provider espone dati attendibili)
- `execute(request, cancellation)`
- `normalize(response)`
- `healthCheck()`

Le firme definitive saranno adattate allo stack Kotlin/Android esistente e coperte da test. Gli adapter non possono salvare autonomamente output in posizioni arbitrarie: restituiscono asset normalizzati al repository SuperIA.

### 3.4 Local Media Engine
Pipeline locale per:
- crop, rotazione, flip, colore, livelli, maschere e compositing;
- operazioni classiche deterministiche;
- modelli AI on-device solo dopo verifica di licenza, dimensioni, RAM, accelerazione e qualità;
- cache temporanea con cancellazione e limiti espliciti.

Il motore locale deve degradare in modo controllato sui telefoni meno potenti e non bloccare l'interfaccia.

### 3.5 Media Workspace
Tutti gli input selezionati e gli output accettati vengono salvati o importati nello spazio di lavoro SuperIA sul dispositivo, con:
- originale non sovrascritto;
- output versionato e collegato all'operazione;
- prompt e parametri modificabili, salvo dati sensibili che l'utente non desidera conservare;
- stato, provider/modello, timestamp e dimensioni;
- annullamento, eliminazione e pulizia delle cache;
- esportazione tramite selettore documenti Android.

## 4. Politica di selezione e fallback

Ordine configurabile:
1. preferenza esplicita dell'utente (locale oppure online);
2. provider gratuiti compatibili e abilitati;
3. motore locale compatibile;
4. messaggio trasparente se nessuna opzione è disponibile.

Se un provider rifiuta, va in timeout o segnala quota esaurita:
- classificare l'errore;
- non ripetere operazioni non idempotenti senza controllo;
- provare solo un provider alternativo che supporti la stessa operazione e le cui condizioni siano accettate;
- non convertire automaticamente una richiesta gratuita in un'operazione a pagamento;
- mostrare chiaramente il risultato e il servizio utilizzato.

Le quote gratuite appartengono ai provider e possono cambiare. SuperIA non può garantire generazione online illimitata. L'obiettivo è massimizzare la disponibilità combinando opzioni legittime, senza aggirare restrizioni.

## 5. Sicurezza e privacy

- Non includere chiavi API nei sorgenti, APK, log o repository.
- Non usare credenziali condivise o chiavi personali degli sviluppatori per utenti finali.
- Non inviare contenuti senza un'azione dell'utente o un'impostazione esplicita che autorizzi quel flusso.
- Prima del primo uso di ogni provider, mostrare provider destinatario, dati trasmessi e collegamento alle condizioni applicabili.
- Ridurre i dati inviati al minimo necessario.
- Redigere prompt e log per evitare la registrazione accidentale di contenuti privati.
- Gestire in modo sicuro token, file temporanei e risultati.
- Consentire all'utente di scegliere l'elaborazione locale quando disponibile.
- Non dichiarare che l'elaborazione online è privata o locale: è una trasmissione al provider.

## 6. Piano di implementazione

### Fase A — Fondamenta e qualità foto
- stabilizzare importazione, decodifica, preview, memoria e rilascio bitmap;
- completare crop libero e rapporti predefiniti, rotazione, specchio, regolazioni;
- introdurre livelli/maschere e operazioni non distruttive;
- test unitari, strumentali e prove su Realme C75.

### Fase B — Contratti e orchestrazione
- definire modelli di richiesta/risposta indipendenti dal provider;
- registry e capability discovery;
- selettore locale/online e gestione errori;
- test con adapter fittizi, senza chiamate di rete nei test unitari.

### Fase C — Provider reali gratuiti
- ricerca e verifica di provider ufficiali che offrano generazione/modifica immagini gratuita;
- verificare termini, quota, autenticazione, API accessibili da app Android, privacy, licenze e limiti;
- integrare solo servizi che superano la verifica;
- nessuna promessa di gratuità permanente o di quote illimitate.

### Fase D — Editing generativo
- prompt-to-image;
- image-to-image e modifica conversazionale;
- maschere e operazioni localizzate;
- inserimento/rimozione oggetti e sfondi;
- composizione multi-immagine e coerenza del soggetto;
- varianti, versioni e confronto.

### Fase E — Modelli locali
- benchmark separato per CPU/GPU/NPU e memoria;
- verificare licenze dei pesi, tokenizer, runtime e dataset;
- quantizzazione solo se consentita;
- misurare velocità, memoria, qualità e consumo energetico;
- scaricamento facoltativo e disinstallazione dei modelli.

### Fase F — Gate release
Una funzione è dichiarata implementata solo con codice collegato all'app; testata solo con test pertinenti superati; verificata solo dopo prova pratica sui dispositivi dichiarati. Nessun APK di prova prima che il percorso fotografico importazione → modifica → generazione/elaborazione → salvataggio → riapertura sia verificato.

## 7. Criteri di accettazione

- L'utente può scegliere locale/online dove supportato.
- Ogni provider dichiara capacità reali e condizioni applicabili.
- Nessun provider a pagamento viene invocato automaticamente.
- Il fallback non aggira quote, account o policy.
- I file originali restano intatti.
- Gli output sono salvati nello spazio di lavoro SuperIA e possono essere esportati.
- Le operazioni annullate non lasciano file temporanei orfani.
- I test simulano errori di rete, quota, timeout, output malformato, annullamento e memoria insufficiente.
- La CI distingue test unitari, compilazione, test strumentali e prova su dispositivo fisico.

## 8. Stato

Questo documento definisce la direzione architetturale. Non attesta che provider generativi gratuiti siano già verificati o integrati, né che le capacità generative elencate siano già operative. Ogni integrazione reale richiede una verifica aggiornata di API, condizioni, quote e licenze.
