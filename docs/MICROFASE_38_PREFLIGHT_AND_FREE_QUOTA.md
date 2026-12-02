# Microfase 38 — preflight fail-closed Cloudflare e verifica quota AI

Data: 2 dicembre 2026  
Obiettivo prioritario: arrivare alla prima risposta AI reale nella chat online. Nessun APK in questa fase.

## Intervento realizzato

- Aggiunto `scripts/check_cloudflare_free_config.py`.
- Il controllo legge soltanto i due file Wrangler versionati; non legge segreti, non contatta Cloudflare, non crea risorse e non esegue deploy.
- Verifica che l'API Worker resti privata (`workers_dev=false`), che `SUPERIA_FREE_ONLY=true`, che il pairing resti fail-closed, che il cap CPU sia 10 ms, che il binding AI sia quello nativo e che il Worker edge sia l'unico ingresso pubblico.
- Verifica che il Service Binding punti a `superia-api`, che i binding Hyperdrive/D1 siano presenti e che gli ID delle risorse restino placeholder fino alla verifica degli account gratuiti.
- Verifica che il repository contenga soltanto l'URL PostgreSQL sentinella inutilizzabile, non una connessione reale.
- Integrato il controllo nel workflow `Cloudflare SuperIA API runtime tests`; il workflow si attiva anche quando cambia lo script o la configurazione edge.

## Perché il gate rimane chiuso

Il controllo statico non sostituisce le prove remote. Con gli ID Hyperdrive e D1 ancora placeholder, il deploy resta intenzionalmente bloccato. Non è stato eseguito alcun deploy né è stata consumata alcuna quota AI.

## Verifica ufficiale dei limiti Cloudflare (2 dicembre 2026)

- Workers Free: 100.000 richieste al giorno e 10 ms CPU per richiesta. Un Worker che supera ripetutamente il limite CPU può essere terminato; non si deve passare al piano Paid per risolverlo.
- Workers AI: allocazione gratuita complessiva di 10.000 Neurons al giorno. Superata la quota, le ulteriori operazioni falliscono sul piano Free; l'utilizzo oltre soglia richiede Workers Paid. SuperIA deve quindi fermarsi o usare un altro provider gratuito già approvato, mai fare upgrade.
- La documentazione Cloudflare elenca `@cf/zai-org/glm-4.7-flash` tra i modelli disponibili sul piano Free; resta da verificare che sia abilitato nell'account effettivo e che la richiesta reale funzioni.

Fonti ufficiali:
- https://developers.cloudflare.com/workers/platform/limits/
- https://developers.cloudflare.com/workers-ai/platform/pricing/
- https://developers.cloudflare.com/changelog/product/workers-ai/

## Esito e criteri residui

- Preflight di configurazione aggiunto e collegato alla CI; esito CI del nuovo commit da attendere/verificare.
- La configurazione è ancora deliberatamente non pronta al deploy perché mancano gli ID reali di Hyperdrive e D1.
- Restano da verificare account Cloudflare senza metodo di pagamento, Neon Free, binding remoti, protezione edge, CPU time remoto e prima inferenza AI reale.
- La chat online non è ancora dimostrata funzionante.
- Nessun APK generato. Il primo APK si autorizza soltanto dopo una risposta AI reale ottenuta dalla chat SuperIA e il superamento dei test end-to-end concordati.
