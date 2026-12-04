package com.xx.attocalc

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import com.xx.attocalc.ui.StrongFieldApp
import com.xx.attocalc.ui.theme.StrongFieldTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            StrongFieldTheme {
                StrongFieldApp()
            }
        }
    }
}
