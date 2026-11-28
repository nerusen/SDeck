# SDeck

**SDeck** is a modern Android Remote Desktop (RDP) client crafted by **Nelsen Chandra** (**Nelsen Creative**), featuring a solid monochrome design system, automatic desktop session previews, and 120Hz hardware-accelerated rendering.

[![Android](https://img.shields.io/badge/Android-8.0%2B-green)](https://developer.android.com)
[![Kotlin](https://img.shields.io/badge/Kotlin-2.0-blue)](https://kotlinlang.org)
[![FreeRDP](https://img.shields.io/badge/FreeRDP-3.x-orange)](https://www.freerdp.com)
[![License](https://img.shields.io/badge/License-MIT-yellow)](LICENSE)

## Key Features

### Solid Monochrome Design System
- **Pure OLED Dark & Crisp Light Themes:** Follows system appearance with zero gradients
  - Dark: `#000000` canvas / `#121214` surface
  - Light: `#F5F5F7` canvas / `#FFFFFF` surface
- **Minimalist UI:** Clean `1.dp` hairline borders, `12-16dp` rounded cards, semantic status colors (green/yellow/red) strictly scoped to indicators and destructive actions
- **Custom Typography:** Static **Manrope** (UI) and **JetBrains Mono** (monospace telemetry) from Google Fonts

### Last-Session Desktop Previews
- **Automatic Snapshot Capture:** Asynchronous JPEG capture on disconnect, displayed directly on home connection cards
- **Relative Timestamps:** Shows last-used time (e.g., "2 hours ago", "Yesterday") for quick session identification

### 120Hz Isolated RDP Session & Magnetic Edge HUD
- **Hardware-Accelerated Rendering:** FreeRDP 120Hz rendering isolated from Compose UI recompositions for zero frame drops
- **Collapsible Edge HUD:** Magnetic edge controls featuring:
  - Live monospace telemetry (FPS, RTT/ping, bitrate)
  - Touch/mouse mode toggles
  - Quick special keys (`Ctrl`, `Alt`, `Esc`, `Win`)
  - Zero bottom-right taskbar occlusion (auto-tucks after idle)

### Device Integration & Connectivity
- **Local Phone Storage Redirection:** Mount phone storage as `RdpSync on Android` drive in remote sessions
- **Custom Resolution Presets:** Fit-window, profile dimensions, 1280×720, 1920×1080 with dynamic adjustment
- **Server Certificate Verification:** Mandatory TLS with explicit SHA-256 fingerprint trust prompts
- **Optional WebDAV Sync:** Backup and sync connection profiles across devices via WebDAV

## Technical Specifications

| Specification | Value |
|--------------|-------|
| **Package ID** | `com.nelsencreative.sdeck` |
| **Minimum Android** | Android 8.0 (API 26) |
| **Target Android** | Android 15 (API 35, Edge-to-Edge) |
| **Architecture** | `arm64-v8a` |
| **UI Framework** | Jetpack Compose + Material 3 |
| **RDP Engine** | FreeRDP 3.x (JNI bridge) |
| **Typography** | Manrope (UI), JetBrains Mono (monospace) |
| **Local Storage** | Room database, encrypted Keystore |

## Installation

1. Download the latest `SDeck-1.0.0-<commit>-arm64-v8a.apk` from [Releases](https://github.com/nerusen/SDeck/releases)
2. Enable "Install from unknown sources" in Android settings
3. Install the APK
4. Grant required permissions (network, storage for file redirection)

**Requirements:**
- Android 8.0+ device with `arm64-v8a` processor
- Network access to RDP servers (port 3389 by default)

## Quick Start

1. **Add Connection:** Tap the `+` FAB on the home screen
2. **Configure Server:**
   - **Host:** Server IP or hostname
   - **Port:** Default `3389`
   - **Credentials:** Username, optional domain, password (encrypted in Keystore)
3. **Connect:** Tap the connection card
4. **Certificate Trust:** On first connect, verify and approve the server's TLS certificate fingerprint
5. **Desktop Session:** Use touch or pointer mode, access HUD via magnetic edge button

### Session Controls (Magnetic Edge HUD)
- **Touch/Pointer Toggle:** Switch between direct-touch and trackpad-like cursor control
- **Special Keys:** Send `Ctrl`, `Alt`, `Esc`, `Win` for keyboard shortcuts
- **Telemetry:** Real-time FPS, ping, and bitrate display
- **Settings:** Access resolution, quality, and file redirection options

## Architecture

| Component | Implementation |
|-----------|---------------|
| **UI** | Jetpack Compose (Material 3, Navigation, WindowInsets) |
| **State Management** | ViewModel, Kotlin Flow, Compose State |
| **Local Data** | Room database, SharedPreferences, Keystore AES-GCM |
| **Networking** | OkHttp (WebDAV), FreeRDP (RDP protocol) |
| **RDP Engine** | FreeRDP 3.x native libraries via JNI bridge |
| **Rendering** | Hardware-accelerated `RdpDesktopView` (120Hz vsync) |
| **Crypto/TLS** | OpenSSL 3.x linked with FreeRDP |
| **Build System** | Gradle, Android Gradle Plugin, CMake, NDK |

## Privacy & Security

**SDeck** is designed for user privacy and security:

- ✅ **Zero Analytics:** No telemetry, tracking, or advertising SDKs
- ✅ **Local-First Storage:** RDP passwords encrypted with device-bound Android Keystore AES-GCM
- ✅ **Mandatory TLS:** All connections require explicit certificate trust (SHA-256 fingerprint verification)
- ✅ **Optional Cloud Sync:** WebDAV profile sync is opt-in; credentials stay local by default
- ✅ **No Third-Party Services:** No project-owned cloud services or external data collection

For more details, see [PRIVACY.md](PRIVACY.md) and [SECURITY.md](SECURITY.md) (if available).

## Building from Source

### Prerequisites
- Android Studio Ladybug+ or command-line build tools
- JDK 21
- Android SDK with API 35, NDK 28.0.13004108, CMake 3.22.1
- Git

### Build Steps

```bash
git clone https://github.com/nerusen/SDeck.git
cd SDeck

export ANDROID_HOME=/path/to/android-sdk
export JAVA_HOME=/path/to/jdk-21

# Build native FreeRDP libraries (arm64-v8a)
bash scripts/build-native.sh

# Build APK
./gradlew assembleRelease

# Output: app/build/outputs/apk/release/app-release.apk
```

**Note:** The build script downloads and compiles pinned versions of FreeRDP and OpenSSL from source. See `scripts/` for details.

## Contributing

Issues and pull requests are welcome! Please:

- Keep reports free of sensitive server addresses, credentials, or desktop screenshots
- Follow the existing code style (Kotlin conventions, Compose best practices)
- Test on physical Android devices when possible (emulators may not support hardware codecs)

See [CONTRIBUTING.md](CONTRIBUTING.md) for the full development workflow (if available).

## Credits & Open-Source Attributions

**SDeck** is built upon and extends the upstream **[rdpsync-android](https://github.com/Shermanxwz/rdpsync-android)** project. This fork adds a complete UI/UX redesign, automatic session previews, and refined user experience while maintaining compatibility with the original RDP engine and protocols.

### Upstream Project
- **rdpsync-android** and its original authors/contributors (MIT License)

### Core Dependencies
- **[FreeRDP](https://www.freerdp.com)** — RDP protocol implementation (Apache License 2.0)
- **[WinPR](https://github.com/FreeRDP/FreeRDP/tree/master/winpr)** — Windows Portable Runtime for FreeRDP (Apache License 2.0)
- **[OpenSSL](https://www.openssl.org)** — TLS and cryptographic primitives (Apache License 2.0)
- **[OkHttp](https://square.github.io/okhttp/)** — HTTP client for WebDAV sync (Apache License 2.0)

### Typography
- **[Manrope](https://fonts.google.com/specimen/Manrope)** — UI typeface by Mikhail Sharanda ([SIL Open Font License 1.1](third_party/fonts/Manrope-OFL.txt))
- **[JetBrains Mono](https://fonts.google.com/specimen/JetBrains+Mono)** — Monospace typeface by JetBrains ([SIL Open Font License 1.1](third_party/fonts/JetBrainsMono-OFL.txt))

### Android Jetpack & Kotlin
- **Jetpack Compose** — Modern declarative UI toolkit
- **Material 3** — Design system components
- **Room** — Local database persistence
- **Navigation** — Type-safe screen navigation
- **Lifecycle** — ViewModel and coroutine scopes
- **Kotlin Coroutines** — Asynchronous programming

## License

**MIT License**

Copyright (c) 2024 rdpsync-android contributors  
Copyright (c) 2026 Nelsen Chandra — SDeck

Permission is hereby granted, free of charge, to any person obtaining a copy of this software and associated documentation files (the "Software"), to deal in the Software without restriction, including without limitation the rights to use, copy, modify, merge, publish, distribute, sublicense, and/or sell copies of the Software, and to permit persons to whom the Software is furnished to do so, subject to the following conditions:

The above copyright notice and this permission notice shall be included in all copies or substantial portions of the Software.

THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY, FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM, OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN THE SOFTWARE.

---

**SDeck** — A modern Android RDP client by **Nelsen Chandra** (**Nelsen Creative**)
