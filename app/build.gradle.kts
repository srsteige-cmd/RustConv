import java.util.Properties

plugins {
  alias(libs.plugins.android.application)
  alias(libs.plugins.compose.compiler)
  alias(libs.plugins.kotlin.serialization)
}

val configuredNdkVersion = "28.2.13676358"
val rootDirFile = rootProject.projectDir
val jniLibsDir = layout.projectDirectory.dir("src/main/jniLibs").asFile
val rustCoreDir = rootDirFile.resolve("rust-core")

val isWindowsHost = System.getProperty("os.name").lowercase().contains("win")
val cargoExeName = if (isWindowsHost) "cargo.exe" else "cargo"
val userCargoBin = File(System.getProperty("user.home"), ".cargo/bin")
val cargoExecutable =
  userCargoBin.resolve(cargoExeName).takeIf { it.exists() }?.absolutePath ?: cargoExeName

val localProps =
  Properties().apply {
    val propFile = rootDirFile.resolve("local.properties")
    if (propFile.exists()) {
      propFile.inputStream().use { load(it) }
    }
  }

val keystoreProps =
  Properties().apply {
    val propFile = rootDirFile.resolve("keystore.properties")
    if (propFile.exists()) {
      propFile.inputStream().use { load(it) }
    }
  }
val hasReleaseSigning =
  keystoreProps.getProperty("storeFile")?.let { path ->
    val pw = keystoreProps.getProperty("storePassword").orEmpty()
    pw.isNotBlank() && pw != "REPLACE_WITH_YOUR_KEYSTORE_PASSWORD" && File(path).exists()
  } == true

val sdkDirPath =
  localProps.getProperty("sdk.dir")
    ?: System.getenv("ANDROID_HOME")
    ?: System.getenv("ANDROID_SDK_ROOT")
    ?: File(System.getProperty("user.home"), "AppData/Local/Android/Sdk").absolutePath
val ndkHomeDir = File(sdkDirPath, "ndk/$configuredNdkVersion")
val enrichedPath =
  if (userCargoBin.exists()) {
    "${userCargoBin.absolutePath}${File.pathSeparator}${System.getenv("PATH").orEmpty()}"
  } else {
    System.getenv("PATH").orEmpty()
  }

android {
  namespace = "com.unitconverter.rust"
  compileSdk {
    version = release(37) {
      minorApiLevel = 0
    }
  }
  ndkVersion = configuredNdkVersion

  defaultConfig {
    applicationId = "dev.steige_cmd.unitconverter"
    minSdk = 26
    targetSdk = 36
    versionCode = 1
    versionName = "1.0"
  }

  signingConfigs {
    if (hasReleaseSigning) {
      create("release") {
        storeFile = File(keystoreProps.getProperty("storeFile"))
        storePassword = keystoreProps.getProperty("storePassword")
        keyAlias = keystoreProps.getProperty("keyAlias")
        keyPassword =
          keystoreProps.getProperty("keyPassword")?.takeIf { it.isNotBlank() }
            ?: keystoreProps.getProperty("storePassword")
      }
    }
  }

  buildTypes {
    release {
      isMinifyEnabled = true
      isShrinkResources = true
      if (hasReleaseSigning) {
        signingConfig = signingConfigs.getByName("release")
      }
      proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
    }
  }
  compileOptions {
    sourceCompatibility = JavaVersion.VERSION_17
    targetCompatibility = JavaVersion.VERSION_17
  }
  buildFeatures {
    compose = true
    aidl = false
    buildConfig = false
    shaders = false
  }

  testOptions {
    unitTests.all {
      it.systemProperty("jna.library.path", rootDirFile.resolve("target/debug").absolutePath)
    }
  }

  packaging {
    resources {
      excludes += "/META-INF/{AL2.0,LGPL2.1}"
    }
  }
}

kotlin {
  jvmToolchain(17)
}

val buildRustAndroidDebug by
  tasks.registering(Exec::class) {
    group = "rust"
    description =
      "Compiles unit_converter_core via cargo-ndk for Android debug ABIs (arm64-v8a, x86_64)"
    workingDir = rootDirFile
    environment("ANDROID_NDK_HOME", ndkHomeDir.absolutePath)
    environment("PATH", enrichedPath)
    inputs.dir(rustCoreDir.resolve("src"))
    inputs.file(rustCoreDir.resolve("Cargo.toml"))
    inputs.file(rootDirFile.resolve("Cargo.toml"))
    outputs.file(jniLibsDir.resolve("arm64-v8a/libunit_converter_core.so"))
    outputs.file(jniLibsDir.resolve("x86_64/libunit_converter_core.so"))
    commandLine(
      cargoExecutable,
      "ndk",
      "-t",
      "arm64-v8a",
      "-t",
      "x86_64",
      "-o",
      jniLibsDir.absolutePath,
      "build",
      "-p",
      "unit_converter_core",
    )
  }

