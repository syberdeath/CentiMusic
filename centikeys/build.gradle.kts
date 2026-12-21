plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
}

// CentiKeys is its own app (own package and APK). It uses the same permanent signing key as
// CentiMusic when CI provides it; local builds fall back to the machine's debug key.
val ciKeystore: File? = System.getenv("CENTIMUSIC_KEYSTORE_FILE")?.let { File(it) }?.takeIf { it.exists() }
val ciKeyPassword: String? = System.getenv("CENTIMUSIC_KEY_PASSWORD")
val ciRunNumber: Int? = System.getenv("GITHUB_RUN_NUMBER")?.toIntOrNull()
// Optional built-in GIPHY key from CI (secret GIPHY_API_KEY); users can also enter their own in the app.
val giphyKey: String = System.getenv("GIPHY_API_KEY").orEmpty()

android {
    namespace = "com.centikeys"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.centikeys"
        minSdk = 26
        targetSdk = 35
        versionCode = ciRunNumber ?: 1
        versionName = "1.0.${ciRunNumber ?: 0}"
        vectorDrawables { useSupportLibrary = true }
        buildConfigField("String", "GIPHY_API_KEY", "\"" + giphyKey.replace("\"", "") + "\"")
    }

    signingConfigs {
        if (ciKeystore != null && ciKeyPassword != null) {
            create("centimusic") {
                storeFile = ciKeystore
                storePassword = ciKeyPassword
                keyAlias = "centimusic"
                keyPassword = ciKeyPassword
            }
        }
    }

    buildTypes {
        debug {
            signingConfigs.findByName("centimusic")?.let { signingConfig = it }
        }
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
            signingConfig = signingConfigs.findByName("centimusic") ?: signingConfigs.getByName("debug")
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions {
        jvmTarget = "17"
    }
    buildFeatures {
        compose = true
        buildConfig = true
    }
    testOptions {
        // Screenshot tests render the real keyboard (fonts, resources) under Robolectric.
        unitTests.isIncludeAndroidResources = true
    }
    packaging {
        resources.excludes += "/META-INF/{AL2.0,LGPL2.1}"
    }
}

dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.profileinstaller)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)

    implementation(platform(libs.compose.bom))
    implementation(libs.compose.ui)
    implementation(libs.compose.ui.graphics)
    implementation(libs.compose.foundation)
    implementation(libs.compose.animation)
    implementation(libs.compose.material3)

    implementation(libs.datastore.preferences)
    implementation(libs.coroutines.android)

    implementation(libs.coil.compose)
    implementation(libs.coil.gif)
    implementation(libs.coil.network.okhttp)
    implementation(libs.okhttp)
    // The shared Centi look: follows the theme picked in CentiMusic and the other Centi apps.
    implementation(project(":centikit"))

    testImplementation(libs.junit)
    testImplementation(libs.robolectric)
    testImplementation(platform(libs.compose.bom))
    testImplementation(libs.compose.ui.test.junit4)
    debugImplementation(libs.compose.ui.test.manifest)
}

tasks.withType<Test>().configureEach {
    systemProperty("robolectric.dependency.repo.url", "https://maven-central.storage-download.googleapis.com/maven2")
    systemProperty("robolectric.dependency.repo.id", "google-maven-central")
    testLogging {
        events("failed")
        exceptionFormat = org.gradle.api.tasks.testing.logging.TestExceptionFormat.FULL
    }
}
