# HASIL ANALISIS TEKNIS: RDPSYNC-ANDROID

**Tanggal Analisis:** 27 November 2026  
**Versi Aplikasi:** 1.4.0 (versionCode 22)  
**Status:** Audit Read-Only - Tidak ada modifikasi kode

---

## 1. IDENTITAS PROYEK, AUTHOR & METADATA

### 1.1 Informasi Aplikasi

| Properti | Nilai |
|----------|-------|
| **Nama Aplikasi** | RDPsync |
| **Package ID** | `com.rdp.sync` |
| **Version Name** | 1.4.0 |
| **Version Code** | 22 |
| **Min SDK** | 26 (Android 8.0 Oreo) |
| **Target SDK** | 35 (Android 15) |
| **Compile SDK** | 35 |
| **ABI Target** | arm64-v8a, x86_64 (configurable) |

### 1.2 Author & Lisensi

- **Copyright:** 2026 RdpSync contributors
- **Lisensi:** MIT License
- **Repository:** Proyek open-source untuk Android RDP client
- **Deskripsi:** Android RDP remote desktop client dengan WebDAV device synchronization dan mobile-first touch controls

### 1.3 Git History

```
3e1e8d7 first commit
```

Proyek memiliki 1 commit tunggal dalam repositori lokal ini. Berdasarkan README.md, proyek memiliki sejarah rilis:
- **Release 1.3.4:** Official `com.rdp.sync` package, MediaCodec H.264, Ubuntu Chinese IME
- **Preview 4:** Phone rotation, RDPsync naming
- **Preview 3:** Shared space, refreshed UI
- **Preview 2:** Display, input, compatibility baseline

### 1.4 Android Permissions

Permissions yang dideklarasikan di `AndroidManifest.xml`:

| Permission | Fungsi |
|------------|--------|
| `INTERNET` | Koneksi RDP ke remote server |
| `ACCESS_NETWORK_STATE` | Monitoring status jaringan untuk adaptive quality |
| `POST_NOTIFICATIONS` | Notifikasi (Android 13+) |
| `READ_EXTERNAL_STORAGE` | Akses file untuk transfer (maxSdk=32) |
| `WRITE_EXTERNAL_STORAGE` | Write file untuk transfer (maxSdk=29) |
| `MANAGE_EXTERNAL_STORAGE` | Full storage access untuk shared drive feature |

**Catatan Keamanan:**
- `MANAGE_EXTERNAL_STORAGE` adalah permission berbahaya yang memerlukan explicit user consent
- Aplikasi menggunakan `requestLegacyExternalStorage="true"` untuk kompatibilitas
- File transfer dan shared drive bersifat opt-in, tidak aktif default

---

## 2. ARSITEKTUR SISTEM & STRUKTUR DIREKTORI

### 2.1 Pola Arsitektur

**Pattern Utama:** MVVM (Model-View-ViewModel) dengan Repository Pattern

```mermaid
graph TB
    UI[Compose UI Screens] --> VM[ViewModel]
    VM --> Repo[Repository]
    Repo --> DB[(Room Database)]
    Repo --> Security[Security Layer]
    UI --> Native[RdpConnector JNI]
    Native --> Bridge[C/JNI Bridge]
    Bridge --> FreeRDP[FreeRDP 3.32.2]
    FreeRDP --> OpenSSL[OpenSSL 3.5.9]
```

**Tidak ada Dependency Injection framework** (Dagger/Hilt/Koin). Dependency dibuat manual via:
- Singleton objects (`RdpConnector`, `SyncManager`)
- ViewModel factory default (AndroidViewModel)
- Database singleton pattern dengan double-checked locking

### 2.2 Struktur Direktori Utama

```
app/src/main/
├── java/com/rdp/sync/           # Kotlin source (71 files, 20 packages)
│   ├── RdpSyncApplication.kt    # App entry, inisialisasi RdpConnector
│   ├── MainActivity.kt          # Compose activity
│   ├── data/                    # Room entity & DAO
│   ├── database/                # Room database & migrations
│   ├── display/                 # Display policy & resize coordinator
│   ├── manager/                 # WebDAV sync manager
│   ├── network/                 # RDP connector, WebDAV client
│   ├── repository/              # Data repository layer
│   ├── security/                # Keystore encryption, cert pinning
│   ├── sharedspace/             # Shared workspace models
│   ├── storage/                 # Phone storage access
│   ├── transfer/                # File transfer controller
│   ├── ui/                      # Compose screens & components
│   │   ├── screens/             # 4 main screens
│   │   ├── components/          # Reusable UI components
│   │   ├── rdp/                 # RDP desktop view & session UI
│   │   ├── sharedspace/         # Shared space UI
│   │   ├── transfer/            # File transfer UI
│   │   ├── theme/               # Material3 theme
│   │   └── navigation/          # Navigation graph
│   └── viewmodel/               # DeviceViewModel
├── cpp/                         # Native C code (19 files)
│   ├── CMakeLists.txt           # Native build config
│   ├── freerdp_bridge.c         # Main JNI bridge (1151 lines)
│   ├── rdpsync_*.c/.h           # Feature modules
│   └── rdpsync_*_jni.inc        # JNI binding includes
├── res/                         # Android resources
│   ├── values/                  # English strings, themes
│   ├── values-zh/               # Chinese localization
│   ├── drawable/                # Vector icons
│   └── mipmap-*/                # Launcher icons
└── AndroidManifest.xml          # App manifest
```

### 2.3 Dependency Injection Pattern

**Manual Singleton Creation:**

**File:** `app/src/main/java/com/rdp/sync/database/DeviceDatabase.kt:38-49`
```kotlin
@Volatile
private var INSTANCE: DeviceDatabase? = null

fun getDatabase(context: Context): DeviceDatabase {
    return INSTANCE ?: synchronized(this) {
        val instance = Room.databaseBuilder(...)
            .addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4)
            .build()
        INSTANCE = instance
        instance
    }
}
```

**Native Initialization:**

**File:** `app/src/main/java/com/rdp/sync/RdpSyncApplication.kt:7-12`
```kotlin
class RdpSyncApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        RdpConnector.initialize(this)  // Set FreeRDP HOME paths
    }
}
```

---

## 3. TECH STACK, GRADLE PACKAGES & NATIVE LIBRARIES

### 3.1 Gradle Configuration

