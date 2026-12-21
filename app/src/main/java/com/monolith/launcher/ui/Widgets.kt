package com.monolith.launcher.ui

import android.app.ActivityManager
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.media.AudioManager
import android.os.BatteryManager
import android.os.Environment
import android.os.StatFs
import android.provider.AlarmClock
import android.text.format.DateFormat
import android.view.KeyEvent
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.monolith.launcher.data.ClockStyle
import com.monolith.launcher.data.TodoItem
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun LiquidGlassWidgetStack(
    todos: List<TodoItem>,
    clockStyle: ClockStyle = ClockStyle.CLASSIC,
    onAddTodo: (String) -> Unit,
    onToggleTodo: (String) -> Unit,
    onRemoveTodo: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val pagerState = rememberPagerState(initialPage = 0, pageCount = { 4 })
    val haptic = LocalHapticFeedback.current
    val hapticsEnabled = LocalHapticsEnabled.current
    var prevPage by remember { mutableIntStateOf(0) }

    LaunchedEffect(pagerState.currentPage) {
        if (pagerState.currentPage != prevPage) {
            prevPage = pagerState.currentPage
            if (hapticsEnabled) {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            }
        }
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        HorizontalPager(
            state = pagerState,
            key = { it },
            beyondViewportPageCount = 3,
            pageSpacing = 12.dp,
            modifier = Modifier.fillMaxWidth(),
        ) { page ->
            when (page) {
                0 -> LiquidGlassClockWidget(clockStyle = clockStyle)
                1 -> QuickTodoGlassWidget(
                    todos = todos,
                    onAddTodo = onAddTodo,
                    onToggleTodo = onToggleTodo,
                    onRemoveTodo = onRemoveTodo,
                )
                2 -> MediaControlGlassWidget()
                else -> DeviceStatsGlassWidget()
            }
        }
        Spacer(Modifier.height(6.dp))
        Row(
            horizontalArrangement = Arrangement.spacedBy(5.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            repeat(4) { idx ->
                val active = pagerState.currentPage == idx
                Box(
                    modifier = Modifier
                        .size(if (active) 5.5.dp else 4.dp)
                        .clip(CircleShape)
                        .background(
                            if (active) Color.White.copy(alpha = 0.86f)
                            else Color.White.copy(alpha = 0.28f),
                        ),
                )
            }
        }
    }
}

@Composable
fun LiquidGlassClockWidget(
    clockStyle: ClockStyle = ClockStyle.CLASSIC,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    var nowMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }

    LaunchedEffect(Unit) {
        while (true) {
            val current = System.currentTimeMillis()
            nowMillis = current
            val msToNextMinute = (60_000L - (current % 60_000L)).coerceAtLeast(250L)
            delay(msToNextMinute)
        }
    }

    val is24Hour = remember(context) { DateFormat.is24HourFormat(context) }
    val dateObj = remember(nowMillis) { Date(nowMillis) }
    val timeText = remember(nowMillis, is24Hour) {
        val pattern = if (is24Hour) "HH:mm" else "h:mm"
        SimpleDateFormat(pattern, Locale.getDefault()).format(dateObj)
    }
    val amPmText = remember(nowMillis, is24Hour) {
        if (is24Hour) "" else SimpleDateFormat("a", Locale.getDefault()).format(dateObj)
    }
    val dayOfWeek = remember(nowMillis) {
        SimpleDateFormat("EEEE", Locale.getDefault()).format(dateObj)
    }
    val dateText = remember(nowMillis) {
        SimpleDateFormat("MMM d", Locale.getDefault()).format(dateObj)
    }

    val backdrop = LocalWallpaperBackdrop.current
    val primaryTextColor = if (backdrop.topStripLuminance > 0.62f) {
        Color(0xFF14161A).copy(alpha = 0.90f)
    } else {
        Color.White.copy(alpha = 0.95f)
    }
    val secondaryTextColor = if (backdrop.topStripLuminance > 0.62f) {
        Color(0xFF14161A).copy(alpha = 0.62f)
    } else {
        Color.White.copy(alpha = 0.66f)
    }

    LiquidGlassBox(
        modifier = modifier
            .fillMaxWidth()
            .height(84.dp)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = {
                    val intent = Intent(AlarmClock.ACTION_SHOW_ALARMS).apply {
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    }
                    try {
                        context.startActivity(intent)
                    } catch (_: Throwable) {
                    }
                },
            ),
        cornerRadius = 28.dp,
        shape = RoundedCornerShape(28.dp),
        enableRefraction = false,
        skipBackdropRedraw = !LocalWidgetsGlassEnabled.current,
        surfaceTint = if (LocalWidgetsGlassEnabled.current) null else Color.Transparent,
        borderAlphaScale = if (LocalWidgetsGlassEnabled.current) 1f else 0f,
        elevation = if (LocalWidgetsGlassEnabled.current) 10.dp else 0.dp,
        contentAlignment = Alignment.Center,
    ) {
        when (clockStyle) {
            ClockStyle.CLASSIC -> Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 22.dp, vertical = 14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(verticalAlignment = Alignment.Bottom) {
                    Text(
                        text = timeText,
                        color = primaryTextColor,
                        fontSize = 36.sp,
                        fontWeight = FontWeight.Light,
                        letterSpacing = (-1.2).sp,
                    )
                    if (amPmText.isNotEmpty()) {
                        Spacer(Modifier.width(5.dp))
                        Text(
                            text = amPmText,
                            color = secondaryTextColor,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium,
                            modifier = Modifier.padding(bottom = 6.dp),
                        )
                    }
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = dayOfWeek,
                        color = primaryTextColor,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Medium,
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = dateText,
                        color = secondaryTextColor,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Normal,
                    )
                }
            }

            ClockStyle.EDITORIAL -> Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 22.dp, vertical = 10.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                Text(
                    text = "${dayOfWeek.uppercase()} · ${dateText.uppercase()}",
                    color = secondaryTextColor,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 1.6.sp,
                )
                Spacer(Modifier.height(2.dp))
                Row(verticalAlignment = Alignment.Bottom) {
                    Text(
                        text = timeText,
                        color = primaryTextColor,
                        fontSize = 38.sp,
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = (-1.5).sp,
                    )
                    if (amPmText.isNotEmpty()) {
                        Spacer(Modifier.width(5.dp))
                        Text(
                            text = amPmText,
                            color = secondaryTextColor,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            modifier = Modifier.padding(bottom = 7.dp),
                        )
                    }
                }
            }

            ClockStyle.MINIMAL -> Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = timeText,
                    color = primaryTextColor,
                    fontSize = 32.sp,
                    fontWeight = FontWeight.Thin,
                    letterSpacing = (-0.5).sp,
                )
                Text(
                    text = "${dayOfWeek.take(3)}, $dateText",
                    color = secondaryTextColor,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Light,
                )
            }
        }
    }
}

