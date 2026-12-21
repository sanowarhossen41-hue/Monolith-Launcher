package com.monolith.launcher.ui

import android.app.WallpaperColors
import android.app.WallpaperManager
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas as AndroidCanvas
import android.graphics.Color as AndroidColor
import android.graphics.ImageDecoder
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path as AndroidPath
import android.graphics.RadialGradient
import android.graphics.Shader
import android.net.Uri
import android.os.Build
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import com.monolith.launcher.data.WallpaperStyle
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.util.UUID
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/** Warm off-white sky used above the ridge. */
val SkyTop = Color(0xFFF3EEE7)
val SkyBottom = Color(0xFFECE5DC)

private val Ridge: List<Pair<Float, Float>> = listOf(
    0.000f to 0.293f,
    0.045f to 0.281f,
    0.085f to 0.289f,
    0.125f to 0.277f,
    0.162f to 0.286f,
    0.200f to 0.274f,
    0.235f to 0.282f,
    0.272f to 0.271f,
    0.306f to 0.279f,
    0.342f to 0.268f,
    0.376f to 0.277f,
    0.412f to 0.266f,
    0.446f to 0.274f,
    0.482f to 0.264f,
    0.516f to 0.272f,
    0.550f to 0.262f,
    0.582f to 0.270f,
    0.612f to 0.260f,
    0.640f to 0.268f,
    0.666f to 0.257f,
    0.688f to 0.265f,
    0.710f to 0.252f,
    0.732f to 0.263f,
    0.756f to 0.255f,
    0.786f to 0.264f,
    0.816f to 0.253f,
    0.846f to 0.261f,
    0.874f to 0.251f,
    0.902f to 0.259f,
    0.930f to 0.249f,
    0.958f to 0.257f,
    0.980f to 0.249f,
    1.000f to 0.255f,
)

