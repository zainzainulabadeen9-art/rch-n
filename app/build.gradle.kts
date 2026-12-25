import com.google.gms.googleservices.GoogleServicesPlugin.MissingGoogleServicesStrategy
import java.io.File
import java.util.Base64

plugins {
  alias(libs.plugins.android.application)
  alias(libs.plugins.kotlin.compose)
  alias(libs.plugins.google.devtools.ksp)
  alias(libs.plugins.secrets)
  alias(libs.plugins.google.services)
}

android {
  namespace = "com.example"
  compileSdk { version = release(37) { minorApiLevel = 0 } }

  defaultConfig {
    applicationId = "com.aistudio.realcasinohub.rchxqm"
    minSdk = 24
    targetSdk = 37
    versionCode = 1
    versionName = "1.0"

    testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
  }

  // Do not remove or modify these signingConfigs. They are necessary for building, installing,
  // and updating Android apps in AI Studio.
  signingConfigs {
    create("release") {
      val keystorePath = System.getenv("KEYSTORE_PATH") ?: "${rootDir}/my-upload-key.jks"
      storeFile = file(keystorePath)
      storePassword = System.getenv("STORE_PASSWORD")
      keyAlias = "upload"
      keyPassword = System.getenv("KEY_PASSWORD")
    }
    create("debugConfig") {
      storeFile = file("${rootDir}/debug.keystore")
      storePassword = "android"
      keyAlias = "androiddebugkey"
      keyPassword = "android"
    }
  }

  buildTypes {
    release {
      isCrunchPngs = false
      isMinifyEnabled = false
      proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
      // Do not remove or modify this signingConfig assignment. It is necessary for Android apps in
      // AI Studio.
      signingConfig = signingConfigs.getByName("release")
    }
    debug {
      // Do not remove or modify this signingConfig assignment. It is necessary for Android apps in
      // AI Studio.
      signingConfig = signingConfigs.getByName("debugConfig")
    }
  }
  compileOptions {
    sourceCompatibility = JavaVersion.VERSION_11
    targetCompatibility = JavaVersion.VERSION_11
  }
  buildFeatures {
    compose = true
    buildConfig = true
  }
  testOptions { unitTests { isIncludeAndroidResources = true } }
  dependenciesInfo {
    includeInApk = false
    includeInBundle = true
  }
}

// Configure the Secrets Gradle Plugin to use .env and .env.example files
// to match the convention used in Web projects.
secrets {
  propertiesFileName = ".env"
  defaultPropertiesFileName = ".env.example"
  ignoreList.add("FIREBASE_APPCHECK_DEBUG_TOKEN")
}

googleServices { missingGoogleServicesStrategy = MissingGoogleServicesStrategy.WARN }

// Automatically ensures debugConfig's keystore exists before builds (even after cloning from Git or
// exporting to Windows/macOS/Linux Android Studio where debug.keystore and debug.keystore.base64 may
// both be absent), while leaving an existing debug.keystore and all signingConfigs untouched.
abstract class EnsureDebugKeystoreTask : org.gradle.api.DefaultTask() {
  @get:org.gradle.api.tasks.Internal
  abstract val base64Candidates: org.gradle.api.provider.ListProperty<String>

  @get:org.gradle.api.tasks.Internal
  abstract val keystoreCandidates: org.gradle.api.provider.ListProperty<String>

  @get:org.gradle.api.tasks.Internal
  abstract val debugKeystore: org.gradle.api.file.RegularFileProperty

  @get:org.gradle.api.tasks.Internal
  abstract val androidHomeDir: org.gradle.api.provider.Property<String>

  @get:org.gradle.api.tasks.Internal
  abstract val androidUserHomeEnv: org.gradle.api.provider.Property<String>

  @get:org.gradle.api.tasks.Internal
  abstract val androidSdkHomeEnv: org.gradle.api.provider.Property<String>

  @get:org.gradle.api.tasks.Internal
  abstract val javaHomeDir: org.gradle.api.provider.Property<String>

  @get:javax.inject.Inject
  abstract val execOperations: org.gradle.process.ExecOperations

  init {
    outputs.upToDateWhen {
      val file = debugKeystore.get().asFile
      file.exists() && file.length() > 0L
    }
  }

