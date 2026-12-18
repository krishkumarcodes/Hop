package com.showden.hop.ui.components

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import com.showden.hop.ui.theme.JetBrainsMonoFamily
import com.showden.hop.ui.theme.LocalHopPalette
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * Processes the raw wallpaper on a background thread (crop + downscale + stack blur) and caches
 * the final JPEG on disk so scrolling/restarts require zero runtime blur pass.
 */
object WallpaperProcessor {
    const val RAW_FILE = "wallpaper_raw.jpg"
    const val RENDERED_FILE = "wallpaper_blurred.jpg"

    fun renderAndCache(
        context: Context,
        cropScale: Float,
        cropOffsetX: Float,
        cropOffsetY: Float,
        blurRadius: Float
    ): String? {
        val rawFile = File(context.filesDir, RAW_FILE)
        val legacyFile = File(context.filesDir, "wallpaper.jpg")
        val srcFile = when {
            rawFile.exists() -> rawFile
            legacyFile.exists() -> legacyFile
            else -> return null
        }

        val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(srcFile.absolutePath, opts)
        val maxDim = max(opts.outWidth, opts.outHeight).coerceAtLeast(1)
        var sample = 1
        while (maxDim / sample > 1440) {
            sample *= 2
        }
        val loadOpts = BitmapFactory.Options().apply { inSampleSize = sample }
        val source = BitmapFactory.decodeFile(srcFile.absolutePath, loadOpts) ?: return null

        val w = source.width
        val h = source.height
        val zoom = cropScale.coerceIn(1f, 3f)
        val cropW = (w / zoom).roundToInt().coerceIn(16, w)
        val cropH = (h / zoom).roundToInt().coerceIn(16, h)

        val maxShiftX = (w - cropW) / 2f
        val maxShiftY = (h - cropH) / 2f
        val left = (((w - cropW) / 2f) - cropOffsetX.coerceIn(-1f, 1f) * maxShiftX).roundToInt().coerceIn(0, w - cropW)
        val top = (((h - cropH) / 2f) - cropOffsetY.coerceIn(-1f, 1f) * maxShiftY).roundToInt().coerceIn(0, h - cropH)

        val cropped = Bitmap.createBitmap(source, left, top, cropW, cropH, Matrix(), true)
        if (cropped !== source) source.recycle()

        val radius = blurRadius.roundToInt().coerceIn(0, 24)
        val finalBmp = if (radius > 0) {
            // Downscale before stack blur for crisp soft backdrop and fast execution
            val targetW = 720
            val targetH = ((cropped.height.toFloat() / cropped.width.coerceAtLeast(1)) * targetW).roundToInt().coerceIn(120, 1440)
            val scaled = Bitmap.createScaledBitmap(cropped, targetW, targetH, true)
            if (scaled !== cropped) cropped.recycle()
            stackBlur(scaled, radius)
        } else {
            cropped
        }

        val outFile = File(context.filesDir, RENDERED_FILE)
        FileOutputStream(outFile).use { out ->
            finalBmp.compress(Bitmap.CompressFormat.JPEG, 88, out)
        }
        finalBmp.recycle()
        return outFile.absolutePath
    }

