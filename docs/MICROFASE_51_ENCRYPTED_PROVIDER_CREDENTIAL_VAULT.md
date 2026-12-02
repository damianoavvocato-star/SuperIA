# Microfase 51 — vault cifrato per credenziali provider

Data: 2 dicembre 2026  
Stato: implementazione isolata; non collegata ancora al router chat.

## Obiettivo

Preparare il componente server-side necessario per conservare in modo sicuro la chiave OpenRouter ottenuta dopo il collegamento ufficiale PKCE. La chiave non deve finire nell'APK, nel repository, nei log o in chiaro nel database.

## Modifiche

- Aggiunto `services/api/src/app/provider_credentials.py`.
- Cifratura AES-256-GCM tramite PyCryptodome già presente nelle dipendenze backend.
- Chiave principale richiesta da `SUPERIA_PROVIDER_VAULT_KEY`, esattamente 32 byte espressi come 64 caratteri esadecimali; se manca o è malformata, il vault si blocca.
- Cifratura autenticata con AAD legata alla coppia dispositivo/provider: impedisce di spostare un ciphertext su un altro dispositivo o provider.
- Tabella `provider_credentials` con ciphertext, nonce e tag; nessuna chiave provider in chiaro.
- Isolamento per `device_id`, upsert, verifica presenza e cancellazione esplicita per disconnessione.
- In questa fase il vault accetta solo provider ID `openrouter` e chiavi nel formato `sk-or-v1-`; non esegue ancora OAuth o richieste di inferenza.
- Aggiunti test per round-trip, cifratura a riposo, isolamento, sostituzione, cancellazione, chiave principale errata/mancante, integrità AAD e PostgreSQL CI opzionale.

## Vincoli di sicurezza e costi

- Il segreto principale deve essere generato e conservato nel secret manager del backend; non va mai inserito in GitHub come file o distribuito nell'app Android.
- La chiave OpenRouter è controllata dall'utente e può spendere eventuali crediti. Il futuro router dovrà accettare esclusivamente modelli con suffisso `:free`, non usare crediti acquistati, non abilitare modelli a pagamento e fermarsi quando la quota gratuita termina.
- L'OAuth PKCE OpenRouter è un collegamento di account, non un'autorizzazione che rende gratuita l'inferenza. L'utente deve essere informato che OpenRouter richiede un account.
- Le varianti gratuite OpenRouter hanno limiti documentati e policy dati dei provider a valle non uniformi. Non abilitare contenuti sensibili o privati finché non è definita una scelta esplicita e trasparente dei provider/modelli ammessi.
- Nessun segreto, account, credito, metodo di pagamento o richiesta live è stato creato/usato.

## Cosa manca

1. Endpoint protetti per avvio PKCE, verifica state e scambio codice.
2. Persistenza server-side dello state PKCE con scadenza e uso singolo.
3. Collegamento del vault al router per-device senza condividere chiavi tra utenti.
4. Filtraggio dinamico dei modelli `:free` e hard-stop su 402/429/quote.
5. Test CI e poi una prova controllata di collegamento/inferenza; nessun APK finché non esiste una risposta reale e un secondo turno funzionante.

## Fonti

- Guida OAuth PKCE OpenRouter: https://openrouter.ai/docs/guides/overview/auth/oauth
- Modelli gratuiti e limiti: https://openrouter.ai/collections/free-models/
