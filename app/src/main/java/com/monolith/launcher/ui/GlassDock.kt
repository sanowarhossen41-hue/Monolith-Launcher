package com.monolith.launcher.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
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
    val pillRadius = 34.dp
    LiquidGlassBox(
        modifier = modifier.height(height),
        cornerRadius = pillRadius,
        shape = RoundedCornerShape(pillRadius),
        enableRefraction = true,
        refractionStrengthPx = 11f,
        elevation = 20.dp,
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
