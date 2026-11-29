package com.xinhua.strongfieldconverter

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import com.google.android.gms.ads.MobileAds
import com.xinhua.strongfieldconverter.ui.StrongFieldApp
import com.xinhua.strongfieldconverter.ui.theme.StrongFieldTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        MobileAds.initialize(this) {}
        setContent { StrongFieldTheme { StrongFieldApp() } }
    }
}
