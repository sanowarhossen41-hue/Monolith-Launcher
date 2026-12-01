package com.monolith.launcher.data

import android.app.ActivityOptions
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.LauncherActivityInfo
import android.content.pm.LauncherApps
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ImageDecoder
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PorterDuff
import android.graphics.PorterDuffColorFilter
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.drawable.AdaptiveIconDrawable
import android.graphics.drawable.Drawable
import android.net.Uri
import android.os.Build
import android.os.Process
import android.os.UserHandle
import android.provider.Settings
import android.util.LruCache
import android.view.View
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import com.monolith.launcher.R
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.util.UUID
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

class AppRepository(context: Context) {

    private val context = context.applicationContext
    private val launcherApps: LauncherApps? =
        this.context.getSystemService(Context.LAUNCHER_APPS_SERVICE) as? LauncherApps
    private val density: Int = this.context.resources.displayMetrics.densityDpi
    private val iconCache = LruCache<String, ImageBitmap>(192)
    private var activities: Map<String, LauncherActivityInfo> = emptyMap()
    @Volatile
    private var customIconPaths: Map<String, String> = emptyMap()
    private var registered: LauncherApps.Callback? = null

    fun setCustomIconPaths(paths: Map<String, String>) {
        if (customIconPaths != paths) {
            customIconPaths = paths
            iconCache.evictAll()
        }
    }

    suspend fun loadApps(): List<AppEntry> = withContext(Dispatchers.IO) {
        val service = launcherApps ?: return@withContext emptyList()
        val list = try {
            service.getActivityList(null, Process.myUserHandle())
        } catch (t: Throwable) {
            emptyList()
        }
        val map = LinkedHashMap<String, LauncherActivityInfo>()
        list.forEach { info ->
            val component = info.componentName
            if (component == null) return@forEach
            val key = component.flattenToShortString()
            if (!map.containsKey(key)) map[key] = info
        }
        activities = map
        map.map { (key, info) ->
            AppEntry(
                key = key,
                packageName = info.componentName.packageName,
                activityName = info.componentName.className,
                label = info.label?.toString()?.trim().orEmpty()
                    .ifEmpty { info.componentName.packageName },
            )
        }.sortedWith(compareBy(String.CASE_INSENSITIVE_ORDER) { it.label })
    }

    fun icon(key: String, sizePx: Int, monochrome: Boolean = false): ImageBitmap? {
        val customPath = customIconPaths[key]
        val cacheKey = "$key#$sizePx#${if (monochrome) "mono" else "color"}#${customPath.orEmpty().hashCode()}"
        iconCache.get(cacheKey)?.let { return it }

        if (!customPath.isNullOrBlank()) {
            val customBitmap = renderCustomIconFromFile(customPath, sizePx, monochrome)
            if (customBitmap != null) {
                return customBitmap.asImageBitmap().also { iconCache.put(cacheKey, it) }
            }
        }

        val info = activities[key] ?: return null
        return try {
            val drawable = info.getBadgedIcon(density)
            val bitmap = if (monochrome) {
                renderMonochromeGlyph(drawable, sizePx)
            } else {
                renderNormalizedColorIcon(drawable, sizePx)
            }
            bitmap.asImageBitmap().also { iconCache.put(cacheKey, it) }
        } catch (_: Throwable) {
            null
        }
    }

