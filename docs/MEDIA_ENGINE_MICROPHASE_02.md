# Motore multimediale Android — microfase 02

Data: 5 dicembre 2026  
Branch: `integration/magiciaedit-audit`

## Obiettivo

Preparare una pianificazione deterministica della timeline che non appiattisca le tracce sovrapposte e che dia al futuro renderer punti di campionamento precisi per transizioni e keyframe.

## Implementazione

Aggiunti:
- `EditorTimelineRenderSchedule`: partiziona l'intera timeline in segmenti contigui.
- I confini vengono inseriti all'inizio/fine di ogni clip attiva, all'inizio di ogni transizione e a ogni keyframe.
- Ogni segmento conserva istruzioni di rendering all'inizio e all'ultimo millisecondo incluso.
- Le istruzioni mantengono le diverse tracce e tutti i clip attivi contemporaneamente, senza appiattire le sovrapposizioni.
- I vuoti visivi iniziali e interni sono segmenti espliciti.
- Le tracce mute sono escluse dal calcolo della durata e dai layer.
- Aggiunti test per sovrapposizioni, intervalli vuoti, transizioni, keyframe, tracce mute e progetto vuoto.

## Cosa NON significa

Questa è una schedule di rendering, non il motore che disegna i pixel o produce l'audio. Non è stato aggiunto un decoder multitraccia, un compositore GPU, un mixer PCM o un nuovo export MP4. L'export Media3 già esistente continua ad accettare soltanto il sottoinsieme ristretto documentato nella microfase 01.

## Prossimo passo tecnico

Implementare il renderer per intervalli con:
1. decoder video/audio con seek e timestamp monotoni;
2. compositing GPU dei layer video, trasformazioni, opacità e transizioni;
3. mixer audio PCM con sincronizzazione, gain e mute;
4. encoder MP4 e mux audio/video;
5. cancellazione sicura, cleanup e test su media di riferimento.

L'implementazione deve essere scelta in base alla compatibilità Android API 26+, memoria disponibile e licenze delle librerie. Nessun servizio a pagamento o APK è richiesto in questa fase.