fun DrawScope.drawWallpaper(
    size: Size,
    style: WallpaperStyle = WallpaperStyle.MONOLITH,
    customImage: ImageBitmap? = null,
) {
    if (customImage != null) {
        drawRect(Color.Black)
        val scale = max(size.width / customImage.width, size.height / customImage.height)
        val width = (customImage.width * scale).roundToInt().coerceAtLeast(1)
        val height = (customImage.height * scale).roundToInt().coerceAtLeast(1)
        drawImage(
            image = customImage,
            dstOffset = IntOffset(
                ((size.width - width) / 2f).roundToInt(),
                ((size.height - height) / 2f).roundToInt(),
            ),
            dstSize = IntSize(width, height),
        )
        return
    }

    when (style) {
        WallpaperStyle.MONOLITH -> {
            drawRect(Color.Black)
            val sky = Path().apply {
                moveTo(0f, 0f)
                lineTo(size.width, 0f)
                for (index in Ridge.indices.reversed()) {
                    lineTo(Ridge[index].first * size.width, Ridge[index].second * size.height)
                }
                close()
            }
            drawPath(
                path = sky,
                brush = Brush.verticalGradient(
                    colors = listOf(SkyTop, SkyBottom),
                    startY = 0f,
                    endY = size.height * 0.33f,
                ),
            )
            val mountain = Path().apply {
                moveTo(0f, Ridge.first().second * size.height)
                for (index in 1 until Ridge.size) {
                    lineTo(Ridge[index].first * size.width, Ridge[index].second * size.height)
                }
                lineTo(size.width, size.height)
                lineTo(0f, size.height)
                close()
            }
            drawPath(mountain, Color.Black)
        }

        WallpaperStyle.OBSIDIAN -> {
            drawRect(
                brush = Brush.verticalGradient(
                    colors = listOf(Color(0xFF1A1B1F), Color(0xFF0B0C0E), Color(0xFF050506)),
                    startY = 0f,
                    endY = size.height,
                ),
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color.White.copy(alpha = 0.06f), Color.Transparent),
                    center = Offset(size.width * 0.5f, size.height * 0.22f),
                    radius = size.width * 0.85f,
                ),
                center = Offset(size.width * 0.5f, size.height * 0.22f),
                radius = size.width * 0.85f,
            )
        }

        WallpaperStyle.MIDNIGHT -> {
            drawRect(
                brush = Brush.verticalGradient(
                    colors = listOf(Color(0xFF0E172A), Color(0xFF080D18), Color(0xFF030508)),
                    startY = 0f,
                    endY = size.height,
                ),
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0xFF3B82F6).copy(alpha = 0.14f), Color.Transparent),
                    center = Offset(size.width * 0.25f, size.height * 0.18f),
                    radius = size.width * 0.9f,
                ),
                center = Offset(size.width * 0.25f, size.height * 0.18f),
                radius = size.width * 0.9f,
            )
        }

        WallpaperStyle.OLED_BLACK -> {
            drawRect(Color.Black)
        }
        WallpaperStyle.IOS_27_TITANIUM -> {
            drawRect(
                brush = Brush.linearGradient(
                    colors = listOf(
                        Color(0xFF4B3D30),
                        Color(0xFF8A7560),
                        Color(0xFFD5C4AE),
                    ),
                    start = Offset(0f, 0f),
                    end = Offset(size.width, size.height * 0.42f),
                ),
            )
            // Deep espresso lower sweep
            val lowerWave = Path().apply {
                moveTo(0f, size.height * 0.46f)
                cubicTo(
                    size.width * 0.34f, size.height * 0.34f,
                    size.width * 0.72f, size.height * 0.52f,
                    size.width, size.height * 0.38f,
                )
                lineTo(size.width, size.height)
                lineTo(0f, size.height)
                close()
            }
            drawPath(
                path = lowerWave,
                brush = Brush.linearGradient(
                    colors = listOf(
                        Color(0xFF231D19),
                        Color(0xFF3E332B),
                        Color(0xFF7B6754),
                    ),
                    start = Offset(0f, size.height * 0.85f),
                    end = Offset(size.width, size.height * 0.35f),
                ),
            )
            // Mid sweeping champagne glass ribbon
            val midRibbon = Path().apply {
                moveTo(-size.width * 0.1f, size.height * 0.56f)
                cubicTo(
                    size.width * 0.28f, size.height * 0.24f,
                    size.width * 0.72f, size.height * 0.30f,
                    size.width * 1.1f, size.height * 0.10f,
                )
                lineTo(size.width * 1.1f, size.height * 0.42f)
                cubicTo(
                    size.width * 0.65f, size.height * 0.58f,
                    size.width * 0.25f, size.height * 0.62f,
                    -size.width * 0.1f, size.height * 0.82f,
                )
                close()
            }
            drawPath(
                path = midRibbon,
                brush = Brush.linearGradient(
                    colors = listOf(
                        Color(0xFF6B5948).copy(alpha = 0.65f),
                        Color(0xFFCBB8A2).copy(alpha = 0.78f),
                        Color(0xFFE7DAC9).copy(alpha = 0.68f),
                    ),
                    start = Offset(0f, size.height * 0.7f),
                    end = Offset(size.width, size.height * 0.15f),
                ),
            )
            // Upper-left sculpted arc
            val upperArc = Path().apply {
                moveTo(0f, 0f)
                lineTo(size.width * 0.62f, 0f)
                cubicTo(
                    size.width * 0.52f, size.height * 0.24f,
                    size.width * 0.26f, size.height * 0.36f,
                    0f, size.height * 0.44f,
                )
                close()
            }
            drawPath(
                path = upperArc,
                brush = Brush.linearGradient(
                    colors = listOf(
                        Color(0xFF534437),
                        Color(0xFFA7917A),
                        Color(0xFFD8C8B4).copy(alpha = 0.88f),
                    ),
                    start = Offset(0f, 0f),
                    end = Offset(size.width * 0.55f, size.height * 0.32f),
                ),
            )
            // Luminous glass fold rim highlights
            val fold1 = Path().apply {
                moveTo(0f, size.height * 0.44f)
                cubicTo(
                    size.width * 0.26f, size.height * 0.36f,
                    size.width * 0.52f, size.height * 0.24f,
                    size.width * 0.62f, 0f,
                )
            }
            drawPath(
                path = fold1,
                color = Color(0xFFF6EFE6).copy(alpha = 0.42f),
                style = Stroke(width = 3.2f),
            )
            val fold2 = Path().apply {
                moveTo(0f, size.height * 0.72f)
                cubicTo(
                    size.width * 0.32f, size.height * 0.58f,
                    size.width * 0.70f, size.height * 0.56f,
                    size.width, size.height * 0.38f,
                )
            }
            drawPath(
                path = fold2,
                color = Color(0xFFF2E8DA).copy(alpha = 0.30f),
                style = Stroke(width = 2.6f),
            )
            val fold3 = Path().apply {
                moveTo(0f, size.height * 0.86f)
                cubicTo(
                    size.width * 0.38f, size.height * 0.72f,
                    size.width * 0.76f, size.height * 0.76f,
                    size.width, size.height * 0.62f,
                )
            }
            drawPath(
                path = fold3,
                color = Color(0xFFEDE0CE).copy(alpha = 0.22f),
                style = Stroke(width = 2.2f),
            )
        }

    }
}

