

## Verifica test crossfade strumentale — commit 20da79b — 14 dicembre 2026

Sul commit `20da79b5d9403b1fab06c9f9562bec91f2c37644` sono terminati con esito positivo tutti e cinque i workflow di validazione. Il test strumentale era stato aggiunto ma non ancora eseguito su emulatore.

## Test crossfade con sorgenti MP4 distinte — 14 dicembre 2026

Il test `EditorCrossfadePrototypeInstrumentedTest` genera due immagini sintetiche rosse e blu, le esporta in due MP4 autonomi, riapre i file come sorgenti video e prova una composizione con overlap di un secondo. Analizza fotogrammi prima, durante e dopo l'overlap. I file MP4 sono sintetici e non coprono video reali da fotocamera, audio o parità preview/export. Il planner di produzione continua a bloccare le transizioni.

## CI e avvio collaudo strumentale — 14 dicembre 2026

Sul commit `e9971829edd9ac0a93df44be662ff3628f9955ab` tutti e cinque i workflow non strumentali erano passati. Il workflow emulatore API 35 è stato aggiunto per eseguire `connectedDebugAndroidTest`; i primi tentativi erano falliti nel setup dell'emulatore.

## Diagnostica emulatore CI — 15 dicembre 2026

La run `49393572165` era fallita per assenza di KVM; il workflow è stato configurato con `ANDROID_I_WANT_MY_TCG=yes`. La run `49557760019` era poi fallita nel setup ADB post-boot; è stato impostato `disable-animations: false`.



## Terza diagnosi emulatore CI — 15 dicembre 2026

La run emulator `49564087865` ha completato il boot dell'emulatore e ha avviato `connectedDebugAndroidTest`. Gradle ha compilato l'app e l'APK androidTest; il processo Android Instrumentation è però terminato con `Process crashed` prima di avviare i test. Il report XML indica `tests=0`: nessun test è stato eseguito, quindi il crossfade non è né promosso né bocciato.

L'artifact diagnostico `16892293961` contiene report XML, log UTP e informazioni dispositivo, ma non i file logcat/dumpsys previsti. Il log UTP conferma l'installazione di app e test APK e l'avvio del driver; non contiene una causa nativa/Java del crash. Non è quindi corretto attribuire il crash all'app o al crossfade senza logcat.

Nel commit `66288d3411828af70cacba7e2ce007debc7ae416` il workflow usa ora un `trap EXIT` per acquisire logcat, processi, memoria e permessi della directory di output anche quando Gradle termina con errore. La prossima esecuzione deve verificare che questi file siano effettivamente caricati e permettere di individuare la causa del crash.

I cinque workflow non strumentali sul commit precedente `787a837` sono passati; il test su emulatore resta fallito con zero test eseguiti. Nessun APK di rilascio generato; PR #1 ancora draft/non unita; `main` invariato; repository sorgente MagicIAedit conservato.


Nessun APK di rilascio generato; PR #1 ancora draft/non unita; `main` invariato; repository sorgente MagicIAedit conservato.
