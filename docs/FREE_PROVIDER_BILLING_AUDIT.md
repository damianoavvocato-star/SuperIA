# Audit dei fornitori AI gratuiti — SuperIA

Data della verifica documentale: **23 novembre 2026**.\n\n> **Aggiornamento prevalente 23 novembre 2026:** per Gemini, Groq, Cloudflare Workers AI, OpenRouter e SambaNova fa fede il rapporto [AI_PROVIDER_FREE_TIER_AUDIT_2026-11-23.md](AI_PROVIDER_FREE_TIER_AUDIT_2026-11-23.md), che aggiorna quote, privacy e requisiti account. Nessun provider è attivo: l'approvazione account-level richiede verifica no-card, hard-stop e data policy.

## Regola di ammissione

Un servizio entra nella rotazione di produzione solo se offre un'API realmente utilizzabile con una quota d'uso gratuita autentica, prezzo zero, nessuna carta/metodo di pagamento, nessun acquisto, ricarica in valuta (euro, dollari, dinari o altra moneta), deposito, addebito o passaggio automatico a pagamento. I crediti gratuiti interni al servizio (crediti, token, punti o unità di utilizzo non convertibili in denaro) sono ammessi e vanno consumati prima di passare al provider successivo. Deve fermarsi a quota esaurita e consentire l'uso previsto in Italia/UE. **Sono esclusi i servizi che richiedono o consentono ricariche/addebiti in valuta o che possono generare spese automatiche.** Non si escludono i crediti gratuiti interni non convertibili in denaro: si consumano fino a esaurimento e poi si passa al provider gratuito successivo. Non si usano account multipli o chiavi multiple per aggirare quote e termini.

**Stati:** CANDIDATO = piano gratuito documentato ma da collaudare; CONDIZIONATO = gratuito con restrizioni o modelli a pagamento da escludere; CREDITI GRATUITI = crediti interni non monetari utilizzabili fino a esaurimento; ESCLUSO = API a pagamento/non adatta; NON VERIFICATO = documentazione ufficiale insufficiente. Tutti gli stati diversi da CANDIDATO restano disabilitati.

## Verifica dei 75 nomi della lista iniziale