  @org.gradle.api.tasks.TaskAction
  fun ensure() {
    val target = debugKeystore.get().asFile
    if (target.exists() && target.length() > 0L) {
      return
    }
    val parent = target.parentFile
      ?: throw org.gradle.api.GradleException("Cannot determine parent directory for ${target.path}.")
    parent.mkdirs()

    // 1) Auto-connect an existing debug.keystore.base64 from root, app/, or parent folder.
    val encodedFile =
      base64Candidates.get()
        .map { File(it) }
        .firstOrNull { it.exists() && it.length() > 0L }
    if (encodedFile != null) {
      val normalizedBase64 =
        encodedFile.readText(Charsets.UTF_8)
          .removePrefix("\uFEFF")
          .filterNot { it.isWhitespace() }
      val decoded = Base64.getDecoder().decode(normalizedBase64)
      if (decoded.isEmpty()) {
        throw org.gradle.api.GradleException(
          "Decoded debug.keystore.base64 is empty: ${encodedFile.absolutePath}"
        )
      }
      val tempFile = File.createTempFile("debug_keystore_", ".tmp", parent)
      try {
        tempFile.writeBytes(decoded)
        if (!tempFile.renameTo(target)) {
          tempFile.copyTo(target, overwrite = true)
          tempFile.delete()
        }
      } catch (e: Exception) {
        tempFile.delete()
        throw e
      }
      logger.lifecycle("Restored debug keystore from ${encodedFile.absolutePath} to ${target.absolutePath}.")
      return
    }

    // 2) Auto-connect an existing debug.keystore from app/, parent folder, or Android Studio home.
    val allKeystoreCandidates =
      keystoreCandidates.get().map { File(it) } +
        listOfNotNull(
          androidUserHomeEnv.orNull?.takeIf { it.isNotBlank() }?.let { File(it, "debug.keystore") },
          androidSdkHomeEnv.orNull?.takeIf { it.isNotBlank() }?.let { File(it, ".android/debug.keystore") },
          File(androidHomeDir.get(), ".android/debug.keystore"),
        )
    val existingKeystore =
      allKeystoreCandidates.firstOrNull {
        it.exists() && it.length() > 0L && it.canonicalPath != target.canonicalPath
      }
    if (existingKeystore != null) {
      existingKeystore.copyTo(target, overwrite = false)
      logger.lifecycle("Auto-connected debug keystore from ${existingKeystore.absolutePath} to ${target.absolutePath}.")
      return
    }

    // 3) Auto-generate a standard Android debug keystore via JDK keytool so builds never fail.
    val javaHome = javaHomeDir.orNull.orEmpty()
    val keytoolCandidates =
      listOf(
        File(javaHome, "bin/keytool.exe"),
        File(javaHome, "bin/keytool"),
      )
    val keytoolExecutable =
      keytoolCandidates.firstOrNull { it.exists() }?.absolutePath ?: "keytool"
    val tempKeystore = File(parent, "debug_keystore_${System.nanoTime()}.tmp")
    try {
      execOperations.exec {
        commandLine(
          keytoolExecutable,
          "-genkeypair",
          "-noprompt",
          "-keystore", tempKeystore.absolutePath,
          "-storepass", "android",
          "-alias", "androiddebugkey",
          "-keypass", "android",
          "-keyalg", "RSA",
          "-keysize", "2048",
          "-validity", "10000",
          "-dname", "CN=Android Debug,O=Android,C=US",
        )
      }
      if (!tempKeystore.renameTo(target)) {
        tempKeystore.copyTo(target, overwrite = true)
        tempKeystore.delete()
      }
    } catch (e: Exception) {
      tempKeystore.delete()
      throw org.gradle.api.GradleException(
        "Failed to auto-generate debug keystore at '${target.absolutePath}' using '$keytoolExecutable'.",
        e
      )
    }
    logger.warn(
      "Generated a new standard Android debug keystore at ${target.absolutePath}. " +
        "Add its SHA-1/SHA-256 fingerprint in Firebase Console if using Google Sign-In on this local build."
    )
  }
}

val debugConfigStoreFile =
  requireNotNull(android.signingConfigs.getByName("debugConfig").storeFile) {
    "signingConfigs.debugConfig.storeFile must be configured."
  }

val rootDirPath = rootProject.layout.projectDirectory.asFile.absolutePath
val appDirPath = layout.projectDirectory.asFile.absolutePath
val parentDirPath = rootProject.layout.projectDirectory.asFile.parentFile?.absolutePath

