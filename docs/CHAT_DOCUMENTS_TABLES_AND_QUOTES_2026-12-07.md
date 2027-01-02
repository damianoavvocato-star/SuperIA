# Miglioramento esportazione documenti — tabelle e citazioni — 7 dicembre 2026

## DOCX

- Le tabelle Markdown delimitate da pipe vengono convertite in tabelle Word native Open XML con bordi e celle.
- La riga separatrice Markdown viene esclusa dai dati.
- La prima riga della tabella riceve lo stile di intestazione.
- Citazioni Markdown `> ` vengono rese con uno stile Word corsivo dedicato.
- Sono riconosciuti anche elenchi numerati semplici.

## PDF

- Le righe di tabelle Markdown vengono mantenute come righe tabulari testuali con separatori di colonna e intestazione evidenziata.
- Le citazioni sono marcate visivamente.
- Il testo continua a essere avvolto in base alla larghezza disponibile e il documento resta multipagina.

## Test e limiti

Il test DOCX verifica che il file ZIP contenga una tabella Word nativa e il testo delle celle, oltre al contenuto citato. I test Android sono in corso sul commit più recente.

Non sono ancora supportati immagini incorporate, tabelle PDF con griglia e larghezze colonna adattive, grafici incorporati o layout editoriali avanzati. Nessun APK è stato generato e il branch `main` non è stato modificato.
