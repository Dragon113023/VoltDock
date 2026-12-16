# VoltDock

<p align="center">
  <img src="docs/images/logo.svg" alt="VoltDock's logo" width="150">
</p>

<h3 align="center">Turn your charging phone into optical desk horology. Free, forever.</h3>

<p align="center">
  <b>English</b> · <a href="README_CN.md">简体中文</a>
</p>

<p align="center">
  <a href="https://github.com/Dragon113023/VoltDock/releases/latest"><img src="https://img.shields.io/badge/Download%20for-Android-2a78d6?style=flat-square&logo=android&logoColor=white" alt="Download for Android" height="34"></a>
  <a href="https://github.com/Dragon113023/VoltDock/releases/latest"><img src="https://img.shields.io/badge/Download%20for-iOS%20(.ipa)-2a78d6?style=flat-square&logo=apple&logoColor=white" alt="Download for iOS" height="34"></a>
  <a href="ios/README.md"><img src="https://img.shields.io/badge/Zero--Mac-iOS%20Guide-8052ff?style=flat-square&logo=githubactions&logoColor=white" alt="Zero-Mac iOS Guide" height="34"></a>
</p>

<p align="center">
  <a href="https://github.com/Dragon113023/VoltDock/releases"><img src="docs/images/hero-showcase.svg" alt="VoltDock optical clock faces (Solstice, Corona, Pendulum) alongside the live Orion Nebula Liquid Glass companion app" width="920"></a>
</p>

<p align="center">
  <img src="docs/images/platforms.svg" alt="Runs natively on Android 8–16 with AGSL shaders and iOS 17+ with SwiftUI Metal, OLED burn-in safe, zero ads and MIT open source" width="820">
</p>

<p align="center">
  <a href="https://github.com/Dragon113023/VoltDock/stargazers"><img src="https://img.shields.io/github/stars/Dragon113023/VoltDock?style=social&label=Star%20VoltDock" alt="Star VoltDock on GitHub" height="28"></a><br>
  <sub>⭐ <b>Like it? Give it a star.</b> VoltDock has no ads and no marketing budget: stars are how people find it.</sub>
</p>

<p align="center">
  Android 8.0–16 (full AGSL crystal refraction on Android 13+) · iOS 17+ &amp; iPadOS (native SwiftUI + Metal)<br>
  14 curated clock faces · OLED pixel shift &amp; Night Red · no ads, no paywall, no sign-up
</p>

<p align="center">
  <picture>
    <source media="(prefers-color-scheme: dark)" srcset="docs/images/stats-dark.svg">
    <img src="docs/images/stats-light.svg" alt="14 optical GPU faces, 144 FPS AGSL and Metal rendering, 100% free forever under MIT, 2 native engines for Android and iOS" width="880">
  </picture><br>
  <sub><b>14 faces:</b> real-time optical horology · <b>144 FPS:</b> pure AGSL &amp; Metal shaders · <b>100% free:</b> no subscription, no trial, ever · <b>2 native apps:</b> Jetpack Compose &amp; SwiftUI</sub>
</p>

<p align="center">
  <a href="https://github.com/Dragon113023/VoltDock/actions/workflows/ios-build.yml"><img src="https://img.shields.io/github/actions/workflow/status/Dragon113023/VoltDock/ios-build.yml?logo=apple&label=iOS%20build" alt="iOS Build CI"></a>
  <a href="https://github.com/Dragon113023/VoltDock/stargazers"><img src="https://img.shields.io/github/stars/Dragon113023/VoltDock?logo=github" alt="GitHub stars"></a>
  <a href="https://github.com/Dragon113023/VoltDock/issues"><img src="https://img.shields.io/github/issues/Dragon113023/VoltDock?logo=github" alt="GitHub issues"></a>
  <a href="LICENSE"><img src="https://img.shields.io/github/license/Dragon113023/VoltDock" alt="MIT license"></a>
</p>

