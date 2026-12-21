package com.vextrainer.android

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.vextrainer.android.presentation.navigation.NavGraph
import com.vextrainer.android.presentation.theme.VexTrainerTheme
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Debug builds only: crash on purpose to test Crashlytics.
        // adb shell am start -n com.vextrainer.android/.MainActivity --ez crashlytics_test_crash true
        if (BuildConfig.DEBUG && intent?.getBooleanExtra("crashlytics_test_crash", false) == true) {
            throw RuntimeException("Crashlytics test crash")
        }

        enableEdgeToEdge()
        setContent {
            VexTrainerTheme {
                NavGraph()
            }
        }
    }
}
