<p align="center">
  <img src="assets/icon.svg" width="160" height="160" alt="Monolith icon">
</p>

<h1 align="center">Monolith</h1>

<p align="center">
  <b>A minimal Android launcher with a Liquid Glass soul.</b><br>
  Your home screen, distilled — glass, light, and nothing you didn't ask for.
</p>

<p align="center">
  <img src="https://img.shields.io/badge/version-3.1-1d3a40" alt="Version 3.1">
  <img src="https://img.shields.io/badge/Android-8.0%2B-3ddc84" alt="Android 8.0+">
  <img src="https://img.shields.io/badge/Kotlin-2.x-7f52ff" alt="Kotlin">
  <img src="https://img.shields.io/badge/Jetpack%20Compose-Material%203%20Expressive-4285f4" alt="Jetpack Compose">
  <img src="https://img.shields.io/badge/license-MIT-lightgrey" alt="MIT License">
</p>

---

## What is Monolith?

Monolith is a home-screen launcher for Android. It replaces the stock home screen with something quieter: a Liquid Glass clock widget, a frosted glass dock, an iOS-style control center, and a wallpaper-aware backdrop that blurs and adapts to the light of whatever wallpaper you choose.

No feeds. No ads. No account. Just your apps, your wallpaper, and a home screen that gets out of the way.

## Features

### Home screen & layout

- **Multiple home pages** — three by default, with a sparse grid: leave intentional empty spaces anywhere, nothing snaps back.
- **Folders** — create, rename, add and move apps, ungroup when you're done.
- **Grid & dock, your way** — choose columns and rows, dock slots (up to 5), icon size, and whether app labels show.
- **Edit mode** — drag apps between pages, the dock, and folders; long-press for quick actions.
- **App drawer** — swipe up for every app, with a Material 3 Expressive search bar. Prefer no drawer? Turn it off and keep everything on home.
- **Quick search** — swipe down anywhere on home, or tap the floating search pill above the dock.

### Liquid Glass design

- **7 glass themes** — Clear Glass, Smoked Dark, Frosted Ice, Aurora Tint, AMOLED Black, Cyber Obsidian, and iOS 27 Glass.
- **Glass where you want it** — the dock bar, dock icons, home icons, and widgets each have their own glass toggle, with one-tap presets (All Glass, Dock Only, Clean) and a per-app glass override.
- **7 icon styles** — Liquid Glass (iOS 26 translucent), Liquid Mono, Dark / Black (OLED), Nothing OS dot-minimal, Pixel Tonal (Material You pastel), Classic OS (original icons), and iOS 27 Glass 3D squircles.
- **4 icon shapes** — Squircle, Rounded, Circle, Soft Box.
- **Custom app icons** — put any image you want on any app, reset to default anytime.
- **Home Design Studio** — one-tap home presets: iOS 26 Liquid Glass, iOS 27 Spatial Pro, One UI Clean, Pixel Material, Nothing OS, Monolith Minimal, Ultra Clean Zen, Bento Focus, and more.
- **Auto Day / Night Shift** — AMOLED Black glass and dark icons after 10 PM, automatically.

### Wallpaper

- **5 built-in wallpaper styles** — Monolith, Obsidian, Midnight, Pure Black, and iOS 27 Titanium Glass.
- **Your own wallpaper** — pick from your gallery without leaving the launcher, or sync with the system wallpaper.
- **Blur & dim** — adjustable wallpaper blur and dimming, so text stays readable on any background.
- **3D spatial parallax** — a subtle tilt depth that pauses when the screen is off.

### Widgets

- **Liquid Glass clock widget** — Classic, Editorial, and Minimal styles.
- **4-card widget stack** — swipe the clock for a Quick To-Do list, Media controls, and a Device Hub with live stats.
- **Dynamic Status Pill** — an iOS-style battery and control center pill at the top of home.
- **Floating search pill** — a compact Liquid Glass search capsule above the dock.

### Control Center

- **iOS-style control center** — pull it down over home, in three layouts: Classic Grid (bento), Compact Pill, and Minimal Focus.
- **18 customizable controls** — Flashlight, Rotation Lock, Do Not Disturb, Sound Mode, Low Power, Auto-Lock, Camera, Calculator, Timer, Alarm, Screenshot, Lock Screen, Hotspot, Screen Cast, Location, VPN, Display, and Settings. Choose which ones appear.
- **Connectivity panel** — Wi-Fi, Bluetooth, Cellular Data, Airplane Mode, Hotspot, Location, VPN, and Screen Cast at a glance.
- **Brightness & volume sliders** — dual tall sliders, plus media controls and a Focus mode with timer.
- **Control Center over apps** — an optional top-right edge swipe handle opens it from anywhere. No root.

### Gestures & feel

- **Double-tap to lock** — double-tap any empty space to turn the screen off. (Uses an accessibility service only to switch the screen off — it does not read your screen content.)
- **Micro-haptics** — crisp tactile feedback on swipes and toggles.
- **Touch light ripple** — a liquid specular glow under your finger as you tap.
- **Smooth motion** — Material 3 Expressive transitions and app open/close animations throughout.

### App management

- **Long-press actions** — app info, change icon, add to home, send to dock, move to page, create folder.
- **Uninstall from the launcher** — remove an app right where it sits.

## Privacy

Monolith **does not request internet access at all**. There is no analytics, no ads, and no account to sign into. The few permissions it asks for exist for the control center (Wi-Fi/Bluetooth state, brightness) and double-tap to lock — nothing leaves your phone.

## Download

Get the latest APK from the [**Releases**](https://github.com/sanowarhossen41-hue/Monolith-Launcher/releases) page.

1. Download `Monolith-Launcher-v3.1-GridFix-GlassCustom.apk`.
2. Open it and allow installation from unknown sources when asked.
3. Press Home, then choose **Monolith** as your default home app.

**Requirements:** Android 8.0 (API 26) or newer.

## Build from source

Requires Android Studio (or JDK 17 + the Android SDK). Clone the repo and run:

```
./gradlew assembleRelease
```

The APK lands in `app/build/outputs/apk/release/`.

## Built with

- [Kotlin](https://kotlinlang.org/) + [Jetpack Compose](https://developer.android.com/jetpack/compose)
- [Material 3 Expressive](https://m3.material.io/)
- Android Gradle Plugin 8.13.2 · minSdk 26 · targetSdk 36

## Contributing

Found a bug or have an idea? Open an [issue](https://github.com/sanowarhossen41-hue/Monolith-Launcher/issues) — or fork the repo and send a pull request.

## License

MIT — see [LICENSE](LICENSE).