    private fun renderCustomIconFromFile(path: String, sizePx: Int, monochrome: Boolean): Bitmap? {
        val file = File(path)
        if (!file.isFile || file.length() <= 0L) return null
        val decoded = try {
            BitmapFactory.decodeFile(path)
        } catch (_: Throwable) {
            null
        } ?: return null

        return try {
            val visibleBounds = findVisibleBounds(decoded)
            if (visibleBounds == null) {
                decoded.recycle()
                return null
            }
            val opaque = hasOpaqueCorners(decoded, visibleBounds)
            val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)

            if (monochrome) {
                val mono = convertToFrostedSilhouette(decoded, visibleBounds)
                decoded.recycle()
                val out = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
                val outCanvas = Canvas(out)
                val targetExtent = sizePx * 0.64f
                val srcRect = if (opaque) centerSquareOf(visibleBounds) else visibleBounds
                val scale = min(targetExtent / srcRect.width().coerceAtLeast(1), targetExtent / srcRect.height().coerceAtLeast(1))
                val dstW = (srcRect.width() * scale).roundToInt().coerceAtLeast(1)
                val dstH = (srcRect.height() * scale).roundToInt().coerceAtLeast(1)
                val dstRect = Rect((sizePx - dstW) / 2, (sizePx - dstH) / 2, (sizePx + dstW) / 2, (sizePx + dstH) / 2)
                paint.colorFilter = PorterDuffColorFilter(Color.argb(242, 255, 255, 255), PorterDuff.Mode.SRC_IN)
                if (opaque) {
                    val save = outCanvas.save()
                    val corner = min(dstW, dstH) * 0.26f
                    outCanvas.clipPath(Path().apply { addRoundRect(RectF(dstRect), corner, corner, Path.Direction.CW) })
                    outCanvas.drawBitmap(mono, srcRect, dstRect, paint)
                    outCanvas.restoreToCount(save)
                } else {
                    outCanvas.drawBitmap(mono, srcRect, dstRect, paint)
                }
                mono.recycle()
                out
            } else {
                val out = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
                val canvas = Canvas(out)
                if (opaque) {
                    val srcSquare = centerSquareOf(visibleBounds)
                    val inset = (sizePx * 0.13f).roundToInt()
                    val innerSize = (sizePx - inset * 2).coerceAtLeast(1)
                    val dstRect = Rect(inset, inset, inset + innerSize, inset + innerSize)
                    val save = canvas.save()
                    val corner = innerSize * 0.26f
                    canvas.clipPath(Path().apply { addRoundRect(RectF(dstRect), corner, corner, Path.Direction.CW) })
                    canvas.drawBitmap(decoded, srcSquare, dstRect, paint)
                    canvas.restoreToCount(save)
                } else {
                    val targetExtent = sizePx * 0.70f
                    val srcW = visibleBounds.width().coerceAtLeast(1)
                    val srcH = visibleBounds.height().coerceAtLeast(1)
                    val scale = min(targetExtent / srcW, targetExtent / srcH)
                    val dstW = (srcW * scale).roundToInt().coerceAtLeast(1)
                    val dstH = (srcH * scale).roundToInt().coerceAtLeast(1)
                    val dstRect = Rect((sizePx - dstW) / 2, (sizePx - dstH) / 2, (sizePx + dstW) / 2, (sizePx + dstH) / 2)
                    canvas.drawBitmap(decoded, visibleBounds, dstRect, paint)
                }
                decoded.recycle()
                out
            }
        } catch (_: Throwable) {
            decoded.recycle()
            null
        }
    }

    private fun centerSquareOf(rect: Rect): Rect {
        val side = min(rect.width(), rect.height()).coerceAtLeast(1)
        val cx = rect.centerX()
        val cy = rect.centerY()
        val half = side / 2
        return Rect(cx - half, cy - half, cx - half + side, cy - half + side)
    }

    private fun renderNormalizedColorIcon(drawable: Drawable, sizePx: Int): Bitmap {
        val out = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)

        if (drawable is AdaptiveIconDrawable) {
            val inset = (sizePx * 0.14f).roundToInt()
            val innerSize = (sizePx - inset * 2).coerceAtLeast(1)
            val innerRect = RectF(
                inset.toFloat(),
                inset.toFloat(),
                (inset + innerSize).toFloat(),
                (inset + innerSize).toFloat(),
            )
            val corner = innerSize * 0.26f
            val clipPath = Path().apply {
                addRoundRect(innerRect, corner, corner, Path.Direction.CW)
            }
            val save = canvas.save()
            canvas.clipPath(clipPath)
            val extra = (innerSize * 0.22f).roundToInt()
            val layerBounds = Rect(
                inset - extra,
                inset - extra,
                inset + innerSize + extra,
                inset + innerSize + extra,
            )
            drawable.background?.let { bg ->
                bg.bounds = layerBounds
                bg.draw(canvas)
            }
            drawable.foreground?.let { fg ->
                fg.bounds = layerBounds
                fg.draw(canvas)
            }
            canvas.restoreToCount(save)
            return out
        }

        val raw = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
        val rawCanvas = Canvas(raw)
        drawable.setBounds(0, 0, sizePx, sizePx)
        drawable.draw(rawCanvas)

        val visibleBounds = findVisibleBounds(raw)
        if (visibleBounds == null) {
            raw.recycle()
            return out
        }

        val targetExtent = sizePx * 0.68f
        val srcW = visibleBounds.width().coerceAtLeast(1)
        val srcH = visibleBounds.height().coerceAtLeast(1)
        val scale = min(targetExtent / srcW, targetExtent / srcH)
        val dstW = (srcW * scale).roundToInt().coerceAtLeast(1)
        val dstH = (srcH * scale).roundToInt().coerceAtLeast(1)
        val dstLeft = (sizePx - dstW) / 2
        val dstTop = (sizePx - dstH) / 2
        val dstRect = Rect(dstLeft, dstTop, dstLeft + dstW, dstTop + dstH)

        val isOpaqueSquare = hasOpaqueCorners(raw, visibleBounds)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
        if (isOpaqueSquare) {
            val save = canvas.save()
            val rectF = RectF(dstRect)
            val corner = min(dstW, dstH) * 0.26f
            canvas.clipPath(Path().apply { addRoundRect(rectF, corner, corner, Path.Direction.CW) })
            canvas.drawBitmap(raw, visibleBounds, dstRect, paint)
            canvas.restoreToCount(save)
        } else {
            canvas.drawBitmap(raw, visibleBounds, dstRect, paint)
        }
        raw.recycle()
        return out
    }

    private fun renderMonochromeGlyph(drawable: Drawable, sizePx: Int): Bitmap {
        val raw = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
        val rawCanvas = Canvas(raw)

        val preferredLayer: Drawable? = if (drawable is AdaptiveIconDrawable) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && drawable.monochrome != null) {
                drawable.monochrome
            } else {
                drawable.foreground
            }
        } else {
            null
        }

        if (preferredLayer != null) {
            val pad = -(sizePx * 0.14f).roundToInt()
            preferredLayer.setBounds(pad, pad, sizePx - pad, sizePx - pad)
            preferredLayer.draw(rawCanvas)
        } else {
            drawable.setBounds(0, 0, sizePx, sizePx)
            drawable.draw(rawCanvas)
        }

        val bounds = findVisibleBounds(raw)
        if (bounds == null) {
            raw.recycle()
            return Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
        }

        val monoRaw = convertToFrostedSilhouette(raw, bounds)
        raw.recycle()

        val out = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
        val outCanvas = Canvas(out)
        val targetExtent = sizePx * 0.62f
        val srcW = bounds.width().coerceAtLeast(1)
        val srcH = bounds.height().coerceAtLeast(1)
        val scale = min(targetExtent / srcW, targetExtent / srcH)
        val dstW = (srcW * scale).roundToInt().coerceAtLeast(1)
        val dstH = (srcH * scale).roundToInt().coerceAtLeast(1)
        val dstLeft = (sizePx - dstW) / 2
        val dstTop = (sizePx - dstH) / 2
        val dstRect = Rect(dstLeft, dstTop, dstLeft + dstW, dstTop + dstH)

        val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG).apply {
            colorFilter = PorterDuffColorFilter(Color.argb(242, 255, 255, 255), PorterDuff.Mode.SRC_IN)
        }
        outCanvas.drawBitmap(monoRaw, bounds, dstRect, paint)
        monoRaw.recycle()
        return out
    }

    private fun convertToFrostedSilhouette(source: Bitmap, bounds: Rect): Bitmap {
        val w = source.width
        val h = source.height
        val pixels = IntArray(w * h)
        source.getPixels(pixels, 0, w, 0, 0, w, h)

        val opaqueTile = hasOpaqueCorners(source, bounds)
        if (opaqueTile) {
            val bgLum = cornerLuminance(source, bounds)
            for (y in bounds.top until bounds.bottom) {
                val row = y * w
                for (x in bounds.left until bounds.right) {
                    val c = pixels[row + x]
                    val a = Color.alpha(c)
                    if (a < 16) {
                        pixels[row + x] = 0
                    } else {
                        val lum = (0.299f * Color.red(c) + 0.587f * Color.green(c) + 0.114f * Color.blue(c)) / 255f
                        val diff = kotlin.math.abs(lum - bgLum)
                        val glyphAlpha = ((diff * 2.2f).coerceIn(0.18f, 1f) * a).roundToInt().coerceIn(0, 255)
                        pixels[row + x] = Color.argb(glyphAlpha, 255, 255, 255)
                    }
                }
            }
        } else {
            for (i in pixels.indices) {
                val a = Color.alpha(pixels[i])
                pixels[i] = if (a < 12) 0 else Color.argb(a, 255, 255, 255)
            }
        }

        return Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888).apply {
            setPixels(pixels, 0, w, 0, 0, w, h)
        }
    }

    private fun findVisibleBounds(bitmap: Bitmap): Rect? {
        val w = bitmap.width
        val h = bitmap.height
        val pixels = IntArray(w * h)
        bitmap.getPixels(pixels, 0, w, 0, 0, w, h)
        var left = w
        var top = h
        var right = -1
        var bottom = -1
        for (y in 0 until h) {
            val row = y * w
            for (x in 0 until w) {
                if (Color.alpha(pixels[row + x]) > 20) {
                    if (x < left) left = x
                    if (x > right) right = x
                    if (y < top) top = y
                    if (y > bottom) bottom = y
                }
            }
        }
        return if (right < left || bottom < top) null else Rect(left, top, right + 1, bottom + 1)
    }

    private fun hasOpaqueCorners(bitmap: Bitmap, bounds: Rect): Boolean {
        val insetX = max(1, bounds.width() / 16)
        val insetY = max(1, bounds.height() / 16)
        val samples = listOf(
            bounds.left + insetX to bounds.top + insetY,
            bounds.right - 1 - insetX to bounds.top + insetY,
            bounds.left + insetX to bounds.bottom - 1 - insetY,
            bounds.right - 1 - insetX to bounds.bottom - 1 - insetY,
        )
        return samples.count { (x, y) ->
            Color.alpha(
                bitmap.getPixel(
                    x.coerceIn(0, bitmap.width - 1),
                    y.coerceIn(0, bitmap.height - 1),
                ),
            ) > 200
        } >= 3
    }

    private fun cornerLuminance(bitmap: Bitmap, bounds: Rect): Float {
        val insetX = max(1, bounds.width() / 16)
        val insetY = max(1, bounds.height() / 16)
        val samples = listOf(
            bounds.left + insetX to bounds.top + insetY,
            bounds.right - 1 - insetX to bounds.top + insetY,
            bounds.left + insetX to bounds.bottom - 1 - insetY,
            bounds.right - 1 - insetX to bounds.bottom - 1 - insetY,
        )
        var sum = 0f
        samples.forEach { (x, y) ->
            val c = bitmap.getPixel(
                x.coerceIn(0, bitmap.width - 1),
                y.coerceIn(0, bitmap.height - 1),
            )
            sum += (0.299f * Color.red(c) + 0.587f * Color.green(c) + 0.114f * Color.blue(c)) / 255f
        }
        return sum / samples.size
    }

    fun launch(entry: AppEntry, sourceBounds: Rect? = null, hostView: View? = null) {
        val component = ComponentName(entry.packageName, entry.activityName)
        val options = try {
            if (hostView != null && sourceBounds != null &&
                sourceBounds.width() > 0 && sourceBounds.height() > 0
            ) {
                ActivityOptions.makeClipRevealAnimation(
                    hostView,
                    sourceBounds.left,
                    sourceBounds.top,
                    sourceBounds.width(),
                    sourceBounds.height(),
                ).toBundle()
            } else {
                ActivityOptions.makeCustomAnimation(
                    context,
                    R.anim.app_open_enter,
                    R.anim.home_open_exit,
                ).toBundle()
            }
        } catch (_: Throwable) {
            null
        }

        val started = try {
            launcherApps?.startMainActivity(
                component,
                Process.myUserHandle(),
                sourceBounds,
                options,
            )
            true
        } catch (_: Throwable) {
            false
        }
        if (started) return

        val intent = context.packageManager.getLaunchIntentForPackage(entry.packageName)
            ?: Intent(Intent.ACTION_MAIN).apply {
                addCategory(Intent.CATEGORY_LAUNCHER)
                setComponent(component)
            }
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED)
        if (sourceBounds != null) intent.sourceBounds = sourceBounds
        try {
            context.startActivity(intent, options)
        } catch (_: Throwable) {
        }
    }

    fun openAppInfo(entry: AppEntry) {
        val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
            data = Uri.fromParts("package", entry.packageName, null)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        try {
            context.startActivity(intent)
        } catch (_: Throwable) {
        }
    }

    fun uninstall(entry: AppEntry) {
        val pkgUri = Uri.fromParts("package", entry.packageName, null)
        val deleteIntent = Intent(Intent.ACTION_DELETE, pkgUri).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        try {
            context.startActivity(deleteIntent)
            return
        } catch (_: Throwable) {
        }
        @Suppress("DEPRECATION")
        val fallback = Intent(Intent.ACTION_UNINSTALL_PACKAGE, pkgUri).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        try {
            context.startActivity(fallback)
        } catch (_: Throwable) {
            openAppInfo(entry)
        }
    }

    fun observeChanges(onChange: () -> Unit) {
        val service = launcherApps ?: return
        if (registered != null) return
        val callback = object : LauncherApps.Callback() {
            override fun onPackageRemoved(packageName: String, user: UserHandle) = onChange()
            override fun onPackageAdded(packageName: String, user: UserHandle) = onChange()
            override fun onPackageChanged(packageName: String, user: UserHandle) = onChange()
            override fun onPackagesAvailable(
                packageNames: Array<out String>,
                user: UserHandle,
                replacing: Boolean,
            ) = onChange()

            override fun onPackagesUnavailable(
                packageNames: Array<out String>,
                user: UserHandle,
                replacing: Boolean,
            ) = onChange()
        }
        registered = callback
        try {
            service.registerCallback(callback)
        } catch (_: Throwable) {
            registered = null
        }
    }
}

