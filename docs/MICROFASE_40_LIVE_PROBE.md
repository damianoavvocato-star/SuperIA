# Microfase 40 — probe live protetta per la prima risposta AI

## Obiettivo

Preparare un controllo operativo ripetibile che distingua:
- endpoint HTTPS raggiungibile;
- database, autenticazione, idempotenza e store condivisi effettivamente pronti;
- provider gratuito configurato;
- probe upstream realmente riuscita.

Lo script non sostituisce il test chat Android e non crea/deploya risorse.

## File

- `scripts/probe_live_free_chat.py`

## Uso

Impostare localmente, nella propria shell o nel secret store del proprio ambiente, le variabili:
- `SUPERIA_BACKEND_URL`: URL HTTPS pulito del gateway pubblico/edge, senza credenziali, query o frammenti;
- `SUPERIA_ADMIN_TOKEN`: token amministratore del backend.

Non inserire questi valori in GitHub, nel codice, in issue o in chat. Lo script non li stampa.

Controllo non distruttivo, senza invio di prompt:
```bash
python scripts/probe_live_free_chat.py
```

Solo dopo aver verificato account e piano gratuito e aver autorizzato esplicitamente il consumo di una richiesta:
```bash
python scripts/probe_live_free_chat.py --run-inference
```

Il secondo comando invia al massimo una richiesta breve a `POST /api/v1/admin/provider-probe`, poi ricontrolla la readiness. Non effettua retry automatici e non tenta provider a pagamento.

## Protezioni

- HTTPS obbligatorio; URL con userinfo/query/fragment rifiutati.
- Redirect HTTP rifiutati.
- Token passato solo nell'header Bearer; mai stampato.
- Risposte limitate a 256 KiB e JSON object.
- Nessuna inferenza senza il flag esplicito `--run-inference`.
- Nessun deploy, provisioning, pairing, modifica di segreti o attivazione del flag di protezione edge.
- Il provider deve risultare `configured_not_probed`; la readiness infrastrutturale deve avere database, device auth, idempotenza e shared stores su `ok`.
- La probe deve restituire `status=responding` e `probe=passed`; dopo la probe la readiness deve essere `ready` con `fresh_probe_passed`.

## Limiti

Il superamento di questo script dimostra solo la probe backend. Non dimostra ancora che:
- l'edge guard remoto abbia superato i test D1/429/fail-closed;
- il pairing Android sia attivo e sicuro;
- l'app Android invii una chat e mostri delta SSE e evento done;
- la seconda domanda mantenga il contesto.

Questi passaggi restano obbligatori prima di qualsiasi APK. Il backend attualmente dichiara Cloudflare Workers AI come unico provider di produzione; gli altri adapter non costituiscono una rotazione production-ready.

## Stato della microfase

Script aggiunto al repository. Non eseguito contro un backend reale perché non sono stati forniti/attivati account, risorse o credenziali operative; nessuna quota consumata. Nessun APK creato.
