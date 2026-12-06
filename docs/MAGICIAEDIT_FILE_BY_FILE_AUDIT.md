# MagicIAedit → SuperIA: verifica file per file

Data verifica: 5 dicembre 2026  
Sorgente: `damianoavvocato-star/editore-foto-video-ia`, branch `feature/magiciaedit-cloud-foundation`, tree `c76957b96e7558e65113937f0748af0cf0b6605b`.  
Destinazione: `damianoavvocato-star/SuperIA`, branch `integration/magiciaedit-audit`, tree `b6faad6baa39b854e75487702008d7c169dd12b4`.

## Risultato verificabile

- File sorgente censiti: **176**.
- File nella destinazione al momento del confronto: **244**.
- Percorsi con nome identico in entrambi i repository: **2** (`.gitignore`, `README.md`). Questo confronto per nome non misura la migrazione funzionale: SuperIA è Kotlin/Compose e il sorgente è Flutter/Dart + Python, quindi le equivalenze sono state portate o vanno riscritte con percorsi e tecnologie diversi.
- Non è stata copiata l'intera cartella Flutter né il backend Python dentro l'app Android: sarebbe una falsa migrazione e introdurrebbe un secondo stack, account/crediti e dipendenze non desiderate.
- La licenza del repository sorgente non è stata trovata nel percorso root esaminato (richiesta LICENSE restituisce 404). Fino alla verifica dei diritti, il codice sorgente non va copiato in blocco: si possono reimplementare comportamenti documentati e modelli indipendenti, dopo controllo legale/licenza.
- Nessun file del repository sorgente è stato modificato; `main` di SuperIA non è stato modificato; nessun APK creato.

## Mappa di copertura funzionale

| Dominio sorgente | File | Esito nella destinazione | Decisione |
|---|---:|---|---|
| Modello editor, sessione, timeline, keyframe, import | 11 | **Portato in parte** in Kotlin/Compose: modelli progetto/tracce/clip, operazioni move/trim/split/remove, undo/redo, timeline, salvataggio cifrato per chat, durata media, piani temporali e istruzioni renderer. | Continuare in Kotlin. Il modello dati e le istruzioni non equivalgono a rendering reale. |
| Preview e riproduzione | compresi nei moduli editor/media | **Parziale**: Media3 CompositionPlayer copre solo un sottoinsieme rigorosamente limitato. | Verificare su dispositivo; rifiutare i casi non supportati invece di simulare un risultato. |
| Backend media, upload, FFmpeg, job e storage | 70 file backend | **Non trasferito come backend operativo**. Il renderer sorgente ha implementazioni FFmpeg concrete e test, ma non è collegato end-to-end all'app Flutter e non è un servizio di produzione verificato. | Portare la pipeline in un servizio SuperIA solo dopo scelta hosting, sicurezza, costi, licenze FFmpeg e test. In alternativa valutare motore Android locale. |
| Pianificatore MagicIAedit vision | modelli, workflow, backend e UI | **Parziale**: in SuperIA è presente il riconoscimento intenti multimediali, non un provider vision operativo né un planner che produce una timeline verificata. | Collegare solo dopo provider gratuito verificato; proposta sempre modificabile e approvata dall'utente. |
| Speech, trascrizione, traduzione, sottotitoli e doppiaggio | speech pipeline/job/audio | **Fondazione sorgente soltanto**: contratti e validazione; nessun provider STT/TTS reale incluso. | Integrare provider gratuito reale, estrazione audio, SRT/VTT, revisione e successivamente doppiaggio sincronizzato. |
| Studio generativo, avatar, testo-video e worker | studio, queue, provider, worker | **Non disponibile in SuperIA**. Nel sorgente alcune route/capability sono pianificate o non collegate; Synthesia richiede servizio a pagamento. | Escludere Synthesia dalla rotazione gratuita; non mostrare pulsanti come funzionanti finché non esiste un motore reale. |
| MagicLink | API, schermata e backend | **Non disponibile come flusso completo**; il riconoscimento URL non equivale a estrazione/analisi/traduzione. | Reimplementare riconoscimento sicuro; analisi contenuto solo con fetch sicuro e consenso. |
| Account, Premium, crediti, famiglia, referral, team | account, billing/entitlements, referrals, team | **Esclusi intenzionalmente** dal prodotto SuperIA in quanto legati ad account/crediti/piani/pagamenti del prototipo. | Non trasferire paywall, acquisti, crediti, Premium o referral. |
| Localizzazione e condivisione | l10n, share service | **Parziale/non verificato** nella destinazione. | Portare cataloghi e flussi Android dove utili, mantenendo SuperIA come nome e identità. |
| SmartShield e sicurezza | smart shield, autorizzazioni e test backend | **Copertura da verificare per equivalenza**; non importare la sicurezza server del prototipo come se proteggesse l'app Android. | Riutilizzare requisiti e test, implementare controlli nativi e test negativi. |
| Branding, script e CI Flutter | asset, tool, workflow | **Non trasferiti**, per scelta: branding MagicIAedit e pipeline Flutter non sono pertinenti all'app nativa SuperIA. | Conservare branding SuperIA e CI Android. |
| Documentazione, roadmap e registri | docs e README | **Analizzati e riassunti** nei documenti di migrazione SuperIA; non tutti i documenti sorgente sono stati copiati. | Mantenere un registro unico aggiornato in SuperIA, evitando duplicati e requisiti incompatibili. |