data class WallpaperLuminance(
    val topStripLuminance: Float = 0f,
    val overallLuminance: Float = 0f,
) {
    val useLightStatusBarIcons: Boolean get() = topStripLuminance > 0.52f
    val isLightBackdrop: Boolean get() = overallLuminance > 0.50f
}

fun computeWallpaperLuminance(
    style: WallpaperStyle,
    customImage: ImageBitmap?,
    screenAspectRatio: Float = 9f / 19.5f,
    systemFallbackLuminance: Float? = null,
): WallpaperLuminance {
    if (customImage != null) {
        return sampleBitmapLuminance(customImage.asAndroidBitmap(), screenAspectRatio)
    }
    return when (style) {
        WallpaperStyle.MONOLITH -> WallpaperLuminance(
            topStripLuminance = SkyTop.luminance(),
            overallLuminance = 0.24f,
        )

        WallpaperStyle.OBSIDIAN -> WallpaperLuminance(
            topStripLuminance = Color(0xFF1A1B1F).luminance(),
            overallLuminance = 0.04f,
        )

        WallpaperStyle.MIDNIGHT -> WallpaperLuminance(
            topStripLuminance = Color(0xFF0E172A).luminance(),
            overallLuminance = 0.05f,
        )

        WallpaperStyle.OLED_BLACK -> WallpaperLuminance(
            topStripLuminance = systemFallbackLuminance?.takeIf { false } ?: 0f,
            overallLuminance = 0f,
        )

        WallpaperStyle.IOS_27_TITANIUM -> WallpaperLuminance(
            topStripLuminance = 0.40f,
            overallLuminance = 0.34f,
        )
    }
}

