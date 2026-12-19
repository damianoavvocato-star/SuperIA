package it.superiaprivata.app.editor

import android.graphics.Bitmap
import android.media.MediaMetadataRetriever
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.MimeTypes
import androidx.media3.common.util.UnstableApi
import androidx.media3.transformer.Composition
import androidx.media3.transformer.EditedMediaItem
import androidx.media3.transformer.EditedMediaItemSequence
import androidx.media3.transformer.ExportException
import androidx.media3.transformer.ExportResult
import androidx.media3.transformer.Transformer
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicReference

/**
 * End-to-end Media3 test with two distinct MP4 source files.
 *
 * The source MP4s are generated from solid-color PNG fixtures, then reopened
 * as video MediaItems and passed through the isolated crossfade composition.
 * This exercises MP4 decoding, timeline overlap, compositing and MP4 encoding.
 */
@RunWith(AndroidJUnit4::class)
@OptIn(UnstableApi::class)
class EditorCrossfadePrototypeInstrumentedTest {

    @Test
    fun exportsTwoMp4ClipsWithVisibleIntermediateBlend() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val directory = File(context.cacheDir, "crossfade-mp4-fixture").apply {
            check(exists() || mkdirs()) { "Impossibile creare la cartella fixture." }
        }
        val redPng = File(directory, "outgoing-red.png")
        val bluePng = File(directory, "incoming-blue.png")
        val outgoingMp4 = File(directory, "outgoing-red.mp4")
        val incomingMp4 = File(directory, "incoming-blue.mp4")
        val output = File(directory, "crossfade-output.mp4")
        listOf(redPng, bluePng, outgoingMp4, incomingMp4, output).forEach(File::delete)

