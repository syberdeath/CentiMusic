plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
}

// Permanent signing key, provided by CI from GitHub secrets (see README → "Signing"). Without it
// Gradle falls back to the machine's debug key.
val ciKeystore: File? = System.getenv("CENTIDIAL_KEYSTORE_FILE")?.let { File(it) }?.takeIf { it.exists() }
val ciKeyPassword: String? = System.getenv("CENTIDIAL_KEY_PASSWORD")
// Lets you reuse an existing keystore (e.g. CentiMusic's, alias "centimusic").
val ciKeyAlias: String = System.getenv("CENTIDIAL_KEY_ALIAS")?.takeIf { it.isNotBlank() } ?: "centidial"
val ciRunNumber: Int? = System.getenv("GITHUB_RUN_NUMBER")?.toIntOrNull()

android {
    namespace = "com.centidial"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.centidial"
        minSdk = 26
        targetSdk = 35
        versionCode = ciRunNumber ?: 1
        versionName = "1.0.${ciRunNumber ?: 0}"
        vectorDrawables { useSupportLibrary = true }
    }

    signingConfigs {
        if (ciKeystore != null && ciKeyPassword != null) {
            create("centidial") {
                storeFile = ciKeystore
                storePassword = ciKeyPassword
                keyAlias = ciKeyAlias
                keyPassword = ciKeyPassword
            }
        }
    }

    buildTypes {
        debug {
            signingConfigs.findByName("centidial")?.let { signingConfig = it }
        }
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
            signingConfig = signingConfigs.findByName("centidial") ?: signingConfigs.getByName("debug")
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
    }
    testOptions {
        // Screenshot tests render the real screens (fonts, resources) under Robolectric.
        unitTests.isIncludeAndroidResources = true
    }
    packaging {
        resources.excludes += "/META-INF/{AL2.0,LGPL2.1}"
    }
}

// Robolectric's Android runtime jar, resolved by Gradle (cached, with retries) instead of fetched by
// Robolectric at test time; tests then run offline against it.
val robolectricJars by configurations.creating { isTransitive = false }
val syncRobolectricJars = tasks.register<Sync>("syncRobolectricJars") {
    from(robolectricJars)
    into(layout.buildDirectory.dir("robolectric-jars"))
}

// Print full failures in the CI log.
tasks.withType<Test>().configureEach {
    dependsOn(syncRobolectricJars)
    systemProperty("robolectric.offline", "true")
    systemProperty("robolectric.dependency.dir", layout.buildDirectory.dir("robolectric-jars").get().asFile.absolutePath)
    testLogging {
        events("failed")
        exceptionFormat = org.gradle.api.tasks.testing.logging.TestExceptionFormat.FULL
        showCauses = true
        showStackTraces = true
    }
}

dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.profileinstaller)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.lifecycle.runtime.compose)

    implementation(platform(libs.compose.bom))
    implementation(libs.compose.ui)
    implementation(libs.compose.ui.graphics)
    implementation(libs.compose.foundation)
    implementation(libs.compose.animation)
    implementation(libs.compose.material3)

    implementation(libs.coroutines.android)

    testImplementation(libs.junit)
    testImplementation(libs.robolectric)
    robolectricJars("org.robolectric:android-all-instrumented:14-robolectric-10818077-i7")
    robolectricJars("org.robolectric:android-all-instrumented:15-robolectric-12650502-i7")
    testImplementation(platform(libs.compose.bom))
    testImplementation(libs.compose.ui.test.junit4)
    debugImplementation(libs.compose.ui.test.manifest)
}
