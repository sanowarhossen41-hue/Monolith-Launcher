package com.monolith.launcher.data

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
}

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
