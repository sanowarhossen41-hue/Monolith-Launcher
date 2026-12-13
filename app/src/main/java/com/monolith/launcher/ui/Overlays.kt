package com.monolith.launcher.ui

import android.content.Intent
import android.graphics.Rect
import android.provider.Settings
import com.monolith.launcher.ScreenLockService
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.monolith.launcher.data.AppEntry
import com.monolith.launcher.data.HomeItem
import com.monolith.launcher.data.HomePage
import com.monolith.launcher.data.LauncherSettings
import com.monolith.launcher.data.MAX_DOCK_SLOTS
import com.monolith.launcher.data.GlassThemeStyle
import com.monolith.launcher.data.IconPackStyle
import com.monolith.launcher.data.IconShapeStyle
import com.monolith.launcher.data.WallpaperStyle
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
private fun Scrim(onDismiss: () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.30f))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onDismiss,
            ),
    )
}

@Composable
private fun MenuRow(
    label: String,
    onClick: () -> Unit,
    tone: Color = Color.White.copy(alpha = 0.96f),
    subtitle: String? = null,
    trailingChevron: Boolean = false,
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(if (pressed) Color.White.copy(alpha = 0.14f) else Color.Transparent)
            .clickable(
                interactionSource = interaction,
                indication = null,
                onClick = onClick,
            )
            .padding(horizontal = 16.dp, vertical = 13.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(text = label, color = tone, fontSize = 14.sp, fontWeight = FontWeight.Medium)
            if (subtitle != null) {
                Spacer(Modifier.height(2.dp))
                Text(text = subtitle, color = Color.White.copy(alpha = 0.62f), fontSize = 11.sp)
            }
        }
        if (trailingChevron) {
            Spacer(Modifier.width(8.dp))
            Text(
                text = "›",
                color = Color.White.copy(alpha = 0.52f),
                fontSize = 18.sp,
                fontWeight = FontWeight.Light,
            )
        }
    }
}

