package com.monolith.launcher.ui

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.media.AudioManager
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.Handler
import android.os.Looper
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.material3.Icon
import androidx.compose.material.icons.rounded.WifiTethering
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material.icons.rounded.VpnLock
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.SignalCellularAlt
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.PowerSettingsNew
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.FastRewind
import androidx.compose.material.icons.rounded.FastForward
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CellTower
import androidx.compose.material.icons.rounded.Cast
import androidx.compose.material.icons.rounded.BrightnessLow
import androidx.compose.material.icons.rounded.Bluetooth
import androidx.compose.material.icons.rounded.AirplanemodeActive
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeDown
import androidx.compose.material.icons.Icons
import androidx.compose.foundation.pager.VerticalPager
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.animation.core.Animatable
import kotlinx.coroutines.launch
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Slider
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.pager.HorizontalPager
import android.view.KeyEvent
import android.os.BatteryManager
import android.os.Build
import android.provider.Settings
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.Dp
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.ui.unit.sp
import com.monolith.launcher.ScreenLockService
import com.monolith.launcher.data.ControlCenterStyle
import com.monolith.launcher.data.ClockStyle
import com.monolith.launcher.data.GlassThemeStyle
import com.monolith.launcher.data.IconPackStyle
import com.monolith.launcher.data.IconShapeStyle
import com.monolith.launcher.data.LauncherSettings
import com.monolith.launcher.data.WallpaperStyle
import kotlinx.coroutines.delay

