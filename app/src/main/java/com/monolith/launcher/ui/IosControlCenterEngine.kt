package com.monolith.launcher.ui

import android.Manifest
import android.app.NotificationManager
import android.bluetooth.BluetoothManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.res.Configuration
import android.database.ContentObserver
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.media.AudioManager
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.PowerManager
import android.provider.AlarmClock
import android.provider.MediaStore
import android.provider.Settings
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeDown
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.BatterySaver
import androidx.compose.material.icons.rounded.Brightness6
import androidx.compose.material.icons.rounded.BrightnessAuto
import androidx.compose.material.icons.rounded.BrightnessLow
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Cast
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.FlashlightOn
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.NotificationsOff
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.ScreenLockRotation
import androidx.compose.material.icons.rounded.Screenshot
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.Vibration
import androidx.compose.material.icons.rounded.VpnLock
import androidx.compose.material.icons.rounded.WifiTethering
import androidx.compose.material3.Icon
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.monolith.launcher.ScreenLockService
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Folio-derived iOS Control Center motion, glass tokens, vector controls,
 * live Android system bridge, tall spring sliders, and swipe-away physics.
 */
object CcMotion {
    fun <T> settle(): androidx.compose.animation.core.SpringSpec<T> =
        spring(dampingRatio = 0.86f, stiffness = 420f)

    fun <T> quick(): androidx.compose.animation.core.SpringSpec<T> =
        spring(dampingRatio = 0.80f, stiffness = 700f)

    fun <T> firm(): androidx.compose.animation.core.SpringSpec<T> =
        spring(dampingRatio = 1.00f, stiffness = 700f)

    fun <T> sheet(): androidx.compose.animation.core.SpringSpec<T> =
        spring(dampingRatio = 0.90f, stiffness = 380f)

    fun <T> snap(): androidx.compose.animation.core.SpringSpec<T> =
        spring(dampingRatio = 1.00f, stiffness = 1500f)
}

object CcColors {
    val AccentBlue = Color(0xFF0A84FF)
    val AccentGreen = Color(0xFF30D158)
    val AccentOrange = Color(0xFFFF9F0A)
    val AccentRed = Color(0xFFFF453A)
    val AccentPurple = Color(0xFFBF5AF2)
    val AccentCyan = Color(0xFF64D2FF)
    val AccentYellow = Color(0xFFFFD60A)
    val MenuSurface = Color(0xFF141824)
    val TileClear = Color(0xFF1A1E2C).copy(alpha = 0.62f)
    val TileFrosted = Color(0xFF23293B).copy(alpha = 0.72f)
    val TileSmoked = Color(0xFF10131C).copy(alpha = 0.84f)
    val ToggleOff = Color.White.copy(alpha = 0.16f)
    val SecondaryText = Color.White.copy(alpha = 0.64f)
}

enum class CcControl(
    val title: String,
    val vectorIcon: ImageVector,
    val group: String,
    val accent: Color,
) {
    FLASHLIGHT("Flashlight", Icons.Rounded.FlashlightOn, "Tools", CcColors.AccentYellow),
    ROTATION("Rotation Lock", Icons.Rounded.ScreenLockRotation, "Display", CcColors.AccentRed),
    DND("Do Not Disturb", Icons.Rounded.DarkMode, "Display", CcColors.AccentPurple),
    SOUND_MODE("Sound Mode", Icons.Rounded.NotificationsActive, "Display", CcColors.AccentRed),
    BATTERY_SAVER("Low Power", Icons.Rounded.BatterySaver, "Display", CcColors.AccentOrange),
    SCREEN_TIMEOUT("Auto-Lock", Icons.Rounded.Schedule, "Display", CcColors.AccentCyan),
    CAMERA("Camera", Icons.Rounded.CameraAlt, "Tools", Color.White),
    CALCULATOR("Calculator", Icons.Rounded.Calculate, "Tools", Color.White),
    TIMER("Timer", Icons.Rounded.Timer, "Tools", CcColors.AccentOrange),
    ALARM("Alarm", Icons.Rounded.Alarm, "Tools", CcColors.AccentOrange),
    SCREENSHOT("Screenshot", Icons.Rounded.Screenshot, "Tools", Color.White),
    LOCK("Lock Screen", Icons.Rounded.Lock, "Security", Color.White),
    HOTSPOT("Hotspot", Icons.Rounded.WifiTethering, "Connectivity", CcColors.AccentGreen),
    CAST("Screen Cast", Icons.Rounded.Cast, "Connectivity", CcColors.AccentBlue),
    LOCATION("Location", Icons.Rounded.LocationOn, "Connectivity", CcColors.AccentGreen),
    VPN("VPN", Icons.Rounded.VpnLock, "Connectivity", CcColors.AccentBlue),
    DISPLAY("Display", Icons.Rounded.Brightness6, "Display", Color.White),
    SETTINGS("Settings", Icons.Rounded.Settings, "System", Color.White),
    ;

    companion object {
        val DEFAULT_NAMES: List<String> = listOf(
            FLASHLIGHT.name,
            ROTATION.name,
            DND.name,
            SOUND_MODE.name,
            CAMERA.name,
            CALCULATOR.name,
        )
    }
}

