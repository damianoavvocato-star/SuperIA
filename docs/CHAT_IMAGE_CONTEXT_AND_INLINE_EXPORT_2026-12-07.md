# Riferimenti immagini disponibili direttamente nella chat — 7 dicembre 2026

## Integrazione con l'assistente

Prima di inviare una richiesta al modello, SuperIA individua fino a 10 immagini PNG/JPEG nello stato READY del workspace attivo e aggiunge al contesto della richiesta i relativi nomi di riferimento. Non trasmette i byte delle immagini al modello: comunica soltanto quali allegati sono già presenti nell'archivio privato e come richiamarli nel testo del documento.

Quando l'utente chiede di impaginare immagini in una relazione o in un altro documento, l'assistente può usare una riga dedicata:

`![Descrizione](attachment:immagine-ASSET_ID)`

Il nome deve corrispondere esattamente a uno dei riferimenti elencati nel contesto. I riferimenti non vengono inventati e sono limitati al workspace corrente.

## Esportazione

PDF e DOCX riconoscono i segnaposto e collocano l'immagine in quel punto del documento. Le immagini non richiamate vengono aggiunte in fondo come comportamento di ripiego. Il recupero dei byte avviene solo durante l'esportazione, attraverso il repository cifrato del workspace.

## Test e privacy

Sono presenti test JVM per la costruzione del contesto e test Android strumentati per la collocazione inline nel DOCX. Nessun byte immagine viene inserito nel prompt testuale; nessun URI privato viene inviato al provider. Le immagini sono lette localmente al momento dell'esportazione.