**Build Tools:**
- **Android Gradle Plugin:** 8.8.0
- **Kotlin:** 2.0.21
- **KSP (Kotlin Symbol Processing):** 2.0.21-1.0.28
- **Java Target:** 17 (sourceCompatibility & targetCompatibility)
- **CMake:** 3.22+ (native build)
- **NDK:** Android NDK r26+ (implicit)

### 3.2 Jetpack & AndroidX Dependencies

| Library | Version | Fungsi |
|---------|---------|--------|
| `androidx.core:core-ktx` | 1.15.0 | Kotlin extensions |
| `androidx.lifecycle:lifecycle-runtime-ktx` | 2.8.7 | Lifecycle-aware components |
| `androidx.lifecycle:lifecycle-viewmodel-compose` | 2.8.7 | ViewModel integration |
| `androidx.activity:activity-compose` | 1.10.1 | Compose activity |
| `androidx.compose:compose-bom` | 2024.09.00 | Compose bill of materials |
| `androidx.compose.material3:material3` | (BOM) | Material Design 3 |
| `androidx.compose.material:material-icons-extended` | (BOM) | Icon library |
| `androidx.navigation:navigation-compose` | 2.8.9 | Compose navigation |
| `androidx.room:room-runtime` | 2.6.1 | SQLite database |
| `androidx.room:room-ktx` | 2.6.1 | Coroutines support |
| `androidx.datastore:datastore-preferences` | 1.1.2 | Settings storage |

### 3.3 Network & Data Libraries

| Library | Version | Fungsi |
|---------|---------|--------|
| `com.squareup.okhttp3:okhttp` | 4.12.0 | HTTP client untuk WebDAV |
| `com.squareup.okhttp3:logging-interceptor` | 4.12.0 | HTTP logging |
| `com.google.code.gson:gson` | 2.12.1 | JSON serialization |

### 3.4 Coroutines

| Library | Version | Fungsi |
|---------|---------|--------|
| `org.jetbrains.kotlinx:kotlinx-coroutines-android` | 1.10.1 | Async programming |
| `org.jetbrains.kotlinx:kotlinx-coroutines-test` | 1.10.1 | Testing utilities |

### 3.5 Native Libraries (C/C++)

**FreeRDP Stack:**

**File:** `app/src/main/cpp/CMakeLists.txt:16-26`
```cmake
add_library(rdpsync SHARED 
    freerdp_bridge.c 
    rdpsync_transfer.c 
    rdpsync_drive.c 
    rdpsync_workspace.c
)

target_link_libraries(rdpsync 
    freerdp-client3    # FreeRDP 3.32.2 client library
    freerdp3           # FreeRDP 3.32.2 core
    winpr3             # Windows Portable Runtime
    crypto             # OpenSSL 3.5.9 LTS
    jnigraphics        # Android bitmap API
    log android z      # Android system libs
)
```

**Native Dependency Versions:**
- **FreeRDP:** 3.32.2 (pinned version, WITH_MEDIACODEC=ON)
- **OpenSSL:** 3.5.9 LTS (statically linked)
- **WinPR:** 3.x (bundled with FreeRDP)

**Build Configuration:**
- **Page Alignment:** 16 KiB (`-Wl,-z,max-page-size=16384`)
- **Architecture Support:** arm64-v8a, x86_64
- **MediaCodec:** Enabled untuk hardware H.264 decode (API 26+)

**Native Feature Modules:**

| File | Fungsi |
|------|--------|
| `freerdp_bridge.c` | Main JNI bridge, protocol thread, input queue (1151 lines) |
| `rdpsync_transfer.c/.h` | File transfer protocol implementation |
| `rdpsync_drive.c/.h` | Virtual drive redirection (shared phone storage) |
| `rdpsync_workspace.c/.h` | Workspace/desktop management |
| `rdpsync_ubuntu_ime.h` | Ubuntu text input mode (ISO-14755, CF_UNICODETEXT) |
| `rdpsync_gfx_policy.h` | Graphics rendering policy & budget |
| `rdpsync_geometry.h` | Display geometry calculations |
| `rdpsync_certificate.h` | Certificate validation structures |
| `rdpsync_context.h` | Session context structures |
| `rdpsync_utf.h` | UTF encoding utilities |

---

## 4. ANALISIS UI & UX (ANTARMUKA & PENGALAMAN PENGGUNA)

### 4.1 Sistem Desain Material 3

**File:** `app/src/main/java/com/rdp/sync/ui/theme/Theme.kt:14-45`

**Color Scheme:**
- **Primary (Teal):** Light `#006B5B`, Dark `#7DDBC9` - Untuk aksi lokal
- **Background:** Light `#F3F7F8`, Dark `#0E1518`
- **Surface:** Light `#FAFCFD`, Dark `#121B1F`
- **Error:** Standard Material red tones

**Shape System:**
- Extra Small: 8dp corner radius
- Small: 12dp
- Medium: 16dp
- Large: 24dp
- Extra Large: 28dp

**Typography:**
- Default Material3 type scale
- Support untuk English & Chinese (values/values-zh)

**Dark/Light Mode:**
- Dynamic color support untuk Android 12+ (Material You)
- Manual dark/light scheme fallback
- Auto-detect system preference via `isSystemInDarkTheme()`

### 4.2 Navigasi & Screen Structure

**Navigation Graph:**

**File:** `app/src/main/java/com/rdp/sync/ui/navigation/AppNavigation.kt:1-143`

```mermaid
graph LR
    A[device_list] -->|Add| B[device_edit]
    A -->|Edit| B
    A -->|Connect| C[device_detail]
    C -->|Connect| D[rdp_connection]
    B -->|Save| A
    D -->|Back| C
```

**4 Main Screens:**

1. **DeviceListScreen** (`ui/screens/DeviceListScreen.kt` - 310+ lines)
   - Daftar saved connections dengan sort order
   - WebDAV sync menu (upload/download/merge)
   - Settings dialog untuk WebDAV config
   - Reorder mode dengan drag/pin actions
   - Empty state dengan onboarding message

2. **DeviceEditScreen** (`ui/screens/DeviceEditScreen.kt`)
   - Form add/edit connection
   - Fields: name, host, port, username, password, domain, rdpServerName
   - Resolution picker (width × height)
   - Password visibility toggle
   - Credential availability indicators
   - Validation errors inline

3. **DeviceDetailScreen** (`ui/screens/DeviceDetailScreen.kt`)
   - Single device view
   - Connection info display
   - "Connect to desktop" button
   - Certificate trust warnings jika ada

