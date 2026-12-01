package com.monolith.launcher.ui

import android.graphics.RenderEffect as AndroidRenderEffect
import android.graphics.RuntimeShader
import android.os.Build
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.toSize
import com.monolith.launcher.data.WallpaperStyle
import kotlin.math.roundToInt

/**
 * Shared backdrop state provided at the root of [com.monolith.launcher.LauncherApp]
 * so every Liquid Glass tile, dock, folder, widget, and sheet samples the exact
 * screen-aligned blurred wallpaper behind it at 60/120fps.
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

/**
 * Subtle iOS 26 Liquid Glass bezel refraction shader (AGSL, API 33+).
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

        float bezelWidth = max(10.0, min(halfSize.x, halfSize.y) * 0.28);
        float edgeFactor = clamp(1.0 + dist / bezelWidth, 0.0, 1.0);
        float curve = edgeFactor * edgeFactor;

        float2 dir = length(p) > 0.001 ? normalize(p) : float2(0.0, 0.0);
        float2 refractedCoord = clamp(
            fragCoord - dir * (curve * refractionStrength),
            float2(0.0, 0.0),
            max(resolution - float2(1.0, 1.0), float2(1.0, 1.0))
        );

        half4 col = composable.eval(refractedCoord);
        float rimGlow = pow(edgeFactor, 3.0) * 0.07;
        return half4(clamp(col.rgb + half3(rimGlow), 0.0, 1.0), col.a);
    }
"""

@Composable
fun LiquidGlassBox(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 24.dp,
    shape: Shape = RoundedCornerShape(cornerRadius),
    enableRefraction: Boolean = false,
    refractionStrengthPx: Float = 8f,
    elevation: Dp = 0.dp,
    surfaceTint: Color? = null,
    borderAlphaScale: Float = 1f,
    contentAlignment: Alignment = Alignment.Center,
    content: @Composable BoxScope.() -> Unit,
) {
    val backdrop = LocalWallpaperBackdrop.current
    val density = LocalDensity.current
    val cornerPx = with(density) { cornerRadius.toPx() }
    var originInRoot by remember { mutableStateOf(Offset.Zero) }
    var boxSize by remember { mutableStateOf(IntSize.Zero) }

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

    val fillColor = surfaceTint ?: if (backdrop.isLightBackdrop) {
        Color.White.copy(alpha = 0.14f)
    } else {
        Color(0xFF14161A).copy(alpha = 0.18f)
    }

    val containerModifier = modifier
        .onGloballyPositioned { coords ->
            if (coords.isAttached) {
                originInRoot = coords.positionInRoot()
                boxSize = coords.size
            }
        }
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
        Canvas(
            modifier = Modifier
                .matchParentSize()
                .graphicsLayer {
                    if (agslShader != null &&
                        Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                        boxSize.width > 0 &&
                        boxSize.height > 0
                    ) {
                        try {
                            agslShader.setFloatUniform(
                                "resolution",
                                boxSize.width.toFloat(),
                                boxSize.height.toFloat(),
                            )
                            agslShader.setFloatUniform("cornerRadius", cornerPx)
                            agslShader.setFloatUniform("refractionStrength", refractionStrengthPx)
                            renderEffect = AndroidRenderEffect
                                .createRuntimeShaderEffect(agslShader, "composable")
                                .asComposeRenderEffect()
                        } catch (_: Throwable) {
                            renderEffect = null
                        }
                    }
                },
        ) {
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

        Box(
            modifier = Modifier
                .matchParentSize()
                .background(fillColor)
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color.White.copy(alpha = if (backdrop.isLightBackdrop) 0.14f else 0.08f),
                            Color.White.copy(alpha = 0.015f),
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

fun DrawScope.drawLiquidGlassSpecular(
    cornerPx: Float,
    alphaScale: Float = 1f,
) {
    val w = size.width
    val h = size.height
    if (w <= 1f || h <= 1f) return

    val stroke = 1.dp.toPx()
    val halfStroke = stroke * 0.5f
    val clampedCorner = cornerPx.coerceAtMost(minOf(w, h) * 0.5f)

    drawRoundRect(
        brush = Brush.linearGradient(
            colors = listOf(
                Color.White.copy(alpha = (0.50f * alphaScale).coerceIn(0f, 1f)),
                Color.White.copy(alpha = (0.18f * alphaScale).coerceIn(0f, 1f)),
                Color.White.copy(alpha = (0.10f * alphaScale).coerceIn(0f, 1f)),
            ),
            start = Offset(0f, 0f),
            end = Offset(w, h),
        ),
        topLeft = Offset(halfStroke, halfStroke),
        size = Size(w - stroke, h - stroke),
        cornerRadius = CornerRadius((clampedCorner - halfStroke).coerceAtLeast(0f)),
        style = Stroke(width = stroke),
    )

    val inset = stroke * 1.5f
    if (w > inset * 2f && h > inset * 2f) {
        clipRect(left = 0f, top = 0f, right = w, bottom = h * 0.48f) {
            drawRoundRect(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        Color.White.copy(alpha = (0.20f * alphaScale).coerceIn(0f, 1f)),
                        Color.Transparent,
                    ),
                    startY = 0f,
                    endY = h * 0.45f,
                ),
                topLeft = Offset(inset, inset),
                size = Size(w - inset * 2f, h - inset * 2f),
                cornerRadius = CornerRadius((clampedCorner - inset).coerceAtLeast(0f)),
                style = Stroke(width = stroke),
            )
        }
    }
}
