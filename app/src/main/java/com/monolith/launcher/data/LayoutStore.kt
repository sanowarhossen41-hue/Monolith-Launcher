package com.monolith.launcher.data

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

class LayoutStore(context: Context) {

    private val prefs = context.applicationContext
        .getSharedPreferences("monolith.home", Context.MODE_PRIVATE)

    data class StoredState(
        val pages: List<HomePage>,
        val dock: List<String>,
        val defaultHomePage: Int,
        val settings: LauncherSettings,
        val customIcons: Map<String, String> = emptyMap(),
    )

    fun hasLayout(): Boolean = prefs.getBoolean(KEY_INITIALIZED, false)

    fun read(): StoredState? {
        val raw = prefs.getString(KEY_LAYOUT, null) ?: return null
        return try {
            val root = JSONObject(raw)
            val settings = readSettings(root.optJSONObject(KEY_SETTINGS))
            val defaultPage = root.optInt(KEY_DEFAULT_PAGE, 0).coerceAtLeast(0)

            val dockValues = mutableListOf<String>()
            val dockArray = root.optJSONArray(KEY_DOCK)
            for (i in 0 until MAX_DOCK_SLOTS) {
                dockValues += dockArray?.optString(i, "").orEmpty()
            }

            val pagesArray = root.optJSONArray(KEY_PAGES) ?: JSONArray()
            val capacity = settings.pageCapacity
            val pages = (0 until pagesArray.length()).map { pageIndex ->
                val itemsArray = pagesArray.optJSONArray(pageIndex) ?: JSONArray()
                val rawSlots = (0 until itemsArray.length()).map { itemIndex ->
                    val item = itemsArray.optJSONObject(itemIndex) ?: return@map null
                    when (item.optString(KEY_TYPE)) {
                        TYPE_EMPTY -> null
                        TYPE_APP -> item.optString(KEY_KEY).takeIf { it.isNotEmpty() }
                            ?.let { HomeItem.App(it) }

                        TYPE_FOLDER -> {
                            val children = item.optJSONArray(KEY_ITEMS) ?: JSONArray()
                            val keys = (0 until children.length())
                                .map { children.optString(it) }
                                .filter { it.isNotEmpty() }
                            if (keys.isEmpty()) {
                                null
                            } else {
                                HomeItem.Folder(
                                    id = item.optString(KEY_ID, "folder"),
                                    name = item.optString(KEY_NAME, "Folder").ifBlank { "Folder" },
                                    items = keys,
                                )
                            }
                        }

                        else -> null
                    }
                }
                val normalized = MutableList<HomeItem?>(capacity) { idx ->
                    rawSlots.getOrNull(idx)
                }
                HomePage(normalized)
            }
            val customIconsMap = LinkedHashMap<String, String>()
            val customIconsObj = root.optJSONObject(KEY_CUSTOM_ICONS)
            if (customIconsObj != null) {
                val keys = customIconsObj.keys()
                while (keys.hasNext()) {
                    val k = keys.next()
                    val v = customIconsObj.optString(k, "")
                    if (k.isNotBlank() && v.isNotBlank() && v != "null") {
                        customIconsMap[k] = v
                    }
                }
            }
            StoredState(
                pages = pages,
                dock = dockValues,
                defaultHomePage = defaultPage,
                settings = settings,
                customIcons = customIconsMap,
            )
        } catch (_: Throwable) {
            null
        }
    }

    fun write(
        pages: List<HomePage>,
        dock: List<String>,
        defaultHomePage: Int,
        settings: LauncherSettings,
        customIcons: Map<String, String> = emptyMap(),
    ) {
        val root = JSONObject()
        root.put("v", 3)
        root.put(KEY_DEFAULT_PAGE, defaultHomePage)
        root.put(KEY_SETTINGS, writeSettings(settings))
        root.put(KEY_DOCK, JSONArray(dock.take(MAX_DOCK_SLOTS)))

        val pagesArray = JSONArray()
        pages.forEach { page ->
            val itemsArray = JSONArray()
            page.slots.forEach { item ->
                when (item) {
                    null -> itemsArray.put(JSONObject().put(KEY_TYPE, TYPE_EMPTY))
                    is HomeItem.App -> itemsArray.put(
                        JSONObject().put(KEY_TYPE, TYPE_APP).put(KEY_KEY, item.key),
                    )

                    is HomeItem.Folder -> itemsArray.put(
                        JSONObject()
                            .put(KEY_TYPE, TYPE_FOLDER)
                            .put(KEY_ID, item.id)
                            .put(KEY_NAME, item.name)
                            .put(KEY_ITEMS, JSONArray(item.items)),
                    )
                }
            }
            pagesArray.put(itemsArray)
        }
        root.put(KEY_PAGES, pagesArray)
        val iconsJson = JSONObject()
        customIcons.forEach { (k, v) ->
            if (k.isNotBlank() && v.isNotBlank()) iconsJson.put(k, v)
        }
        root.put(KEY_CUSTOM_ICONS, iconsJson)

        prefs.edit()
            .putString(KEY_LAYOUT, root.toString())
            .putBoolean(KEY_INITIALIZED, true)
            .apply()
    }