fun sampleBitmapLuminance(
    source: Bitmap,
    screenAspectRatio: Float = 9f / 19.5f,
): WallpaperLuminance {
    val bmp = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O &&
        source.config == Bitmap.Config.HARDWARE
    ) {
        try {
            source.copy(Bitmap.Config.ARGB_8888, false) ?: return WallpaperLuminance()
        } catch (_: Throwable) {
            return WallpaperLuminance()
        }
    } else {
        source
    }
    val w = bmp.width
    val h = bmp.height
    if (w <= 0 || h <= 0) return WallpaperLuminance()

    val bmpRatio = w.toFloat() / h.toFloat()
    val visLeft: Int
    val visTop: Int
    val visWidth: Int
    val visHeight: Int
    if (bmpRatio > screenAspectRatio) {
        visHeight = h
        visWidth = (h * screenAspectRatio).roundToInt().coerceIn(1, w)
        visLeft = (w - visWidth) / 2
        visTop = 0
    } else {
        visWidth = w
        visHeight = (w / screenAspectRatio).roundToInt().coerceIn(1, h)
        visLeft = 0
        visTop = (h - visHeight) / 2
    }

    val topStripBottom = (visTop + (visHeight * 0.09f).roundToInt().coerceAtLeast(1))
        .coerceAtMost(visTop + visHeight)

    fun avgRegion(left: Int, top: Int, right: Int, bottom: Int, cols: Int, rows: Int): Float {
        var total = 0.0
        var count = 0
        val dx = max(1, (right - left) / cols)
        val dy = max(1, (bottom - top) / rows)
        var y = top
        while (y < bottom) {
            var x = left
            while (x < right) {
                val pixel = bmp.getPixel(x.coerceIn(0, w - 1), y.coerceIn(0, h - 1))
                total += pixelRelativeLuminance(pixel)
                count++
                x += dx
            }
            y += dy
        }
        return if (count == 0) 0f else (total / count).toFloat().coerceIn(0f, 1f)
    }

    val topLum = avgRegion(visLeft, visTop, visLeft + visWidth, topStripBottom, cols = 20, rows = 6)
    val allLum = avgRegion(visLeft, visTop, visLeft + visWidth, visTop + visHeight, cols = 16, rows = 24)
    if (bmp !== source) bmp.recycle()
    return WallpaperLuminance(topStripLuminance = topLum, overallLuminance = allLum)
}

private fun pixelRelativeLuminance(argb: Int): Double {
    val r = AndroidColor.red(argb) / 255.0
    val g = AndroidColor.green(argb) / 255.0
    val b = AndroidColor.blue(argb) / 255.0
    return 0.2126 * r + 0.7152 * g + 0.0722 * b
}

fun sampleSystemWallpaperLuminance(context: Context): Float? {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O_MR1) return null
    return try {
        val wm = WallpaperManager.getInstance(context)
        val colors: WallpaperColors = wm.getWallpaperColors(WallpaperManager.FLAG_SYSTEM) ?: return null
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
            (colors.colorHints and WallpaperColors.HINT_SUPPORTS_DARK_TEXT) != 0
        ) {
            0.78f
        } else {
            colors.primaryColor.luminance()
        }
    } catch (_: Throwable) {
        null
    }
}

@Composable
fun rememberWallpaperLuminance(
    style: WallpaperStyle,
    customImage: ImageBitmap?,
    screenSize: IntSize,
): WallpaperLuminance {
    val context = LocalContext.current.applicationContext
    val aspect = if (screenSize.width > 0 && screenSize.height > 0) {
        screenSize.width.toFloat() / screenSize.height.toFloat()
    } else {
        9f / 19.5f
    }
    val result by produceState(
        initialValue = computeWallpaperLuminance(style, null, aspect),
        key1 = style,
        key2 = customImage,
        key3 = aspect,
    ) {
        value = withContext(Dispatchers.Default) {
            val sysFallback = sampleSystemWallpaperLuminance(context)
            computeWallpaperLuminance(style, customImage, aspect, sysFallback)
        }
    }
    return result
}

@Composable
fun rememberBlurredWallpaperBackdrop(
    style: WallpaperStyle,
    customImage: ImageBitmap?,
    screenSize: IntSize,
    blurLevel: Float = 1.0f,
): ImageBitmap? {
    val keyW = (screenSize.width / 8).coerceIn(96, 180)
    val keyH = (screenSize.height / 8).coerceIn(160, 380)
    val quantizedBlur = (blurLevel * 10f).roundToInt()
    val backdrop by produceState<ImageBitmap?>(
        initialValue = null,
        key1 = style to quantizedBlur,
        key2 = customImage,
        key3 = keyW to keyH,
    ) {
        value = withContext(Dispatchers.Default) {
            val radius = (blurLevel * 9f).roundToInt().coerceIn(2, 20)
            renderBlurredWallpaperBitmap(style, customImage, keyW, keyH, radius)?.asImageBitmap()
        }
    }
    return backdrop
}

