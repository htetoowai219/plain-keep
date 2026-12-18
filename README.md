<div align="center">
  <img src="assets/plain-keep-app-icon-dark.svg" alt="Plain Keep icon" height="64" />
  <h1>plain-keep</h1>
  <p>Offline-first Android password and secrets manager encrypted locally with AES-256-GCM — part of the Plain Suite.</p>
  <p>
    <img src="https://img.shields.io/badge/Android-8.0%2B%20(API%2026)-4A7C64?style=flat-square" alt="Android 8.0+" />
    <img src="https://img.shields.io/badge/Kotlin-2.0.21-7F52FF?style=flat-square" alt="Kotlin 2.0.21" />
    <img src="https://img.shields.io/badge/Offline-No%20Internet%20Permission-242725?style=flat-square" alt="Offline Only" />
    <a href="LICENSE"><img src="https://img.shields.io/badge/license-MIT-84B59F?style=flat-square" alt="MIT License" /></a>
  </p>
</div>

Plain Keep stores logins, API keys, recovery codes, and confidential notes locally on the device without network access. It declares no `INTERNET` permission, encrypts every vault entry individually with AES-256-GCM in Room (SQLite), wraps the vault key via PBKDF2 and Android Keystore biometrics, and supports self-contained `.enc` backups through Android's Storage Access Framework.

## Quick Start

### Prerequisites
- JDK 17
- Android SDK (`compileSdk = 35`, `minSdk = 26`) with `ANDROID_HOME` or `local.properties` configured, or Android Studio
- An Android device (API 26+) or emulator for installation

### Build & Install
```bash
# 1. Clone the repository
git clone https://github.com/htetoowai219/plain-keep.git
cd plain-keep

# 2. Run JVM unit tests
./gradlew testDebugUnitTest

# 3. Build the debug APK (or signed release APK if keystore.properties is configured)
./gradlew assembleDebug
# ./gradlew assembleRelease

# 4. Install onto a connected Android device or emulator
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

You can also install the signed release APK (`plain-keep-v0.1.0.apk`) directly from the [v0.1.0 release](https://github.com/htetoowai219/plain-keep/releases/tag/v0.1.0).

## Key Features
- **Master Passphrase & Keystore Biometrics:** First launch creates a random 256-bit vault key wrapped with a `PBKDF2WithHmacSHA256` (`210,000` iterations, 16-byte random salt) key derived from the master passphrase. Optional `BiometricPrompt` enrollment wraps the same vault key inside `AndroidKeyStore` via `CryptoObject` so biometrics never bypass cryptographic decryption.
- **Vault Search & Adaptive Entry Forms:** Filters entries across `All`, `Logins`, `Keys`, and `Notes` in memory while unlocked, provides one-tap secret copying from the list, and adapts fields per category (including recovery code grids, clickable URLs, inline password generation, and an Amber-bordered delete confirmation dialog).
- **Cryptographic Password & Passphrase Generator:** Uses `java.security.SecureRandom` to build passwords (`8–64` chars across configurable uppercase, lowercase, numbers, and symbols) or passphrases (`3–8` words from an offline 512-word list with `-`, `_`, or space separators) with a real-time entropy bar.
- **Clipboard & Lifecycle Protection:** Marks copied secrets with `ClipDescription.EXTRA_IS_SENSITIVE` on Android 13+, clears the clipboard after `30s`, `60s`, or `Off` via a transient countdown bar, locks the vault via `ProcessLifecycleOwner` (`Immediate`, `1 minute`, or `5 minutes`), wipes the in-memory vault key on lock, and applies `WindowManager.LayoutParams.FLAG_SECURE` when enabled.
- **Encrypted Local Backups (`.enc`):** Exports and imports `PKB1` binary archives (`magic + version + KDF iterations + 16-byte salt + 12-byte IV + AES-256-GCM ciphertext`) via Storage Access Framework pickers with `Merge` and `Replace` modes.

## How It Works

`VaultRepository` keeps the unwrapped 256-bit data encryption key (`DEK`) and decrypted `VaultEntry` list exclusively in memory while the session is unlocked. Locking manually or via `ProcessLifecycleOwner` overwrites the `DEK` byte array with zeros and clears the in-memory entry list.

```text
Compose UI (Onboarding / Lock Gate / Vault / Detail / Edit / Generator / Settings)
   │
   ├──> VaultRepository
   │       ├──> VaultMetadataStore (vault_meta.dat: PBKDF2-wrapped DEK + optional Keystore-wrapped DEK)
   │       ├──> Room SQLite (plainkeep_vault.db: id, updatedAt, 12B IV, AES-256-GCM ciphertext)
   │       └──> VaultBackupCodec (.enc PKB1 archive) <──> Android SAF Document Pickers
   │
   ├──> AutoLockManager (ProcessLifecycleOwner) & ClipboardSafetyManager (EXTRA_IS_SENSITIVE)
   └──> PreferencesRepository ──> Jetpack DataStore (themeMode, autoLock, clipboardTimeout, FLAG_SECURE)