4. **RdpConnectionScreen** (`ui/screens/RdpConnectionScreen.kt` - 803+ lines)
   - **Active RDP session management**
   - Framebuffer display via `RdpDesktopView`
   - Input handling (touch/trackpad/keyboard)
   - Session controls toolbar
   - File transfer UI
   - Shared drive consent dialogs
   - Certificate trust dialog
   - Display settings panel
   - Reconnect confirmation

### 4.3 RDP Session UX (RdpConnectionScreen Detail)

**Mode Interaksi:**

1. **Direct Touch Mode (Default)**
   - Tap → Click
   - Two-finger tap → Right-click
   - Double-tap & drag → Drag windows
   - Pinch → Zoom view (local only, tidak resize remote)
   - Scroll → Wheel events (smooth fling decay)
   - Native RDPEI touch input jika server support

2. **Trackpad Mode (Toggle)**
   - Slide finger → Move cursor (sub-pixel ballistics)
   - Tap → Left click
   - Two-finger tap → Right click
   - Double-tap & drag → Drag
   - Vector cursor overlay dengan zero-latency rendering

**Session Controls:**

**File:** `app/src/main/java/com/rdp/sync/ui/rdp/MagneticEdgeHud.kt`

**MagneticEdgeHud** - Floating translucent capsule:
- Auto-tucks to screen edge setelah idle
- Max fraction 0.78 untuk hindari blocking bottom-right taskbar
- Controls:
  - Keyboard toggle
  - Direct touch / Trackpad switch
  - Send text dialog
  - File transfer (send/receive)
  - Display & network settings
  - Fullscreen toggle
  - Rotate screen (orientation request)
  - Disconnect

**Toolbar Mode (Expandable):**
- Bordered tools dengan semua controls visible
- Enter fullscreen button untuk kembali ke fullscreen default

**IME Integration:**

**File:** `app/src/main/java/com/rdp/sync/ui/rdp/RemoteImeBuffer.kt`

- Full Chinese/CJK IME composition support
- Automatic backend routing:
  - **Windows:** Unicode char injection
  - **Ubuntu GNOME (Wayland):** 3-phase ISO-14755 hex input (Ctrl+Shift+U)
  - **Ubuntu xrdp (X11):** CF_UNICODETEXT clipboard paste
- Zero manual mode selection - detects OS automatically
- `SessionImeQuickBar` untuk IME quick actions

**Display Settings Panel:**

**File:** `app/src/main/java/com/rdp/sync/ui/screens/RdpConnectionScreen.kt:124-128`

- **Resolution Mode:**
  - Fit window (aspect-ratio preserved)
  - Saved profile dimensions
  - Fixed 1280×720
  - Fixed 1920×1080

- **Quality Limit:**
  - Economy (30fps max)
  - Balanced (60fps max)
  - Sharp (90fps/120fps/144fps, panel-dependent)

- **Adaptive Quality Toggle:**
  - Uses measured RTT, bandwidth, render time
  - Gradual quality adjustment
  - Asymmetric cooldown (slow degrade, gradual recovery)

- **Hardware H.264 Decode:**
  - MediaCodec toggle
  - Auto-fallback ke software jika device incompatible

**Gesture Handling:**

**File:** `app/src/main/java/com/rdp/sync/ui/rdp/RdpDesktopView.kt:39-766`

- **Rendering:** 120Hz LTPO-ready, vsync-paced via `Choreographer`
- **Touch Processing:** Density-normalized, smooth scroll batching
- **Zoom:** Pinch gesture dengan min/max scale limits
- **Pan:** Two-finger drag untuk viewport positioning
- **Haptic Feedback:** `HapticFeedbackConstants` pada long-press
- **IME Connection:** Custom `InputConnection` untuk composition
- **Cursor Rendering:** Vector path dengan outline & fill paints

**System Bars Handling:**

**File:** `app/src/main/java/com/rdp/sync/ui/rdp/SessionSystemBars.kt`

- Fullscreen default (hides system bars)
- Edge swipe reveals bars temporarily
- Status preserved across config changes
- `WindowInsetsController` API untuk hide/show

**Rotation Support:**

**File:** `app/src/main/java/com/rdp/sync/ui/rdp/SessionOrientation.kt`

- Explicit orientation request (tidak rotate bitmap)
- Platform/device restrictions respected
- Session menu option: "Rotate screen / 旋转屏幕"
- Keeps existing desktop view, restores prior policy on exit

### 4.4 Accessibility

- Semantic `contentDescription` pada semua interactive elements
- Role annotations (`Role.Button`, `Role.Checkbox`)
- Keyboard navigation support via standard Android IME
- High contrast ratio colors (WCAG compliant tokens)
- Touch target sizes >= 48dp (Material guideline)

**Catatan:** Full WCAG validation memerlukan manual testing dengan assistive technologies.

---

## 5. ALUR KERJA SISTEM & MEKANISME TEKNIS (END-TO-END)

### 5.1 Alur Startup & Inisialisasi

```mermaid
sequenceDiagram
    participant App as RdpSyncApplication
    participant Connector as RdpConnector
    participant Native as Native Bridge
    participant FreeRDP as FreeRDP Runtime
    
    App->>Connector: initialize(context)
    Connector->>Connector: Check nativeInitialized flag
    Connector->>Native: nativeInitialize(homePath, cachePath)
    Native->>Native: setenv(HOME, XDG_*, TMPDIR)
    Native->>FreeRDP: Verify runtime environment
    FreeRDP-->>Native: Runtime ready
    Native-->>Connector: true
    Connector->>Connector: Set nativeInitialized = true
```

**File:** `app/src/main/cpp/freerdp_bridge.c:164-190`

**Proses Inisialisasi:**
1. App creates private directories: `noBackupFilesDir/freerdp`, `cacheDir/freerdp`
2. Native bridge sets environment variables:
   - `HOME` → app-private FreeRDP directory
   - `TMPDIR`, `XDG_CONFIG_HOME`, `XDG_DATA_HOME`, `XDG_CACHE_HOME` → cache dir
3. FreeRDP memerlukan writable HOME sebelum context allocation
4. Validation: directories must be owned by app UID, not world-writable

**Catatan Keamanan:**
- Tidak pernah gunakan `/tmp` atau `nativeLibraryDir` sebagai writable data
- Realpath check untuk hindari symlink attacks
- Permission verification (`R_OK | W_OK | X_OK`)

### 5.2 Alur Koneksi RDP