@Composable
fun DynamicStatusPill(
    onOpenControlCenter: () -> Unit,
    focusModeEnabled: Boolean = false,
    focusTimerEndMs: Long? = null,
    onTimerExpired: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val hapticsEnabled = LocalHapticsEnabled.current
    val audioManager = remember(context) {
        context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
    }
    var batteryPct by remember { mutableIntStateOf(100) }
    var isCharging by remember { mutableStateOf(false) }
    var musicPlaying by remember { mutableStateOf(false) }
    var timerSecLeft by remember { mutableIntStateOf(0) }

    LaunchedEffect(Unit) {
        while (true) {
            val status = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
            if (status != null) {
                val level = status.getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
                val scale = status.getIntExtra(BatteryManager.EXTRA_SCALE, 100)
                if (level >= 0 && scale > 0) {
                    batteryPct = (level * 100) / scale
                }
                val plugged = status.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0)
                isCharging = plugged != 0
            }
            musicPlaying = try { audioManager?.isMusicActive == true } catch (_: Throwable) { false }
            delay(30_000L)
        }
    }

    LaunchedEffect(focusTimerEndMs) {
        if (focusTimerEndMs == null) {
            timerSecLeft = 0
            return@LaunchedEffect
        }
        while (true) {
            val rem = ((focusTimerEndMs - System.currentTimeMillis()) / 1000L).toInt()
            if (rem <= 0) {
                timerSecLeft = 0
                onTimerExpired()
                break
            }
            timerSecLeft = rem
            delay(1000L)
        }
    }

    val dotColor = when {
        timerSecLeft > 0 -> Color(0xFFFFB74D)
        focusModeEnabled -> Color(0xFF9C88FF)
        musicPlaying -> Color(0xFF34C759)
        isCharging -> Color(0xFF34C759)
        else -> Color(0xFF64B5F6)
    }
    val statusLabel = when {
        timerSecLeft > 0 -> "Focus ${timerSecLeft / 60}:${(timerSecLeft % 60).toString().padStart(2, '0')}"
        focusModeEnabled -> "Focus Mode"
        musicPlaying -> "Playing"
        else -> "Monolith"
    }

    LiquidGlassBox(
        modifier = modifier
            .height(32.dp)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = {
                    TapticEngine.click(context, hapticsEnabled)
                    onOpenControlCenter()
                },
            ),
        cornerRadius = 16.dp,
        shape = CircleShape,
        enableRefraction = false,
        skipBackdropRedraw = true,
        surfaceTint = Color(0xFF0E121C).copy(alpha = 0.56f),
        borderAlphaScale = 1.25f,
        contentAlignment = Alignment.Center,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(7.dp)
                    .clip(CircleShape)
                    .background(dotColor),
            )
            Text(
                text = statusLabel,
                color = Color.White.copy(alpha = 0.90f),
                fontSize = 11.sp,
                fontWeight = FontWeight.Medium,
            )
            Text(
                text = "${if (isCharging) "⚡" else ""}$batteryPct%",
                color = if (isCharging) Color(0xFF7BFF9B) else Color.White.copy(alpha = 0.72f),
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun ControlCenterSheet(
    settings: LauncherSettings,
    focusTimerRunning: Boolean = false,
    onToggleFocusMode: () -> Unit = {},
    onToggleFocusTimer: () -> Unit = {},
    onUpdate: ((LauncherSettings) -> LauncherSettings) -> Unit,
    onOpenHomeThemes: () -> Unit,
    onOpenSettings: () -> Unit,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val density = LocalDensity.current
    val haptic = LocalHapticFeedback.current
    val hapticsEnabled = LocalHapticsEnabled.current
    val controls = remember(context) { FetchedDeviceControls(context) }
    val audioManager = remember(context) {
        context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
    }

    DisposableEffect(controls) {
        controls.start()
        onDispose { controls.stop() }
    }

    // Folio-style corner-grow entrance animation
    val openAnim = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        openAnim.animateTo(1f, CcMotion.settle())
    }

    var customizeMode by remember { mutableStateOf(false) }
    var showGallery by remember { mutableStateOf(false) }
    var holdCard by remember { mutableStateOf<String?>(null) }
    var connectivityExpanded by remember { mutableStateOf(false) }

    // 0 = Controls, 1 = Music, 2 = Connectivity
    val pagerState = rememberPagerState(initialPage = 0, pageCount = { 3 })
    val scope = rememberCoroutineScope()
    val pull = remember { PanelPull() }

    val swipeAwayPx = with(density) { 96.dp.toPx() }
    val flickPx = with(density) { 530.dp.toPx() }

    val swipeConnection = remember(pagerState, pull) {
        CcSwipeAwayConnection(
            pull = pull,
            scope = scope,
            onFirstPage = { pagerState.currentPage == 0 },
            editing = { customizeMode },
            thresholdPx = { swipeAwayPx },
            flickPx = { flickPx },
            close = onDismiss,
            tick = { haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove) },
        )
    }

    val tileBg = when (settings.controlCenterStyle) {
        ControlCenterStyle.CLASSIC -> CcColors.TileClear
        ControlCenterStyle.COMPACT -> CcColors.TileFrosted
        ControlCenterStyle.FOCUS -> CcColors.TileSmoked
    }

    val activeControls = remember(settings.ccControls) {
        val resolved = settings.ccControls.mapNotNull { name ->
            CcControl.entries.firstOrNull { it.name == name }
        }
        if (resolved.isEmpty() && settings.ccControls.isEmpty()) emptyList()
        else if (resolved.isEmpty()) CcControl.DEFAULT_NAMES.mapNotNull { n -> CcControl.entries.firstOrNull { it.name == n } }
        else resolved
    }

    fun openIntent(intent: Intent) {
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        try {
            context.startActivity(intent)
        } catch (_: Throwable) {
            try {
                context.startActivity(
                    Intent(Settings.ACTION_SETTINGS).apply { addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) },
                )
            } catch (_: Throwable) {
            }
        }
    }

    fun openSystemIntent(action: String) = openIntent(Intent(action))

    val bluetoothPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        controls.refresh()
        if (!granted) openSystemIntent(Settings.ACTION_BLUETOOTH_SETTINGS)
    }

    fun onBluetoothClick() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
            !controls.bluetoothPermissionGranted
        ) {
            bluetoothPermissionLauncher.launch(Manifest.permission.BLUETOOTH_CONNECT)
        } else {
            openSystemIntent(Settings.ACTION_BLUETOOTH_SETTINGS)
        }
    }

    fun dispatchMediaKey(keyCode: Int) {
        TapticEngine.click(context, hapticsEnabled)
        val am = audioManager ?: return
        val now = System.currentTimeMillis()
        am.dispatchMediaKeyEvent(KeyEvent(now, now, KeyEvent.ACTION_DOWN, keyCode, 0))
        am.dispatchMediaKeyEvent(KeyEvent(now, now, KeyEvent.ACTION_UP, keyCode, 0))
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .graphicsLayer {
                val p = openAnim.value.coerceIn(0f, 1f)
                alpha = p * PanelPull.fade(pull.offset, size.height)
            },
    ) {
        // Full-screen dim scrim over blurred Home Screen (tap outside to dismiss)
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.52f))
                .pointerInput(customizeMode) {
                    detectTapGestures(
                        onTap = {
                            if (customizeMode) customizeMode = false
                            else if (connectivityExpanded) connectivityExpanded = false
                            else onDismiss()
                        },
                        onLongPress = {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            customizeMode = !customizeMode
                        },
                    )
                },
        )

        // Main Folio Control Center Canvas
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 16.dp, vertical = 10.dp)
                .graphicsLayer {
                    val p = openAnim.value.coerceIn(0f, 1f)
                    val s = 0.92f + 0.08f * p
                    scaleX = s
                    scaleY = s
                    transformOrigin = TransformOrigin(1f, 0f)
                    translationY = -28f * density.density * (1f - p) + pull.offset
                },
        ) {
            // Top Chrome Bar (+ Add, Look Pill, Lock, Settings, Done/Close)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    CcGlassIconBtn(
                        icon = Icons.Rounded.Add,
                        contentDescription = "Add a Control",
                        active = showGallery,
                    ) {
                        TapticEngine.click(context, hapticsEnabled)
                        customizeMode = true
                        showGallery = true
                    }
                    CcGlassIconBtn(
                        icon = Icons.Rounded.Edit,
                        contentDescription = "Edit Controls",
                        active = customizeMode,
                    ) {
                        TapticEngine.click(context, hapticsEnabled)
                        customizeMode = !customizeMode
                    }
                }



                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    CcGlassIconBtn(
                        icon = Icons.Rounded.PowerSettingsNew,
                        contentDescription = "Lock Screen",
                        active = false,
                    ) {
                        if (!ScreenLockService.lockScreen()) {
                            openSystemIntent(Settings.ACTION_ACCESSIBILITY_SETTINGS)
                        } else {
                            onDismiss()
                        }
                    }
                    CcGlassIconBtn(
                        icon = Icons.Rounded.Settings,
                        contentDescription = "Settings",
                        active = false,
                    ) {
                        onOpenSettings()
                    }
                    if (customizeMode) {
                        LiquidGlassPillButton(
                            text = "Done",
                            onClick = { customizeMode = false },
                            emphasized = true,
                            fontSize = 12.sp,
                            horizontalPadding = 12.dp,
                            verticalPadding = 7.dp,
                        )
                    } else {
                        CcGlassIconBtn(
                            icon = Icons.Rounded.Close,
                            contentDescription = "Close",
                            active = false,
                            onClick = onDismiss,
                        )
                    }
                }
            }

            // Content Area: VerticalPager (Left/Main) + Right-Edge Vertical Page Rail (Folio/iOS style)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                VerticalPager(
                    state = pagerState,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .nestedScroll(swipeConnection),
                    pageSpacing = 18.dp,
                ) { pageIndex ->
                    when (pageIndex) {
                        // PAGE 0: iOS 4-Column Bento Controls Grid
                        0 -> BoxWithConstraints(
                            modifier = Modifier
                                .fillMaxSize()
                                .verticalScroll(rememberScrollState()),
                        ) {
                            val gap = 12.dp
                            val cell = ((maxWidth - gap * 3) / 4f).coerceAtLeast(56.dp)
                            val twoCol = cell * 2 + gap
                            val twoRow = cell * 2 + gap

                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                verticalArrangement = Arrangement.spacedBy(gap),
                            ) {
                                // TOP ROW: Connectivity 2x2 + Now Playing 2x2
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(gap),
                                ) {
                                    // 2x2 Connectivity Cluster
                                    Box(
                                        modifier = Modifier
                                            .size(twoCol, twoRow)
                                            .ccSettleIn(0, open = true, edit = customizeMode)
                                            .clip(RoundedCornerShape(26.dp))
                                            .background(tileBg)
                                            .border(0.7.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(26.dp))
                                            .combinedClickable(
                                                onClick = {},
                                                onLongClick = {
                                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                                    connectivityExpanded = true
                                                },
                                            )
                                            .padding(cell * 0.16f),
                                    ) {
                                        val bubbleSize = cell * 0.70f
                                        Column(
                                            modifier = Modifier.fillMaxSize(),
                                            verticalArrangement = Arrangement.SpaceBetween,
                                        ) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                            ) {
                                                IosRoundToggle(
                                                    icon = Icons.Rounded.AirplanemodeActive,
                                                    on = controls.airplaneOn,
                                                    accent = CcColors.AccentOrange,
                                                    size = bubbleSize,
                                                ) { openSystemIntent(Settings.ACTION_AIRPLANE_MODE_SETTINGS) }
                                                IosRoundToggle(
                                                    icon = Icons.Rounded.SignalCellularAlt,
                                                    on = controls.cellularOn,
                                                    accent = CcColors.AccentGreen,
                                                    size = bubbleSize,
                                                ) {
                                                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                                                        openSystemIntent(Settings.Panel.ACTION_INTERNET_CONNECTIVITY)
                                                    } else {
                                                        openSystemIntent(Settings.ACTION_DATA_ROAMING_SETTINGS)
                                                    }
                                                }
                                            }
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                            ) {
                                                IosRoundToggle(
                                                    icon = Icons.Rounded.Wifi,
                                                    on = controls.wifiOn,
                                                    accent = CcColors.AccentBlue,
                                                    size = bubbleSize,
                                                ) {
                                                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                                                        openSystemIntent(Settings.Panel.ACTION_WIFI)
                                                    } else {
                                                        openSystemIntent(Settings.ACTION_WIFI_SETTINGS)
                                                    }
                                                }
                                                IosRoundToggle(
                                                    icon = Icons.Rounded.Bluetooth,
                                                    on = controls.bluetoothOn,
                                                    accent = CcColors.AccentBlue,
                                                    size = bubbleSize,
                                                ) { onBluetoothClick() }
                                            }
                                        }
                                    }

                                    // 2x2 Now Playing Module
                                    Box(
                                        modifier = Modifier
                                            .size(twoCol, twoRow)
                                            .ccSettleIn(1, open = true, edit = customizeMode)
                                            .clip(RoundedCornerShape(26.dp))
                                            .background(tileBg)
                                            .border(0.7.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(26.dp))
                                            .clickable {
                                                scope.launch { pagerState.animateScrollToPage(1, animationSpec = CcMotion.sheet()) }
                                            }
                                            .padding(cell * 0.16f),
                                    ) {
                                        Column(
                                            modifier = Modifier.fillMaxSize(),
                                            verticalArrangement = Arrangement.SpaceBetween,
                                        ) {
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                Box(
                                                    modifier = Modifier
                                                        .size(cell * 0.54f)
                                                        .clip(RoundedCornerShape(12.dp))
                                                        .background(Color.White.copy(alpha = 0.14f)),
                                                    contentAlignment = Alignment.Center,
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Rounded.MusicNote,
                                                        contentDescription = null,
                                                        tint = Color.White.copy(alpha = 0.78f),
                                                        modifier = Modifier.size(cell * 0.28f),
                                                    )
                                                }
                                                Spacer(Modifier.width(8.dp))
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Text(
                                                        text = "Now Playing",
                                                        color = Color.White,
                                                        fontSize = 12.sp,
                                                        fontWeight = FontWeight.SemiBold,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis,
                                                    )
                                                    Text(
                                                        text = "Vol ${(controls.volume * 100).toInt()}%",
                                                        color = CcColors.SecondaryText,
                                                        fontSize = 10.sp,
                                                        maxLines = 1,
                                                    )
                                                }
                                            }
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically,
                                            ) {
                                                CcMediaTransportBtn(Icons.Rounded.FastRewind, cell * 0.42f, filled = false) {
                                                    dispatchMediaKey(KeyEvent.KEYCODE_MEDIA_PREVIOUS)
                                                }
                                                CcMediaTransportBtn(Icons.Rounded.PlayArrow, cell * 0.50f, filled = true) {
                                                    dispatchMediaKey(KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE)
                                                }
                                                CcMediaTransportBtn(Icons.Rounded.FastForward, cell * 0.42f, filled = false) {
                                                    dispatchMediaKey(KeyEvent.KEYCODE_MEDIA_NEXT)
                                                }
                                            }
                                        }
                                    }
                                }

                                // SECOND CLUSTER: Left (Focus + 2 controls) + Right (Brightness & Volume TallSliders)
                                val firstTwoControls = activeControls.take(2)
                                val remainingControls = activeControls.drop(2)

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(gap),
                                ) {
                                    Column(
                                        modifier = Modifier.width(twoCol),
                                        verticalArrangement = Arrangement.spacedBy(gap),
                                    ) {
                                        // 2x1 Focus + Quick 25m Timer Bar
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(cell)
                                                .ccSettleIn(2, open = true, edit = customizeMode),
                                            horizontalArrangement = Arrangement.spacedBy(gap),
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .fillMaxHeight()
                                                    .clip(RoundedCornerShape(24.dp))
                                                    .background(
                                                        if (settings.focusModeEnabled) CcColors.AccentPurple.copy(alpha = 0.85f)
                                                        else tileBg,
                                                    )
                                                    .border(0.7.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(24.dp))
                                                    .clickable {
                                                        TapticEngine.click(context, hapticsEnabled)
                                                        onToggleFocusMode()
                                                    }
                                                    .padding(horizontal = 10.dp),
                                                contentAlignment = Alignment.CenterStart,
                                            ) {
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                                ) {
                                                    Box(
                                                        modifier = Modifier
                                                            .size(cell * 0.48f)
                                                            .clip(CircleShape)
                                                            .background(
                                                                if (settings.focusModeEnabled) Color.White
                                                                else Color.White.copy(alpha = 0.14f),
                                                            ),
                                                        contentAlignment = Alignment.Center,
                                                    ) {
                                                        Icon(
                                                            imageVector = Icons.Rounded.DarkMode,
                                                            contentDescription = "Focus",
                                                            tint = if (settings.focusModeEnabled) CcColors.AccentPurple else Color.White,
                                                            modifier = Modifier.size(15.dp),
                                                        )
                                                    }
                                                    Text(
                                                        text = if (settings.focusModeEnabled) "Focus On" else "Focus",
                                                        color = Color.White,
                                                        fontSize = 12.sp,
                                                        fontWeight = FontWeight.SemiBold,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis,
                                                    )
                                                }
                                            }
                                            if (settings.ccShowFocus) {
                                                Box(
                                                    modifier = Modifier
                                                        .size(cell)
                                                        .clip(RoundedCornerShape(24.dp))
                                                        .background(
                                                            if (focusTimerRunning) CcColors.AccentOrange.copy(alpha = 0.88f)
                                                            else tileBg,
                                                        )
                                                        .border(0.7.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(24.dp))
                                                        .clickable {
                                                            TapticEngine.click(context, hapticsEnabled)
                                                            onToggleFocusTimer()
                                                        },
                                                    contentAlignment = Alignment.Center,
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Rounded.Timer,
                                                        contentDescription = "25m Timer",
                                                        tint = Color.White,
                                                        modifier = Modifier.size(20.dp),
                                                    )
                                                }
                                            }
                                        }

                                        // First 2 square toggles under Focus
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(gap),
                                        ) {
                                            firstTwoControls.forEachIndexed { idx, ctrl ->
                                                CcEditableSquareTile(
                                                    control = ctrl,
                                                    controls = controls,
                                                    tileBg = tileBg,
                                                    cell = cell,
                                                    settleIndex = 3 + idx,
                                                    editMode = customizeMode,
                                                    onRemove = {
                                                        onUpdate { st -> st.copy(ccControls = st.ccControls.filterNot { it == ctrl.name }) }
                                                    },
                                                    onShiftLeft = {
                                                        onUpdate { st ->
                                                            val list = st.ccControls.toMutableList()
                                                            val i = list.indexOf(ctrl.name)
                                                            if (i > 0) {
                                                                val tmp = list[i - 1]
                                                                list[i - 1] = list[i]
                                                                list[i] = tmp
                                                            }
                                                            st.copy(ccControls = list)
                                                        }
                                                    },
                                                    onRun = {
                                                        controls.executeControl(ctrl, onDismiss, ::openIntent, onOpenSettings)
                                                    },
                                                )
                                            }
                                            repeat(2 - firstTwoControls.size) {
                                                Spacer(Modifier.size(cell))
                                            }
                                        }
                                    }

                                    // Dual Tall Sliders (Brightness + Volume)
                                    if (settings.ccShowSliders && settings.controlCenterStyle != ControlCenterStyle.FOCUS) {
                                        Row(
                                            modifier = Modifier
                                                .width(twoCol)
                                                .height(twoRow)
                                                .ccSettleIn(3, open = true, edit = customizeMode),
                                            horizontalArrangement = Arrangement.spacedBy(gap),
                                        ) {
                                            IosTallSlider(
                                                icon = if (controls.brightness < 0.35f) Icons.Rounded.BrightnessLow else Icons.Rounded.LightMode,
                                                label = "Brightness",
                                                value = controls.brightness,
                                                tileBg = tileBg,
                                                width = cell,
                                                height = twoRow,
                                                onValueChange = { controls.changeBrightness(it) },
                                                onHold = { controls.holdBrightness(it) },
                                                onLongPress = if (customizeMode) null else { { holdCard = "brightness" } },
                                                badge = if (controls.autoBrightnessKnown && !customizeMode) { chipAlpha ->
                                                    Box(
                                                        modifier = Modifier
                                                            .align(Alignment.TopCenter)
                                                            .padding(top = 8.dp)
                                                            .graphicsLayer { alpha = chipAlpha }
                                                            .clip(RoundedCornerShape(50))
                                                            .background(
                                                                if (controls.brightnessAuto) CcColors.AccentGreen
                                                                else CcColors.MenuSurface.copy(alpha = 0.72f),
                                                            )
                                                            .clickable {
                                                                TapticEngine.click(context, hapticsEnabled)
                                                                if (!controls.setBrightnessAuto(!controls.brightnessAuto)) {
                                                                    openIntent(controls.writeSettingsIntent())
                                                                }
                                                            }
                                                            .padding(horizontal = 8.dp, vertical = 3.dp),
                                                        contentAlignment = Alignment.Center,
                                                    ) {
                                                        Text(
                                                            text = "Auto",
                                                            color = if (controls.brightnessAuto) CcColors.MenuSurface else Color.White,
                                                            fontSize = 10.sp,
                                                            fontWeight = FontWeight.SemiBold,
                                                        )
                                                    }
                                                } else null,
                                            )
                                            IosTallSlider(
                                                icon = when {
                                                    controls.volume <= 0.01f -> Icons.AutoMirrored.Rounded.VolumeOff
                                                    controls.volume < 0.5f -> Icons.AutoMirrored.Rounded.VolumeDown
                                                    else -> Icons.AutoMirrored.Rounded.VolumeUp
                                                },
                                                label = "Volume",
                                                value = controls.volume,
                                                tileBg = tileBg,
                                                width = cell,
                                                height = twoRow,
                                                onValueChange = { controls.changeVolume(it) },
                                                onHold = { controls.holdVolume(it) },
                                                onLongPress = if (customizeMode) null else { { holdCard = "volume" } },
                                            )
                                        }
                                    }
                                }

                                // REMAINING CUSTOMIZABLE iOS CONTROLS (4-column rows)
                                remainingControls.chunked(4).forEachIndexed { rIdx, rowItems ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(gap),
                                    ) {
                                        rowItems.forEachIndexed { cIdx, ctrl ->
                                            CcEditableSquareTile(
                                                control = ctrl,
                                                controls = controls,
                                                tileBg = tileBg,
                                                cell = cell,
                                                settleIndex = 5 + rIdx * 4 + cIdx,
                                                editMode = customizeMode,
                                                onRemove = {
                                                    onUpdate { st -> st.copy(ccControls = st.ccControls.filterNot { it == ctrl.name }) }
                                                },
                                                onShiftLeft = {
                                                    onUpdate { st ->
                                                        val list = st.ccControls.toMutableList()
                                                        val i = list.indexOf(ctrl.name)
                                                        if (i > 0) {
                                                            val tmp = list[i - 1]
                                                            list[i - 1] = list[i]
                                                            list[i] = tmp
                                                        }
                                                        st.copy(ccControls = list)
                                                    }
                                                },
                                                onRun = {
                                                    controls.executeControl(ctrl, onDismiss, ::openIntent, onOpenSettings)
                                                },
                                            )
                                        }
                                        repeat(4 - rowItems.size) {
                                            Spacer(Modifier.size(cell))
                                        }
                                    }
                                }



                                // Edit Mode Controls: + Add a Control, Reset, and Edge Swipe Over Apps
                                if (customizeMode) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    ) {
                                        LiquidGlassPillButton(
                                            text = "+ Add a Control",
                                            onClick = { showGallery = true },
                                            emphasized = true,
                                            modifier = Modifier.weight(1f),
                                        )
                                        LiquidGlassPillButton(
                                            text = "Reset Default",
                                            onClick = { onUpdate { it.copy(ccControls = CcControl.DEFAULT_NAMES) } },
                                            modifier = Modifier.weight(1f),
                                        )
                                    }
                                    LiquidGlassGroupCard(cornerRadius = 22.dp) {
                                        Column(
                                            modifier = Modifier.padding(14.dp),
                                            verticalArrangement = Arrangement.spacedBy(10.dp),
                                        ) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            ) {
                                                ControlCenterStyle.entries.forEach { style ->
                                                    LiquidGlassChip(
                                                        label = style.title.substringBefore(" "),
                                                        selected = settings.controlCenterStyle == style,
                                                        onClick = { onUpdate { it.copy(controlCenterStyle = style) } },
                                                    )
                                                }
                                            }
                                            GlassDivider()
                                            SmartFeatureToggleRow(
                                                title = "Dual Tall Sliders",
                                                subtitle = "Brightness & Media Volume bars",
                                                checked = settings.ccShowSliders,
                                                onCheckedChange = { v -> onUpdate { it.copy(ccShowSliders = v) } },
                                            )
                                            GlassDivider()
                                            SmartFeatureToggleRow(
                                                title = "Control Center Over Apps",
                                                subtitle = "Top-right edge swipe handle anywhere (No Root)",
                                                checked = settings.globalControlCenterEdge,
                                                onCheckedChange = { v ->
                                                    if (v && !ScreenLockService.isEnabled()) {
                                                        openSystemIntent(Settings.ACTION_ACCESSIBILITY_SETTINGS)
                                                    }
                                                    onUpdate { it.copy(globalControlCenterEdge = v) }
                                                },
                                            )
                                            GlassDivider()
                                            LiquidGlassPillButton(
                                                text = "Home Designs & Themes",
                                                onClick = onOpenHomeThemes,
                                                modifier = Modifier.fillMaxWidth(),
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        // PAGE 1: iOS Now Playing Dedicated Page
                        1 -> Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .verticalScroll(rememberScrollState()),
                            verticalArrangement = Arrangement.spacedBy(16.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(28.dp))
                                    .background(tileBg)
                                    .border(0.7.dp, Color.White.copy(alpha = 0.16f), RoundedCornerShape(28.dp))
                                    .padding(22.dp),
                            ) {
                                Column(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(18.dp),
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(104.dp)
                                            .clip(RoundedCornerShape(26.dp))
                                            .background(
                                                Brush.linearGradient(
                                                    listOf(CcColors.AccentBlue, CcColors.AccentPurple),
                                                ),
                                            ),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.MusicNote,
                                            contentDescription = null,
                                            tint = Color.White,
                                            modifier = Modifier.size(46.dp),
                                        )
                                    }
                                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                        Text(
                                            text = "Now Playing",
                                            color = Color.White,
                                            fontSize = 18.sp,
                                            fontWeight = FontWeight.Bold,
                                        )
                                        Text(
                                            text = "Media Volume ${(controls.volume * 100).toInt()}%",
                                            color = CcColors.SecondaryText,
                                            fontSize = 12.sp,
                                        )
                                    }
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(24.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        CcMediaTransportBtn(Icons.Rounded.FastRewind, 48.dp, filled = false) {
                                            dispatchMediaKey(KeyEvent.KEYCODE_MEDIA_PREVIOUS)
                                        }
                                        CcMediaTransportBtn(Icons.Rounded.PlayArrow, 58.dp, filled = true) {
                                            dispatchMediaKey(KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE)
                                        }
                                        CcMediaTransportBtn(Icons.Rounded.FastForward, 48.dp, filled = false) {
                                            dispatchMediaKey(KeyEvent.KEYCODE_MEDIA_NEXT)
                                        }
                                    }
                                    // Wide iOS Volume Bar
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(48.dp)
                                            .clip(RoundedCornerShape(24.dp))
                                            .background(Color.White.copy(alpha = 0.14f))
                                            .pointerInput(Unit) {
                                                detectTapGestures { at ->
                                                    controls.changeVolume((at.x / size.width).coerceIn(0f, 1f))
                                                }
                                            }
                                            .pointerInput(Unit) {
                                                detectHorizontalDragGestures { change, _ ->
                                                    change.consume()
                                                    controls.changeVolume((change.position.x / size.width).coerceIn(0f, 1f))
                                                }
                                            },
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .align(Alignment.CenterStart)
                                                .fillMaxHeight()
                                                .fillMaxWidth(controls.volume)
                                                .background(Color.White),
                                        )
                                        Icon(
                                            imageVector = if (controls.volume <= 0.01f) Icons.AutoMirrored.Rounded.VolumeOff else Icons.AutoMirrored.Rounded.VolumeUp,
                                            contentDescription = "Volume",
                                            tint = if (controls.volume > 0.12f) CcColors.MenuSurface else Color.White,
                                            modifier = Modifier
                                                .align(Alignment.CenterStart)
                                                .padding(start = 16.dp)
                                                .size(20.dp),
                                        )
                                        Text(
                                            text = "${(controls.volume * 100).toInt()}%",
                                            color = if (controls.volume > 0.86f) CcColors.MenuSurface else Color.White,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            modifier = Modifier
                                                .align(Alignment.CenterEnd)
                                                .padding(end = 16.dp),
                                        )
                                    }
                                    LiquidGlassPillButton(
                                        text = "Open Audio Mixer",
                                        onClick = { holdCard = "volume" },
                                        modifier = Modifier.fillMaxWidth(),
                                    )
                                }
                            }
                        }

                        // PAGE 2: iOS Connectivity Dedicated Page
                        else -> Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .verticalScroll(rememberScrollState()),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                CcConnectivityTile(
                                    icon = Icons.Rounded.Wifi,
                                    title = "Wi-Fi",
                                    state = if (controls.wifiOn) "Connected" else "Off",
                                    active = controls.wifiOn,
                                    accent = CcColors.AccentBlue,
                                    tileBg = tileBg,
                                    modifier = Modifier.weight(1f),
                                ) {
                                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                                        openSystemIntent(Settings.Panel.ACTION_WIFI)
                                    } else {
                                        openSystemIntent(Settings.ACTION_WIFI_SETTINGS)
                                    }
                                }
                                CcConnectivityTile(
                                    icon = Icons.Rounded.Bluetooth,
                                    title = "Bluetooth",
                                    state = when {
                                        !controls.bluetoothPermissionGranted -> "Allow access"
                                        controls.bluetoothOn -> "On"
                                        else -> "Off"
                                    },
                                    active = controls.bluetoothOn,
                                    accent = CcColors.AccentBlue,
                                    tileBg = tileBg,
                                    modifier = Modifier.weight(1f),
                                ) { onBluetoothClick() }
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                CcConnectivityTile(
                                    icon = Icons.Rounded.SignalCellularAlt,
                                    title = "Cellular Data",
                                    state = if (controls.cellularOn) "On" else "Off",
                                    active = controls.cellularOn,
                                    accent = CcColors.AccentGreen,
                                    tileBg = tileBg,
                                    modifier = Modifier.weight(1f),
                                ) {
                                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                                        openSystemIntent(Settings.Panel.ACTION_INTERNET_CONNECTIVITY)
                                    } else {
                                        openSystemIntent(Settings.ACTION_DATA_ROAMING_SETTINGS)
                                    }
                                }
                                CcConnectivityTile(
                                    icon = Icons.Rounded.AirplanemodeActive,
                                    title = "Airplane Mode",
                                    state = if (controls.airplaneOn) "On" else "Off",
                                    active = controls.airplaneOn,
                                    accent = CcColors.AccentOrange,
                                    tileBg = tileBg,
                                    modifier = Modifier.weight(1f),
                                ) { openSystemIntent(Settings.ACTION_AIRPLANE_MODE_SETTINGS) }
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                CcConnectivityTile(
                                    icon = Icons.Rounded.WifiTethering,
                                    title = "Hotspot",
                                    state = "Settings",
                                    active = false,
                                    accent = CcColors.AccentGreen,
                                    tileBg = tileBg,
                                    modifier = Modifier.weight(1f),
                                ) { controls.executeControl(CcControl.HOTSPOT, onDismiss, ::openIntent, onOpenSettings) }
                                CcConnectivityTile(
                                    icon = Icons.Rounded.VpnLock,
                                    title = "VPN",
                                    state = "Settings",
                                    active = false,
                                    accent = CcColors.AccentBlue,
                                    tileBg = tileBg,
                                    modifier = Modifier.weight(1f),
                                ) { controls.executeControl(CcControl.VPN, onDismiss, ::openIntent, onOpenSettings) }
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                CcConnectivityTile(
                                    icon = Icons.Rounded.LocationOn,
                                    title = "Location",
                                    state = "Settings",
                                    active = false,
                                    accent = CcColors.AccentGreen,
                                    tileBg = tileBg,
                                    modifier = Modifier.weight(1f),
                                ) { controls.executeControl(CcControl.LOCATION, onDismiss, ::openIntent, onOpenSettings) }
                                CcConnectivityTile(
                                    icon = Icons.Rounded.Cast,
                                    title = "Screen Cast",
                                    state = "Mirror",
                                    active = false,
                                    accent = CcColors.AccentBlue,
                                    tileBg = tileBg,
                                    modifier = Modifier.weight(1f),
                                ) { controls.executeControl(CcControl.CAST, onDismiss, ::openIntent, onOpenSettings) }
                            }
                        }
                    }
                }

                // Right-Edge Vertical Page Indicator Rail (Folio/iOS 26 signature)
                Column(
                    modifier = Modifier
                        .align(Alignment.CenterVertically)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.08f))
                        .padding(vertical = 8.dp, horizontal = 4.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    val railIcons = listOf(
                        Icons.Rounded.GridView to "Controls",
                        Icons.Rounded.MusicNote to "Music",
                        Icons.Rounded.CellTower to "Network",
                    )
                    railIcons.forEachIndexed { idx, (icon, desc) ->
                        val selected = pagerState.currentPage == idx
                        Box(
                            modifier = Modifier
                                .size(28.dp)
                                .clip(CircleShape)
                                .background(
                                    if (selected) Color.White.copy(alpha = 0.28f)
                                    else Color.Transparent,
                                )
                                .clickable {
                                    TapticEngine.click(context, hapticsEnabled)
                                    scope.launch { pagerState.animateScrollToPage(idx, animationSpec = CcMotion.sheet()) }
                                },
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = icon,
                                contentDescription = desc,
                                tint = if (selected) Color.White else Color.White.copy(alpha = 0.45f),
                                modifier = Modifier.size(16.dp),
                            )
                        }
                    }
                }
            }
        }

        // Long-pressed Connectivity Expanded Card
        if (connectivityExpanded) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.56f))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = { connectivityExpanded = false },
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth(0.86f)
                        .clip(RoundedCornerShape(30.dp))
                        .background(CcColors.MenuSurface.copy(alpha = 0.96f))
                        .border(0.8.dp, Color.White.copy(alpha = 0.18f), RoundedCornerShape(30.dp))
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = {},
                        )
                        .padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Text("Connectivity", color = Color.White, fontSize = 17.sp, fontWeight = FontWeight.SemiBold)
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        CcConnectivityTile(Icons.Rounded.AirplanemodeActive, "Airplane", if (controls.airplaneOn) "On" else "Off", controls.airplaneOn, CcColors.AccentOrange, Color.White.copy(alpha = 0.10f), Modifier.weight(1f)) {
                            openSystemIntent(Settings.ACTION_AIRPLANE_MODE_SETTINGS)
                        }
                        CcConnectivityTile(Icons.Rounded.SignalCellularAlt, "Cellular", if (controls.cellularOn) "On" else "Off", controls.cellularOn, CcColors.AccentGreen, Color.White.copy(alpha = 0.10f), Modifier.weight(1f)) {
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) openSystemIntent(Settings.Panel.ACTION_INTERNET_CONNECTIVITY)
                            else openSystemIntent(Settings.ACTION_DATA_ROAMING_SETTINGS)
                        }
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        CcConnectivityTile(Icons.Rounded.Wifi, "Wi-Fi", if (controls.wifiOn) "Connected" else "Off", controls.wifiOn, CcColors.AccentBlue, Color.White.copy(alpha = 0.10f), Modifier.weight(1f)) {
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) openSystemIntent(Settings.Panel.ACTION_WIFI)
                            else openSystemIntent(Settings.ACTION_WIFI_SETTINGS)
                        }
                        CcConnectivityTile(
                            Icons.Rounded.Bluetooth,
                            "Bluetooth",
                            when {
                                !controls.bluetoothPermissionGranted -> "Allow access"
                                controls.bluetoothOn -> "On"
                                else -> "Off"
                            },
                            controls.bluetoothOn,
                            CcColors.AccentBlue,
                            Color.White.copy(alpha = 0.10f),
                            Modifier.weight(1f),
                        ) {
                            onBluetoothClick()
                        }
                    }
                }
            }
        }

        if (showGallery) {
            IosControlGallerySheet(
                activeNames = activeControls.map { it.name },
                onAdd = { ctrl ->
                    TapticEngine.click(context, hapticsEnabled)
                    onUpdate { st ->
                        if (ctrl.name in st.ccControls) st
                        else st.copy(ccControls = st.ccControls + ctrl.name)
                    }
                },
                onDismiss = { showGallery = false },
            )
        }

        holdCard?.let { kind ->
            IosHoldDetailDialog(
                holdType = kind,
                controls = controls,
                onOpenIntent = { openIntent(it) },
                onDismiss = { holdCard = null },
            )
        }
    }
}