private fun renderBlurredWallpaperBitmap(
    style: WallpaperStyle,
    customImage: ImageBitmap?,
    width: Int,
    height: Int,
    blurRadius: Int = 9,
): Bitmap? {
    if (width <= 0 || height <= 0) return null
    val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
    val canvas = AndroidCanvas(bitmap)
    val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)

    if (customImage != null) {
        canvas.drawColor(AndroidColor.BLACK)
        val src = customImage.asAndroidBitmap()
        val scale = max(width.toFloat() / src.width, height.toFloat() / src.height)
        val dstW = (src.width * scale).roundToInt().coerceAtLeast(1)
        val dstH = (src.height * scale).roundToInt().coerceAtLeast(1)
        val left = ((width - dstW) / 2f).roundToInt()
        val top = ((height - dstH) / 2f).roundToInt()
        val dstRect = android.graphics.Rect(left, top, left + dstW, top + dstH)
        try {
            canvas.drawBitmap(src, null, dstRect, paint)
        } catch (_: Throwable) {
            canvas.drawColor(AndroidColor.DKGRAY)
        }
    } else {
        drawProceduralWallpaperToCanvas(canvas, width.toFloat(), height.toFloat(), style)
    }

    fastBoxBlur(bitmap, radius = blurRadius, passes = 3)
    return bitmap
}