```mermaid
sequenceDiagram
    participant UI as RdpConnectionScreen
    participant VM as DeviceViewModel
    participant Connector as RdpConnector
    participant Trust as CertificateTrustStore
    participant Native as freerdp_bridge.c
    participant Server as RDP Server
    
    UI->>UI: Measure viewport size
    UI->>Connector: resolveDisplay(viewWidth, viewHeight)
    Connector-->>UI: DesktopSize(width, height)
    UI->>Trust: fingerprint(endpoint)
    Trust-->>UI: expectedFingerprint or null
    UI->>Connector: connectDevice(host, port, user, pass, ...)
    Connector->>Native: nativeConnect7(...)
    Native->>Native: Allocate RdpSession context
    Native->>Native: Configure FreeRDP settings
    Native->>Server: TLS handshake + NLA auth
    alt Certificate Challenge
        Server-->>Native: Certificate data
        Native-->>UI: certificateChallenge()
        UI->>UI: Show trust dialog
        UI->>Trust: save(endpoint, fingerprint)
        UI->>Connector: connectDevice (retry)
    end
    Server-->>Native: Connected
    Native->>Native: Start protocol thread
    Native-->>Connector: return 1 (success)
    Connector-->>UI: true
    UI->>UI: Poll nativeIsConnected()
    UI->>UI: Start frame polling loop
```

**File:** `app/src/main/java/com/rdp/sync/network/RdpConnector.kt:203-247`

**Tahapan Koneksi:**

1. **Viewport Measurement:**
   - Waiting hingga `viewportSize.width > 0 && viewportSize.height > 0`
   - Resolve display size berdasarkan mode (fit/fixed/profile)

2. **Certificate Trust:**
   - Load expected fingerprint dari `CertificateTrustStore`
   - Jika fingerprint kosong → first connection
   - Jika fingerprint mismatch → reject connection, show challenge

3. **Native Connection:**
   - Input sanitization (trim whitespace)
   - Settings configuration:
     - `nativeEnableNextTextBridge(!compatibilityMode)`
     - `nativeEnableNextHardwareDecode(!compatMode && hardwareDecode)`
   - Shared drive mode setup (requires MANAGE_EXTERNAL_STORAGE)
   - File transfer opt-in flag
   - `nativeConnect7()` call dengan semua parameters

4. **Protocol Thread:**
   - Native creates dedicated pthread untuk RDP protocol
   - Thread runs event loop: `freerdp_check_event_handles()`
   - Input commands queued via mutex-protected ring buffer
   - Framebuffer updates via `begin_paint` / `end_paint` callbacks

5. **Compatibility Retry:**
   - Jika RDPEI touch negotiation gagal → automatic compatibility retry
   - Jika H.264 hardware decode failed → fallback ke software, show error

6. **Certificate Challenge Flow:**
   - Native stores certificate info dalam session context
   - Kotlin polls `nativeGetCertificateChallenge()`
   - UI shows fingerprint + "Trust" / "Cancel" dialog
   - User trust → `CertificateTrustStore.save()` → retry connection

### 5.3 Pipeline Rendering & Input

**Frame Rendering Pipeline:**

```mermaid
graph LR
    A[RDP Server] -->|RDP Protocol| B[Native freerdp_bridge.c]
    B -->|GDI/RDPGFX| C[end_paint callback]
    C -->|RGBA copy| D[fb_pixels buffer]
    D -->|JNI| E[nativeCopyFrameToBitmap]
    E -->|Android Bitmap| F[RdpDesktopView.bitmap]
    F -->|Canvas.drawBitmap| G[Screen Surface]
    H[Choreographer.doFrame] -->|Vsync| F
```

**File:** `app/src/main/cpp/freerdp_bridge.c:224-267`

**Rendering Details:**

1. **Native Side (`end_paint`):**
   - FreeRDP calls `end_paint` setelah server kirim frame
   - Validate frame size: `rdpsync_valid_frame_size(width, height)`
   - Extract dirty rect dari `gdi->primary->hdc->hwnd->invalid`
   - Copy RGBA rows via NEON-optimized `rdpsync_copy_opaque_rgba_fast()`
   - Union semua dirty rectangles sejak last bitmap copy
   - Increment `frame_id` atomically

2. **JNI Copy:**
   - `nativeCopyFrameToBitmap()` locks framebuffer mutex
   - Reuse existing Android Bitmap jika size sama
   - Create new Bitmap jika size berubah
   - Copy dirty rect only via `AndroidBitmap_lockPixels()`
   - Return `frameId` + dirty rect bounds

3. **View Rendering:**
   - `RdpDesktopView.doFrame()` polled by Choreographer vsync
   - Check `pollFrameBitmap()` untuk new frame
   - `Canvas.drawBitmap()` dengan viewport transform (scale/translate)
   - Draw vector cursor overlay jika trackpad mode
   - `FramePacer` limits frame rate to quality setting (30/60/90/120/144 fps)

**File:** `app/src/main/java/com/rdp/sync/ui/rdp/RdpDesktopView.kt:100-200`

**Input Pipeline:**

```mermaid
graph LR
    A[Touch Event] --> B[RdpDesktopView.onTouchEvent]
    B --> C[RdpInputDispatcher]
    C --> D{Pointer Mode?}
    D -->|Yes| E[sendPointerEvent]
    D -->|No| F[sendTouchEvent RDPEI]
    F -->|Fallback| G[sendWheelEvent]
    E --> H[Native Input Queue]
    G --> H
    I[IME commitText] --> J[sendTextInput]
    J --> K{Peer Unix?}
    K -->|Yes| L[sendUbuntuText]
    K -->|No| M[sendUnicodeChar]
```

**File:** `app/src/main/java/com/rdp/sync/network/RdpInputDispatcher.kt`

**Input Processing:**

1. **Touch Handling:**
   - Density-normalized touch slop detection
   - Gesture recognition: tap, double-tap, long-press, two-finger tap
   - Pinch/zoom transforms viewport (local, tidak resize remote)
   - Two-finger scroll → wheel events dengan smooth fling decay

2. **RDPEI Native Touch:**
   - `sendTouchEvent(pointerId, eventType, x, y)` prioritas pertama
   - Event types: DOWN=0, UPDATE=1, UP=2, CANCEL=3
   - Fallback ke wheel/pointer jika RDPEI unavailable

3. **Keyboard Input:**
   - `onKeyDown`/`onKeyUp` → scancode mapping
   - IME composition → `sendTextInput()`
   - Unicode char injection untuk non-ASCII
   - Dead key accent handling untuk diacritics

