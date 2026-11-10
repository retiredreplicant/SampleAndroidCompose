package com.app.sampleandroidcompose

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.app.sampleandroidcompose.ui.presentations.main.view.MainScreen
import com.app.sampleandroidcompose.ui.theme.SampleAndroidComposeTheme
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            SampleAndroidComposeTheme {
                MainScreen()
            }
        }
    }
}