## Censimento completo dei 176 percorsi sorgente

Ogni percorso sotto è stato incluso nel tree GitHub della branch sorgente alla data indicata. Le etichette descrivono il trattamento, non certificano che il relativo componente sia già disponibile agli utenti.

### Root, workflow, branding e pacchetti (17)
- `.github/workflows/flutter-ci.yml` — CI Flutter: non trasferire; sostituire con CI Android SuperIA.
- `.github/workflows/preview-pages.yml` — preview del prototipo: non trasferire come workflow app.
- `.gitignore` — configurazione specifica: confrontare e mantenere ignore SuperIA.
- `ANDROID_BUILD.md`, `CONTRIBUTING.md`, `FLUTTER_TESTING.md`, `GITHUB_UPLOAD_GUIDE.md`, `PHASE4_STATUS.md`, `README.md`, `README_PROGRESS.md` — documentazione sorgente: consultata, non copiare integralmente perché descrive stack e stato MagicIAedit.
- `assets/branding/app_icon.svg`, `assets/branding/magiciaedit_mark.svg` — branding MagicIAedit: escluso.
- `editore_foto_video_ia_github_ready_39.zip` — archivio duplicato del progetto: non importare; la sorgente Git è la base verificabile.
- `pubspec.lock`, `pubspec.yaml` — dipendenze Flutter: non trasferire nel progetto Android nativo.
- `tool/configure_android_branding.py`, `tool/prepare_branding.py` — script branding Flutter: esclusi.

### Backend Python (70)
- `backend/README.md` — analizzato; documenta API, renderer e limiti operativi.
- `backend/__init__.py` — bootstrap Python: non trasferire nell'app Kotlin.
- `backend/accounts.py`, `backend/authorization.py`, `backend/backups.py`, `backend/credits.py`, `backend/entitlements.py`, `backend/referrals.py`, `backend/team_workspace.py`, `backend/totp.py`, `backend/usage_store.py` — account/ruoli/crediti/Premium/team: esclusi dal requisito SuperIA gratuita; requisiti di sicurezza consultabili ma non importare il sistema.
- `backend/job_store.py`, `backend/media_cleanup.py`, `backend/server.py`, `backend/studio_storage.py`, `backend/studio_queue.py`, `backend/studio_worker.py` — backend, storage e job: non deployati né collegati a SuperIA; valutare porting separato dopo hardening.
- `backend/magiciaedit.py`, `backend/magiclink.py`, `backend/studio.py`, `backend/studio_provider.py` — planner/URL/studio/provider: contratti e codice server da adattare; provider vision non configurato.
- `backend/media_audio.py`, `backend/speech_job.py`, `backend/speech_pipeline.py` — estrazione audio e speech: fondazione, nessun provider STT/TTS incluso.
- `backend/requirements.txt` — dipendenze server Python: non aggiungere al client Android.
- `backend/security_key_rotation.py`, `backend/security_notifications.py` — sicurezza server: non equivalente alla sicurezza locale Android.
- Test backend sorgente (da riutilizzare come specifica, non come test SuperIA già passati): `backend/conftest.py`, `backend/test_accounts.py`, `backend/test_accounts_api.py`, `backend/test_api_safety.py`, `backend/test_authorization.py`, `backend/test_backups.py`, `backend/test_credits.py`, `backend/test_entitlements.py`, `backend/test_export_formats.py`, `backend/test_family_api.py`, `backend/test_job_store.py`, `backend/test_magiciaedit.py`, `backend/test_magiclink.py`, `backend/test_media_audio.py`, `backend/test_media_cleanup.py`, `backend/test_media_ownership_api.py`, `backend/test_owner_account_management_api.py`, `backend/test_owner_audit_api.py`, `backend/test_owner_backup_api.py`, `backend/test_premium_api.py`, `backend/test_referral_api.py`, `backend/test_referrals.py`, `backend/test_render_audio.py`, `backend/test_render_cleanup.py`, `backend/test_render_dimensions.py`, `backend/test_render_effects.py`, `backend/test_render_overlays.py`, `backend/test_render_text_overlay.py`, `backend/test_render_transitions.py`, `backend/test_route_registration.py`, `backend/test_security_key_rotation.py`, `backend/test_security_notifications.py`, `backend/test_speech_job.py`, `backend/test_speech_pipeline.py`, `backend/test_studio.py`, `backend/test_studio_provider.py`, `backend/test_studio_queue.py`, `backend/test_studio_queue_api.py`, `backend/test_studio_storage.py`, `backend/test_studio_worker.py`, `backend/test_team_workspace.py`, `backend/test_totp.py`, `backend/test_usage_store.py` — non sono stati eseguiti da questa verifica su SuperIA e non attestano passaggio CI SuperIA.