<p align="center">
  <a href="https://github.com/Dragon113023/VoltDock/raw/main/docs/media/voltdock-demo.mp4"><img src="docs/images/demo-thumb.webp" alt="VoltDock real-device demo video, 1:02 — click to watch" width="920"></a><br>
  <sub>🎬 <b>Real-device walkthrough (1:02):</b> click the poster to watch or download <a href="docs/media/voltdock-demo.mp4"><code>voltdock-demo.mp4</code></a>.</sub>
</p>

| 🚀 [Download](#download) | ⚡ [Why VoltDock](#why-voltdock) | 🖼️ [Screenshots](#screenshots) | ✨ [14 Clock Faces](#the-14-clock-faces) | 🛠️ [For Developers](#for-developers) |
| --- | --- | --- | --- | --- |

---

## Why VoltDock?

**Drop your phone on the charger. Your desk gets a custom GPU timepiece. And it costs nothing.**

Most charging-clock apps are either trapped inside one operating system, locked behind weekly subscriptions, bloated with ad banners, or burn static pixels straight into an OLED panel. VoltDock was built from scratch as a pure, shader-driven desk timepiece for both **Android** and **iOS**—with real optical refraction, real gravity fluid physics, and real OLED protection.

| | VoltDock | Stock iOS StandBy | Typical Store Clock Apps |
| --- | --- | --- | --- |
| Platforms | **Android + iOS (native)** | iOS 17+ only | Usually single-platform |
| Optical GPU shader faces | **14 curated faces** (prism, eclipse, caustics, silk…) | Minimal widget layouts | Static fonts or GIF loops |
| Liquid Glass companion UI | **Real AGSL & Metal crystal refraction** | System widgets | Flat cards or ads |
| Gravity fluid battery physics | **Real 2D accelerometer ocean-wave card** | Static ring | Static icon |
| Auto-wake on Chinese Android ROMs | **Dual engine** (`DreamService` + steady-landscape guard) | N/A | Often killed or misfires in games |
| OLED burn-in protection | **Zero-recomposition pixel shift + GPU Night Red** | Night red only | Often missing |
| Price | **Free, forever** | Bundled with iOS | \$3–\$10/month subscriptions |
| Ads, tracking, sign-up | **None** | None | Frequent ads & tracking |
| Open source | **Yes** (MIT) | No | No |

---

## Download

<p align="center">
  <a href="https://github.com/Dragon113023/VoltDock/releases/latest"><img src="https://img.shields.io/badge/Download%20for-Android-2a78d6?style=flat-square&logo=android&logoColor=white" alt="Download for Android" height="34"></a>
  <a href="https://github.com/Dragon113023/VoltDock/releases/latest"><img src="https://img.shields.io/badge/Download%20for-iOS%20(.ipa)-2a78d6?style=flat-square&logo=apple&logoColor=white" alt="Download for iOS" height="34"></a>
</p>

### On Android

VoltDock runs natively on **Android 8.0 (API 26) and later**, with full hardware-accelerated **AGSL crystal liquid-glass refraction and optical clock shaders on Android 13+ (API 33+)** and clean borderless fallbacks on older devices.

| Package / Method | Choose it when |
| --- | --- |
| **`VoltDock-android.apk`** ([Releases](https://github.com/Dragon113023/VoltDock/releases)) | **Not sure? Take this one.** Standard universal APK for any Android phone or tablet. |
| **Build from source** (`./gradlew :app:assembleDebug`) | You want the latest commit straight from `main` in Android Studio or CLI. |

- **Native Screen Saver (`DreamService`)**: On Pixel, Samsung, and AOSP devices, enable directly in **Settings → Display → Screen saver → VoltDock (While charging)**.
- **Chinese ROM Auto-Wake Engine**: On HyperOS / MIUI, ColorOS, OriginOS, and HarmonyOS where `DreamService` is hidden, VoltDock's lightweight charging service activates **only while plugged in**, waits for a **1.5-second steady landscape hold while locked** (so watching videos or gaming never triggers it), and shuts down immediately when unplugged.
- **Quick Settings Tile**: Drop the VoltDock tile into your notification shade for one-tap StandBy anytime.

> [!NOTE]
> The first time you install an APK directly from GitHub, Android asks you to allow *Install unknown apps* for your browser or file manager.

### On iOS (No Mac required)

VoltDock for iOS is a genuine **SwiftUI + Metal** app (iOS 17.0+, iPhone & iPad) compiled automatically in the cloud on GitHub's `macos-15` runner—no local Mac needed to build or install.

| Package / Method | Choose it when |
| --- | --- |
| **`VoltDock-iOS-unsigned.ipa`** ([Actions](https://github.com/Dragon113023/VoltDock/actions/workflows/ios-build.yml) / [Releases](https://github.com/Dragon113023/VoltDock/releases)) | **No Mac? Start here.** Install on Windows with [Sideloadly](https://sideloadly.io/) or directly on-device with [SideStore](https://sidestore.io/) using a free Apple ID. |
| **Xcode + XcodeGen** (`cd ios && xcodegen generate`) | You have a Mac and want to run directly onto your iPhone from Xcode. |

- **Auto-launch when plugging in**: Because iOS restricts third-party background launches, VoltDock ships a native `AppIntent` (**Launch VoltDock StandBy**). Open **Shortcuts → Automation → + → Charger (Is Connected) → Run Immediately → Launch VoltDock StandBy** once, and plugging in your iPhone launches VoltDock automatically (and unplugging exits automatically). See [ios/README.md](ios/README.md) for the full walkthrough.

---

## Screenshots

Captured directly from a real phone running VoltDock (see the full [1:02 HD demo video](docs/media/voltdock-demo.mp4)):

<table>
  <tr>
    <td width="50%" align="center"><img src="docs/images/shot-solstice.webp" alt="Solstice optical crystal prism StandBy clock face"><br><sub><b>01 · Solstice (StandBy):</b> real-time faceted crystal prism with chromatic RGB refraction &amp; music controls.</sub></td>
    <td width="50%" align="center"><img src="docs/images/shot-corona.webp" alt="Corona volumetric solar eclipse StandBy clock face"><br><sub><b>05 · Corona (StandBy):</b> volumetric solar eclipse with 24-hour atmospheric light &amp; diamond-ring flare.</sub></td>
  </tr>
  <tr>
    <td width="50%" align="center"><img src="docs/images/shot-meridian.webp" alt="Meridian sunlit optical water-caustics StandBy clock face with brightness slider"><br><sub><b>07 · Meridian (StandBy):</b> live water-ripple chromatic refraction caustics &amp; swipe brightness HUD.</sub></td>
    <td width="50%" align="center"><img src="docs/images/shot-orbital.webp" alt="Dala Orbital ARC mode StandBy clock face with 3D glowing pyramids"><br><sub><b>Dala Orbital (StandBy):</b> 60 tumbling 3D wireframe pyramids with live wattage &amp; battery temp.</sub></td>
  </tr>
  <tr>
    <td width="50%" align="center"><img src="docs/images/shot-home.webp" alt="VoltDock Home screen with pure crystal Liquid Glass cards and ocean-wave battery" width="320"><br><sub><b>Liquid Glass Home:</b> phase-locked Orion Nebula refraction, gravity ocean-wave battery &amp; slide-to-launch.</sub></td>
    <td width="50%" align="center"><img src="docs/images/shot-themes.webp" alt="VoltDock Themes deck with stacked live clock previews" width="320"><br><sub><b>Clock Themes Deck:</b> vertical stacked live previews across all 14 curated clock faces.</sub></td>
  </tr>
</table>

---

## The 14 Clock Faces

Every face is rendered live on the GPU—no pre-baked videos, no low-res images, and zero meaningless filler text. Swipe left or right inside StandBy to switch faces smoothly.

### Atelier Optical Collection (8 flagship faces)

| Face | What makes it special |
| --- | --- |
| **01 · Solstice** | Faceted crystal prism splitting sweeping white light into live RGB chromatic dispersion beams behind ultra-thin horological numerals, with audio-reactive pulse. |
| **05 · Corona** | Volumetric total solar eclipse whose atmospheric corona temperature evolves continuously across all 24 hours, crowned by an orbiting diamond-ring flare. |
| **06 · Obelisk** | Sculptural architectural shadow-casting monolith digits split by a glowing vertical battery light-slit. |
| **07 · Meridian** | Sunlit swimming-pool optical caustics refracting beneath crisp editorial serif numerals. |
| **09 · Chroma** | Three floating dichroic glass panes shifting through thin-film spectral interference hues. |
| **10 · Pendulum** | 1 Hz kinetic swinging disc that optically inverts high-contrast black-and-white typography in real time as it passes. |
| **11 · Solari** | Tactile 3D cylindrical mechanical airport-board drums paired with a continuously rolling seconds cylinder. |
| **14 · Silk** | Billowing 3D acoustic silk drapery with anisotropic fabric specular sheen that ripples subtly with playing audio. |

### Dala Constellation & Classics (6 faces)

| Face | What makes it special |
| --- | --- |
| **Dala Constellation** | Pure `#000000` OLED void filled with drifting 3D wireframe square pyramids in Electric Iris (`#8052FF`) and Saffron (`#FFB829`). |
| **Dala Orbital** | 60 tumbling 3D wireframe pyramids forming an orbital seconds ring around a minimalist center readout. |
| **Dala Monolith** | Staggered editorial hour/minute monoliths bridged by a flowing river of 3D tumbling pyramids. |
| **Neon Pop** | Bold dual-tone high-contrast numerals built for across-the-room legibility. |
| **Retro Flip** | Classic 3D split-flap mechanical desk clock with realistic center hinge and smooth numeric flip transitions. |
| **Nothing Matrix** | Industrial 5×7 circular dot-matrix display with a pulsing crimson colon and segmented battery dot bar. |

---

## What It Does

**Optical clockwork, rendered live on the GPU**

- **Phase-locked Flowing Orion Nebula**: The companion app floats over a divergence-free dual-phase curl-flow animation of the Hubble Orion Nebula with dual-depth twinkling stardust—zero loop seams, zero pre-rendered video files.
- **Pure crystal Liquid Glass UI**: Every card (`38dp` radius, `16dp` optical bevel, `2.0×` inward refraction, `25%` RGB dispersion, `1.22×` vivid clarity, zero fake wire strokes), slider track, bottom tab dock, and active droplet tab pill refracts the exact nebula pixels passing directly behind its coordinates.
- **Gravity-driven Ocean-Wave Battery Card**: Reads real-time device gravity (`SensorManager` on Android / `CoreMotion` on iOS) to tilt a glossy cerulean ocean surface with exact box-projection area preservation, damped slosh waves, domain-warped FBM seafoam, and buoyant rising bubbles.

**Built for real desks and real nightstands**

- **Zero-recomposition OLED Pixel Shift**: Shifts the entire clock surface gently every minute inside the GPU render layer to protect OLED panels from static burn-in without triggering layout passes.
- **Hysteresis Ambient Light + GPU Night Red**: Dual-threshold dark-room detection prevents flickering in dim rooms, passing every single clock face through one unified GPU red-channel eye-care matrix.
- **Proximity Cover Blackout**: Turn your phone face-down or wave a hand over the proximity sensor to drop the screen to pure black immediately.
- **Real-time Charging Telemetry**: Displays live battery percentage, charging state, and (on Android) estimated charge wattage (W), battery temperature (°C), and next system alarm.

**No ads, no subscription, no tracking**

- **100% offline & local**: Zero analytics SDKs, zero network requests, zero accounts, zero paywalled clock faces.

---

## For Developers

<details>
<summary><b>Build from source (Android &amp; iOS)</b></summary>

### Android
Requires **JDK 21+** and Android SDK 35 (Android Studio Meerkat / Otter or command line):

```bash
./gradlew :core:sensor:testDebugUnitTest :app:assembleDebug
```

The debug APK is written to `app/build/outputs/apk/debug/app-debug.apk`.

### iOS
Requires **macOS + Xcode 16+** and [XcodeGen](https://github.com/yonaskolb/XcodeGen) (or trigger `.github/workflows/ios-build.yml` on GitHub Actions for a zero-Mac cloud build):

```bash
cd ios
brew install xcodegen
xcodegen generate --spec project.yml
open VoltDock.xcodeproj
```

</details>

<details>
<summary><b>Architecture &amp; repository layout</b></summary>

Clean Architecture + MVI multi-module workspace on Android, paired with a modular `@Observable` SwiftUI + Metal target on iOS:

| Path | What it is |
| --- | --- |
| [`app/`](app) | Android entry point, `MainActivity`, `StandbyActivity`, `DreamService`, `DockMonitorService`, `TileService` |
| [`core/model/`](core/model) | Pure Kotlin immutable domain models & 14-face `ClockStyle` contract |
| [`core/ui/`](core/ui) | AGSL `LiquidGlassCardSurface` crystal shaders, OLED pixel shift, GPU Night Red filter |
| [`core/sensor/`](core/sensor) | Low-pass landscape posture filter, ambient light hysteresis filter, proximity sensor + unit tests |
| [`core/data/`](core/data) | Jetpack DataStore preferences, `BatteryManager` power telemetry, `AlarmManager` monitor, aligned time ticker |
| [`feature/clocks/`](feature/clocks) | All 14 native Compose / Canvas / AGSL clock faces |
| [`feature/standby/`](feature/standby) | Immersive horizontal-pager StandBy screen, brightness gesture & auto-hiding HUD |
| [`feature/settings/`](feature/settings) | Orion Nebula background, Ocean-Wave Battery Card, Liquid Glass Home/Themes/Settings screens, ROM permission helper |
| [`ios/`](ios) | Native iOS 17+ SwiftUI + Metal app (`VoltDockShaders.metal`, `project.yml`, `LaunchStandByIntent.swift`, all 14 faces) |
| [`.github/workflows/ios-build.yml`](.github/workflows/ios-build.yml) | Automated `macos-15` XcodeGen build producing unsigned `.ipa` artifacts and Release uploads |
| [`docs/`](docs) | Interactive browser previews (`atelier-clocks/` & `glass-border-studio/`) used to tune faces and glass optics |

</details>

---

## Status and Helping Out

VoltDock is actively crafted and open to contributions:

- **Found a bug or device quirk?** Open an [Issue](https://github.com/Dragon113023/VoltDock/issues) with your phone model, OS version, and clock face.
- **Want to design a new optical clock face or improve a shader?** Pull requests are welcome under the MIT license—check out [`docs/atelier-clocks/`](docs/atelier-clocks) and [`docs/glass-border-studio/`](docs/glass-border-studio) for rapid browser prototyping before porting to AGSL & Metal.

---

## Star History

If VoltDock makes your desk or nightstand look better, a star is the quickest way to say thanks—and helps others discover an ad-free, open-source StandBy clock. [Star it on GitHub](https://github.com/Dragon113023/VoltDock/stargazers).

<a href="https://star-history.com/#Dragon113023/VoltDock&Date">
  <picture>
    <source media="(prefers-color-scheme: dark)" srcset="https://api.star-history.com/svg?repos=Dragon113023/VoltDock&type=Date&theme=dark">
    <img src="https://api.star-history.com/svg?repos=Dragon113023/VoltDock&type=Date" alt="VoltDock's GitHub stars over time" width="600">
  </picture>
</a>

---

## License and Credits

Copyright © 2026 **Broccoli ([Dragon113023](https://github.com/Dragon113023))**. VoltDock is free and open-source software licensed under the [MIT License](LICENSE).

Built with [Kotlin](https://kotlinlang.org/), [Jetpack Compose](https://developer.android.com/compose), [Android AGSL](https://developer.android.com/develop/ui/views/graphics/agsl), [SwiftUI](https://developer.apple.com/xcode/swiftui/), [Apple Metal](https://developer.apple.com/metal/), and [XcodeGen](https://github.com/yonaskolb/XcodeGen). Nebula backdrop adapted from public-domain NASA / ESA Hubble Space Telescope Orion Nebula imagery.