```

### Engineering Trade-Offs
- **Whole-Entry AEAD Blobs in Room:** Encrypting the entire serialized entry (`title`, `username`, `secret`, `url`, `recoveryCodes`, `notes`) with a per-entry 12-byte IV and the entry ID as AAD leaks zero metadata to SQLite while keeping unlocked search fast in memory.
- **Random DEK Wrapped by KEK + Keystore:** Separating the random 256-bit `DEK` from the PBKDF2 passphrase key (`KEK`) lets biometric unlock wrap the `DEK` in hardware-backed `AndroidKeyStore` without storing the user's master passphrase on disk.
- **Self-Contained Binary Entry & `.enc` Codecs:** `VaultEntryCodec` and `VaultBackupCodec` use `DataInputStream` / `DataOutputStream` with length-checked UTF-8 fields instead of reflection-based serializers, avoiding runtime dependencies and keeping backup verification pure JVM testable.

## Design System

Plain Keep implements the **Plain Suite — Matcha Design System** across three theme modes (`Dark`, `Light`, `System`):
- **Mineral Gray Dark Mode (Default):** `#1C1E1D` background, `#242725` surface, `#161817` navigation bar, `#323634` hairline border, `#84B59F` Matcha primary, `#E5A93C` Amber warning.
- **Milk & Matcha Light Mode:** `#F6F4EF` background, `#FDFCFA` surface, `#EFECE4` navigation bar, `#E2DDD3` hairline border, `#4A7C64` Matcha primary, `#D97706` Amber warning.

Surfaces are strictly flat (`1dp` hairline borders, `16dp` cards, `12dp` inputs and buttons, pill filters, zero shadows, zero gradients) with `Inter` (`400`, `500`), `JetBrains Mono` (`300`, `400`, `tnum`), custom `1.5dp` stroke vector icons, and a centered `560dp` max-width layout on tablets.

<details>
<summary>Tech Stack & Project Structure</summary>

### Stack
- **UI:** Kotlin `2.0.21`, Jetpack Compose (BOM `2024.10.01`), Navigation Compose `2.8.4`, Android 12+ `core-splashscreen` `1.0.1`
- **Security & Storage:** `javax.crypto` (`AES/GCM/NoPadding`, `PBKDF2WithHmacSHA256`), AndroidX Biometric `1.1.0`, Room `2.6.1` (KSP `2.0.21-1.0.28`), Preferences DataStore `1.1.1`, Lifecycle Process `2.8.7`
- **Testing:** JUnit `4.13.2`, Kotlinx Coroutines Test `1.9.0`

### Structure
```text
app/src/main/java/com/plainsuite/plainkeep/
├── data/
│   ├── local/               # VaultDatabase, VaultDao, VaultEntryEntity, VaultMetadataStore
│   ├── PreferencesRepository.kt
│   └── VaultRepository.kt
├── di/
│   └── AppContainer.kt
├── domain/
│   └── VaultModels.kt       # VaultEntry, EntryCategory, ThemeMode, AutoLockTimer, ClipboardTimeout
├── security/
│   ├── AutoLockManager.kt
│   ├── BiometricKeystoreManager.kt
│   ├── ClipboardSafetyManager.kt
│   ├── PassphraseWordlist.kt
│   ├── PasswordGenerator.kt
│   ├── VaultCodecs.kt       # VaultEntryCodec & VaultBackupCodec (.enc PKB1)
│   └── VaultCrypto.kt       # PBKDF2WithHmacSHA256, AES-256-GCM, memory wipe
├── ui/
│   ├── components/          # PlainIcons (1.5dp vectors), PlainComponents, BiometricPromptHelper
│   ├── navigation/          # PlainNavHost & 2-tab bottom bar
│   ├── screens/             # LockGateScreen, VaultListScreen, EntryDetailScreen, EntryEditScreen, GeneratorScreen, SettingsScreen
│   └── theme/               # Color.kt, Type.kt, Theme.kt (Matcha tokens)
├── MainActivity.kt          # FragmentActivity, FLAG_SECURE, SplashScreen + BootSplash overlay
└── PlainKeepApplication.kt
```

</details>

## Development & Testing
```bash
./gradlew testDebugUnitTest   # Run JVM unit tests (AES-256-GCM, .enc backup codec, generator)
./gradlew assembleDebug       # Build app/build/outputs/apk/debug/app-debug.apk
./gradlew assembleRelease     # Build R8-minified signed APK (requires keystore.properties)
```

## License
MIT. See [LICENSE](LICENSE) for details.