### Documentazione prodotto (15)
- `docs/ACCOUNT_AUTH_FOUNDATION.md`, `docs/DEVELOPMENT_PLAN_50_AREAS.md`, `docs/FEATURE_AUDIT_2026-11-08.md`, `docs/GITHUB_FIRST_WORKFLOW.md`, `docs/MAGICIAEDIT_BRANDING.md`, `docs/MAGICIAEDIT_OPERATIONS.md`, `docs/MASTER_FEATURE_REGISTER.md`, `docs/MASTER_PROJECT_MAP.md`, `docs/PHASE1_AUDIT_2026-11-26.md`, `docs/ROADMAP_FUTURE_FEATURES.md`, `docs/SECURITY_OPERATIONS.md`, `docs/STUDIO_JOB_ORCHESTRATION.md`, `docs/SYNTHESIA_PROVIDER_INTEGRATION.md`, `docs/preview/home.html`, `docs/preview/index.html` — analizzati come specifica/storia del prototipo; solo requisiti compatibili e verificati vanno riportati nella documentazione SuperIA. Billing, branding MagicIAedit e provider a pagamento restano esclusi.

### App Flutter/Dart (39)
- UI editor e timeline: `lib/editor/editing_operations.dart`, `lib/editor/export_settings_panel.dart`, `lib/editor/keyframe_evaluator.dart`, `lib/editor/magiciaedit_panel.dart`, `lib/editor/project_library_screen.dart`, `lib/editor/remote_export_panel.dart`, `lib/editor/session_timeline_editor.dart`, `lib/editor/timeline_panel.dart` — non copiare Dart; comportamenti portati/da riscrivere in Compose/Kotlin.
- UI account/team/studio: `lib/account/account_premium_page.dart`, `lib/account/account_premium_screen.dart`, `lib/account/account_security_screen.dart`, `lib/studio/home_dashboard.dart`, `lib/studio/magiclink_screen.dart`, `lib/studio/synthesia_studio_screen.dart`, `lib/team/team_studio_screen.dart` — account/Premium/Team e Synthesia esclusi; le schermate studio sono solo riferimento, non funzioni native operative.
- Modelli: `lib/models/account_entitlement.dart`, `lib/models/editor_project.dart`, `lib/models/export_settings.dart`, `lib/models/magiciaedit_plan.dart`, `lib/models/studio_job.dart` — modelli editor/planner da adattare; entitlements/crediti esclusi.
- Media e servizi: `lib/media/import_to_timeline.dart`, `lib/media/media_import_contract.dart`, `lib/services/account_api.dart`, `lib/services/account_entitlement_service.dart`, `lib/services/ai_processing_service.dart`, `lib/services/export_coordinator.dart`, `lib/services/file_sharing_service.dart`, `lib/services/magiciaedit_workflow.dart`, `lib/services/magiclink_api.dart`, `lib/services/project_media_store.dart`, `lib/services/project_store.dart`, `lib/services/remote_media_api.dart`, `lib/services/remote_studio_api.dart`, `lib/services/remote_team_api.dart`, `lib/services/share_plus_backend.dart`, `lib/services/smart_shield_manager.dart` — adattare solo i contratti utili; persistenza sostituita dall'archivio cifrato SuperIA; API remote non attive senza backend e provider reali.
- Stato e localizzazione: `lib/l10n/editor_strings.dart`, `lib/main.dart`, `lib/state/editor_session.dart` — localizzazione/sessione da portare in Kotlin; entrypoint Flutter escluso.

