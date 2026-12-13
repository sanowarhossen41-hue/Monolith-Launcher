package com.monolith.launcher.ui

import android.graphics.RenderEffect as AndroidRenderEffect
import android.graphics.RuntimeShader
import android.os.Build
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.unit.toSize
import com.monolith.launcher.data.GlassThemeStyle
import com.monolith.launcher.data.IconPackStyle
import com.monolith.launcher.data.WallpaperStyle
import kotlin.math.roundToInt

/**
 * Shared backdrop state provided at the root of [com.monolith.launcher.LauncherApp]
 * so every Liquid Glass tile, dock, folder, widget, button, card, and sheet samples
 * the exact screen-aligned blurred wallpaper behind it at 60/120fps.
 */
@Immutable
data class WallpaperBackdropState(
    val screenSize: IntSize = IntSize.Zero,
    val wallpaperStyle: WallpaperStyle = WallpaperStyle.MONOLITH,
    val customImage: ImageBitmap? = null,
    val blurredBackdrop: ImageBitmap? = null,
    val isLightBackdrop: Boolean = false,
    val topStripLuminance: Float = 0f,
)

val LocalWallpaperBackdrop = staticCompositionLocalOf { WallpaperBackdropState() }

val LocalLiquidMonochrome = compositionLocalOf { false }

val LocalCustomIcons = compositionLocalOf<Map<String, String>> { emptyMap() }

val LocalGlassTheme = compositionLocalOf { GlassThemeStyle.CLEAR }

val LocalIconCornerFraction = compositionLocalOf { 0.26f }

val LocalIconPackStyle = compositionLocalOf { IconPackStyle.LIQUID_GLASS }

val LocalHapticsEnabled = compositionLocalOf { true }

val LocalDockGlassEnabled = compositionLocalOf { true }

val LocalDockIconsGlass = compositionLocalOf { true }

val LocalHomeIconsGlass = compositionLocalOf { true }

val LocalWidgetsGlassEnabled = compositionLocalOf { true }

val LocalGlassOverrideApps = compositionLocalOf<Map<String, Boolean>> { emptyMap() }

val LocalCachedIconLoader = compositionLocalOf<IconLoader> { { _, _, _ -> null } }

/**
 * iOS 26 Liquid Glass bezel refraction shader (AGSL, API 33+).
 * Gently refracts the backdrop near the rounded perimeter while keeping
 * interior content crisp and undistorted.
 */
private const val LIQUID_GLASS_AGSL = """
    uniform shader composable;
    uniform float2 resolution;
    uniform float cornerRadius;
    uniform float refractionStrength;

    float sdRoundRect(float2 p, float2 b, float r) {
        float2 q = abs(p) - b + float2(r);
        return length(max(q, 0.0)) + min(max(q.x, q.y), 0.0) - r;
    }

    half4 main(float2 fragCoord) {
        float2 halfSize = resolution * 0.5;
        float2 p = fragCoord - halfSize;
        float r = min(cornerRadius, min(halfSize.x, halfSize.y));
        float dist = sdRoundRect(p, halfSize, r);

        float bezelWidth = max(12.0, min(halfSize.x, halfSize.y) * 0.30);
        float edgeFactor = clamp(1.0 + dist / bezelWidth, 0.0, 1.0);
        float curve = edgeFactor * edgeFactor;

        float2 dir = length(p) > 0.001 ? normalize(p) : float2(0.0, 0.0);
        float2 refractedCoord = clamp(
            fragCoord - dir * (curve * refractionStrength),
            float2(0.0, 0.0),
            max(resolution - float2(1.0, 1.0), float2(1.0, 1.0))
        );

        half4 col = composable.eval(refractedCoord);
        float rimGlow = pow(edgeFactor, 2.6) * 0.11;
        return half4(clamp(col.rgb + half3(rimGlow), 0.0, 1.0), col.a);
    }
"""