class PanelPull {
    var offset by mutableFloatStateOf(0f)
        private set
    private var springBack: Job? = null

    fun reset() {
        springBack?.cancel()
        offset = 0f
    }

    fun drag(dy: Float) {
        springBack?.cancel()
        offset = (offset + dy).coerceAtMost(0f)
    }

    fun release(
        scope: CoroutineScope,
        velocityY: Float,
        thresholdPx: Float,
        flickPx: Float,
        goBack: () -> Boolean,
        close: () -> Unit,
    ) {
        if (offset >= 0f) return
        if ((offset <= -thresholdPx || velocityY <= -flickPx) && !goBack()) {
            close()
            return
        }
        springBack?.cancel()
        springBack = scope.launch {
            androidx.compose.animation.core.animate(
                initialValue = offset,
                targetValue = 0f,
                animationSpec = CcMotion.firm(),
            ) { v, _ -> offset = v }
        }
    }

    companion object {
        fun fade(offsetPx: Float, heightPx: Float): Float =
            if (heightPx <= 0f) 1f else (1f + offsetPx / (heightPx * 0.9f)).coerceIn(0.15f, 1f)
    }
}

class CcSwipeAwayConnection(
    private val pull: PanelPull,
    private val scope: CoroutineScope,
    private val onFirstPage: () -> Boolean,
    private val editing: () -> Boolean,
    private val thresholdPx: () -> Float,
    private val flickPx: () -> Float,
    private val close: () -> Unit,
    private val tick: () -> Unit,
) : NestedScrollConnection {
    private var startedOnFirst = false
    private var gestureActive = false
    private var pastClose = false

    override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
        if (source != NestedScrollSource.UserInput) return Offset.Zero
        if (!gestureActive) {
            gestureActive = true
            startedOnFirst = onFirstPage()
        }
        if (pull.offset < 0f && available.y > 0f) {
            val used = minOf(available.y, -pull.offset)
            pull.drag(used)
            return Offset(0f, used)
        }
        return Offset.Zero
    }

    override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset {
        if (!editing() && startedOnFirst && onFirstPage() && available.y < 0f && source == NestedScrollSource.UserInput) {
            pull.drag(available.y)
            val past = pull.offset < -thresholdPx()
            if (past != pastClose) {
                pastClose = past
                tick()
            }
            return Offset(0f, available.y)
        }
        return Offset.Zero
    }

    override suspend fun onPreFling(available: Velocity): Velocity {
        gestureActive = false
        pastClose = false
        if (pull.offset >= 0f) return Velocity.Zero
        pull.release(scope, available.y, thresholdPx(), flickPx(), goBack = { false }, close = close)
        return available
    }
}

@Composable
fun Modifier.ccPress(pressed: Boolean): Modifier {
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.94f else 1f,
        animationSpec = CcMotion.quick(),
        label = "ccPressScale",
    )
    val alpha by animateFloatAsState(
        targetValue = if (pressed) 0.88f else 1f,
        animationSpec = CcMotion.quick(),
        label = "ccPressAlpha",
    )
    return graphicsLayer {
        scaleX = scale
        scaleY = scale
        this.alpha = alpha
    }
}

@Composable
fun Modifier.ccSettleIn(index: Int, open: Boolean, edit: Boolean): Modifier {
    if (index < 0 || edit) return this
    val progress = remember { Animatable(0f) }
    LaunchedEffect(open) {
        if (!open) return@LaunchedEffect
        progress.snapTo(0f)
        delay(index.coerceAtMost(7) * 6L)
        progress.animateTo(1f, CcMotion.quick())
    }
    val density = LocalDensity.current.density
    return graphicsLayer {
        val p = progress.value.coerceIn(0f, 1f)
        alpha = p
        val s = 0.92f + 0.08f * p
        scaleX = s
        scaleY = s
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val radius = 6f * (1f - p) * density
            renderEffect = if (radius >= 0.5f) BlurEffect(radius, radius, TileMode.Decal) else null
        }
    }
}

