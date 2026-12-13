package com.monolith.launcher

import android.app.Application
import android.graphics.Rect
import android.view.View
import androidx.compose.ui.graphics.ImageBitmap
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.monolith.launcher.data.AppEntry
import com.monolith.launcher.data.AppRepository
import com.monolith.launcher.data.deleteStoredCustomIcon
import com.monolith.launcher.data.DEFAULT_PAGE_COUNT
import com.monolith.launcher.data.DefaultLayout
import com.monolith.launcher.data.HomeItem
import com.monolith.launcher.data.HomePage
import com.monolith.launcher.data.LauncherSettings
import com.monolith.launcher.data.LayoutStore
import com.monolith.launcher.data.MAX_DOCK_SLOTS
import com.monolith.launcher.data.normalizeAppPlacements
import com.monolith.launcher.data.Sheet
import com.monolith.launcher.data.TodoItem
import com.monolith.launcher.data.UiState
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.UUID

class LauncherViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = AppRepository(application)
    private val store = LayoutStore(application)
    private val _state = MutableStateFlow(UiState())
    val state: StateFlow<UiState> = _state.asStateFlow()

    private var refreshJob: Job? = null

    init {
        refresh()
        repository.observeChanges { refresh() }
    }

    fun icon(key: String, sizePx: Int, monochrome: Boolean = false): ImageBitmap? = repository.icon(key, sizePx, monochrome)

    fun cachedIcon(key: String, sizePx: Int, monochrome: Boolean = false): ImageBitmap? = repository.cachedIcon(key, sizePx, monochrome)

    /** Re-reads installed apps and reconciles the stored layout with them. */
    fun refresh() {
        refreshJob?.cancel()
        refreshJob = viewModelScope.launch {
            val apps = repository.loadApps()
            val byKey = apps.associateBy { it.key }
            val stored = store.read()
            val restored = stored != null && store.hasLayout()

            var settings = stored?.settings ?: LauncherSettings()
            var defaultPage = stored?.defaultHomePage ?: 0
            var pages: List<HomePage>
            var dock: List<String>

            if (restored && stored != null) {
                pages = stored.pages.map { page ->
                    HomePage(
                        page.slots.map { item ->
                            when (item) {
                                null -> null
                                is HomeItem.App -> item.takeIf { byKey.containsKey(it.key) }
                                is HomeItem.Folder -> {
                                    val children = item.items.filter { byKey.containsKey(it) }.distinct()
                                    if (children.isEmpty()) null else item.copy(items = children)
                                }
                            }
                        },
                    )
                }
                dock = stored.dock.map { if (byKey.containsKey(it)) it else "" }
            } else {
                val built = DefaultLayout.build(apps, settings.pageCapacity)
                pages = built.first
                dock = built.second
            }

            while (dock.size < MAX_DOCK_SLOTS) dock = dock + ""
            while (pages.size < DEFAULT_PAGE_COUNT) {
                pages = pages + HomePage(List(settings.pageCapacity) { null })
            }
            val normalized = normalizeAppPlacements(pages, dock)
            pages = normalized.first
            dock = normalized.second
            if (!settings.drawerEnabled) {
                pages = populateMissingAppsOnHome(pages, apps, dock, settings.pageCapacity)
            }
            defaultPage = defaultPage.coerceIn(0, (pages.size - 1).coerceAtLeast(0))

            val todos = store.readTodos()
            val customIcons = (stored?.customIcons.orEmpty())
                .filter { (k, v) -> byKey.containsKey(k) && java.io.File(v).isFile }
            repository.setCustomIconPaths(customIcons)

            store.write(pages, dock, defaultPage, settings, customIcons)
            _state.update {
                it.copy(
                    apps = byKey,
                    pages = pages,
                    dock = dock,
                    defaultHomePage = defaultPage,
                    settings = settings,
                    customIcons = customIcons,
                    todos = todos,
                    ready = true,
                )
            }
        }
    }

    private fun persist(
        pages: List<HomePage> = _state.value.pages,
        dock: List<String> = _state.value.dock,
        defaultHomePage: Int = _state.value.defaultHomePage,
        settings: LauncherSettings = _state.value.settings,
        customIcons: Map<String, String> = _state.value.customIcons,
    ) {
        store.write(pages, dock, defaultHomePage, settings, customIcons)
    }

    fun setCustomIcon(key: String, path: String) {
        val current = _state.value
        if (!current.apps.containsKey(key)) return
        val oldPath = current.customIcons[key]
        val updated = current.customIcons.toMutableMap().apply { put(key, path) }
        repository.setCustomIconPaths(updated)
        persist(customIcons = updated)
        _state.update { it.copy(customIcons = updated, sheet = null) }
        if (oldPath != null && oldPath != path) {
            deleteStoredCustomIcon(getApplication(), oldPath)
        }
    }

    fun resetCustomIcon(key: String) {
        val current = _state.value
        val oldPath = current.customIcons[key] ?: run {
            _state.update { it.copy(sheet = null) }
            return
        }
        val updated = current.customIcons.toMutableMap().apply { remove(key) }
        repository.setCustomIconPaths(updated)
        persist(customIcons = updated)
        _state.update { it.copy(customIcons = updated, sheet = null) }
        deleteStoredCustomIcon(getApplication(), oldPath)
    }

    fun addTodo(text: String) {
        val clean = text.trim()
        if (clean.isEmpty()) return
        val updated = (_state.value.todos + TodoItem(id = UUID.randomUUID().toString(), text = clean)).takeLast(8)
        store.writeTodos(updated)
        _state.update { it.copy(todos = updated) }
    }

    fun toggleTodo(id: String) {
        val updated = _state.value.todos.map { if (it.id == id) it.copy(done = !it.done) else it }
        store.writeTodos(updated)
        _state.update { it.copy(todos = updated) }
    }

    fun removeTodo(id: String) {
        val updated = _state.value.todos.filterNot { it.id == id }
        store.writeTodos(updated)
        _state.update { it.copy(todos = updated) }
    }

    fun startFocusTimer(minutes: Int = 25) {
        val endMs = System.currentTimeMillis() + minutes * 60_000L
        _state.update { it.copy(focusTimerEndMs = endMs) }
    }

    fun stopFocusTimer() {
        _state.update { it.copy(focusTimerEndMs = null) }
    }

    fun toggleFocusMode() {
        val next = _state.value.settings.copy(focusModeEnabled = !_state.value.settings.focusModeEnabled)
        persist(settings = next)
        _state.update { it.copy(settings = next) }
    }

    fun closeSheet() {
        _state.update { it.copy(sheet = null) }
    }

    fun setEditMode(enabled: Boolean) {
        _state.update { it.copy(editMode = enabled, sheet = null, drawerOpen = false) }
    }

    fun setDrawer(open: Boolean) {
        if (open && !_state.value.settings.drawerEnabled) return
        _state.update { it.copy(drawerOpen = open, sheet = null, editMode = false, query = "") }
    }

    fun setQuery(query: String) {
        _state.update { it.copy(query = query) }
    }

    fun openApp(key: String, sourceBounds: Rect? = null, hostView: View? = null) {
        val app = _state.value.apps[key] ?: return
        _state.update { it.copy(sheet = null) }
        repository.launch(app, sourceBounds, hostView)
    }

    fun uninstallApp(key: String) {
        val app = _state.value.apps[key] ?: return
        _state.update { it.copy(sheet = null) }
        repository.uninstall(app)
    }

    fun openFolder(id: String) {
        if (_state.value.folder(id) == null) return
        _state.update { it.copy(sheet = Sheet.FolderOpen(id)) }
    }

    fun openSettings() {
        _state.update { it.copy(sheet = Sheet.Settings, drawerOpen = false) }
    }

    fun openControlCenter() {
        _state.update { it.copy(sheet = Sheet.ControlCenter, editMode = false, drawerOpen = false) }
    }

    fun openHomeThemes() {
        _state.update { it.copy(sheet = Sheet.HomeThemes, editMode = false, drawerOpen = false) }
    }

    fun openWallpaperPicker() {
        _state.update { it.copy(sheet = Sheet.WallpaperPicker) }
    }

    fun openGridSettings() {
        _state.update { it.copy(sheet = Sheet.GridSettings) }
    }

    fun openQuickSearch() {
        _state.update { it.copy(sheet = Sheet.QuickSearch, drawerOpen = false, editMode = false) }
    }

    fun openFolderCreator(targetPage: Int, initialKey: String? = null) {
        _state.update { it.copy(sheet = Sheet.FolderCreator(targetPage, initialKey)) }
    }

    fun openFolderAppPicker(folderId: String) {
        _state.update { it.copy(sheet = Sheet.FolderAppPicker(folderId)) }
    }

    fun showAppActions(
        key: String,
        sourcePage: Int? = null,
        sourceSlot: Int? = null,
        sourceFolderId: String? = null,
    ) {
        val current = _state.value
        if (!current.apps.containsKey(key)) return
        val onHome = current.pages.any { page ->
            page.slots.any { item ->
                when (item) {
                    is HomeItem.App -> item.key == key
                    is HomeItem.Folder -> key in item.items
                    null -> false
                }
            }
        }
        val dockSlot = current.dock.take(current.settings.dockSlots)
            .indexOf(key).takeIf { it >= 0 }
        _state.update {
            it.copy(
                sheet = Sheet.AppActions(
                    key = key,
                    onHome = onHome,
                    dockSlot = dockSlot,
                    sourcePage = sourcePage,
                    sourceSlot = sourceSlot,
                    sourceFolderId = sourceFolderId,
                ),
            )
        }
    }

    fun showFolderActions(id: String, page: Int, slot: Int) {
        if (_state.value.folder(id) == null) return
        _state.update { it.copy(sheet = Sheet.FolderActions(id, page, slot)) }
    }

    fun openAppInfo(key: String) {
        val app = _state.value.apps[key] ?: return
        _state.update { it.copy(sheet = null) }
        repository.openAppInfo(app)
    }

    fun showDockSlotPicker(key: String) {
        if (!_state.value.apps.containsKey(key)) return
        _state.update { it.copy(sheet = Sheet.DockSlotPicker(key)) }
    }

    fun showDockPicker(slot: Int) {
        _state.update { it.copy(sheet = Sheet.DockPicker(slot)) }
    }

    fun showPagePicker(key: String, fromPage: Int?, fromSlot: Int?) {
        _state.update { it.copy(sheet = Sheet.PagePicker(key, fromPage, fromSlot)) }
    }

    fun assignDock(slot: Int, key: String) {
        val current = _state.value
        if (!current.apps.containsKey(key) || slot !in 0 until MAX_DOCK_SLOTS) return
        val dock = current.dock.toMutableList()
        val previousSlot = dock.indexOf(key)
        if (previousSlot >= 0 && previousSlot != slot) {
            dock[previousSlot] = dock[slot]
        }
        dock[slot] = key
        val pages = removeAppKeysFromPages(current.pages, setOf(key))
        val normalized = normalizeAppPlacements(pages, dock)
        persist(pages = normalized.first, dock = normalized.second)
        _state.update {
            it.copy(pages = normalized.first, dock = normalized.second, sheet = null, drawerOpen = false)
        }
    }

    fun clearDockSlot(slot: Int) {
        val current = _state.value
        if (slot !in 0 until MAX_DOCK_SLOTS) return
        val dock = current.dock.toMutableList()
        val removedKey = dock.getOrNull(slot).orEmpty()
        dock[slot] = ""
        var pages = current.pages
        if (!current.settings.drawerEnabled && removedKey.isNotBlank()) {
            pages = populateMissingAppsOnHome(pages, current.installed, dock, current.settings.pageCapacity)
        }
        val normalized = normalizeAppPlacements(pages, dock)
        persist(pages = normalized.first, dock = normalized.second)
        _state.update { it.copy(pages = normalized.first, dock = normalized.second, sheet = null) }
    }

    fun removeFromHome(key: String, page: Int? = null, slot: Int? = null) {
        val current = _state.value
        if (!current.settings.drawerEnabled) {
            _state.update { it.copy(sheet = null) }
            return
        }
        val pages = current.pages.mapIndexed { pageIdx, homePage ->
            HomePage(
                homePage.slots.mapIndexed { slotIdx, item ->
                    when (item) {
                        is HomeItem.App -> if (item.key == key &&
                            (page == null || (pageIdx == page && slotIdx == slot))
                        ) null else item
                        is HomeItem.Folder -> if (page == null) {
                            val remaining = item.items.filterNot { it == key }
                            when {
                                remaining.isEmpty() -> null
                                remaining.size == 1 -> HomeItem.App(remaining.first())
                                else -> item.copy(items = remaining)
                            }
                        } else item
                        null -> null
                    }
                },
            )
        }
        val normalized = normalizeAppPlacements(pages, current.dock)
        persist(pages = normalized.first, dock = normalized.second)
        _state.update { it.copy(pages = normalized.first, dock = normalized.second, sheet = null) }
    }

    fun addToHome(key: String, preferredPage: Int? = null) {
        val current = _state.value
        if (!current.apps.containsKey(key)) return
        val cap = current.settings.pageCapacity
        val pages = removeAppKeysFromPages(current.pages, setOf(key))
            .map { it.slots.toMutableList() }.toMutableList()
        val dock = current.dock.map { if (it == key) "" else it }

        val targetPage = preferredPage?.coerceIn(0, (pages.size - 1).coerceAtLeast(0))
        if (targetPage != null) {
            val emptySlot = pages[targetPage].indexOfFirst { it == null }
            if (emptySlot >= 0) {
                pages[targetPage][emptySlot] = HomeItem.App(key)
                val updated = normalizeAppPlacements(pages.map { HomePage(it) }, dock)
                persist(pages = updated.first, dock = updated.second)
                _state.update {
                    it.copy(pages = updated.first, dock = updated.second, sheet = null, drawerOpen = false)
                }
                return
            }
        }

        for (p in pages.indices) {
            val emptySlot = pages[p].indexOfFirst { it == null }
            if (emptySlot >= 0) {
                pages[p][emptySlot] = HomeItem.App(key)
                val updated = normalizeAppPlacements(pages.map { HomePage(it) }, dock)
                persist(pages = updated.first, dock = updated.second)
                _state.update {
                    it.copy(pages = updated.first, dock = updated.second, sheet = null, drawerOpen = false)
                }
                return
            }
        }

        val newPage = MutableList<HomeItem?>(cap) { null }.apply { this[0] = HomeItem.App(key) }
        pages += newPage
        val updated = normalizeAppPlacements(pages.map { HomePage(it) }, dock)
        persist(pages = updated.first, dock = updated.second)
        _state.update { it.copy(pages = updated.first, dock = updated.second, sheet = null, drawerOpen = false) }
    }

    /**
     * Moves or merges an item from ([fromPage], [fromSlot]) to ([toPage], [toSlot]).
     * - Empty target: moves item directly.
     * - App dropped onto App: creates a new Folder containing both.
     * - App dropped onto Folder: appends App into the Folder.
     * - Otherwise: swaps the two cells.
     */
    fun moveItem(fromPage: Int, fromSlot: Int, toPage: Int, toSlot: Int) {
        if (fromPage == toPage && fromSlot == toSlot) return
        val current = _state.value
        if (fromPage !in current.pages.indices || toPage !in current.pages.indices) return
        val pages = current.pages.map { it.slots.toMutableList() }.toMutableList()
        if (fromSlot !in pages[fromPage].indices || toSlot !in pages[toPage].indices) return

        val source = pages[fromPage][fromSlot] ?: return
        val target = pages[toPage][toSlot]

        when {
            target == null -> {
                pages[toPage][toSlot] = source
                pages[fromPage][fromSlot] = null
            }

            source is HomeItem.App && target is HomeItem.App -> {
                val folderId = "folder.${UUID.randomUUID().toString().take(8)}"
                pages[toPage][toSlot] = HomeItem.Folder(
                    id = folderId,
                    name = "Folder",
                    items = listOf(target.key, source.key).distinct(),
                )
                pages[fromPage][fromSlot] = null
            }

            source is HomeItem.App && target is HomeItem.Folder -> {
                val merged = (target.items + source.key).distinct()
                pages[toPage][toSlot] = target.copy(items = merged)
                pages[fromPage][fromSlot] = null
            }

            else -> {
                pages[toPage][toSlot] = source
                pages[fromPage][fromSlot] = target
            }
        }

        val updated = normalizeAppPlacements(pages.map { HomePage(it) }, current.dock)
        persist(pages = updated.first, dock = updated.second)
        _state.update { it.copy(pages = updated.first, dock = updated.second) }
    }

    fun moveItemToPage(key: String, fromPage: Int?, fromSlot: Int?, targetPage: Int) {
        val current = _state.value
        if (targetPage !in current.pages.indices) return
        val source = if (fromPage != null && fromSlot != null &&
            fromPage in current.pages.indices && fromSlot in current.pages[fromPage].slots.indices
        ) current.pages[fromPage].slots[fromSlot] ?: return else HomeItem.App(key)
        val movingKey = (source as? HomeItem.App)?.key ?: key
        val pages = removeAppKeysFromPages(current.pages, setOf(movingKey))
            .map { it.slots.toMutableList() }.toMutableList()
        val dock = current.dock.map { if (it == movingKey) "" else it }
        val emptySlot = pages[targetPage].indexOfFirst { it == null }
        if (emptySlot < 0) return
        pages[targetPage][emptySlot] = source
        val updated = normalizeAppPlacements(pages.map { HomePage(it) }, dock)
        persist(pages = updated.first, dock = updated.second)
        _state.update { it.copy(pages = updated.first, dock = updated.second, sheet = null) }
    }

    fun createFolder(name: String, appKeys: List<String>, targetPage: Int) {
        val current = _state.value
        val validKeys = appKeys.filter { current.apps.containsKey(it) }.distinct()
        if (validKeys.isEmpty()) {
            closeSheet()
            return
        }
        val cleanName = name.trim().ifEmpty { "Folder" }
        val folder = HomeItem.Folder(
            id = "folder.${UUID.randomUUID().toString().take(8)}",
            name = cleanName,
            items = validKeys,
        )
        val cap = current.settings.pageCapacity
        val pages = removeAppKeysFromPages(current.pages, validKeys.toSet())
            .map { it.slots.toMutableList() }.toMutableList()
        val pageIdx = targetPage.coerceIn(0, (pages.size - 1).coerceAtLeast(0))
        val emptySlot = pages[pageIdx].indexOfFirst { it == null }
        if (emptySlot >= 0) {
            pages[pageIdx][emptySlot] = folder
        } else {
            val anyPage = pages.indexOfFirst { slotList -> slotList.any { it == null } }
            if (anyPage >= 0) {
                val slot = pages[anyPage].indexOfFirst { it == null }
                pages[anyPage][slot] = folder
            } else {
                pages += MutableList<HomeItem?>(cap) { null }.apply { this[0] = folder }
            }
        }
        val updated = normalizeAppPlacements(pages.map { HomePage(it) }, current.dock)
        persist(pages = updated.first, dock = updated.second)
        _state.update { it.copy(pages = updated.first, dock = updated.second, sheet = null) }
    }

    fun renameFolder(id: String, newName: String) {
        val clean = newName.trim().ifEmpty { "Folder" }
        val pages = _state.value.pages.map { page ->
            HomePage(
                page.slots.map { item ->
                    if (item is HomeItem.Folder && item.id == id) item.copy(name = clean) else item
                },
            )
        }
        persist(pages = pages)
        _state.update { it.copy(pages = pages) }
    }

    fun addAppsToFolder(id: String, keys: List<String>) {
        val current = _state.value
        val existingFolder = current.folder(id) ?: return
        val valid = keys.filter { current.apps.containsKey(it) }.distinct()
        val removedFromFolder = existingFolder.items.filterNot { it in valid }
        val basePages = removeAppKeysFromPages(current.pages, valid.toSet(), preserveFolderId = id)
        var pages = basePages.map { page ->
            HomePage(
                page.slots.map { item ->
                    if (item is HomeItem.Folder && item.id == id) {
                        when {
                            valid.isEmpty() -> null
                            valid.size == 1 -> HomeItem.App(valid.first())
                            else -> item.copy(items = valid)
                        }
                    } else {
                        item
                    }
                },
            )
        }
        val normalized = normalizeAppPlacements(pages, current.dock)
        pages = normalized.first
        if (!current.settings.drawerEnabled && removedFromFolder.isNotEmpty()) {
            pages = populateMissingAppsOnHome(pages, current.installed, normalized.second, current.settings.pageCapacity)
        }
        val folderStillExists = pages.any { p -> p.slots.any { it is HomeItem.Folder && it.id == id } }
        persist(pages = pages, dock = normalized.second)
        _state.update {
            it.copy(
                pages = pages,
                dock = normalized.second,
                sheet = if (folderStillExists) Sheet.FolderOpen(id) else null,
            )
        }
    }

    fun removeAppFromFolder(folderId: String, key: String, moveToHome: Boolean) {
        val current = _state.value
        val pages = current.pages.map { page ->
            HomePage(
                page.slots.map { item ->
                    if (item is HomeItem.Folder && item.id == folderId) {
                        val remaining = item.items.filterNot { it == key }
                        when {
                            remaining.isEmpty() -> null
                            remaining.size == 1 -> HomeItem.App(remaining.first())
                            else -> item.copy(items = remaining)
                        }
                    } else {
                        item
                    }
                },
            )
        }
        val normalized = normalizeAppPlacements(pages, current.dock)
        persist(pages = normalized.first, dock = normalized.second)
        val folderStillExists = normalized.first.any { p ->
            p.slots.any { it is HomeItem.Folder && it.id == folderId }
        }
        _state.update {
            it.copy(
                pages = normalized.first,
                dock = normalized.second,
                sheet = if (folderStillExists && !moveToHome) Sheet.FolderOpen(folderId) else null,
            )
        }
        if (moveToHome) {
            addToHome(key)
        }
    }

    fun dissolveFolder(folderId: String) {
        val current = _state.value
        val folder = current.folder(folderId) ?: return
        val pages = current.pages.map { page ->
            HomePage(
                page.slots.map { item ->
                    if (item is HomeItem.Folder && item.id == folderId) null else item
                },
            )
        }
        persist(pages = pages)
        _state.update { it.copy(pages = pages, sheet = null) }
        folder.items.forEach { addToHome(it) }
    }

    fun removeFolder(folderId: String) {
        val current = _state.value
        var pages = current.pages.map { page ->
            HomePage(
                page.slots.map { item ->
                    if (item is HomeItem.Folder && item.id == folderId) null else item
                },
            )
        }
        if (!current.settings.drawerEnabled) {
            pages = populateMissingAppsOnHome(pages, current.installed, current.dock, current.settings.pageCapacity)
        }
        persist(pages = pages)
        _state.update { it.copy(pages = pages, sheet = null) }
    }

    fun addPage(): Int {
        val current = _state.value
        val newPage = HomePage(List(current.settings.pageCapacity) { null })
        val pages = current.pages + newPage
        persist(pages = pages)
        _state.update { it.copy(pages = pages) }
        return pages.lastIndex
    }

    fun removePage(index: Int) {
        val current = _state.value
        if (current.pages.size <= 1 || index !in current.pages.indices) return
        val pages = current.pages.toMutableList().apply { removeAt(index) }
        val newDefault = when {
            current.defaultHomePage == index -> 0
            current.defaultHomePage > index -> current.defaultHomePage - 1
            else -> current.defaultHomePage
        }.coerceIn(0, pages.lastIndex)
        persist(pages = pages, defaultHomePage = newDefault)
        _state.update { it.copy(pages = pages, defaultHomePage = newDefault) }
    }

    fun setDefaultHomePage(index: Int) {
        val current = _state.value
        if (index !in current.pages.indices) return
        persist(defaultHomePage = index)
        _state.update { it.copy(defaultHomePage = index) }
    }

    fun updateSettings(transform: (LauncherSettings) -> LauncherSettings) {
        val current = _state.value
        val newSettings = transform(current.settings)
        var pages = current.pages
        if (newSettings.gridColumns != current.settings.gridColumns ||
            newSettings.gridRows != current.settings.gridRows
        ) {
            pages = resizePages(
                pages = pages,
                oldCols = current.settings.gridColumns,
                oldRows = current.settings.gridRows,
                newCols = newSettings.gridColumns,
                newRows = newSettings.gridRows,
            )
        }
        if (!newSettings.drawerEnabled && current.settings.drawerEnabled) {
            pages = populateMissingAppsOnHome(pages, current.installed, current.dock, newSettings.pageCapacity)
        }
        val newDefault = current.defaultHomePage.coerceIn(0, (pages.size - 1).coerceAtLeast(0))
        persist(pages = pages, defaultHomePage = newDefault, settings = newSettings)
        _state.update {
            it.copy(
                pages = pages,
                defaultHomePage = newDefault,
                settings = newSettings,
                drawerOpen = if (newSettings.drawerEnabled) it.drawerOpen else false,
            )
        }
    }

    private fun removeAppKeysFromPages(
        pages: List<HomePage>,
        keys: Set<String>,
        preserveFolderId: String? = null,
    ): List<HomePage> = pages.map { page ->
        HomePage(
            page.slots.map { item ->
                when (item) {
                    is HomeItem.App -> if (item.key in keys) null else item
                    is HomeItem.Folder -> if (item.id == preserveFolderId) {
                        item
                    } else {
                        val remaining = item.items.filterNot { it in keys }
                        when {
                            remaining.isEmpty() -> null
                            remaining.size == 1 -> HomeItem.App(remaining.first())
                            else -> item.copy(items = remaining)
                        }
                    }
                    null -> null
                }
            },
        )
    }

    private fun resizePages(
        pages: List<HomePage>,
        oldCols: Int,
        oldRows: Int,
        newCols: Int,
        newRows: Int,
    ): List<HomePage> {
        val newCapacity = newCols * newRows
        val result = mutableListOf<HomePage>()
        pages.forEach { page ->
            val resized = MutableList<HomeItem?>(newCapacity) { null }
            val overflow = mutableListOf<HomeItem>()
            for (r in 0 until oldRows) {
                for (c in 0 until oldCols) {
                    val item = page.slots.getOrNull(r * oldCols + c) ?: continue
                    if (r < newRows && c < newCols) {
                        resized[r * newCols + c] = item
                    } else {
                        overflow += item
                    }
                }
            }
            // Any extra items beyond oldCols*oldRows (defensive)
            val oldCap = oldCols * oldRows
            for (idx in oldCap until page.slots.size) {
                page.slots[idx]?.let { overflow += it }
            }
            val extraPages = mutableListOf<HomeItem>()
            overflow.forEach { item ->
                val free = resized.indexOfFirst { it == null }
                if (free >= 0) {
                    resized[free] = item
                } else {
                    extraPages += item
                }
            }
            result += HomePage(resized)
            if (extraPages.isNotEmpty()) {
                extraPages.chunked(newCapacity).forEach { chunk ->
                    val padded = MutableList<HomeItem?>(newCapacity) { idx -> chunk.getOrNull(idx) }
                    result += HomePage(padded)
                }
            }
        }
        if (result.isEmpty()) result += HomePage(List(newCapacity) { null })
        return result
    }

    private fun populateMissingAppsOnHome(
        pages: List<HomePage>,
        installed: List<AppEntry>,
        dock: List<String>,
        capacity: Int,
    ): List<HomePage> {
        val present = dock.filter { it.isNotBlank() }.toHashSet()
        pages.forEach { page ->
            page.slots.forEach { item ->
                when (item) {
                    is HomeItem.App -> present += item.key
                    is HomeItem.Folder -> present.addAll(item.items)
                    null -> Unit
                }
            }
        }
        val missing = installed.filter { it.key !in present }
        if (missing.isEmpty()) return pages

        val mutablePages = pages.map { it.slots.toMutableList() }.toMutableList()
        missing.forEach { app ->
            var placed = false
            for (p in mutablePages.indices) {
                val emptyIdx = mutablePages[p].indexOfFirst { it == null }
                if (emptyIdx >= 0) {
                    mutablePages[p][emptyIdx] = HomeItem.App(app.key)
                    placed = true
                    break
                }
            }
            if (!placed) {
                val newPage = MutableList<HomeItem?>(capacity) { null }
                newPage[0] = HomeItem.App(app.key)
                mutablePages += newPage
            }
        }
        return mutablePages.map { HomePage(it) }
    }

    /** HOME was pressed; only jump to [defaultHomePage] when launcher already had focus. */
    fun onHomePressed(returnToDefaultPage: Boolean = true) {
        _state.update {
            it.copy(
                drawerOpen = false,
                editMode = false,
                sheet = null,
                query = "",
                homeToken = if (returnToDefaultPage) it.homeToken + 1 else it.homeToken,
            )
        }
    }

    fun folderItems(id: String): List<AppEntry> = _state.value
        .folder(id)
        ?.items
        ?.mapNotNull { _state.value.apps[it] }
        .orEmpty()
}
