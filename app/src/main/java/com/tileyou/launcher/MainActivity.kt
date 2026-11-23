package com.tileyou.launcher

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.tileyou.launcher.ui.LauncherApp
import com.tileyou.launcher.ui.theme.TileYouTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            TileYouTheme {
                LauncherApp()
            }
        }
    }
}