private fun drawProceduralWallpaperToCanvas(
    canvas: AndroidCanvas,
    w: Float,
    h: Float,
    style: WallpaperStyle,
) {
    val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    when (style) {
        WallpaperStyle.MONOLITH -> {
            canvas.drawColor(AndroidColor.BLACK)
            val skyPath = AndroidPath().apply {
                moveTo(0f, 0f)
                lineTo(w, 0f)
                for (index in Ridge.indices.reversed()) {
                    lineTo(Ridge[index].first * w, Ridge[index].second * h)
                }
                close()
            }
            paint.shader = LinearGradient(
                0f,
                0f,
                0f,
                h * 0.33f,
                0xFFF3EEE7.toInt(),
                0xFFECE5DC.toInt(),
                Shader.TileMode.CLAMP,
            )
            canvas.drawPath(skyPath, paint)
            paint.shader = null
            paint.color = AndroidColor.BLACK
            val mtnPath = AndroidPath().apply {
                moveTo(0f, Ridge.first().second * h)
                for (index in 1 until Ridge.size) {
                    lineTo(Ridge[index].first * w, Ridge[index].second * h)
                }
                lineTo(w, h)
                lineTo(0f, h)
                close()
            }
            canvas.drawPath(mtnPath, paint)
        }

        WallpaperStyle.OBSIDIAN -> {
            paint.shader = LinearGradient(
                0f,
                0f,
                0f,
                h,
                intArrayOf(0xFF1A1B1F.toInt(), 0xFF0B0C0E.toInt(), 0xFF050506.toInt()),
                null,
                Shader.TileMode.CLAMP,
            )
            canvas.drawRect(0f, 0f, w, h, paint)
            paint.shader = RadialGradient(
                w * 0.5f,
                h * 0.22f,
                max(1f, w * 0.85f),
                0x10FFFFFF,
                0x00FFFFFF,
                Shader.TileMode.CLAMP,
            )
            canvas.drawCircle(w * 0.5f, h * 0.22f, w * 0.85f, paint)
        }

        WallpaperStyle.MIDNIGHT -> {
            paint.shader = LinearGradient(
                0f,
                0f,
                0f,
                h,
                intArrayOf(0xFF0E172A.toInt(), 0xFF080D18.toInt(), 0xFF030508.toInt()),
                null,
                Shader.TileMode.CLAMP,
            )
            canvas.drawRect(0f, 0f, w, h, paint)
            paint.shader = RadialGradient(
                w * 0.25f,
                h * 0.18f,
                max(1f, w * 0.9f),
                0x243B82F6,
                0x003B82F6,
                Shader.TileMode.CLAMP,
            )
            canvas.drawCircle(w * 0.25f, h * 0.18f, w * 0.9f, paint)
        }

        WallpaperStyle.OLED_BLACK -> {
            canvas.drawColor(AndroidColor.BLACK)
        }
        WallpaperStyle.IOS_27_TITANIUM -> {
            paint.shader = LinearGradient(
                0f, 0f, w, h * 0.45f,
                intArrayOf(0xFF4B3D30.toInt(), 0xFF8A7560.toInt(), 0xFFD5C4AE.toInt()),
                null,
                Shader.TileMode.CLAMP,
            )
            canvas.drawRect(0f, 0f, w, h, paint)

            val lowerWave = AndroidPath().apply {
                moveTo(0f, h * 0.46f)
                cubicTo(w * 0.34f, h * 0.34f, w * 0.72f, h * 0.52f, w, h * 0.38f)
                lineTo(w, h)
                lineTo(0f, h)
                close()
            }
            paint.shader = LinearGradient(
                0f, h * 0.85f, w, h * 0.35f,
                intArrayOf(0xFF231D19.toInt(), 0xFF3E332B.toInt(), 0xFF7B6754.toInt()),
                null,
                Shader.TileMode.CLAMP,
            )
            canvas.drawPath(lowerWave, paint)

            val midRibbon = AndroidPath().apply {
                moveTo(-w * 0.1f, h * 0.56f)
                cubicTo(w * 0.28f, h * 0.24f, w * 0.72f, h * 0.30f, w * 1.1f, h * 0.10f)
                lineTo(w * 1.1f, h * 0.42f)
                cubicTo(w * 0.65f, h * 0.58f, w * 0.25f, h * 0.62f, -w * 0.1f, h * 0.82f)
                close()
            }
            paint.shader = LinearGradient(
                0f, h * 0.7f, w, h * 0.15f,
                intArrayOf(0xA66B5948.toInt(), 0xC7CBB8A2.toInt(), 0xADE7DAC9.toInt()),
                null,
                Shader.TileMode.CLAMP,
            )
            canvas.drawPath(midRibbon, paint)
            paint.shader = null
        }

    }
}

private fun fastBoxBlur(bitmap: Bitmap, radius: Int, passes: Int) {
    val w = bitmap.width
    val h = bitmap.height
    if (w < 3 || h < 3 || radius < 1) return

    val pixels = IntArray(w * h)
    val temp = IntArray(w * h)
    bitmap.getPixels(pixels, 0, w, 0, 0, w, h)
    val div = radius * 2 + 1

    repeat(passes) {
        for (y in 0 until h) {
            val row = y * w
            var rSum = 0
            var gSum = 0
            var bSum = 0
            for (i in -radius..radius) {
                val p = pixels[row + i.coerceIn(0, w - 1)]
                rSum += (p shr 16) and 0xFF
                gSum += (p shr 8) and 0xFF
                bSum += p and 0xFF
            }
            for (x in 0 until w) {
                temp[row + x] = (0xFF shl 24) or ((rSum / div) shl 16) or ((gSum / div) shl 8) or (bSum / div)
                val removeP = pixels[row + max(0, x - radius)]
                val addP = pixels[row + min(w - 1, x + radius + 1)]
                rSum += ((addP shr 16) and 0xFF) - ((removeP shr 16) and 0xFF)
                gSum += ((addP shr 8) and 0xFF) - ((removeP shr 8) and 0xFF)
                bSum += (addP and 0xFF) - (removeP and 0xFF)
            }
        }
        for (x in 0 until w) {
            var rSum = 0
            var gSum = 0
            var bSum = 0
            for (i in -radius..radius) {
                val p = temp[i.coerceIn(0, h - 1) * w + x]
                rSum += (p shr 16) and 0xFF
                gSum += (p shr 8) and 0xFF
                bSum += p and 0xFF
            }
            for (y in 0 until h) {
                pixels[y * w + x] = (0xFF shl 24) or ((rSum / div) shl 16) or ((gSum / div) shl 8) or (bSum / div)
                val removeP = temp[max(0, y - radius) * w + x]
                val addP = temp[min(h - 1, y + radius + 1) * w + x]
                rSum += ((addP shr 16) and 0xFF) - ((removeP shr 16) and 0xFF)
                gSum += ((addP shr 8) and 0xFF) - ((removeP shr 8) and 0xFF)
                bSum += (addP and 0xFF) - (removeP and 0xFF)
            }
        }
    }
    bitmap.setPixels(pixels, 0, w, 0, 0, w, h)
}

