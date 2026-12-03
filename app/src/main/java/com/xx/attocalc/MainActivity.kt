package com.xx.attocalc

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import com.google.android.gms.ads.MobileAds
import com.xx.attocalc.ui.StrongFieldApp
import com.xx.attocalc.ui.theme.StrongFieldTheme
import java.util.concurrent.Executors

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        try {
            Executors.newSingleThreadExecutor().execute {
                try {
                    MobileAds.initialize(applicationContext) {}
                } catch (_: Throwable) {
                }
            }
        } catch (_: Throwable) {
        }
        setContent {
            StrongFieldTheme {
                StrongFieldApp()
            }
        }
    }
}