@Composable
fun Modifier.ccJiggle(active: Boolean, phaseOffset: Int = 0): Modifier {
    if (!active) return this
    val inf = rememberInfiniteTransition(label = "jiggle")
    val angle by inf.animateFloat(
        initialValue = -1.35f,
        targetValue = 1.35f,
        animationSpec = infiniteRepeatable(
            animation = tween(130 + (phaseOffset % 3) * 14, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "jiggleAngle",
    )
    return graphicsLayer { rotationZ = angle }
}

class FetchedDeviceControls(private val context: Context) {
    private val camera = context.getSystemService(CameraManager::class.java)
    private val audio = context.getSystemService(AudioManager::class.java)
    private val notifications = context.getSystemService(NotificationManager::class.java)
    private val connectivity = context.getSystemService(ConnectivityManager::class.java)
    private val powerManager = context.getSystemService(PowerManager::class.java)
    private val mainHandler = Handler(Looper.getMainLooper())

    private val torchId: String? = runCatching {
        camera?.cameraIdList?.firstOrNull {
            camera.getCameraCharacteristics(it).get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
        }
    }.getOrNull()

    val hasTorch: Boolean get() = torchId != null
    var torchOn by mutableStateOf(false); private set
    var brightness by mutableFloatStateOf(0.6f); private set
    var brightnessAuto by mutableStateOf(false); private set
    var autoBrightnessKnown by mutableStateOf(false); private set
    var volume by mutableFloatStateOf(0.5f); private set
    var wifiOn by mutableStateOf(false); private set
    var cellularOn by mutableStateOf(false); private set
    var airplaneOn by mutableStateOf(false); private set
    var bluetoothOn by mutableStateOf(false); private set
    var bluetoothPermissionGranted by mutableStateOf(true); private set
    var rotationLocked by mutableStateOf(false); private set
    var dndOn by mutableStateOf(false); private set
    var powerSaveOn by mutableStateOf(false); private set
    var ringerMode by mutableIntStateOf(AudioManager.RINGER_MODE_NORMAL); private set
    var screenTimeoutMs by mutableIntStateOf(30_000); private set

    private var holdingBrightness = false
    private var holdingVolume = false

    private val torchCallback = object : CameraManager.TorchCallback() {
        override fun onTorchModeChanged(cameraId: String, enabled: Boolean) {
            if (cameraId == torchId) torchOn = enabled
        }
    }

    private val settingsObserver = object : ContentObserver(mainHandler) {
        override fun onChange(selfChange: Boolean) {
            refresh()
        }
    }

    fun start() {
        runCatching { camera?.registerTorchCallback(torchCallback, mainHandler) }
        runCatching {
            context.contentResolver.registerContentObserver(
                Settings.System.CONTENT_URI,
                true,
                settingsObserver,
            )
        }
        refresh()
    }

    fun stop() {
        runCatching { camera?.unregisterTorchCallback(torchCallback) }
        runCatching { context.contentResolver.unregisterContentObserver(settingsObserver) }
    }

    fun refresh() {
        if (!holdingBrightness) {
            val rawB = runCatching {
                Settings.System.getInt(context.contentResolver, Settings.System.SCREEN_BRIGHTNESS)
            }.getOrDefault(150)
            brightness = (rawB / 255f).coerceIn(0f, 1f)
            val mode = runCatching {
                Settings.System.getInt(context.contentResolver, Settings.System.SCREEN_BRIGHTNESS_MODE)
            }.getOrDefault(-1)
            autoBrightnessKnown = mode == Settings.System.SCREEN_BRIGHTNESS_MODE_AUTOMATIC ||
                mode == Settings.System.SCREEN_BRIGHTNESS_MODE_MANUAL
            brightnessAuto = mode == Settings.System.SCREEN_BRIGHTNESS_MODE_AUTOMATIC
        }
        if (!holdingVolume) {
            volume = streamFraction(AudioManager.STREAM_MUSIC)
        }
        rotationLocked = runCatching {
            Settings.System.getInt(context.contentResolver, Settings.System.ACCELEROMETER_ROTATION, 1) == 0
        }.getOrDefault(false)
        dndOn = runCatching {
            (notifications?.currentInterruptionFilter ?: NotificationManager.INTERRUPTION_FILTER_ALL) >
                NotificationManager.INTERRUPTION_FILTER_ALL
        }.getOrDefault(false)
        powerSaveOn = runCatching { powerManager?.isPowerSaveMode == true }.getOrDefault(false)
        ringerMode = runCatching { audio?.ringerMode ?: AudioManager.RINGER_MODE_NORMAL }
            .getOrDefault(AudioManager.RINGER_MODE_NORMAL)
        screenTimeoutMs = runCatching {
            Settings.System.getInt(context.contentResolver, Settings.System.SCREEN_OFF_TIMEOUT, 30_000)
        }.getOrDefault(30_000)
        airplaneOn = runCatching {
            Settings.Global.getInt(context.contentResolver, Settings.Global.AIRPLANE_MODE_ON, 0) == 1
        }.getOrDefault(false)
        bluetoothPermissionGranted = hasBluetoothConnectPermission()
        bluetoothOn = if (bluetoothPermissionGranted) {
            runCatching {
                context.getSystemService(BluetoothManager::class.java)?.adapter?.isEnabled == true
            }.getOrDefault(false)
        } else {
            false
        }
        val caps = runCatching {
            connectivity?.getNetworkCapabilities(connectivity.activeNetwork)
        }.getOrNull()
        wifiOn = caps?.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) == true
        cellularOn = !airplaneOn && caps?.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) == true
    }

    private fun hasBluetoothConnectPermission(): Boolean =
        Build.VERSION.SDK_INT < Build.VERSION_CODES.S ||
            context.checkSelfPermission(Manifest.permission.BLUETOOTH_CONNECT) ==
            PackageManager.PERMISSION_GRANTED

    fun holdBrightness(down: Boolean) {
        holdingBrightness = down
        if (!down) refresh()
    }

    fun holdVolume(down: Boolean) {
        holdingVolume = down
        if (!down) refresh()
    }

    fun toggleTorch() {
        val id = torchId ?: return
        runCatching { camera?.setTorchMode(id, !torchOn) }
    }

    fun changeBrightness(value: Float): Boolean {
        val v = value.coerceIn(0f, 1f)
        brightness = v
        if (Settings.System.canWrite(context)) {
            return runCatching {
                if (brightnessAuto) {
                    Settings.System.putInt(
                        context.contentResolver,
                        Settings.System.SCREEN_BRIGHTNESS_MODE,
                        Settings.System.SCREEN_BRIGHTNESS_MODE_MANUAL,
                    )
                    brightnessAuto = false
                }
                Settings.System.putInt(
                    context.contentResolver,
                    Settings.System.SCREEN_BRIGHTNESS,
                    (v * 255f).toInt().coerceIn(5, 255),
                )
            }.isSuccess
        } else {
            val act = context as? android.app.Activity
            act?.window?.let { w ->
                val lp = w.attributes
                lp.screenBrightness = v.coerceIn(0.05f, 1f)
                w.attributes = lp
            }
            return false
        }
    }

    fun setBrightnessAuto(on: Boolean): Boolean {
        if (!Settings.System.canWrite(context)) return false
        val ok = runCatching {
            Settings.System.putInt(
                context.contentResolver,
                Settings.System.SCREEN_BRIGHTNESS_MODE,
                if (on) Settings.System.SCREEN_BRIGHTNESS_MODE_AUTOMATIC
                else Settings.System.SCREEN_BRIGHTNESS_MODE_MANUAL,
            )
        }.isSuccess
        if (ok) {
            brightnessAuto = on
            refresh()
        }
        return ok
    }

    fun streamFraction(stream: Int): Float {
        val am = audio ?: return 0f
        val max = am.getStreamMaxVolume(stream)
        val min = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) am.getStreamMinVolume(stream) else 0
        return if (max <= min) 0f else ((am.getStreamVolume(stream) - min).toFloat() / (max - min)).coerceIn(0f, 1f)
    }

    fun changeVolume(value: Float) {
        val v = value.coerceIn(0f, 1f)
        volume = v
        setStreamVolume(AudioManager.STREAM_MUSIC, v)
    }

    fun setStreamVolume(stream: Int, value: Float) {
        val am = audio ?: return
        val max = am.getStreamMaxVolume(stream)
        val min = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) am.getStreamMinVolume(stream) else 0
        val target = (min + (value.coerceIn(0f, 1f) * (max - min))).toInt().coerceIn(min, max)
        runCatching { am.setStreamVolume(stream, target, 0) }
    }

    fun showVolumePanel() {
        runCatching {
            audio?.adjustStreamVolume(AudioManager.STREAM_MUSIC, AudioManager.ADJUST_SAME, AudioManager.FLAG_SHOW_UI)
        }
    }

    fun toggleRotationLock(): Boolean {
        if (!Settings.System.canWrite(context)) return false
        val next = !rotationLocked
        val ok = runCatching {
            Settings.System.putInt(
                context.contentResolver,
                Settings.System.ACCELEROMETER_ROTATION,
                if (next) 0 else 1,
            )
        }.isSuccess
        if (ok) rotationLocked = next
        return ok
    }

    fun toggleDnd(): Boolean {
        val nm = notifications ?: return false
        if (!nm.isNotificationPolicyAccessGranted) return false
        val next = !dndOn
        val ok = runCatching {
            nm.setInterruptionFilter(
                if (next) NotificationManager.INTERRUPTION_FILTER_PRIORITY
                else NotificationManager.INTERRUPTION_FILTER_ALL,
            )
        }.isSuccess
        if (ok) dndOn = next
        return ok
    }

    fun cycleRinger(): Boolean {
        val am = audio ?: return false
        val dndAccess = notifications?.isNotificationPolicyAccessGranted == true
        val next = when (ringerMode) {
            AudioManager.RINGER_MODE_NORMAL -> AudioManager.RINGER_MODE_VIBRATE
            AudioManager.RINGER_MODE_VIBRATE -> if (dndAccess) AudioManager.RINGER_MODE_SILENT else AudioManager.RINGER_MODE_NORMAL
            else -> AudioManager.RINGER_MODE_NORMAL
        }
        val ok = runCatching { am.ringerMode = next }.isSuccess
        if (ok) ringerMode = runCatching { am.ringerMode }.getOrDefault(next)
        return ok
    }

    fun cycleScreenTimeout(): Boolean {
        if (!Settings.System.canWrite(context)) return false
        val steps = listOf(15_000, 30_000, 60_000, 120_000, 300_000)
        val idx = steps.indexOfFirst { it > screenTimeoutMs }
        val next = if (idx >= 0) steps[idx] else steps.first()
        val ok = runCatching {
            Settings.System.putInt(context.contentResolver, Settings.System.SCREEN_OFF_TIMEOUT, next)
        }.isSuccess
        if (ok) screenTimeoutMs = next
        return ok
    }

    fun writeSettingsIntent(): Intent =
        Intent(Settings.ACTION_MANAGE_WRITE_SETTINGS, android.net.Uri.parse("package:${context.packageName}"))
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)

    fun timeoutLabel(): String = when {
        screenTimeoutMs < 60_000 -> "${screenTimeoutMs / 1000}s"
        else -> "${screenTimeoutMs / 60_000}m"
    }

    fun ringerLabel(): String = when (ringerMode) {
        AudioManager.RINGER_MODE_SILENT -> "Silent"
        AudioManager.RINGER_MODE_VIBRATE -> "Vibrate"
        else -> "Ring"
    }

    fun ringerIcon(): ImageVector = when (ringerMode) {
        AudioManager.RINGER_MODE_SILENT -> Icons.Rounded.NotificationsOff
        AudioManager.RINGER_MODE_VIBRATE -> Icons.Rounded.Vibration
        else -> Icons.Rounded.NotificationsActive
    }

    fun isControlActive(control: CcControl): Boolean = when (control) {
        CcControl.FLASHLIGHT -> torchOn
        CcControl.ROTATION -> rotationLocked
        CcControl.DND -> dndOn
        CcControl.BATTERY_SAVER -> powerSaveOn
        CcControl.SOUND_MODE -> ringerMode != AudioManager.RINGER_MODE_NORMAL
        else -> false
    }

    fun controlIcon(control: CcControl): ImageVector = when (control) {
        CcControl.SOUND_MODE -> ringerIcon()
        else -> control.vectorIcon
    }

    fun controlCaption(control: CcControl): String? = when (control) {
        CcControl.SOUND_MODE -> ringerLabel()
        CcControl.SCREEN_TIMEOUT -> timeoutLabel()
        else -> null
    }

    fun executeControl(
        control: CcControl,
        onDismiss: () -> Unit,
        openIntent: (Intent) -> Unit,
        openSettingsPage: () -> Unit,
    ) {
        when (control) {
            CcControl.FLASHLIGHT -> toggleTorch()
            CcControl.ROTATION -> if (!toggleRotationLock()) openIntent(writeSettingsIntent())
            CcControl.DND -> if (!toggleDnd()) openIntent(Intent(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS))
            CcControl.SOUND_MODE -> if (!cycleRinger()) openIntent(Intent(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS))
            CcControl.SCREEN_TIMEOUT -> if (!cycleScreenTimeout()) openIntent(writeSettingsIntent())
            CcControl.BATTERY_SAVER -> openIntent(Intent(Settings.ACTION_BATTERY_SAVER_SETTINGS))
            CcControl.CAMERA -> {
                onDismiss()
                openIntent(Intent(MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA))
            }
            CcControl.TIMER -> {
                onDismiss()
                openIntent(Intent(AlarmClock.ACTION_SHOW_TIMERS))
            }
            CcControl.ALARM -> {
                onDismiss()
                openIntent(Intent(AlarmClock.ACTION_SHOW_ALARMS))
            }
            CcControl.CALCULATOR -> {
                onDismiss()
                val calc = Intent.makeMainSelectorActivity(Intent.ACTION_MAIN, Intent.CATEGORY_APP_CALCULATOR)
                val target = if (calc.resolveActivity(context.packageManager) != null) calc else {
                    listOf(
                        "com.sec.android.app.popupcalculator",
                        "com.google.android.calculator",
                        "com.android.calculator2",
                    ).firstNotNullOfOrNull { context.packageManager.getLaunchIntentForPackage(it) } ?: calc
                }
                openIntent(target)
            }
            CcControl.SCREENSHOT -> {
                onDismiss()
                mainHandler.postDelayed({
                    if (!ScreenLockService.takeScreenshot()) {
                        openIntent(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
                    }
                }, 420L)
            }
            CcControl.LOCK -> {
                if (!ScreenLockService.lockScreen()) {
                    openIntent(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
                } else {
                    onDismiss()
                }
            }
            CcControl.HOTSPOT -> openIntent(
                Intent("android.settings.TETHER_SETTINGS").takeIf {
                    it.resolveActivity(context.packageManager) != null
                } ?: Intent(Settings.ACTION_WIRELESS_SETTINGS),
            )
            CcControl.CAST -> openIntent(Intent(Settings.ACTION_CAST_SETTINGS))
            CcControl.LOCATION -> openIntent(Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS))
            CcControl.VPN -> openIntent(Intent(Settings.ACTION_VPN_SETTINGS))
            CcControl.DISPLAY -> openIntent(Intent(Settings.ACTION_DISPLAY_SETTINGS))
            CcControl.SETTINGS -> {
                onDismiss()
                openSettingsPage()
            }
        }
    }
}

