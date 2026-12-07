# Esportazione PDF e DOCX dalla chat — 7 dicembre 2026

## Funzioni aggiunte

Ogni risposta non vuota di SuperIA offre tre formati di salvataggio:
- **Markdown (.md):** mantiene il testo Markdown prodotto dal modello.
- **PDF (.pdf):** crea un PDF multipagina con testo selezionabile, titolo, intestazioni, elenchi semplici e numerazione delle pagine.
- **Word (.docx):** crea un pacchetto Office Open XML con paragrafi, stili titolo/intestazioni e righe elenco semplici.

L'utente sceglie la destinazione tramite il selettore documenti Android. Le scritture vengono eseguite su dispatcher IO e gli errori sono mostrati nell'interfaccia.

## Limiti attuali

Questa è una prima esportazione testuale. Tabelle complesse, immagini incorporate, intestazioni/piè di pagina avanzate, indice automatico, layout editoriale e conversione fedele di ogni estensione Markdown non sono ancora supportati. Il PDF esegue il wrapping delle righe, ma non è un motore di impaginazione tipografica completo. Il DOCX usa stili Word essenziali, senza immagini o tabelle native.

Non è stata introdotta alcuna API a pagamento, account obbligatorio o upload cloud. Google Docs resta una condivisione Android, non una sincronizzazione OAuth diretta.

## Verifiche

- Test unitari del pacchetto DOCX: verifica ZIP Open XML, parti richieste, titolo, intestazioni e escaping XML.
- Test di esportazione Markdown: nomi file, contenuto, estensione e casi vuoti.
- Workflow Android, backend e runtime API in esecuzione sul branch di integrazione; nessun APK generato.

Branch: `integration/magiciaedit-audit`. Il branch `main` resta invariato.