4. **Ubuntu Text Mode:**
   - Automatic backend detection: `nativeGetPeerOsMajor() == 0x0004`
   - Mode 1 (AUTO): Wire-synchronized ISO-14755 untuk GNOME Wayland
   - Mode 5 (UNIVERSAL_PASTE): CF_UNICODETEXT untuk xrdp/Windows
   - Zero manual mode selection

**File:** `app/src/main/cpp/rdpsync_ubuntu_ime.h:22-29`

```c
enum {
    RDPSYNC_LINUX_TEXT_AUTO = 0,
    RDPSYNC_LINUX_TEXT_GUI_PASTE = 1,
    RDPSYNC_LINUX_TEXT_TERM_PASTE = 2,
    RDPSYNC_LINUX_TEXT_IBUS_HEX = 3,
    RDPSYNC_LINUX_TEXT_UNICODE = 4,
    RDPSYNC_LINUX_TEXT_UNIVERSAL_PASTE = 5
};
```

5. **Input Queue:**
   - Ring buffer capacity: 4096 commands
   - Mutex-protected enqueue/dequeue
   - Protocol thread consumes commands
   - Overload detection: `input_drops` counter
   - Sync sequence tracking untuk blocking operations

### 5.4 Dukungan Virtual Channels & Fitur RDP

**Supported Virtual Channels:**

| Channel | Status | Implementation |
|---------|--------|----------------|
| **CLIPRDR** | ✅ Full | Text + File clipboard |
| **RDPEI** | ✅ Full | Native multi-touch input |
| **DISP** | ✅ Full | Dynamic resolution (Display Control) |
| **RDPGFX** | ✅ Full | Graphics Pipeline Extension |
| **RDPSND** | ❌ Not implemented | Audio playback |
| **AUDIN** | ❌ Not implemented | Audio input (microphone) |
| **RDPDR** | ⚠️ Partial | Drive redirection (read-only default) |

**File Transfer (CLIPRDR):**

**File:** `app/src/main/cpp/rdpsync_transfer.c/.h`

**Implementation Details:**
- Opt-in activation (requires reconnect untuk negotiate channel)
- **Send Files:**
  1. User picks files via Android SAF
  2. App stages files ke private UUID directory
  3. Native opens readonly CLOEXEC fd
  4. `nativeFileTransferOffer()` publishes file list
  5. Remote paste triggers `FILECONTENTS_REQUEST`
  6. Native reads chunks via fd, sends via CLIPRDR
- **Receive Files:**
  1. Remote copy files
  2. `nativeFileTransferRequestList()` queries clipboard
  3. UI shows file list + size
  4. User confirms download
  5. Native requests chunks via `FILECONTENTS_RANGE`
  6. App exports completed files via SAF
- **Limits:**
  - Send allowance: 32 MiB cumulative per connection
  - Receive: 128 MiB per file, 64 files max, 256 MiB total staging
  - Free space reserve: 64 MiB

**Shared Drive Redirection (RDPDR):**

**File:** `app/src/main/cpp/rdpsync_drive.c/.h`

**Implementation:**
- Real RDPDR filesystem drive (bukan clipboard transfer)
- Persistent app-private "Shared space" directory
- **Consent Model:**
  - Sharing OFF by default
  - Explicit reconnect required untuk activate
  - Read-only default
  - Separate warning untuk write access
- **Operations:**
  - Read, Write, Create, Delete, Rename, Enumerate
  - Android SAF imports/exports (deliberate copies)
  - Browser usable saat connected (conflict reporting)
- **Limits:**
  - 1 GiB workspace total
  - 512 MiB per file
  - 4096 entries max
  - 128 MiB free-space reserve
- **Server Compatibility:**
  - Windows: Full support
  - GNOME Remote Desktop 46: Leaves drive at REQUESTED/unconfirmed state
  - Distinct dari CLIPRDR file transfer

**Display Control (DISP):**

**File:** `app/src/main/java/com/rdp/sync/display/ResizeCoordinator.kt`

**Dynamic Resolution:**
- Server capability negotiation via `DISPLAYCONTROL_CAPS_PDU`
- Client requests resize via `DISPLAYCONTROL_MONITOR_LAYOUT_PDU`
- Coordinator tracks pending requests dengan timeout
- Failure handling: "Server declined" message, offer explicit reconnect
- Adaptive quality adjusts pixel count based on network RTT/bandwidth

**Graphics Pipeline (RDPGFX):**

**File:** `app/src/main/cpp/freerdp_bridge.c:277-400`

**Codec Support:**
- **Hardware:** H.264/AVC420/AVC444 via Android MediaCodec (API 26+)
- **Software:** RemoteFX Progressive, ClearCodec, Planar, Uncompressed
- **Budget Enforcement:**
  - Surface memory capped via `rdpsync_gfx_reserve()`
  - Cache budget tracked per slot (1-16)
  - Reject oversized allocations sebelum delegate decoding
  - Codec counters reflect successfully processed commands

**Hardware H.264 Decode:**

**File:** `app/src/main/cpp/freerdp_bridge.c:337-366`

```c
case RDPGFX_CODECID_AVC420:
case RDPGFX_CODECID_AVC444:
case RDPGFX_CODECID_AVC444v2:
    if (!s->hw_h264_active) return gfx_reject(s, "unsupported-codec");
    break;
```

- Enabled via `nativeEnableNextHardwareDecode(true)` before connect
- Weak-symbol availability guards untuk API 26+
- Automatic fallback ke software jika device decoder rejects frame
- Diagnostic: `gfx=hw-h264-decode-failed; fallback-software`

### 5.5 Mekanisme Sinkronisasi / Backup (WebDAV)

**File:** `app/src/main/java/com/rdp/sync/manager/SyncManager.kt`

**WebDAV Sync Architecture:**

```mermaid
graph LR
    A[Local Device List] --> B{Sync Mode}
    B -->|Upload| C[rdpsync_profiles.json]
    B -->|Download| D[WebDAV Server]
    B -->|Merge| E[Merge Logic]
    C --> D
    D --> E
    E --> F[Updated Local DB]
    
    G[Legacy Mode] -->|Upload| H[rdpsync_devices.json]
    H -->|Plain Passwords| D
```

**Sync Modes:**

