# Standard di naming e identità — SuperIA

Data: 27 dicembre 2026
Branch: integration/magiciaedit-audit
Stato: standard vincolante per i nuovi nomi; l'audit dei nomi già presenti è ancora da eseguire.

## Obiettivo

Costruire un'identità riconoscibile e autonoma. SuperIA può risolvere bisogni comuni (scrivere, organizzare, cercare, modificare immagini e montare video), ma non deve adottare nomi o presentazioni che imitino prodotti esistenti o suggeriscano una relazione commerciale inesistente.

## Regole per i nomi

1. Non usare come nomi di funzioni, schede, modalità o moduli i marchi dei prodotti studiati.
2. Non creare varianti quasi identiche, errori ortografici intenzionali, traduzioni mimetiche o nomi che richiamino foneticamente un marchio.
3. Dare a ogni funzione un nome breve, descrittivo e autonomo, coerente con il lessico SuperIA.
4. Non usare marchi terzi nei nomi dei pacchetti, classi, servizi, API, identificatori persistenti o nomi di file destinati alla distribuzione, salvo necessità tecnica documentata.
5. Conservare i nomi standard indispensabili per interoperabilità e formati (ad esempio estensioni e standard di file), senza trasformarli in branding SuperIA.
6. Verificare i candidati prima dell'adozione con ricerche di marchi, app store, domini e nomi commerciali nei mercati di distribuzione; registrare esito e data.
7. Se un nome è ambiguo o troppo vicino a un nome distintivo già usato, non adottarlo: proporre alternative originali e sottoporle a verifica.

## Regole per l'identità visiva e testuale

- Disegnare da zero logotipo, icone, simboli, illustrazioni, schermate e componenti visuali.
- Non ricalcare layout, gerarchie, animazioni, microtesti, palette o combinazioni grafiche distintive di altri prodotti.
- Scrivere da zero etichette, messaggi, descrizioni, onboarding, tutorial e contenuti dimostrativi.
- Usare solo font, immagini, suoni, video, preset e altri asset creati internamente o con provenienza/licenza verificata e compatibile.
- Non considerare sufficiente la sostituzione del nome su un elemento copiato: l'elemento va scartato e riprogettato.

## Procedura per ogni nuovo nome

Registrare nel registro di progetto:
- nome candidato e funzione descritta in termini astratti;
- motivazione e alternative considerate;
- ricerche di anteriorità svolte, territori, data e risultati;
- verifica di somiglianze linguistiche e visive;
- decisione e responsabile della revisione;
- eventuale parere legale prima del rilascio.

## Audit dei nomi già presenti

Prima di una release:
- inventariare nomi visibili, stringhe localizzate, route, schermate, moduli, package, classi, servizi, risorse, asset e identificatori persistenti;
- classificare ciascun elemento come generico/tecnico, standard necessario, nome SuperIA originale o potenzialmente conflittuale;
- rinominare gli elementi a rischio e aggiornare riferimenti, test, migrazioni e compatibilità;
- verificare che la rinomina non rompa dati già salvati o collegamenti esterni;
- registrare i cambiamenti con commit e test.

## Limiti

Questo standard riduce i rischi di confusione e conflitto, ma non costituisce una ricerca legale di anteriorità e non garantisce disponibilità o registrabilità dei nomi. La valutazione finale richiede controlli aggiornati nelle giurisdizioni pertinenti e, prima della distribuzione, una revisione legale. Nessuna funzione è dichiarata rinominata o verificata finché l'audit del codice e dell'app non è stato eseguito.