@Composable
private fun CcGlassIconBtn(
    icon: ImageVector,
    contentDescription: String,
    active: Boolean,
    onClick: () -> Unit,
) {
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    Box(
        modifier = Modifier
            .size(36.dp)
            .ccPress(pressed)
            .clip(CircleShape)
            .background(if (active) Color.White else Color.White.copy(alpha = 0.15f))
            .clickable(interactionSource = source, indication = null, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = if (active) CcColors.MenuSurface else Color.White,
            modifier = Modifier.size(18.dp),
        )
    }
}

@Composable
private fun CcMediaTransportBtn(
    icon: ImageVector,
    size: Dp,
    filled: Boolean,
    onClick: () -> Unit,
) {
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    Box(
        modifier = Modifier
            .size(size)
            .ccPress(pressed)
            .clip(CircleShape)
            .background(if (filled) Color.White else Color.Transparent)
            .clickable(interactionSource = source, indication = null, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (filled) Color.Black else Color.White,
            modifier = Modifier.size(size * 0.56f),
        )
    }
}

@Composable
private fun CcEditableSquareTile(
    control: CcControl,
    controls: FetchedDeviceControls,
    tileBg: Color,
    cell: Dp,
    settleIndex: Int,
    editMode: Boolean,
    onRemove: () -> Unit,
    onShiftLeft: () -> Unit,
    onRun: () -> Unit,
) {
    val isActive = controls.isControlActive(control)
    val caption = controls.controlCaption(control)
    val icon = controls.controlIcon(control)
    Box(
        modifier = Modifier
            .size(cell)
            .ccSettleIn(settleIndex, open = true, edit = editMode)
            .ccJiggle(editMode, phaseOffset = settleIndex),
    ) {
        IosSquareToggle(
            icon = icon,
            label = control.title,
            on = isActive,
            accent = control.accent,
            tileBg = tileBg,
            size = cell,
            caption = caption,
            onClick = {
                if (editMode) onShiftLeft() else onRun()
            },
        )
        if (editMode) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(2.dp)
                    .size(20.dp)
                    .clip(CircleShape)
                    .background(CcColors.AccentRed)
                    .clickable(onClick = onRemove),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = "−",
                    color = Color.White,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                )
            }
        }
    }
}

