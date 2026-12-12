# Android signing and final APK release — SuperIA

## Stato corrente: APK finale autorizzato in modo condizionato, ma non pronto

L'utente ha autorizzato la creazione di un APK stabile per provare meteo e nuove funzioni, ma soltanto quando il backend necessario è realmente disponibile e i controlli finali sono superati. Non creare un APK che mostri la funzione meteo senza poter interrogare il backend.

Al controllo del 7 dicembre 2026, i cinque workflow CI del ramo `integration/magiciaedit-audit` sono verdi. Il backend di produzione, però, non è ancora provisionato: `services/api/wrangler.jsonc` contiene ancora `REPLACE_WITH_HYPERDRIVE_CONFIG_ID`, `workers_dev` è disabilitato e non esiste un workflow di deploy produzione verificato. Il workflow Android presente è di sola validazione e non assembla APK. La disponibilità dei quattro GitHub Actions Secrets di firma non può essere verificata dal repository.

Quindi l'autorizzazione dell'utente non equivale a dichiarare superato il gate tecnico: non assemblare né distribuire APK finché backend HTTPS e firma stabile non sono verificati.

## Gate obbligatorio prima della firma

Una build definitiva potrà essere assemblata soltanto dopo che tutte le funzioni incluse nel test richiesto sono implementate e verificabili end-to-end: almeno backend HTTPS e database persistente, rate limiting reale, pairing/autenticazione/revoca, meteo Open-Meteo, ricerca online e traffico CCISS, gestione errori, privacy e collaudo su dispositivo reale. Le funzionalità provider e failover non devono essere presentate come attive se non hanno superato i rispettivi gate gratuiti e hard-stop.

## Identità Android

- Application ID attuale: it.superiaprivata.app.
- Il nome visibile del prodotto è SuperIA.
- Non modificare applicationId, namespace o package Kotlin senza un piano di migrazione e autorizzazione esplicita: una modifica può interrompere aggiornamenti, firma, dati locali e identità installata.

## Regole per il futuro APK definitivo

- Usare una chiave di firma persistente e conservarne un backup offline sicuro.
- Non inserire keystore, password, token o chiavi provider nel repository.
- Conservare le credenziali di firma esclusivamente nei GitHub Actions Secrets solo quando il gate APK sarà stato superato e la release autorizzata.
- Verificare firma, application ID, versionCode, aggiornamento in-place e integrità dell'artefatto prima di consegnare l'APK.
- Non produrre APK multipli o intermedi: una sola build finale dopo il completamento della chat online.