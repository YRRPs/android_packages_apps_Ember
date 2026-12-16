# Ember

A foldable-aware home launcher for the YRRP ROM (OnePlus Open, `xueying`). Frosted
glass over a blurred wallpaper, a mono and display type pairing, a crimson accent,
and one command-style search for apps, settings and quick arithmetic.

| Inner screen, flat | Cover size home | Drawer |
|---|---|---|
| ![Inner screen](docs/screenshots/inner-flat.png) | ![Cover home](docs/screenshots/cover-home.png) | ![Drawer](docs/screenshots/cover-drawer.png) |

| Search | Widgets | Settings |
|---|---|---|
| ![Search for wi](docs/screenshots/cover-search.png) | ![Widgets page](docs/screenshots/cover-widgets.png) | ![Settings](docs/screenshots/cover-settings.png) |

Captured on the Android 16 7.6" fold-in emulator. The cover shots force the
cover size with `wm size`, which is not the real cover display.

## What it does

- **Status bar:** on the home screen Ember hides the system status bar and draws its
  own, full width and welded to the top edge where the system bar would sit: clock,
  notification icons, marks for bluetooth, flight and mute, signal bars, Wi-Fi and
  battery. Tap pulls the shade; long-press opens Ember's
  settings. A swipe from the top edge still reveals the system bar briefly. Other
  apps keep the stock bar.
- **Smoothness:** while Ember is on screen it asks the display for its fastest mode
  (120 Hz on the OnePlus Open, both displays, re-chosen on every fold) and keeps the rate
  up during touch. Settings > Refresh rate switches back to the system default.
- **Home:** two swipeable pages with page pips above the dock. Page one has the clock and cards for the month and upcoming events, now playing,
  battery, and quick toggles. Page two hosts Android widgets.
- **Dock:** a floating pill with the search button and up to five pinned apps. Its
  icons shrink to fit a narrow pane.
- **Drawer:** swipe up and it follows your finger, with the wallpaper blurring behind
  it. It shows recents, then every app A to Z in one shared rounded tile, with a
  letter scrubber and a search field at thumb height. Provider chips filter to apps
  or Settings pages.
- **Search:** matches apps (exact, prefix, word prefix, substring, scattered letters)
  and Settings pages. `12*4` adds a calculator row, and Enter or a tap copies it.
  A last row searches the web. Arrow keys and Enter work with a keyboard.
- **Favorites:** up to 20 apps in a grid card at the top of page one. Tap **add** or
  **edit** to choose them from a sheet of every app, or long-press any app and pick
  Add to favorites. The dock is separate: five pins.
- **App menu:** long-press an app for its own shortcuts, then favorites, pin, App info and
  Uninstall, in a menu anchored to the icon.
- **Notification dots** and the **media card** (both need Notification access).
- **Swipe down** on the home screen to pull the notification shade.
- **Settings:** accent colour, icon style (tile or themed monochrome), drawer
  columns, blur on or off, and the two permission grants.
- **Home button** while on the home screen closes the drawer and returns to page one.

### Fold-aware layout (`layout/FoldLayout.kt`, unit-tested)

| State | Layout |
|---|---|
| Cover screen, any window under 600 dp | One column. The drawer slides over the home screen. |
| Inner screen, flat | Two panes: pages and dock on the left, the drawer always open on the right. |
| Inner screen, hinge splits the display | The panes follow the hinge and leave its gap empty. |
| Half-open with a horizontal hinge (tabletop) | Pages above the hinge, drawer and dock below it. |

The activity handles configuration changes itself, so folding and unfolding does
not restart it.

### Widgets

Ember is an `AppWidgetHost`. As a ROM priv-app it holds `BIND_APPWIDGET` and binds
silently. As a plain install Android shows its own consent dialog first, then the
widget's configuration screen if it has one. Both paths were run on the emulator
with the Clock widget.

## Build

Needs JDK 17+ and the Android SDK (platform 36, build-tools 36.0.0).

```bash
./gradlew :app:testDebugUnitTest :app:lintDebug :app:assembleDebug
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

Then pick Ember in **Settings > Apps > Default apps > Home app**. Lint runs with
warnings as errors; the "newer version available" checks are off on purpose (see
`app/build.gradle.kts`). The dependencies are pinned to releases that build against
compileSdk 36, the ROM's SDK.

### Keeping your data across installs

Android deletes an app's private data when the app is uninstalled, and an install
signed with a different key forces an uninstall. Three things keep Ember's settings,
favorites and pins:

- **One public dev key.** Debug and sideload builds are signed with
  `signing/ember-dev.keystore`, so a build from any checkout installs over another with
  `adb install -r`. It is a development key, not a secret; the ROM re-signs the release APK.
- **Update, never uninstall.** Use `adb install -r`. To remove the app but keep its data,
  use `adb uninstall -k dev.yimura.ember`. The manifest sets `hasFragileUserData`, so the
  system's own uninstall dialog offers to keep the data too.
- **Backup file.** Ember settings > Backup > **export** writes settings, favorites and
  dock pins to a JSON file you keep, and **import** restores them. That file is the only
  copy that survives a full uninstall. Recents and widgets are not saved: a widget id
  belongs to one install.

### Judging smoothness

A debug build runs Compose unoptimised and janks on a 120 Hz screen. Install the
release-optimised build, signed with the debug key so adb accepts it:

```bash
./gradlew :app:assembleSideload
adb install -r app/build/outputs/apk/sideload/app-sideload.apk
```

Frame stats: `adb shell dumpsys gfxinfo dev.yimura.ember reset`, use the launcher, then
`adb shell dumpsys gfxinfo dev.yimura.ember`.

## Ship it in the ROM

Compose has no Soong build, so the ROM imports a prebuilt APK.

1. Run `tools/stage-prebuilt.sh`. It runs the tests and lint, builds the release
   APK, and copies it to `prebuilt/Ember.apk` (git-ignored).
2. Add the repo to the manifest, for example in `YRRPs/android`:
   `<project path="packages/apps/Ember" name="android_packages_apps_Ember" remote="yrrp" />`
3. Add `Ember` to `PRODUCT_PACKAGES` in `vendor/extra/product.mk`, inside the
   `lineage_xueying` block.

`Android.bp` installs Ember as a platform-signed priv-app in `system_ext` and ships
`privapp-permissions-ember.xml`. Android refuses to boot a priv-app that asks for a
privileged permission missing from that file, so keep the two in step. Not yet run on
a ROM build.

Keep Trebuchet (`Launcher3QuickStep`) installed. It is the Recents provider for
gesture navigation, and Ember does not implement the Quickstep service.

## Not done yet

- **System-wide top bar, notification shade and quick settings styling.** They belong
  to SystemUI and the ROM's theme system, not to a launcher; the status pill is the
  home screen's own bar. Restyling the real bar means a branch in the
  `android_frameworks_base` fork. The palette in `ui/theme/EmberTheme.kt` is
  the starting point for a matching theme seed.
- **Default home out of the box.** Nothing here makes Ember the default home role
  holder on a fresh install.
- **Tabletop layout** has unit tests but has not run on a device or emulator.
- **Light theme.** The palette exists, but the launcher is dark-only because text
  sits directly on the wallpaper.
- **Folders, page editing and icon packs.** Pins are the only organisation.
- **Real-device check.** Verified on the emulator and unit tests. A real OnePlus Open
  was not checked after this version, because the phone was locked.

## Licence

Apache-2.0. JetBrains Mono and Space Grotesk are bundled under the SIL Open Font
Licence 1.1; see `fonts-licenses/`.