| N. | Servizio | Esito su prezzo, carta e billing | Decisione |
|---:|---|---|---|
| 1 | Google Gemini API / AI Studio | Free tier limitato; i contenuti Free sono usati per migliorare i prodotti Google. Paid/grounding può introdurre costi. | NON APPROVATO per chat privata senza consenso esplicito. |
| 2 | GroqCloud | Free con limiti per modello; Developer richiede metodo di pagamento. Inferenza non conservata per default, ma log temporanei fino a 30 giorni salvo ZDR. | CONDIZIONATO a no-card account-level e ZDR attivo. |
| 3 | Cloudflare Workers AI | 10.000 Neurons/giorno su Free; oltre quota le richieste falliscono. Alcuni modelli richiedono billing. Inferenza stateless: zero retention e no training. | CANDIDATO prioritario, solo modelli Free e no-card verificato. |
| 4 | Mistral La Plateforme | Free mode per Vibe/Studio; chiavi e uso API richiedono attivazione billing e pay-as-you-go. | ESCLUSO dall'API gratuita. |
| 5 | SambaNova Cloud | Il piano Free richiede aggiunta di metodo di pagamento e acquisto crediti. | ESCLUSO. |
| 6 | NVIDIA NIM / Build | Accesso sviluppatori/prototipazione documentato; non è stata chiarita ufficialmente per tutti i modelli l'assenza di carta e billing. | NON VERIFICATO. |
| 7 | Cohere | Chiave Trial gratuita e limitata; chiavi Production e uso live hanno condizioni differenti. | CREDITI GRATUITI finché non viene confermata l'idoneità per produzione. |
| 8 | OpenRouter modelli :free | Free :free senza acquisto, 20 RPM/50 RPD; provider a valle hanno policy dati diverse e Free non offre Data Policy-Based Routing. | NON APPROVATO per chat privata; eventuale uso solo per contenuti pubblici con provider specifico verificato. |
| 9 | Z.AI / Zhipu AI | Listino con prezzi per token; voci promozionali non dimostrano inferenza API gratuita ricorrente. | ESCLUSO per ora. |
| 10 | Ollama Cloud | Pay-as-you-go a pagamento per token; Pro/Max/Team a pagamento. | ESCLUSO dall'inferenza cloud gratuita. |
| 11 | OVHcloud AI Endpoints | Crediti/trial cloud temporanei; risorse cloud attivabili con billing. Nessuna quota API ricorrente senza billing verificata. | ESCLUSO dalla rotazione stabile. |
| 12 | Novita AI | Crediti di utilizzo gratuiti interni al servizio; ammessi solo senza carta, ricariche o addebiti e con blocco a zero. | AMMESSO CON HARD-STOP, da verificare. |
| 13 | SenseNova Token Plan | Piano gratuito riportato da directory secondarie; carta, overage e uso commerciale non verificati su documentazione ufficiale. | NON VERIFICATO. |
| 14 | Synap / Linkrra | Nessuna documentazione ufficiale sufficiente su API gratuita, carta e billing. | NON VERIFICATO. |
| 15 | Liquid AI | Modelli/pesi open source non equivalgono a endpoint cloud gratuito del fornitore. | ESCLUSO come API cloud; modelli valutabili separatamente. |
| 16 | Dots Studio | API gratuita e condizioni di billing non verificate. | NON VERIFICATO. |
| 17 | Braintrust | Gateway/strumenti di osservabilità; non rende gratuita l'inferenza del provider sottostante. | ESCLUSO come provider di modelli. |
| 18 | Alibaba Cloud DashScope / Bailian | Possibili quote per modelli/prodotti specifici; quota ricorrente senza carta e senza billing non verificata. | NON VERIFICATO. |
| 19 | ModelScope | Hub di modelli e demo; API pubblica gratuita per uso app e condizioni non verificate. | NON VERIFICATO. |
| 20 | SiliconFlow | Termini ufficiali presenti, ma nessuna quota API ricorrente senza carta e senza addebiti verificata. | NON VERIFICATO. |
| 21 | Requesty | Gateway multi-provider; il gateway non rende gratuiti i modelli sottostanti. | ESCLUSO come fonte autonoma gratuita. |
| 22 | Kilo Gateway | Modelli gratuiti riportati in alcuni flussi; endpoint gateway, limiti e billing per uso app non verificati. | NON VERIFICATO. |
| 23 | Nous Portal | Quota ricorrente, carta, overage e uso commerciale non verificati. | NON VERIFICATO. |
| 24 | AIHubMix | Gateway multi-modello; quota gratuita con hard-stop a zero costi non verificata. | NON VERIFICATO. |
| 25 | DeepSeek API | Nessun piano API gratuito ricorrente verificato; API a consumo. | ESCLUSO. |
| 26 | Speka | Identità e documentazione ufficiale API gratuita non sufficientemente verificate. | NON VERIFICATO. |
| 27 | InferX | API, piano gratuito e billing non verificati. | NON VERIFICATO. |
| 28 | SCNet | API, piano gratuito e billing non verificati. | NON VERIFICATO. |
| 29 | Aion Labs | Presenza in directory non sufficiente; policy ufficiale API non verificata. | NON VERIFICATO. |
| 30 | LLM7.io | Endpoint gratuito riportato da directory; termini, privacy, limiti e uso commerciale non verificati ufficialmente. | NON VERIFICATO. |
| 31 | Typhoon | Quota API gratuita ricorrente e condizioni di billing non verificate. | NON VERIFICATO. |
| 32 | Vercel AI Gateway | Gateway per modelli terzi; costo inferenza dipende dal provider/modello. | ESCLUSO come provider autonomo gratuito. |
| 33 | Kilo Code | Strumento di coding; eventuali modelli interni gratuiti non sono automaticamente API pubblica riutilizzabile. | NON VERIFICATO come API; non conteggiare separatamente. |
| 34 | OpenCode Zen | Gateway/catalogo; quota inferenza gratuita permanente senza billing non confermata. | NON VERIFICATO. |
| 35 | Nous Research | Modelli/pesi aperti non equivalgono a endpoint cloud gratuito gestito. | ESCLUSO come API cloud per ora. |
| 36 | DeepInfra | Inferenza a consumo; nessuna quota gratuita ricorrente verificata. | ESCLUSO. |
| 37 | Together AI | Crediti gratuiti interni al servizio; ammessi solo se non sono convertibili in valuta e non possono generare addebiti. | AMMESSO CON HARD-STOP, da verificare. |
| 38 | Fireworks AI | Crediti di utilizzo iniziali; ammessi solo se l'account si blocca a zero senza ricarica o addebito in valuta. | CONDIZIONATO, hard-stop da verificare. |
| 39 | Cerebras | Trial di durata limitata con metodo di pagamento richiesto. | ESCLUSO per vincolo no-card/no-charge. |
| 40 | Hyperbolic | Crediti promozionali non dimostrano quota API ricorrente senza carta. | NON VERIFICATO. |
| 41 | Baseten | Deployment/inferenza a consumo; nessun piano gratuito ricorrente verificato. | ESCLUSO. |
| 42 | Replicate | API a consumo; nessuna quota gratuita ricorrente verificata. | ESCLUSO. |
| 43 | Modal | Crediti/compute gratuiti interni; non sono un endpoint chat general-purpose. | AMMESSO per funzioni compatibili, hard-stop da verificare. |
| 44 | AMD Developer Cloud | Risorse/programmi sviluppatori; API inferenza gratuita pubblica non verificata. | NON VERIFICATO. |
| 45 | Kaggle | Notebook e compute con quote; non endpoint API gestito per utenti app. | ESCLUSO dalla rotazione API. |
| 46 | Google Colab | Notebook/compute gratuito limitato; non servizio API di inferenza produzione. | ESCLUSO dalla rotazione API. |
| 47 | Hugging Face Inference Providers | Utenti Free senza crediti mensili; inferenza richiede crediti acquistati o piano superiore. | ESCLUSO come API gratuita. |
| 48 | Kimi / Moonshot AI | Nessuna quota API gratuita ricorrente verificata; prezzi a consumo/promozioni. | ESCLUSO per ora. |
| 49 | ModelScope (duplicato) | Stessa valutazione n. 19; non è capacità aggiuntiva. | NON VERIFICATO. |
| 50 | Novita AI (duplicato) | Stessa valutazione n. 12; crediti promozionali non ricorrenti. | SOLO PROVA. |
| 51 | GitHub Copilot Free | Piano gratuito per coding, non endpoint API per chat SuperIA. | ESCLUSO dalla rotazione chat. |
| 52 | Cursor Hobby | IDE/assistente coding; non endpoint API SuperIA. | ESCLUSO. |
| 53 | Windsurf / Devin Free | IDE/agent coding; non API di inferenza per app. | ESCLUSO. |
| 54 | Devin Free | Agente sviluppo; non endpoint general-purpose per SuperIA. | ESCLUSO. |
| 55 | Amazon Kiro | IDE/strumento sviluppo; non API inferenza gratuita per SuperIA. | ESCLUSO. |
| 56 | Trae | IDE AI; non provider API pubblico per chat. | ESCLUSO. |
| 57 | Bolt.new | Crediti/limiti interni del builder: ammessi per le funzioni integrate se gratuiti e senza addebiti; non è un endpoint chat generico. | NON PROVIDER CHAT; non escluso come strumento. |
| 58 | Lovable | Crediti/limiti interni del builder: ammessi per usare le funzioni Lovable integrate, se disponibili senza pagamenti; non è un endpoint chat generico. | NON PROVIDER CHAT; non escluso come strumento. |
| 59 | Vercel v0 | Generatore UI/app; non endpoint chat gratuito. | ESCLUSO. |
| 60 | Replit Starter | Ambiente sviluppo con quote proprie; non API general-purpose. | ESCLUSO. |
| 61 | Qoder | IDE coding; non API inferenza gratuita per SuperIA. | ESCLUSO. |
| 62 | Antigravity CLI | Strumento sviluppo; non endpoint inferenza gratuito. | ESCLUSO. |
| 63 | Canva Free | Applicazione grafica; non API inferenza per SuperIA. | ESCLUSO. |
| 64 | Figma Starter | Strumento progettazione; non API inferenza per SuperIA. | ESCLUSO. |
| 65 | Framer Free | Website builder; non API inferenza per SuperIA. | ESCLUSO. |
| 66 | Deepgram | Credito iniziale espresso in dollari e successivo pay-as-you-go. | ESCLUSO: credito/consumo denominato in valuta. |
| 67 | AssemblyAI | Trial espresso in dollari; a esaurimento propone upgrade. | ESCLUSO: credito/consumo denominato in valuta. |
| 68 | Google Cloud Speech-to-Text | Quote e condizioni dipendono dal prodotto/periodo; modalità stabile senza billing account non verificata. | NON VERIFICATO; non confondere con Gemini AI Studio. |
| 69 | Groq Whisper | Modello audio dello stesso account Groq n. 2; usa il medesimo piano/quote account. | CANDIDATO come funzione audio di Groq, non provider aggiuntivo. |
| 70 | Cloudflare audio | Modello audio nello stesso budget Workers AI n. 3; consuma le stesse Neurons giornaliere. | CONDIZIONATO, non capacità aggiuntiva. |
| 71 | Hugging Face Spaces | Demo community con disponibilità/risorse non garantite; non API produzione gratuita. | ESCLUSO dalla rotazione produzione. |
| 72 | Kaggle (duplicato) | Stessa valutazione n. 45. | ESCLUSO. |
| 73 | ModelScope (duplicato) | Stessa valutazione n. 19. | NON VERIFICATO. |
| 74 | Liquid AI (duplicato) | Stessa valutazione n. 15. | ESCLUSO come API cloud. |
| 75 | NVIDIA NIM (duplicato) | Stessa valutazione n. 6. | NON VERIFICATO. |

