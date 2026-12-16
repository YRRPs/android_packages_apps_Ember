# Ember

A foldable-aware home launcher for the YRRP ROM (OnePlus Open, `xueying`). Dark
glass surfaces over the wallpaper, a mono and display type pairing, a crimson
accent, and one command-style search panel for apps and quick arithmetic.

## What it does

- **Home:** clock and date on the wallpaper, a floating pill dock with up to five
  pinned apps, swipe up for search, long-press for wallpaper and settings.
- **Search:** type to match apps (exact, prefix, word prefix, substring, then
  scattered letters). An expression such as `12*4` adds a calculator row; Enter
  or a tap copies the result. Arrow keys and Enter work with a keyboard.
- **App menu:** long-press an app to pin it, open App info, or uninstall.
- **Fold-aware layout** (`layout/FoldLayout.kt`, unit-tested):

  | State | Layout |
  |---|---|
  | Cover screen, any window under 600 dp | One column. The search panel slides over the home screen. |
  | Inner screen, flat | Two panes: home on the left, search always open on the right. |
  | Inner screen, hinge splits the display | The panes follow the hinge and leave its gap empty. |
  | Half-open with a horizontal hinge (tabletop) | Clock above the hinge, search and dock below it. |

The activity handles configuration changes itself, so folding and unfolding
does not restart it.

## Screenshots

Captured on the Android 16 7.6" fold-in emulator.

| Inner screen, flat | Inner screen, hinge |
|---|---|
| ![Inner screen, flat](docs/screenshots/inner-flat.png) | ![Inner screen with a hinge](docs/screenshots/inner-hinge.png) |

| Cover size | Search | Calculator |
|---|---|---|
| ![Cover size home](docs/screenshots/cover.png) | ![Search for "fi"](docs/screenshots/cover-search.png) | ![Calculator row for 12*4](docs/screenshots/cover-calculator.png) |

## Build

Needs JDK 17+ and the Android SDK (platform 36, build-tools 36.0.0).

```bash
./gradlew :app:testDebugUnitTest :app:lintDebug :app:assembleDebug
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

Then pick Ember in **Settings > Apps > Default apps > Home app**. Lint runs with
warnings as errors; the three "newer version available" checks are off on
purpose (see `app/build.gradle.kts`).

## Ship it in the ROM

Compose has no Soong build, so the ROM imports a prebuilt APK.

1. Run `tools/stage-prebuilt.sh`. It runs the tests and lint, builds the
   release APK, and copies it to `prebuilt/Ember.apk` (git-ignored).
2. Add the repo to the manifest, for example in `YRRPs/android`:
   `<project path="packages/apps/Ember" name="android_packages_apps_Ember" remote="yrrp" />`
3. Add `Ember` to `PRODUCT_PACKAGES` in `vendor/extra/product.mk`, inside the
   `lineage_xueying` block.

Keep Trebuchet (`Launcher3QuickStep`) installed. It is the Recents provider for
gesture navigation, and Ember does not implement the Quickstep service.

## Not done yet

- **Notification shade and quick settings styling.** They belong to SystemUI and
  the ROM's theme system, not to a launcher. The palette in
  `ui/theme/EmberTheme.kt` is the starting point for a matching theme seed.
- **Default home out of the box.** Nothing here makes Ember the default home
  role holder on a fresh install; check the role behaviour on a device build.
- **Real backdrop blur.** Compose cannot blur what is behind its own window, so
  the glass is a translucent fill. A window blur-behind needs a platform call.
- **Light theme.** The palette exists, but the launcher is dark-only because the
  text sits directly on the wallpaper.
- **On-device test.** Verified on the Android 16 foldable emulator
  (7.6" fold-in), not on a OnePlus Open.

## Licence

Apache-2.0. JetBrains Mono and Space Grotesk are bundled under the SIL Open Font
Licence 1.1; see `fonts-licenses/`.
