# Catalogo nuovi servizi creativi — 6 dicembre 2026

## Regola di integrazione

Il catalogo separa quattro casi che non devono essere confusi:
1. piano gratuito dell'app web;
2. API ufficiale con modello/prezzo zero;
3. API a pagamento o con credito prepagato;
4. disponibilità/API non verificata.

Un piano gratuito sul sito non autorizza SuperIA a chiamare un'API. Nessun servizio viene instradato automaticamente finché non risultano verificati insieme: prezzo API zero, assenza di metodo di pagamento, hard-stop reale al limite e policy dati approvata. Non si automatizzano siti web, non si aggirano login/quote e non si usano credenziali dell'utente senza consenso.

## Esito iniziale

| Servizio | Funzione | Stato in SuperIA |
|---|---|---|
| Google Flow | Immagini, video, editing e strumenti creativi | Catalogato; gratuito sul web con quota giornaliera; API pubblica Flow non verificata |
| Google Pomelli | Creatività pubblicitarie e social | Catalogato; esperimento web gratuito; API non verificata |
| Fish Audio | TTS, voci e speech | Candidato API: modello `s2.1-pro-free` pubblicato a $0; da verificare no-card, hard-stop e privacy account-level |
| ElevenLabs | TTS, STT, voci | Piano web gratuito e crediti starter; API metered USD, non approvata come API gratuita permanente |
| Leonardo AI | Immagini e video | Piano web gratuito; API separata pay-as-you-go/prepagata, esclusa |
| Ideogram | Immagini e grafica | API prepagata con metodo di pagamento, esclusa |
| Adobe Firefly | Immagini e strumenti video | Generazioni web gratuite limitate; API gratuita non verificata |
| Dreamina | Immagini e video | Quota web variabile; API gratuita non verificata |
| PixVerse | Video e animazione | Quota web non sufficiente a dimostrare API gratuita; da verificare |
| Kling AI | Video e immagini | API ufficiale con pacchetti risorsa acquistabili, esclusa |
| Runway | Video e editing | Crediti web di prova non equivalgono a API gratuita permanente; esclusa |
| Suno | Musica | Crediti giornalieri sul web; API ufficiale gratuita non verificata |
| Artflow | Immagini/video | Escluso finché non sia verificata una ripresa ufficiale del servizio |

## Implementazione tecnica

- `services/api/src/app/providers/media_catalog.py`: catalogo tipizzato e immutabile con capacità e modalità di accesso.
- `automatic_media_providers()`: fail-closed; restituisce solo provider con tutte le attestazioni economiche e privacy esplicitamente vere.
- `services/api/tests/test_media_catalog.py`: test che impediscono di confondere i crediti del sito con l'accesso API gratuito e verificano l'esclusione dei servizi a pagamento.
- Nessuna chiave API è stata creata o salvata. Nessun provider creativo è stato attivato. Nessuna chiamata a pagamento può essere generata da questo catalogo.

## Fonti ufficiali consultate

- Google Flow: https://labs.google/fx/tools/flow — la pagina mostra 50 crediti giornalieri nel piano gratuito e le funzioni web.
- Google Pomelli: https://support.google.com/labs/answer/16715058 — esperimento standalone gratuito; nessuna API pubblica descritta.
- Fish Audio API pricing: https://github.com/fishaudio/docs/blob/main/developer-guide/models-pricing/pricing-and-rate-limits.mdx — `s2.1-pro-free` è indicato a $0 per unità; la quota/account policy va ancora verificata.
- Fish Audio free tier: https://fish.audio/app/developers/billing/ — 8.000 crediti mensili sul sito; API fatturata separatamente.
- ElevenLabs pricing: https://elevenlabs.io/pricing e https://elevenlabs.io/pricing/api — piano gratuito distinto dalla tariffazione API.
- Leonardo API: https://docs.leonardo.ai/docs/getting-started — API Access richiede acquisto crediti.
- Ideogram FAQ/API: https://ideogram.ai/features/faq/ e https://ideogram.ai/pricing/?pricing_tab=api — API prepagata e richiesta di metodo di pagamento/crediti.
- Adobe generative credits: https://helpx.adobe.com/creative-cloud/apps/generative-ai/generative-credits-faq.html — generazioni gratuite limitate sul piano Free.
- Kling API: https://kling.ai/document-api/guides/get-started/quick-start — documenta pacchetti risorsa e top-up.
- Suno pricing: https://suno.com/pricing — 50 crediti giornalieri sul piano Free, senza implicare API pubblica.

## Prossimo gate

Fish Audio è il primo candidato tecnico da approfondire per TTS: verificare condizioni effettive dell'account e disponibilità del modello gratuito prima di scrivere l'adapter di rete. Per Flow e Pomelli si può mantenere un collegamento informativo alla web app, ma non presentare questo come generazione nativa dentro la chat. Gli altri servizi restano catalogati e non attivi.