## Nuovi candidati audio aggiunti

| Servizio | Verifica | Decisione |
|---|---|---|
| Cartesia | Piano Free con 20.000 crediti/mese TTS/STT; la pagina prezzi indica licenza per uso commerciale nel piano Pro, non nel Free. | NON ABILITARE in produzione finché i termini Free non autorizzano l'uso previsto. |
| Scaleway Generative APIs | Free Tier di 1.000.000 token e 60 minuti audio; l'eccedenza viene fatturata e il servizio è gratuito durante beta. | ESCLUSO finché non esiste hard-stop senza billing. |
| Gladia | 50 € crediti una tantum; wallet prepagato e funzione auto-top-up. | SOLO PROVA; nessuna carta e auto-top-up disattivato. |
| Speechmatics | Listino documenta pacchetti acquistati e pay-as-you-go con carta; nessuna quota ricorrente gratuita verificata. | ESCLUSO. |

## Prima allowlist da sottoporre a collaudo finale

1. Gemini API: solo piano Free; revisione privacy obbligatoria.
2. Groq: piano Free senza metodo di pagamento.
3. Cloudflare Workers AI: solo modelli Free che non richiedono billing.
4. OpenRouter: solo modelli :free e senza acquisto crediti.
5. SambaNova: account senza metodo di pagamento; verificare produzione.
6. NVIDIA NIM: solo dopo prova documentata no-card/no-billing.
7. Cohere: solo test finché non viene confermata idoneità produzione.
8. Cartesia: solo se il piano Free autorizza l'uso previsto.
9. Deepgram e AssemblyAI: esclusi perché il saldo promozionale è espresso in valuta (dollari).

