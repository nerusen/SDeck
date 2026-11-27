# AUDIT KESIAPAN BUILD APK - RDPSYNC-ANDROID

**Tanggal Audit:** 27 November 2026  
**Versi Aplikasi:** 1.4.0 (versionCode 22)  
**Branch:** master/main  

---

## RINGKASAN EKSEKUTIF

**STATUS:** ✅ **SIAP BUILD** dengan catatan konfigurasi

Repositori memiliki infrastruktur CI/CD lengkap dengan GitHub Actions existing (`android.yml`) yang sudah berfungsi. Build APK memerlukan build native libraries (FreeRDP + OpenSSL) dari source, bukan pre-built binaries.

---

## 1. ANALISIS GITHUB WORKFLOWS EXISTING

### 1.1 Workflow: `.github/workflows/android.yml`

**Trigger:**
- Push ke `master` atau `main`
- Pull requests
- Manual dispatch

**Runner:** `ubuntu-24.04`

**Build Pipeline:**

```yaml
jobs:
  build:
    runs-on: ubuntu-24.04
    timeout-minutes: 45
    env:
      ANDROID_NDK: /usr/local/lib/android/sdk/ndk/28.0.13004108
      JOBS: 4
```

**Tahapan Build:**

1. **Setup Environment:**
   - Checkout code
   - Java 21 (Temurin distribution)
   - Android SDK + NDK 28.0.13004108 + CMake 3.22.1
   - Platform tools: `android-35`, `build-tools;35.0.0`

2. **Cache Native Dependencies:**
   ```yaml
   path: build/freerdp-android
   key: native-arm64-${{ runner.os }}-${{ hashFiles(...) }}
   ```
   Cache mencakup:
   - OpenSSL 3.5.9 source & build
   - FreeRDP 3.32.2 source & build
   - Build intermediates

3. **Build Native Libraries:**
   ```bash
   bash scripts/build-native.sh
   ```
   
   **Dependency Chain:**
   - `build-native.sh` calls:
     - `build-openssl-android.sh` → Builds OpenSSL 3.5.9 LTS statically
     - `build-freerdp-android.sh` → Builds FreeRDP 3.32.2 with patches
   - Compiles JNI bridge: `freerdp_bridge.c` + modules
   - Output: `app/src/main/jniLibs/arm64-v8a/librdpsync.so` + dependencies

4. **Native Tests:**
   - 15 test scripts (Python + Bash)
   - Verifies native source integrity, flow control patches, IME compatibility

5. **Signing Configuration:**
   - **If secrets available:** Uses `RDPSYNC_RELEASE_KEYSTORE_B64`
   - **If secrets missing:** Falls back to debug keystore (unsigned release)
   
   Secrets required:
   - `RDPSYNC_RELEASE_KEYSTORE_B64` (base64 encoded .p12)
   - `RDPSYNC_RELEASE_STORE_PASSWORD`
   - `RDPSYNC_RELEASE_KEY_ALIAS`
   - `RDPSYNC_RELEASE_KEY_PASSWORD`

6. **Gradle Build:**
   ```bash
   ./gradlew --no-daemon :app:testDebugUnitTest :app:lintDebug \
     :app:assembleDebug :app:assembleRelease
   ```

7. **APK Verification:**
   ```bash
   python3 scripts/verify-apk.py app/build/outputs/apk/release/app-release.apk
   ```
   Verifies:
   - JNI exports present
   - Launcher activity declared
   - Official signature (if secrets provided)
   - 16 KiB page alignment

8. **Artifact Upload:**
   - `RDPsync-v1.4.0-arm64-v8a.apk`
   - SHA256 checksum
   - Verification report
   - Native provenance JSON

---

## 2. NATIVE LIBRARY BUILD SYSTEM

### 2.1 Dependency Path

**CMakeLists.txt Configuration:**

```cmake
# Line 7-8
RDPSYNC_ROOT = <project_root>
RDPSYNC_DEPS_DIR = "${RDPSYNC_ROOT}/build/freerdp-android"

# Line 17-22: Include paths
"${RDPSYNC_DEPS_DIR}/freerdp-src/include"
"${RDPSYNC_DEPS_DIR}/freerdp-src/winpr/include"
"${RDPSYNC_DEPS_DIR}/build-${RDPSYNC_ARCH}/include"
"${RDPSYNC_DEPS_DIR}/openssl-${RDPSYNC_ARCH}/include"

# Line 23-24: Link directories
"${RDPSYNC_ROOT}/app/src/main/jniLibs/${ANDROID_ABI}"
"${RDPSYNC_DEPS_DIR}/openssl-${RDPSYNC_ARCH}/lib"
```

