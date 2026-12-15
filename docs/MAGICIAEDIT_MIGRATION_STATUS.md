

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


## Stato CI e avvio collaudo strumentale — 14 dicembre 2026

Sul commit `e9971829edd9ac0a93df44be662ff3628f9955ab` risultano completati con successo tutti e cinque i workflow di validazione:
- test backend;
- test runtime API Cloudflare;
- Android fast checks;
- test Android e compilazione dei test strumentali;
- validazione Android senza generazione APK.

Il test `EditorCrossfadePrototypeInstrumentedTest` compila, ma questi workflow non lo eseguono su un emulatore: il rendering non è quindi ancora verificato.

È stato aggiunto il workflow `.github/workflows/android-instrumented-emulator.yml` sul branch di migrazione (commit `e97c151369b72ac4ec581ed59577ead9a8c984b8`). Il workflow avvia un emulatore Android API 35 ed esegue `connectedDebugAndroidTest`, caricando i report anche in caso di fallimento. **Il suo esito deve ancora essere verificato**; non dichiarare il crossfade superato finché non termina con successo e i report confermano il test specifico.

Nessun APK viene assemblato da questo workflow. La PR #1 resta draft e non unita; `main` non è stato modificato e il repository sorgente MagicIAedit resta conservato.


## Diagnostica emulatore CI — 15 dicembre 2026

La prima esecuzione del workflow emulator `49393572165` è fallita prima dell'avvio dei test: il runner Linux non disponeva di accelerazione hardware/KVM e l'emulatore Android terminava con `Software CPU emulation (-accel off) is not supported`. Non è un errore del test crossfade e nessun test strumentale è stato eseguito.

Nel commit `9e1913fdc21539a310e698b8d610827915375eb0` il workflow è stato corretto impostando `ANDROID_I_WANT_MY_TCG=yes`, opzione prevista dall'emulatore per consentire la traduzione software TCG sui runner senza accelerazione hardware. La nuova esecuzione non risulta ancora disponibile nei run associati al commit al momento dell'aggiornamento: verificare che parta e completarla prima di considerare superato il test.

## Seconda diagnosi emulatore CI — 15 dicembre 2026

La run emulator `49557760019` è terminata con `failure`. I log ora sono disponibili e mostrano che:
- l'emulatore API 35 ha completato il boot (proprietà `sys.boot_completed=1`);
- prima dell'esecuzione di `connectedDebugAndroidTest`, l'action ha tentato di disattivare le animazioni con comandi `adb shell settings put global ...`;
- il comando relativo alle impostazioni ha restituito `Broken pipe (32)` e ADB è terminato con exit code 224;
- il comando Gradle dei test non risulta avviato e non sono stati generati report/artifact.

Quindi questa run **non ha eseguito né superato né bocciato il test crossfade**: è fallito il setup post-boot dell'emulatore. Nel commit `28e8af4d82785dddb6f872d8d01659b0856d86cc` è stato impostato `disable-animations: false` per evitare i comandi ADB di modifica delle animazioni. La prossima run deve confermare che il runner arrivi effettivamente a `connectedDebugAndroidTest` e produca i report.

Nessun APK generato; PR #1 ancora draft/non unita; `main` invariato; repository sorgente MagicIAedit conservato.
