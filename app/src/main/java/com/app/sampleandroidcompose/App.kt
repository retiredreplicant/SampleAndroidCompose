package com.app.sampleandroidcompose

import android.app.Application
import dagger.hilt.android.HiltAndroidApp

/**
 * The Application object: Android creates exactly one instance when the app's process starts,
 * before any Activity. It's registered in AndroidManifest.xml (android:name=".App").
 *
 * `@HiltAndroidApp` makes it the root of Hilt's dependency graph. At build time Hilt generates a
 * base class (Hilt_App) that creates the SingletonComponent: the container holding app-wide
 * objects such as OkHttpClient, Retrofit, the Room database and AppRepository. Shorter-lived
 * containers (one per Activity, one per ViewModel…) are its children, so this one must exist
 * first. Without this annotation, any @AndroidEntryPoint Activity crashes at startup.
 */
@HiltAndroidApp
class App : Application()
