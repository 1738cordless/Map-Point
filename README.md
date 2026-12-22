# Map Point

![Version](https://img.shields.io/badge/version-v1.2.0-E2B44D?style=flat-square)
![Platform](https://img.shields.io/badge/platform-Android%208.0%2B%20%7C%20Windows%2010%2F11-34C77B?style=flat-square)
![Input](https://img.shields.io/badge/input-Controller%20%7C%20Touch%20%7C%20Mouse%20%26%20KB-5C8CE6?style=flat-square)
![Built With](https://img.shields.io/badge/built%20with-Kotlin%20%2B%20Compose%20Multiplatform-7F52FF?style=flat-square)

**Map Point** is a curated, native **Android & Windows** hub for interactive game maps — engineered from a single shared Kotlin + Compose Multiplatform codebase (`:shared`, `:app`, `:desktop`) so every map, icon, filter, and UI change applies 1:1 across both platforms. It pairs genuine MapGenie slippy tiles and pixel-for-pixel sprite atlases with silky 60/120fps panning, persistent Found marker tracking, native gamepad support (Android handhelds + Windows XInput), and a built-in GitHub Releases updater.

---

## Curated Games (`v1.2.0` — 10 Titles)

| Game | Interactive Region | Reference |
| :--- | :--- | :--- |
| **Grand Theft Auto VI** | State of Leonida & Vice City | [MapGenie](https://mapgenie.io/grand-theft-auto-6/maps/leonida) |
| **Borderlands 3** | Pandora, Promethea, Athenas, Eden-6 & Nekrotafeyo | [MapGenie](https://mapgenie.io/borderlands-3/maps/pandora) |
| **Sunset Overdrive** | Sunset City | [MapGenie](https://mapgenie.io/sunset-overdrive/maps/sunset-city) |
| **Minecraft Dungeons II** | The Overworld & Realms | [MapGenie](https://mapgenie.io/minecraft-dungeons-ii/maps/world) |
| **Mortal Shell II** | Fallgrim & Sanctums | [MapGenie](https://mapgenie.io/mortal-shell-ii/maps/fallgrim) |
| **Skull and Bones** | Indian Ocean & Sainte-Anne | [MapGenie](https://mapgenie.io/skull-and-bones/maps/indian-ocean) |
| **Gotham Knights** | Gotham City | [MapGenie](https://mapgenie.io/gotham-knights/maps/gotham-city) |
| **Dying Light** | Harran (Slums & Old Town) | [MapGenie](https://mapgenie.io/dying-light/maps/slums) |
| **Dying Light 2 Stay Human** | Villedor | [MapGenie](https://mapgenie.io/dying-light-2/maps/villedor) |
| **Sons of the Forest** | The Island (Caves & Bunkers) | [MapGenie](https://mapgenie.io/sons-of-the-forest/maps/world) |

---

## Key Features

### Console-Grade Visual Hub & Sorting
- **Cinematic Hero Stage:** Smooth crossfade transitions with gentle Ken Burns motion, dynamic game-accent ambient glow, and official HD key art + transparent logos.
- **Smart Hub Sorting:** Sort your curated library by **Curated**, **Progress**, **A–Z**, or **Pinned** with live Found completion badges and saved-filter indicators on every card.

### MapGenie-Inspired Persistent Filtering & Found Tracking
- **Category Icons Next to Every Name:** Every filter row pairs a crisp color-coded vector icon directly beside the category name.
- **Show All / Hide All / Hide Found:** One-tap segmented controls at the top of the Filter Drawer.
- **Category Group Toggles & Individual Highlights:** Tap any category group title (e.g., *Economy & Heists*, *Crew Challenges*) to toggle the whole group, tap individual items to highlight/hide them, or tap **ONLY** to isolate a single marker type (e.g., **Banks** in GTA VI).
- **Persistent Found Marker Tracking:** Marking pins as **Found** is saved locally per game via Jetpack DataStore and persists across relaunches on every curated map.
- **Multi-Planet Switcher (Borderlands 3):** Jump directly between Pandora, Promethea, Athenas, Eden-6, and Nekrotafeyo from the Map HUD.

### First-Class Controller & Touch Support
- **Touch Friendly:** Smooth pinch-to-zoom, direct card tapping, floating zoom buttons, and animated slide-over filter drawer with dimmed tap-outside backdrop.
- **Controller Friendly:** Automatic gamepad detection with spring focus animations, subtle button prompt bar, smooth Left Stick map panning, Right Stick / `LB`·`RB` zooming, center reticle pin selection (`A`), and `X` / `Y` / `B` shortcuts.

### Built-In GitHub Releases Updater
- Automatically checks `1738cordless/Map-Point` GitHub Releases on launch and on demand from the version pill, displaying release notes, version diff, live APK download progress, and native Android install via `FileProvider`.

---

## Desktop & Handheld Preview Sandbox

Preview and refine UI changes directly on Windows (including Handheld 16:9, Phone Portrait, Full Desktop frames, and Web Gamepad API support) before building the Android APK:

```powershell
# Double-click preview-desktop.bat, or run:
node desktop-preview/server.js
# Open http://localhost:4173
```

---

## Building From Source

```bash
./gradlew assembleDebug
```

On Windows, use `build-apk.ps1` to keep the JDK, Android SDK, and Gradle cache self-contained inside `.toolchain/` without writing to `C:`.