1. **Profile-Only Sync (Default):**
   - File: `rdpsync_profiles.json`
   - Content: Connection metadata (host, port, username, domain, server name, resolution)
   - **NO RDP passwords** included
   - Safe default - tidak overwrite legacy backup

2. **Legacy Password Sync:**
   - File: `rdpsync_devices.json`
   - Content: Full device data + **plaintext passwords**
   - **Security Warning:** Passwords readable oleh server admin & file access
   - HTTPS hanya protects transport, tidak backup file itself

**Sync Directions:**

**File:** `app/src/main/java/com/rdp/sync/manager/SyncDirection.kt`

| Direction | Behavior |
|-----------|----------|
| `UPLOAD` | Upload profiles only ke WebDAV |
| `UPLOAD_WITH_PASSWORDS` | Upload legacy dengan passwords |
| `DOWNLOAD` | Download profiles, preserve local passwords |
| `DOWNLOAD_WITH_PASSWORDS` | Import legacy dengan passwords |
| `MERGE` | Merge profiles, prefer local |
| `MERGE_WITH_PASSWORDS` | Merge dengan password import |

**Merge Policy:**

**File:** `app/src/main/java/com/rdp/sync/manager/SyncPolicy.kt`

- **Stable Key:** `(host, port, username, domain, rdpServerName)`
- Matching local device preserved
- Unmatched cloud devices imported
- Omitted passwords preserve matching local secrets
- Empty password dalam import updates local password
- Local-only devices retained

**WebDAV Operations:**

**File:** `app/src/main/java/com/rdp/sync/network/WebDavSyncService.kt`

- **Client:** OkHttp 4.12.0
- **Methods:** PUT (upload), GET (download), PROPFIND (test), DELETE (cleanup)
- **Authentication:** HTTP Basic Auth
- **URL Normalization:** File URLs treated as parent collection
- **Test Connection:** Validates collection creation + read/write/delete
- **Error Handling:** Network errors, auth failures, malformed JSON

**Security Considerations:**
- WebDAV password stored via Android Keystore (AES-GCM)
- Endpoint metadata tidak encrypted
- **Recommended:** Use trusted HTTPS WebDAV only (Nextcloud, Alist, CloudDrive2)
- **Risk:** Self-hosted server admin dapat read backup files

---

## 6. KEAMANAN, PENYIMPANAN DATA & CELAH PENGEMBANGAN

### 6.1 Database Lokal (Room)

**Schema:**

**File:** `app/src/main/java/com/rdp/sync/data/Device.kt:9-22`

```kotlin
@Entity(tableName = "devices")
class Device(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val host: String,
    val port: Int = 3389,
    val username: String,
    val password: String,  // Encrypted ciphertext
    val domain: String = "",
    val rdpServerName: String = "",
    val width: Int = 1280,
    val height: Int = 720,
    @ColumnInfo(defaultValue = "0") val passwordFormat: Int = 0,
    @ColumnInfo(defaultValue = "0") val sortOrder: Int = 0
)
```

**Password Format:**
- `0` = Plaintext (migration from v1)
- `1` = Encrypted via Android Keystore
- `2` = Empty/no password saved

**Migrations:**

**File:** `app/src/main/java/com/rdp/sync/database/DeviceDatabase.kt:20-36`

| Version | Change |
|---------|--------|
| 1 → 2 | Add `rdpServerName` column |
| 2 → 3 | Add `passwordFormat` column |
| 3 → 4 | Add `sortOrder` column |

**Current Version:** 4

### 6.2 Credential Storage & Encryption

**Android Keystore Integration:**

**File:** `app/src/main/java/com/rdp/sync/security/AndroidCredentialCipher.kt:10-27`

```kotlin
class AndroidCredentialCipher(alias: String = "rdpsync.credentials.v1") 
    : CredentialCipher by AesGcmCredentialCipher({ create ->
    synchronized(keyLock) {
        val store = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        val existing = store.getKey(alias, null)
        if (existing != null) existing as SecretKey
        else {
            if (!create) throw CredentialStorageException()
            KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore").apply {
                init(KeyGenParameterSpec.Builder(alias, 
                    KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT)
                    .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                    .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                    .setKeySize(256)
                    .setRandomizedEncryptionRequired(true)
                    .build())
            }.generateKey()
        }
    }
})
```

**Encryption Details:**
- **Algorithm:** AES-256-GCM
- **Key Storage:** Android Keystore (hardware-backed jika available)
- **Key Properties:**
  - Device-bound (tidak exportable)
  - Tidak backed up (device migration requires re-entry)
  - Tidak deleted by app (preserved jika user reinstall)
  - Tidak rotated silently
- **IV:** Random 12 bytes per encryption
- **Tag:** 128-bit authentication tag
- **Format:** `iv (12 bytes) || ciphertext || tag (16 bytes)`

**Password Migration:**

**File:** `app/src/main/java/com/rdp/sync/repository/DeviceRepository.kt`

```kotlin
// On first access after upgrade:
if (device.passwordFormat == 0 && device.password.isNotEmpty()) {
    val encrypted = cipher.encrypt(device.password.toByteArray())
    device.password = Base64.encodeToString(encrypted, Base64.NO_WRAP)
    device.passwordFormat = 1
    updateDevice(device)
}
```

**Credential Unavailability:**
- Keystore key dapat unavailable jika device lockscreen removed
- App preserves encrypted ciphertext, tidak delete
- User must re-enter password explicitly (blank input tidak overwrite)
- UI shows lock icon + "Password unavailable · edit to recover"

### 6.3 Certificate Pinning (TOFU)

**File:** `app/src/main/java/com/rdp/sync/security/CertificateTrustStore.kt`

**Trust Model:**
- **TOFU (Trust On First Use):** Manual fingerprint pinning
- **Bukan CA validation:** Self-signed certs acceptable
- **Endpoint Binding:** Trust tied to `(host, port, rdpServerName)`
- **Storage:** `AndroidCertificatePinStorage` via SharedPreferences
- **Fingerprint:** SHA-256 hex string (64 chars)

**Certificate Challenge Flow:**

**File:** `app/src/main/java/com/rdp/sync/network/CertificateChallenge.kt`

1. TLS handshake gagal (fingerprint mismatch atau first connection)
2. Native stores certificate info:
   - Subject, Issuer, Valid from/to dates
   - SHA-256 fingerprint
   - Generation counter (untuk prevent race conditions)
3. Kotlin polls `nativeGetCertificateChallenge()`
4. UI shows dialog:
   - Certificate details
   - Fingerprint (harus verified independently)
   - "Trust" / "Cancel" buttons