@Composable
fun LiquidGlassBox(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 24.dp,
    shape: Shape = RoundedCornerShape(cornerRadius),
    enableRefraction: Boolean = false,
    refractionStrengthPx: Float = 9f,
    elevation: Dp = 0.dp,
    surfaceTint: Color? = null,
    borderAlphaScale: Float = 1f,
    skipBackdropRedraw: Boolean = false,
    contentAlignment: Alignment = Alignment.Center,
    content: @Composable BoxScope.() -> Unit,
) {
    val backdrop = LocalWallpaperBackdrop.current
    val density = LocalDensity.current
    val cornerPx = with(density) { cornerRadius.toPx() }
    val coordsHolder = remember { GlassCoordsHolder() }

    val agslShader = remember(enableRefraction) {
        if (enableRefraction && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            try {
                RuntimeShader(LIQUID_GLASS_AGSL)
            } catch (_: Throwable) {
                null
            }
        } else {
            null
        }
    }

    val glassTheme = LocalGlassTheme.current
    val fillColor = surfaceTint ?: when (glassTheme) {
        GlassThemeStyle.CLEAR -> if (backdrop.isLightBackdrop) {
            Color(0xFF1A1E28).copy(alpha = 0.14f)
        } else {
            Color(0xFF141822).copy(alpha = 0.18f)
        }
        GlassThemeStyle.SMOKED -> Color(0xFF0A0C12).copy(alpha = 0.36f)
        GlassThemeStyle.FROSTED_ICE -> if (backdrop.isLightBackdrop) {
            Color(0xFF28344A).copy(alpha = 0.20f)
        } else {
            Color(0xFFEAF3FF).copy(alpha = 0.16f)
        }
        GlassThemeStyle.AURORA -> Color(0xFF1E3250).copy(alpha = 0.28f)
        GlassThemeStyle.AMOLED_BLACK -> Color(0xFF000000).copy(alpha = 0.84f)
        GlassThemeStyle.CYBER_NEON -> Color(0xFF0A1424).copy(alpha = 0.68f)
        GlassThemeStyle.IOS_27 -> Color(0xFFF3ECE2).copy(alpha = 0.22f)
    }

    val containerModifier = modifier
        .then(
            if (!skipBackdropRedraw) {
                Modifier.onGloballyPositioned { coords ->
                    if (coords.isAttached) {
                        coordsHolder.originInRoot = coords.positionInRoot()
                        coordsHolder.boxSize = coords.size
                    }
                }
            } else {
                Modifier
            },
        )
        .then(
            if (elevation > 0.dp) {
                Modifier.shadow(
                    elevation = elevation,
                    shape = shape,
                    clip = false,
                    ambientColor = Color.Black.copy(alpha = 0.45f),
                    spotColor = Color.Black.copy(alpha = 0.55f),
                )
            } else {
                Modifier
            },
        )
        .clip(shape)

    Box(
        modifier = containerModifier,
        contentAlignment = contentAlignment,
    ) {
        if (!skipBackdropRedraw) {
        val shaderModifier = if (agslShader != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            Modifier.graphicsLayer {
                val boxSize = coordsHolder.boxSize
                if (boxSize.width > 0 && boxSize.height > 0) {
                    try {
                        if (coordsHolder.lastShaderSize != boxSize) {
                            coordsHolder.lastShaderSize = boxSize
                            agslShader.setFloatUniform(
                                "resolution",
                                boxSize.width.toFloat(),
                                boxSize.height.toFloat(),
                            )
                            agslShader.setFloatUniform("cornerRadius", cornerPx)
                            agslShader.setFloatUniform("refractionStrength", refractionStrengthPx)
                        }
                        renderEffect = AndroidRenderEffect
                            .createRuntimeShaderEffect(agslShader, "composable")
                            .asComposeRenderEffect()
                    } catch (_: Throwable) {
                        renderEffect = null
                    }
                }
            }
        } else {
            Modifier
        }
        Canvas(
            modifier = Modifier
                .matchParentSize()
                .then(shaderModifier),
        ) {
            val originInRoot = coordsHolder.originInRoot
            val screen = backdrop.screenSize
            val blurred = backdrop.blurredBackdrop
            if (screen.width > 0 && screen.height > 0) {
                if (blurred != null) {
                    drawImage(
                        image = blurred,
                        dstOffset = IntOffset(
                            (-originInRoot.x).roundToInt(),
                            (-originInRoot.y).roundToInt(),
                        ),
                        dstSize = screen,
                    )
                } else {
                    translate(left = -originInRoot.x, top = -originInRoot.y) {
                        drawWallpaper(screen.toSize(), backdrop.wallpaperStyle, backdrop.customImage)
                    }
                }
            }
        }
        }

        Box(
            modifier = Modifier
                .matchParentSize()
                .background(fillColor)
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color.White.copy(alpha = if (backdrop.isLightBackdrop) 0.24f else 0.18f),
                            Color.White.copy(alpha = 0.04f),
                            Color.Transparent,
                        ),
                    ),
                ),
        )

        content()

        Canvas(Modifier.matchParentSize()) {
            drawLiquidGlassSpecular(
                cornerPx = cornerPx,
                alphaScale = borderAlphaScale,
            )
        }
    }
}

