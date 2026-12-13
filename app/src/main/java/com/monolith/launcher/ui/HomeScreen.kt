package com.monolith.launcher.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.ui.graphics.Brush
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import android.graphics.Rect as AndroidRect
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.monolith.launcher.data.HomeItem
import com.monolith.launcher.data.UiState
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

private data class DragState(
    val item: HomeItem,
    val fromPage: Int,
    val fromSlot: Int,
)

@Composable
fun HomeScreen(
    state: UiState,
    iconLoader: IconLoader,
    onOpenApp: (String, AndroidRect?) -> Unit,
    onLongPressApp: (key: String, page: Int?, slot: Int?) -> Unit,
    onOpenFolder: (String) -> Unit,
    onLongPressFolder: (id: String, page: Int, slot: Int) -> Unit,
    onMoveItem: (fromPage: Int, fromSlot: Int, toPage: Int, toSlot: Int) -> Unit,
    onLongPressDock: (Int, String) -> Unit,
    onEmptyDockSlot: (Int) -> Unit,
    onDrawerDragDelta: (Float) -> Unit,
    onDrawerDragEnd: (Float) -> Unit,
    onSwipeDownSearch: () -> Unit,
    onEnterEditMode: () -> Unit,
    onExitEditMode: () -> Unit,
    onSetDefaultPage: (Int) -> Unit,
    onAddPage: () -> Int,
    onRemovePage: (Int) -> Unit,
    onOpenWallpaper: () -> Unit,
    onOpenFolderCreator: (Int) -> Unit,
    onOpenGridSettings: () -> Unit,
    onOpenSettings: () -> Unit,
    onHomeToken: Int,
    customWallpaperImage: ImageBitmap? = null,
    onDoubleTapEmptySpace: () -> Unit = {},
    onOpenControlCenter: () -> Unit = {},
    onOpenHomeThemes: () -> Unit = {},
    onAddTodo: (String) -> Unit = {},
    onToggleTodo: (String) -> Unit = {},
    onRemoveTodo: (String) -> Unit = {},
    onStopFocusTimer: () -> Unit = {},
) {
    val settings = state.settings
    val pageCount = state.pages.size.coerceAtLeast(1)
    val pagerState = rememberPagerState(
        initialPage = state.defaultHomePage.coerceIn(0, pageCount - 1),
        pageCount = { pageCount },
    )
    val scope = rememberCoroutineScope()
    val haptic = LocalHapticFeedback.current
    val context = LocalContext.current
    val density = LocalDensity.current

    var lastHapticPage by remember { mutableIntStateOf(pagerState.currentPage) }
    LaunchedEffect(pagerState.currentPage) {
        if (pagerState.currentPage != lastHapticPage) {
            lastHapticPage = pagerState.currentPage
            TapticEngine.tick(context, settings.hapticsEnabled)
        }
    }

    LaunchedEffect(onHomeToken) {
        if (onHomeToken > 0 && pageCount > 0) {
            pagerState.animateScrollToPage(state.defaultHomePage.coerceIn(0, pageCount - 1))
        }
    }

    var dragState by remember { mutableStateOf<DragState?>(null) }
    var dragPointerInRoot by remember { mutableStateOf(Offset.Zero) }
    var dragAnchorInItem by remember { mutableStateOf(Offset.Zero) }
    val slotCoords = remember { mutableMapOf<Pair<Int, Int>, LayoutCoordinates>() }
    LaunchedEffect(settings.gridColumns, settings.gridRows, pageCount, state.editMode) {
        slotCoords.clear()
    }
    var lastEdgeFlipMs by remember { mutableLongStateOf(0L) }
    var edgeFlipInProgress by remember { mutableStateOf(false) }
    var hoveredSlot by remember { mutableStateOf<Pair<Int, Int>?>(null) }

    val pageScale by animateFloatAsState(
        targetValue = if (state.editMode) 0.84f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessMediumLow,
        ),
        label = "editScale",
    )

    var rippleCenter by remember { mutableStateOf(Offset.Zero) }
    val rippleProgress = remember { Animatable(1f) }

    BoxWithConstraints(
        Modifier
            .fillMaxSize()
            .then(
                if (settings.touchRippleEnabled) {
                    Modifier.pointerInput(Unit) {
                        awaitEachGesture {
                            val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                            rippleCenter = down.position
                            scope.launch {
                                rippleProgress.snapTo(0f)
                                rippleProgress.animateTo(1f, tween(340))
                            }
                        }
                    }
                } else {
                    Modifier
                },
            ),
    ) {
        val screenWidthPx = constraints.maxWidth.toFloat()
        val screenSize = IntSize(constraints.maxWidth, constraints.maxHeight)
        val baseIcon = (maxWidth * (if (settings.gridColumns == 4) 0.175f else 0.155f))
            .coerceIn(46.dp, 64.dp)
        val maxCellIcon = ((maxWidth - 28.dp) / settings.gridColumns) - 4.dp
        val iconSize = (baseIcon * settings.iconScale).coerceAtMost(maxCellIcon)
        val topInset = when {
            state.editMode -> maxHeight * 0.08f
            settings.showClockWidget -> 18.dp
            else -> maxHeight * 0.08f
        }

        Column(Modifier.fillMaxSize()) {
            if (!state.editMode && settings.showDynamicPill && state.sheet == null) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(top = 8.dp, bottom = 2.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    DynamicStatusPill(
                        onOpenControlCenter = onOpenControlCenter,
                        focusModeEnabled = settings.focusModeEnabled,
                        focusTimerEndMs = state.focusTimerEndMs,
                        onTimerExpired = onStopFocusTimer,
                    )
                }
            }
            if (!state.editMode && settings.showClockWidget) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .then(if (settings.showDynamicPill) Modifier else Modifier.statusBarsPadding())
                        .padding(
                            start = 18.dp,
                            end = 18.dp,
                            top = if (settings.showDynamicPill) 8.dp else 16.dp,
                            bottom = 4.dp,
                        ),
                ) {
                    if (settings.widgetStackEnabled) {
                        LiquidGlassWidgetStack(
                            todos = state.todos,
                            clockStyle = settings.clockStyle,
                            onAddTodo = onAddTodo,
                            onToggleTodo = onToggleTodo,
                            onRemoveTodo = onRemoveTodo,
                        )
                    } else {
                        LiquidGlassClockWidget(clockStyle = settings.clockStyle)
                    }
                }
            }
            if (state.editMode) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(horizontal = 20.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "Customize Home",
                        color = Color.White,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Medium,
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        LiquidGlassPillButton(
                            text = "+ Page",
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                val newIdx = onAddPage()
                                scope.launch { pagerState.animateScrollToPage(newIdx) }
                            },
                            fontSize = 12.sp,
                            horizontalPadding = 14.dp,
                            verticalPadding = 7.dp,
                            cornerRadius = 18.dp,
                        )
                        LiquidGlassPillButton(
                            text = "Done",
                            onClick = onExitEditMode,
                            emphasized = true,
                            fontSize = 12.sp,
                            horizontalPadding = 16.dp,
                            verticalPadding = 7.dp,
                            cornerRadius = 18.dp,
                        )
                    }
                }
            }

            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
            ) {
                HorizontalPager(
                    state = pagerState,
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(horizontal = if (state.editMode) 26.dp else 0.dp),
                    pageSpacing = if (state.editMode) 14.dp else 0.dp,
                    key = { it },
                    beyondViewportPageCount = pageCount.coerceAtMost(5),
                    userScrollEnabled = dragState == null,
                ) { page ->
                    val pageData = state.pages.getOrNull(page)
                    val slots = pageData?.slots.orEmpty()
                    val isDefault = page == state.defaultHomePage
                    val canDelete = pageCount > 1 && (pageData?.nonEmptyCount ?: 0) == 0
                    val pageCoordsHolder = remember(page) { PageCoordsHolder() }

                    var verticalDragTotal by remember { mutableFloatStateOf(0f) }
                    var lastDragX by remember { mutableFloatStateOf(0f) }

                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .graphicsLayer {
                                scaleX = pageScale
                                scaleY = pageScale
                            }
                            .then(
                                if (state.editMode) {
                                    Modifier
                                        .clip(RoundedCornerShape(28.dp))
                                        .background(Color.White.copy(alpha = 0.04f))
                                        .border(
                                            width = if (isDefault) 1.5.dp else 1.dp,
                                            color = if (isDefault) {
                                                Color.White.copy(alpha = 0.55f)
                                            } else {
                                                Color.White.copy(alpha = 0.16f)
                                            },
                                            shape = RoundedCornerShape(28.dp),
                                        )
                                } else {
                                    Modifier
                                },
                            )
                            .onGloballyPositioned { pageCoordsHolder.coords = it }
                            .pointerInput(state.editMode, page, slots, settings.doubleTapToLock) {
                                detectTapGestures(
                                    onDoubleTap = { localPosition ->
                                        if (!state.editMode && settings.doubleTapToLock) {
                                            val rootPosition = pageCoordsHolder.coords
                                                ?.localToRoot(localPosition) ?: localPosition
                                            val overOccupiedSlot = slots.indices.any { slot ->
                                                slots[slot] != null &&
                                                    slotCoords[page to slot]?.takeIf { it.isAttached }?.boundsInRoot()?.contains(rootPosition) == true
                                            }
                                            if (!overOccupiedSlot) {
                                                onDoubleTapEmptySpace()
                                            }
                                        }
                                    },
                                    onLongPress = { localPosition ->
                                        val rootPosition = pageCoordsHolder.coords
                                            ?.localToRoot(localPosition) ?: localPosition
                                        val overOccupiedSlot = slots.indices.any { slot ->
                                            slots[slot] != null &&
                                                slotCoords[page to slot]?.takeIf { it.isAttached }?.boundsInRoot()?.contains(rootPosition) == true
                                        }
                                        if (!state.editMode && !overOccupiedSlot) {
                                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                            onEnterEditMode()
                                        }
                                    },
                                )
                            }
                            .pointerInput(
                                state.editMode,
                                settings.drawerEnabled,
                                settings.swipeDownSearch,
                            ) {
                                if (state.editMode) return@pointerInput
                                detectVerticalDragGestures(
                                    onDragStart = { offset -> verticalDragTotal = 0f; lastDragX = offset.x },
                                    onVerticalDrag = { change, dragAmount ->
                                        if (dragState != null) return@detectVerticalDragGestures
                                        change.consume()
                                        verticalDragTotal += dragAmount
                                        if (settings.drawerEnabled && verticalDragTotal < 0f) {
                                            onDrawerDragDelta(dragAmount)
                                        }
                                    },
                                    onDragEnd = {
                                        if (dragState != null) {
                                            verticalDragTotal = 0f
                                            return@detectVerticalDragGestures
                                        }
                                        if (settings.drawerEnabled && verticalDragTotal < 0f) {
                                            onDrawerDragEnd(verticalDragTotal)
                                        } else if (verticalDragTotal > 110f) {
                                            if (lastDragX > screenWidthPx * 0.58f) {
                                                onOpenControlCenter()
                                            } else if (settings.swipeDownSearch) {
                                                onSwipeDownSearch()
                                            }
                                        }
                                        verticalDragTotal = 0f
                                    },
                                    onDragCancel = {
                                        if (dragState == null && settings.drawerEnabled) onDrawerDragEnd(0f)
                                        verticalDragTotal = 0f
                                    },
                                )
                            },
                    ) {
                        if (state.editMode) {
                            Row(
                                modifier = Modifier
                                    .align(Alignment.TopCenter)
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                LiquidGlassPillButton(
                                    text = if (isDefault) "★ Home" else "Set Home",
                                    onClick = {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        onSetDefaultPage(page)
                                    },
                                    emphasized = isDefault,
                                    fontSize = 11.sp,
                                    horizontalPadding = 11.dp,
                                    verticalPadding = 5.dp,
                                    cornerRadius = 14.dp,
                                )
                                if (canDelete) {
                                    Box(
                                        modifier = Modifier
                                            .size(28.dp)
                                            .clip(CircleShape)
                                            .background(Color(0xFFE6B3B3).copy(alpha = 0.22f))
                                            .clickable {
                                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                onRemovePage(page)
                                            },
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Text("✕", color = Color(0xFFE6B3B3), fontSize = 12.sp)
                                    }
                                }
                            }
                        }

                        val cols = settings.gridColumns
                        val rows = settings.gridRows
                        val rowSpacing = if (settings.showHomeLabels) iconSize * 0.24f else iconSize * 0.42f

                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .then(
                                    if (!state.editMode && !settings.showClockWidget) {
                                        Modifier.statusBarsPadding()
                                    } else {
                                        Modifier
                                    },
                                )
                                .padding(
                                    top = if (state.editMode) 52.dp else topInset,
                                    start = 14.dp,
                                    end = 14.dp,
                                ),
                            verticalArrangement = Arrangement.spacedBy(rowSpacing),
                        ) {
                            for (r in 0 until rows) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.Top,
                                ) {
                                    for (c in 0 until cols) {
                                        val slotIndex = r * cols + c
                                        val rawItem = slots.getOrNull(slotIndex)
                                        val item = if (settings.focusModeEnabled && rawItem is HomeItem.App && isDistractingApp(rawItem.key, state.apps[rawItem.key]?.label.orEmpty())) {
                                            null
                                        } else {
                                            rawItem
                                        }
                                        val isBeingDragged = dragState?.fromPage == page &&
                                            dragState?.fromSlot == slotIndex
                                        val isHovered = hoveredSlot == (page to slotIndex) &&
                                            !isBeingDragged

                                        Box(
                                            modifier = Modifier
                                                .weight(1f)
                                                .onGloballyPositioned { coords ->
                                                    if (coords.isAttached) {
                                                        slotCoords[page to slotIndex] = coords
                                                    }
                                                },
                                            contentAlignment = Alignment.TopCenter,
                                        ) {
                                            val cellModifier = Modifier
                                                .then(
                                                    if (isHovered) {
                                                        Modifier
                                                            .clip(RoundedCornerShape(18.dp))
                                                            .background(Color.White.copy(alpha = 0.14f))
                                                            .border(
                                                                1.5.dp,
                                                                Color.White.copy(alpha = 0.55f),
                                                                RoundedCornerShape(18.dp),
                                                            )
                                                    } else if (state.editMode && item == null) {
                                                        Modifier
                                                            .size(iconSize)
                                                            .clip(RoundedCornerShape(iconSize * 0.27f))
                                                            .border(
                                                                1.dp,
                                                                Color.White.copy(alpha = 0.08f),
                                                                RoundedCornerShape(iconSize * 0.27f),
                                                            )
                                                    } else {
                                                        Modifier
                                                    },
                                                )

                                            if (item != null) {
                                                var dragMoved by remember(page, slotIndex, item) {
                                                    mutableStateOf(false)
                                                }
                                                var dragStartRoot by remember(page, slotIndex, item) {
                                                    mutableStateOf(Offset.Zero)
                                                }
                                                var itemCoordinates by remember(page, slotIndex, item) {
                                                    mutableStateOf<LayoutCoordinates?>(null)
                                                }

                                                Column(
                                                    horizontalAlignment = Alignment.CenterHorizontally,
                                                    modifier = cellModifier
                                                        .graphicsLayer {
                                                            alpha = if (isBeingDragged) 0f else 1f
                                                        }
                                                        .onGloballyPositioned {
                                                            itemCoordinates = it
                                                        }
                                                        .pointerInput(page, slotIndex, item, state.editMode) {
                                                            val slopPx = 14.dp.toPx()
                                                            val dragThresholdPx = 10.dp.toPx()
                                                            awaitEachGesture {
                                                                val down = awaitFirstDown(
                                                                    requireUnconsumed = false,
                                                                    pass = PointerEventPass.Initial,
                                                                )
                                                                val downPos = down.position
                                                                var cancelledBeforeLongPress = false

                                                                withTimeoutOrNull(260L) {
                                                                    while (true) {
                                                                        val event = awaitPointerEvent(PointerEventPass.Initial)
                                                                        val change = event.changes.firstOrNull { it.id == down.id }
                                                                        if (change == null || !change.pressed) {
                                                                            cancelledBeforeLongPress = true
                                                                            break
                                                                        }
                                                                        val moveDelta = change.position - downPos
                                                                        if (moveDelta.getDistance() > slopPx) {
                                                                            if (!state.editMode && item is HomeItem.Folder && moveDelta.y < -slopPx * 1.2f && kotlin.math.abs(moveDelta.y) > kotlin.math.abs(moveDelta.x)) {
                                                                                item.items.firstOrNull()?.let { firstKey ->
                                                                                    change.consume()
                                                                                    TapticEngine.click(context, settings.hapticsEnabled)
                                                                                    onOpenApp(firstKey, null)
                                                                                }
                                                                            }
                                                                            cancelledBeforeLongPress = true
                                                                            break
                                                                        }
                                                                    }
                                                                }
                                                                if (cancelledBeforeLongPress) return@awaitEachGesture

                                                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                                                dragMoved = false
                                                                val attachedCoords = itemCoordinates?.takeIf { it.isAttached }
                                                                val startRoot = attachedCoords?.localToRoot(downPos) ?: Offset.Zero
                                                                val itemTopLeft = attachedCoords?.boundsInRoot()?.topLeft ?: Offset.Zero
                                                                dragStartRoot = startRoot
                                                                dragPointerInRoot = startRoot
                                                                dragAnchorInItem = startRoot - itemTopLeft
                                                                val activeDragItem = DragState(
                                                                    item = item,
                                                                    fromPage = page,
                                                                    fromSlot = slotIndex,
                                                                )
                                                                dragState = activeDragItem
                                                                hoveredSlot = page to slotIndex

                                                                while (true) {
                                                                    val event = awaitPointerEvent(PointerEventPass.Initial)
                                                                    val change = event.changes.firstOrNull { it.id == down.id }
                                                                    if (change == null || !change.pressed) {
                                                                        change?.consume()
                                                                        break
                                                                    }
                                                                    val delta = change.positionChange()
                                                                    change.consume()
                                                                    val nextPos = itemCoordinates
                                                                        ?.takeIf { it.isAttached }
                                                                        ?.localToRoot(change.position)
                                                                        ?: (dragPointerInRoot + delta)
                                                                    if ((nextPos - dragStartRoot).getDistance() > dragThresholdPx) {
                                                                        dragMoved = true
                                                                    }
                                                                    dragPointerInRoot = nextPos

                                                                    val currentPage = pagerState.currentPage
                                                                    val pageEntries = slotCoords.entries.mapNotNull { (key, coords) ->
                                                                        if (key.first != currentPage || !coords.isAttached) return@mapNotNull null
                                                                        val rect = coords.boundsInRoot()
                                                                        if (rect.width > 0f && rect.right > 0f && rect.left < screenWidthPx) {
                                                                            key to rect
                                                                        } else {
                                                                            null
                                                                        }
                                                                    }
                                                                    val exactHit = pageEntries.firstOrNull { (_, rect) ->
                                                                        rect.inflate(10f).contains(nextPos)
                                                                    }?.first
                                                                    val hit = exactHit ?: pageEntries
                                                                        .minByOrNull { (_, rect) -> (rect.center - nextPos).getDistance() }
                                                                        ?.takeIf { (_, rect) ->
                                                                            (rect.center - nextPos).getDistance() < rect.width * 1.35f
                                                                        }?.first
                                                                    if (hoveredSlot != hit) hoveredSlot = hit

                                                                    val now = System.currentTimeMillis()
                                                                    val edgeDirection = when {
                                                                        nextPos.x < screenWidthPx * 0.08f -> -1
                                                                        nextPos.x > screenWidthPx * 0.92f -> 1
                                                                        else -> 0
                                                                    }
                                                                    val nextPage = currentPage + edgeDirection
                                                                    if (edgeDirection != 0 && nextPage in 0 until pageCount &&
                                                                        !edgeFlipInProgress && now - lastEdgeFlipMs > 550L
                                                                    ) {
                                                                        lastEdgeFlipMs = now
                                                                        edgeFlipInProgress = true
                                                                        scope.launch {
                                                                            try {
                                                                                pagerState.animateScrollToPage(nextPage)
                                                                            } finally {
                                                                                edgeFlipInProgress = false
                                                                            }
                                                                        }
                                                                    }
                                                                }

                                                                val active = dragState ?: activeDragItem
                                                                val target = hoveredSlot
                                                                dragState = null
                                                                hoveredSlot = null
                                                                if (!dragMoved) {
                                                                    when (active.item) {
                                                                        is HomeItem.App -> onLongPressApp(
                                                                            active.item.key,
                                                                            active.fromPage,
                                                                            active.fromSlot,
                                                                        )

                                                                        is HomeItem.Folder -> onLongPressFolder(
                                                                            active.item.id,
                                                                            active.fromPage,
                                                                            active.fromSlot,
                                                                        )
                                                                    }
                                                                } else if (target != null) {
                                                                    onMoveItem(
                                                                        active.fromPage,
                                                                        active.fromSlot,
                                                                        target.first,
                                                                        target.second,
                                                                    )
                                                                }
                                                            }
                                                        },
                                                ) {
                                                    when (item) {
                                                        is HomeItem.App -> {
                                                            val appLabel = state.apps[item.key]?.label.orEmpty()
                                                            AppIconView(
                                                                appKey = item.key,
                                                                label = appLabel,
                                                                size = iconSize,
                                                                iconLoader = iconLoader,
                                                                onClick = {
                                                                    if (!state.editMode) onOpenApp(item.key, null)
                                                                },
                                                                onClickWithBounds = { bounds ->
                                                                    if (!state.editMode) onOpenApp(item.key, bounds)
                                                                },
                                                                onLongClick = null,
                                                            )
                                                            if (settings.showHomeLabels) {
                                                                AppLabel(text = appLabel)
                                                            }
                                                        }

                                                        is HomeItem.Folder -> {
                                                            FolderView(
                                                                items = item.items,
                                                                apps = state.apps,
                                                                iconLoader = iconLoader,
                                                                size = iconSize,
                                                                onClick = { if (!state.editMode) onOpenFolder(item.id) },
                                                                onLongClick = null,
                                                            )
                                                            if (settings.showHomeLabels) {
                                                                AppLabel(text = item.name)
                                                            }
                                                        }
                                                    }
                                                }
                                            } else {
                                                Box(
                                                    modifier = cellModifier.size(iconSize),
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Bottom Dock or One UI Edit Mode Customization Bar
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .padding(bottom = 18.dp)
                .navigationBarsPadding(),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            PageDots(
                count = pageCount,
                currentProvider = { pagerState.currentPage },
                defaultPage = state.defaultHomePage,
            )
            if (!state.editMode && settings.showSearchPill) {
                Spacer(Modifier.height(10.dp))
                LiquidGlassSearchPill(
                    onClick = onSwipeDownSearch,
                )
            }
            Spacer(Modifier.height(10.dp))

            AnimatedVisibility(
                visible = !state.editMode,
                enter = fadeIn() + slideInVertically { it / 2 },
                exit = fadeOut() + slideOutVertically { it / 2 },
            ) {
                GlassDock(
                    screenSize = screenSize,
                    wallpaperStyle = settings.wallpaperStyle,
                    customWallpaperImage = customWallpaperImage,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp),
                ) {
                    repeat(settings.dockSlots) { slot ->
                        val key = state.dock.getOrNull(slot).orEmpty()
                        val app = state.apps[key]
                        Box(
                            modifier = Modifier.weight(1f),
                            contentAlignment = Alignment.Center,
                        ) {
                            if (app != null) {
                                DockShortcut(
                                    appKey = app.key,
                                    label = app.label,
                                    size = iconSize.coerceAtMost(58.dp),
                                    iconLoader = iconLoader,
                                    onClick = { onOpenApp(app.key, null) },
                                    onClickWithBounds = { bounds -> onOpenApp(app.key, bounds) },
                                    onLongClick = { onLongPressDock(slot, app.key) },
                                )
                            } else {
                                Box(
                                    Modifier
                                        .fillMaxSize()
                                        .clickable(
                                            interactionSource = remember { MutableInteractionSource() },
                                            indication = null,
                                            onClick = { onEmptyDockSlot(slot) },
                                        ),
                                )
                            }
                        }
                    }
                }
            }

            AnimatedVisibility(
                visible = state.editMode,
                enter = fadeIn() + slideInVertically { it / 2 },
                exit = fadeOut() + slideOutVertically { it / 2 },
            ) {
                GlassSurface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp),
                    cornerRadius = 26.dp,
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 14.dp),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        EditBarAction(label = "Themes", onClick = onOpenHomeThemes)
                        EditBarAction(label = "Wallpaper", onClick = onOpenWallpaper)
                        EditBarAction(
                            label = "Folder",
                            onClick = { onOpenFolderCreator(pagerState.currentPage) },
                        )
                        EditBarAction(label = "Grid", onClick = onOpenGridSettings)
                        EditBarAction(label = "Settings", onClick = onOpenSettings)
                    }
                }
            }
        }

        if (settings.touchRippleEnabled) {
            Canvas(Modifier.fillMaxSize()) {
                val pVal = rippleProgress.value
                if (pVal >= 0.99f) return@Canvas
                val radius = 36.dp.toPx() + 96.dp.toPx() * pVal
                val alpha = (1f - pVal) * 0.24f
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(Color.White.copy(alpha = alpha), Color.Transparent),
                        center = rippleCenter,
                        radius = radius,
                    ),
                    center = rippleCenter,
                    radius = radius,
                )
            }
        }

        // Floating Drag Preview
        val activeDrag = dragState
        if (activeDrag != null) {
            Box(
                modifier = Modifier
                    .zIndex(50f)
                    .offset {
                        IntOffset(
                            (dragPointerInRoot.x - dragAnchorInItem.x).roundToInt(),
                            (dragPointerInRoot.y - dragAnchorInItem.y).roundToInt(),
                        )
                    }
                    .graphicsLayer {
                        scaleX = 1.14f
                        scaleY = 1.14f
                        alpha = 0.92f
                    },
            ) {
                when (activeDrag.item) {
                    is HomeItem.App -> AppIconView(
                        appKey = activeDrag.item.key,
                        label = state.apps[activeDrag.item.key]?.label.orEmpty(),
                        size = iconSize,
                        iconLoader = iconLoader,
                        onClick = {},
                        onLongClick = null,
                    )

                    is HomeItem.Folder -> FolderView(
                        items = activeDrag.item.items,
                        apps = state.apps,
                        iconLoader = iconLoader,
                        size = iconSize,
                        onClick = {},
                        onLongClick = null,
                    )
                }
            }
        }
    }
}