### Test Flutter/Dart (33)
`test/account_api_test.dart`, `test/account_entitlement_test.dart`, `test/account_premium_family_test.dart`, `test/account_premium_page_test.dart`, `test/account_premium_referral_history_test.dart`, `test/account_security_screen_test.dart`, `test/account_usage_summary_test.dart`, `test/ai_processing_service_test.dart`, `test/app_localization_test.dart`, `test/branding_assets_test.dart`, `test/editing_operations_test.dart`, `test/editor_keyframe_test.dart`, `test/editor_project_validation_test.dart`, `test/editor_session_test.dart`, `test/editor_strings_test.dart`, `test/export_coordinator_test.dart`, `test/export_settings_panel_test.dart`, `test/home_dashboard_test.dart`, `test/import_to_timeline_test.dart`, `test/keyframe_evaluator_test.dart`, `test/magiciaedit_panel_test.dart`, `test/magiciaedit_plan_test.dart`, `test/magiciaedit_workflow_test.dart`, `test/project_media_store_test.dart`, `test/project_store_test.dart`, `test/remote_export_panel_test.dart`, `test/remote_media_api_security_test.dart`, `test/remote_media_api_test.dart`, `test/session_timeline_editor_test.dart`, `test/smart_shield_manager_test.dart`, `test/studio_job_test.dart`, `test/team_studio_screen_test.dart`, `test/timeline_panel_test.dart` — usare come casi di accettazione per test Kotlin equivalenti, non conteggiare come test SuperIA eseguiti.

### Dati media (2)
- `media_data/assets/.gitkeep`, `media_data/outputs/.gitkeep` — cartelle vuote placeholder: non contengono media da trasferire.

## Cosa manca davvero prima di dire “trasferito”

1. **Renderer Android completo**: compositing multitraccia, gap, sovrapposizioni, transizioni, keyframe, effetti, testo, mixing audio, sincronizzazione e MP4 export. Media3 CompositionPlayer corrente non copre queste funzioni.
2. **Editor foto completo**: crop, rotazione, livelli, testo, filtri, correzioni, effetti e salvataggio/export reale.
3. **Planner IA reale**: provider vision configurato, gratuito secondo i vincoli utente, privacy/costi verificati, piano JSON validato e approvazione in chat.
4. **Speech reale**: provider STT/translation/TTS gratuito verificato, sottotitoli sincronizzati, traduzione multilingua, doppiaggio e mix finale.
5. **Studio generativo**: solo funzioni con motore effettivo e servizio gratuito verificato; nessuna integrazione Synthesia a pagamento.
6. **MagicLink**: estrazione contenuti da URL in modo sicuro, con limiti SSRF, consenso e supporto siti consentiti.
7. **Esperienza chat**: l'utente deve poter chiedere le operazioni direttamente nella chat; l'editor è un supporto opzionale e non un percorso obbligatorio.
8. **Verifica**: CI sul commit aggiornato, test Android e prova reale su dispositivo; finché non completati, niente dichiarazioni di stabilità o APK.

## Prossimo ordine di lavoro

- **M1 — chiusura del modello/timeline Kotlin**: eseguire CI, correggere gli errori, verificare persistenza/cancellazione e test su device.
- **M2 — motore media Android**: scegliere un'architettura concreta e implementare progressivamente rendering, audio e export.
- **M3 — editor foto e strumenti video**: collegare controlli a elaborazioni reali, non a placeholder.
- **M4 — provider IA gratuiti**: verifica puntuale di condizioni, limiti, chiavi e fallback prima dell'integrazione.
- **M5 — chat orchestrator**: ogni richiesta multimediale dalla chat, con conferma prima delle operazioni distruttive/export.
- **M6 — test completi e rilascio**: solo quando tutte le funzioni concordate sono operative e la verifica Android è superata.

**Stato finale di questa microfase:** censimento dei 176 percorsi completato e decisioni di migrazione documentate. Non significa che 176 file siano stati copiati: significa che ciascun percorso è stato classificato per adattamento, esclusione o riuso come specifica/test. Il repository sorgente va conservato finché la migrazione funzionale non è completata e il backup indipendente verificato.


## Aggiornamento tecnico successivo — 5 dicembre 2026

Il piano di composizione Media3 è stato ulteriormente irrobustito nel branch di integrazione:
- durata effettiva basata sulla sequenza visiva attiva;
- esclusione della durata delle tracce mute;
- rifiuto della traccia audio più lunga della sequenza visiva;
- controllo di offset non validi per immagini e overflow degli intervalli sorgente;
- aggiornamento dell'anteprima quando cambia lo stato READY/IMPORTING o il workspace dell'asset;
- test unitari dedicati aggiunti.