@Composable
private fun QuickTodoGlassWidget(
    todos: List<TodoItem>,
    onAddTodo: (String) -> Unit,
    onToggleTodo: (String) -> Unit,
    onRemoveTodo: (String) -> Unit,
) {
    var draft by remember { mutableStateOf("") }
    var isEditing by remember { mutableStateOf(false) }
    val focusRequester = remember { FocusRequester() }
    val haptic = LocalHapticFeedback.current
    val hapticsEnabled = LocalHapticsEnabled.current

    LaunchedEffect(isEditing) {
        if (isEditing) {
            try { focusRequester.requestFocus() } catch (_: Throwable) {}
        }
    }

    LiquidGlassBox(
        modifier = Modifier
            .fillMaxWidth()
            .height(84.dp),
        cornerRadius = 28.dp,
        shape = RoundedCornerShape(28.dp),
        enableRefraction = false,
        skipBackdropRedraw = true,
        surfaceTint = Color(0xFF101622).copy(alpha = 0.42f),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp, vertical = 10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = { isEditing = true },
                        ),
                ) {
                    if (!isEditing) {
                        Text(
                            text = if (todos.isEmpty()) "Tap to add quick task…" else "Tap to add quick task… (${todos.size}/8)",
                            color = Color.White.copy(alpha = 0.52f),
                            fontSize = 12.sp,
                        )
                    } else {
                        BasicTextField(
                            value = draft,
                            onValueChange = { if (it.length <= 42) draft = it },
                            singleLine = true,
                            textStyle = TextStyle(color = Color.White, fontSize = 12.sp),
                            cursorBrush = SolidColor(Color.White),
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                            keyboardActions = KeyboardActions(
                                onDone = {
                                    if (draft.isNotBlank()) {
                                        onAddTodo(draft)
                                        draft = ""
                                    }
                                    isEditing = false
                                },
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .focusRequester(focusRequester),
                        )
                    }
                }
                Spacer(Modifier.width(8.dp))
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.18f))
                        .clickable {
                            if (!isEditing) {
                                isEditing = true
                            } else if (draft.isNotBlank()) {
                                if (hapticsEnabled) haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onAddTodo(draft)
                                draft = ""
                                isEditing = false
                            } else {
                                isEditing = false
                            }
                        }
                        .padding(horizontal = 10.dp, vertical = 3.dp),
                ) {
                    Text("+", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                }
            }

            Spacer(Modifier.height(6.dp))

            if (todos.isEmpty()) {
                Text(
                    text = "Tap + to pin up to 8 quick tasks",
                    color = Color.White.copy(alpha = 0.45f),
                    fontSize = 11.sp,
                )
            } else {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    todos.chunked(2).forEach { chunk ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            chunk.forEach { item ->
                                Row(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(Color.White.copy(alpha = if (item.done) 0.06f else 0.14f))
                                        .clickable {
                                            if (hapticsEnabled) haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            onToggleTodo(item.id)
                                        }
                                        .padding(horizontal = 8.dp, vertical = 5.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Text(
                                        text = (if (item.done) "✓ " else "○ ") + item.text,
                                        color = Color.White.copy(alpha = if (item.done) 0.45f else 0.92f),
                                        fontSize = 11.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        textDecoration = if (item.done) TextDecoration.LineThrough else TextDecoration.None,
                                        modifier = Modifier.weight(1f),
                                    )
                                    Text(
                                        text = "✕",
                                        color = Color.White.copy(alpha = 0.45f),
                                        fontSize = 10.sp,
                                        modifier = Modifier
                                            .padding(horizontal = 4.dp, vertical = 2.dp)
                                            .clickable { onRemoveTodo(item.id) },
                                    )
                                }
                            }
                            if (chunk.size == 1) {
                                Spacer(Modifier.weight(1f))
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MediaControlGlassWidget() {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val hapticsEnabled = LocalHapticsEnabled.current
    val audioManager = remember(context) {
        context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
    }
    var isPlaying by remember { mutableStateOf(audioManager?.isMusicActive == true) }

    fun sendMediaKey(keyCode: Int) {
        if (hapticsEnabled) haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        val am = audioManager ?: return
        try {
            val now = System.currentTimeMillis()
            am.dispatchMediaKeyEvent(KeyEvent(now, now, KeyEvent.ACTION_DOWN, keyCode, 0))
            am.dispatchMediaKeyEvent(KeyEvent(now, now, KeyEvent.ACTION_UP, keyCode, 0))
            if (keyCode == KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE) {
                isPlaying = !isPlaying
            }
        } catch (_: Throwable) {
        }
    }

    LiquidGlassBox(
        modifier = Modifier
            .fillMaxWidth()
            .height(84.dp),
        cornerRadius = 28.dp,
        shape = RoundedCornerShape(28.dp),
        enableRefraction = false,
        skipBackdropRedraw = true,
        surfaceTint = Color(0xFF141828).copy(alpha = 0.46f),
        contentAlignment = Alignment.Center,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (isPlaying) "Now Playing" else "Media Deck",
                    color = Color.White,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                )
                Text(
                    text = if (isPlaying) "Audio active on device" else "Tap play to resume",
                    color = Color.White.copy(alpha = 0.56f),
                    fontSize = 11.sp,
                )
            }
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                MediaButton("⏮") { sendMediaKey(KeyEvent.KEYCODE_MEDIA_PREVIOUS) }
                MediaButton(if (isPlaying) "⏸" else "▶", emphasized = true) {
                    sendMediaKey(KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE)
                }
                MediaButton("⏭") { sendMediaKey(KeyEvent.KEYCODE_MEDIA_NEXT) }
            }
        }
    }
}

