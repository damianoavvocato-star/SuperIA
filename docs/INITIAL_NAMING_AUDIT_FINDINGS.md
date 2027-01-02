# Audit iniziale dei nomi e dei riferimenti a prodotti terzi

Data: 27 dicembre 2026
Branch esaminato: integration/magiciaedit-audit
Commit di riferimento: 800cd3858bbba141235c3d8242f348a4cc04b987
Stato: audit parziale; non equivale a verifica legale o a inventario completo.

## Risultati verificati nel codice consultato

| File / posizione | Occorrenza | Classificazione | Azione proposta |
|---|---|---|---|
| `multimedia/RenderforestPanel.kt` | Nome di classe/funzione, intestazione, etichette e URL Renderforest | Riferimento esplicito a servizio esterno; non è una funzione nativa SuperIA | Non presentarlo come funzione autonoma. In fase successiva rimuovere l'accesso dal prodotto oppure tenerlo solo in una sezione chiaramente identificata come collegamento esterno, se l'utente lo approva. |
| `documents/DocumentsPanel.kt` | Testo e azione “Invia a Google Docs” / chooser Android | Nome di servizio esterno usato per interoperabilità e destinazione facoltativa | Riformulare l'azione come condivisione/esportazione generica; mantenere il nome Google Docs solo come esempio esplicativo se strettamente necessario, non come nome della funzione SuperIA. |
| `chat/AssistantChatPanel.kt` | “Ricerca online”, “Ricerca web”, “Studi scientifici”, “Chat privata”, “Impostazioni” | Etichette descrittive generiche | Nessuna rinomina obbligatoria per motivi di marchio; migliorare coerenza lessicale solo nel redesign UI originale. |
| `editor/EditorTimelineScreen.kt` | “TRACCE”, “Esporta MP4”, “Regolazione colore”, “Animazione e keyframe” | Terminologia funzionale/standard | Conservare i termini tecnici necessari; non sono di per sé marchi di terzi. |

## Nota sulla nomenclatura interna

Il package Android attuale `it.superiaprivata.app` e i riferimenti di callback/deep link costituiscono identificatori tecnici e di compatibilità. Non vanno cambiati insieme ai nomi di prodotto: una modifica dell'applicationId può rendere l'APK incompatibile con l'installazione esistente e richiede una migrazione separata, verificata.

I nomi `EditorTimeline...`, `DocumentsPanel`, `AssistantChatPanel` e simili sono descrittivi e generici. Non è corretto dichiararli violazioni o rinominarli in blocco solo perché appartengono a categorie comuni.

## Limiti dell'esame

Sono stati letti i file principali della chat, editor, documenti e multimedia e confrontati con l'albero del branch. Questo controllo non ha ancora coperto ogni stringa, risorsa localizzata, asset, dipendenza, route, identificatore serializzato, documentazione storica o comportamento runtime. La ricerca di codice GitHub disponibile può interrogare il branch predefinito e non costituisce prova esaustiva del branch di lavoro.

## Passi successivi

1. Completare l'inventario sul branch di lavoro, includendo tutte le risorse e i riferimenti d'uso.
2. Decidere se eliminare il collegamento esterno Renderforest: la sua sostituzione con una funzione nativa richiede un'implementazione reale, non un semplice cambio di nome.
3. Trasformare l'invio a un'app esterna in condivisione generica senza promettere un'integrazione dedicata.
4. Approvare e verificare i nomi provvisori del registro separatamente dalla loro implementazione.
5. Solo dopo l'inventario, eseguire rinomine atomiche con aggiornamento dei riferimenti, migrazioni e test.

Nessuna funzione è stata rinominata nel codice in questa fase e nessuna capacità multimediale è stata dichiarata completata.


## Modifiche applicate dopo l'audit iniziale

- `DocumentsPanel.kt`: il comando specifico verso Google Docs è stato trasformato in condivisione Android generica. Il chooser, l'etichetta e i messaggi non promuovono più un singolo provider.
- `multimedia/RenderforestPanel.kt`: rimosso dal branch di lavoro perché era un pannello di collegamenti a un servizio esterno, non un motore nativo SuperIA. La rimozione non implementa ancora le capacità creative che quel pannello descriveva; tali capacità restano da progettare e sviluppare autonomamente.
- Il commit della condivisione generica ha avviato la CI #480. Al momento dell'aggiornamento, i job Android validation e instrumentation risultano ancora in esecuzione; il job APK firmato associato al commit è stato saltato. La rimozione del pannello è un commit successivo e non è inclusa in quella specifica esecuzione CI.
