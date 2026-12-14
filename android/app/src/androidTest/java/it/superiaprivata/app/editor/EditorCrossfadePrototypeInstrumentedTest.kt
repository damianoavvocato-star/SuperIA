package it.superiaprivata.app.editor

import android.graphics.Bitmap
import android.media.MediaMetadataRetriever
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.util.UnstableApi
import androidx.media3.transformer.EditedMediaItem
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
 * End-to-end Media3 smoke test using generated solid-color image clips.
 *
 * This verifies the actual composition/export/compositor path and the pixels
 * in the produced MP4. It is deliberately a first rendering fixture; separate
 * camera/video-source fixtures and physical-device coverage are still needed.
 */
@RunWith(AndroidJUnit4::class)
@OptIn(UnstableApi::class)
class EditorCrossfadePrototypeInstrumentedTest {

    @Test
    fun exportsTwoImageClipsWithVisibleIntermediateBlend() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val directory = File(context.cacheDir, "crossfade-fixture").apply {
            check(exists() || mkdirs()) { "Impossibile creare la cartella fixture." }
        }
        val redFile = File(directory, "outgoing-red.png")
        val blueFile = File(directory, "incoming-blue.png")
        val output = File(directory, "crossfade-output.mp4")
        redFile.delete()
        blueFile.delete()
        output.delete()

        try {
            writeSolidPng(redFile, 0xFFFF0000.toInt())
            writeSolidPng(blueFile, 0xFF0000FF.toInt())

            val clips = listOf(
                EditorClip(
                    id = "outgoing-red",
                    assetId = "fixture-red",
                    kind = EditorMediaKind.IMAGE,
                    startMs = 0L,
                    durationMs = 2_000L,
                    transitionAfterMs = 1_000L
                ),
                EditorClip(
                    id = "incoming-blue",
                    assetId = "fixture-blue",
                    kind = EditorMediaKind.IMAGE,
                    startMs = 1_000L,
                    durationMs = 2_000L
                )
            )
            val plan = EditorCrossfadePrototypePlan.build(clips)
            val inputs = listOf(
                clips[0] to imageItem(redFile),
                clips[1] to imageItem(blueFile)
            )
            val composition = buildEditorCrossfadePrototypeComposition(
                inputs = inputs,
                plan = plan,
                outputWidth = 160,
                outputHeight = 90
            )

            exportAndWait(context, composition, output)

            assertTrue("L'export MP4 deve esistere ed essere non vuoto.", output.isFile && output.length() > 0L)
            val frame = MediaMetadataRetriever().run {
                setDataSource(output.absolutePath)
                try {
                    getFrameAtTime(1_500_000L, MediaMetadataRetriever.OPTION_CLOSEST)
                } finally {
                    release()
                }
            }
            requireNotNull(frame) { "Impossibile leggere il frame durante il crossfade." }
            try {
                val pixel = frame.getPixel(frame.width / 2, frame.height / 2)
                val red = android.graphics.Color.red(pixel)
                val green = android.graphics.Color.green(pixel)
                val blue = android.graphics.Color.blue(pixel)

                assertTrue("Il frame intermedio deve conservare il rosso della clip uscente: $red", red in 65..190)
                assertTrue("Il frame intermedio deve contenere il blu della clip entrante: $blue", blue in 65..190)
                assertTrue("Il frame intermedio non deve introdurre verde significativo: $green", green < 55)
            } finally {
                frame.recycle()
            }
        } finally {
            redFile.delete()
            blueFile.delete()
            output.delete()
            directory.delete()
        }
    }

    private fun imageItem(file: File): EditedMediaItem {
        val mediaItem = MediaItem.Builder()
            .setUri(file.toURI().toString())
            .setImageDurationMs(2_000L)
            .build()
        return EditedMediaItem.Builder(mediaItem)
            .setFrameRate(30)
            .build()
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
        composition: androidx.media3.transformer.Composition,
        output: File
    ) {
        val completed = CountDownLatch(1)
        val failure = AtomicReference<ExportException?>()
        val transformer = Transformer.Builder(context)
            .addListener(object : Transformer.Listener {
                override fun onCompleted(composition: androidx.media3.transformer.Composition, exportResult: ExportResult) {
                    completed.countDown()
                }

                override fun onError(
                    composition: androidx.media3.transformer.Composition,
                    exportResult: ExportResult,
                    exportException: ExportException
                ) {
                    failure.set(exportException)
                    completed.countDown()
                }
            })
            .build()

        transformer.start(composition, output.absolutePath)
        assertTrue("Timeout durante l'export Media3.", completed.await(120, TimeUnit.SECONDS))
        failure.get()?.let { throw AssertionError("Export Media3 fallito.", it) }
    }
}