        try {
            writeSolidPng(redPng, 0xFFFF0000.toInt())
            writeSolidPng(bluePng, 0xFF0000FF.toInt())

            // First create two independent MP4 files; the crossfade test below
            // consumes these MP4s, not image MediaItems.
            exportAndWait(context, singleImageComposition(redPng), outgoingMp4)
            exportAndWait(context, singleImageComposition(bluePng), incomingMp4)
            assertTrue("Il primo MP4 fixture deve essere valido.", outgoingMp4.isFile && outgoingMp4.length() > 0L)
            assertTrue("Il secondo MP4 fixture deve essere valido.", incomingMp4.isFile && incomingMp4.length() > 0L)
            assertTrue("La durata del primo MP4 deve essere circa due secondi.", readDurationMs(outgoingMp4) in 1_800L..2_200L)
            assertTrue("La durata del secondo MP4 deve essere circa due secondi.", readDurationMs(incomingMp4) in 1_800L..2_200L)

            val clips = listOf(
                EditorClip(
                    id = "outgoing-red",
                    assetId = "fixture-red-mp4",
                    kind = EditorMediaKind.VIDEO,
                    startMs = 0L,
                    durationMs = 2_000L,
                    transitionAfterMs = 1_000L
                ),
                EditorClip(
                    id = "incoming-blue",
                    assetId = "fixture-blue-mp4",
                    kind = EditorMediaKind.VIDEO,
                    startMs = 1_000L,
                    durationMs = 2_000L
                )
            )
            val plan = EditorCrossfadePrototypePlan.build(clips)
            val composition = buildEditorCrossfadePrototypeComposition(
                inputs = listOf(
                    clips[0] to videoItem(outgoingMp4),
                    clips[1] to videoItem(incomingMp4)
                ),
                plan = plan,
                outputWidth = 160,
                outputHeight = 90
            )

            exportAndWait(context, composition, output)
            assertTrue("L'export finale MP4 deve esistere ed essere non vuoto.", output.isFile && output.length() > 0L)

            val before = readCenterPixel(output, 500_000L)
            val middle = readCenterPixel(output, 1_500_000L)
            val after = readCenterPixel(output, 2_500_000L)

            assertTrue("Prima della dissolvenza deve prevalere il rosso: $before", before.red > 150 && before.blue < 90)
            assertTrue(
                "Durante la dissolvenza devono essere visibili entrambe le clip: $middle",
                middle.red in 55..200 && middle.blue in 55..200 && middle.green < 65
            )
            assertTrue("Dopo la dissolvenza deve prevalere il blu: $after", after.blue > 150 && after.red < 90)
        } finally {
            listOf(redPng, bluePng, outgoingMp4, incomingMp4, output).forEach(File::delete)
            directory.delete()
        }
    }

    private data class Rgb(val red: Int, val green: Int, val blue: Int)

    private fun singleImageComposition(file: File): Composition {
        val image = MediaItem.Builder()
            .setUri(file.toURI().toString())
            .setImageDurationMs(2_000L)
            .build()
        val edited = EditedMediaItem.Builder(image)
            .setFrameRate(30)
            .build()
        val sequence = EditedMediaItemSequence.Builder(setOf(C.TRACK_TYPE_VIDEO))
            .addItem(edited)
            .build()
        return Composition.Builder(listOf(sequence)).build()
    }

    private fun videoItem(file: File): EditedMediaItem =
        EditedMediaItem.Builder(MediaItem.fromUri(file.toURI().toString())).build()

    private fun readDurationMs(file: File): Long {
        val retriever = MediaMetadataRetriever()
        return try {
            retriever.setDataSource(file.absolutePath)
            requireNotNull(
                retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)
            ).toLong()
        } finally {
            retriever.release()
        }
    }

    private fun readCenterPixel(file: File, timeUs: Long): Rgb {
        val retriever = MediaMetadataRetriever()
        val frame = try {
            retriever.setDataSource(file.absolutePath)
            retriever.getFrameAtTime(timeUs, MediaMetadataRetriever.OPTION_CLOSEST)
        } finally {
            retriever.release()
        }
        requireNotNull(frame) { "Impossibile leggere il frame a $timeUs microsecondi." }
        return try {
            val pixel = frame.getPixel(frame.width / 2, frame.height / 2)
            Rgb(
                android.graphics.Color.red(pixel),
                android.graphics.Color.green(pixel),
                android.graphics.Color.blue(pixel)
            )
        } finally {
            frame.recycle()
        }
    }

    private fun writeSolidPng(file: File, color: Int) {
        val bitmap = Bitmap.createBitmap(160, 90, Bitmap.Config.ARGB_8888)
        try {
            bitmap.eraseColor(color)
            file.outputStream().use { stream ->
                check(bitmap.compress(Bitmap.CompressFormat.PNG, 100, stream)) {
                    "Impossibile scrivere la fixture PNG."
                }
            }
        } finally {
            bitmap.recycle()
        }
    }

    private fun exportAndWait(
        context: android.content.Context,
        composition: Composition,
        output: File
    ) {
        val completed = CountDownLatch(1)
        val failure = AtomicReference<ExportException?>()
        // Media3 Transformer is bound to the application looper. Build and
        // start it on the main thread; the instrumentation thread only waits.
        InstrumentationRegistry.getInstrumentation().runOnMainSync {
            // Force broadly supported AVC for deterministic emulator decoding;
            // the emulator's HEVC decoder fails on the generated fixture MP4s.
            val transformer = Transformer.Builder(context)
                .setVideoMimeType(MimeTypes.VIDEO_H264)
                .addListener(object : Transformer.Listener {
                    override fun onCompleted(composition: Composition, exportResult: ExportResult) {
                        completed.countDown()
                    }

                    override fun onError(
                        composition: Composition,
                        exportResult: ExportResult,
                        exportException: ExportException
                    ) {
                        failure.set(exportException)
                        completed.countDown()
                    }
                })
                .build()
            transformer.start(composition, output.absolutePath)
        }
        assertTrue("Timeout durante l'export Media3.", completed.await(180, TimeUnit.SECONDS))
        failure.get()?.let { throw AssertionError("Export Media3 fallito.", it) }
    }
}
