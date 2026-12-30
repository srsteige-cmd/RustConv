# RustConv

<img src="store-assets/rustconv-playstore-icon-512.png" alt="RustConv icon" width="108" />

A fast, **100% offline** Android unit conversion application powered by a **Rust** core (`unit_converter_core`) bridged to **Kotlin & Jetpack Compose** via **Mozilla UniFFI**.

👉 **[Download Latest APK (GitHub Releases)](https://github.com/srsteige-cmd/RustConv/releases/latest)**

## Features

- **12 Unit Categories (115+ units)** — Length, Mass & Weight, Temperature, Volume, Area, Speed, Time, Digital Storage (SI & IEC binary), Data Transfer, Energy, Pressure, and Power.
- **100% Offline & Private** — Zero network permissions; all math runs natively in Rust on your device.
- **Conversion History** — Automatically saves conversions after typing pauses, pressing keyboard `Done`, copying a result, or tapping the save-history icon. Tap any past entry to restore its category, units, and value.
- **Pinned Favorites** — Bookmark frequently used unit pairs (e.g., `km ⇄ mi`, `°C ⇄ °F`, `GB ⇄ GiB`) to jump across categories in one tap.
- **Custom Precision Controls** — Switch between **Auto**, **Fixed**, and **Scientific** notation, pick `0–8` decimal places, and toggle thousands separators (`1,609.34` vs `1609.34`), formatted directly in Rust.
- **Live Category Breakdown** — View your entered value converted across every unit in the active category simultaneously.

## Project Layout

```text
RustConv/
├── Cargo.toml                  # Cargo workspace root
├── rust-core/                  # Rust unit conversion engine + UniFFI exports
│   ├── Cargo.toml
│   └── src/
│       ├── lib.rs              # Conversion logic, FormatOptions, favorites & Rust tests
│       └── bin/
│           └── uniffi-bindgen.rs
├── app/                        # Android Jetpack Compose application
│   ├── build.gradle.kts        # Wires cargo-ndk & uniffi-bindgen tasks automatically
│   └── src/
│       ├── main/kotlin/
│       │   ├── com/unitconverter/rust/     # Compose UI, ViewModel, Repository, PreferencesStore
│       │   └── uniffi/unit_converter_core/ # Auto-generated UniFFI Kotlin bindings
│       └── test/kotlin/        # ViewModel + real Rust FFI JVM integration tests
└── settings.gradle.kts
```

## Building From Source

### 1. Run Rust Core Unit Tests
```powershell
cargo test --workspace
```

### 2. Regenerate Kotlin Bindings (after changing `rust-core/src/lib.rs`)
```powershell
.\gradlew.bat :app:generateUniffiBindings
```

### 3. Build Android Debug APK & Run JVM + FFI Unit Tests
Gradle automatically cross-compiles `libunit_converter_core.so` via `cargo-ndk` into `app/src/main/jniLibs/` before packaging the APK:
```powershell
.\gradlew.bat assembleDebug testDebugUnitTest
```

## License

Licensed under the [Apache License, Version 2.0](LICENSE).