    private fun stackBlur(src: Bitmap, radius: Int): Bitmap {
        val bitmap = src.copy(Bitmap.Config.ARGB_8888, true)
        if (src !== bitmap) src.recycle()
        val w = bitmap.width
        val h = bitmap.height
        val pix = IntArray(w * h)
        bitmap.getPixels(pix, 0, w, 0, 0, w, h)

        val wm = w - 1
        val hm = h - 1
        val wh = w * h
        val div = radius + radius + 1
        val r = IntArray(wh)
        val g = IntArray(wh)
        val b = IntArray(wh)
        val vmin = IntArray(max(w, h))

        var divsum = (div + 1) shr 1
        divsum *= divsum
        val dv = IntArray(256 * divsum)
        for (i in dv.indices) dv[i] = i / divsum

        val stack = Array(div) { IntArray(3) }
        val r1 = radius + 1

        var yw = 0
        var yi = 0
        for (y in 0 until h) {
            var rinsum = 0
            var ginsum = 0
            var binsum = 0
            var routsum = 0
            var goutsum = 0
            var boutsum = 0
            var rsum = 0
            var gsum = 0
            var bsum = 0

            for (i in -radius..radius) {
                val p = pix[yi + min(wm, max(i, 0))]
                val sir = stack[i + radius]
                sir[0] = (p and 0xff0000) shr 16
                sir[1] = (p and 0x00ff00) shr 8
                sir[2] = p and 0x0000ff
                val rbs = r1 - abs(i)
                rsum += sir[0] * rbs
                gsum += sir[1] * rbs
                bsum += sir[2] * rbs
                if (i > 0) {
                    rinsum += sir[0]
                    ginsum += sir[1]
                    binsum += sir[2]
                } else {
                    routsum += sir[0]
                    goutsum += sir[1]
                    boutsum += sir[2]
                }
            }

            var stackpointer = radius
            for (x in 0 until w) {
                r[yi] = dv[rsum]
                g[yi] = dv[gsum]
                b[yi] = dv[bsum]

                rsum -= routsum
                gsum -= goutsum
                bsum -= boutsum

                val stackstart = stackpointer - radius + div
                val sir = stack[stackstart % div]
                routsum -= sir[0]
                goutsum -= sir[1]
                boutsum -= sir[2]

                if (y == 0) vmin[x] = min(x + radius + 1, wm)
                val p = pix[yw + vmin[x]]
                sir[0] = (p and 0xff0000) shr 16
                sir[1] = (p and 0x00ff00) shr 8
                sir[2] = p and 0x0000ff

                rinsum += sir[0]
                ginsum += sir[1]
                binsum += sir[2]
                rsum += rinsum
                gsum += ginsum
                bsum += binsum

                stackpointer = (stackpointer + 1) % div
                val sirNext = stack[stackpointer % div]
                routsum += sirNext[0]
                goutsum += sirNext[1]
                boutsum += sirNext[2]
                rinsum -= sirNext[0]
                ginsum -= sirNext[1]
                binsum -= sirNext[2]
                yi++
            }
            yw += w
        }

        for (x in 0 until w) {
            var rinsum = 0
            var ginsum = 0
            var binsum = 0
            var routsum = 0
            var goutsum = 0
            var boutsum = 0
            var rsum = 0
            var gsum = 0
            var bsum = 0
            var yp = -radius * w

            for (i in -radius..radius) {
                yi = max(0, yp) + x
                val sir = stack[i + radius]
                sir[0] = r[yi]
                sir[1] = g[yi]
                sir[2] = b[yi]
                val rbs = r1 - abs(i)
                rsum += r[yi] * rbs
                gsum += g[yi] * rbs
                bsum += b[yi] * rbs
                if (i > 0) {
                    rinsum += sir[0]
                    ginsum += sir[1]
                    binsum += sir[2]
                } else {
                    routsum += sir[0]
                    goutsum += sir[1]
                    boutsum += sir[2]
                }
                if (i < hm) yp += w
            }

            yi = x
            var stackpointer = radius
            for (y in 0 until h) {
                pix[yi] = (-0x1000000 and pix[yi]) or (dv[rsum] shl 16) or (dv[gsum] shl 8) or dv[bsum]
                rsum -= routsum
                gsum -= goutsum
                bsum -= boutsum
                val stackstart = stackpointer - radius + div
                val sir = stack[stackstart % div]
                routsum -= sir[0]
                goutsum -= sir[1]
                boutsum -= sir[2]
                if (x == 0) vmin[y] = min(y + r1, hm) * w
                val p = x + vmin[y]
                sir[0] = r[p]
                sir[1] = g[p]
                sir[2] = b[p]
                rinsum += sir[0]
                ginsum += sir[1]
                binsum += sir[2]
                rsum += rinsum
                gsum += ginsum
                bsum += binsum
                stackpointer = (stackpointer + 1) % div
                val sirNext = stack[stackpointer]
                routsum += sirNext[0]
                goutsum += sirNext[1]
                boutsum += sirNext[2]
                rinsum -= sirNext[0]
                ginsum -= sirNext[1]
                binsum -= sirNext[2]
                yi += w
            }
        }

        bitmap.setPixels(pix, 0, w, 0, 0, w, h)
        return bitmap
    }
}

