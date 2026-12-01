package com.monolith.launcher

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Color
import androidx.test.core.app.ApplicationProvider
import com.monolith.launcher.data.AppEntry
import com.monolith.launcher.data.DefaultLayout
import com.monolith.launcher.data.HomeItem
import com.monolith.launcher.data.HomePage
import com.monolith.launcher.data.LauncherSettings
import com.monolith.launcher.data.LayoutStore
import com.monolith.launcher.data.MAX_DOCK_SLOTS
import com.monolith.launcher.data.PAGE_CAPACITY
import com.monolith.launcher.data.WallpaperStyle
import com.monolith.launcher.data.normalizeAppPlacements
import com.monolith.launcher.ui.computeWallpaperLuminance
import com.monolith.launcher.ui.sampleBitmapLuminance
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class LauncherLogicTest {

    private fun entry(packageName: String): AppEntry =
        AppEntry(key = "$packageName/.Main", packageName = packageName, activityName = "$packageName.Main", label = packageName)

    @Test
    fun defaultLayoutMatchesReferenceGrid() {
        val packages = listOf(
            "com.sec.android.app.sbrowser",
            "com.samsung.android.app.notes",
            "com.samsung.android.samsungpass",
            "com.sec.android.gallery3d",
            "com.sec.android.app.music",
            "com.google.android.apps.bard",
            "com.google.android.apps.dynamite",
            "com.linkedin.android",
            "com.google.android.apps.docs",
            "com.sec.android.app.camera",
            "com.twitter.android",
            "com.google.android.googlequicksearchbox",
            "com.google.android.youtube",
            "com.openai.chatgpt",
            "com.google.android.gm",
            "com.google.android.apps.photos",
            "com.google.android.apps.tachyon",
            "com.samsung.android.dialer",
            "com.samsung.android.messaging",
        )
        val (pages, dock) = DefaultLayout.build(packages.map { entry(it) })

        assertEquals(3, pages.size)
        assertEquals(14, pages.first().nonEmptyCount)
        assertTrue(pages.first().slots[13] is HomeItem.Folder)
        assertEquals(MAX_DOCK_SLOTS, dock.size)
        assertEquals("com.samsung.android.dialer/.Main", dock[0])
        assertEquals("com.samsung.android.messaging/.Main", dock[1])
        assertEquals("com.sec.android.app.camera/.Main", dock[2])
        val placedKeys = pages.flatMap { page ->
            page.slots.flatMap { item ->
                when (item) {
                    is HomeItem.App -> listOf(item.key)
                    is HomeItem.Folder -> item.items
                    null -> emptyList()
                }
            }
        } + dock.filter { it.isNotBlank() }
        assertEquals(placedKeys.size, placedKeys.toSet().size)
    }

    @Test
    fun savedPlacementsPreferFolderThenDockThenHomeAndRemoveDuplicateApps() {
        val pages = listOf(
            HomePage(
                listOf(
                    HomeItem.App("a/.Main"),
                    HomeItem.App("b/.Main"),
                    HomeItem.Folder("one", "One", listOf("b/.Main", "c/.Main")),
                    HomeItem.Folder("two", "Two", listOf("c/.Main", "d/.Main")),
                    HomeItem.App("f/.Main"),
                ),
            ),
        )
        val dock = listOf("a/.Main", "d/.Main", "e/.Main", "e/.Main", "")

        val (cleanPages, cleanDock) = normalizeAppPlacements(pages, dock)

        assertEquals(
            listOf(
                null,
                null,
                HomeItem.Folder("one", "One", listOf("b/.Main", "c/.Main")),
                HomeItem.Folder("two", "Two", listOf("d/.Main")),
                HomeItem.App("f/.Main"),
            ),
            cleanPages.single().slots,
        )
        assertEquals(listOf("a/.Main", "", "e/.Main", "", ""), cleanDock)
    }

    @Test
    fun layoutRoundTripsThroughStorage() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        context.getSharedPreferences("monolith.home", Context.MODE_PRIVATE).edit().clear().commit()
        val store = LayoutStore(context)
        val slots = MutableList<HomeItem?>(PAGE_CAPACITY) { null }.apply {
            this[0] = HomeItem.App("a/.Main")
            this[4] = HomeItem.Folder("folder.google", "Google", listOf("b/.Main", "c/.Main"))
        }
        val pages = listOf(HomePage(slots))
        val dock = listOf("a/.Main", "", "c/.Main", "", "")
        val settings = LauncherSettings(
            drawerEnabled = false,
            showHomeLabels = true,
            customWallpaperPath = "/tmp/monolith-test-wallpaper.image",
            liquidMonochromeIcons = true,
            showClockWidget = false,
            showSearchPill = false,
        )
        val customIcons = mapOf("a/.Main" to "/tmp/custom-icon-a.png")
        store.write(pages, dock, defaultHomePage = 0, settings = settings, customIcons = customIcons)

        val restored = store.read()
        assertEquals(pages, restored?.pages)
        assertEquals(dock, restored?.dock)
        assertEquals(settings, restored?.settings)
        assertEquals(customIcons, restored?.customIcons)
        assertTrue(store.hasLayout())
    }

    @Test
    fun topStripLuminanceSwitchesStatusBarAppropriately() {
        assertTrue(computeWallpaperLuminance(WallpaperStyle.MONOLITH, null).useLightStatusBarIcons)
        assertFalse(computeWallpaperLuminance(WallpaperStyle.OBSIDIAN, null).useLightStatusBarIcons)
        assertFalse(computeWallpaperLuminance(WallpaperStyle.MIDNIGHT, null).useLightStatusBarIcons)
        assertFalse(computeWallpaperLuminance(WallpaperStyle.OLED_BLACK, null).useLightStatusBarIcons)

        val brightBitmap = Bitmap.createBitmap(100, 200, Bitmap.Config.ARGB_8888).apply {
            eraseColor(Color.WHITE)
        }
        assertTrue(sampleBitmapLuminance(brightBitmap).useLightStatusBarIcons)
        brightBitmap.recycle()

        val darkBitmap = Bitmap.createBitmap(100, 200, Bitmap.Config.ARGB_8888).apply {
            eraseColor(Color.rgb(16, 18, 24))
        }
        assertFalse(sampleBitmapLuminance(darkBitmap).useLightStatusBarIcons)
        darkBitmap.recycle()
    }
}
