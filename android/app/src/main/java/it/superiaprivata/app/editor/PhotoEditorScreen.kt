package it.superiaprivata.app.editor

import android.graphics.Bitmap
import android.graphics.Rect
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.weight
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import kotlin.math.min

/**
 * Native photo editing surface. All operations run on the device and preserve
 * the imported original; only the explicitly exported result is persisted.
 */
@Composable
fun PhotoEditorScreen(
    sourceBitmap: Bitmap,
    onSave: (Bitmap) -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    var rotation by remember(sourceBitmap) { mutableFloatStateOf(0f) }
    var flipHorizontal by remember(sourceBitmap) { mutableStateOf(false) }
    var squareCrop by remember(sourceBitmap) { mutableStateOf(false) }
    var exposure by remember(sourceBitmap) { mutableFloatStateOf(0f) }
    var contrast by remember(sourceBitmap) { mutableFloatStateOf(1f) }
    var saturation by remember(sourceBitmap) { mutableFloatStateOf(1f) }

    val crop = remember(sourceBitmap, squareCrop) {
        if (!squareCrop) null else {
            val side = min(sourceBitmap.width, sourceBitmap.height)
            val left = (sourceBitmap.width - side) / 2
            val top = (sourceBitmap.height - side) / 2
            Rect(left, top, left + side, top + side)
        }
    }
    val adjustments = remember(exposure, contrast, saturation) {
        PhotoAdjustments(exposure = exposure, contrast = contrast, saturation = saturation)
    }
    val preview = remember(sourceBitmap, crop, rotation, flipHorizontal, adjustments) {
        PhotoImageProcessor.transform(
            source = sourceBitmap,
            crop = crop,
            rotationDegrees = rotation,
            flipHorizontal = flipHorizontal,
            adjustments = adjustments
        )
    }
    DisposableEffect(preview) {
        onDispose {
            if (preview !== sourceBitmap && !preview.isRecycled) preview.recycle()
        }
    }

    Surface(modifier = modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        Column(
            modifier = Modifier.fillMaxSize().padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                OutlinedButton(onClick = onClose) { Text("Indietro") }
                Text("Modifica foto", style = MaterialTheme.typography.titleLarge)
                Button(onClick = { onSave(preview) }) { Text("Salva") }
            }
            Image(
                bitmap = preview.asImageBitmap(),
                contentDescription = "Anteprima fotografia modificata",
                modifier = Modifier.fillMaxWidth().weight(1f).heightIn(min = 180.dp),
                contentScale = ContentScale.Fit
            )
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                OutlinedButton(onClick = { rotation = (rotation + 270f) % 360f }) { Text("Ruota") }
                OutlinedButton(onClick = { flipHorizontal = !flipHorizontal }) { Text("Specchia") }
                OutlinedButton(onClick = { squareCrop = !squareCrop }) {
                    Text(if (squareCrop) "Ritaglio libero" else "Ritaglia 1:1")
                }
                OutlinedButton(onClick = {
                    rotation = 0f
                    flipHorizontal = false
                    squareCrop = false
                    exposure = 0f
                    contrast = 1f
                    saturation = 1f
                }) { Text("Ripristina") }
            }
            Text("Esposizione · ${"%.1f".format(exposure)}")
            Slider(value = exposure, onValueChange = { exposure = it }, valueRange = -2f..2f)
            Text("Contrasto · ${"%.1f".format(contrast)}")
            Slider(value = contrast, onValueChange = { contrast = it }, valueRange = 0f..2f)
            Text("Saturazione · ${"%.1f".format(saturation)}")
            Slider(value = saturation, onValueChange = { saturation = it }, valueRange = 0f..2f)
        }
    }
}