@Composable
fun rememberWallpaperImage(path: String?): ImageBitmap? {
    val image by produceState<ImageBitmap?>(initialValue = null, key1 = path) {
        value = if (path.isNullOrBlank()) {
            null
        } else {
            withContext(Dispatchers.IO) { decodeWallpaperImage(path) }
        }
    }
    return image
}

private fun decodeSampledWallpaperBitmap(context: Context, source: Uri): Bitmap? {
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    context.contentResolver.openInputStream(source)?.use {
        BitmapFactory.decodeStream(it, null, bounds)
    }
    if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
    var sample = 1
    while (max(bounds.outWidth / sample, bounds.outHeight / sample) > MAX_WALLPAPER_DIMENSION) {
        sample *= 2
    }
    return context.contentResolver.openInputStream(source)?.use {
        BitmapFactory.decodeStream(it, null, BitmapFactory.Options().apply { inSampleSize = sample })
    }
}

fun saveWallpaperImage(context: Context, source: Uri): String? {
    val directory = File(context.filesDir, "wallpapers")
    if (!directory.exists() && !directory.mkdirs()) return null

    val id = UUID.randomUUID().toString()
    val temporary = File(directory, "$id.tmp")
    val destination = File(directory, "$id.jpg")

    val decoded: Bitmap? = try {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            val imgSource = ImageDecoder.createSource(context.contentResolver, source)
            ImageDecoder.decodeBitmap(imgSource) { decoder, info, _ ->
                decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
                val longest = max(info.size.width, info.size.height)
                if (longest > MAX_WALLPAPER_DIMENSION) {
                    val scale = MAX_WALLPAPER_DIMENSION.toFloat() / longest
                    decoder.setTargetSize(
                        (info.size.width * scale).roundToInt().coerceAtLeast(1),
                        (info.size.height * scale).roundToInt().coerceAtLeast(1),
                    )
                }
            }
        } else {
            decodeSampledWallpaperBitmap(context, source)
        }
    } catch (_: Throwable) {
        try {
            decodeSampledWallpaperBitmap(context, source)
        } catch (_: Throwable) {
            null
        }
    }

    if (decoded == null) return null

    return try {
        temporary.outputStream().use { out ->
            decoded.compress(Bitmap.CompressFormat.JPEG, 92, out)
        }
        decoded.recycle()
        if (temporary.length() == 0L || !temporary.renameTo(destination)) {
            temporary.delete()
            destination.delete()
            null
        } else {
            destination.absolutePath
        }
    } catch (_: Throwable) {
        decoded.recycle()
        temporary.delete()
        destination.delete()
        null
    }
}

fun deleteStoredWallpaper(context: Context, path: String?) {
    if (path.isNullOrBlank()) return
    try {
        val directory = File(context.filesDir, "wallpapers").canonicalFile
        val candidate = File(path).canonicalFile
        if (candidate.parentFile == directory &&
            (candidate.name.endsWith(".image") || candidate.name.endsWith(".jpg"))
        ) {
            candidate.delete()
        }
    } catch (_: Exception) {
    }
}