@Composable
fun IosRoundToggle(
    icon: ImageVector,
    on: Boolean,
    accent: Color,
    size: Dp,
    onClick: () -> Unit,
) {
    val haptic = LocalHapticFeedback.current
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    val bg by animateColorAsState(
        targetValue = if (on) accent else CcColors.ToggleOff,
        animationSpec = CcMotion.quick(),
        label = "roundToggleBg",
    )
    Box(
        modifier = Modifier
            .size(size)
            .ccPress(pressed)
            .clip(CircleShape)
            .background(bg)
            .clickable(interactionSource = source, indication = null) {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onClick()
            },
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, null, tint = Color.White, modifier = Modifier.size(size * 0.46f))
    }
}

@Composable
fun IosSquareToggle(
    icon: ImageVector,
    label: String,
    on: Boolean,
    accent: Color,
    tileBg: Color,
    size: Dp,
    caption: String? = null,
    onClick: () -> Unit,
) {
    val haptic = LocalHapticFeedback.current
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    val bg by animateColorAsState(
        targetValue = if (on) accent else tileBg,
        animationSpec = CcMotion.quick(),
        label = "squareToggleBg",
    )
    val ink = if (on && accent == Color.White) Color(0xFF10131C) else Color.White
    Box(
        modifier = Modifier
            .size(size)
            .ccPress(pressed)
            .clip(RoundedCornerShape(size * 0.30f))
            .background(bg)
            .border(0.7.dp, Color.White.copy(alpha = if (on) 0.25f else 0.12f), RoundedCornerShape(size * 0.30f))
            .clickable(interactionSource = source, indication = null, role = Role.Button) {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onClick()
            },
        contentAlignment = Alignment.Center,
    ) {
        if (caption.isNullOrEmpty()) {
            Icon(icon, label, tint = ink, modifier = Modifier.size(size * 0.40f))
        } else {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(icon, label, tint = ink, modifier = Modifier.size(size * 0.34f))
                Text(
                    text = caption,
                    color = ink,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(horizontal = size * 0.06f),
                )
            }
        }
    }
}