@Composable
fun LiquidGlassPillButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    emphasized: Boolean = false,
    destructive: Boolean = false,
    fontSize: TextUnit = 12.sp,
    horizontalPadding: Dp = 15.dp,
    verticalPadding: Dp = 8.dp,
    cornerRadius: Dp = 20.dp,
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.94f else 1f,
        animationSpec = spring(dampingRatio = 0.62f, stiffness = 850f),
        label = "pillScale",
    )
    val tint = when {
        emphasized -> Color.White.copy(alpha = if (pressed) 0.44f else 0.32f)
        destructive -> Color(0xFFFF5E6B).copy(alpha = if (pressed) 0.34f else 0.22f)
        else -> Color.White.copy(alpha = if (pressed) 0.26f else 0.14f)
    }
    val textColor = when {
        emphasized -> Color.White
        destructive -> Color(0xFFFFD0D4)
        else -> Color.White.copy(alpha = 0.96f)
    }

    LiquidGlassBox(
        modifier = modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clickable(
                interactionSource = interaction,
                indication = null,
                onClick = onClick,
            ),
        cornerRadius = cornerRadius,
        shape = RoundedCornerShape(cornerRadius),
        enableRefraction = false,
        skipBackdropRedraw = true,
        elevation = 0.dp,
        surfaceTint = tint,
        borderAlphaScale = if (emphasized) 1.75f else 1.25f,
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = text,
            color = textColor,
            fontSize = fontSize,
            fontWeight = if (emphasized) FontWeight.SemiBold else FontWeight.Medium,
            modifier = Modifier.padding(horizontal = horizontalPadding, vertical = verticalPadding),
        )
    }
}

@Composable
fun LiquidGlassChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.94f else 1f,
        animationSpec = spring(dampingRatio = 0.62f, stiffness = 850f),
        label = "chipScale",
    )
    val tint by animateColorAsState(
        targetValue = when {
            selected -> Color.White.copy(alpha = if (pressed) 0.44f else 0.32f)
            pressed -> Color.White.copy(alpha = 0.22f)
            else -> Color.White.copy(alpha = 0.11f)
        },
        label = "chipTint",
    )

    LiquidGlassBox(
        modifier = modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clickable(
                interactionSource = interaction,
                indication = null,
                onClick = onClick,
            ),
        cornerRadius = 18.dp,
        shape = RoundedCornerShape(18.dp),
        enableRefraction = false,
        skipBackdropRedraw = true,
        elevation = 0.dp,
        surfaceTint = tint,
        borderAlphaScale = if (selected) 1.75f else 1.1f,
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            color = if (selected) Color.White else Color.White.copy(alpha = 0.88f),
            fontSize = 12.sp,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
        )
    }
}

