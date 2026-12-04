# Microfase 65 — verifica integrità del contesto fino al payload anonimo

Data: 4 dicembre 2026

## Obiettivo
Verificare il collegamento tra la preparazione della conversazione (ChatPromptBuilder.buildMessages) e il payload effettivamente costruito per il provider anonimo AI Horde.

## Modifica
Aggiunto in OnlineAssistantClientTest.kt il test promptBuilderConversationIsForwardedToAnonymousPayloadWithoutFlatteningTurns.

Il test:
- prepara una conversazione con messaggi utente e assistente;
- include contesto documentale e memoria;
- passa i messaggi preparati a buildAnonymousHordeChatPayload;
- confronta, posizione per posizione, ruolo e contenuto serializzati;
- verifica che l'ultima domanda resti l'ultimo messaggio utente e che memoria/documenti siano presenti.

Commit: c4bd2535188582d23403a1fdcb4f384a5776ec2b.

## Verifica CI
Tutti e tre i workflow sul commit sono terminati con esito success:
- Backend tests: run 47288111429.
- Android fast checks: run 47288111183.
- SuperIA Android tests: run 47288111144.

## Limiti e stato
- Il test verifica la costruzione e serializzazione del payload; non contatta AI Horde e non dimostra che un modello remoto ricordi davvero il primo turno.
- Resta aperto il test live sul Realme C75: inviare due messaggi consecutivi nella stessa chat e verificare che la seconda risposta ricordi il primo turno.
- AI Horde anonimo resta soggetto alla disponibilità e ai tempi dei worker volontari.
- Nessun APK creato; nessun provider aggiunto; nessun account o pagamento richiesto.
- Interfaccia approvata invariata.