@Composable
fun IosTallSlider(
    icon: ImageVector,
    label: String,
    value: Float,
    tileBg: Color,
    width: Dp,
    height: Dp,
    onValueChange: (Float) -> Unit,
    onHold: (Boolean) -> Unit = {},
    onStart: () -> Unit = {},
    onLongPress: (() -> Unit)? = null,
    badge: (@Composable BoxScope.(Float) -> Unit)? = null,
) {
    val shown by animateFloatAsState(
        targetValue = value.coerceIn(0f, 1f),
        animationSpec = CcMotion.snap(),
        label = label,
    )
    val haptic = LocalHapticFeedback.current
    var dragging by remember { mutableStateOf(false) }
    val readoutAlpha by animateFloatAsState(
        targetValue = if (dragging) 1f else 0f,
        animationSpec = CcMotion.quick(),
        label = "readout",
    )

    Box(
        modifier = Modifier
            .size(width, height)
            .clip(RoundedCornerShape(width * 0.36f))
            .background(tileBg)
            .border(0.7.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(width * 0.36f))
            .then(
                if (onLongPress == null) Modifier else Modifier.pointerInput(Unit) {
                    detectTapGestures(onLongPress = {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        onLongPress()
                    })
                },
            )
            .pointerInput(Unit) {
                var lastEdge = -1f
                detectVerticalDragGestures(
                    onDragStart = {
                        onStart()
                        onHold(true)
                        dragging = true
                        lastEdge = -1f
                    },
                    onDragEnd = {
                        dragging = false
                        onHold(false)
                    },
                    onDragCancel = {
                        dragging = false
                        onHold(false)
                    },
                ) { change, _ ->
                    change.consume()
                    val v = (1f - change.position.y / size.height).coerceIn(0f, 1f)
                    if ((v == 0f || v == 1f) && v != lastEdge) {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    }
                    lastEdge = v
                    onValueChange(v)
                }
            },
    ) {
        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .fillMaxHeight(shown)
                .background(Color.White),
        )
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = if (shown > 0.18f) CcColors.MenuSurface else Color.White,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = width * 0.22f)
                .size(width * 0.36f),
        )
        val readoutOnFill = shown > 0.82f
        Text(
            text = "${(shown * 100).toInt()}",
            color = if (readoutOnFill) CcColors.MenuSurface else Color.White,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = width * 0.22f)
                .graphicsLayer { alpha = readoutAlpha },
        )
        badge?.invoke(this, 1f - readoutAlpha)
    }
}

