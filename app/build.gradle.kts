import java.util.Properties

plugins {
  alias(libs.plugins.android.application)
  alias(libs.plugins.compose.compiler)
  alias(libs.plugins.kotlin.serialization)
}

// The release version lives in gradle.properties; the tag is `v` + it, and
// the version code follows from it so every release outgrows the last.
val appVersion = providers.gradleProperty("couplecards.version").get()
val (major, minor, patch) = appVersion.split(".").map(String::toInt)

// Release signing, from keystore.properties on the dev machine or from
// environment variables in CI. Without either, the release build is unsigned.
val signing = Properties().apply {
  rootProject.file("keystore.properties").takeIf { it.exists() }?.inputStream()?.use(::load)
}
fun signingValue(key: String, env: String): String? = signing.getProperty(key) ?: System.getenv(env)
val storeFilePath = signingValue("storeFile", "COUPLECARDS_KEYSTORE")

android {
  namespace = "com.qiaeru.couplecards"
  compileSdk {
    version = release(37) { minorApiLevel = 2 }
  }
  defaultConfig {
    applicationId = "com.qiaeru.couplecards"
    minSdk = 26
    targetSdk = 37
    versionCode = major * 10000 + minor * 100 + patch
    versionName = appVersion
    // -Pcouplecards.play builds the Google Play version (see docs/releasing.md).
    val play = providers.gradleProperty("couplecards.play").isPresent
    resValue("bool", "support_link", (!play).toString())
  }

  signingConfigs {
    if (storeFilePath != null) {
      create("release") {
        storeFile = file(storeFilePath)
        storePassword = signingValue("storePassword", "COUPLECARDS_STORE_PASSWORD")
        keyAlias = signingValue("keyAlias", "COUPLECARDS_KEY_ALIAS")
        keyPassword = signingValue("keyPassword", "COUPLECARDS_KEY_PASSWORD")
      }
    }
  }

  buildTypes {
    release {
      // scripts/baseline-profile.sh needs the real names of the methods.
      val capture = providers.gradleProperty("couplecards.profileCapture").isPresent
      isMinifyEnabled = !capture
      isShrinkResources = !capture
      proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"))
      signingConfig = signingConfigs.findByName("release")
      // No commit hash in the APK: a rebuild from the same tag must give the
      // same bytes for F-Droid and IzzyOnDroid to verify it.
      vcsInfo.include = false
    }
  }

  // The dependency block is encrypted with a Google key, which F-Droid and
  // IzzyOnDroid refuse.
  dependenciesInfo {
    includeInApk = false
    includeInBundle = false
  }
  compileOptions {
    sourceCompatibility = JavaVersion.VERSION_17
    targetCompatibility = JavaVersion.VERSION_17
  }
  buildFeatures {
    compose = true
    resValues = true
    aidl = false
    buildConfig = false
    shaders = false
  }

  packaging {
    resources {
      excludes += "/META-INF/{AL2.0,LGPL2.1}"
    }
  }

  // Generates locale_config.xml so the system per-app language settings list
  // every locale the app ships.
  androidResources {
    generateLocaleConfig = true
    // Without it, the libraries bring their texts in some 80 languages, and
    // Android takes the app for translated into all of them.
    localeFilters += listOf("en", "fr", "de", "it", "es")
  }

  // Google Play would install the phone's languages only, and the language
  // picker in Settings would find no text for the others.
  bundle {
    language {
      enableSplit = false
    }
  }
}

kotlin {
  jvmToolchain(17)
}

dependencies {
  val composeBom = platform(libs.androidx.compose.bom)
  implementation(composeBom)

  implementation(libs.androidx.appcompat)
  implementation(libs.androidx.core.ktx)
  implementation(libs.androidx.datastore)
  implementation(libs.kotlinx.serialization.json)
  implementation(libs.androidx.activity.compose)

  implementation(libs.androidx.lifecycle.runtime.compose)
  implementation(libs.androidx.lifecycle.viewmodel.compose)

  implementation(libs.androidx.compose.ui)
  implementation(libs.androidx.compose.ui.tooling.preview)
  implementation(libs.androidx.compose.material3)
  debugImplementation(libs.androidx.compose.ui.tooling)

  testImplementation(libs.junit)
  testImplementation(libs.kotlinx.coroutines.test)

  implementation(libs.androidx.graphics.shapes)
  implementation(libs.androidx.navigation3.ui)
  implementation(libs.androidx.navigation3.runtime)
}