5. Trust → `trustStore.save(endpoint, fingerprint)` → retry connection
6. Cancel → no credentials sent, connection aborted

**Security Notes:**
- User bertanggung jawab verify fingerprint via secure channel
- Changed certificate rejected hingga explicitly approved
- Trust tidak auto-rotate pada cert renewal
- Redirect ke different endpoint requires new trust

### 6.4 Network Security

**TLS Requirements:**
- Mandatory TLS untuk RDP connections (CredSSP/NLA)
- Self-signed certificates allowed dengan explicit trust
- Recommended HTTPS untuk WebDAV (HTTP plaintext exposed)

**Certificate Verification:**
- OpenSSL 3.5.9 LTS handles TLS handshake
- Custom verification callback checks pinned fingerprint
- **Tidak ada certificate expiry enforcement** (user responsibility)

### 6.5 Privacy Model

**Berdasarkan README.md dan kode:**

**Tidak Ada Telemetry SDK:**
- Tidak ada analytics SDK (Google Analytics, Firebase, etc.)
- Tidak ada advertising SDK
- Tidak ada third-party tracking libraries
- Local session counters untuk diagnostics only (tidak uploaded)

**Data Storage:**
- RDP passwords: Android Keystore encrypted, device-bound
- WebDAV password: Android Keystore encrypted
- Certificates: SHA-256 fingerprints only (dalam SharedPreferences)
- Connection metadata: SQLite unencrypted (host, port, username, domain)
- WebDAV backups: Profile-only default (no passwords), legacy mode has plaintext passwords

**Permissions:**
- `INTERNET`: Required untuk RDP
- `ACCESS_NETWORK_STATE`: Optional, untuk adaptive quality
- `MANAGE_EXTERNAL_STORAGE`: Optional, untuk shared drive (opt-in)

### 6.6 Keterbatasan Kode & Celah Pengembangan

**Identified Issues:**

1. **No Dependency Injection Framework:**
   - Manual singleton creation di banyak tempat
   - Hard-to-test dependencies
   - **Recommendation:** Migrate ke Hilt untuk testability

2. **No Repository Tests:**
   - `DeviceRepository` tidak memiliki unit tests
   - Room DAO tests via `androidTest` only
   - **Recommendation:** Add JUnit + Room in-memory DB tests

3. **Certificate Expiry Not Enforced:**
   - App accepts expired certificates jika fingerprint match
   - **Risk:** Man-in-the-middle dengan stolen expired cert
   - **Recommendation:** Add optional expiry enforcement toggle

4. **WebDAV Password Backup Plaintext:**
   - Legacy mode stores passwords readable dalam backup file
   - **Risk:** Server admin atau backup access dapat extract passwords
   - **Recommendation:** Add end-to-end encryption option (user-provided passphrase)

5. **No Audio Redirection:**
   - RDPSND dan AUDIN channels tidak implemented
   - **Impact:** No remote desktop audio playback/recording
   - **Recommendation:** Implement via Android AudioTrack/AudioRecord

6. **Shared Drive Read-Only Default:**
   - Write access requires separate consent
   - **Good security practice**, but UX friction
   - **Recommendation:** Add "Remember choice" option dengan consent timestamp

7. **No Multi-Monitor Support:**
   - RDPGFX reset validates `monitorCount <= 1`
   - **Impact:** Cannot use multi-display servers
   - **Recommendation:** Add multi-monitor layout support

8. **Input Queue Fixed Capacity:**
   - `INPUT_CAPACITY = 4096` hardcoded
   - **Risk:** Input drops pada high-frequency events
   - **Recommendation:** Dynamic queue sizing atau backpressure handling

9. **No Offline Mode:**
   - WebDAV sync requires network
   - **Impact:** Cannot access profiles saat offline
   - **Recommendation:** Already handled - profiles stored locally, sync optional

10. **Certificate Challenge Race Condition:**
    - `dismissedCertificateGeneration` tracking vulnerable jika rapid reconnects
    - **Risk:** UI might miss challenge
    - **Recommendation:** Use `CertificateAttemptGuard` timeout consistently

**Deprecated Code:**
- Tidak ada deprecated API usage detected (Android API 26+ clean)
- Compose Lint detectors disabled karena JDK 21 compatibility issues

**Code Quality:**
- **Proguard:** `isMinifyEnabled = false` untuk debug DAN release
  - **Risk:** Reverse engineering lebih mudah, APK size besar
  - **Recommendation:** Enable minify + R8 untuk release builds
- **Backup Rules:** `android:allowBackup="false"` - good security practice
- **Hardcoded Strings:** Minimal, hampir semua string di `res/values/strings.xml`

### 6.7 Rekomendasi untuk Rebrand & Pengembangan

**Jika Proyek Akan Di-rebrand:**

1. **Package Name:**
   - Change `com.rdp.sync` → `com.yourcompany.yourapp`
   - Update `applicationId` di `app/build.gradle.kts`
   - Update `namespace` di `app/build.gradle.kts`
   - Rename directory structure di `app/src/main/java/`

2. **App Name & Icons:**
   - Update `app_name` di `res/values/strings.xml`
   - Replace launcher icons di `res/mipmap-*/`
   - Update adaptive icon di `res/drawable/ic_launcher_*.xml`

3. **Theme Colors:**
   - Customize color scheme di `ui/theme/Theme.kt`
   - Update primary/secondary colors untuk brand identity
   - Test dark/light mode contrast ratios

4. **Certificate Trust:**
   - Change Keystore alias di `AndroidCredentialCipher` constructor
   - Update `CertificatePinStorage` SharedPreferences name
   - **Important:** Old users akan lose saved passwords (migration required)

5. **WebDAV Sync Files:**
   - Rename `rdpsync_profiles.json` → `yourapp_profiles.json`
   - Update constants di `SyncManager.kt`
   - Incompatible dengan RDPsync backups (intentional)

6. **Native Library:**
   - `System.loadLibrary("rdpsync")` → `System.loadLibrary("yourapp")`
   - Rename `rdpsync.so` di CMakeLists.txt
   - Update JNI method prefixes: `Java_com_rdp_sync_*` → `Java_com_yourcompany_yourapp_*`

7. **Build Signing:**
   - Generate new release keystore
   - Configure `RDPSYNC_RELEASE_STORE_*` env variables dengan nama baru
   - Update signing config di `app/build.gradle.kts`

