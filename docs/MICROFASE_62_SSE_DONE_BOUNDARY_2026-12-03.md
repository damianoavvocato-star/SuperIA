# Microfase 62 — confine di completamento SSE AI Horde

Data: 3 dicembre 2026

## Obiettivo

Rafforzare la verifica del parser SSE del percorso anonimo AI Horde, controllando che il marker OpenAI-compatible `[DONE]` chiuda effettivamente la generazione.

## Verifica del codice

- Il parser `consumeOpenAiChatSse` dispatcha gli eventi SSE e interrompe il ciclo appena riceve `[DONE]`.
- Dopo il marker non deve interpretare ulteriori righe `data:`, né concatenarle alla risposta.
- Il parser continua a rifiutare flussi senza marker di completamento e conserva il testo parziale già emesso.
- Il trasporto anonimo continua a non effettuare retry automatici; il retry resta esplicito tramite l'azione di ripresa.
- La richiesta multi-turno mantiene i ruoli e il contesto preparati dal client. Il test di trasporto simulato non equivale a una prova di memoria/inferenza reale.

## Test aggiunto

Aggiunto `anonymousHordeSseStopsAtDoneAndIgnoresTrailingProviderData` in `OnlineAssistantClientTest.kt`. Il test fornisce una risposta valida, il marker `[DONE]` e un evento successivo volutamente non valido; verifica che venga restituita soltanto la risposta completa e che il dato successivo sia ignorato.

Il test è locale/simulato: non contatta AI Horde e non consuma richieste anonime.

## Commit

- Test: `fbe43921034c43e009636129c54e162566fcb9b8`

## Stato e limiti

- In attesa dell'esito del workflow Android fast checks associato al commit.
- Nessuna modifica alla UI o al comportamento del provider.
- Nessun APK generato.
- Resta aperto il gate di collaudo reale su telefono: almeno due messaggi consecutivi nella stessa chat e verifica che la seconda risposta ricordi il primo turno.
- Resta distinta la verifica del protocollo simulato dalla disponibilità reale di worker AI Horde e dai tempi di risposta.
