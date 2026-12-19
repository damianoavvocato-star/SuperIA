# Posizionamento inline delle immagini nei documenti — 7 dicembre 2026

## Sintassi dei segnaposto

PDF e DOCX riconoscono una riga Markdown immagine con riferimento a un allegato del workspace:

`![Descrizione](attachment:immagine-ASSET_ID)`

Il nome dopo `attachment:` deve corrispondere al nome assegnato all'immagine allegata nel pacchetto di esportazione (attualmente `immagine-` seguito dall'ID dell'asset). Se il segnaposto corrisponde a un'immagine PNG/JPEG pronta, l'immagine viene inserita in quel punto del documento, prima del paragrafo successivo.

## Comportamento di ripiego

- Se il segnaposto non corrisponde a un allegato disponibile, il DOCX conserva la descrizione testuale.
- Le immagini non richiamate da un segnaposto vengono comunque aggiunte in fondo, evitando di perderle.
- Il PDF segue la stessa regola: immagini riconosciute inline, altre immagini in coda.
- Sono mantenuti i limiti già applicati: massimo 10 immagini, 12 MB per immagine e 32 MB complessivi durante la lettura degli allegati.

## Test

Aggiunto un test Android strumentato che verifica l'ordine nel DOCX: immagine incorporata al segnaposto prima del testo successivo. Restano necessari i controlli CI e la prova su dispositivo reale. Nessun APK è stato generato.
