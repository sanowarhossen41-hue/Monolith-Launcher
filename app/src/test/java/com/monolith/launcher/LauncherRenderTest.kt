package com.monolith.launcher

import android.graphics.Bitmap
import android.graphics.Canvas
import android.view.View
import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.unit.IntSize
import com.monolith.launcher.data.AppEntry
import com.monolith.launcher.data.HomeItem
import com.monolith.launcher.data.HomePage
import com.monolith.launcher.data.MAX_DOCK_SLOTS
import com.monolith.launcher.data.PAGE_CAPACITY
import com.monolith.launcher.data.UiState
import com.monolith.launcher.ui.HomeScreen
import com.monolith.launcher.ui.LocalLiquidMonochrome
import com.monolith.launcher.ui.LocalWallpaperBackdrop
import com.monolith.launcher.ui.MonolithTheme
import com.monolith.launcher.ui.Wallpaper
import com.monolith.launcher.ui.WallpaperBackdropState
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w411dp-h891dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class LauncherRenderTest {

    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private fun entry(name: String): AppEntry {
        val pkg = "com.example.${name.lowercase()}"
        return AppEntry(key = "$pkg/.Main", packageName = pkg, activityName = "$pkg.Main", label = name)
    }

    @Test
    fun homeScreenRendersReferenceArrangement() {
        val gridApps = listOf(
            "Browser", "Notes", "Pass", "Gallery", "Music",
            "Gemini", "Chat", "LinkedIn", "Drive", "Camera",
            "X", "Google", "YouTube", "ChatGPT",
        ).map { entry(it) }
        val folderApps = listOf("Gmail", "Photos", "Gemini", "Meet").map { entry(it) }
        val dockApps = listOf("Phone", "Messages", "Camera").map { entry(it) }

        val items = gridApps.map { HomeItem.App(it.key) } +
            HomeItem.Folder("folder.google", "Google", folderApps.map { it.key })
        val pageOneSlots = MutableList<HomeItem?>(PAGE_CAPACITY) { idx -> items.getOrNull(idx) }

        val state = UiState(
            apps = (gridApps + folderApps + dockApps).associateBy { it.key },
            pages = listOf(
                HomePage(pageOneSlots),
                HomePage(List(PAGE_CAPACITY) { null }),
                HomePage(List(PAGE_CAPACITY) { null }),
            ),
            dock = List(MAX_DOCK_SLOTS) { index -> dockApps.getOrNull(index)?.key.orEmpty() },
            ready = true,
        )

        compose.setContent {
            MonolithTheme {
                CompositionLocalProvider(
                    LocalWallpaperBackdrop provides WallpaperBackdropState(
                        screenSize = IntSize(1233, 2673),
                        wallpaperStyle = state.settings.wallpaperStyle,
                    ),
                    LocalLiquidMonochrome provides state.settings.liquidMonochromeIcons,
                ) {
                    Box(Modifier.fillMaxSize()) {
                        Wallpaper(state.settings.wallpaperStyle, Modifier.fillMaxSize())
                        HomeScreen(
                            state = state,
                            iconLoader = { _, _, _ -> null },
                            onOpenApp = { _, _ -> },
                            onLongPressApp = { _, _, _ -> },
                            onOpenFolder = {},
                            onLongPressFolder = { _, _, _ -> },
                            onMoveItem = { _, _, _, _ -> },
                            onLongPressDock = { _, _ -> },
                            onEmptyDockSlot = {},
                            onDrawerDragDelta = {},
                            onDrawerDragEnd = {},
                            onSwipeDownSearch = {},
                            onEnterEditMode = {},
                            onExitEditMode = {},
                            onSetDefaultPage = {},
                            onAddPage = { 0 },
                            onRemovePage = {},
                            onOpenWallpaper = {},
                            onOpenFolderCreator = {},
                            onOpenGridSettings = {},
                            onOpenSettings = {},
                            onHomeToken = 0,
                        )
                    }
                }
            }
        }

        compose.waitForIdle()

        val decor = compose.activity.window.decorView
        val metrics = compose.activity.resources.displayMetrics
        if (decor.width == 0 || decor.height == 0) {
            decor.measure(
                View.MeasureSpec.makeMeasureSpec(metrics.widthPixels, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(metrics.heightPixels, View.MeasureSpec.EXACTLY),
            )
            decor.layout(0, 0, metrics.widthPixels, metrics.heightPixels)
        }

        val bitmap = Bitmap.createBitmap(decor.width, decor.height, Bitmap.Config.ARGB_8888)
        decor.draw(Canvas(bitmap))

        val output = File(System.getProperty("user.dir"), "../artifacts/home-render.png")
        output.parentFile?.mkdirs()
        output.outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
        check(output.length() > 0) { "render was not written" }
    }
}
