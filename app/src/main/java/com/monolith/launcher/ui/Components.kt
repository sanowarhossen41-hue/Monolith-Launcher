package com.monolith.launcher.ui

import android.graphics.Rect as AndroidRect
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.monolith.launcher.data.AppEntry
import com.monolith.launcher.data.IconPackStyle
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.roundToInt

typealias IconLoader = (String, Int, Boolean) -> ImageBitmap?

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun AppIconView(
    appKey: String,
    label: String,
    size: Dp,
    iconLoader: IconLoader,
    modifier: Modifier = Modifier,
    interactionSource: MutableInteractionSource = remember { MutableInteractionSource() },
    pressedScale: Float = 0.9f,
    onClick: () -> Unit,
    onClickWithBounds: ((AndroidRect?) -> Unit)? = null,
    onLongClick: (() -> Unit)?,
    isDockItem: Boolean = false,
) {
    val coordsHolder = remember { IconCoordsHolder() }
    val iconPackStyle = LocalIconPackStyle.current
    val glassOverrides = LocalGlassOverrideApps.current
    val useGlass = glassOverrides[appKey] ?: if (isDockItem) LocalDockIconsGlass.current else LocalHomeIconsGlass.current
    val monochrome = LocalLiquidMonochrome.current || iconPackStyle == IconPackStyle.LIQUID_MONOCHROME || iconPackStyle == IconPackStyle.NOTHING_OS
    val customIconPath = LocalCustomIcons.current[appKey]
    val cachedLoader = LocalCachedIconLoader.current
    val px = with(LocalDensity.current) { size.roundToPx() }.coerceIn(48, 256)
    val initialCached = remember(appKey, px, monochrome, customIconPath) {
        cachedLoader(appKey, px, monochrome)
    }
    val icon by produceState<ImageBitmap?>(initialCached, appKey, px, monochrome, customIconPath) {
        if (value == null) {
            value = withContext(Dispatchers.IO) { iconLoader(appKey, px, monochrome) }
        }
    }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) pressedScale else 1f,
        animationSpec = spring(dampingRatio = 0.62f, stiffness = 900f),
        label = "iconScale",
    )
    val cornerRadius = size * LocalIconCornerFraction.current

    LiquidGlassBox(
        modifier = modifier
            .size(size)
            .then(
                if (onClickWithBounds != null) {
                    Modifier.onGloballyPositioned { coords ->
                        coordsHolder.coords = if (coords.isAttached) coords else null
                    }
                } else {
                    Modifier
                },
            )
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .combinedClickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = {
                    if (onClickWithBounds != null) {
                        val c = coordsHolder.coords?.takeIf { it.isAttached }
                        val bounds = c?.boundsInWindow()?.let { b ->
                            AndroidRect(
                                b.left.roundToInt(),
                                b.top.roundToInt(),
                                b.right.roundToInt(),
                                b.bottom.roundToInt(),
                            )
                        }
                        onClickWithBounds(bounds)
                    } else {
                        onClick()
                    }
                },
                onLongClick = onLongClick,
            ),
        cornerRadius = cornerRadius,
        enableRefraction = false,
        skipBackdropRedraw = true,
        surfaceTint = if (!useGlass) {
            Color.Transparent
        } else {
            when (iconPackStyle) {
                IconPackStyle.DARK_BLACK -> Color(0xFF06070A).copy(alpha = 0.88f)
                IconPackStyle.NOTHING_OS -> Color(0xFF040406).copy(alpha = 0.94f)
                IconPackStyle.PIXEL_TONAL -> Color(0xFF3E4E6E).copy(alpha = 0.42f)
                IconPackStyle.CLASSIC_COLOR -> Color.Transparent
                IconPackStyle.LIQUID_MONOCHROME -> Color(0xFF121620).copy(alpha = 0.30f)
                IconPackStyle.IOS_27 -> Color(0xFFF6EFE6).copy(alpha = 0.16f)
                IconPackStyle.LIQUID_GLASS -> if (monochrome) Color(0xFF121620).copy(alpha = 0.30f) else null
            }
        },
        borderAlphaScale = if (!useGlass) {
            0f
        } else {
            when (iconPackStyle) {
                IconPackStyle.CLASSIC_COLOR -> 0.22f
                IconPackStyle.DARK_BLACK -> 0.78f
                IconPackStyle.NOTHING_OS -> 0.92f
                IconPackStyle.IOS_27 -> 1.45f
                else -> 1f
            }
        },
        contentAlignment = Alignment.Center,
    ) {
        val bitmap = icon
        if (bitmap != null) {
            Image(
                bitmap = bitmap,
                contentDescription = label,
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Fit,
            )
            if (useGlass && iconPackStyle == IconPackStyle.IOS_27) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.linearGradient(
                                colors = listOf(
                                    Color.White.copy(alpha = 0.24f),
                                    Color.White.copy(alpha = 0.05f),
                                    Color.Transparent,
                                ),
                                start = Offset(0f, 0f),
                                end = Offset(px * 0.85f, px * 0.85f),
                            ),
                        ),
                )
            }
        } else {
            MonogramGlyph(label = label, size = size)
        }
    }
}

