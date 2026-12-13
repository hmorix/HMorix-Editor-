package com.hmorix.editor

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.media3.common.util.UnstableApi
import com.hmorix.editor.core.designsystem.HmorixTheme

@UnstableApi
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val app = application as HmorixApplication
        setContent {
            HmorixTheme {
                HmorixNavHost(app = app)
            }
        }
    }
}
