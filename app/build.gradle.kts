import com.google.gms.googleservices.GoogleServicesPlugin.MissingGoogleServicesStrategy
import java.net.HttpURLConnection
import java.net.URI

plugins {
  alias(libs.plugins.android.application)
  alias(libs.plugins.kotlin.compose)
  alias(libs.plugins.google.devtools.ksp)
  alias(libs.plugins.secrets)
  alias(libs.plugins.google.services)
}

android {
  namespace = "com.example"
  compileSdk { version = release(36) { minorApiLevel = 1 } }

  defaultConfig {
    applicationId = "com.aistudio.narcistos.kxmpzq"
    minSdk = 24
    targetSdk = 36
    versionCode = 9
    versionName = "9.0"

    testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    ndk {
      abiFilters += listOf("arm64-v8a", "x86_64")
    }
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
      isMinifyEnabled = true
      isShrinkResources = true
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
  testOptions {
    unitTests {
      isIncludeAndroidResources = true
      all {
        it.systemProperty(
          "robolectric.dependency.repo.url",
          "https://maven-central.storage-download.googleapis.com/maven2"
        )
        it.systemProperty("robolectric.dependency.repo.id", "central")
      }
    }
  }
  sourceSets {
    getByName("main") {
      // Excluded from the base APK/AAB to keep binary well under Play's 200 MB limit and avoid emulator install stalls.
      assets.setSrcDirs(emptyList<String>())
    }
  }
  androidResources {
    noCompress += listOf("onnx", "bin", "txt")
  }
  packaging {
    jniLibs {
      useLegacyPackaging = false
    }
  }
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

// Some unused dependencies are commented out below instead of being removed.
// This makes it easy to add them back in the future if needed.
dependencies {
  implementation(platform(libs.androidx.compose.bom))
  implementation(platform(libs.firebase.bom))
  // implementation(libs.accompanist.permissions)
  implementation(libs.androidx.activity.compose)
  // implementation(libs.androidx.camera.camera2)
  // implementation(libs.androidx.camera.core)
  // implementation(libs.androidx.camera.lifecycle)
  // implementation(libs.androidx.camera.view)
  implementation(libs.androidx.compose.material.icons.core)
  implementation(libs.androidx.compose.material.icons.extended)
  implementation(libs.androidx.compose.material3)
  implementation(libs.androidx.compose.ui)
  implementation(libs.androidx.compose.ui.graphics)
  implementation(libs.androidx.compose.ui.tooling.preview)
  implementation(libs.androidx.core.ktx)
  implementation(libs.androidx.datastore.preferences)
  implementation(libs.androidx.lifecycle.runtime.compose)
  implementation(libs.androidx.lifecycle.runtime.ktx)
  implementation(libs.androidx.lifecycle.viewmodel.compose)
  // implementation(libs.androidx.navigation.compose)
  implementation(libs.androidx.room.ktx)
  implementation(libs.androidx.room.runtime)
  // implementation(libs.coil.compose)
  // implementation(libs.converter.moshi)
  implementation(libs.firebase.ai)
  // Uncomment to use Firestore:
  // implementation(libs.firebase.firestore)

  // Uncomment ALL FOUR of the following dependencies together to use Firebase Auth and Google
  // Sign-In via Credential Manager:
  // implementation(libs.firebase.auth)
  // implementation(libs.androidx.credentials)
  // implementation(libs.androidx.credentials.play.services)
  // implementation(libs.googleid)
  implementation(libs.firebase.appcheck.recaptcha)
  implementation(libs.firebase.appcheck.debug)
  implementation(libs.kotlinx.coroutines.android)
  implementation(libs.kotlinx.coroutines.core)
  // implementation(libs.logging.interceptor)
  // implementation(libs.moshi.kotlin)
  // implementation(libs.okhttp)
  implementation(libs.play.billing.ktx)
  implementation(files("libs/sherpa-onnx-static-link-onnxruntime-2.0.3.aar"))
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
  "ksp"(libs.androidx.room.compiler)
  // "ksp"(libs.moshi.kotlin.codegen)
}

val kokoroAssetsDirProp = layout.projectDirectory.dir("src/main/assets/kokoro")
val kokoroArchiveProp = layout.buildDirectory.file("kokoro-cache/kokoro-int8-en-v0_19.tar.bz2")
val asrAssetsDirProp = layout.projectDirectory.dir("src/main/assets/asr")
val asrArchiveProp = layout.buildDirectory.file("asr-cache/sherpa-onnx-streaming-zipformer-en-20M-2023-02-17.tar.bz2")
val sherpaAarProp = layout.projectDirectory.file("libs/sherpa-onnx-static-link-onnxruntime-2.0.3.aar")

val downloadKokoroArchive = tasks.register("downloadKokoroArchive") {
  val targetArchive = kokoroArchiveProp.get().asFile
  val markerModel = kokoroAssetsDirProp.file("model.int8.onnx").asFile
  onlyIf { !markerModel.exists() && (!targetArchive.exists() || targetArchive.length() < 50_000_000L) }
  doLast {
    targetArchive.parentFile.mkdirs()
    var currentUrl = URI.create(
      "https://github.com/k2-fsa/sherpa-onnx/releases/download/tts-models/kokoro-int8-en-v0_19.tar.bz2"
    ).toURL()
    var conn: HttpURLConnection
    var hops = 0
    while (true) {
      conn = (currentUrl.openConnection() as HttpURLConnection).apply {
        instanceFollowRedirects = false
        connectTimeout = 30_000
        readTimeout = 120_000
      }
      val code = conn.responseCode
      if (code in 300..399) {
        val location = conn.getHeaderField("Location")
          ?: error("Redirect $code without Location for $currentUrl")
        conn.disconnect()
        currentUrl = URI.create(location).toURL()
        hops++
        require(hops < 8) { "Too many redirects downloading Kokoro assets" }
      } else {
        require(code in 200..299) { "HTTP $code downloading Kokoro assets from $currentUrl" }
        break
      }
    }
    conn.inputStream.use { input ->
      targetArchive.outputStream().use { output ->
        input.copyTo(output, bufferSize = 65_536)
      }
    }
    conn.disconnect()
  }
}

val extractKokoroAssets = tasks.register<Copy>("extractKokoroAssets") {
  dependsOn(downloadKokoroArchive)
  val assetsDir = kokoroAssetsDirProp.asFile
  val markerModel = kokoroAssetsDirProp.file("model.int8.onnx").asFile
  val markerDict = kokoroAssetsDirProp.file("espeak-ng-data/en_dict").asFile
  onlyIf { !markerModel.exists() || !markerDict.exists() }
  from(tarTree(resources.bzip2(kokoroArchiveProp))) {
    include(
      "kokoro-int8-en-v0_19/model.int8.onnx",
      "kokoro-int8-en-v0_19/voices.bin",
      "kokoro-int8-en-v0_19/tokens.txt",
      "kokoro-int8-en-v0_19/espeak-ng-data/phontab",
      "kokoro-int8-en-v0_19/espeak-ng-data/phonindex",
      "kokoro-int8-en-v0_19/espeak-ng-data/phondata",
      "kokoro-int8-en-v0_19/espeak-ng-data/phondata-manifest",
      "kokoro-int8-en-v0_19/espeak-ng-data/intonations",
      "kokoro-int8-en-v0_19/espeak-ng-data/en_dict",
      "kokoro-int8-en-v0_19/espeak-ng-data/lang/gmw/en*"
    )
    eachFile {
      val trimmed = relativePath.segments.drop(1).toTypedArray()
      relativePath = RelativePath(true, *trimmed)
    }
    includeEmptyDirs = false
  }
  into(assetsDir)
}

val downloadZipformerAsrArchive = tasks.register("downloadZipformerAsrArchive") {
  val targetArchive = asrArchiveProp.get().asFile
  val markerEncoder = asrAssetsDirProp.file("encoder-epoch-99-avg-1.int8.onnx").asFile
  onlyIf { !markerEncoder.exists() && (!targetArchive.exists() || targetArchive.length() < 10_000_000L) }
  doLast {
    targetArchive.parentFile.mkdirs()
    var currentUrl = URI.create(
      "https://github.com/k2-fsa/sherpa-onnx/releases/download/asr-models/sherpa-onnx-streaming-zipformer-en-20M-2023-02-17.tar.bz2"
    ).toURL()
    var conn: HttpURLConnection
    var hops = 0
    while (true) {
      conn = (currentUrl.openConnection() as HttpURLConnection).apply {
        instanceFollowRedirects = false
        connectTimeout = 30_000
        readTimeout = 120_000
      }
      val code = conn.responseCode
      if (code in 300..399) {
        val location = conn.getHeaderField("Location")
          ?: error("Redirect $code without Location for $currentUrl")
        conn.disconnect()
        currentUrl = URI.create(location).toURL()
        hops++
        require(hops < 8) { "Too many redirects downloading Zipformer ASR assets" }
      } else {
        require(code in 200..299) { "HTTP $code downloading Zipformer ASR assets from $currentUrl" }
        break
      }
    }
    conn.inputStream.use { input ->
      targetArchive.outputStream().use { output ->
        input.copyTo(output, bufferSize = 65_536)
      }
    }
    conn.disconnect()
  }
}

val extractZipformerAsrAssets = tasks.register<Copy>("extractZipformerAsrAssets") {
  dependsOn(downloadZipformerAsrArchive)
  val assetsDir = asrAssetsDirProp.asFile
  val markerEncoder = asrAssetsDirProp.file("encoder-epoch-99-avg-1.int8.onnx").asFile
  val markerTokens = asrAssetsDirProp.file("tokens.txt").asFile
  onlyIf { !markerEncoder.exists() || !markerTokens.exists() }
  from(tarTree(resources.bzip2(asrArchiveProp))) {
    include(
      "sherpa-onnx-streaming-zipformer-en-20M-2023-02-17/encoder-epoch-99-avg-1.int8.onnx",
      "sherpa-onnx-streaming-zipformer-en-20M-2023-02-17/decoder-epoch-99-avg-1.onnx",
      "sherpa-onnx-streaming-zipformer-en-20M-2023-02-17/joiner-epoch-99-avg-1.int8.onnx",
      "sherpa-onnx-streaming-zipformer-en-20M-2023-02-17/tokens.txt"
    )
    eachFile {
      val trimmed = relativePath.segments.drop(1).toTypedArray()
      relativePath = RelativePath(true, *trimmed)
    }
    includeEmptyDirs = false
  }
  into(assetsDir)
}

val downloadSherpaOnnxAar = tasks.register("downloadSherpaOnnxAar") {
  val targetAar = sherpaAarProp.asFile
  onlyIf { !targetAar.exists() || targetAar.length() < 10_000_000L }
  doLast {
    targetAar.parentFile.mkdirs()
    var currentUrl = URI.create(
      "https://github.com/k2-fsa/sherpa-onnx/releases/download/v2.0.3/sherpa-onnx-static-link-onnxruntime-2.0.3.aar"
    ).toURL()
    var conn: HttpURLConnection
    var hops = 0
    while (true) {
      conn = (currentUrl.openConnection() as HttpURLConnection).apply {
        instanceFollowRedirects = false
        connectTimeout = 30_000
        readTimeout = 120_000
      }
      val code = conn.responseCode
      if (code in 300..399) {
        val location = conn.getHeaderField("Location")
          ?: error("Redirect $code without Location for $currentUrl")
        conn.disconnect()
        currentUrl = URI.create(location).toURL()
        hops++
        require(hops < 8) { "Too many redirects downloading sherpa-onnx AAR" }
      } else {
        require(code in 200..299) { "HTTP $code downloading sherpa-onnx AAR from $currentUrl" }
        break
      }
    }
    conn.inputStream.use { input ->
      targetAar.outputStream().use { output ->
        input.copyTo(output, bufferSize = 65_536)
      }
    }
    conn.disconnect()
  }
}

tasks.named("preBuild").configure {
  dependsOn(downloadSherpaOnnxAar)
}
