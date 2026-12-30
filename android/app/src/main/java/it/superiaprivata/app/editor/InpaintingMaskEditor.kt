package it.superiaprivata.app.editor

import android.graphics.Bitmap
import android.graphics.Canvas as AndroidCanvas
import android.graphics.Paint as AndroidPaint
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import kotlin.math.min

/**
 * Paints an AI inpainting mask over a source photo.
 * White means regenerate; black means preserve. Coordinates are normalized
 * against the fitted photo, so the exported mask always matches source pixels.
 * The caller owns persistence and must store the returned bitmap encrypted.
 */
@Composable
fun InpaintingMaskEditor(
    sourceBitmap: Bitmap,
    onMaskReady: (Bitmap) -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    val strokes = remember(sourceBitmap) { mutableStateListOf<List<Offset>>() }
    var brushFraction by remember(sourceBitmap) { mutableFloatStateOf(0.035f) }

    Column(modifier = modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text("Pennello AI · bianco = modifica, nero = conserva",
            style = MaterialTheme.typography.titleMedium)
        Canvas(
            modifier = Modifier.weight(1f).fillMaxWidth().pointerInput(sourceBitmap, brushFraction) {
                detectDragGestures(
                    onDragStart = { point ->
                        val rect = fittedRect(size.width.toFloat(), size.height.toFloat(),
                            sourceBitmap.width, sourceBitmap.height)
                        if (rect.contains(point)) {
                            strokes.add(listOf(Offset(
                                ((point.x - rect.left) / rect.width).coerceIn(0f, 1f),
                                ((point.y - rect.top) / rect.height).coerceIn(0f, 1f)
                            )))
                        }
                    },
                    onDrag = { change, _ ->
                        change.consume()
                        val rect = fittedRect(size.width.toFloat(), size.height.toFloat(),
                            sourceBitmap.width, sourceBitmap.height)
                        if (strokes.isNotEmpty() && rect.contains(change.position)) {
                            val point = Offset(
                                ((change.position.x - rect.left) / rect.width).coerceIn(0f, 1f),
                                ((change.position.y - rect.top) / rect.height).coerceIn(0f, 1f)
                            )
                            val last = strokes.last()
                            strokes[strokes.lastIndex] = last + point
                        }
                    },
                    onDragEnd = { },
                    onDragCancel = { }
                )
            }
        ) {
            val rect = fittedRect(size.width, size.height, sourceBitmap.width, sourceBitmap.height)
            drawImage(
                sourceBitmap.asImageBitmap(),
                dstOffset = IntOffset(rect.left.toInt(), rect.top.toInt()),
                dstSize = IntSize(rect.width.toInt().coerceAtLeast(1), rect.height.toInt().coerceAtLeast(1))
            )
            strokes.forEach { points ->
                if (points.isNotEmpty()) {
                    val path = Path().apply {
                        moveTo(rect.left + points.first().x * rect.width,
                            rect.top + points.first().y * rect.height)
                        points.drop(1).forEach {
                            lineTo(rect.left + it.x * rect.width, rect.top + it.y * rect.height)
                        }
                    }
                    val width = brushFraction * min(rect.width, rect.height)
                    if (points.size == 1) {
                        drawCircle(Color.White, width / 2f,
                            Offset(rect.left + points[0].x * rect.width,
                                rect.top + points[0].y * rect.height))
                    } else {
                        drawPath(path, Color.White, style = Stroke(width = width))
                    }
                }
            }
        }
        Text("Dimensione pennello")
        Slider(value = brushFraction, onValueChange = { brushFraction = it }, valueRange = 0.008f..0.12f)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(onClick = { strokes.clear() }) { Text("Cancella selezione") }
            OutlinedButton(onClick = onClose) { Text("Indietro") }
            Button(onClick = {
                onMaskReady(createMask(sourceBitmap.width, sourceBitmap.height, strokes, brushFraction))
            }, enabled = strokes.isNotEmpty()) { Text("Usa maschera") }
        }
    }
}

private data class PhotoRect(val left: Float, val top: Float, val width: Float, val height: Float) {
    fun contains(point: Offset) =
        point.x >= left && point.x <= left + width && point.y >= top && point.y <= top + height
}

private fun fittedRect(viewWidth: Float, viewHeight: Float, imageWidth: Int, imageHeight: Int): PhotoRect {
    val scale = min(viewWidth / imageWidth, viewHeight / imageHeight)
    val width = imageWidth * scale
    val height = imageHeight * scale
    return PhotoRect((viewWidth - width) / 2f, (viewHeight - height) / 2f, width, height)
}

private fun createMask(
    width: Int,
    height: Int,
    strokes: List<List<Offset>>,
    brushFraction: Float
): Bitmap {
    val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
    val canvas = AndroidCanvas(bitmap)
    canvas.drawColor(android.graphics.Color.BLACK)
    val paint = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
        color = android.graphics.Color.WHITE
        style = AndroidPaint.Style.STROKE
        strokeCap = AndroidPaint.Cap.ROUND
        strokeJoin = AndroidPaint.Join.ROUND
        strokeWidth = brushFraction * min(width, height)
    }
    strokes.forEach { points ->
        if (points.isNotEmpty()) {
            val path = android.graphics.Path().apply {
                moveTo(points.first().x * width, points.first().y * height)
                points.drop(1).forEach { lineTo(it.x * width, it.y * height) }
            }
            if (points.size == 1) {
                canvas.drawCircle(points[0].x * width, points[0].y * height,
                    paint.strokeWidth / 2f, AndroidPaint(paint).apply { style = AndroidPaint.Style.FILL })
            } else canvas.drawPath(path, paint)
        }
    }
    return bitmap
}
