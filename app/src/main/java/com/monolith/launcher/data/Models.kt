package com.monolith.launcher.data

import com.monolith.launcher.ui.CcControl

/** A launchable activity discovered through [android.content.pm.LauncherApps]. */
data class AppEntry(
    val key: String,
    val packageName: String,
    val activityName: String,
    val label: String,
)

/** Something that can sit in a home screen cell. */
sealed interface HomeItem {
    data class App(val key: String) : HomeItem
    data class Folder(
        val id: String,
        val name: String = "Folder",
        val items: List<String> = emptyList(),
    ) : HomeItem
}

/**
 * A single home screen page with fixed sparse slots ([slots].size == columns * rows).
 * Null entries represent intentional empty spaces on the grid.
 */
data class HomePage(val slots: List<HomeItem?>) {
    val nonEmptyCount: Int get() = slots.count { it != null }
}

enum class WallpaperStyle(val title: String) {
    MONOLITH("Monolith"),
    OBSIDIAN("Obsidian"),
    MIDNIGHT("Midnight"),
    OLED_BLACK("Pure Black"),
    IOS_27_TITANIUM("iOS 27"),
}

enum class GlassThemeStyle(val title: String) {
    CLEAR("Clear Glass"),
    SMOKED("Smoked Dark"),
    FROSTED_ICE("Frosted Ice"),
    AURORA("Aurora Tint"),
    AMOLED_BLACK("AMOLED Black"),
    CYBER_NEON("Cyber Obsidian"),
    IOS_27("iOS 27 Glass"),
}

enum class IconPackStyle(val title: String, val subtitle: String) {
    LIQUID_GLASS("Liquid Glass", "iOS 26 translucent glass icons"),
    LIQUID_MONOCHROME("Liquid Mono", "Frosted white glyphs on glass"),
    DARK_BLACK("Dark / Black", "OLED pitch-black icon surfaces"),
    NOTHING_OS("Nothing OS", "High-contrast dot-minimal mono"),
    PIXEL_TONAL("Pixel Tonal", "Soft Material You pastel glass"),
    CLASSIC_COLOR("Classic OS", "Vibrant full-bleed original icons"),
    IOS_27("iOS 27 Glass", "3D Liquid Glass squircle icons"),
}

enum class IconShapeStyle(val title: String, val cornerFraction: Float) {
    SQUIRCLE("Squircle", 0.26f),
    ROUNDED("Rounded", 0.35f),
    CIRCLE("Circle", 0.50f),
    SOFT_BOX("Soft Box", 0.16f),
}

enum class ClockStyle(val title: String) {
    CLASSIC("Classic"),
    EDITORIAL("Editorial"),
    MINIMAL("Minimal"),
}

enum class ControlCenterStyle(val title: String) {
    CLASSIC("Classic Grid"),
    COMPACT("Compact Pill"),
    FOCUS("Minimal Focus"),
}

data class LauncherSettings(
    val drawerEnabled: Boolean = true,
    val gridColumns: Int = 5,
    val gridRows: Int = 4,
    val dockSlots: Int = 3,
    val showHomeLabels: Boolean = false,
    val iconScale: Float = 1.0f,
    val swipeDownSearch: Boolean = true,
    val wallpaperStyle: WallpaperStyle = WallpaperStyle.MONOLITH,
    val customWallpaperPath: String? = null,
    val liquidMonochromeIcons: Boolean = false,
    val showClockWidget: Boolean = true,
    val showSearchPill: Boolean = true,
    val doubleTapToLock: Boolean = true,
    val blurWallpaper: Boolean = false,
    val wallpaperBlurLevel: Float = 1.0f,
    val wallpaperDim: Float = 0f,
    val glassTheme: GlassThemeStyle = GlassThemeStyle.CLEAR,
    val iconShape: IconShapeStyle = IconShapeStyle.SQUIRCLE,
    val controlCenterStyle: ControlCenterStyle = ControlCenterStyle.CLASSIC,
    val showDynamicPill: Boolean = true,
    val iconPackStyle: IconPackStyle = IconPackStyle.LIQUID_GLASS,
    val widgetStackEnabled: Boolean = true,
    val autoDayNightTheme: Boolean = false,
    val spatialParallax: Boolean = true,
    val hapticsEnabled: Boolean = true,
    val focusModeEnabled: Boolean = false,
    val touchRippleEnabled: Boolean = true,
    val clockStyle: ClockStyle = ClockStyle.CLASSIC,
    val ccShowSliders: Boolean = true,
    val ccShowMedia: Boolean = true,
    val ccShowFocus: Boolean = true,
    val syncSystemWallpaper: Boolean = true,
    val globalControlCenterEdge: Boolean = false,
    val ccControls: List<String> = CcControl.DEFAULT_NAMES,
    val dockGlassEnabled: Boolean = true,
    val dockIconsGlass: Boolean = true,
    val homeIconsGlass: Boolean = true,
    val widgetsGlassEnabled: Boolean = true,
    val glassOverrideApps: Map<String, Boolean> = emptyMap(),
) {
    val pageCapacity: Int get() = gridColumns * gridRows
}

/** Full screen overlays; only one can be visible at a time. */
sealed interface Sheet {
    data class AppActions(
        val key: String,
        val onHome: Boolean,
        val dockSlot: Int?,
        val sourcePage: Int? = null,
        val sourceSlot: Int? = null,
        val sourceFolderId: String? = null,
    ) : Sheet

    data class FolderActions(val id: String, val page: Int, val slot: Int) : Sheet
    data class DockSlotPicker(val key: String) : Sheet
    data class DockPicker(val slot: Int) : Sheet
    data class FolderOpen(val id: String) : Sheet
    data class FolderAppPicker(val folderId: String) : Sheet
    data class FolderCreator(val targetPage: Int, val initialKey: String? = null) : Sheet
    data class PagePicker(val key: String, val fromPage: Int?, val fromSlot: Int?) : Sheet
    data object Settings : Sheet
    data object WallpaperPicker : Sheet
    data object GridSettings : Sheet
    data object QuickSearch : Sheet
    data object ControlCenter : Sheet
    data object HomeThemes : Sheet
}

data class TodoItem(
    val id: String,
    val text: String,
    val done: Boolean = false,
)

data class UiState(
    val apps: Map<String, AppEntry> = emptyMap(),
    val pages: List<HomePage> = emptyList(),
    val dock: List<String> = List(MAX_DOCK_SLOTS) { "" },
    val defaultHomePage: Int = 0,
    val settings: LauncherSettings = LauncherSettings(),
    val customIcons: Map<String, String> = emptyMap(),
    val ready: Boolean = false,
    val editMode: Boolean = false,
    val drawerOpen: Boolean = false,
    val query: String = "",
    val sheet: Sheet? = null,
    val homeToken: Int = 0,
    val todos: List<TodoItem> = emptyList(),
    val focusTimerEndMs: Long? = null,
) {
    val installed: List<AppEntry> get() = apps.values.sortedBy { it.label.lowercase() }

    fun entry(key: String): AppEntry? = apps[key]

    fun folder(id: String): HomeItem.Folder? = pages
        .asSequence()
        .flatMap { it.slots.asSequence() }
        .filterIsInstance<HomeItem.Folder>()
        .firstOrNull { it.id == id }
}

const val MAX_DOCK_SLOTS = 5
const val DEFAULT_PAGE_COUNT = 3
const val PAGE_CAPACITY = 20
