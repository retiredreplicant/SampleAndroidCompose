import org.jetbrains.kotlin.gradle.dsl.JvmTarget

/*
 * :domain is a plain Kotlin/JVM library, NOT an Android module: there is no android {} block,
 * no Android SDK and no resources. If code here tries to import android.*, Room or Retrofit,
 * the build fails. That's how the module enforces "domain has no framework dependencies".
 */
plugins {
    // No version here: the root build.gradle.kts already puts the Kotlin Gradle plugin on the
    // build classpath, and Gradle rejects a version for a plugin that's already there
    id("org.jetbrains.kotlin.jvm")
}

// Compile to Java 17 bytecode to match :app's compileOptions. A consumer can't use classes
// compiled for a newer JVM than it targets
java {
    sourceCompatibility = JavaVersion.VERSION_17
    targetCompatibility = JavaVersion.VERSION_17
}
kotlin {
    compilerOptions { jvmTarget.set(JvmTarget.JVM_17) }
}

dependencies {
    // api (not implementation): AppRepository and the use cases return Flow in their public
    // functions, so every module that uses :domain needs coroutines too. api passes it along
    api(libs.kotlinx.coroutines.core)
    // Only the @Inject annotation. Hilt itself runs in :app, which generates the factories
    // that create the use cases
    implementation(libs.javax.inject)

    // Test-only dependencies, used by domain/src/test. These are plain JVM tests: no Android
    // SDK, Robolectric or emulator, because nothing in :domain uses Android.
    // JUnit 4 matches :app's tests. coroutines-test provides runTest, for calling suspend
    // functions and collecting Flows inside a test
    testImplementation(libs.junit)
    testImplementation(libs.kotlinx.coroutines.test)
}