@Composable
fun AppActionsSheet(
    app: AppEntry,
    iconLoader: IconLoader,
    onHome: Boolean,
    drawerEnabled: Boolean,
    dockSlot: Int?,
    fromFolder: Boolean,
    hasCustomIcon: Boolean = false,
    glassOverride: Boolean? = null,
    defaultGlassActive: Boolean = true,
    onToggleGlass: () -> Unit = {},
    onOpen: () -> Unit,
    onChangeIcon: () -> Unit = {},
    onResetIcon: () -> Unit = {},
    onAppInfo: () -> Unit,
    onUninstall: () -> Unit,
    onMoveToPage: () -> Unit,
    onCreateFolder: () -> Unit,
    onChangeShortcut: () -> Unit,
    onClearDock: () -> Unit,
    onSendToDock: () -> Unit,
    onAddToHome: () -> Unit,
    onRemoveFromHome: () -> Unit,
    onRemoveFromFolder: () -> Unit,
    onDismiss: () -> Unit,
) {
    Box(Modifier.fillMaxSize()) {
        Scrim(onDismiss)
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 14.dp, vertical = 22.dp),
        ) {
            GlassSurface(Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 580.dp)
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 14.dp, vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    LiquidGlassGroupCard(cornerRadius = 20.dp) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            AppIconView(
                                appKey = app.key,
                                label = app.label,
                                size = 42.dp,
                                iconLoader = iconLoader,
                                onClick = onOpen,
                                onLongClick = null,
                            )
                            Spacer(Modifier.width(14.dp))
                            Text(
                                text = app.label,
                                color = Color.White,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                modifier = Modifier.weight(1f),
                            )
                            LiquidGlassPillButton(
                                text = "Open",
                                onClick = onOpen,
                                emphasized = true,
                                fontSize = 12.sp,
                                horizontalPadding = 14.dp,
                                verticalPadding = 6.dp,
                            )
                        }
                    }

                    LiquidGlassGroupCard {
                        MenuRow(
                            label = "Change icon",
                            subtitle = if (hasCustomIcon) "Custom icon active — tap to replace from Gallery" else "Pick a custom icon from Gallery",
                            onClick = onChangeIcon,
                            trailingChevron = true,
                        )
                        if (hasCustomIcon) {
                            GlassDivider()
                            MenuRow(
                                label = "Reset to default icon",
                                onClick = onResetIcon,
                                tone = Color(0xFFB3D4FF),
                            )
                        }
                        GlassDivider()
                        val glassStatusText = when (glassOverride) {
                            true -> "Forced On (Always Liquid Glass)"
                            false -> "Forced Off (Clean Icon)"
                            null -> if (defaultGlassActive) "Auto (On)" else "Auto (Off)"
                        }
                        MenuRow(
                            label = "Icon Liquid Glass",
                            subtitle = "$glassStatusText · Tap to switch",
                            onClick = onToggleGlass,
                        )
                        GlassDivider()
                        MenuRow(label = "App info", onClick = onAppInfo, trailingChevron = true)
                    }

                    LiquidGlassGroupCard {
                        if (!fromFolder) {
                            MenuRow(label = "Move to page...", onClick = onMoveToPage, trailingChevron = true)
                            GlassDivider()
                            MenuRow(label = "Create folder with app", onClick = onCreateFolder, trailingChevron = true)
                            GlassDivider()
                        }
                        if (dockSlot == null) {
                            MenuRow(label = "Send to dock", onClick = onSendToDock, trailingChevron = true)
                        } else {
                            MenuRow(label = "Change dock shortcut", onClick = onChangeShortcut, trailingChevron = true)
                            GlassDivider()
                            MenuRow(
                                label = "Remove from dock",
                                onClick = onClearDock,
                                tone = Color(0xFFFFB4B4),
                            )
                        }
                    }

                    LiquidGlassGroupCard {
                        if (fromFolder) {
                            MenuRow(
                                label = "Move out of folder",
                                onClick = onRemoveFromFolder,
                                tone = Color(0xFFFFB4B4),
                            )
                            GlassDivider()
                        } else if (onHome && drawerEnabled) {
                            MenuRow(
                                label = "Remove from home",
                                onClick = onRemoveFromHome,
                                tone = Color(0xFFFFB4B4),
                            )
                            GlassDivider()
                        } else if (!onHome) {
                            MenuRow(label = "Add to home", onClick = onAddToHome)
                            GlassDivider()
                        }
                        MenuRow(
                            label = "Uninstall",
                            onClick = onUninstall,
                            tone = Color(0xFFFFB4B4),
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun FolderActionsSheet(
    folder: HomeItem.Folder,
    onOpen: () -> Unit,
    onAddApps: () -> Unit,
    onDissolve: () -> Unit,
    onRemove: () -> Unit,
    onDismiss: () -> Unit,
) {
    Box(Modifier.fillMaxSize()) {
        Scrim(onDismiss)
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 14.dp, vertical = 22.dp),
        ) {
            GlassSurface(Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text(
                        text = folder.name,
                        color = Color.White,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                    )
                    LiquidGlassGroupCard {
                        MenuRow(label = "Open & Rename", onClick = onOpen, trailingChevron = true)
                        GlassDivider()
                        MenuRow(label = "Add apps", onClick = onAddApps, trailingChevron = true)
                        GlassDivider()
                        MenuRow(label = "Ungroup folder", onClick = onDissolve)
                    }
                    LiquidGlassGroupCard {
                        MenuRow(
                            label = "Remove folder",
                            onClick = onRemove,
                            tone = Color(0xFFFFB4B4),
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun DockSlotPickerSheet(
    app: AppEntry,
    dockSlots: Int,
    dock: List<String>,
    apps: Map<String, AppEntry>,
    iconLoader: IconLoader,
    onPick: (Int) -> Unit,
    onDismiss: () -> Unit,
) {
    Box(Modifier.fillMaxSize()) {
        Scrim(onDismiss)
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 14.dp, vertical = 22.dp),
        ) {
            GlassSurface(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(vertical = 10.dp)) {
                    Text(
                        text = "Send ${app.label} to",
                        color = Color.White.copy(alpha = 0.5f),
                        fontSize = 11.sp,
                        modifier = Modifier.padding(start = 22.dp, top = 8.dp, bottom = 6.dp),
                    )
                    repeat(dockSlots) { slot ->
                        val current = apps[dock.getOrNull(slot).orEmpty()]
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = null,
                                    onClick = { onPick(slot) },
                                )
                                .padding(horizontal = 22.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = "Dock ${slot + 1}",
                                color = Color.White.copy(alpha = 0.9f),
                                fontSize = 14.sp,
                                modifier = Modifier.width(68.dp),
                            )
                            if (current != null) {
                                AppIconView(
                                    appKey = current.key,
                                    label = current.label,
                                    size = 26.dp,
                                    iconLoader = iconLoader,
                                    onClick = { onPick(slot) },
                                    onLongClick = null,
                                )
                                Spacer(Modifier.width(10.dp))
                                Text(
                                    text = current.label,
                                    color = Color.White.copy(alpha = 0.5f),
                                    fontSize = 12.sp,
                                    maxLines = 1,
                                    modifier = Modifier.weight(1f),
                                )
                            } else {
                                Text(
                                    text = "Empty",
                                    color = Color.White.copy(alpha = 0.3f),
                                    fontSize = 12.sp,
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
fun DockPickerSheet(
    slot: Int,
    apps: Map<String, AppEntry>,
    iconLoader: IconLoader,
    onPick: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    var query by remember { mutableStateOf("") }
    val installed = remember(apps) { apps.values.sortedBy { it.label.lowercase() } }
    val filtered = remember(installed, query) {
        val trimmed = query.trim()
        if (trimmed.isEmpty()) installed else installed.filter { it.label.contains(trimmed, ignoreCase = true) }
    }

    LiquidGlassBox(
        modifier = Modifier.fillMaxSize(),
        cornerRadius = 0.dp,
        shape = RoundedCornerShape(0.dp),
        enableRefraction = false,
        surfaceTint = Color(0xFF0E121C).copy(alpha = 0.26f),
        borderAlphaScale = 0f,
        contentAlignment = Alignment.TopStart,
    ) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .systemBarsPadding()
            .padding(horizontal = 18.dp),
    ) {
        Spacer(Modifier.height(14.dp))
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Column {
                Text("Dock ${slot + 1}", color = Color.White, fontSize = 17.sp)
                Text(
                    text = "Choose a shortcut",
                    color = Color.White.copy(alpha = 0.4f),
                    fontSize = 11.sp,
                )
            }
            Spacer(Modifier.weight(1f))
            LiquidGlassPillButton(
                text = "Cancel",
                onClick = onDismiss,
                fontSize = 13.sp,
                horizontalPadding = 14.dp,
                verticalPadding = 7.dp,
            )
        }
        Spacer(Modifier.height(14.dp))
        SearchField(query = query, onQueryChange = { query = it })
        Spacer(Modifier.height(12.dp))
        AppGrid(
            apps = filtered,
            iconLoader = iconLoader,
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            onLaunch = { key, _ -> onPick(key) },
            onLongPress = null,
        )
    }
    }
}

@Composable
fun FolderOverlay(
    folder: HomeItem.Folder,
    apps: Map<String, AppEntry>,
    iconLoader: IconLoader,
    onRename: (String) -> Unit,
    onAddApps: () -> Unit,
    onLaunch: (String, Rect?) -> Unit,
    onLongPress: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    var editingName by remember(folder.id, folder.name) { mutableStateOf(folder.name) }

    Box(Modifier.fillMaxSize()) {
        Scrim(onDismiss)
        GlassSurface(
            modifier = Modifier
                .align(Alignment.Center)
                .fillMaxWidth()
                .padding(horizontal = 22.dp),
            cornerRadius = 34.dp,
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 18.dp, vertical = 22.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    BasicTextField(
                        value = editingName,
                        onValueChange = {
                            editingName = it
                            if (it.isNotBlank()) onRename(it)
                        },
                        singleLine = true,
                        textStyle = TextStyle(
                            color = Color.White,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Medium,
                        ),
                        cursorBrush = SolidColor(Color.White),
                        modifier = Modifier.weight(1f),
                    )
                    LiquidGlassPillButton(
                        text = "Edit Apps",
                        onClick = onAddApps,
                        fontSize = 12.sp,
                        horizontalPadding = 13.dp,
                        verticalPadding = 6.dp,
                        cornerRadius = 16.dp,
                    )
                }

                LazyVerticalGrid(
                    columns = GridCells.Fixed(3),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 360.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    items(folder.items, key = { it }) { key ->
                        val app = apps[key]
                        if (app != null) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                AppIconView(
                                    appKey = app.key,
                                    label = app.label,
                                    size = 56.dp,
                                    iconLoader = iconLoader,
                                    onClick = { onLaunch(app.key, null) },
                                    onClickWithBounds = { bounds -> onLaunch(app.key, bounds) },
                                    onLongClick = { onLongPress(app.key) },
                                )
                                AppLabel(app.label)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun FolderAppPickerSheet(
    title: String,
    initialSelected: List<String>,
    showNameInput: Boolean,
    apps: List<AppEntry>,
    iconLoader: IconLoader,
    onConfirm: (name: String, selectedKeys: List<String>) -> Unit,
    onDismiss: () -> Unit,
) {
    var folderName by remember { mutableStateOf("Folder") }
    var query by remember { mutableStateOf("") }
    val selected = remember { mutableStateListOf<String>().apply { addAll(initialSelected) } }

    val filtered = remember(apps, query) {
        val q = query.trim()
        if (q.isEmpty()) apps else apps.filter { it.label.contains(q, ignoreCase = true) }
    }

    LiquidGlassBox(
        modifier = Modifier.fillMaxSize(),
        cornerRadius = 0.dp,
        shape = RoundedCornerShape(0.dp),
        enableRefraction = false,
        surfaceTint = Color(0xFF0E121C).copy(alpha = 0.26f),
        borderAlphaScale = 0f,
        contentAlignment = Alignment.TopStart,
    ) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .systemBarsPadding()
            .padding(horizontal = 18.dp),
    ) {
        Spacer(Modifier.height(14.dp))
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = title,
                color = Color.White,
                fontSize = 17.sp,
                fontWeight = FontWeight.Medium,
                modifier = Modifier.weight(1f),
            )
            LiquidGlassPillButton(
                text = "Cancel",
                onClick = onDismiss,
                fontSize = 12.sp,
                horizontalPadding = 12.dp,
                verticalPadding = 7.dp,
            )
            Spacer(Modifier.width(8.dp))
            LiquidGlassPillButton(
                text = "Done (${selected.size})",
                onClick = { onConfirm(folderName, selected.toList()) },
                emphasized = true,
                fontSize = 12.sp,
                horizontalPadding = 14.dp,
                verticalPadding = 7.dp,
            )
        }

        if (showNameInput) {
            Spacer(Modifier.height(12.dp))
            LiquidGlassBox(
                modifier = Modifier.fillMaxWidth(),
                cornerRadius = 20.dp,
                shape = RoundedCornerShape(20.dp),
                enableRefraction = false,
                skipBackdropRedraw = true,
                surfaceTint = Color.White.copy(alpha = 0.08f),
                contentAlignment = Alignment.CenterStart,
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("Name:", color = Color.White.copy(alpha = 0.58f), fontSize = 13.sp)
                    Spacer(Modifier.width(10.dp))
                    BasicTextField(
                        value = folderName,
                        onValueChange = { folderName = it },
                        singleLine = true,
                        textStyle = TextStyle(color = Color.White, fontSize = 14.sp),
                        cursorBrush = SolidColor(Color.White),
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }

        Spacer(Modifier.height(12.dp))
        SearchField(query = query, onQueryChange = { query = it })
        Spacer(Modifier.height(10.dp))

        LazyVerticalGrid(
            columns = GridCells.Fixed(4),
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            contentPadding = PaddingValues(top = 8.dp, bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            items(filtered, key = { it.key }) { app ->
                val isSelected = app.key in selected
                val tileContent: @Composable () -> Unit = {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.padding(vertical = 8.dp, horizontal = 4.dp),
                    ) {
                        AppIconView(
                            appKey = app.key,
                            label = app.label,
                            size = 48.dp,
                            iconLoader = iconLoader,
                            onClick = {
                                if (isSelected) selected.remove(app.key) else selected.add(app.key)
                            },
                            onLongClick = null,
                        )
                        AppLabel(app.label)
                    }
                }
                if (isSelected) {
                    LiquidGlassBox(
                        modifier = Modifier.clickable { selected.remove(app.key) },
                        cornerRadius = 18.dp,
                        shape = RoundedCornerShape(18.dp),
                        enableRefraction = false,
                        skipBackdropRedraw = true,
                        surfaceTint = Color.White.copy(alpha = 0.20f),
                        borderAlphaScale = 1.35f,
                    ) {
                        tileContent()
                    }
                } else {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(18.dp))
                            .clickable { selected.add(app.key) },
                        contentAlignment = Alignment.Center,
                    ) {
                        tileContent()
                    }
                }
            }
        }
    }
    }
}

@Composable
fun PagePickerSheet(
    pages: List<HomePage>,
    onPick: (Int) -> Unit,
    onDismiss: () -> Unit,
) {
    Box(Modifier.fillMaxSize()) {
        Scrim(onDismiss)
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 14.dp, vertical = 22.dp),
        ) {
            GlassSurface(Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text(
                        text = "Move to page",
                        color = Color.White.copy(alpha = 0.72f),
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(horizontal = 6.dp),
                    )
                    LiquidGlassGroupCard {
                        pages.forEachIndexed { index, page ->
                            val free = page.slots.count { it == null }
                            MenuRow(
                                label = "Page ${index + 1}",
                                subtitle = "$free empty slots",
                                onClick = { onPick(index) },
                                trailingChevron = true,
                            )
                            if (index < pages.lastIndex) GlassDivider()
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun SettingsSheet(
    settings: LauncherSettings,
    onUpdate: ((LauncherSettings) -> LauncherSettings) -> Unit,
    onOpenGridSettings: () -> Unit,
    onOpenWallpaperPicker: () -> Unit,
    onOpenHomeThemes: () -> Unit = {},
    onOpenControlCenter: () -> Unit = {},
    onDismiss: () -> Unit,
) {
    Box(Modifier.fillMaxSize()) {
        Scrim(onDismiss)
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
                        .heightIn(max = 580.dp)
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 14.dp, vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 6.dp, vertical = 2.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "Monolith Settings",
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

                    val lockServiceActive = ScreenLockService.isEnabled()
                    val settingsCtx = LocalContext.current

                    LiquidGlassGroupCard {
                        SettingsToggleRow(
                            title = "App Drawer Mode",
                            subtitle = if (settings.drawerEnabled) {
                                "On — Swipe up to open app drawer"
                            } else {
                                "Off — All apps live directly on home pages"
                            },
                            checked = settings.drawerEnabled,
                            onCheckedChange = { enabled ->
                                onUpdate { it.copy(drawerEnabled = enabled) }
                            },
                        )
                        GlassDivider()
                        SettingsToggleRow(
                            title = "Swipe Down for Search",
                            subtitle = "Quickly search apps from anywhere on home",
                            checked = settings.swipeDownSearch,
                            onCheckedChange = { enabled ->
                                onUpdate { it.copy(swipeDownSearch = enabled) }
                            },
                        )
                        GlassDivider()
                        SettingsToggleRow(
                            title = "Double Tap to Turn Off Screen",
                            subtitle = when {
                                !settings.doubleTapToLock -> "Off"
                                lockServiceActive -> "Active — Double tap empty home space to sleep"
                                else -> "Enable Monolith in Accessibility Settings to activate"
                            },
                            checked = settings.doubleTapToLock,
                            onCheckedChange = { enabled ->
                                onUpdate { it.copy(doubleTapToLock = enabled) }
                                if (enabled && !ScreenLockService.isEnabled()) {
                                    val intent = Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS).apply {
                                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                    }
                                    try {
                                        settingsCtx.startActivity(intent)
                                    } catch (_: Throwable) {
                                    }
                                }
                            },
                        )
                    }

                    LiquidGlassGroupCard {
                        Column(Modifier.padding(horizontal = 16.dp, vertical = 14.dp)) {
                            Text(
                                text = "Liquid Glass Customizer",
                                color = Color.White.copy(alpha = 0.96f),
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold,
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = "Choose which areas stay in Liquid Glass",
                                color = Color.White.copy(alpha = 0.56f),
                                fontSize = 11.sp,
                            )
                            Spacer(Modifier.height(10.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                val allGlass = settings.dockGlassEnabled && settings.dockIconsGlass && settings.homeIconsGlass && settings.widgetsGlassEnabled
                                val dockOnly = settings.dockGlassEnabled && settings.dockIconsGlass && !settings.homeIconsGlass && !settings.widgetsGlassEnabled
                                val noGlass = !settings.dockGlassEnabled && !settings.dockIconsGlass && !settings.homeIconsGlass && !settings.widgetsGlassEnabled
                                ChoiceChip(
                                    label = "All Glass",
                                    selected = allGlass,
                                    onClick = {
                                        onUpdate {
                                            it.copy(
                                                dockGlassEnabled = true,
                                                dockIconsGlass = true,
                                                homeIconsGlass = true,
                                                widgetsGlassEnabled = true,
                                            )
                                        }
                                    },
                                )
                                ChoiceChip(
                                    label = "Dock Only",
                                    selected = dockOnly,
                                    onClick = {
                                        onUpdate {
                                            it.copy(
                                                dockGlassEnabled = true,
                                                dockIconsGlass = true,
                                                homeIconsGlass = false,
                                                widgetsGlassEnabled = false,
                                            )
                                        }
                                    },
                                )
                                ChoiceChip(
                                    label = "Clean (Off)",
                                    selected = noGlass,
                                    onClick = {
                                        onUpdate {
                                            it.copy(
                                                dockGlassEnabled = false,
                                                dockIconsGlass = false,
                                                homeIconsGlass = false,
                                                widgetsGlassEnabled = false,
                                            )
                                        }
                                    },
                                )
                            }
                        }
                        GlassDivider()
                        SettingsToggleRow(
                            title = "Dock Bar Liquid Glass",
                            subtitle = "Frosted glass capsule behind favorite dock",
                            checked = settings.dockGlassEnabled,
                            onCheckedChange = { v -> onUpdate { it.copy(dockGlassEnabled = v) } },
                        )
                        GlassDivider()
                        SettingsToggleRow(
                            title = "Dock Favorite Icons Glass",
                            subtitle = "Liquid Glass tile & bevel on dock icons",
                            checked = settings.dockIconsGlass,
                            onCheckedChange = { v -> onUpdate { it.copy(dockIconsGlass = v) } },
                        )
                        GlassDivider()
                        SettingsToggleRow(
                            title = "Home Screen Icons Glass",
                            subtitle = "Liquid Glass tile & bevel on home apps & folders",
                            checked = settings.homeIconsGlass,
                            onCheckedChange = { v -> onUpdate { it.copy(homeIconsGlass = v) } },
                        )
                        GlassDivider()
                        SettingsToggleRow(
                            title = "Clock & Search Pill Glass",
                            subtitle = "Liquid Glass cards behind top clock & search pill",
                            checked = settings.widgetsGlassEnabled,
                            onCheckedChange = { v -> onUpdate { it.copy(widgetsGlassEnabled = v) } },
                        )
                    }

                    LiquidGlassGroupCard {
                        SettingsToggleRow(
                            title = "Show App Labels on Home",
                            subtitle = "Display app and folder names under icons",
                            checked = settings.showHomeLabels,
                            onCheckedChange = { show ->
                                onUpdate { it.copy(showHomeLabels = show) }
                            },
                        )
                        GlassDivider()
                        SettingsToggleRow(
                            title = "Liquid Monochrome Icons",
                            subtitle = if (settings.liquidMonochromeIcons) {
                                "Frosted white silhouettes inside Liquid Glass tiles"
                            } else {
                                "Original color icons inside Liquid Glass tiles"
                            },
                            checked = settings.liquidMonochromeIcons,
                            onCheckedChange = { mono ->
                                onUpdate { it.copy(liquidMonochromeIcons = mono, iconPackStyle = if (mono) IconPackStyle.LIQUID_MONOCHROME else IconPackStyle.LIQUID_GLASS) }
                            },
                        )
                        GlassDivider()
                        SettingsToggleRow(
                            title = "Clock & Date Glass Widget",
                            subtitle = "Floating Liquid Glass clock at the top of home",
                            checked = settings.showClockWidget,
                            onCheckedChange = { show ->
                                onUpdate { it.copy(showClockWidget = show) }
                            },
                        )
                        GlassDivider()
                        SettingsToggleRow(
                            title = "Floating Search Pill",
                            subtitle = "Compact Liquid Glass search pill above the dock",
                            checked = settings.showSearchPill,
                            onCheckedChange = { show ->
                                onUpdate { it.copy(showSearchPill = show) }
                            },
                        )
                    }

                    LiquidGlassGroupCard {
                        Column(Modifier.padding(horizontal = 16.dp, vertical = 14.dp)) {
                            Text(
                                text = "Icon Size",
                                color = Color.White.copy(alpha = 0.96f),
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Medium,
                            )
                            Spacer(Modifier.height(10.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                listOf(
                                    "S" to 0.88f,
                                    "M" to 1.0f,
                                    "L" to 1.14f,
                                    "XL" to 1.26f,
                                    "Max" to 1.38f,
                                ).forEach { (label, scale) ->
                                    val active = kotlin.math.abs(settings.iconScale - scale) < 0.04f
                                    ChoiceChip(
                                        label = label,
                                        selected = active,
                                        onClick = { onUpdate { it.copy(iconScale = scale) } },
                                    )
                                }
                            }
                        }
                    }

                    LiquidGlassGroupCard {
                        SettingsToggleRow(
                            title = "Dynamic Status Pill",
                            subtitle = "iOS-style battery & Control Center pill at top",
                            checked = settings.showDynamicPill,
                            onCheckedChange = { show ->
                                onUpdate { it.copy(showDynamicPill = show) }
                            },
                        )
                        GlassDivider()
                        MenuRow(
                            label = "Control Center",
                            subtitle = "${settings.controlCenterStyle.title} · Quick toggles & volume",
                            onClick = onOpenControlCenter,
                            trailingChevron = true,
                        )
                        GlassDivider()
                        val isIos27Active = settings.wallpaperStyle == WallpaperStyle.IOS_27_TITANIUM &&
                            settings.glassTheme == GlassThemeStyle.IOS_27 &&
                            settings.iconPackStyle == IconPackStyle.IOS_27
                        MenuRow(
                            label = "iOS 27 Theme",
                            subtitle = if (isIos27Active) {
                                "Active — Titanium Glass · 3D Squircle Icons · Frosted Dock"
                            } else {
                                "Tap to apply exact iOS 27 icons, dock & Liquid Glass"
                            },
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
                            trailingChevron = !isIos27Active,
                        )
                        GlassDivider()
                        MenuRow(
                            label = "Home Design Studio",
                            subtitle = "${settings.glassTheme.title} · ${settings.iconShape.title}",
                            onClick = onOpenHomeThemes,
                            trailingChevron = true,
                        )
                        GlassDivider()
                        MenuRow(
                            label = "Grid & Dock Layout",
                            subtitle = "${settings.gridColumns}×${settings.gridRows} grid · ${settings.dockSlots} dock shortcuts",
                            onClick = onOpenGridSettings,
                            trailingChevron = true,
                        )
                        GlassDivider()
                        MenuRow(
                            label = "Wallpaper Style",
                            subtitle = settings.wallpaperStyle.title,
                            onClick = onOpenWallpaperPicker,
                            trailingChevron = true,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingsToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(if (pressed) Color.White.copy(alpha = 0.08f) else Color.Transparent)
            .clickable(
                interactionSource = interaction,
                indication = null,
                onClick = { onCheckedChange(!checked) },
            )
            .padding(horizontal = 18.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(
                text = title,
                color = Color.White.copy(alpha = 0.94f),
                fontSize = 14.sp,
                fontWeight = FontWeight.Medium,
            )
            Spacer(Modifier.height(2.dp))
            Text(text = subtitle, color = Color.White.copy(alpha = 0.56f), fontSize = 11.sp)
        }
        Spacer(Modifier.width(12.dp))
        LiquidGlassToggle(
            checked = checked,
            onCheckedChange = onCheckedChange,
        )
    }
}

@Composable
private fun ChoiceChip(label: String, selected: Boolean, onClick: () -> Unit) {
    LiquidGlassChip(label = label, selected = selected, onClick = onClick)
}

@Composable
fun GridSettingsSheet(
    settings: LauncherSettings,
    onUpdate: ((LauncherSettings) -> LauncherSettings) -> Unit,
    onDismiss: () -> Unit,
) {
    Box(Modifier.fillMaxSize()) {
        Scrim(onDismiss)
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 14.dp, vertical = 22.dp),
        ) {
            GlassSurface(Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 6.dp, vertical = 2.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "Grid & Dock",
                            color = Color.White,
                            fontSize = 17.sp,
                            fontWeight = FontWeight.SemiBold,
                        )
                        LiquidGlassPillButton(
                            text = "Done",
                            onClick = onDismiss,
                            emphasized = true,
                            fontSize = 12.sp,
                            horizontalPadding = 14.dp,
                            verticalPadding = 6.dp,
                        )
                    }
                    LiquidGlassGroupCard {
                        Column(Modifier.padding(horizontal = 16.dp, vertical = 14.dp)) {
                            Text("Columns", color = Color.White.copy(alpha = 0.72f), fontSize = 12.sp, fontWeight = FontWeight.Medium)
                            Spacer(Modifier.height(8.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                listOf(4, 5).forEach { cols ->
                                    ChoiceChip(
                                        label = "$cols Columns",
                                        selected = settings.gridColumns == cols,
                                        onClick = { onUpdate { it.copy(gridColumns = cols) } },
                                    )
                                }
                            }
                        }
                    }
                    LiquidGlassGroupCard {
                        Column(Modifier.padding(horizontal = 16.dp, vertical = 14.dp)) {
                            Text("Rows", color = Color.White.copy(alpha = 0.72f), fontSize = 12.sp, fontWeight = FontWeight.Medium)
                            Spacer(Modifier.height(8.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                listOf(4, 5, 6).forEach { rows ->
                                    ChoiceChip(
                                        label = "$rows Rows",
                                        selected = settings.gridRows == rows,
                                        onClick = { onUpdate { it.copy(gridRows = rows) } },
                                    )
                                }
                            }
                        }
                    }
                    LiquidGlassGroupCard {
                        Column(Modifier.padding(horizontal = 16.dp, vertical = 14.dp)) {
                            Text("Dock Shortcuts", color = Color.White.copy(alpha = 0.72f), fontSize = 12.sp, fontWeight = FontWeight.Medium)
                            Spacer(Modifier.height(8.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                (3..MAX_DOCK_SLOTS).forEach { count ->
                                    ChoiceChip(
                                        label = "$count Icons",
                                        selected = settings.dockSlots == count,
                                        onClick = { onUpdate { it.copy(dockSlots = count) } },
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

@Composable
fun WallpaperPickerSheet(
    current: WallpaperStyle,
    customWallpaperPath: String?,
    blurWallpaper: Boolean = false,
    wallpaperBlurLevel: Float = 1.0f,
    wallpaperDim: Float = 0f,
    savingPhoto: Boolean,
    photoError: Boolean,
    onToggleBlur: (Boolean) -> Unit = {},
    onSelectBlurLevel: (Float) -> Unit = {},
    onSelectDim: (Float) -> Unit = {},
    onSelect: (WallpaperStyle) -> Unit,
    onPickFromGallery: () -> Unit,
    onDismiss: () -> Unit,
) {

    Box(Modifier.fillMaxSize()) {
        Scrim(onDismiss)
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 14.dp, vertical = 22.dp),
        ) {
            GlassSurface(Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 580.dp)
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp, vertical = 16.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "Wallpaper Style",
                            color = Color.White,
                            fontSize = 17.sp,
                            fontWeight = FontWeight.SemiBold,
                        )
                        LiquidGlassPillButton(
                            text = "Done",
                            onClick = onDismiss,
                            emphasized = true,
                            fontSize = 12.sp,
                            horizontalPadding = 14.dp,
                            verticalPadding = 6.dp,
                        )
                    }
                    Spacer(Modifier.height(14.dp))
                    LiquidGlassGroupCard {
                        MenuRow(
                            label = if (savingPhoto) "Loading photo…" else "Choose from Gallery",
                            subtitle = if (customWallpaperPath == null) {
                                "Select a photo from Gallery or Photos"
                            } else {
                                "A custom photo wallpaper is currently selected"
                            },
                            tone = Color(0xFFC2DCFF),
                            onClick = onPickFromGallery,
                            trailingChevron = true,
                        )
                    }
                    if (photoError) {
                        Text(
                            text = "Could not load that photo. Please try another image.",
                            color = Color(0xFFFFB4AB),
                            fontSize = 12.sp,
                            modifier = Modifier.padding(horizontal = 22.dp, vertical = 4.dp),
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        WallpaperStyle.entries.forEach { style ->
                            val selected = customWallpaperPath == null && style == current
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .clickable { onSelect(style) },
                                horizontalAlignment = Alignment.CenterHorizontally,
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(88.dp)
                                        .clip(RoundedCornerShape(16.dp))
                                        .border(
                                            width = if (selected) 2.dp else 1.dp,
                                            color = if (selected) Color.White else Color.White.copy(alpha = 0.16f),
                                            shape = RoundedCornerShape(16.dp),
                                        ),
                                ) {
                                    Wallpaper(style = style, modifier = Modifier.fillMaxSize())
                                }
                                Spacer(Modifier.height(6.dp))
                                Text(
                                    text = style.title,
                                    color = if (selected) Color.White else Color.White.copy(alpha = 0.6f),
                                    fontSize = 11.sp,
                                    maxLines = 1,
                                )
                            }
                        }
                    }

                    Spacer(Modifier.height(14.dp))
                    LiquidGlassGroupCard {
                        SettingsToggleRow(
                            title = "Blur Home Background",
                            subtitle = if (blurWallpaper) {
                                "On — Smooth frosted blur behind home icons"
                            } else {
                                "Off — Sharp original wallpaper"
                            },
                            checked = blurWallpaper,
                            onCheckedChange = onToggleBlur,
                        )
                        if (blurWallpaper) {
                            GlassDivider()
                            Column(Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
                                Text(
                                    text = "Blur Strength",
                                    color = Color.White.copy(alpha = 0.80f),
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Medium,
                                )
                                Spacer(Modifier.height(8.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    listOf("Light" to 0.55f, "Medium" to 1.0f, "Heavy" to 1.6f)
                                        .forEach { (label, lvl) ->
                                            val active = kotlin.math.abs(wallpaperBlurLevel - lvl) < 0.15f
                                            ChoiceChip(
                                                label = label,
                                                selected = active,
                                                onClick = { onSelectBlurLevel(lvl) },
                                            )
                                        }
                                }
                            }
                        }
                        GlassDivider()
                        Column(Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
                            Text(
                                text = "Background Dim",
                                color = Color.White.copy(alpha = 0.80f),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium,
                            )
                            Spacer(Modifier.height(8.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                listOf("None" to 0f, "Soft" to 0.22f, "Dark" to 0.42f)
                                    .forEach { (label, dim) ->
                                        val active = kotlin.math.abs(wallpaperDim - dim) < 0.05f
                                        ChoiceChip(
                                            label = label,
                                            selected = active,
                                            onClick = { onSelectDim(dim) },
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

@Composable
fun QuickSearchSheet(
    apps: List<AppEntry>,
    iconLoader: IconLoader,
    onLaunch: (String, Rect?) -> Unit,
    onLongPress: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    var query by remember { mutableStateOf("") }
    val filtered = remember(apps, query) {
        val q = query.trim()
        if (q.isEmpty()) apps else apps.filter { it.label.contains(q, ignoreCase = true) }
    }

    LiquidGlassBox(
        modifier = Modifier.fillMaxSize(),
        cornerRadius = 0.dp,
        shape = RoundedCornerShape(0.dp),
        enableRefraction = false,
        surfaceTint = Color(0xFF0E121C).copy(alpha = 0.26f),
        borderAlphaScale = 0f,
        contentAlignment = Alignment.TopStart,
    ) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .systemBarsPadding()
            .padding(horizontal = 18.dp),
    ) {
        Spacer(Modifier.height(14.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            SearchField(
                query = query,
                onQueryChange = { query = it },
                placeholder = "Quick search apps...",
                modifier = Modifier.weight(1f),
            )
            Spacer(Modifier.width(10.dp))
            LiquidGlassPillButton(
                text = "Close",
                onClick = onDismiss,
                fontSize = 12.sp,
                horizontalPadding = 14.dp,
                verticalPadding = 7.dp,
            )
        }
        Spacer(Modifier.height(12.dp))
        AppGrid(
            apps = filtered,
            iconLoader = iconLoader,
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            onLaunch = onLaunch,
            onLongPress = onLongPress,
        )
    }
    }
}