@Composable
private fun MonogramGlyph(label: String, size: Dp) {
    Text(
        text = label.trim().take(1).uppercase().ifEmpty { "?" },
        color = Color.White.copy(alpha = 0.88f),
        fontSize = (size.value * 0.34f).sp,
        fontWeight = FontWeight.Light,
    )
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun FolderView(
    items: List<String>,
    apps: Map<String, AppEntry>,
    iconLoader: IconLoader,
    size: Dp,
    onClick: () -> Unit,
    onLongClick: (() -> Unit)?,
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.9f else 1f,
        animationSpec = spring(dampingRatio = 0.62f, stiffness = 900f),
        label = "folderScale",
    )
    val cornerRadius = size * LocalIconCornerFraction.current
    val cell = size * 0.36f
    val gap = size * 0.055f

    LiquidGlassBox(
        modifier = Modifier
            .size(size)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .combinedClickable(
                interactionSource = interaction,
                indication = null,
                onClick = onClick,
                onLongClick = onLongClick,
            ),
        cornerRadius = cornerRadius,
        enableRefraction = false,
        skipBackdropRedraw = true,
        surfaceTint = if (!LocalHomeIconsGlass.current) {
            Color.Transparent
        } else {
            when (LocalIconPackStyle.current) {
                IconPackStyle.DARK_BLACK -> Color(0xFF06070A).copy(alpha = 0.88f)
                IconPackStyle.NOTHING_OS -> Color(0xFF040406).copy(alpha = 0.94f)
                IconPackStyle.PIXEL_TONAL -> Color(0xFF3E4E6E).copy(alpha = 0.42f)
                IconPackStyle.IOS_27 -> Color(0xFFF6EFE6).copy(alpha = 0.18f)
                IconPackStyle.LIQUID_MONOCHROME -> Color(0xFF121620).copy(alpha = 0.30f)
                else -> if (LocalLiquidMonochrome.current) Color(0xFF121620).copy(alpha = 0.30f) else null
            }
        },
        borderAlphaScale = if (!LocalHomeIconsGlass.current) 0f else 1f,
        contentAlignment = Alignment.Center,
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(gap)) {
            items.chunked(2).take(2).forEach { row ->
                Row(horizontalArrangement = Arrangement.spacedBy(gap)) {
                    row.forEach { key ->
                        MiniIcon(
                            key = key,
                            label = apps[key]?.label.orEmpty(),
                            size = cell,
                            iconLoader = iconLoader,
                        )
                    }
                    if (row.size == 1) Spacer(Modifier.size(cell))
                }
            }
        }
    }
}

