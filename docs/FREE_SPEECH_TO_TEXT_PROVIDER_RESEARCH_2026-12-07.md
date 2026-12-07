# Ricerca provider Speech-to-Text gratuiti — 7 dicembre 2026

## Obiettivo e regola di sicurezza

Questa lista individua servizi API ufficiali per trascrivere audio/video, creare sottotitoli e preparare la traduzione/doppiaggio. Un piano gratuito sul sito web non equivale a un'API gratuita.

Nessun provider qui sotto è attivato per il routing automatico. SuperIA deve bloccare ogni richiesta al raggiungimento del limite gratuito, senza passare a modelli o tariffe a pagamento e senza richiedere ricariche automatiche. Le chiavi non vanno inserite nel codice sorgente o nella chat.

## Candidati

| Provider | Funzione | Offerta gratuita dichiarata | Limite / verifica ancora necessaria |
|---|---|---|---|
| Groq Whisper | Trascrizione multilingue e traduzione audio in inglese | API Whisper con limiti di utilizzo pubblicati per organizzazione | Il modello gratuito e i limiti sono documentati; il requisito di registrazione senza carta non è stato confermato da una fonte ufficiale. Nessun routing automatico. |
| Deepgram | Trascrizione e sintesi vocale | $200 di credito iniziale, senza carta e senza scadenza dichiarata | È un credito finito e il servizio è pay-as-you-go dopo il credito. Serve verificare un blocco garantito prima di qualunque uso automatico. |
| AssemblyAI | Trascrizione preregistrata e streaming | La pagina prezzi pubblica fino a 185 ore preregistrate e 333 ore streaming senza carta | L'assistenza ufficiale spiega che il credito gratuito è finito e dopo l'esaurimento occorre effettuare upgrade/top-up. Non instradare automaticamente. |
| Speechmatics | Trascrizione e sintesi vocale | $100 di credito iniziale senza carta; 55+ lingue | Credito finito; verificare il blocco effettivo dopo l'esaurimento e le condizioni account. Non instradare automaticamente. |

## Riferimenti ufficiali

- Groq Speech-to-Text: https://console.groq.com/docs/speech-to-text
- Groq API reference: https://console.groq.com/docs/api-reference
- Groq rate limits: https://console.groq.com/docs/rate-limits
- Deepgram pricing: https://deepgram.com/pricing
- AssemblyAI pricing: https://www.assemblyai.com/pricing/
- AssemblyAI free-tier support: https://support.assemblyai.com/articles/5370767329-can-i-sign-up-for-free
- Speechmatics: https://www.speechmatics.com/

## Decisione per SuperIA

- I quattro servizi sono stati aggiunti al catalogo come candidati STT.
- Groq è registrato con il modello gratuito Whisper e limiti ufficiali, ma senza conferma ufficiale del requisito no-card.
- Deepgram, AssemblyAI e Speechmatics sono crediti gratuiti iniziali, non quote perpetue.
- Il catalogo mantiene i controlli fail-closed: nessuno dei quattro viene selezionato automaticamente.
- Non è stata inserita alcuna chiave, non è stata effettuata alcuna chiamata API reale e non è stata attivata alcuna spesa.

## Impatto sulle funzioni video

La trascrizione è soltanto il primo passaggio. Per traduzione e doppiaggio servono poi segmentazione temporale, traduzione del testo, sintesi vocale e sincronizzazione con i timecode. Queste fasi non sono dichiarate completate da questa catalogazione.
