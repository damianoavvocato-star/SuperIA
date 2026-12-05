# Piano di integrazione MagicIAedit in SuperIA

Data: 4 dicembre 2026

## Decisione di prodotto
SuperIA diventa l'unica applicazione AI finale. Le capacità utili di Editore Foto e Video IA (nome progetto MagicIAedit) saranno trasferite e adattate in SuperIA. Imperium_Italia resta un progetto separato.

## Stato GitHub verificato
- Repository destinazione: `damianoavvocato-star/SuperIA`, default branch `main`.
- Repository sorgente: `damianoavvocato-star/editore-foto-video-ia`, default branch `main`.
- La branch di sviluppo effettivamente presente nel repository sorgente è `feature/magiciaedit-cloud-foundation`; non è stata trovata una branch chiamata `MagicIAedit`.
- PR sorgente #1 è aperta in Draft: “Add cloud MagicIAedit planning foundation”.
- Il README sorgente descrive un prototipo Flutter multipiattaforma con home studio, selezione media, preview foto, riproduzione video, zoom, localizzazione IT/EN/FR/ES/AR, modelli di progetto/timeline, operazioni di editing non distruttivo, impostazioni export, contratti renderer, orchestrazione AI, libreria progetti e sessione undo/redo.
- Il README dichiara esplicitamente che rendering/export effettivi, editing pixel/audio, renderer concreto, provider AI reale e alcune integrazioni non sono ancora completati. Account/Premium/referral sono presenti come scaffolding e non vanno trasferiti perché incompatibili con SuperIA free-only.
- La branch sorgente contiene inoltre una PR draft per fondazione cloud e pianificazione MagicIAedit; il provider è inattivo finché non vengono configurate credenziali backend.

## Regole di migrazione
1. Nessuna cancellazione o rinomina del repository sorgente durante l'audit o il trasferimento.
2. Non modificare il `main` del repository sorgente.
3. Conservare repository, branch, PR e cronologia come backup finché ogni componente utile non è stato trasferito, adattato e verificato in SuperIA.
4. Non copiare indiscriminatamente il progetto Flutter nella app Android nativa Kotlin/Compose: trasferire contratti, modelli, algoritmi puri, test e logica compatibile; riscrivere UI e integrazioni multimediali per Android.
5. Escludere billing, Premium, referral e qualsiasi percorso a pagamento. Nessuna API key nel client; provider solo server-side e con uso gratuito legittimo.
6. Integrare editor foto/video/audio, timeline, operazioni non distruttive, undo/redo, export, sottotitoli, traduzione e doppiaggio come moduli della chat SuperIA, mantenendo la chat come interfaccia principale.
7. Ogni trasferimento deve avere inventario sorgente/destinazione, licenze e dipendenze verificate, test e commit tracciabile.
8. APK solo quando le funzioni previste sono implementate e verificate e su richiesta esplicita.

## Fasi operative
- I0: inventario completo di file, dipendenze, test, workflow, asset, licenze e stato PR/branch.
- I1: classificazione: riutilizzabile direttamente, da adattare, da riscrivere, da escludere.
- I2: porting di modelli progetto/timeline e operazioni pure con test Kotlin.
- I3: motore media Android e pipeline export MP4/formati aggiuntivi, con verifica licenze e compatibilità.
- I4: editor immagini, video e audio integrati nel flusso allegati/chat.
- I5: funzioni AI media: sottotitoli, traduzione, doppiaggio, animazione foto/video e provider free-only verificati.
- I6: test funzionali, sicurezza, performance, privacy, formati e dispositivi.
- I7: verifica finale di copertura; solo allora valutare archiviazione o cancellazione del repository sorgente.

## Criterio per ridurre i repository
Obiettivo finale desiderato dall'utente: due repository attivi, `SuperIA` e `Imperium_Italia`. Il repository `editore-foto-video-ia` potrà essere cancellato solo dopo che il trasferimento è completo e verificato, con una copia di backup indipendente e verificata. Fino a quel momento resta intatto. Non eseguire ora alcuna cancellazione.

## Prima attività completata
Creata nel repository SuperIA la branch `integration/magiciaedit-audit` da `main` per lavorare al piano senza alterare la branch principale.