@Composable
private fun MiniIcon(key: String, label: String, size: Dp, iconLoader: IconLoader) {
    val iconPackStyle = LocalIconPackStyle.current
    val monochrome = LocalLiquidMonochrome.current || iconPackStyle == IconPackStyle.LIQUID_MONOCHROME || iconPackStyle == IconPackStyle.NOTHING_OS
    val customIconPath = LocalCustomIcons.current[key]
    val cachedLoader = LocalCachedIconLoader.current
    val px = with(LocalDensity.current) { size.roundToPx() }.coerceIn(32, 128)
    val initialCached = remember(key, px, monochrome, customIconPath) {
        cachedLoader(key, px, monochrome)
    }
    val icon by produceState<ImageBitmap?>(initialCached, key, px, monochrome, customIconPath) {
        if (value == null) {
            value = withContext(Dispatchers.IO) { iconLoader(key, px, monochrome) }
        }
    }
    val useGlass = LocalGlassOverrideApps.current[key] ?: LocalHomeIconsGlass.current
    val corner = size * LocalIconCornerFraction.current
    Box(
        modifier = Modifier
            .size(size)
            .clip(RoundedCornerShape(corner))
            .background(Color.White.copy(alpha = 0.08f)),
        contentAlignment = Alignment.Center,
    ) {
        val bitmap = icon
        if (bitmap != null) {
            Image(
                bitmap = bitmap,
                contentDescription = label,
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Fit,
            )
            if (useGlass && iconPackStyle == IconPackStyle.IOS_27) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.linearGradient(
                                colors = listOf(
                                    Color.White.copy(alpha = 0.24f),
                                    Color.White.copy(alpha = 0.05f),
                                    Color.Transparent,
                                ),
                                start = Offset(0f, 0f),
                                end = Offset(px * 0.85f, px * 0.85f),
                            ),
                        ),
                )
            }
        } else {
            Text(
                text = label.trim().take(1).uppercase().ifEmpty { "•" },
                color = Color.White.copy(alpha = 0.78f),
                fontSize = (size.value * 0.42f).sp,
                fontWeight = FontWeight.Light,
            )
        }
    }
}

@Composable
fun DockShortcut(
    appKey: String,
    label: String,
    size: Dp,
    iconLoader: IconLoader,
    onClick: () -> Unit = {},
    onClickWithBounds: ((AndroidRect?) -> Unit)? = null,
    onLongClick: () -> Unit,
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val glow by animateFloatAsState(
        targetValue = if (pressed) 1f else 0f,
        animationSpec = spring(dampingRatio = 0.7f, stiffness = 700f),
        label = "dockGlow",
    )

    Box(contentAlignment = Alignment.Center) {
        Box(
            Modifier
                .size(size * 1.48f)
                .graphicsLayer { alpha = glow * 0.55f }
                .background(
                    Brush.radialGradient(
                        listOf(Color.White.copy(alpha = 0.22f), Color.Transparent),
                    ),
                ),
        )
        AppIconView(
            appKey = appKey,
            label = label,
            size = size,
            iconLoader = iconLoader,
            interactionSource = interaction,
            pressedScale = 0.88f,
            onClick = onClick,
            onClickWithBounds = onClickWithBounds,
            onLongClick = onLongClick,
            isDockItem = true,
        )
    }
}

@Composable
fun GlassSurface(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 34.dp,
    content: @Composable androidx.compose.foundation.layout.BoxScope.() -> Unit,
) {
    val backdrop = LocalWallpaperBackdrop.current
    val sheetTint = if (backdrop.isLightBackdrop) {
        Color(0xFF181C26).copy(alpha = 0.20f)
    } else {
        Color(0xFF101420).copy(alpha = 0.20f)
    }
    LiquidGlassBox(
        modifier = modifier,
        cornerRadius = cornerRadius,
        shape = RoundedCornerShape(cornerRadius),
        enableRefraction = false,
        elevation = 20.dp,
        surfaceTint = sheetTint,
        borderAlphaScale = 1.40f,
        contentAlignment = Alignment.TopStart,
        content = content,
    )
}

@Composable
fun SearchGlyph(color: Color, size: Dp = 16.dp) {
    Canvas(Modifier.size(size)) {
        val min = this.size.minDimension
        val radius = min * 0.32f
        val center = Offset(min * 0.42f, min * 0.42f)
        drawCircle(
            color = color,
            radius = radius,
            center = center,
            style = Stroke(width = min * 0.09f),
        )
        drawLine(
            color = color,
            start = Offset(center.x + radius * 0.72f, center.y + radius * 0.72f),
            end = Offset(min * 0.9f, min * 0.9f),
            strokeWidth = min * 0.09f,
            cap = StrokeCap.Round,
        )
    }
}

@Composable
fun AppLabel(text: String, color: Color = Color.White.copy(alpha = 0.82f)) {
    Text(
        text = text,
        color = color,
        fontSize = 10.sp,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        textAlign = TextAlign.Center,
        modifier = Modifier.padding(top = 6.dp, start = 2.dp, end = 2.dp),
    )
}

private class IconCoordsHolder { var coords: LayoutCoordinates? = null }