@Composable
fun WallpaperCropDialog(
    rawImagePath: String,
    initialDim: Float,
    initialBlur: Float,
    initialCropScale: Float,
    initialOffsetX: Float,
    initialOffsetY: Float,
    onDismiss: () -> Unit,
    onApply: (dim: Float, blur: Float, cropScale: Float, offsetX: Float, offsetY: Float) -> Unit,
    onClear: () -> Unit
) {
    val palette = LocalHopPalette.current
    var dim by remember(initialDim) { mutableFloatStateOf(initialDim.coerceIn(0f, 0.9f)) }
    var blur by remember(initialBlur) { mutableFloatStateOf(initialBlur.coerceIn(0f, 24f)) }
    var scale by remember(initialCropScale) { mutableFloatStateOf(initialCropScale.coerceIn(1f, 3f)) }
    var offsetX by remember(initialOffsetX) { mutableFloatStateOf(initialOffsetX.coerceIn(-1f, 1f)) }
    var offsetY by remember(initialOffsetY) { mutableFloatStateOf(initialOffsetY.coerceIn(-1f, 1f)) }

    val previewBmp by produceState<ImageBitmap?>(initialValue = null, rawImagePath) {
        value = withContext(Dispatchers.IO) {
            if (rawImagePath.isBlank() || !File(rawImagePath).exists()) null
            else runCatching {
                val opts = BitmapFactory.Options().apply { inSampleSize = 2 }
                BitmapFactory.decodeFile(rawImagePath, opts)?.asImageBitmap()
            }.getOrNull()
        }
    }

    HopDialog(
        onDismiss = onDismiss,
        title = "wallpaper frame",
        subtitle = "pinch or drag to crop, then tune dim and cached blur",
        buttons = {
            HopButton(text = "remove", danger = true, onClick = {
                onClear()
                onDismiss()
            })
            Spacer(Modifier.width(8.dp))
            HopButton(text = "cancel", onClick = onDismiss)
            Spacer(Modifier.width(8.dp))
            HopButton(text = "apply", primary = true, onClick = {
                onApply(dim, blur, scale, offsetX, offsetY)
                onDismiss()
            })
        }
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(200.dp)
                .clip(RoundedCornerShape(palette.cornerRadius))
                .background(palette.background)
                .border(1.dp, palette.divider, RoundedCornerShape(palette.cornerRadius))
                .pointerInput(Unit) {
                    detectTransformGestures { _, pan, zoom, _ ->
                        scale = (scale * zoom).coerceIn(1f, 3f)
                        val spanX = (size.width / 2f).coerceAtLeast(1f)
                        val spanY = (size.height / 2f).coerceAtLeast(1f)
                        offsetX = (offsetX + pan.x / spanX).coerceIn(-1f, 1f)
                        offsetY = (offsetY + pan.y / spanY).coerceIn(-1f, 1f)
                    }
                }
        ) {
            previewBmp?.let { bmp ->
                Image(
                    bitmap = bmp,
                    contentDescription = "Wallpaper crop preview",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            scaleX = scale
                            scaleY = scale
                            translationX = offsetX * size.width * 0.25f
                            translationY = offsetY * size.height * 0.25f
                        }
                )
            }
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(palette.background.copy(alpha = dim))
            )
            Column(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(12.dp)
            ) {
                Text(
                    text = "good evening",
                    style = MaterialTheme.typography.titleMedium,
                    color = palette.onBackground
                )
                Text(
                    text = "preview text readability",
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.muted
                )
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("dim", style = MaterialTheme.typography.labelMedium, color = palette.onSurface)
                Text("${(dim * 100).roundToInt()}%", style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily), color = palette.accent)
            }
            Slider(value = dim, onValueChange = { dim = it }, valueRange = 0f..0.9f)
        }

        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("blur (cached once)", style = MaterialTheme.typography.labelMedium, color = palette.onSurface)
                Text("${blur.roundToInt()}px", style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily), color = palette.accent)
            }
            Slider(value = blur, onValueChange = { blur = it }, valueRange = 0f..24f)
        }
    }
}