Dettagli e limiti: `docs/MEDIA_ENGINE_MICROPHASE_01.md`. Il renderer resta limitato a una sequenza visiva continua e al massimo una sequenza audio continua. Questa modifica non implementa ancora il montaggio multitraccia completo.


## Aggiornamento 5 dicembre 2026 — microfase motore media 02

Aggiunta la schedule di rendering deterministica `EditorTimelineRenderSchedule` con segmenti per confini clip, avvio transizioni e keyframe. I segmenti conservano layer sovrapposti, gap visivi espliciti e istruzioni ai due estremi; le tracce mute non estendono la timeline. Sono stati aggiunti test unitari dedicati. Dettagli: `docs/MEDIA_ENGINE_MICROPHASE_02.md`.

**Limite:** è una pianificazione renderer-neutral, non ancora compositing GPU, decodifica multitraccia, mixing PCM o export MP4 arbitrario. L'export Media3 continua a usare il sottoinsieme ristretto della microfase 01.


## Aggiornamento — microfase 03 (5 dicembre 2026)

Corretto l'ordine del router multimediale: i formati specifici (Reel/social, presentazioni, dirette, documentari e tutorial) prevalgono ora sulla classificazione generica «crea video/immagine». Aggiunti test di regressione per contenuti Instagram e presentazioni con foto. Dettagli: `docs/MEDIA_ENGINE_MICROPHASE_03.md`.

La precedente CI ha evidenziato un test del router fallito; un job separato ha inoltre ricevuto HTTP 429 da Maven Central durante il download di dipendenze. La correzione è stata inviata, ma la nuova CI deve essere verificata prima di dichiarare i test superati. Il renderer multitraccia reale resta da implementare.


## Microfase media 04 — normalizzazione MIME

- Aggiunto un normalizzatore comune per i MIME type: ignora maiuscole/minuscole, spazi e parametri opzionali (per esempio `Video/MP4 ; codecs=avc1`).
- Anteprima Media3 ed esportatore MP4 ora applicano la stessa normalizzazione prima di verificare video, immagini e audio.
- Aggiunti test unitari per valori con parametri, maiuscole, spazi e valori vuoti.
- Questa correzione evita rifiuti incoerenti di file validi in base al modo in cui Android o un provider documenti scrive il MIME type; non amplia ancora i formati effettivamente decodificabili dal dispositivo.



## Microfase media 05 — clock dei frame CFR

- Aggiunto `EditorFrameClock`: timestamp deterministici calcolati dal numero di frame, senza deriva dovuta all'accumulo di durate arrotondate.
- Generazione lazy, senza allocare un elenco completo di frame; incluso il frame finale parziale e verificati frame rate, indici e overflow.
- Test unitari dedicati a 30 fps, durata non multipla del frame rate, durata zero e limiti.
- Il clock è un componente temporale per il renderer futuro: non esegue ancora decoding, compositing, mixing audio o export.


## Aggiornamento tecnico — microfase media 07 (5 dicembre 2026)

Anteprima e MP4 exporter ora condividono `EditorMediaAssetPreflight`: prima di decifrare asset nella cache temporanea vengono verificati unicità e presenza degli ID, stato READY, MIME compatibile con il tipo di clip, workspace/chat comune, offset delle immagini e durata sorgente. La mappa clip→asset viene poi riutilizzata nella composizione. Sono stati aggiunti test unitari per gli scenari validi e di rifiuto.

Dettagli: [MEDIA_ENGINE_MICROPHASE_07.md](MEDIA_ENGINE_MICROPHASE_07.md).

Questa è una miglioria di preflight e coerenza, non un renderer completo. Restano mancanti compositing multitraccia, gap, sovrapposizioni, transizioni, keyframe e grading applicati, livelli testo, mix audio multitraccia e test su dispositivo. La CI va valutata sul commit finale di questa microfase.


## Aggiornamento 6 dicembre 2026 — microfase multitraccia 08

**Nuovo avanzamento effettivo:** l'esportatore MP4 non è più vincolato a una sola traccia visiva e una audio. Ogni traccia attiva viene convertita in una sequenza Media3 distinta, consentendo sovrapposizioni tra tracce video/foto e composizione di più tracce audio. La validazione rifiuta esplicitamente le strutture non ancora supportate. La preview resta limitata a una sequenza visiva e una audio; questa fase non implementa ancora testo, transizioni/crossfade, keyframe, grading, velocità o vuoti interni alle tracce. Test aggiunti, CI in attesa. Dettagli: [MEDIA_ENGINE_MICROPHASE_08.md](MEDIA_ENGINE_MICROPHASE_08.md).
