

## Verifica test crossfade strumentale — commit 20da79b — 14 dicembre 2026

Sul commit `20da79b5d9403b1fab06c9f9562bec91f2c37644` sono terminati con esito positivo tutti e cinque i workflow:
- Android fast checks (test unitari);
- SuperIA Android tests (test unitari e compilazione dei test strumentali);
- SuperIA Android validation (no APK);
- Backend tests;
- Cloudflare SuperIA API runtime tests.

È stato aggiunto `EditorCrossfadePrototypeInstrumentedTest.kt`: il test prepara due immagini sintetiche rosse e blu, le tratta come clip statiche con overlap, avvia l'export Media3 e analizza un frame intermedio con `MediaMetadataRetriever` per verificare la presenza di una miscela dei due colori. Il test è stato compilato dalla CI, ma **non risulta ancora eseguito su un dispositivo/emulatore**: non va considerato superato.

Questa fixture verifica il percorso di composizione con immagini statiche convertite in clip, non ancora il caso richiesto con due file MP4 sorgente distinti. Restano da eseguire:
1. test strumentale su emulatore o dispositivo, verificando l'esito effettivo dell'export e i frame;
2. fixture con due veri video MP4 distinti, analisi dei frame prima/durante/dopo l'overlap;
3. test separati per audio, sincronizzazione e confronto preview/export;
4. collaudo sul dispositivo Android fisico.

La PR #1 è ancora aperta, in bozza e non unita. `main` non è stato modificato; nessun APK è stato generato; il repository sorgente MagicIAedit resta conservato. Il planner di produzione continua a bloccare le transizioni.


## Test crossfade con sorgenti MP4 distinte — 14 dicembre 2026

Il commit `25a3ba5955f8d9d2131f9075d23c901fa2a7685a` sostituisce la fixture strumentale precedente con un test più vicino all'uso reale:
- genera due PNG sintetici distinti (rosso e blu);
- esporta ciascuna immagine in un file MP4 autonomo tramite Media3;
- riapre i due MP4 come sorgenti video e li passa al prototipo crossfade con un overlap di un secondo;
- esporta la composizione finale e legge tre fotogrammi: prima dell'overlap, durante la dissolvenza e dopo;
- verifica che prima prevalga il rosso, durante siano visibili entrambi i contributi e dopo prevalga il blu.

**Stato:** il test è stato aggiunto al branch, ma non è ancora stato eseguito. La CI deve almeno compilare il nuovo test; l'esecuzione effettiva richiede un emulatore o un dispositivo con Android Instrumentation. I due MP4 sono file sorgente distinti, ma derivano da immagini sintetiche: non coprono ancora codec, frame rate e audio di video registrati da fotocamera. Il test non prova la dissolvenza audio né la parità preview/export.

Il planner di produzione continua a bloccare le transizioni. Nessun APK è stato generato, `main` non è stato modificato, la PR resta draft e il repository sorgente MagicIAedit è conservato.
