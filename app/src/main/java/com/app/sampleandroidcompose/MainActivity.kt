package com.app.sampleandroidcompose

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.app.sampleandroidcompose.ui.navigation.AppNavHost
import com.app.sampleandroidcompose.ui.theme.SampleAndroidComposeTheme
import dagger.hilt.android.AndroidEntryPoint

/**
 * The app's only Activity: the entry point the launcher starts (see the MAIN/LAUNCHER intent
 * filter in AndroidManifest.xml). With Compose and Navigation, one Activity hosts every screen;
 * "screens" are composables swapped by the NavHost, not separate Activities.
 *
 * `@AndroidEntryPoint` lets Hilt inject into this Activity and creates its child component, which
 * is what lets hiltViewModel() inside the screens build ViewModels with their dependencies.
 *
 * ComponentActivity (not AppCompatActivity) is the lightweight base class Compose needs. It also
 * provides the lifecycle, ViewModel storage and the back-press dispatcher NavHost uses.
 */
@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Draw behind the status and navigation bars; Scaffold adds padding (insets) so content
        // isn't hidden under them. Required behavior when targeting Android 15+
        enableEdgeToEdge()
        // Replaces the XML layout (setContentView): the UI is a tree of composable functions
        setContent {
            SampleAndroidComposeTheme {
                AppNavHost()
            }
        }
    }
}
