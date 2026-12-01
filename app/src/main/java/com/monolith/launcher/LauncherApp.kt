package com.monolith.launcher

import android.app.Activity
import android.content.Intent
import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.IntSize
import androidx.core.view.WindowCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.monolith.launcher.data.Sheet
import com.monolith.launcher.data.saveCustomIconImage
import com.monolith.launcher.ui.AppActionsSheet
import com.monolith.launcher.ui.AppDrawer
import com.monolith.launcher.ui.DockPickerSheet
import com.monolith.launcher.ui.DockSlotPickerSheet
import com.monolith.launcher.ui.FolderActionsSheet
import com.monolith.launcher.ui.FolderAppPickerSheet
import com.monolith.launcher.ui.FolderOverlay
import com.monolith.launcher.ui.GridSettingsSheet
import com.monolith.launcher.ui.HomeScreen
import com.monolith.launcher.ui.LocalCustomIcons
import com.monolith.launcher.ui.LocalLiquidMonochrome
import com.monolith.launcher.ui.LocalWallpaperBackdrop
import com.monolith.launcher.ui.MonolithTheme
import com.monolith.launcher.ui.PagePickerSheet
import com.monolith.launcher.ui.QuickSearchSheet
import com.monolith.launcher.ui.SettingsSheet
import com.monolith.launcher.ui.Wallpaper
import com.monolith.launcher.ui.WallpaperBackdropState
import com.monolith.launcher.ui.WallpaperPickerSheet
import com.monolith.launcher.ui.deleteStoredWallpaper
import com.monolith.launcher.ui.rememberBlurredWallpaperBackdrop
import com.monolith.launcher.ui.rememberWallpaperImage
import com.monolith.launcher.ui.rememberWallpaperLuminance
import com.monolith.launcher.ui.saveWallpaperImage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun LauncherApp(viewModel: LauncherViewModel) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val activityContext = LocalContext.current
    val context = activityContext.applicationContext
    val hostView = LocalView.current
    val wallpaperImage = rememberWallpaperImage(state.settings.customWallpaperPath)
    val scope = rememberCoroutineScope()
    var savingGalleryPhoto by remember { mutableStateOf(false) }
    var galleryPhotoError by remember { mutableStateOf(false) }
    var pendingIconAppKey by remember { mutableStateOf<String?>(null) }

    val galleryIconPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent(),
    ) { uri ->
        val targetKey = pendingIconAppKey
        pendingIconAppKey = null
        if (uri != null && !targetKey.isNullOrBlank()) {
            scope.launch {
                val savedPath = withContext(Dispatchers.IO) {
                    saveCustomIconImage(context, uri)
                }
                if (savedPath != null) {
                    viewModel.setCustomIcon(targetKey, savedPath)
                }
            }
        }
    }

    val galleryWallpaperPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent(),
    ) { uri ->
        if (uri != null) {
            savingGalleryPhoto = true
            galleryPhotoError = false
            scope.launch {
                val savedPath = withContext(Dispatchers.IO) {
                    saveWallpaperImage(context, uri)
                }
                savingGalleryPhoto = false
                if (savedPath != null) {
                    val oldPath = state.settings.customWallpaperPath
                    viewModel.updateSettings { it.copy(customWallpaperPath = savedPath) }
                    viewModel.closeSheet()
                    deleteStoredWallpaper(context, oldPath)
                } else {
                    galleryPhotoError = true
                }
            }
        }
    }

    val drawerProgress = remember { Animatable(0f) }

    LaunchedEffect(state.drawerOpen, state.settings.drawerEnabled) {
        val target = if (state.drawerOpen && state.settings.drawerEnabled) 1f else 0f
        if (drawerProgress.targetValue != target) {
            drawerProgress.animateTo(
                targetValue = target,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioNoBouncy,
                    stiffness = Spring.StiffnessMediumLow,
                ),
            )
        }
    }

    MonolithTheme {
        BoxWithConstraints(
            Modifier
                .fillMaxSize()
                .background(Color.Black),
        ) {
            val screenSize = IntSize(constraints.maxWidth, constraints.maxHeight)
            val heightPx = constraints.maxHeight.toFloat().coerceAtLeast(1f)

            val wallpaperLuminance = rememberWallpaperLuminance(
                style = state.settings.wallpaperStyle,
                customImage = wallpaperImage,
                screenSize = screenSize,
            )
            val blurredBackdrop = rememberBlurredWallpaperBackdrop(
                style = state.settings.wallpaperStyle,
                customImage = wallpaperImage,
                screenSize = screenSize,
            )

            val lightStatusBar = wallpaperLuminance.useLightStatusBarIcons &&
                !state.drawerOpen &&
                state.sheet == null
            SideEffect {
                val window = (activityContext as? Activity)?.window ?: return@SideEffect
                WindowCompat.getInsetsController(window, hostView).isAppearanceLightStatusBars =
                    lightStatusBar
            }

            val backdropState = remember(
                screenSize,
                state.settings.wallpaperStyle,
                wallpaperImage,
                blurredBackdrop,
                wallpaperLuminance,
            ) {
                WallpaperBackdropState(
                    screenSize = screenSize,
                    wallpaperStyle = state.settings.wallpaperStyle,
                    customImage = wallpaperImage,
                    blurredBackdrop = blurredBackdrop,
                    isLightBackdrop = wallpaperLuminance.isLightBackdrop,
                    topStripLuminance = wallpaperLuminance.topStripLuminance,
                )
            }

            CompositionLocalProvider(
                LocalWallpaperBackdrop provides backdropState,
                LocalLiquidMonochrome provides state.settings.liquidMonochromeIcons,
                LocalCustomIcons provides state.customIcons,
            ) {
                Box(Modifier.fillMaxSize()) {
                    Wallpaper(
                        style = state.settings.wallpaperStyle,
                        customImage = wallpaperImage,
                        modifier = Modifier.fillMaxSize(),
                    )

                    if (state.ready) {
                        HomeScreen(
                            state = state,
                            iconLoader = viewModel::icon,
                            onOpenApp = { key, bounds -> viewModel.openApp(key, bounds, hostView) },
                            onLongPressApp = { key, page, slot ->
                                viewModel.showAppActions(key, sourcePage = page, sourceSlot = slot)
                            },
                            onOpenFolder = viewModel::openFolder,
                            onLongPressFolder = viewModel::showFolderActions,
                            onMoveItem = viewModel::moveItem,
                            onLongPressDock = { _, key -> viewModel.showAppActions(key) },
                            onEmptyDockSlot = viewModel::showDockPicker,
                            onDrawerDragDelta = { deltaY ->
                                if (state.settings.drawerEnabled) {
                                    val next = (drawerProgress.value - deltaY / (heightPx * 0.55f))
                                        .coerceIn(0f, 1f)
                                    scope.launch { drawerProgress.snapTo(next) }
                                }
                            },
                            onDrawerDragEnd = { totalDragY ->
                                if (state.settings.drawerEnabled) {
                                    val shouldOpen = drawerProgress.value > 0.24f || totalDragY < -140f
                                    viewModel.setDrawer(shouldOpen)
                                    scope.launch {
                                        drawerProgress.animateTo(
                                            targetValue = if (shouldOpen) 1f else 0f,
                                            animationSpec = spring(
                                                dampingRatio = Spring.DampingRatioNoBouncy,
                                                stiffness = Spring.StiffnessMediumLow,
                                            ),
                                        )
                                    }
                                }
                            },
                            onSwipeDownSearch = viewModel::openQuickSearch,
                            onEnterEditMode = { viewModel.setEditMode(true) },
                            onExitEditMode = { viewModel.setEditMode(false) },
                            onSetDefaultPage = viewModel::setDefaultHomePage,
                            onAddPage = viewModel::addPage,
                            onRemovePage = viewModel::removePage,
                            onOpenWallpaper = viewModel::openWallpaperPicker,
                            onOpenFolderCreator = { page -> viewModel.openFolderCreator(page) },
                            onOpenGridSettings = viewModel::openGridSettings,
                            onOpenSettings = viewModel::openSettings,
                            onHomeToken = state.homeToken,
                            customWallpaperImage = wallpaperImage,
                            onDoubleTapEmptySpace = {
                                if (!ScreenLockService.lockScreen()) {
                                    val intent = Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS).apply {
                                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                    }
                                    try {
                                        context.startActivity(intent)
                                    } catch (_: Throwable) {
                                    }
                                }
                            },
                        )
                    }

                    if (state.settings.drawerEnabled && drawerProgress.value > 0.005f) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .graphicsLayer {
                                    alpha = drawerProgress.value.coerceIn(0f, 1f)
                                    translationY = (1f - drawerProgress.value) * (heightPx * 0.14f)
                                },
                        ) {
                            AppDrawer(
                                state = state,
                                iconLoader = viewModel::icon,
                                onLaunch = { key, bounds -> viewModel.openApp(key, bounds, hostView) },
                                onLongPress = { key -> viewModel.showAppActions(key) },
                                onQueryChange = viewModel::setQuery,
                                onOpenSettings = viewModel::openSettings,
                                onClose = { viewModel.setDrawer(false) },
                            )
                        }
                    }

                    AnimatedVisibility(
                        visible = state.sheet != null,
                        enter = fadeIn(tween(150)) + scaleIn(
                            initialScale = 0.96f,
                            animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                        ),
                        exit = fadeOut(tween(120)) + scaleOut(targetScale = 0.97f),
                    ) {
                        when (val sheet = state.sheet) {
                            is Sheet.AppActions -> {
                                val app = state.apps[sheet.key]
                                if (app != null) {
                                    AppActionsSheet(
                                        app = app,
                                        iconLoader = viewModel::icon,
                                        onHome = sheet.onHome,
                                        drawerEnabled = state.settings.drawerEnabled,
                                        dockSlot = sheet.dockSlot,
                                        fromFolder = sheet.sourceFolderId != null,
                                        hasCustomIcon = state.customIcons.containsKey(app.key),
                                        onOpen = { viewModel.openApp(app.key, null, hostView) },
                                        onChangeIcon = {
                                            pendingIconAppKey = app.key
                                            viewModel.closeSheet()
                                            try {
                                                galleryIconPicker.launch("image/*")
                                            } catch (_: Throwable) {
                                                pendingIconAppKey = null
                                            }
                                        },
                                        onResetIcon = { viewModel.resetCustomIcon(app.key) },
                                        onAppInfo = { viewModel.openAppInfo(app.key) },
                                        onUninstall = { viewModel.uninstallApp(app.key) },
                                        onMoveToPage = {
                                            viewModel.showPagePicker(app.key, sheet.sourcePage, sheet.sourceSlot)
                                        },
                                        onCreateFolder = {
                                            viewModel.openFolderCreator(
                                                targetPage = sheet.sourcePage ?: state.defaultHomePage,
                                                initialKey = app.key,
                                            )
                                        },
                                        onChangeShortcut = { viewModel.showDockPicker(sheet.dockSlot ?: 0) },
                                        onClearDock = { viewModel.clearDockSlot(sheet.dockSlot ?: 0) },
                                        onSendToDock = { viewModel.showDockSlotPicker(app.key) },
                                        onAddToHome = { viewModel.addToHome(app.key) },
                                        onRemoveFromHome = {
                                            viewModel.removeFromHome(app.key, sheet.sourcePage, sheet.sourceSlot)
                                        },
                                        onRemoveFromFolder = {
                                            val folderId = sheet.sourceFolderId
                                            if (folderId != null) {
                                                viewModel.removeAppFromFolder(folderId, app.key, moveToHome = true)
                                            }
                                        },
                                        onDismiss = viewModel::closeSheet,
                                    )
                                }
                            }

                            is Sheet.FolderActions -> {
                                val folder = state.folder(sheet.id)
                                if (folder != null) {
                                    FolderActionsSheet(
                                        folder = folder,
                                        onOpen = { viewModel.openFolder(folder.id) },
                                        onAddApps = { viewModel.openFolderAppPicker(folder.id) },
                                        onDissolve = { viewModel.dissolveFolder(folder.id) },
                                        onRemove = { viewModel.removeFolder(folder.id) },
                                        onDismiss = viewModel::closeSheet,
                                    )
                                }
                            }

                            is Sheet.DockSlotPicker -> {
                                val app = state.apps[sheet.key]
                                if (app != null) {
                                    DockSlotPickerSheet(
                                        app = app,
                                        dockSlots = state.settings.dockSlots,
                                        dock = state.dock,
                                        apps = state.apps,
                                        iconLoader = viewModel::icon,
                                        onPick = { slot -> viewModel.assignDock(slot, app.key) },
                                        onDismiss = viewModel::closeSheet,
                                    )
                                }
                            }

                            is Sheet.DockPicker -> DockPickerSheet(
                                slot = sheet.slot,
                                apps = state.apps,
                                iconLoader = viewModel::icon,
                                onPick = { key -> viewModel.assignDock(sheet.slot, key) },
                                onDismiss = viewModel::closeSheet,
                            )

                            is Sheet.FolderOpen -> {
                                val folder = state.folder(sheet.id)
                                if (folder != null) {
                                    FolderOverlay(
                                        folder = folder,
                                        apps = state.apps,
                                        iconLoader = viewModel::icon,
                                        onRename = { newName -> viewModel.renameFolder(folder.id, newName) },
                                        onAddApps = { viewModel.openFolderAppPicker(folder.id) },
                                        onLaunch = { key, bounds -> viewModel.openApp(key, bounds, hostView) },
                                        onLongPress = { key ->
                                            viewModel.showAppActions(key, sourceFolderId = folder.id)
                                        },
                                        onDismiss = viewModel::closeSheet,
                                    )
                                }
                            }

                            is Sheet.FolderAppPicker -> {
                                val folder = state.folder(sheet.folderId)
                                if (folder != null) {
                                    FolderAppPickerSheet(
                                        title = "Edit ${folder.name}",
                                        initialSelected = folder.items,
                                        showNameInput = false,
                                        apps = state.installed,
                                        iconLoader = viewModel::icon,
                                        onConfirm = { _, keys ->
                                            viewModel.addAppsToFolder(folder.id, keys)
                                        },
                                        onDismiss = { viewModel.openFolder(folder.id) },
                                    )
                                }
                            }

                            is Sheet.FolderCreator -> {
                                FolderAppPickerSheet(
                                    title = "Create Folder",
                                    initialSelected = listOfNotNull(sheet.initialKey),
                                    showNameInput = true,
                                    apps = state.installed,
                                    iconLoader = viewModel::icon,
                                    onConfirm = { name, keys ->
                                        viewModel.createFolder(name, keys, sheet.targetPage)
                                    },
                                    onDismiss = viewModel::closeSheet,
                                )
                            }

                            is Sheet.PagePicker -> PagePickerSheet(
                                pages = state.pages,
                                onPick = { pageIdx ->
                                    viewModel.moveItemToPage(
                                        key = sheet.key,
                                        fromPage = sheet.fromPage,
                                        fromSlot = sheet.fromSlot,
                                        targetPage = pageIdx,
                                    )
                                },
                                onDismiss = viewModel::closeSheet,
                            )

                            is Sheet.Settings -> SettingsSheet(
                                settings = state.settings,
                                onUpdate = viewModel::updateSettings,
                                onOpenGridSettings = viewModel::openGridSettings,
                                onOpenWallpaperPicker = viewModel::openWallpaperPicker,
                                onDismiss = viewModel::closeSheet,
                            )

                            is Sheet.WallpaperPicker -> WallpaperPickerSheet(
                                current = state.settings.wallpaperStyle,
                                customWallpaperPath = state.settings.customWallpaperPath,
                                savingPhoto = savingGalleryPhoto,
                                photoError = galleryPhotoError,
                                onSelect = { style ->
                                    galleryPhotoError = false
                                    val oldPath = state.settings.customWallpaperPath
                                    viewModel.updateSettings {
                                        it.copy(wallpaperStyle = style, customWallpaperPath = null)
                                    }
                                    viewModel.closeSheet()
                                    deleteStoredWallpaper(context, oldPath)
                                },
                                onPickFromGallery = {
                                    if (!savingGalleryPhoto) {
                                        galleryPhotoError = false
                                        try {
                                            galleryWallpaperPicker.launch("image/*")
                                        } catch (_: Throwable) {
                                            galleryPhotoError = true
                                        }
                                    }
                                },
                                onDismiss = {
                                    galleryPhotoError = false
                                    viewModel.closeSheet()
                                },
                            )

                            is Sheet.GridSettings -> GridSettingsSheet(
                                settings = state.settings,
                                onUpdate = viewModel::updateSettings,
                                onDismiss = viewModel::closeSheet,
                            )

                            is Sheet.QuickSearch -> QuickSearchSheet(
                                apps = state.installed,
                                iconLoader = viewModel::icon,
                                onLaunch = { key, bounds -> viewModel.openApp(key, bounds, hostView) },
                                onLongPress = { key -> viewModel.showAppActions(key) },
                                onDismiss = viewModel::closeSheet,
                            )

                            null -> Unit
                        }
                    }

                    BackHandler(enabled = state.sheet != null) { viewModel.closeSheet() }
                    BackHandler(enabled = state.sheet == null && state.editMode) {
                        viewModel.setEditMode(false)
                    }
                    BackHandler(enabled = state.sheet == null && !state.editMode && state.drawerOpen) {
                        viewModel.setDrawer(false)
                    }
                }
            }
        }
    }
}