    private fun readSettings(obj: JSONObject?): LauncherSettings {
        if (obj == null) return LauncherSettings()
        val styleName = obj.optString(KEY_WALLPAPER, WallpaperStyle.MONOLITH.name)
        val style = WallpaperStyle.entries.firstOrNull { it.name == styleName }
            ?: WallpaperStyle.MONOLITH
        return LauncherSettings(
            drawerEnabled = obj.optBoolean(KEY_DRAWER_ENABLED, true),
            gridColumns = obj.optInt(KEY_GRID_COLS, 5).coerceIn(4, 5),
            gridRows = obj.optInt(KEY_GRID_ROWS, 4).coerceIn(4, 6),
            dockSlots = obj.optInt(KEY_DOCK_SLOTS, 3).coerceIn(3, MAX_DOCK_SLOTS),
            showHomeLabels = obj.optBoolean(KEY_SHOW_LABELS, false),
            iconScale = obj.optDouble(KEY_ICON_SCALE, 1.0).toFloat().coerceIn(0.85f, 1.15f),
            swipeDownSearch = obj.optBoolean(KEY_SWIPE_DOWN_SEARCH, true),
            wallpaperStyle = style,
            customWallpaperPath = obj.optString(KEY_CUSTOM_WALLPAPER_PATH, "")
                .takeIf { it.isNotBlank() && it != "null" },
            liquidMonochromeIcons = obj.optBoolean(KEY_LIQUID_MONOCHROME_ICONS, false),
            showClockWidget = obj.optBoolean(KEY_SHOW_CLOCK_WIDGET, true),
            showSearchPill = obj.optBoolean(KEY_SHOW_SEARCH_PILL, true),
            doubleTapToLock = obj.optBoolean(KEY_DOUBLE_TAP_LOCK, true),
        )
    }

    private fun writeSettings(s: LauncherSettings): JSONObject = JSONObject()
        .put(KEY_DRAWER_ENABLED, s.drawerEnabled)
        .put(KEY_GRID_COLS, s.gridColumns)
        .put(KEY_GRID_ROWS, s.gridRows)
        .put(KEY_DOCK_SLOTS, s.dockSlots)
        .put(KEY_SHOW_LABELS, s.showHomeLabels)
        .put(KEY_ICON_SCALE, s.iconScale.toDouble())
        .put(KEY_SWIPE_DOWN_SEARCH, s.swipeDownSearch)
        .put(KEY_WALLPAPER, s.wallpaperStyle.name)
        .put(KEY_CUSTOM_WALLPAPER_PATH, s.customWallpaperPath ?: JSONObject.NULL)
        .put(KEY_LIQUID_MONOCHROME_ICONS, s.liquidMonochromeIcons)
        .put(KEY_SHOW_CLOCK_WIDGET, s.showClockWidget)
        .put(KEY_SHOW_SEARCH_PILL, s.showSearchPill)
        .put(KEY_DOUBLE_TAP_LOCK, s.doubleTapToLock)

    private companion object {
        const val KEY_LAYOUT = "layout"
        const val KEY_INITIALIZED = "initialized"
        const val KEY_DOCK = "dock"
        const val KEY_PAGES = "pages"
        const val KEY_DEFAULT_PAGE = "defaultPage"
        const val KEY_SETTINGS = "settings"
        const val KEY_TYPE = "t"
        const val KEY_KEY = "k"
        const val KEY_ID = "id"
        const val KEY_NAME = "name"
        const val KEY_ITEMS = "items"
        const val TYPE_APP = "app"
        const val TYPE_FOLDER = "folder"
        const val TYPE_EMPTY = "empty"

        const val KEY_DRAWER_ENABLED = "drawerEnabled"
        const val KEY_GRID_COLS = "gridCols"
        const val KEY_GRID_ROWS = "gridRows"
        const val KEY_DOCK_SLOTS = "dockSlots"
        const val KEY_SHOW_LABELS = "showLabels"
        const val KEY_ICON_SCALE = "iconScale"
        const val KEY_SWIPE_DOWN_SEARCH = "swipeDownSearch"
        const val KEY_WALLPAPER = "wallpaper"
        const val KEY_CUSTOM_WALLPAPER_PATH = "customWallpaperPath"
        const val KEY_LIQUID_MONOCHROME_ICONS = "liquidMonochromeIcons"
        const val KEY_SHOW_CLOCK_WIDGET = "showClockWidget"
        const val KEY_SHOW_SEARCH_PILL = "showSearchPill"
        const val KEY_DOUBLE_TAP_LOCK = "doubleTapToLock"
        const val KEY_CUSTOM_ICONS = "customIcons"
    }
}
