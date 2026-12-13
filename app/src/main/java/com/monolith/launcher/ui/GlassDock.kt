package com.monolith.launcher.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.graphics.Color
import com.monolith.launcher.data.GlassThemeStyle
import com.monolith.launcher.data.WallpaperStyle

@Composable
fun GlassDock(
    screenSize: IntSize,
    wallpaperStyle: WallpaperStyle = WallpaperStyle.MONOLITH,
    customWallpaperImage: ImageBitmap? = null,
    modifier: Modifier = Modifier,
    height: Dp = 84.dp,
    content: @Composable RowScope.() -> Unit,
) {
    val dockGlass = LocalDockGlassEnabled.current
    val isIos27 = LocalGlassTheme.current == GlassThemeStyle.IOS_27 ||
        wallpaperStyle == WallpaperStyle.IOS_27_TITANIUM
    val pillRadius = if (isIos27) 32.dp else 34.dp
    if (dockGlass) {
        LiquidGlassBox(
            modifier = modifier.height(height),
            cornerRadius = pillRadius,
            shape = RoundedCornerShape(pillRadius),
            enableRefraction = true,
            refractionStrengthPx = if (isIos27) 13f else 11f,
            elevation = 20.dp,
            surfaceTint = if (isIos27) Color(0xFFF5EFE6).copy(alpha = 0.24f) else null,
            borderAlphaScale = if (isIos27) 1.45f else 1f,
            contentAlignment = Alignment.Center,
        ) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 12.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically,
                content = content,
            )
        }
    } else {
        Box(
            modifier = modifier.height(height),
            contentAlignment = Alignment.Center,
        ) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 12.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically,
                content = content,
            )
        }
    }
}