@Composable
fun IosControlGallerySheet(
    activeNames: List<String>,
    onAdd: (CcControl) -> Unit,
    onDismiss: () -> Unit,
) {
    val available = remember(activeNames) {
        CcControl.entries.filter { it.name !in activeNames }
    }
    var query by remember { mutableStateOf("") }
    val filtered = remember(available, query) {
        val q = query.trim()
        if (q.isEmpty()) available else available.filter {
            it.title.contains(q, ignoreCase = true) || it.group.contains(q, ignoreCase = true)
        }
    }
    val groups = remember(filtered) { filtered.groupBy { it.group } }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.56f))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onDismiss,
            ),
        contentAlignment = Alignment.BottomCenter,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp)
                .clip(RoundedCornerShape(30.dp))
                .background(CcColors.MenuSurface.copy(alpha = 0.96f))
                .border(0.9.dp, Color.White.copy(alpha = 0.20f), RoundedCornerShape(30.dp))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = {},
                )
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column {
                    Text(
                        text = "Add a Control",
                        color = Color.White,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = "Tap any iOS control to add it",
                        color = CcColors.SecondaryText,
                        fontSize = 12.sp,
                    )
                }
                LiquidGlassPillButton(
                    text = "Done",
                    onClick = onDismiss,
                    emphasized = true,
                    fontSize = 12.sp,
                    horizontalPadding = 14.dp,
                    verticalPadding = 7.dp,
                )
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(40.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(Color.White.copy(alpha = 0.12f))
                    .padding(horizontal = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(Icons.Rounded.Search, null, tint = Color.White.copy(alpha = 0.7f), modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Box(Modifier.weight(1f)) {
                    if (query.isEmpty()) {
                        Text(
                            text = "Search Controls",
                            color = Color.White.copy(alpha = 0.5f),
                            fontSize = 14.sp,
                        )
                    }
                    BasicTextField(
                        value = query,
                        onValueChange = { query = it },
                        singleLine = true,
                        textStyle = TextStyle(color = Color.White, fontSize = 14.sp),
                        cursorBrush = SolidColor(Color.White),
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                if (query.isNotEmpty()) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Clear",
                        tint = Color.White.copy(alpha = 0.7f),
                        modifier = Modifier
                            .size(18.dp)
                            .clickable { query = "" },
                    )
                }
            }

            if (filtered.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(140.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = if (available.isEmpty()) "All controls are already added!" else "No matching controls",
                        color = CcColors.SecondaryText,
                        fontSize = 13.sp,
                    )
                }
            } else {
                LazyVerticalGrid(
                    columns = GridCells.Fixed(3),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 320.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    groups.forEach { (groupName, items) ->
                        item(span = { GridItemSpan(3) }) {
                            Text(
                                text = groupName.uppercase(),
                                color = Color.White.copy(alpha = 0.55f),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(top = 4.dp),
                            )
                        }
                        items(items, key = { it.name }) { ctrl ->
                            Column(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(18.dp))
                                    .background(Color.White.copy(alpha = 0.10f))
                                    .clickable { onAdd(ctrl) }
                                    .padding(vertical = 12.dp, horizontal = 8.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(40.dp)
                                        .clip(CircleShape)
                                        .background(Color.White.copy(alpha = 0.16f)),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(ctrl.vectorIcon, ctrl.title, tint = Color.White, modifier = Modifier.size(20.dp))
                                }
                                Text(
                                    text = ctrl.title,
                                    color = Color.White,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Medium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    textAlign = TextAlign.Center,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun IosHoldDetailDialog(
    holdType: String, // "brightness" or "volume"
    controls: FetchedDeviceControls,
    onOpenIntent: (Intent) -> Unit,
    onDismiss: () -> Unit,
) {
    val dark = (LocalConfiguration.current.uiMode and Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES
    var entered by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { entered = true }
    val progress by animateFloatAsState(
        targetValue = if (entered) 1f else 0f,
        animationSpec = CcMotion.quick(),
        label = "holdAppear",
    )

    if (holdType == "brightness") {
        // Folio CcHoldTall: Full-screen dim with giant 132dp iOS brightness capsule + Auto/Dark round switches
        val shown by animateFloatAsState(
            targetValue = controls.brightness.coerceIn(0f, 1f),
            animationSpec = CcMotion.snap(),
            label = "holdBrightness",
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.64f * progress))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onDismiss,
                )
                .systemBarsPadding()
                .graphicsLayer { alpha = progress },
            contentAlignment = Alignment.Center,
        ) {
            Column(
                modifier = Modifier
                    .heightIn(max = 640.dp)
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(22.dp),
            ) {
                Icon(
                    imageVector = if (shown < 0.35f) Icons.Rounded.BrightnessLow else Icons.Rounded.LightMode,
                    contentDescription = "Brightness",
                    tint = Color.White,
                    modifier = Modifier.size(36.dp),
                )
                Box(
                    modifier = Modifier
                        .width(132.dp)
                        .heightIn(min = 210.dp, max = 330.dp)
                        .fillMaxHeight(0.48f)
                        .clip(RoundedCornerShape(66.dp))
                        .background(Color.White.copy(alpha = 0.22f))
                        .pointerInput(Unit) {
                            detectTapGestures { offset ->
                                controls.changeBrightness((1f - offset.y / size.height).coerceIn(0f, 1f))
                            }
                        }
                        .pointerInput(Unit) {
                            detectVerticalDragGestures(
                                onDragStart = { controls.holdBrightness(true) },
                                onDragEnd = { controls.holdBrightness(false) },
                                onDragCancel = { controls.holdBrightness(false) },
                            ) { change, _ ->
                                change.consume()
                                controls.changeBrightness((1f - change.position.y / size.height).coerceIn(0f, 1f))
                            }
                        },
                ) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .fillMaxWidth()
                            .fillMaxHeight(shown)
                            .background(Color.White),
                    )
                }
                Row(
                    horizontalArrangement = Arrangement.spacedBy(28.dp),
                    verticalAlignment = Alignment.Top,
                ) {
                    CcHoldRoundToggle(
                        icon = Icons.Rounded.BrightnessAuto,
                        label = "Auto Brightness",
                        state = if (controls.brightnessAuto) "On" else "Off",
                        on = controls.brightnessAuto,
                    ) {
                        if (!controls.setBrightnessAuto(!controls.brightnessAuto)) {
                            onOpenIntent(controls.writeSettingsIntent())
                        }
                    }
                    CcHoldRoundToggle(
                        icon = Icons.Rounded.DarkMode,
                        label = "Dark Mode",
                        state = if (dark) "On" else "Off",
                        on = dark,
                    ) {
                        onDismiss()
                        onOpenIntent(Intent(Settings.ACTION_DISPLAY_SETTINGS))
                    }
                }
            }
        }
    } else {
        // Folio CcHoldCard: Wide horizontal bars for Media, Ringtone, Alarm + System Volume Panel
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.60f * progress))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onDismiss,
                ),
            contentAlignment = Alignment.Center,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth(0.90f)
                    .widthIn(max = 330.dp)
                    .graphicsLayer {
                        alpha = progress
                        val s = 0.94f + 0.06f * progress
                        scaleX = s
                        scaleY = s
                    }
                    .clip(RoundedCornerShape(30.dp))
                    .background(CcColors.MenuSurface.copy(alpha = 0.96f))
                    .border(0.8.dp, Color.White.copy(alpha = 0.16f), RoundedCornerShape(30.dp))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = {},
                    )
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Text(
                    text = "Sound & Volume",
                    color = Color.White,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.SemiBold,
                )
                val streams = remember {
                    listOf(
                        AudioManager.STREAM_MUSIC to "Media",
                        AudioManager.STREAM_RING to "Ringtone",
                        AudioManager.STREAM_ALARM to "Alarm",
                    )
                }
                streams.forEach { (stream, label) ->
                    var level by remember(stream) { mutableFloatStateOf(controls.streamFraction(stream)) }
                    CcHoldWideSlider(
                        icon = if (level <= 0.01f) Icons.AutoMirrored.Rounded.VolumeOff else Icons.AutoMirrored.Rounded.VolumeUp,
                        label = label,
                        value = level,
                        onValue = { v ->
                            level = v
                            if (stream == AudioManager.STREAM_MUSIC) controls.changeVolume(v)
                            else controls.setStreamVolume(stream, v)
                        },
                    )
                }
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(Color.White.copy(alpha = 0.12f))
                        .clickable {
                            onDismiss()
                            controls.showVolumePanel()
                        }
                        .padding(vertical = 13.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = "Open Volume Panel",
                        color = Color.White,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            }
        }
    }
}

