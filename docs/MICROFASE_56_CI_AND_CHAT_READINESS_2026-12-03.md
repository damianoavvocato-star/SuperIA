# Microfase 56 — verifica CI e stato della chat online

Data: 3 dicembre 2026

## Verifica completata

Sul commit `a24e1bae982f677bcbc8b977e527c215037401ea` sono stati verificati i tre workflow GitHub Actions:

- Backend tests — run `47127234700`: **success**.
- SuperIA Android tests — run `47127234656`: **success**.
- Android fast checks — run `47127234778`: **success**.

La correzione dell'import mancante `assertFalse` nel test Android è quindi confermata dalla CI verde.

## Stato funzionale da non confondere con la CI

- Il client Android contiene il percorso chat anonimo AI Horde OpenAI-compatible, con streaming SSE, selezione dei modelli chat con worker disponibili, contesto conversazionale e opzioni per troncare i turni più vecchi quando necessario.
- La richiesta anonima non usa un account personale né una chiave privata; usa la chiave anonima pubblica prevista dal servizio.
- AI Horde dipende dai worker volontari: tempi di attesa e disponibilità non sono garantiti. I prompt vengono elaborati da worker esterni; non inviare informazioni sensibili.
- Il router backend e gli adapter alternativi non equivalgono a un backend pubblicato: nessun backend di produzione è ancora configurato.
- I test CI non dimostrano una nuova inferenza live né sostituiscono il collaudo sul telefono.

## Prossimo gate pratico

1. Verificare sul dispositivo che due messaggi consecutivi ricevano risposta nella stessa chat.
2. Verificare che il secondo turno tenga conto del primo.
3. Verificare che, in caso di attesa/interruzione, il messaggio resti conservato e l'azione **Continua** riprenda senza richiedere di riscriverlo.
4. Verificare selezione e copia del testo della risposta.
5. Registrare eventuali errori con il testo mostrato nell'app e senza condividere dati personali.

## Vincoli mantenuti

- Nessun APK creato o distribuito.
- Nessun account provider creato e nessun metodo di pagamento richiesto.
- Nessun fallback a pagamento, rotazione di account/IP o aggiramento dei limiti.
- La UI approvata dall'utente resta il riferimento; nessun nuovo pulsante principale viene aggiunto in questa microfase.

**Esito:** verifica CI completata; gate di inferenza end-to-end e prova multi-turno sul dispositivo restano aperti.