@Composable
private fun CcConnectivityTile(
    icon: ImageVector,
    title: String,
    state: String,
    active: Boolean,
    accent: Color,
    tileBg: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    Column(
        modifier = modifier
            .heightIn(min = 92.dp)
            .ccPress(pressed)
            .clip(RoundedCornerShape(22.dp))
            .background(tileBg)
            .border(0.7.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(22.dp))
            .clickable(interactionSource = source, indication = null, onClick = onClick)
            .padding(14.dp),
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        IosRoundToggle(icon = icon, on = active, accent = accent, size = 38.dp, onClick = onClick)
        Column(Modifier.padding(top = 8.dp)) {
            Text(title, color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(state, color = CcColors.SecondaryText, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
private fun HeaderCircleIcon(
    icon: String,
    active: Boolean,
    onClick: () -> Unit,
) {
    Box(
        modifier = Modifier
            .size(32.dp)
            .clip(CircleShape)
            .background(if (active) Color(0xFF4BA3FF).copy(alpha = 0.55f) else Color.White.copy(alpha = 0.14f))
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Text(text = icon, color = Color.White, fontSize = 13.sp)
    }
}

@Composable
private fun QuickStripCircle(
    icon: String,
    active: Boolean,
    onClick: () -> Unit,
) {
    Box(
        modifier = Modifier
            .size(40.dp)
            .clip(CircleShape)
            .background(if (active) Color.White.copy(alpha = 0.88f) else Color.White.copy(alpha = 0.13f))
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = icon,
            color = if (active) Color(0xFF0E1320) else Color.White,
            fontSize = 16.sp,
        )
    }
}

@Composable
private fun VerticalGlassSlider(
    icon: String,
    fraction: Float,
    onFractionChange: (Float) -> Unit,
) {
    val clamped = fraction.coerceIn(0.05f, 1f)
    Box(
        modifier = Modifier
            .width(52.dp)
            .fillMaxHeight()
            .clip(RoundedCornerShape(26.dp))
            .background(Color.White.copy(alpha = 0.14f))
            .border(1.dp, Color.White.copy(alpha = 0.22f), RoundedCornerShape(26.dp))
            .pointerInput(Unit) {
                detectVerticalDragGestures { change, _ ->
                    change.consume()
                    val f = (1f - (change.position.y / size.height.toFloat())).coerceIn(0.05f, 1f)
                    onFractionChange(f)
                }
            }
            .pointerInput(Unit) {
                detectTapGestures { offset ->
                    val f = (1f - (offset.y / size.height.toFloat())).coerceIn(0.05f, 1f)
                    onFractionChange(f)
                }
            },
        contentAlignment = Alignment.BottomCenter,
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(clamped)
                .background(
                    Brush.verticalGradient(
                        listOf(Color.White.copy(alpha = 0.92f), Color(0xFFB5D8FF).copy(alpha = 0.82f)),
                    ),
                ),
        )
        Text(
            text = icon,
            color = if (clamped > 0.25f) Color(0xFF101828) else Color.White,
            fontSize = 16.sp,
            modifier = Modifier.padding(bottom = 12.dp),
        )
    }
}

@Composable
private fun ControlTile(
    icon: String,
    label: String,
    active: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val bg by animateColorAsState(
        targetValue = if (active) Color(0xFF4BA3FF).copy(alpha = 0.45f) else Color.White.copy(alpha = 0.11f),
        label = "ccTileBg",
    )
    LiquidGlassBox(
        modifier = modifier
            .height(56.dp)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClick,
            ),
        cornerRadius = 16.dp,
        shape = RoundedCornerShape(16.dp),
        enableRefraction = false,
        skipBackdropRedraw = true,
        surfaceTint = bg,
        borderAlphaScale = if (active) 1.5f else 1.0f,
        contentAlignment = Alignment.Center,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(text = icon, fontSize = 15.sp, color = Color.White)
            Spacer(Modifier.height(2.dp))
            Text(
                text = label,
                fontSize = 10.sp,
                color = Color.White.copy(alpha = 0.88f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun GlassSliderBar(
    fraction: Float,
    onFractionChange: (Float) -> Unit,
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(30.dp)
            .clip(RoundedCornerShape(15.dp))
            .background(Color.White.copy(alpha = 0.14f))
            .pointerInput(Unit) {
                detectTapGestures { offset ->
                    val next = (offset.x / size.width.toFloat()).coerceIn(0f, 1f)
                    onFractionChange(next)
                }
            }
            .pointerInput(Unit) {
                detectHorizontalDragGestures { change, _ ->
                    change.consume()
                    val next = (change.position.x / size.width.toFloat()).coerceIn(0f, 1f)
                    onFractionChange(next)
                }
            },
        contentAlignment = Alignment.CenterStart,
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth(fraction.coerceIn(0.06f, 1f))
                .fillMaxHeight()
                .clip(RoundedCornerShape(15.dp))
                .background(
                    Brush.horizontalGradient(
                        listOf(
                            Color.White.copy(alpha = 0.72f),
                            Color.White.copy(alpha = 0.92f),
                        ),
                    ),
                ),
        )
    }
}

@Composable
fun HomeThemesSheet(
    settings: LauncherSettings,
    onUpdate: ((LauncherSettings) -> LauncherSettings) -> Unit,
    onDismiss: () -> Unit,
) {
    Box(Modifier.fillMaxSize()) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.34f))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onDismiss,
                ),
        )
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 14.dp, vertical = 20.dp),
        ) {
            GlassSurface(Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 600.dp)
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 14.dp, vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 6.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "Home Design Studio",
                            color = Color.White,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.SemiBold,
                        )
                        LiquidGlassPillButton(
                            text = "Done",
                            onClick = onDismiss,
                            emphasized = true,
                            fontSize = 12.sp,
                            horizontalPadding = 15.dp,
                            verticalPadding = 7.dp,
                        )
                    }

                    // One-Tap Custom Home Screen Presets
                    LiquidGlassGroupCard {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Text(
                                text = "One-Tap Home Layouts",
                                color = Color.White.copy(alpha = 0.88f),
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold,
                            )
                            PresetRow(
                                title = "iOS 27 (Titanium Glass)",
                                subtitle = "4×5 · Warm Liquid Glass · 3D Squircle Icons · Frosted Dock",
                                onClick = {
                                    onUpdate {
                                        it.copy(
                                            gridColumns = 4,
                                            gridRows = 5,
                                            dockSlots = 4,
                                            iconScale = 1.04f,
                                            showHomeLabels = true,
                                            showClockWidget = false,
                                            showSearchPill = true,
                                            showDynamicPill = false,
                                            blurWallpaper = false,
                                            customWallpaperPath = null,
                                            wallpaperStyle = WallpaperStyle.IOS_27_TITANIUM,
                                            glassTheme = GlassThemeStyle.IOS_27,
                                            iconShape = IconShapeStyle.SQUIRCLE,
                                            iconPackStyle = IconPackStyle.IOS_27,
                                            liquidMonochromeIcons = false,
                                        )
                                    }
                                },
                            )
                            GlassDivider()
                            PresetRow(
                                title = "iOS 26 Liquid Glass",
                                subtitle = "5×4 · Clear Glass · Clock & Search Pill",
                                onClick = {
                                    onUpdate {
                                        it.copy(
                                            gridColumns = 5,
                                            gridRows = 4,
                                            dockSlots = 4,
                                            iconScale = 1.0f,
                                            showHomeLabels = false,
                                            showClockWidget = true,
                                            showSearchPill = true,
                                            showDynamicPill = true,
                                            glassTheme = GlassThemeStyle.CLEAR,
                                            iconShape = IconShapeStyle.SQUIRCLE,
                                            iconPackStyle = IconPackStyle.LIQUID_GLASS,
                                            liquidMonochromeIcons = false,
                                        )
                                    }
                                },
                            )
                            GlassDivider()
                            PresetRow(
                                title = "iOS 27 Spatial Pro",
                                subtitle = "5×5 · XL Icons · Frosted Ice · Blurred Wall",
                                onClick = {
                                    onUpdate {
                                        it.copy(
                                            gridColumns = 5,
                                            gridRows = 5,
                                            dockSlots = 5,
                                            iconScale = 1.26f,
                                            showHomeLabels = false,
                                            showClockWidget = true,
                                            showSearchPill = true,
                                            showDynamicPill = true,
                                            blurWallpaper = true,
                                            wallpaperBlurLevel = 1.0f,
                                            glassTheme = GlassThemeStyle.FROSTED_ICE,
                                            iconShape = IconShapeStyle.ROUNDED,
                                            iconPackStyle = IconPackStyle.LIQUID_GLASS,
                                            liquidMonochromeIcons = false,
                                        )
                                    }
                                },
                            )
                            GlassDivider()
                            PresetRow(
                                title = "Monolith Minimal",
                                subtitle = "4×4 · Smoked Dark · Clean No-Label Grid",
                                onClick = {
                                    onUpdate {
                                        it.copy(
                                            gridColumns = 4,
                                            gridRows = 4,
                                            dockSlots = 3,
                                            iconScale = 1.14f,
                                            showHomeLabels = false,
                                            showClockWidget = false,
                                            showSearchPill = false,
                                            showDynamicPill = true,
                                            blurWallpaper = false,
                                            wallpaperStyle = WallpaperStyle.MONOLITH,
                                            glassTheme = GlassThemeStyle.SMOKED,
                                            iconShape = IconShapeStyle.SQUIRCLE,
                                        )
                                    }
                                },
                            )
                            GlassDivider()
                            PresetRow(
                                title = "Bento Focus",
                                subtitle = "4×5 · Aurora Tint · App Labels On",
                                onClick = {
                                    onUpdate {
                                        it.copy(
                                            gridColumns = 4,
                                            gridRows = 5,
                                            dockSlots = 4,
                                            iconScale = 1.0f,
                                            showHomeLabels = true,
                                            showClockWidget = true,
                                            showSearchPill = false,
                                            showDynamicPill = true,
                                            blurWallpaper = true,
                                            wallpaperBlurLevel = 0.55f,
                                            glassTheme = GlassThemeStyle.AURORA,
                                            iconShape = IconShapeStyle.SOFT_BOX,
                                        )
                                    }
                                },
                            )
                            GlassDivider()
                            PresetRow(
                                title = "iOS Dark / Black",
                                subtitle = "OLED Black Icons · AMOLED Glass · Dark Mode",
                                onClick = {
                                    onUpdate {
                                        it.copy(
                                            gridColumns = 5,
                                            gridRows = 4,
                                            dockSlots = 4,
                                            iconScale = 1.14f,
                                            showHomeLabels = false,
                                            showClockWidget = true,
                                            showSearchPill = true,
                                            showDynamicPill = true,
                                            blurWallpaper = false,
                                            wallpaperStyle = WallpaperStyle.OLED_BLACK,
                                            glassTheme = GlassThemeStyle.AMOLED_BLACK,
                                            iconShape = IconShapeStyle.SQUIRCLE,
                                            iconPackStyle = IconPackStyle.DARK_BLACK,
                                            liquidMonochromeIcons = false,
                                        )
                                    }
                                },
                            )
                            GlassDivider()
                            PresetRow(
                                title = "Nothing OS",
                                subtitle = "High-Contrast Mono · Circle · Minimal Pitch Black",
                                onClick = {
                                    onUpdate {
                                        it.copy(
                                            gridColumns = 4,
                                            gridRows = 5,
                                            dockSlots = 4,
                                            iconScale = 1.14f,
                                            showHomeLabels = false,
                                            showClockWidget = true,
                                            showSearchPill = false,
                                            showDynamicPill = true,
                                            blurWallpaper = false,
                                            wallpaperStyle = WallpaperStyle.OLED_BLACK,
                                            glassTheme = GlassThemeStyle.AMOLED_BLACK,
                                            iconShape = IconShapeStyle.CIRCLE,
                                            iconPackStyle = IconPackStyle.NOTHING_OS,
                                            liquidMonochromeIcons = true,
                                        )
                                    }
                                },
                            )
                            GlassDivider()
                            PresetRow(
                                title = "Pixel Material",
                                subtitle = "Tonal Pastel · Circle Icons · Labels On",
                                onClick = {
                                    onUpdate {
                                        it.copy(
                                            gridColumns = 5,
                                            gridRows = 5,
                                            dockSlots = 5,
                                            iconScale = 1.0f,
                                            showHomeLabels = true,
                                            showClockWidget = true,
                                            showSearchPill = true,
                                            showDynamicPill = false,
                                            blurWallpaper = false,
                                            wallpaperStyle = WallpaperStyle.MIDNIGHT,
                                            glassTheme = GlassThemeStyle.FROSTED_ICE,
                                            iconShape = IconShapeStyle.CIRCLE,
                                            iconPackStyle = IconPackStyle.PIXEL_TONAL,
                                            liquidMonochromeIcons = false,
                                        )
                                    }
                                },
                            )
                            GlassDivider()
                            PresetRow(
                                title = "One UI Clean",
                                subtitle = "4×5 · Vibrant Classic Icons · Rounded",
                                onClick = {
                                    onUpdate {
                                        it.copy(
                                            gridColumns = 4,
                                            gridRows = 5,
                                            dockSlots = 4,
                                            iconScale = 1.14f,
                                            showHomeLabels = true,
                                            showClockWidget = true,
                                            showSearchPill = false,
                                            showDynamicPill = false,
                                            blurWallpaper = false,
                                            glassTheme = GlassThemeStyle.CLEAR,
                                            iconShape = IconShapeStyle.ROUNDED,
                                            iconPackStyle = IconPackStyle.CLASSIC_COLOR,
                                            liquidMonochromeIcons = false,
                                        )
                                    }
                                },
                            )
                            GlassDivider()
                            PresetRow(
                                title = "Ultra Clean Zen",
                                subtitle = "4×4 · Circle Icons · Pure Sharp Backdrop",
                                onClick = {
                                    onUpdate {
                                        it.copy(
                                            gridColumns = 4,
                                            gridRows = 4,
                                            dockSlots = 3,
                                            iconScale = 1.26f,
                                            showHomeLabels = false,
                                            showClockWidget = false,
                                            showSearchPill = false,
                                            showDynamicPill = false,
                                            blurWallpaper = false,
                                            glassTheme = GlassThemeStyle.CLEAR,
                                            iconShape = IconShapeStyle.CIRCLE,
                                            iconPackStyle = IconPackStyle.LIQUID_GLASS,
                                            liquidMonochromeIcons = false,
                                        )
                                    }
                                },
                            )
                        }
                    }

                    // OS & Icon Pack Style
                    LiquidGlassGroupCard {
                        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = "OS & Icon Style",
                                color = Color.White.copy(alpha = 0.90f),
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold,
                            )
                            IconPackStyle.entries.chunked(3).forEach { rowItems ->
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    rowItems.forEach { pack ->
                                        LiquidGlassChip(
                                            label = pack.title,
                                            selected = settings.iconPackStyle == pack,
                                            onClick = {
                                                onUpdate {
                                                    it.copy(
                                                        iconPackStyle = pack,
                                                        liquidMonochromeIcons = pack == IconPackStyle.LIQUID_MONOCHROME || pack == IconPackStyle.NOTHING_OS,
                                                        autoDayNightTheme = false,
                                                    )
                                                }
                                            },
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Glass Theme Style
                    LiquidGlassGroupCard {
                        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = "Glass & Surface Theme",
                                color = Color.White.copy(alpha = 0.90f),
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold,
                            )
                            GlassThemeStyle.entries.chunked(3).forEach { rowItems ->
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    rowItems.forEach { theme ->
                                        LiquidGlassChip(
                                            label = theme.title,
                                            selected = settings.glassTheme == theme,
                                            onClick = { onUpdate { it.copy(glassTheme = theme, autoDayNightTheme = false) } },
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Icon Shape Style
                    LiquidGlassGroupCard {
                        Column(Modifier.padding(16.dp)) {
                            Text(
                                text = "Icon Geometry",
                                color = Color.White.copy(alpha = 0.90f),
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold,
                            )
                            Spacer(Modifier.height(10.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                IconShapeStyle.entries.forEach { shape ->
                                    LiquidGlassChip(
                                        label = shape.title,
                                        selected = settings.iconShape == shape,
                                        onClick = { onUpdate { it.copy(iconShape = shape) } },
                                    )
                                }
                            }
                        }
                    }

                    // Smart Daily Experience Toggles (Zero Battery Drain)
                    LiquidGlassGroupCard {
                        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text(
                                text = "Smart & Spatial Experience",
                                color = Color.White.copy(alpha = 0.90f),
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold,
                            )
                            SmartFeatureToggleRow(
                                title = "4-Card Widget Stack",
                                subtitle = "Swipe clock for To-Do, Media & Device Hub",
                                checked = settings.widgetStackEnabled,
                                onCheckedChange = { v -> onUpdate { it.copy(widgetStackEnabled = v) } },
                            )
                            GlassDivider()
                            SmartFeatureToggleRow(
                                title = "Auto Day / Night Shift",
                                subtitle = "AMOLED Black & Dark icons after 10 PM",
                                checked = settings.autoDayNightTheme,
                                onCheckedChange = { v -> onUpdate { it.copy(autoDayNightTheme = v) } },
                            )
                            GlassDivider()
                            SmartFeatureToggleRow(
                                title = "3D Spatial Parallax",
                                subtitle = "Subtle tilt depth (pauses when screen off)",
                                checked = settings.spatialParallax,
                                onCheckedChange = { v -> onUpdate { it.copy(spatialParallax = v) } },
                            )
                            GlassDivider()
                            Text(
                                text = "Clock Typography",
                                color = Color.White.copy(alpha = 0.85f),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium,
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                ClockStyle.entries.forEach { cs ->
                                    LiquidGlassChip(
                                        label = cs.title,
                                        selected = settings.clockStyle == cs,
                                        onClick = { onUpdate { it.copy(clockStyle = cs) } },
                                    )
                                }
                            }
                            GlassDivider()
                            SmartFeatureToggleRow(
                                title = "Touch Light Ripple",
                                subtitle = "Liquid specular glow under finger taps",
                                checked = settings.touchRippleEnabled,
                                onCheckedChange = { v -> onUpdate { it.copy(touchRippleEnabled = v) } },
                            )
                            GlassDivider()
                            SmartFeatureToggleRow(
                                title = "Micro-Haptics",
                                subtitle = "Crisp tactile feedback on swipes & toggles",
                                checked = settings.hapticsEnabled,
                                onCheckedChange = { v -> onUpdate { it.copy(hapticsEnabled = v) } },
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SmartFeatureToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
            Text(text = title, color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Medium)
            Text(text = subtitle, color = Color.White.copy(alpha = 0.56f), fontSize = 11.sp)
        }
        LiquidGlassToggle(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
private fun PresetRow(
    title: String,
    subtitle: String,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(
                text = title,
                color = Color.White,
                fontSize = 14.sp,
                fontWeight = FontWeight.Medium,
            )
            Text(
                text = subtitle,
                color = Color.White.copy(alpha = 0.58f),
                fontSize = 11.sp,
            )
        }
        LiquidGlassPillButton(
            text = "Apply",
            onClick = onClick,
            fontSize = 11.sp,
            horizontalPadding = 12.dp,
            verticalPadding = 5.dp,
        )
    }
}