@Composable
private fun MediaButton(symbol: String, emphasized: Boolean = false, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .size(if (emphasized) 42.dp else 36.dp)
            .clip(CircleShape)
            .background(Color.White.copy(alpha = if (emphasized) 0.28f else 0.14f))
            .border(1.dp, Color.White.copy(alpha = 0.22f), CircleShape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Text(text = symbol, color = Color.White, fontSize = if (emphasized) 16.sp else 14.sp)
    }
}

@Composable
private fun DeviceStatsGlassWidget() {
    val context = LocalContext.current
    var batteryPct by remember { mutableIntStateOf(100) }
    var charging by remember { mutableStateOf(false) }
    var freeRamGb by remember { mutableStateOf("--") }
    var freeStorageGb by remember { mutableStateOf("--") }

    LaunchedEffect(Unit) {
        while (true) {
            val status = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
            if (status != null) {
                val lvl = status.getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
                val scl = status.getIntExtra(BatteryManager.EXTRA_SCALE, 100)
                if (lvl >= 0 && scl > 0) batteryPct = (lvl * 100) / scl
                charging = status.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0) != 0
            }
            try {
                val am = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
                if (am != null) {
                    val mi = ActivityManager.MemoryInfo()
                    am.getMemoryInfo(mi)
                    freeRamGb = String.format(Locale.US, "%.1f GB", mi.availMem / 1_073_741_824.0)
                }
                val stat = StatFs(Environment.getDataDirectory().path)
                val availBytes = stat.availableBlocksLong * stat.blockSizeLong
                freeStorageGb = String.format(Locale.US, "%.0f GB", availBytes / 1_073_741_824.0)
            } catch (_: Throwable) {
            }
            delay(30_000L)
        }
    }

    LiquidGlassBox(
        modifier = Modifier
            .fillMaxWidth()
            .height(84.dp),
        cornerRadius = 28.dp,
        shape = RoundedCornerShape(28.dp),
        enableRefraction = false,
        skipBackdropRedraw = true,
        surfaceTint = Color(0xFF0E1622).copy(alpha = 0.44f),
        contentAlignment = Alignment.Center,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            StatBlock(
                label = if (charging) "Charging" else "Battery",
                value = "$batteryPct%",
                accent = if (charging) Color(0xFF7BFF9B) else Color.White,
            )
            StatBlock(label = "Free RAM", value = freeRamGb, accent = Color(0xFF8ECAFF))
            StatBlock(label = "Storage", value = freeStorageGb, accent = Color.White.copy(alpha = 0.92f))
        }
    }
}

