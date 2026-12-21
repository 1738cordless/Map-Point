# Map Point

![Version](https://img.shields.io/badge/version-v0.2-E8A838?style=flat-square)
![Platform](https://img.shields.io/badge/platform-Android%208.0%2B-34C77B?style=flat-square)
![Input](https://img.shields.io/badge/input-Controller%20%26%20Touch-5C8CE6?style=flat-square)
![Built With](https://img.shields.io/badge/built%20with-Kotlin%20%2B%20Jetpack%20Compose-7F52FF?style=flat-square)

**Map Point** is a curated, native Android hub for interactive game maps — engineered to feel like a console atlas rather than a browser wrapper. It brings together full-bleed game artwork, official logos, persistent per-game marker filters, full gamepad + touch controls, and a built-in GitHub Releases updater in one fast, distraction-free app.

---

## Curated Games (`v0.2`)

| Game | Interactive Region | Data Source |
| :--- | :--- | :--- |
| **Grand Theft Auto VI** | State of Leonida & Vice City | [MapGenie](https://mapgenie.io/grand-theft-auto-6/maps/leonida) |
| **Sunset Overdrive** | Sunset City | [MapGenie](https://mapgenie.io/sunset-overdrive/maps/sunset-city) |
| **Minecraft Dungeons II** | The Overworld & Realms | [MapGenie](https://mapgenie.io/minecraft-dungeons-ii/maps/world) |
| **Mortal Shell II** | Fallgrim & Sanctums | [MapGenie](https://mapgenie.io/mortal-shell-ii/maps/fallgrim) |

---

## Key Features

### Curated Visual Atlas Hub
- **Console-Grade Presentation:** Full-bleed HD key art, official game logos, and dynamic spotlight banners styled in a dark obsidian cartographer theme.
- **Pin Favorites & Quick Search:** Bookmark your active games to keep them at the front of your hub and filter by title, region, or studio.
- **Instant Saved-Filter Badges:** See active saved filters right on each game card (e.g., `Only: Banks` on GTA VI) before you even launch the map.

### Persistent Marker Filtering (Survives Relaunch)
- **Show All / Hide All:** Instantly reveal or clear every marker category with one tap or controller press.
- **Category Group Toggles:** Tap any category title (e.g., *Economy & Heists*, *Exploration*, *Combat*) to hide or show that entire category group at once.
- **Individual Marker Highlighting:** Tap individual items inside any category (e.g., **Banks**, **Stunt Jumps**, **Shells**) to highlight/toggle them, or tap **ONLY** to isolate a single marker type.
- **Automatic Persistence:** Every filter selection, search query, and last-visited map view is stored locally with Jetpack DataStore and automatically restored the next time you relaunch Map Point.
- **Live Map Sync:** Dynamically discovers live categories from MapGenie alongside curated quick-filter presets.

### First-Class Controller & Touch Support
- **Touch Friendly:** Smooth pinch-to-zoom, direct card tapping, floating zoom buttons, and slide-over filter sheets.
- **Controller Friendly:** Automatic gamepad detection with animated D-pad focus rings, subtle button hint bars, smooth analog map panning, trigger/bumper zooming, and a center reticle for selecting pins.

| Input | Hub Screen | Interactive Map |
| :--- | :--- | :--- |
| **D-Pad / Left Stick** | Navigate game cards & hero | Pan map smoothly |
| **Right Stick / LB · RB** | Pin favorite (`RB`) | Zoom out / Zoom in |
| **A / Cross** | Open focused game map | Select marker under reticle |
| **X / Square** | Open game directly to Filters | Toggle Filter Drawer |
| **Y / Triangle** | Open In-App Updater | Clear active filters / open Filters |
| **B / Circle** | Back | Close Filter Drawer / return to Hub |

### Built-In App Updater
- **GitHub Releases Integration:** Checks `1738cordless/Map-Point` releases automatically in the background and on demand from the version pill in the header.
- **In-App Download & Install:** Displays version diff (`v1.0.0 → v1.x.x`), full release notes, live download progress bar, and launches the native Android package installer via `FileProvider`.

---

## Publishing Updates (For Maintainers)

The built-in updater tracks the **Latest Release** on GitHub:

1. Bump `versionCode` and `versionName` in `app/build.gradle.kts`.
2. Build your signed APK (`assembleRelease` or `assembleDebug`).
3. Create a GitHub Release on `https://github.com/1738cordless/Map-Point/releases` tagged `vX.Y.Z` (e.g., `v1.1.0`) and attach the `.apk` file as a release asset.
4. Users will automatically see the **Update** badge in Map Point and can download & install directly in-app.

---

## Building From Source

Map Point is a standard Kotlin + Jetpack Compose Android project targeting **Android 8.0 (API 26)** through **Android 15 (API 35)**.

```bash
# Build debug APK
./gradlew assembleDebug

# Build release APK
./gradlew assembleRelease
```

> **Note:** On Windows, a helper script (`build-apk.ps1`) is included to keep JDK, Gradle cache, and Android SDK paths self-contained inside the project folder without writing caches to `C:`.

---

## License

Built for personal and community game map exploration. Game artwork, logos, and interactive map data belong to their respective owners and [MapGenie](https://mapgenie.io/).