private fun decodeWallpaperImage(path: String): ImageBitmap? {
    val file = File(path)
    if (!file.isFile || file.length() <= 0L) return null
    return try {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            ImageDecoder.decodeBitmap(ImageDecoder.createSource(file)) { decoder, info, _ ->
                decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
                val longest = max(info.size.width, info.size.height)
                if (longest > MAX_WALLPAPER_DIMENSION) {
                    val scale = MAX_WALLPAPER_DIMENSION.toFloat() / longest
                    decoder.setTargetSize(
                        (info.size.width * scale).roundToInt().coerceAtLeast(1),
                        (info.size.height * scale).roundToInt().coerceAtLeast(1),
                    )
                }
            }.asImageBitmap()
        } else {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(path, bounds)
            var sample = 1
            while (max(bounds.outWidth / sample, bounds.outHeight / sample) > MAX_WALLPAPER_DIMENSION) {
                sample *= 2
            }
            BitmapFactory.decodeFile(
                path,
                BitmapFactory.Options().apply { inSampleSize = sample },
            )?.asImageBitmap()
        }
    } catch (_: Exception) {
        null
    }
}

private const val MAX_WALLPAPER_DIMENSION = 2560

@Composable
fun Wallpaper(
    style: WallpaperStyle,
    modifier: Modifier = Modifier,
    customImage: ImageBitmap? = null,
) {
    Canvas(modifier) { drawWallpaper(size, style, customImage) }
}

suspend fun syncWallpaperToSystem(
    context: Context,
    style: WallpaperStyle,
    customImage: ImageBitmap?,
    blur: Boolean,
    blurLevel: Float,
    dim: Float,
) = withContext(Dispatchers.IO) {
    try {
        val dm = context.resources.displayMetrics
        val w = dm.widthPixels.coerceIn(720, 1440)
        val h = dm.heightPixels.coerceIn(1280, 3200)
        val bmp = if (blur) {
            val smallW = (w / 6).coerceIn(120, 240)
            val smallH = (h / 6).coerceIn(220, 520)
            val radius = (blurLevel * 9f).roundToInt().coerceIn(2, 20)
            val small = renderBlurredWallpaperBitmap(style, customImage, smallW, smallH, radius)
                ?: return@withContext
            Bitmap.createScaledBitmap(small, w, h, true).also {
                if (it !== small) small.recycle()
            }
        } else {
            val out = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
            val canvas = AndroidCanvas(out)
            if (customImage != null) {
                canvas.drawColor(AndroidColor.BLACK)
                val src = customImage.asAndroidBitmap()
                val scale = max(w.toFloat() / src.width, h.toFloat() / src.height)
                val dstW = (src.width * scale).roundToInt().coerceAtLeast(1)
                val dstH = (src.height * scale).roundToInt().coerceAtLeast(1)
                val left = ((w - dstW) / 2f).roundToInt()
                val top = ((h - dstH) / 2f).roundToInt()
                val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
                canvas.drawBitmap(src, null, android.graphics.Rect(left, top, left + dstW, top + dstH), paint)
            } else {
                drawProceduralWallpaperToCanvas(canvas, w.toFloat(), h.toFloat(), style)
            }
            out
        }
        if (dim > 0.01f) {
            val canvas = AndroidCanvas(bmp)
            val alpha = (dim.coerceIn(0f, 0.65f) * 255f).roundToInt()
            canvas.drawColor(AndroidColor.argb(alpha, 0, 0, 0))
        }
        val wm = WallpaperManager.getInstance(context)
        wm.setBitmap(bmp, null, true, WallpaperManager.FLAG_SYSTEM)
        bmp.recycle()
    } catch (_: Throwable) {
    }
}
