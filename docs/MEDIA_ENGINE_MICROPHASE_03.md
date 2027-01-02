# SuperIA — microfase 03: correzione instradamento creativo e verifica CI

Data: 5 dicembre 2026  
Branch: `integration/magiciaedit-audit`

## Problema individuato nei controlli

La suite Android ha compilato correttamente il codice Kotlin, ma un test esistente ha fallito: `MultimediaIntentRouterTest.recognizesCreativeFormats`. La causa era l'ordine delle regole: richieste specifiche come «Prepara un Reel per Instagram» venivano classificate prima come generica generazione video.

Un'altra esecuzione è stata bloccata da HTTP 429 del repository Maven Central durante il recupero dei metadati Media3. È un limite temporaneo del servizio dipendenze, distinto dal problema del test.

## Correzione applicata

- Le categorie specifiche (presentazione/slideshow, diretta, documentario, tutorial e contenuti social) vengono valutate prima della generica generazione di immagini/video.
- Le richieste esplicite di modifica continuano ad avere priorità.
- Aggiunti test di regressione per «Crea un video per Instagram» e «Crea una presentazione con foto».
- Il test preesistente per Reel/Instagram resta la verifica principale della regressione.

## Stato

Il commit contiene la correzione e i test. La nuova esecuzione GitHub Actions deve ancora terminare: non viene dichiarato il superamento finché il risultato non è verde.

## Limite del motore media

Questa microfase non introduce ancora compositing o esportazione multitraccia. La schedule della microfase 02 è un piano renderer-neutral. Il prossimo sviluppo del renderer dovrà usare decoder MediaCodec, compositing EGL/OpenGL e mixer audio con timestamp sincronizzati; prima dell'export va realizzato e testato un percorso verticale su clip reali. Non si dichiara pronto un renderer che ancora non esiste.