@Composable
private fun CcHoldWideSlider(
    icon: ImageVector,
    label: String,
    value: Float,
    onValue: (Float) -> Unit,
) {
    val shown by animateFloatAsState(
        targetValue = value.coerceIn(0f, 1f),
        animationSpec = CcMotion.snap(),
        label = label,
    )
    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(label, color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
            Text("${(value * 100).toInt()}%", color = CcColors.SecondaryText, fontSize = 12.sp)
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
                .clip(RoundedCornerShape(18.dp))
                .background(Color.White.copy(alpha = 0.14f))
                .pointerInput(Unit) {
                    detectTapGestures { offset -> onValue((offset.x / size.width).coerceIn(0f, 1f)) }
                }
                .pointerInput(Unit) {
                    detectHorizontalDragGestures { change, _ ->
                        change.consume()
                        onValue((change.position.x / size.width).coerceIn(0f, 1f))
                    }
                },
        ) {
            Box(
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .fillMaxHeight()
                    .fillMaxWidth(shown)
                    .background(Color.White),
            )
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = if (shown > 0.12f) CcColors.MenuSurface else Color.White,
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .padding(start = 16.dp)
                    .size(22.dp),
            )
        }
    }
}

@Composable
private fun CcHoldRoundToggle(
    icon: ImageVector,
    label: String,
    state: String,
    on: Boolean,
    onClick: () -> Unit,
) {
    Column(
        modifier = Modifier
            .widthIn(min = 90.dp, max = 116.dp)
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .padding(6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Box(
            modifier = Modifier
                .size(56.dp)
                .clip(CircleShape)
                .background(if (on) Color.White else Color.White.copy(alpha = 0.22f)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = if (on) CcColors.MenuSurface else Color.White,
                modifier = Modifier.size(24.dp),
            )
        }
        Text(
            text = label,
            color = Color.White,
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
            textAlign = TextAlign.Center,
            maxLines = 2,
        )
        Text(
            text = state,
            color = CcColors.SecondaryText,
            fontSize = 11.sp,
            textAlign = TextAlign.Center,
        )
    }
}