private const val MAX_CUSTOM_ICON_DIMENSION = 512

fun saveCustomIconImage(context: Context, source: Uri): String? {
    val directory = File(context.filesDir, "custom_icons")
    if (!directory.exists() && !directory.mkdirs()) return null

    val id = UUID.randomUUID().toString()
    val temporary = File(directory, "$id.tmp")
    val destination = File(directory, "$id.png")

    val decoded: Bitmap? = try {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            val imgSource = ImageDecoder.createSource(context.contentResolver, source)
            ImageDecoder.decodeBitmap(imgSource) { decoder, info, _ ->
                decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
                val longest = max(info.size.width, info.size.height)
                if (longest > MAX_CUSTOM_ICON_DIMENSION) {
                    val scale = MAX_CUSTOM_ICON_DIMENSION.toFloat() / longest
                    decoder.setTargetSize(
                        (info.size.width * scale).roundToInt().coerceAtLeast(1),
                        (info.size.height * scale).roundToInt().coerceAtLeast(1),
                    )
                }
            }
        } else {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            context.contentResolver.openInputStream(source)?.use {
                BitmapFactory.decodeStream(it, null, bounds)
            }
            var sample = 1
            while (max(bounds.outWidth / sample, bounds.outHeight / sample) > MAX_CUSTOM_ICON_DIMENSION) {
                sample *= 2
            }
            context.contentResolver.openInputStream(source)?.use {
                BitmapFactory.decodeStream(it, null, BitmapFactory.Options().apply { inSampleSize = sample })
            }
        }
    } catch (_: Throwable) {
        try {
            context.contentResolver.openInputStream(source)?.use { BitmapFactory.decodeStream(it) }
        } catch (_: Throwable) {
            null
        }
    }

    if (decoded == null) return null

    return try {
        temporary.outputStream().use { out ->
            decoded.compress(Bitmap.CompressFormat.PNG, 100, out)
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

fun deleteStoredCustomIcon(context: Context, path: String?) {
    if (path.isNullOrBlank()) return
    try {
        val directory = File(context.filesDir, "custom_icons").canonicalFile
        val candidate = File(path).canonicalFile
        if (candidate.parentFile == directory && candidate.name.endsWith(".png")) {
            candidate.delete()
        }
    } catch (_: Throwable) {
    }
}