@Composable
private fun EditBarAction(label: String, onClick: () -> Unit) {
    LiquidGlassPillButton(
        text = label,
        onClick = onClick,
        fontSize = 12.sp,
        horizontalPadding = 12.dp,
        verticalPadding = 9.dp,
        cornerRadius = 16.dp,
    )
}

@Composable
private fun PageDots(count: Int, currentProvider: () -> Int, defaultPage: Int) {
    val current = currentProvider()
    Row(
        horizontalArrangement = Arrangement.spacedBy(7.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        repeat(count) { index ->
            val active = index == current
            val size by animateFloatAsState(
                targetValue = if (active) 7.5f else 5f,
                animationSpec = spring(stiffness = Spring.StiffnessMedium),
                label = "dotSize",
            )
            val isHome = index == defaultPage
            Box(
                Modifier
                    .size(size.dp)
                    .clip(CircleShape)
                    .background(
                        when {
                            active -> Color.White.copy(alpha = 0.95f)
                            isHome -> Color.White.copy(alpha = 0.55f)
                            else -> Color.White.copy(alpha = 0.28f)
                        },
                    ),
            )
        }
    }
}

private class PageCoordsHolder { var coords: LayoutCoordinates? = null }

private fun isDistractingApp(key: String, label: String): Boolean {
    val k = key.lowercase()
    val l = label.lowercase()
    val tokens = listOf(
        "instagram", "facebook", "katana", "tiktok", "musically", "snapchat",
        "twitter", "reddit", "youtube", "netflix", "discord", "twitch",
        "pubg", "freefire", "roblox", "supercell", "clash", "threads",
    )
    return tokens.any { k.contains(it) || l.contains(it) }
}
