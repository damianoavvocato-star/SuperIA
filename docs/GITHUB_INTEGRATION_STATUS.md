# Stato integrazione GitHub in SuperIA

## Incremento Android inserito nel branch di lavoro

La schermata Impostazioni ora include il collegamento GitHub tramite OAuth Device Flow:
- usa il Client ID pubblico di una OAuth App configurata dall'utente con Device Flow attivo;
- chiede gli scope public_repo e workflow, senza client secret nell'APK;
- mostra il codice temporaneo e apre la pagina ufficiale https://github.com/login/device;
- verifica il token interrogando /user;
- conserva il token cifrato AES-GCM con chiave non esportabile Android Keystore;
- permette la disconnessione e rimozione della credenziale locale.

Il client API Android implementa:
- elenco dei repository pubblici autorizzati;
- creazione di repository pubblici;
- creazione di branch a partire dal branch base scelto;
- lettura dello SHA di un file e scrittura/aggiornamento tramite commit;
- avvio esplicito di workflow GitHub Actions e lettura dell'ultima run.

Le funzioni di scrittura sono operazioni esplicite: non eseguono push, build, merge o deploy automaticamente. Il chiamante dovrà mostrare repository, branch, file e diff e ottenere conferma prima della scrittura o dell'avvio di Actions.

## Configurazione una tantum richiesta

Per collegare l'account:
1. In GitHub aprire Settings → Developer settings → OAuth Apps e creare una OAuth App personale per SuperIA.
2. Abilitare Device Flow nella configurazione dell'app OAuth.
3. Copiare il Client ID (non il client secret).
4. In SuperIA aprire Menu → Impostazioni → Collega GitHub e incollare il Client ID.
5. Avviare il collegamento, inserire su GitHub il codice temporaneo mostrato da SuperIA e completare la conferma nell'app.

Il flusso attuale è limitato ai repository pubblici. Non richiede accesso ai repository privati e non deve essere esteso a repo senza una scelta esplicita e un controllo dei permessi più ampio. Le Actions restano soggette a quote, limiti e policy GitHub; non si promettono minuti gratuiti illimitati.

## Limiti ancora aperti

- La schermata Impostazioni ora può caricare e selezionare repository pubblici e creare un nuovo repository pubblico dopo conferma esplicita. La revisione diff prima della scrittura è ancora da implementare.
- L'assistente chat non è ancora collegato a un agente che trasformi automaticamente una richiesta in piano, file, commit e build; il selettore repository è per ora nelle Impostazioni.
- La creazione repo/branch, la scrittura file e il dispatch Actions sono disponibili come client API, ma vanno integrati in un flusso UI confermato.
- Non è stato eseguito un collegamento OAuth reale con un account di test.
- Non è stato eseguito un push di prova o un workflow dispatch dall'app.
- Non è stato prodotto un APK di questa versione.

## Sicurezza e comportamento

- Non incorporare client secret, token statici o chiavi private nell'app o nel repository.
- Non mostrare o registrare token nei log.
- Non inviare il contenuto dei repository a provider AI esterni senza consenso specifico.
- Creare branch di lavoro separati; non modificare main automaticamente.
- Richiedere conferma prima di scrivere file, avviare workflow, pubblicare release, fare merge o deploy.
- Mostrare errori HTTP, permessi mancanti e rate limit senza simulare successi.
