# Map Point

![Version](https://img.shields.io/badge/version-v2.2.0-E2B44D?style=flat-square)
![Platform](https://img.shields.io/badge/platform-Android%208.0%2B%20%7C%20Windows%2010%2F11-34C77B?style=flat-square)
![Input](https://img.shields.io/badge/input-Controller%20%7C%20Touch%20%7C%20Mouse%20%26%20KB-5C8CE6?style=flat-square)
![Built With](https://img.shields.io/badge/built%20with-Kotlin%20%2B%20Compose%20Multiplatform-7F52FF?style=flat-square)

**Map Point** is a curated, native **Android & Windows** hub for interactive game maps — engineered from a single shared Kotlin + Compose Multiplatform codebase (`:shared`, `:app`, `:desktop`) so every map, icon, filter, and UI refinement stays 1:1 across both platforms. It pairs high-resolution street-level tile streaming and crisp sprite icon atlases with silky 60/120fps panning, persistent Found marker tracking, reference photo previews, native gamepad support (Android handhelds + Windows XInput), and a built-in GitHub Releases updater.

---

## Curated Games (`v2.2.0` — 10 Titles)

| Game | Interactive Region | Markers |
| :--- | :--- | :---: |
| **Grand Theft Auto VI** | State of Leonida & Vice City (Day & Night + Cheat Codex) | 4,275 |
| **Borderlands 3** | Pandora, Promethea, Athenas, Eden-6 & Nekrotafeyo | 2,303 |
| **Sunset Overdrive** | Sunset City | 1,077 |
| **Minecraft Dungeons II** | The Overworld & Realms | 2,223 |
| **Mortal Shell II** | Fallgrim & Sanctums | 1,724 |
| **Skull and Bones** | Indian Ocean & Sainte-Anne | 1,745 |
| **Gotham Knights** | Gotham City | 263 |
| **Dying Light** | Harran (The Slums & Old Town) | 1,051 |
| **Dying Light 2 Stay Human** | Villedor | 1,183 |
| **Sons of the Forest** | The Island (Caves & Bunkers) | 1,419 |

---

## Key Features

### Console-Grade Visual Hub & Sorting
- **Cinematic Hero Stage:** Smooth crossfade transitions with gentle motion, dynamic game-accent ambient glow, and HD key art + transparent logos.
- **Smart Hub Sorting:** Sort your curated library by **Curated**, **Found**, **A–Z**, or **Pinned** with live Found completion badges and saved-filter indicators on every card.

### High-Performance Native Interactive Maps
- **Zero-Flash Pyramidal Tile Streaming:** Instant bundled full-world base maps paired with live high-resolution zoom tiles, pyramidal parent-tile fallback, and seamless infinite edge/ocean blending.
- **2-Column Pull-Out Filter Sidebar:** Compact grouped category filtering with **Show All / Hide All / Hide Found**, clickable group headers to toggle entire groups, individual toggle & solo (`Only`) isolation, and instant search.
- **Reference Photos & Persistent Found Tracking:** Click any marker to view in-game reference photos (with full-screen HD lightbox viewer) and mark collectibles as **Found** — saved locally across relaunches on both Windows and Android.
- **Multi-Map Switchers & Game Extras:** Switch seamlessly between planets in **Borderlands 3** and districts in **Dying Light**, toggle **Day / Night** in **GTA VI**, and browse the built-in **GTA VI Cheat Codex** right from the Leonida map.

### First-Class Handheld, Dual-Screen, Controller, Touch & Mouse Support
- **Handheld & Dual-Screen Companion Mode:** Built for single-screen and dual-screen handhelds (Retroid Pocket Duo 4:3 bottom screen, Odin, Anbernic, ROG Ally, Legion Go) with automatic **Touch ↔ Controller** mode switching, **Immersive Fullscreen**, **Keep Screen Awake**, **Clean Map / Hide HUD** toggle, **Unfoldable Marker Cards** (tap icon to unfold details, tap again to fold cleanly), **Remember Map Position**, smooth animated camera fly-to, tactile haptics, and configurable **Stick Deadzone** (`10%`–`25%`).
- **100% Controller Coverage:** Every screen, drawer, popover, and lightbox works end-to-end with a gamepad — including the `SELECT` **Handheld Quick Command Bar** (Day/Night, VI Cheats, Planet Switcher, Hide Found, Clean Map, Recenter, Settings) and `Progress & Locations` `All / Unfound / Found` tabs.
- **Windows Native `.exe`:** Frameless dark window chrome with Fullscreen ↔ Windowed toggle, cursor-centered scroll-wheel zoom, keyboard shortcuts, and native 60Hz **XInput** controller support.
- **Display & Settings (`4:3` Ready):** Full built-in Settings screen supporting **Aspect Ratio** modes (`Auto`, `4:3`, `3:2`, `16:10`, `16:9`), **UI Scale** (`Compact`, `Standard`, `Large`), Android screen orientation lock, marker icon sizing, region label toggle, pan/zoom sensitivity, stick deadzone, right-stick zoom invert, controller hint toggle, and one-click tile/photo cache clearing.

### Built-In GitHub Releases Updater
- Automatically checks `1738cordless/Map-Point` GitHub Releases on launch and on demand from the version pill, displaying release notes, version diff, live download progress, and native updates.

---

## Building From Source

```powershell
# Build both Windows Map Point.exe and Android Map-Point.x.y.z.apk locally:
powershell -ExecutionPolicy Bypass -File build-windows-exe.ps1
```

Or build Android directly with Gradle:

```bash
./gradlew :app:assembleDebug
```

---

## Credits

- Interactive map tiles, location datasets, icon atlases, and marker reference imagery are credited to [MapGenie](https://mapgenie.io/).