@Composable
private fun StatBlock(label: String, value: String, accent: Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(text = value, color = accent, fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
        Spacer(Modifier.height(2.dp))
        Text(text = label, color = Color.White.copy(alpha = 0.56f), fontSize = 10.sp)
    }
}

@Composable
fun LiquidGlassSearchPill(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val pillRadius = 21.dp
    LiquidGlassBox(
        modifier = modifier
            .height(40.dp)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClick,
            ),
        cornerRadius = pillRadius,
        shape = RoundedCornerShape(pillRadius),
        enableRefraction = false,
        skipBackdropRedraw = !LocalWidgetsGlassEnabled.current,
        surfaceTint = if (LocalWidgetsGlassEnabled.current) null else Color.Transparent,
        borderAlphaScale = if (LocalWidgetsGlassEnabled.current) 1f else 0f,
        elevation = if (LocalWidgetsGlassEnabled.current) 8.dp else 0.dp,
        contentAlignment = Alignment.Center,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 18.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
        ) {
            SearchGlyph(color = Color.White.copy(alpha = 0.78f), size = 14.dp)
            Spacer(Modifier.width(8.dp))
            Text(
                text = "Search",
                color = Color.White.copy(alpha = 0.80f),
                fontSize = 13.sp,
                fontWeight = FontWeight.Normal,
                letterSpacing = 0.2.sp,
            )
        }
    }
}
