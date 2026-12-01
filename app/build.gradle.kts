import com.android.build.api.variant.BuildConfigField
import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.hilt)
    alias(libs.plugins.ksp)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.androidx.room3)
}

// Comic Vine API key, read from local.properties (not committed to git)
val comicVineApiKey: String = Properties().apply {
    val file = rootProject.file("local.properties")
    if (file.exists()) file.inputStream().use { load(it) }
}.getProperty("COMIC_VINE_API_KEY", "")

// Release signing key, from environment variables. CI sets them from encrypted GitHub secrets.
// The keystore and its passwords are never committed: whoever holds the key can publish updates as this app
val releaseKeystorePath: String? = System.getenv("RELEASE_KEYSTORE_PATH")

android {
    namespace = "com.app.sampleandroidcompose"
    // Compile against Android 17's minor release 37.2: Compose UI 1.13+ uses APIs added in 37.1.
    // This only changes which APIs the code can see; targetSdk (runtime behavior) stays 37
    compileSdk {
        version = release(37) {
            minorApiLevel = 2
        }
    }

    defaultConfig {
        applicationId = "com.app.sampleandroidcompose"
        minSdk = 26
        targetSdk = 37
        versionCode = 1
        versionName = "1.0"

        // Starts instrumented tests with HiltTestApplication so test modules can replace bindings
        testInstrumentationRunner = "com.app.sampleandroidcompose.HiltTestRunner"
    }

    signingConfigs {
        // Only defined when a keystore is available (CI on main or same-repo PRs).
        // Fork and Dependabot PRs get no secrets, and neither does your machine, so those builds fall back to debug
        if (releaseKeystorePath != null) {
            create("release") {
                storeFile = file(releaseKeystorePath)
                storePassword = System.getenv("RELEASE_KEYSTORE_PASSWORD")
                keyAlias = System.getenv("RELEASE_KEY_ALIAS")
                keyPassword = System.getenv("RELEASE_KEY_PASSWORD")
            }
        }
    }

    buildTypes {
        release {
            // R8: remove unused code, optimize, and obfuscate
            isMinifyEnabled = true
            // Remove resources that no remaining code references (requires minify)
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
            // The real release key when CI provides one; otherwise the debug key, so the release build
            // can still be built and installed for testing (Play would reject a debug-signed app)
            signingConfig = signingConfigs.findByName("release") ?: signingConfigs.getByName("debug")
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    buildFeatures {
        compose = true
        buildConfig = true
    }
    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
        }
    }
    testOptions {
        // Lets Robolectric-based Compose tests use app resources (drawables, theme)
        unitTests.isIncludeAndroidResources = true
    }
}

// Room writes a JSON description of the database schema for each version here.
// Commit these files: they let Room auto-generate migrations and test them when tables change
room3 {
    schemaDirectory("$projectDir/schemas")
}

androidComponents {
    onVariants { variant ->
        // String values must include their own quotes, since they're written into BuildConfig.java literally
        variant.buildConfigFields?.put(
            "COMIC_VINE_API_KEY",
            BuildConfigField("String", "\"$comicVineApiKey\"", "Comic Vine API key")
        )
    }
}

dependencies {

    // The domain layer: models, AppRepository and use cases. :app provides the implementations (data layer)
    implementation(project(":domain"))

    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.activity.compose)
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.ui)
    implementation(libs.androidx.ui.graphics)
    implementation(libs.androidx.ui.tooling.preview)
    implementation(libs.androidx.material3)
    testImplementation(libs.junit)
    testImplementation(libs.kotlinx.coroutines.test)
    testImplementation(libs.robolectric)
    testImplementation(platform(libs.androidx.compose.bom))
    testImplementation(libs.androidx.ui.test.junit4)
    androidTestImplementation(libs.androidx.junit)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.ui.test.junit4)
    debugImplementation(libs.androidx.ui.tooling)
    debugImplementation(libs.androidx.ui.test.manifest)

    implementation(libs.coil.compose)
    implementation(libs.coil.network.okhttp)

    implementation(libs.hilt.android)
    ksp(libs.hilt.compiler)
    androidTestImplementation(libs.hilt.android.testing)
    kspAndroidTest(libs.hilt.compiler)

    implementation(libs.retrofit)
    implementation(libs.retrofit.converter.kotlinx.serialization)
    implementation(libs.okhttp)
    implementation(libs.okhttp.logging.interceptor)

    // ViewModel for Jetpack Compose
    implementation(libs.lifecycle.viewmodel)
    implementation(libs.lifecycle.runtime)

    // Navigation
    implementation(libs.androidx.navigation.compose)
    implementation(libs.androidx.hilt.lifecycle.viewmodel.compose)
    implementation(libs.kotlinx.serialization.json)

    // Room: SQLite database with compile-time checked queries. KSP generates the DAO implementations
    implementation(libs.androidx.room3.runtime)
    ksp(libs.androidx.room3.compiler)
    // Android's built-in SQLite, used as Room's driver
    implementation(libs.androidx.sqlite.framework)
}