@Composable
fun LiquidGlassToggle(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val thumbOffset by animateDpAsState(
        targetValue = if (checked) 23.dp else 3.dp,
        animationSpec = spring(dampingRatio = 0.68f, stiffness = 620f),
        label = "toggleThumb",
    )
    val thumbWidth by animateDpAsState(
        targetValue = if (pressed) 34.dp else 30.dp,
        animationSpec = spring(dampingRatio = 0.65f, stiffness = 750f),
        label = "toggleThumbWidth",
    )
    val trackTint by animateColorAsState(
        targetValue = if (checked) {
            Color(0xFF34C759).copy(alpha = 0.66f)
        } else {
            Color.White.copy(alpha = 0.15f)
        },
        label = "toggleTrack",
    )

    LiquidGlassBox(
        modifier = modifier
            .size(width = 56.dp, height = 32.dp)
            .clickable(
                interactionSource = interaction,
                indication = null,
                onClick = { onCheckedChange(!checked) },
            ),
        cornerRadius = 16.dp,
        shape = CircleShape,
        enableRefraction = false,
        skipBackdropRedraw = true,
        surfaceTint = trackTint,
        borderAlphaScale = if (checked) 1.45f else 1.15f,
        contentAlignment = Alignment.CenterStart,
    ) {
        val effectiveOffset = if (checked && pressed) thumbOffset - 4.dp else thumbOffset
        Box(
            modifier = Modifier
                .offset(x = effectiveOffset)
                .width(thumbWidth)
                .height(26.dp)
                .shadow(
                    elevation = 6.dp,
                    shape = CircleShape,
                    ambientColor = Color.Black.copy(alpha = 0.35f),
                    spotColor = Color.Black.copy(alpha = 0.45f),
                )
                .clip(CircleShape)
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color.White,
                            Color(0xFFE7F0FF).copy(alpha = 0.92f),
                        ),
                    ),
                ),
        )
    }
}

@Composable
fun LiquidGlassGroupCard(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 22.dp,
    surfaceTint: Color = Color.White.copy(alpha = 0.10f),
    content: @Composable ColumnScope.() -> Unit,
) {
    LiquidGlassBox(
        modifier = modifier.fillMaxWidth(),
        cornerRadius = cornerRadius,
        shape = RoundedCornerShape(cornerRadius),
        enableRefraction = false,
        skipBackdropRedraw = true,
        surfaceTint = surfaceTint,
        borderAlphaScale = 1.15f,
        contentAlignment = Alignment.TopStart,
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            content = content,
        )
    }
}

@Composable
fun GlassDivider(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .height(0.6.dp)
            .background(Color.White.copy(alpha = 0.16f)),
    )
}

fun DrawScope.drawLiquidGlassSpecular(
    cornerPx: Float,
    alphaScale: Float = 1f,
) {
    val w = size.width
    val h = size.height
    if (alphaScale <= 0f || w <= 1f || h <= 1f) return

    val stroke = 1.15.dp.toPx()
    val halfStroke = stroke * 0.5f
    val clampedCorner = cornerPx.coerceAtMost(minOf(w, h) * 0.5f)

    drawRoundRect(
        brush = Brush.linearGradient(
            colors = listOf(
                Color.White.copy(alpha = (0.72f * alphaScale).coerceIn(0f, 1f)),
                Color.White.copy(alpha = (0.24f * alphaScale).coerceIn(0f, 1f)),
                Color.White.copy(alpha = (0.36f * alphaScale).coerceIn(0f, 1f)),
            ),
            start = Offset(0f, 0f),
            end = Offset(w, h),
        ),
        topLeft = Offset(halfStroke, halfStroke),
        size = Size(w - stroke, h - stroke),
        cornerRadius = CornerRadius((clampedCorner - halfStroke).coerceAtLeast(0f)),
        style = Stroke(width = stroke),
    )

    val inset = stroke * 1.4f
    if (w > inset * 2f && h > inset * 2f) {
        clipRect(left = 0f, top = 0f, right = w, bottom = h * 0.46f) {
            drawRoundRect(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        Color.White.copy(alpha = (0.32f * alphaScale).coerceIn(0f, 1f)),
                        Color.Transparent,
                    ),
                    startY = 0f,
                    endY = h * 0.44f,
                ),
                topLeft = Offset(inset, inset),
                size = Size(w - inset * 2f, h - inset * 2f),
                cornerRadius = CornerRadius((clampedCorner - inset).coerceAtLeast(0f)),
                style = Stroke(width = stroke),
            )
        }
    }
}

private class GlassCoordsHolder {
    var originInRoot: Offset = Offset.Zero
    var boxSize: IntSize = IntSize.Zero
    var lastShaderSize: IntSize = IntSize.Zero
}