**Libraries NOT Pre-bundled:**
- `freerdp-client3`, `freerdp3`, `winpr3` → Built from source
- `crypto` (OpenSSL) → Built from source
- Pre-built libraries stored in `app/src/main/jniLibs/<abi>/` after build

### 2.2 Build Scripts Analysis

**`scripts/build-openssl-android.sh`:**
- Downloads OpenSSL 3.5.9 from GitHub releases
- SHA256 verification: `603f5602e2eef00d77fbd429d34dcd5822bb301757a1bc9cdb24c670f1eb859a`
- Builds statically (`no-shared`) untuk avoid ELF versioning issues
- Output: `build/freerdp-android/openssl-<arch>/lib/libcrypto.a`

**`scripts/build-freerdp-android.sh`:**
- Clones FreeRDP 3.32.2 from GitHub
- Verifies exact commit: `97eff6ddfbbfaa8e42a126d362686bd001ff8bdc`
- Applies runtime patches via Python:
  - `patch-freerdp-flow-control.py` → Socket flow control
  - Inline peer OS detection patch
  - MediaCodec API 26 weak-symbol availability guards
- CMake build dengan flags:
  ```cmake
  -DWITH_MEDIACODEC=ON
  -DANDROID_ABI=arm64-v8a (or x86_64)
  -DANDROID_PLATFORM=android-26
  ```
- Output: Shared libraries di `app/src/main/jniLibs/<abi>/`

**`scripts/build-native.sh`:**
- Orchestrates OpenSSL + FreeRDP builds
- Compiles JNI bridge via direct Clang call
- Generates provenance JSON dengan source hashes
- Verifies no source changes during compilation

**Build Time Estimate:**
- **First build:** 20-30 minutes (download + compile)
- **Cached build:** 5-10 minutes (CMake + JNI only)

---

## 3. GRADLE BUILD CONFIGURATION

### 3.1 Version & Signing

**File:** `app/build.gradle.kts`

```kotlin
defaultConfig {
    applicationId = "com.rdp.sync"
    minSdk = 26
    targetSdk = 35
    versionCode = 22
    versionName = "1.4.0"
    
    ndk {
        abiFilters += (providers.gradleProperty("nativeAbis").orNull 
                       ?: "arm64-v8a").split(",")
    }
}
```

**Current Configuration:**
- **Default ABI:** `arm64-v8a` only
- **Multi-ABI:** Via Gradle property `nativeAbis=arm64-v8a,x86_64`
- **No APK splits configured** → Single APK contains all ABIs

**Signing Config:**
```kotlin
signingConfigs {
    create("release") {
        // Reads from env vars or gradle.properties:
        // - RDPSYNC_RELEASE_STORE_FILE
        // - RDPSYNC_RELEASE_STORE_PASSWORD
        // - RDPSYNC_RELEASE_KEY_ALIAS
        // - RDPSYNC_RELEASE_KEY_PASSWORD
        
        // Falls back to debug keystore if not provided
    }
}
```

### 3.2 Build Types

```kotlin
buildTypes {
    debug {
        isMinifyEnabled = false
    }
    release {
        isMinifyEnabled = false  // ⚠️ Proguard disabled
        signingConfig = signingConfigs.findByName("release") 
                        ?: signingConfigs.getByName("debug")
    }
}
```

**⚠️ Issue:** Release builds tidak minified (reverse engineering risk)

### 3.3 Output Paths

**Default Gradle Output:**
- Debug: `app/build/outputs/apk/debug/app-debug.apk`
- Release: `app/build/outputs/apk/release/app-release.apk`

**Existing workflow renames:**
```bash
app-release.apk → RDPsync-v1.4.0-arm64-v8a.apk
```

---

## 4. MULTI-ABI BUILD SETUP

### 4.1 Current State

**Problem:** Gradle `abiFilters` builds single APK dengan multiple ABIs atau single ABI.

**For separate APK per ABI**, need `splits` configuration:

```kotlin
splits {
    abi {
        isEnable = true
        reset()
        include("arm64-v8a", "x86_64")
        isUniversalApk = false
    }
}
```

### 4.2 Output dengan Splits

**With splits enabled:**
```
app/build/outputs/apk/release/
├── app-arm64-v8a-release.apk
└── app-x86_64-release.apk
```

**Without splits (current):**
```
app/build/outputs/apk/release/
└── app-release.apk  (contains all ABIs specified in abiFilters)
```

---

## 5. DEPENDENCY MATRIX

