<p align="center">
  <img src="assets/icon.svg" width="160" height="160" alt="Monolith icon">
</p>

<h1 align="center">Monolith</h1>

<p align="center">
  <b>A minimal Android launcher with a Liquid Glass soul.</b><br>
  Your home screen, distilled — glass, light, and nothing you didn't ask for.
</p>

<p align="center">
  <img src="https://img.shields.io/badge/version-1.4-1d3a40" alt="Version 1.4">
  <img src="https://img.shields.io/badge/Android-8.0%2B-3ddc84" alt="Android 8.0+">
  <img src="https://img.shields.io/badge/Kotlin-2.x-7f52ff" alt="Kotlin">
  <img src="https://img.shields.io/badge/Jetpack%20Compose-Material%203%20Expressive-4285f4" alt="Jetpack Compose">
  <img src="https://img.shields.io/badge/license-MIT-lightgrey" alt="MIT License">
</p>

---

## What is Monolith?

Monolith is a home-screen launcher for Android. It replaces the stock home screen with something quieter: a Liquid Glass clock widget, a frosted glass dock, and a wallpaper-aware backdrop that blurs and adapts to the light of whatever wallpaper you choose.

No feeds. No ads. No account. Just your apps, your wallpaper, and a home screen that gets out of the way.

## Features

- **Liquid Glass clock widget** — a frosted glass clock that lives on your home screen.
- **Glass dock** — your favourite apps sitting in a translucent dock.
- **Wallpaper-aware blur** — the backdrop blurs your wallpaper and adapts to its brightness, so text stays readable on any background.
- **Wallpaper picker** — choose a wallpaper from your gallery without leaving the launcher.
- **Double-tap to lock** — double-tap any empty space on the home screen to turn the screen off. (Uses an accessibility service only to switch the screen off — it does not read your screen content.)
- **Swipe up for the app drawer** — one gesture, every app, with a Material 3 Expressive search bar.
- **Uninstall from the launcher** — long-press an app and remove it right there.
- **Custom app icons** — put any icon you want on any app.
- **Material 3 Expressive** — built on Google's latest design language, with smooth, playful motion.

## Privacy

Monolith **does not request internet access at all**. There is no analytics, no ads, and no account to sign into. Your home screen stays on your phone, where it belongs.

## Download

Get the latest APK from the [**Releases**](https://github.com/sanowarhossen41-hue/Monolith-Launcher/releases) page.

1. Download `Monolith-Launcher-v1.4-LiquidGlass.apk`.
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
