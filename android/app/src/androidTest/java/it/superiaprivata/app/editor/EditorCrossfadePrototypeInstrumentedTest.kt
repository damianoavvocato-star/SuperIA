package it.superiaprivata.app.editor

import android.graphics.Bitmap
import android.media.MediaCodec
import android.media.MediaCodecInfo
import android.media.MediaFormat
import android.media.MediaMetadataRetriever
import android.media.MediaMuxer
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
 * The source MP4s are encoded as H.264 moving-image fixtures using Android's
 * hardware/software video encoder, then reopened as video MediaItems. Each
 * clip has a moving bright bar over a colored background, so the test checks
 * source motion as well as timeline overlap, compositing and MP4 encoding.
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
        val outgoingMp4 = File(directory, "outgoing-red.mp4")
        val incomingMp4 = File(directory, "incoming-blue.mp4")
        val output = File(directory, "crossfade-output.mp4")
        listOf(outgoingMp4, incomingMp4, output).forEach(File::delete)

        try {
            // Encode two distinct, moving H.264 video sources (not still-image MP4s).
            encodeMovingMp4(outgoingMp4, baseRgb = intArrayOf(220, 20, 20), barRgb = intArrayOf(235, 235, 235))
            encodeMovingMp4(incomingMp4, baseRgb = intArrayOf(20, 20, 220), barRgb = intArrayOf(20, 235, 235))
            assertTrue("Il primo MP4 fixture deve essere valido.", outgoingMp4.isFile && outgoingMp4.length() > 0L)
            assertTrue("Il secondo MP4 fixture deve essere valido.", incomingMp4.isFile && incomingMp4.length() > 0L)
            assertTrue("La durata del primo MP4 deve essere circa due secondi.", readDurationMs(outgoingMp4) in 1_800L..2_200L)
            assertTrue("La durata del secondo MP4 deve essere circa due secondi.", readDurationMs(incomingMp4) in 1_800L..2_200L)
            assertTrue(
                "Il primo sorgente deve mostrare movimento reale tra i fotogrammi.",
                colorDistance(readPixel(outgoingMp4, 200_000L, 18, 45), readPixel(outgoingMp4, 1_200_000L, 18, 45)) > 80
            )
            assertTrue(
                "Il secondo sorgente deve mostrare movimento reale tra i fotogrammi.",
                colorDistance(readPixel(incomingMp4, 200_000L, 18, 45), readPixel(incomingMp4, 1_200_000L, 18, 45)) > 80
            )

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
            listOf(outgoingMp4, incomingMp4, output).forEach(File::delete)
            directory.delete()
        }
    }

    private data class Rgb(val red: Int, val green: Int, val blue: Int)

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

    private fun readPixel(file: File, timeUs: Long, x: Int, y: Int): Rgb {
        val retriever = MediaMetadataRetriever()
        val frame = try {
            retriever.setDataSource(file.absolutePath)
            retriever.getFrameAtTime(timeUs, MediaMetadataRetriever.OPTION_CLOSEST)
        } finally {
            retriever.release()
        }
        requireNotNull(frame) { "Impossibile leggere il frame a $timeUs microsecondi." }
        return try {
            val pixel = frame.getPixel(x.coerceIn(0, frame.width - 1), y.coerceIn(0, frame.height - 1))
            Rgb(
                android.graphics.Color.red(pixel),
                android.graphics.Color.green(pixel),
                android.graphics.Color.blue(pixel)
            )
        } finally {
            frame.recycle()
        }
    }

    private fun colorDistance(a: Rgb, b: Rgb): Int =
        kotlin.math.abs(a.red - b.red) + kotlin.math.abs(a.green - b.green) + kotlin.math.abs(a.blue - b.blue)

    /**
     * Encodes a two-second 30fps AVC video. A bright 18px bar moves horizontally
     * across a solid background, producing genuinely changing decoded frames.
     */
    private fun encodeMovingMp4(file: File, baseRgb: IntArray, barRgb: IntArray) {
        val width = 160
        val height = 90
        val frameRate = 30
        val frameCount = 60
        val format = MediaFormat.createVideoFormat(MimeTypes.VIDEO_H264, width, height).apply {
            setInteger(MediaFormat.KEY_COLOR_FORMAT, MediaCodecInfo.CodecCapabilities.COLOR_FormatYUV420Flexible)
            setInteger(MediaFormat.KEY_BIT_RATE, 500_000)
            setInteger(MediaFormat.KEY_FRAME_RATE, frameRate)
            setInteger(MediaFormat.KEY_I_FRAME_INTERVAL, 1)
        }
        val codec = MediaCodec.createEncoderByType(MimeTypes.VIDEO_H264)
        val muxer = MediaMuxer(file.absolutePath, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)
        var muxerStarted = false
        var muxerTrack = -1
        val bufferInfo = MediaCodec.BufferInfo()
        var submittedFrames = 0
        var inputEnded = false
        var outputEnded = false
        var lastProgressNanos = System.nanoTime()
        val encoderStartedNanos = lastProgressNanos
        try {
            codec.configure(format, null, null, MediaCodec.CONFIGURE_FLAG_ENCODE)
            codec.start()
            while (!outputEnded) {
                if (submittedFrames < frameCount) {
                    val inputIndex = codec.dequeueInputBuffer(100_000)
                    if (inputIndex >= 0) {
                        val image = requireNotNull(codec.getInputImage(inputIndex)) {
                            "L'encoder AVC non ha esposto un input Image YUV."
                        }
                        val presentationTimeUs = submittedFrames * 1_000_000L / frameRate
                        try {
                            fillMovingFrame(image, submittedFrames, baseRgb, barRgb)
                            // A non-zero payload size is required when submitting the
                            // YUV420 image through queueInputBuffer. Keep the Image
                            // alive until the buffer has been queued.
                            val inputSize = width * height * 3 / 2
                            codec.queueInputBuffer(inputIndex, 0, inputSize, presentationTimeUs, 0)
                        } finally {
                            image.close()
                        }
                        submittedFrames++
                        lastProgressNanos = System.nanoTime()
                    }
                } else if (!inputEnded) {
                    val inputIndex = codec.dequeueInputBuffer(100_000)
                    if (inputIndex >= 0) {
                        codec.queueInputBuffer(
                            inputIndex, 0, 0,
                            frameCount * 1_000_000L / frameRate,
                            MediaCodec.BUFFER_FLAG_END_OF_STREAM
                        )
                        inputEnded = true
                        lastProgressNanos = System.nanoTime()
                    }
                }

                val outputIndex = codec.dequeueOutputBuffer(bufferInfo, 100_000)
                when {
                    outputIndex == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED -> {
                        check(!muxerStarted) { "L'encoder ha cambiato formato più di una volta." }
                        muxerTrack = muxer.addTrack(codec.outputFormat)
                        muxer.start()
                        muxerStarted = true
                        lastProgressNanos = System.nanoTime()
                    }
                    outputIndex >= 0 -> {
                        val encoded = codec.getOutputBuffer(outputIndex)
                        if (bufferInfo.size > 0) {
                            check(muxerStarted && encoded != null) {
                                "Il muxer non è pronto a ricevere i fotogrammi AVC."
                            }
                            encoded.position(bufferInfo.offset)
                            encoded.limit(bufferInfo.offset + bufferInfo.size)
                            muxer.writeSampleData(muxerTrack, encoded, bufferInfo)
                        }
                        outputEnded = bufferInfo.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM != 0
                        codec.releaseOutputBuffer(outputIndex, false)
                        lastProgressNanos = System.nanoTime()
                    }
                }
                val now = System.nanoTime()
                check(now - lastProgressNanos < TimeUnit.SECONDS.toNanos(30)) {
                    "Encoder H.264 senza avanzamento per 30s: frame inviati=$submittedFrames/$frameCount, inputEnded=$inputEnded, outputEnded=$outputEnded, muxerStarted=$muxerStarted."
                }
                check(now - encoderStartedNanos < TimeUnit.SECONDS.toNanos(90)) {
                    "Timeout totale encoder H.264 dopo 90s: frame inviati=$submittedFrames/$frameCount, inputEnded=$inputEnded, outputEnded=$outputEnded, muxerStarted=$muxerStarted."
                }
            }
            check(submittedFrames == frameCount && muxerStarted) {
                "L'encoder non ha prodotto tutti i fotogrammi del video fixture."
            }
        } finally {
            runCatching { codec.stop() }
            codec.release()
            if (muxerStarted) runCatching { muxer.stop() }
            muxer.release()
        }
    }

    private fun fillMovingFrame(
        image: android.media.Image,
        frameIndex: Int,
        baseRgb: IntArray,
        barRgb: IntArray
    ) {
        val width = image.width
        val height = image.height
        val barStart = (frameIndex * 2) % (width - 18)
        val planes = image.planes
        val yPlane = planes[0]
        val uPlane = planes[1]
        val vPlane = planes[2]

        fun rgbAt(x: Int, y: Int): IntArray =
            if (x in barStart until (barStart + 18)) barRgb else baseRgb

        for (y in 0 until height) {
            for (x in 0 until width) {
                val rgb = rgbAt(x, y)
                val luma = (((66 * rgb[0] + 129 * rgb[1] + 25 * rgb[2] + 128) shr 8) + 16).coerceIn(0, 255)
                val index = y * yPlane.rowStride + x * yPlane.pixelStride
                yPlane.buffer.put(index, luma.toByte())
            }
        }
        for (y in 0 until height step 2) {
            for (x in 0 until width step 2) {
                val samples = listOf(
                    rgbAt(x, y), rgbAt((x + 1).coerceAtMost(width - 1), y),
                    rgbAt(x, (y + 1).coerceAtMost(height - 1)),
                    rgbAt((x + 1).coerceAtMost(width - 1), (y + 1).coerceAtMost(height - 1))
                )
                val red = samples.sumOf { it[0] } / samples.size
                val green = samples.sumOf { it[1] } / samples.size
                val blue = samples.sumOf { it[2] } / samples.size
                val u = (((-38 * red - 74 * green + 112 * blue + 128) shr 8) + 128).coerceIn(0, 255)
                val v = (((112 * red - 94 * green - 18 * blue + 128) shr 8) + 128).coerceIn(0, 255)
                val chromaX = x / 2
                val chromaY = y / 2
                uPlane.buffer.put(chromaY * uPlane.rowStride + chromaX * uPlane.pixelStride, u.toByte())
                vPlane.buffer.put(chromaY * vPlane.rowStride + chromaX * vPlane.pixelStride, v.toByte())
            }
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