| Component | Source | Build Method | Cache Key |
|-----------|--------|--------------|-----------|
| **OpenSSL 3.5.9** | GitHub releases | Bash script | SHA256 + script hash |
| **FreeRDP 3.32.2** | GitHub clone | CMake + patches | Commit hash + patch scripts |
| **JNI Bridge** | Local C files | Direct Clang | Source file hashes |
| **Kotlin Code** | Local | Gradle | Gradle cache |
| **Android SDK** | sdkmanager | Pre-installed | - |
| **NDK 28.0.13004108** | sdkmanager | Pre-installed | - |

**External Dependencies:**
- Network access untuk download OpenSSL & FreeRDP sources
- Python 3 untuk patch scripts
- Bash untuk build orchestration
- 4+ CPU cores recommended (parallel build)

---

## 6. CATATAN KEAMANAN SIGNING

### 6.1 Production Signing

**Existing workflow supports:**
- Official release keystore via GitHub Secrets
- Base64 encoded PKCS12 (.p12) format
- Environment variable injection

**If secrets missing:**
- APK signed dengan debug keystore
- **⚠️ WARNING:** Debug-signed APK cannot be published to Play Store
- Users must enable "Install unknown apps" permission

### 6.2 Recommended Secrets Setup

```bash
# Generate keystore (if not exists)
keytool -genkeypair -v \
  -keystore sdeck-release.p12 \
  -storetype PKCS12 \
  -alias sdeck \
  -keyalg RSA -keysize 4096 \
  -validity 10000

# Encode to base64
base64 -w 0 sdeck-release.p12 > keystore.b64

# Set GitHub secrets:
# KEYSTORE_BASE64 = <content of keystore.b64>
# KEYSTORE_PASSWORD = <your store password>
# KEY_ALIAS = sdeck
# KEY_PASSWORD = <your key password>
```

---

## 7. KESIMPULAN & REKOMENDASI

### 7.1 Status Kesiapan

| Aspek | Status | Keterangan |
|-------|--------|------------|
| **Workflow CI/CD** | ✅ Ada | `.github/workflows/android.yml` functional |
| **Native Build Scripts** | ✅ Lengkap | OpenSSL + FreeRDP build automation |
| **Gradle Config** | ✅ Valid | Builds successfully |
| **Signing** | ⚠️ Optional | Falls back to debug if secrets missing |
| **Multi-ABI** | ⚠️ Single APK | Needs `splits` for separate APKs |
| **Cache Strategy** | ✅ Optimal | Native deps cached intelligently |

### 7.2 Rekomendasi Improvements

**High Priority:**

1. **Add APK Splits:**
   ```kotlin
   splits {
       abi {
           isEnable = true
           reset()
           include("arm64-v8a", "x86_64")
           isUniversalApk = false
       }
   }
   ```

2. **Temporary Keystore Generation:**
   - Workflow should auto-generate keystore jika secrets tidak ada
   - Memungkinkan unsigned development builds tetap installable

3. **Enable Proguard for Release:**
   ```kotlin
   release {
       isMinifyEnabled = true  // Change from false
   }
   ```

**Medium Priority:**

4. **GitHub Release Automation:**
   - Create release tag otomatis
   - Attach APK files directly (tidak dalam zip)
   - Generate release notes dari commit history

5. **Version Name Extraction:**
   - Parse `versionName` dari `build.gradle.kts` untuk dynamic naming
   - Avoid hardcoded version dalam workflow

---

## 8. LANGKAH BUILD MANUAL (Local)

**Prerequisites:**
```bash
# Ubuntu/Debian
sudo apt-get install -y \
  openjdk-21-jdk \
  python3 python3-pip \
  curl git build-essential

# Android SDK + NDK
export ANDROID_HOME=/opt/android-sdk
export ANDROID_NDK=$ANDROID_HOME/ndk/28.0.13004108

sdkmanager "platforms;android-35" \
  "build-tools;35.0.0" \
  "ndk;28.0.13004108" \
  "cmake;3.22.1"
```

**Build Commands:**
```bash
cd rdpsync-android

# Build native libraries (20-30 min first time)
bash scripts/build-native.sh

# Build APK
./gradlew assembleRelease

# Output
ls -lh app/build/outputs/apk/release/app-release.apk
```

**For multi-ABI:**
```bash
# Build arm64-v8a
ABI=arm64-v8a bash scripts/build-native.sh
./gradlew -PnativeAbis=arm64-v8a assembleRelease

# Build x86_64
ABI=x86_64 bash scripts/build-native.sh
./gradlew -PnativeAbis=x86_64 assembleRelease
```

---

**END OF BUILD READINESS AUDIT**
