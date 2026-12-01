package com.monolith.launcher.data

/**
 * Reproduces the reference home screen: three rows of five cells followed by a
 * dock. Each cell lists candidate packages in preference order, so the layout
 * is filled with whichever of those apps are actually installed.
 */
object DefaultLayout {

    private val cells: List<List<String>> = listOf(
        // Row one (above the mountain ridge)
        listOf("com.sec.android.app.sbrowser", "com.android.chrome", "com.brave.browser"),
        listOf("com.samsung.android.app.notes", "com.google.android.keep"),
        listOf("com.samsung.android.samsungpass", "com.google.android.apps.walletnfcrel"),
        listOf("com.sec.android.gallery3d", "com.google.android.apps.photos"),
        listOf("com.sec.android.app.music", "com.spotify.music", "com.google.android.apps.youtube.music"),

        // Row two (straddling the ridge)
        listOf("com.google.android.apps.bard"),
        listOf("com.google.android.apps.dynamite", "com.google.android.apps.tachyon"),
        listOf("com.linkedin.android"),
        listOf("com.google.android.apps.docs", "com.google.android.apps.subscriptions.red"),
        listOf("com.sec.android.app.camera", "com.google.android.GoogleCamera"),

        // Row three
        listOf("com.twitter.android"),
        listOf("com.google.android.googlequicksearchbox"),
        listOf("com.google.android.youtube"),
        listOf("com.openai.chatgpt"),
    )

    private val folderCandidates = listOf(
        "com.google.android.gm",
        "com.google.android.apps.photos",
        "com.google.android.apps.bard",
        "com.google.android.apps.tachyon",
    )

    private val dockCandidates: List<List<String>> = listOf(
        listOf("com.samsung.android.dialer", "com.google.android.dialer", "com.android.dialer"),
        listOf("com.samsung.android.messaging", "com.google.android.apps.messaging"),
        listOf("com.sec.android.app.camera", "com.google.android.GoogleCamera"),
    )

    fun build(
        apps: List<AppEntry>,
        pageCapacity: Int = PAGE_CAPACITY,
    ): Pair<List<HomePage>, List<String>> {
        val used = LinkedHashSet<String>()

        fun pick(packages: List<String>): AppEntry? {
            for (pkg in packages) {
                val hit = apps.firstOrNull { it.packageName == pkg && it.key !in used } ?: continue
                used += hit.key
                return hit
            }
            return null
        }

        val dock = mutableListOf<String>()
        dockCandidates.forEach { candidates ->
            val chosen = candidates.firstNotNullOfOrNull { pkg ->
                apps.firstOrNull { it.packageName == pkg && it.key !in used }
            } ?: apps.firstOrNull { it.key !in used }
            if (chosen != null) used += chosen.key
            dock += chosen?.key.orEmpty()
        }
        while (dock.size < MAX_DOCK_SLOTS) dock += ""

        val pageOneItems = mutableListOf<HomeItem>()
        cells.forEach { candidates ->
            pick(candidates)?.let { pageOneItems += HomeItem.App(it.key) }
        }

        val folderApps = folderCandidates.mapNotNull { pkg ->
            apps.firstOrNull { it.packageName == pkg && it.key !in used }?.also { used += it.key }
        }
        if (folderApps.size >= 2) {
            pageOneItems += HomeItem.Folder(
                id = "folder.google",
                name = "Google",
                items = folderApps.map { it.key },
            )
        } else {
            folderApps.forEach { used -= it.key }
        }

        val remaining = apps.filter { it.key !in used }
        val pages = mutableListOf(paddedPage(pageOneItems, pageCapacity))
        pages += remaining.chunked(pageCapacity).map { chunk ->
            paddedPage(chunk.map { HomeItem.App(it.key) }, pageCapacity)
        }
        while (pages.size < DEFAULT_PAGE_COUNT) {
            pages += HomePage(List(pageCapacity) { null })
        }

        return pages to dock
    }

    private fun paddedPage(items: List<HomeItem>, capacity: Int): HomePage {
        val slots = MutableList<HomeItem?>(capacity) { null }
        items.take(capacity).forEachIndexed { index, item -> slots[index] = item }
        return HomePage(slots)
    }
}