val buildRustAndroidRelease by
  tasks.registering(Exec::class) {
    group = "rust"
    description = "Compiles optimized unit_converter_core via cargo-ndk for all Android ABIs"
    workingDir = rootDirFile
    environment("ANDROID_NDK_HOME", ndkHomeDir.absolutePath)
    environment("PATH", enrichedPath)
    inputs.dir(rustCoreDir.resolve("src"))
    inputs.file(rustCoreDir.resolve("Cargo.toml"))
    inputs.file(rootDirFile.resolve("Cargo.toml"))
    outputs.file(jniLibsDir.resolve("arm64-v8a/libunit_converter_core.so"))
    outputs.file(jniLibsDir.resolve("armeabi-v7a/libunit_converter_core.so"))
    outputs.file(jniLibsDir.resolve("x86_64/libunit_converter_core.so"))
    outputs.file(jniLibsDir.resolve("x86/libunit_converter_core.so"))
    commandLine(
      cargoExecutable,
      "ndk",
      "-t",
      "arm64-v8a",
      "-t",
      "armeabi-v7a",
      "-t",
      "x86_64",
      "-t",
      "x86",
      "-o",
      jniLibsDir.absolutePath,
      "build",
      "-p",
      "unit_converter_core",
      "--release",
    )
  }

val hostLibExtension =
  when {
    isWindowsHost -> "dll"
    System.getProperty("os.name").lowercase().contains("mac") -> "dylib"
    else -> "so"
  }
val hostLibPrefix = if (isWindowsHost) "" else "lib"

val buildRustHostDebug by
  tasks.registering(Exec::class) {
    group = "rust"
    description = "Compiles unit_converter_core on host for UniFFI binding generation and JVM tests"
    workingDir = rootDirFile
    environment("PATH", enrichedPath)
    inputs.dir(rustCoreDir.resolve("src"))
    inputs.file(rustCoreDir.resolve("Cargo.toml"))
    outputs.file(rootDirFile.resolve("target/debug/${hostLibPrefix}unit_converter_core.$hostLibExtension"))
    commandLine(cargoExecutable, "build", "-p", "unit_converter_core")
  }

val generateUniffiBindings by
  tasks.registering(Exec::class) {
    group = "rust"
    description = "Regenerates Kotlin UniFFI bindings from the compiled Rust library"
    dependsOn(buildRustHostDebug)
    workingDir = rootDirFile
    environment("PATH", enrichedPath)
    inputs.dir(rustCoreDir.resolve("src"))
    outputs.file(
      layout.projectDirectory.file(
        "src/main/kotlin/uniffi/unit_converter_core/unit_converter_core.kt"
      )
    )
    commandLine(
      cargoExecutable,
      "run",
      "-p",
      "unit_converter_core",
      "--features",
      "cli",
      "--bin",
      "uniffi-bindgen",
      "--",
      "generate",
      "--library",
      "target/debug/${hostLibPrefix}unit_converter_core.$hostLibExtension",
      "--language",
      "kotlin",
      "--out-dir",
      "app/src/main/kotlin",
      "--no-format",
    )
  }

tasks.configureEach {
  when (name) {
    "mergeDebugJniLibFolders" -> dependsOn(buildRustAndroidDebug)
    "mergeReleaseJniLibFolders" -> dependsOn(buildRustAndroidRelease)
    "testDebugUnitTest" -> dependsOn(buildRustHostDebug)
  }
}

dependencies {
  val composeBom = platform(libs.androidx.compose.bom)
  implementation(composeBom)
  androidTestImplementation(composeBom)

  // JNA AAR required by UniFFI Kotlin bindings on Android
  implementation(libs.jna) {
    artifact {
      type = "aar"
    }
  }

  // Core Android dependencies
  implementation(libs.androidx.core.ktx)
  implementation(libs.androidx.lifecycle.runtime.ktx)
  implementation(libs.androidx.activity.compose)

  // Arch Components
  implementation(libs.androidx.lifecycle.runtime.compose)
  implementation(libs.androidx.lifecycle.viewmodel.compose)

  // Compose
  implementation(libs.androidx.compose.ui)
  implementation(libs.androidx.compose.ui.tooling.preview)
  implementation(libs.androidx.compose.material3)
  // Tooling
  debugImplementation(libs.androidx.compose.ui.tooling)
  // Instrumented tests
  androidTestImplementation(libs.androidx.compose.ui.test.junit4)
  debugImplementation(libs.androidx.compose.ui.test.manifest)

  // Local tests: JUnit, coroutines, and standard JNA jar for host Rust FFI tests
  testImplementation(libs.junit)
  testImplementation(libs.kotlinx.coroutines.test)
  testImplementation(libs.jna)

  // Instrumented tests: JUnit rules and runners
  androidTestImplementation(libs.androidx.test.core)
  androidTestImplementation(libs.androidx.test.ext.junit)
  androidTestImplementation(libs.androidx.test.runner)
  androidTestImplementation(libs.androidx.test.espresso.core)

  // Navigation
  implementation(libs.androidx.navigation3.ui)
  implementation(libs.androidx.navigation3.runtime)
  implementation(libs.androidx.lifecycle.viewmodel.navigation3)
}
