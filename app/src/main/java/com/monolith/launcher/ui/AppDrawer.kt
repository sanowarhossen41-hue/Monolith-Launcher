package com.monolith.launcher.ui

import android.graphics.Rect
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.monolith.launcher.data.AppEntry
import com.monolith.launcher.data.UiState

@Composable
fun AppDrawer(
    state: UiState,
    iconLoader: IconLoader,
    onLaunch: (String, Rect?) -> Unit,
    onLongPress: (String) -> Unit,
    onQueryChange: (String) -> Unit,
    onOpenSettings: () -> Unit,
    onClose: () -> Unit,
) {
    val apps = remember(state.apps, state.query) {
        val query = state.query.trim()
        if (query.isEmpty()) {
            state.installed
        } else {
            state.installed.filter { it.label.contains(query, ignoreCase = true) }
        }
    }

    val gridState = rememberLazyGridState()
    var overscrollDown by remember { mutableFloatStateOf(0f) }

    val closeOnOverscroll = remember(gridState, onClose) {
        object : NestedScrollConnection {
            override fun onPostScroll(
                consumed: Offset,
                available: Offset,
                source: NestedScrollSource,
            ): Offset {
                val atTop = gridState.firstVisibleItemIndex == 0 &&
                    gridState.firstVisibleItemScrollOffset == 0
                if (source == NestedScrollSource.UserInput && atTop && available.y > 0f) {
                    overscrollDown += available.y
                    if (overscrollDown > 140f) {
                        overscrollDown = 0f
                        onClose()
                    }
                    return Offset(0f, available.y)
                } else if (available.y < 0f) {
                    overscrollDown = 0f
                }
                return Offset.Zero
            }

            override suspend fun onPostFling(consumed: Velocity, available: Velocity): Velocity {
                overscrollDown = 0f
                return Velocity.Zero
            }
        }
    }

    LiquidGlassBox(
        modifier = Modifier.fillMaxSize(),
        cornerRadius = 0.dp,
        shape = RoundedCornerShape(0.dp),
        enableRefraction = false,
        skipBackdropRedraw = true,
        surfaceTint = Color(0xFF0E121C).copy(alpha = 0.72f),
        borderAlphaScale = 0f,
        contentAlignment = Alignment.TopStart,
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .systemBarsPadding()
                .padding(horizontal = 18.dp),
        ) {
            var headerDrag by remember { mutableFloatStateOf(0f) }
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .pointerInput(onClose) {
                        detectVerticalDragGestures(
                            onDragStart = { headerDrag = 0f },
                            onVerticalDrag = { change, dragAmount ->
                                if (dragAmount > 0f) {
                                    change.consume()
                                    headerDrag += dragAmount
                                }
                            },
                            onDragEnd = {
                                if (headerDrag > 90f) onClose()
                                headerDrag = 0f
                            },
                            onDragCancel = { headerDrag = 0f },
                        )
                    },
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Spacer(Modifier.height(8.dp))
                Box(
                    modifier = Modifier
                        .width(38.dp)
                        .height(4.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.34f)),
                )
                Spacer(Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    SearchField(
                        query = state.query,
                        onQueryChange = onQueryChange,
                        modifier = Modifier.weight(1f),
                    )
                    Spacer(Modifier.width(10.dp))
                    LiquidGlassBox(
                        modifier = Modifier
                            .size(46.dp)
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                                onClick = onOpenSettings,
                            ),
                        cornerRadius = 23.dp,
                        shape = CircleShape,
                        enableRefraction = false,
                        skipBackdropRedraw = true,
                        surfaceTint = Color.White.copy(alpha = 0.16f),
                        borderAlphaScale = 1.40f,
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = "⚙",
                            color = Color.White.copy(alpha = 0.88f),
                            fontSize = 17.sp,
                        )
                    }
                }
            }
            Spacer(Modifier.height(12.dp))
            LiquidGlassGroupCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                cornerRadius = 28.dp,
                surfaceTint = Color.White.copy(alpha = 0.06f),
            ) {
                if (apps.isEmpty()) {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = if (state.query.isBlank()) "No apps installed" else "No matches",
                            color = Color.White.copy(alpha = 0.56f),
                            fontSize = 13.sp,
                        )
                    }
                } else {
                    AppGrid(
                        apps = apps,
                        iconLoader = iconLoader,
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 8.dp)
                            .nestedScroll(closeOnOverscroll),
                        iconSize = (54.dp * state.settings.iconScale).coerceIn(46.dp, 72.dp),
                        gridState = gridState,
                        onLaunch = onLaunch,
                        onLongPress = onLongPress,
                    )
                }
            }
            Spacer(Modifier.height(8.dp))
        }
    }
}

@Composable
fun AppGrid(
    apps: List<AppEntry>,
    iconLoader: IconLoader,
    modifier: Modifier = Modifier,
    columns: Int = 4,
    iconSize: Dp = 54.dp,
    gridState: androidx.compose.foundation.lazy.grid.LazyGridState = rememberLazyGridState(),
    onLaunch: (String, Rect?) -> Unit,
    onLongPress: ((String) -> Unit)?,
) {
    LazyVerticalGrid(
        columns = GridCells.Fixed(columns),
        state = gridState,
        modifier = modifier,
        contentPadding = PaddingValues(top = 8.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        items(items = apps, key = { it.key }, contentType = { "app" }) { app ->
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                AppIconView(
                    appKey = app.key,
                    label = app.label,
                    size = iconSize,
                    iconLoader = iconLoader,
                    onClick = { onLaunch(app.key, null) },
                    onClickWithBounds = { bounds -> onLaunch(app.key, bounds) },
                    onLongClick = if (onLongPress != null) {
                        { onLongPress(app.key) }
                    } else {
                        null
                    },
                )
                AppLabel(text = app.label)
            }
        }
    }
}

@Composable
fun SearchField(
    query: String,
    onQueryChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    placeholder: String = "Search apps",
) {
    val pillRadius = 23.dp
    LiquidGlassBox(
        modifier = modifier
            .fillMaxWidth()
            .height(46.dp),
        cornerRadius = pillRadius,
        shape = RoundedCornerShape(pillRadius),
        enableRefraction = false,
        skipBackdropRedraw = true,
        contentAlignment = Alignment.CenterStart,
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            SearchGlyph(color = Color.White.copy(alpha = 0.65f), size = 15.dp)
            Spacer(Modifier.width(10.dp))
            BasicTextField(
                value = query,
                onValueChange = onQueryChange,
                singleLine = true,
                textStyle = TextStyle(color = Color.White, fontSize = 14.sp),
                cursorBrush = SolidColor(Color.White),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                modifier = Modifier.weight(1f),
                decorationBox = { innerTextField ->
                    Box {
                        if (query.isEmpty()) {
                            Text(
                                text = placeholder,
                                color = Color.White.copy(alpha = 0.48f),
                                fontSize = 14.sp,
                            )
                        }
                        innerTextField()
                    }
                },
            )
            if (query.isNotEmpty()) {
                Spacer(Modifier.width(8.dp))
                LiquidGlassPillButton(
                    text = "Clear",
                    onClick = { onQueryChange("") },
                    fontSize = 11.sp,
                    horizontalPadding = 10.dp,
                    verticalPadding = 4.dp,
                    cornerRadius = 14.dp,
                )
            }
        }
    }
}
