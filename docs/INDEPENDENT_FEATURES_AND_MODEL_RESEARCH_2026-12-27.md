# SuperIA — ricerca funzionale indipendente e modelli AI
Data: 2026-12-27

## Decisione di prodotto
SuperIA realizza moduli originali che coprono categorie funzionali osservate in prodotti terzi. Non si copiano sorgenti, pesi, dataset, interfacce distintive, loghi, nomi, template o contenuti proprietari. Si documentano requisiti osservabili e si implementano flussi, codice, UI e formati nostri. Ogni dipendenza eventualmente riutilizzata deve avere licenza verificata, attribuzioni e SBOM; nessun servizio a pagamento o account di terzi deve essere requisito obbligatorio per l'utente.

## Matrice funzionale
| Riferimento | Capacità pubblicamente descritte | Modulo originale SuperIA |
|---|---|---|
| Freevee | Streaming gratuito supportato da pubblicità; app standalone dismessa nel 2025 e contenuti spostati in Prime Video | Catalogo/lettore solo per contenuti con licenza o di pubblico dominio, gestione fonti e playlist; non copiare catalogo o stream Amazon |
| Google Docs | Editor documenti, collaborazione, commenti/suggerimenti, cronologia versioni, import PDF/Word, uso offline | SuperIA Writer: editor locale, DOCX/ODT/PDF, autosalvataggio, versioni, commenti; collaborazione futura solo con backend nostro |
| Perplexity | Ricerca web con risposte sintetiche e citazioni, ricerca approfondita e agenti web | SuperIA Research: motore ricerca multi-fonte, estrazione, deduplicazione, citazioni verificabili e report |
| Playground (Picsart AI Playground) | Area unificata per modelli di generazione immagini/video/audio con impostazioni per modello e crediti | SuperIA Studio: pipeline originali per immagini/audio/video, preset e coda lavori; nessun credito commerciale esterno obbligatorio |
| Fotor | Editor foto e strumenti AI (da completare con audit delle funzioni ufficiali) | SuperIA Photo: ritaglio, livelli, maschere, colore, rimozione sfondo/oggetti, inpainting, upscale; ogni funzione AI va validata separatamente |
| CapCut | Editor timeline video, strumenti design/immagine, rimozione sfondo/oggetti, upscale, generazione immagini | SuperIA Video: timeline multi-traccia, transizioni, titoli, sottotitoli, audio, export; SuperIA Photo con strumenti equivalenti |
| Anytype | Knowledge base locale-first, oggetti/relazioni, cifratura zero-knowledge e sincronizzazione opzionale | SuperIA Knowledge: note, database locali, link bidirezionali, allegati, ricerca e backup cifrato |
| Polarr (interpretazione probabile di “Pollar”) | Filtri condivisibili, regolazioni selettive, maschere, ritocco, LUT, batch export, segmentazione AI | SuperIA Looks: preset/LUT originali, maschere, regolazioni selettive, batch export e gestione preset. Verificare che “Pollar” intendesse Polarr prima di fissare requisiti |

## Modelli: DeepSeek e MiniMax H3
### DeepSeek
La scheda ufficiale DeepSeek-V4 indica distribuzione di pesi e codice con licenza MIT. Il modello V4-Flash pubblicato su Hugging Face riporta 291B parametri: non è un modello realistico da eseguire sul telefono Realme C75. La licenza MIT non rende gratuita l'infrastruttura di inferenza: API e GPU ospitate possono avere prezzi. Prima di ogni eventuale uso: fissare repository/versione esatta, verificare LICENSE, notice, condizioni del dataset e requisiti hardware, e valutare solo un servizio gestito da SuperIA senza costi per l'utente se il proprietario sostiene i costi.
### MiniMax H3
La pagina ufficiale descrive generazione multimodale video/audio, 4–15 secondi, 24 fps, audio stereo, e varianti text-to-video, image-to-video e reference-to-video. Tuttavia la Community License pubblicata per H3 definisce l'UE tra i territori esclusi. Non adottare, distribuire, eseguire o derivare H3 in Italia/UE senza chiarimento scritto e licenza applicabile. La pubblicazione dei pesi non equivale a libertà d'uso in UE. Possiamo progettare un generatore video originale, ma addestrare un modello comparabile da zero richiede enormi dataset, GPU, energia e competenze.

## Vincoli di indipendenza e costo
- “Gratis per sempre” non può essere garantito se il prodotto dipende da server, energia, banda, storage o modelli pesanti.
- Obiettivo verificabile: nessun pagamento, abbonamento, crediti o account esterno richiesto all'utente per le funzioni base.
- Preferire elaborazione locale per strumenti deterministici (editor, documenti, note, timeline, formati, indicizzazione); moduli AI separati scaricabili e selezionabili.
- Non dichiarare una funzione completata finché non esiste implementazione, test automatico, test su dispositivo e prova di export/import.
- Non usare nomi/marchi terzi nell'interfaccia come se fossero prodotti SuperIA.

## Roadmap tecnica proposta
1. Inventario completo di funzioni e licenze per ogni riferimento.
2. Fondazioni comuni originali: file workspace, job queue, media pipeline, storage budget, versioning, permissions/audit.
3. SuperIA Writer e Knowledge (offline-first, testabili e relativamente leggeri).
4. SuperIA Research con citazioni e ricerca web trasparente; i provider di ricerca non devono essere obbligatori.
5. SuperIA Photo: editor non-AI completo prima delle funzioni generative.
6. SuperIA Video: timeline e export stabile, poi transizioni, audio e sottotitoli.
7. SuperIA Studio: modelli AI selezionabili solo dopo audit licenze, costi e hardware; fallback locale dove possibile.
8. Streaming/catalogo: solo contenuti autorizzati, di pubblico dominio o con licenza acquisita.

## Fonti consultate
- MiniMax H3 announcement e limiti/licenza: https://www.minimax.io/news/minimax-h3-open-source
- MiniMax H3 model card: https://huggingface.co/MiniMaxAI/MiniMax-H3
- MiniMax H3 license: https://huggingface.co/MiniMaxAI/MiniMax-H3/blob/main/LICENSE
- DeepSeek V4 model card: https://static.deepseek.com/chat/transparency/deepseek-V4-model-card-EN.pdf
- DeepSeek V4 Flash weights/license: https://huggingface.co/deepseek-ai/DeepSeek-V4-Flash
- Perplexity product overview: https://www.perplexity.ai/hub
- Google Docs product overview: https://www.about.google/docs/about/
- CapCut AI editor: https://www.capcut.com/create/ai-image-editor-free
- Anytype FAQ: https://anytype.io/faq/
- Polarr listing/features: https://play.google.com/store/apps/details?id=photo.editor.polarr
- Freevee closure: https://www.amazonforum.com/s/question/0D5at00000y8qFDCAY/cannot-install-freevee

## Stato
Questo documento è ricerca e specifica preliminare, non implementazione delle funzioni elencate. Non modifica main. PR esistente resta aperta e in bozza. Nessun APK generato.
