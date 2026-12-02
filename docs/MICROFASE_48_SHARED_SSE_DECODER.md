# Microfase 48 — parser SSE condiviso tra provider

Data: 2 dicembre 2026

## Intervento
- Estratto il decoder SSE bounded in `services/api/src/app/providers/sse.py`, modulo neutrale condiviso.
- `free_router.py` importa il parser dal modulo condiviso e mantiene l'alias interno già usato dai test esistenti.
- `kilo_anonymous.py` importa direttamente il parser condiviso: rimosso l'import di un helper privato da `free_router.py`, evitando un accoppiamento tra adapter e il rischio di import circolare quando Kilo verrà eventualmente collegato al router.
- Aggiornato il test del router per importare il decoder dal modulo condiviso; i test di protocollo già presenti continuano a coprire righe frammentate, delimitatori LF/CRLF e limite massimo di 64 KiB.

## Sicurezza e limiti
- Nessuna modifica alla allowlist: `PRODUCTION_PROVIDER_ORDER` resta invariata e Kilo non viene attivato.
- Nessuna chiamata a Kilo, nessun consumo di quota, nessuna credenziale, account o deploy.
- Nessuna modifica al client Android e nessun APK.
- Il refactor è una modifica di struttura/import; i test sono stati aggiornati ma il loro esito CI non è ancora verificato in questa sessione.

## Gate successivo
1. Verificare CI per i commit di questa microfase.
2. Eseguire la probe anonima Kilo (una sola richiesta) e registrare il modello gratuito effettivamente scelto e le condizioni dati.
3. Solo dopo esito positivo, valutare l'integrazione controllata nel router; mai attivare Kilo prima della prova live.

Obiettivo invariato: prima risposta AI reale nella chat SuperIA, poi seconda domanda nella stessa conversazione. APK vietato prima del superamento di entrambi i test.