**Fitur yang Perlu Dimodifikasi untuk Production:**

1. **Enable Proguard/R8:**
   ```kotlin
   buildTypes {
       release {
           isMinifyEnabled = true  // Change from false
           proguardFiles(
               getDefaultProguardFile("proguard-android-optimize.txt"),
               "proguard-rules.pro"
           )
       }
   }
   ```

2. **Add Crash Reporting:**
   - Consider Firebase Crashlytics atau Sentry
   - Respect privacy model (opt-in only)

3. **Add Update Mechanism:**
   - In-app update prompt jika new version available
   - GitHub Releases API check atau custom server

4. **Improve Certificate UX:**
   - QR code scanning untuk fingerprint verification
   - Certificate chain validation option

5. **Add Connection Profiles Export/Import:**
   - Backup ke device storage (encrypted ZIP)
   - Restore dari local file (non-WebDAV users)

6. **Performance Monitoring:**
   - Frame time tracking
   - Network latency histogram
   - Battery usage profiling

---

## 7. RINGKASAN TEKNIS

### 7.1 Strengths

✅ **Modern Architecture:**
- Clean MVVM pattern dengan separation of concerns
- Coroutines untuk async operations
- Jetpack Compose untuk reactive UI

✅ **Strong Security Foundation:**
- Android Keystore encryption untuk credentials
- Certificate pinning (TOFU) untuk TLS
- No telemetry/analytics SDK

✅ **Native Performance:**
- FreeRDP 3.32.2 integration via optimized JNI bridge
- Hardware H.264 decode via MediaCodec
- NEON-optimized RGBA copy untuk ARM64
- Vsync-paced rendering (60/90/120/144Hz)

✅ **Excellent Mobile UX:**
- Direct touch dan trackpad modes
- Full Chinese/CJK IME support dengan automatic backend routing
- Adaptive quality berdasarkan measured network metrics
- Zero-occlusion magnetic HUD

✅ **Privacy-Focused:**
- No cloud dependencies (WebDAV optional)
- Local-first data storage
- Password-free profile sync default

### 7.2 Weaknesses

⚠️ **Limited Test Coverage:**
- Tidak ada unit tests untuk Repository/ViewModel layer
- Native code tidak ada automated tests

⚠️ **No DI Framework:**
- Manual dependency creation sulit di-test
- Singleton pattern banyak digunakan

⚠️ **No Audio Redirection:**
- RDPSND/AUDIN channels tidak implemented
- Cannot stream audio dari remote desktop

⚠️ **WebDAV Security:**
- Legacy mode stores passwords plaintext di cloud
- No end-to-end encryption option

⚠️ **Proguard Disabled:**
- Release builds tidak minified
- Reverse engineering lebih mudah

### 7.3 Arsitektur dalam Angka

| Metrik | Nilai |
|--------|-------|
| **Kotlin Files** | 71 files |
| **Packages** | 20 packages |
| **Native C Files** | 19 files |
| **Main Bridge Lines** | 1,151 lines (freerdp_bridge.c) |
| **UI Screens** | 4 screens |
| **Compose Components** | 30+ custom components |
| **Gradle Dependencies** | 25+ libraries |
| **Database Version** | 4 (3 migrations) |
| **Supported ABIs** | 2 (arm64-v8a, x86_64) |
| **Min API Level** | 26 (Android 8.0) |
| **Target API Level** | 35 (Android 15) |

### 7.4 File References (Path Penting)

**Kotlin Core:**
- `app/src/main/java/com/rdp/sync/RdpSyncApplication.kt` - App initialization
- `app/src/main/java/com/rdp/sync/network/RdpConnector.kt` - Main JNI interface
- `app/src/main/java/com/rdp/sync/ui/screens/RdpConnectionScreen.kt` - Active session UI
- `app/src/main/java/com/rdp/sync/viewmodel/DeviceViewModel.kt` - Main ViewModel
- `app/src/main/java/com/rdp/sync/security/AndroidCredentialCipher.kt` - Keystore encryption

**Native Core:**
- `app/src/main/cpp/freerdp_bridge.c` - Main JNI bridge & protocol thread
- `app/src/main/cpp/CMakeLists.txt` - Native build configuration
- `app/src/main/cpp/rdpsync_ubuntu_ime.h` - Ubuntu text input mode
- `app/src/main/cpp/rdpsync_transfer.c` - File transfer implementation
- `app/src/main/cpp/rdpsync_drive.c` - Shared drive redirection

**Build Configuration:**
- `app/build.gradle.kts` - App module build config
- `gradle/libs.versions.toml` - Dependency version catalog
- `settings.gradle.kts` - Project settings

**UI Resources:**
- `app/src/main/res/values/strings.xml` - English strings
- `app/src/main/res/values-zh/strings.xml` - Chinese localization
- `app/src/main/java/com/rdp/sync/ui/theme/Theme.kt` - Material3 theme

---

## 8. KESIMPULAN

**RDPsync-Android** adalah Android RDP client modern dengan integrasi FreeRDP 3.32.2, Jetpack Compose UI, dan Android Keystore security. Proyek menunjukkan arsitektur MVVM yang solid dengan native performance optimization via JNI bridge.

**Kekuatan utama:**
- Mobile-first UX dengan direct touch dan trackpad modes
- Hardware-accelerated H.264 decode
- Full Chinese/CJK IME support dengan automatic backend routing
- Strong security foundation (Keystore encryption, certificate pinning)
- Privacy-focused (no telemetry, local-first)

**Area yang perlu improvement:**
- Test coverage (unit tests untuk business logic)
- Dependency injection framework (Hilt)
- Audio redirection (RDPSND/AUDIN)
- Proguard/R8 minification untuk release builds
- End-to-end encryption untuk WebDAV password backup

**Cocok untuk rebrand jika:**
- Target audience memerlukan mobile RDP client dengan Chinese input support
- Security requirements align dengan TOFU certificate model
- No audio redirection bukan deal-breaker
- WebDAV sync optional (atau willing to implement E2E encryption)

**Effort estimate untuk rebrand:**
- **Low effort:** Package rename, theme colors, app name/icons (2-3 hari)
- **Medium effort:** Add Proguard, crash reporting, update mechanism (1-2 minggu)
- **High effort:** Implement audio, add E2E encryption, improve test coverage (1-2 bulan)

---

**END OF ANALYSIS**

Generated: 2026-11-27  
Analyzed By: Kilo AI Agent  
Project: rdpsync-android v1.4.0
