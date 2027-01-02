package it.superiaprivata.app.editor

import android.media.MediaCodecList
import android.media.MediaFormat
import android.os.Build
import android.util.Log
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Captures the AVC decoder inventory on the actual test device/emulator.
 * This is diagnostic only: it does not start an export or change codec selection.
 */
@RunWith(AndroidJUnit4::class)
class EditorVideoCodecDiagnosticsInstrumentedTest {

    @Test
    fun reportsDeviceAndAvcDecoderCapabilities() {
        val tag = "SuperIA-VideoCodec"
        Log.i(tag, "device manufacturer=${Build.MANUFACTURER}, model=${Build.MODEL}, sdk=${Build.VERSION.SDK_INT}, fingerprint=${Build.FINGERPRINT}")

        val decoders = MediaCodecList(MediaCodecList.ALL_CODECS).codecInfos
            .filter { !it.isEncoder }
            .filter { info -> info.supportedTypes.any { it.equals(MediaFormat.MIMETYPE_VIDEO_AVC, ignoreCase = true) } }

        decoders.forEach { info ->
            val capabilities = runCatching {
                val caps = info.getCapabilitiesForType(MediaFormat.MIMETYPE_VIDEO_AVC)
                val video = caps.videoCapabilities
                "widthAlignment=${video.widthAlignment}, heightAlignment=${video.heightAlignment}, maxWidth=${video.supportedWidths.upper}, maxHeight=${video.supportedHeights.upper}"
            }.getOrElse { "capabilities unavailable: ${it.javaClass.simpleName}: ${it.message}" }
            val acceleration = if (Build.VERSION.SDK_INT >= 29) {
                "hardwareAccelerated=${info.isHardwareAccelerated}, softwareOnly=${info.isSoftwareOnly}, vendor=${info.isVendor}"
            } else {
                "acceleration metadata unavailable before API 29"
            }
            Log.i(tag, "decoder name=${info.name}, $acceleration, $capabilities")
        }

        assertTrue("Il dispositivo deve esporre almeno un decoder AVC per poter valutare l'export H.264.", decoders.isNotEmpty())
    }
}
