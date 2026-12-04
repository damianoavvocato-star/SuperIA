# Microfase 72 — selezione universale “Tutti i file” dalla chat

Data: 4 dicembre 2026

## Modifica
Aggiunta al menu del pulsante + la voce “Tutti i file”. Apre il selettore Android per più documenti con MIME wildcard */*.

## Comportamento
- PDF, DOCX e formati testuali già supportati: estrazione locale e aggiunta del testo al contesto della chat.
- Altri formati: copia cifrata nell'archivio privato del workspace, in attesa del modulo specifico di analisi.
- Errori e formati non ancora analizzabili sono comunicati chiaramente; nessun falso messaggio di analisi completata.
- Gli originali non vengono modificati.

## Limite Android
Il selettore consente all'utente di scegliere file dalle posizioni offerte dai provider documentali Android. Non concede accesso indiscriminato alle aree private di altre app o a tutto il filesystem.

## Verifica
Commit applicativo: a1f0562f813a07da352980ee2f1dd66515a51e6d.
Nessun APK creato. CI da verificare.