## Regole obbligatorie nel codice

- Provider attivo solo con crediti/quote gratuiti interni non convertibili in valuta, nessuna carta, nessun addebito/ricarica in valuta, hard-stop a zero e termini approvati.
- Non salvare metodi di pagamento; non fare top-up, upgrade, depositi o acquisti in valuta. I crediti gratuiti interni sono invece ammessi e vanno consumati.
- Non chiamare modelli/endpoint a pagamento.
- Escludere i provider che richiedono ricariche o addebiti espressi in euro, dollari, dinari o altra valuta; non escludere i crediti gratuiti interni non monetari.
- Stato non verificato = provider disabilitato.
- 402, errori billing, quota esaurita o richiesta upgrade = stop; mai tentare pagamenti.
- Rispettare rate limit e condizioni; non aggirare quote con account multipli.
- Non inviare documenti/dati personali finché privacy, training, retention e localizzazione non sono approvati.
- Hosting, database, storage, traffico e dominio devono anch'essi avere costi zero verificati: API gratuita non significa applicazione interamente gratuita.

## Fonti ufficiali consultate

- [Gemini API pricing](https://ai.google.dev/gemini-api/docs/pricing)
- [Firebase AI Logic — requisiti billing Gemini Developer API](https://firebase.google.com/docs/ai-logic/pricing)
- [Groq billing FAQ](https://console.groq.com/docs/billing-faqs)
- [Groq rate limits](https://console.groq.com/docs/rate-limits)
- [Cloudflare Workers AI pricing](https://developers.cloudflare.com/workers-ai/platform/pricing/)
- [Mistral usage and limits](https://docs.mistral.ai/admin/billing-usage/usage-limits)
- [Cohere going live](https://docs.cohere.com/docs/going-live)
- [Cohere rate limits](https://docs.cohere.com/v2/docs/rate-limits)
- [OpenRouter free models](https://openrouter.ai/collections/free-models/)
- [OpenRouter pricing](https://openrouter.ai/pricing)
- [Hugging Face Inference Providers pricing](https://huggingface.co/docs/inference-providers/main/pricing)
- [Ollama Cloud pricing](https://ollama.com/pricing)
- [Novita quickstart](https://docs.novita.ai/guides/quickstart)
- [OVHcloud trial project](https://docs.ovhcloud.com/en/guides/public-cloud/cross-functional/create-a-public-cloud-project)
- [Deepgram pricing](https://deepgram.com/pricing)
- [AssemblyAI free trial FAQ](https://support.assemblyai.com/articles/5370767329-can-i-sign-up-for-free)
- [Cartesia pricing](https://www.cartesia.ai/pricing)
- [Scaleway Generative APIs FAQ](https://www.scaleway.com/en/docs/generative-apis/faq/)
- [Gladia pricing](https://www.gladia.io/pricing)
- [Speechmatics pricing](https://www.speechmatics.com/pricing)

Le condizioni cambiano: verificare di nuovo prima di ogni rilascio e durante l'esercizio.


## Rivalutazione NVIDIA NIM hosted — 2 dicembre 2026

- La dicitura pubblica “Free Endpoint” e l'accesso gratuito al NVIDIA Developer Program riguardano endpoint hosted per prototipazione e sviluppo, non un servizio gratuito idoneo all'uso quotidiano in produzione.
- La FAQ ufficiale NVIDIA definisce produzione qualsiasi uso diverso da sviluppo, test, ricerca o valutazione, includendo espressamente attività non di test che servono utenti finali. La stessa FAQ richiede una licenza NVIDIA AI Enterprise per la produzione; la pagina Run NIM Anywhere ribadisce che l'accesso Developer Program è gratuito per prototipazione, ricerca, sviluppo e test.
- Anche se SuperIA è personale e usata da un solo utente, la chat online continuativa è attività reale non di test che serve un utente finale: non è quindi coperta dal tier gratuito Developer Program.
- Decisione: **NVIDIA NIM hosted escluso dalla rotazione di produzione**. Non chiedere crediti trial/enterprise e non aggiungere endpoint al router. Il self-hosting NIM è una strada distinta ma non applicabile perché SuperIA è stata decisa online-only e senza modelli locali.
- La pagina del catalogo mostra ancora modelli etichettati “Free Endpoint”, ma questa etichetta non supera il limite contrattuale di prototipazione indicato dalla FAQ.
- Fonti ufficiali: [NVIDIA NIM General FAQ](https://docs.api.nvidia.com/nim/docs/product) (accesso gratuito per prototipazione; definizione di produzione e licenza richiesta); [Run NIM Anywhere](https://docs.api.nvidia.com/nim/docs/run-anywhere) (API hosted preview e Developer Program limitato a ricerca/sviluppo/test); [NVIDIA API Catalog](https://build.nvidia.com/explore/discover) (etichette Free Endpoint).
- Nessun account o API key creati, nessuna chiamata live, nessuna quota consumata e nessun provider attivato.


## Rivalutazione Groq e Cloudflare per uso personale reale — 2 dicembre 2026

| Provider | Evidenza ufficiale aggiornata | Decisione |
|---|---|---|
| GroqCloud Free | Il piano Free ha limiti per modello e risponde 429 al superamento; il passaggio a Developer richiede un metodo di pagamento. Tuttavia, il Groq Services Agreement dichiara che Cloud Services e AI Model Services non sono destinati all'uso consumer. | **ESCLUSO dalla produzione SuperIA personale**, nonostante il tier gratuito. L'adapter resta disponibile solo nei test isolati. |
| Cloudflare Workers AI | 10.000 Neurons al giorno nel piano Workers Free; oltre il limite le operazioni falliscono. Il superamento richiede Workers Paid e genera addebiti; alcuni modelli richiedono già un piano/metodo di pagamento. L'inferenza standard ha impegno ZDR e i contenuti non sono usati per addestrare modelli. | **Unico candidato attuale nella allowlist di produzione**, solo modelli che non richiedono billing. Rimane spento finché account Free, assenza di metodo di pagamento, modello, hard-stop e configurazione di logging/storage non sono verificati sull'account reale. |

- Groq: [Services Agreement](https://console.groq.com/docs/legal/services-agreement) (clausola “not for consumer use”); [Billing FAQs](https://console.groq.com/docs/billing-faqs); [Rate Limits](https://console.groq.com/docs/rate-limits); [Your Data](https://console.groq.com/docs/your-data).
- Cloudflare: [Workers AI Pricing](https://developers.cloudflare.com/workers-ai/platform/pricing/); [Workers AI Limits](https://developers.cloudflare.com/workers-ai/platform/limits/); [Data Usage](https://developers.cloudflare.com/workers-ai/platform/data-usage/).
- Nota operativa: ZDR di Cloudflare vale per inferenza standard non stateful; logging, caching, AI Gateway, R2/KV/Durable Objects/Vectorize o altre funzioni stateful possono conservare contenuti. La configurazione SuperIA dovrà evitare tali percorsi per i prompt privati.
- Il codice ora limita `PRODUCTION_PROVIDER_ORDER` a `("cloudflare",)`. Groq resta nell'elenco degli adapter esclusivamente per test; non è selezionabile in produzione.
- Nessun account o metodo di pagamento creato, nessuna API key configurata, nessuna chiamata live e nessuna quota consumata.


## Cloudflare: modello chat e gestione dei limiti — 2 dicembre 2026

- Modello scelto per la prima integrazione chat: `@cf/zai-org/glm-4.7-flash`. La scheda ufficiale lo descrive come modello multilingue (oltre 100 lingue), ottimizzato per dialogo e instruction-following, con contesto 131.072 token, reasoning e function calling; la scheda dichiara Zero Data Retention. È un endpoint Cloudflare-hosted, quindi resta un servizio online e non scarica modelli sul telefono.
- Ristretta la allowlist Cloudflare a questo singolo ID. Rimossa Gemma 4 dall'allowlist applicativa: la versione Cloudflare-hosted era comunque online, non locale, ma non serve introdurre un secondo modello prima di avere completato il primo collaudo.
- Documentazione ufficiale Cloudflare: 10.000 Neurons al giorno nel piano Free; errori `3036` = quota gratuita giornaliera esaurita; `3040` = capacità temporaneamente esaurita; `5035` = modello riservato al piano Workers Paid. Solo `3040` può generare un cooldown breve e un nuovo tentativo; `3036` resta disabilitato fino a verifica manuale, senza suggerire upgrade o pagamenti.
- La pagina prezzi dichiara reset a mezzanotte UTC, ma una segnalazione pubblica aperta nel repository ufficiale Cloudflare documenta casi in cui il blocco quota non è rientrato a mezzanotte. Per non creare richieste ripetute o presumere una riattivazione non certa, SuperIA non riabilita automaticamente la quota giornaliera esaurita: richiede verifica manuale prima di riattivare. La segnalazione non sostituisce la documentazione ufficiale, ma evidenzia un'incertezza operativa.
- Fonti: [GLM-4.7-Flash model card](https://developers.cloudflare.com/workers-ai/models/glm-4.7-flash/); [Pricing](https://developers.cloudflare.com/workers-ai/platform/pricing/); [Errors](https://developers.cloudflare.com/workers-ai/platform/errors/); [Limits](https://developers.cloudflare.com/workers-ai/platform/limits/); [Cloudflare Docs issue #34137](https://github.com/cloudflare/cloudflare-docs/issues/34137).
- Nessuna chiamata live, nessuna API key o account creati, nessuna quota consumata.


## Addendum: nuove capacità gratuite e ricerca web — 2 dicembre 2026

### Tavily Researcher — candidato ricerca web
- La pagina ufficiale prezzi indica 1.000 API credits al mese e nessuna carta richiesta.
- La guida ufficiale aggiornata il 4 novembre 2026 afferma che il piano Researcher non addebita nulla a meno che l'utente non abiliti Pay As You Go; quando i crediti gratuiti finiscono, le richieste si fermano fino al reset o a un upgrade.
- Esito: candidato idoneo in linea teorica per ricerca web, estrazione e crawl. Prima dell'integrazione serve confermare che l'account personale resti nel piano Researcher e che Pay As You Go sia disabilitato. Nessun account o chiave creati.
- Fonti: https://www.tavily.com/pricing ; https://help.tavily.com/articles/8298987937-billing-credits-usage-limits .

### Exa Starter — candidato condizionato
- Pagina ufficiale: 10 crediti mensili più bonus iniziale, senza metodo di pagamento richiesto. Il piano Developer è Pay As You Go e richiede pagamento.
- Esito: non promuovere a provider attivo finché non è dimostrato che Starter si arresti a quota zero e non si converta automaticamente in Developer. Nessun account/chiave creati.
- Fonte: https://exa.ai/pricing .

### Cloudflare Workers AI: capacità e quota
- Catalogo ufficiale: 76 modelli e categorie per generazione testo, embeddings, classificazione, visione, text-to-image, ASR, TTS e traduzione.
- Il piano Free include 10.000 Neurons al giorno condivisi tra i modelli; le richieste oltre soglia falliscono. Il costo in Neurons è specifico per modello. Alcuni modelli richiedono un metodo di pagamento e vanno esclusi; vietato attivare Workers Paid o AI Gateway prepaid.
- Prezzi ufficiali campione: GLM-4.7-Flash 5.500 Neurons/M input e 36.400 Neurons/M output; EmbeddingGemma 2 154 Neurons/M input; BGE-M3 1.075 Neurons/M input; Whisper 41,14 Neurons/minuto audio; Whisper Large v3 Turbo 46,63 Neurons/minuto; MeloTTS 18,63 Neurons/minuto.
- Questi prezzi non equivalgono a modelli separatamente gratuiti: consumano il pool gratuito condiviso e non sono stati testati sul nostro account. La allowlist di produzione resta invariata.
- Fonti: https://developers.cloudflare.com/workers-ai/models/ ; https://developers.cloudflare.com/workers-ai/platform/pricing/ ; https://developers.cloudflare.com/workers-ai/platform/errors/ .

### Software gratuito non-AI
- SearXNG: metamotore AGPL-3.0 gratuito, ma l'auto-hosting richiede un server e le istanze pubbliche non sono garantite.
- Whisper: codice e pesi pubblicati con licenza MIT; non significa inferenza cloud gratuita. L'esecuzione richiede risorse di calcolo e, per la decisione SuperIA, non deve introdurre LLM locali.
- Funzioni deterministiche (PDF, tabelle, calcoli, conversioni, operazioni immagini/video classiche) possono essere aggiunte senza consumare API AI, tenendo conto di licenze, storage, CPU, banda e hosting.
- Fonti: https://github.com/searxng/searxng ; https://github.com/openai/whisper .

Nessun provider aggiunto alla allowlist, nessun account/chiave attivato, nessuna chiamata live o quota consumata.


### Jina AI Reader — candidato lettura URL senza chiave
- Documentazione ufficiale: Reader `https://r.jina.ai` converte URL (inclusi PDF) in testo; limite documentato 20 RPM senza API key. La ricerca `https://s.jina.ai` è bloccata senza chiave; con chiave gratuita i servizi search/embeddings/rerank hanno limiti di token e il saldo può essere ricaricato, quindi non abilitare ricariche.
- Esito: valutare soltanto Reader senza chiave per lettura di URL pubblici, con rate limit locale e protezioni su URL. Non confondere Reader con ricerca web. Nessuna chiamata live.
- Fonti: https://jina.ai/en-US/reader/ ; https://jina.ai/en-US/api-dashboard/rate-limit/ .

### Google Custom Search JSON API — non integrare
- 100 query/giorno gratuite solo per clienti esistenti; chiusa a nuovi clienti e dismissione prevista il 1 gennaio 2027. Oltre quota richiede billing.
- Esito: esclusa per nuova integrazione.
- Fonte: https://developers.google.com/custom-search/v1/overview .


## OpenAlex API keyless — 2 dicembre 2026
- Esito: candidato idoneo per ricerca bibliografica/metadati scientifici, non per ricerca web generale. La documentazione ufficiale dichiara uso base gratuito senza chiave e dati CC0; l'API key gratuita aumenta il budget ma non è necessaria e non viene usata. Le capacità a volume maggiore e il prepaid sono esclusi.
- Implementazione SuperIA: rotta autenticata, massimo 5 risultati, risposta 64 KiB, budget prudenziale globale 80 richieste/giorno UTC, rate limit 20/min globale e 5/min per dispositivo; su HTTP 429 blocco fino al giorno UTC successivo. Nessuna credenziale, account o billing.
- Fonte ufficiale: https://help.openalex.org/api/authentication/ e https://help.openalex.org/api/ .


## Verifica gratuita Crossref e Wikimedia — 2 dicembre 2026
- Crossref: accesso REST pubblico senza registrazione e senza chiave; dati bibliografici disponibili per riuso, ma eventuali abstract possono essere protetti da copyright. Pool Public limitato per query/filtri a 1 richiesta/s e concorrenza 1; SuperIA serializza e limita a 1/s globalmente. Metadata Plus è premium e non viene utilizzato.
- Wikimedia: API soggette ai limiti 2026; limite non identificato 10 richieste/minuto, User-Agent-only fino a 200/minuto secondo la pagina ufficiale, ma SuperIA imposta un cap prudenziale 8/minuto globale e 5/minuto per dispositivo. Nessun account o token.
- Esito: entrambi idonei come strumenti gratuiti entro limiti, non come LLM. La licenza dei contenuti Wikipedia dipende dalla pagina/progetto; il client mostra link di attribuzione.
- Fonti ufficiali: https://www.crossref.org/documentation/retrieve-metadata/rest-api/ ; https://www.crossref.org/documentation/retrieve-metadata/rest-api/access-and-authentication/ ; https://www.mediawiki.org/wiki/Wikimedia_APIs/Rate_limits ; https://www.mediawiki.org/wiki/API:REST_API/Policies .


## Audit arXiv — 2 dicembre 2026
- API legacy arXiv: metadati descrittivi recuperabili, trasformabili e condivisibili; una richiesta ogni 3 secondi e una connessione alla volta per tutte le macchine controllate dall'operatore. SuperIA applica un singolo limite condiviso globale di 1 richiesta/3 secondi, senza distribuire o ruotare IP/istanze.
- L'endpoint non richiede API key né account; nessun PDF viene scaricato automaticamente. I preprint restano soggetti alle rispettive licenze/diritti.
- Fonti ufficiali: https://info.arxiv.org/help/api/user-manual.html ; https://info.arxiv.org/help/api/tou.html .


## Cloudflare Workers AI tramite binding Python — 2 dicembre 2026
- Nuovo percorso tecnico: usare il binding nativo env.AI del Worker, non la REST API con account ID e token. Il progetto di esempio ufficiale Python Workers usa direttamente await self.env.AI.run(...), quindi non è necessaria una API key Cloudflare nell'app o nel backend.
- Modello candidato fissato: @cf/zai-org/glm-4.7-flash. La pagina modello Cloudflare documenta chat multi-turn, 131.072 token di contesto, function calling, reasoning e Zero Data Retention. Il changelog Cloudflare conferma che GLM-4.7-Flash resta disponibile nel piano Workers Free.
- Quota: 10.000 Neurons al giorno sul piano Workers Free; oltre il limite le richieste vengono rifiutate e non viene attivato automaticamente un piano a pagamento. I modelli che richiedono un metodo di pagamento sono esclusi.
- Implementazione in SuperIA: binding opzionale, modello allowlist hardcoded, attivo solo con SUPERIA_FREE_ONLY=true; nessuna chiave provider. Su errore quota 3036 il provider viene disabilitato fino a verifica manuale; 3040 produce cooldown; errore 5035/piano a pagamento produce hard-stop.
- Streaming nativo collegato e verificato nel runtime locale: il binding usa stream=true; il reader JS ReadableStream viene consumato da Python/Pyodide e i chunk passano dal parser SSE bounded da 64 KiB per riga. Una route FastAPI StreamingResponse ha inoltrato due delta e il terminatore done nel test runtime; binding AI simulato, nessuna inferenza reale eseguita.
- Nessuna chiamata di inferenza reale eseguita, nessuna quota consumata, nessun account o binding attivato nel dashboard, nessun deploy.
- Fonti ufficiali: https://developers.cloudflare.com/workers/languages/python/ ; https://github.com/cloudflare/python-workers-examples/tree/main/workers-ai ; https://developers.cloudflare.com/workers-ai/models/glm-4.7-flash/ ; https://developers.cloudflare.com/workers-ai/platform/pricing/ ; https://developers.cloudflare.com/changelog/post/2026-07-28-models-require-workers-paid/ .


## Vincoli Workers Free da verificare prima dell'attivazione — 2 dicembre 2026
- Il piano Workers Free documenta 100.000 richieste/giorno, 10 ms CPU per richiesta, 128 MB memoria, 50 subrequests e 64 MiB di bundle non compresso.
- Il limite di 10 ms riguarda CPU effettiva; l'attesa di rete/DB non conta. Non è ancora misurato il CPU time reale delle route FastAPI/Pyodide di SuperIA su Cloudflare remoto. È un gate tecnico obbligatorio: non passare a un piano Paid se il limite è insufficiente.
- La vecchia soglia compressa 3 MB è stata rimossa il 4 settembre 2026; il limite attuale è 64 MiB non compresso. La CI esegue un dry-run Wrangler per misurare il bundle, senza deploy.
- Fonti ufficiali: https://developers.cloudflare.com/workers/platform/limits/ ; https://developers.cloudflare.com/changelog/product/workers/3/ .


## Database gratuita: Neon Free — verificata 2 dicembre 2026
- Neon Free è permanente, $0/mese e non richiede carta di credito.
- Quota ufficiale per progetto: 100 CU-hours/mese, 1 GB Postgres, 5 GB trasferimento pubblico/mese, 10 branch, autoscaling fino a 2 CU; compute sospende a zero dopo 5 minuti di inattività.
- Hard-stop: al consumo dei 100 CU-hours o dei 5 GB di trasferimento, il compute viene sospeso fino al successivo periodo mensile; oltre 1 GB di storage, le operazioni che aumentano lo storage falliscono. Non serve passare a Launch.
- La configurazione SuperIA già usa PostgreSQL e supporta Hyperdrive; Neon può essere collegato senza cambiare il modello di persistenza. Da selezionare una regione UE al momento dell'attivazione.
- Non usare Neon AI Gateway: la pagina ufficiale dice che su Free richiede carta e acquisto di crediti prepagati. Non serve per SuperIA, che usa Workers AI binding.
- Nessun progetto Neon creato, nessuna connessione o credenziale generata, nessun servizio attivato.
- Fonte ufficiale: https://neon.com/pricing (sezioni Free, limiti, cosa accade quando si raggiungono i limiti e AI Gateway).


### Esito dry-run bundle dopo src layout — 2 dicembre 2026
- Primo tentativo root entrypoint: 65 MiB, sopra il limite 64 MiB.
- Correzione: entrypoint e package sotto services/api/src; ambienti host e test restano fuori dal base_dir del Worker.
- Wrangler dry-run CI run 46866943308: 29.515,64 KiB = 28,82 MiB non compresso; gzip 7,21 MiB. Bundle sotto il limite 64 MiB.
- Test locale Worker e bridge SSE superati nello stesso run. Nessun deploy.
- Rimane da verificare il CPU time remoto (Workers Free 10 ms per request).


## Hyperdrive Free verificato — 2 dicembre 2026
- Hyperdrive è incluso nei piani Workers Free e Paid; nel Free sono consentite 100.000 query database al giorno, con reset giornaliero 00:00 UTC. Al superamento, ulteriori query vengono rifiutate (hard-stop), non addebitate.
- Ogni SELECT, INSERT, UPDATE, DELETE e statement DDL conta come query. Anche query cache-hit vengono conteggiate.
- Nessun costo egress Hyperdrive. Configurazioni Free: max 10 database/account; circa 20 connessioni origin per config; timeout iniziale 15 secondi; idle 10 minuti.
- Compatibile con Neon PostgreSQL. Il percorso Neon Free + Workers Free + Hyperdrive Free resta idoneo ai vincoli gratuiti, senza usare servizi PlanetScale billing through Cloudflare.
- Fonte ufficiale: https://developers.cloudflare.com/hyperdrive/platform/pricing/ ; https://developers.cloudflare.com/hyperdrive/platform/limits/ ; https://developers.cloudflare.com/hyperdrive/ .


### Nota di attivazione binding Workers AI
Wrangler espone il binding AI come risorsa remote anche in ambiente locale e richiede CLOUDFLARE_API_TOKEN per avviare il proxy. Per non creare token o contattare Cloudflare senza autorizzazione, la CI usa un binding mock e non esegue inferenze live. Il binding resta configurato solo in wrangler.jsonc per il futuro deployment; la prova reale del binding e della quota è ancora pendente.


## D1 Free per il pairing edge guard — 2 dicembre 2026
- D1 Free: 5 milioni di righe lette/giorno, 100.000 righe scritte/giorno, 5 GB storage totale/account e massimo 500 MB per database; 10 database/account; 50 read subrequests per invocazione Worker.
- Al raggiungimento dei limiti giornalieri read/write, le query falliscono fino al reset a mezzanotte UTC. Lo storage oltre il limite blocca nuove scritture. Nessun overage automatico sul piano Free.
- Il pairing edge guard usa una sola upsert atomica per tentativo, salva solo HMAC-SHA-256 dell'IP, 5 tentativi/10 secondi per IP; D1 error/quota/missing secret/IP fail-closed con 503. Quota D1 esaurita non apre il pairing.
- Test edge guard CI run 46867985289 SUCCESS: concorrenza, 429/Retry-After, reset finestra, no raw IP, D1 failure 503, secret mancante/corto, altre route forward senza consumo.
- Fonte ufficiale: https://developers.cloudflare.com/d1/platform/pricing/ ; https://developers.cloudflare.com/d1/platform/limits/ ; https://developers.cloudflare.com/changelog/post/2026-09-01-d1-free-tier-limit-enforcement/ .


### Esposizione backend e protezione pairing
Il Worker API di produzione ha workers_dev=false e non deve essere raggiungibile direttamente da Internet. Il solo Worker pubblico è superia-pairing-edge, che applica il limite D1 su POST /api/v1/device/pair e inoltra tutte le route tramite Service Binding. La CI verifica questa configurazione statica; nessun deploy o binding reale è stato attivato.
