package com.monolith.launcher.data

/**
 * Enforces one visible launcher placement per app. Folder membership wins over a
 * dock shortcut, and dock placement wins over a standalone home-page shortcut.
 * Empty grid cells and folder ordering are preserved.
 */
fun normalizeAppPlacements(
    pages: List<HomePage>,
    dock: List<String>,
): Pair<List<HomePage>, List<String>> {
    val folderKeys = LinkedHashSet<String>()
    val folderPages = pages.map { page ->
        HomePage(
            page.slots.map { item ->
                if (item !is HomeItem.Folder) {
                    item
                } else {
                    val uniqueItems = item.items.filter { key ->
                        key.isNotBlank() && folderKeys.add(key)
                    }
                    if (uniqueItems.isEmpty()) null else item.copy(items = uniqueItems)
                }
            },
        )
    }

    val dockKeys = LinkedHashSet<String>()
    val normalizedDock = dock.map { key ->
        if (key.isBlank() || key in folderKeys || !dockKeys.add(key)) "" else key
    }

    val homeKeys = LinkedHashSet<String>()
    val normalizedPages = folderPages.map { page ->
        HomePage(
            page.slots.map { item ->
                when (item) {
                    is HomeItem.App -> if (
                        item.key in folderKeys || item.key in dockKeys || !homeKeys.add(item.key)
                    ) {
                        null
                    } else {
                        item
                    }
                    else -> item
                }
            },
        )
    }

    return normalizedPages to normalizedDock
}