val ensureDebugKeystore =
  tasks.register<EnsureDebugKeystoreTask>("ensureDebugKeystore") {
    group = "signing"
    description = "Auto-connects, restores, or generates debugConfig's debug.keystore when missing."
    base64Candidates.set(
      listOfNotNull(
        File(rootDirPath, "debug.keystore.base64").absolutePath,
        File(appDirPath, "debug.keystore.base64").absolutePath,
        parentDirPath?.let { File(it, "debug.keystore.base64").absolutePath },
      )
    )
    keystoreCandidates.set(
      listOfNotNull(
        File(appDirPath, "debug.keystore").absolutePath,
        parentDirPath?.let { File(it, "debug.keystore").absolutePath },
      )
    )
    debugKeystore.set(debugConfigStoreFile)
    androidHomeDir.set(providers.systemProperty("user.home"))
    androidUserHomeEnv.set(providers.environmentVariable("ANDROID_USER_HOME").orElse(""))
    androidSdkHomeEnv.set(providers.environmentVariable("ANDROID_SDK_HOME").orElse(""))
    javaHomeDir.set(providers.systemProperty("java.home"))
  }

val debugSigningTaskNames =
  setOf(
    "preBuild",
    "validateSigningDebug",
    "validateSigningDebugAndroidTest",
    "signingConfigWriterDebug",
    "signingConfigWriterDebugAndroidTest",
    "signingReport",
    "packageDebug",
    "packageDebugAndroidTest",
    "installDebug",
  )

tasks.configureEach {
  if (name in debugSigningTaskNames) {
    dependsOn(ensureDebugKeystore)
  }
}

// Some unused dependencies are commented out below instead of being removed.
// This makes it easy to add them back in the future if needed.
dependencies {
  implementation(platform(libs.androidx.compose.bom))
  implementation(platform(libs.firebase.bom))
  // implementation(libs.accompanist.permissions)
  implementation(libs.androidx.activity.compose)
  implementation(libs.androidx.camera.camera2)
  implementation(libs.androidx.camera.core)
  implementation(libs.androidx.camera.lifecycle)
  implementation(libs.androidx.camera.view)
  implementation(libs.androidx.compose.material.icons.core)
  implementation(libs.androidx.compose.material.icons.extended)
  implementation(libs.androidx.compose.material3)
  implementation(libs.androidx.compose.ui)
  implementation(libs.androidx.compose.ui.graphics)
  implementation(libs.androidx.compose.ui.tooling.preview)
  implementation(libs.androidx.core.ktx)
  // implementation(libs.androidx.datastore.preferences)
  implementation(libs.androidx.lifecycle.runtime.compose)
  implementation(libs.androidx.lifecycle.runtime.ktx)
  implementation(libs.androidx.lifecycle.viewmodel.compose)
  // implementation(libs.androidx.navigation.compose)
  // implementation(libs.androidx.room.ktx)
  // implementation(libs.androidx.room.runtime)
  implementation(libs.coil.compose)
  // implementation(libs.converter.moshi)
  // implementation(libs.firebase.ai)
  implementation(libs.firebase.firestore)
  implementation(libs.firebase.auth)
  implementation(libs.androidx.credentials)
  implementation(libs.androidx.credentials.play.services)
  implementation(libs.googleid)
  // implementation(libs.firebase.appcheck.recaptcha)
  // implementation(libs.firebase.appcheck.debug)
  implementation(libs.kotlinx.coroutines.android)
  implementation(libs.kotlinx.coroutines.core)
  implementation(libs.zxing.core)
  // implementation(libs.logging.interceptor)
  // implementation(libs.moshi.kotlin)
  // implementation(libs.okhttp)
  // implementation(libs.play.services.location)
  // implementation(libs.retrofit)
  testImplementation(libs.androidx.compose.ui.test.junit4)
  testImplementation(libs.androidx.core)
  testImplementation(libs.androidx.junit)
  testImplementation(libs.junit)
  testImplementation(libs.kotlinx.coroutines.test)
  testImplementation(libs.robolectric)
  androidTestImplementation(platform(libs.androidx.compose.bom))
  androidTestImplementation(libs.androidx.compose.ui.test.junit4)
  androidTestImplementation(libs.androidx.espresso.core)
  androidTestImplementation(libs.androidx.junit)
  androidTestImplementation(libs.androidx.runner)
  debugImplementation(libs.androidx.compose.ui.test.manifest)
  debugImplementation(libs.androidx.compose.ui.tooling)
  // "ksp"(libs.androidx.room.compiler)
  // "ksp"(libs.moshi.kotlin.codegen)
}
