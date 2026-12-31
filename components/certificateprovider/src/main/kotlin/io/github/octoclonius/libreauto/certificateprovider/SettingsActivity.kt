package io.github.octoclonius.libreauto.certificateprovider

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import io.github.octoclonius.libreauto.phone.designsystem.theme.PhoneTheme

internal class SettingsActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        setContent { PhoneTheme { SettingsScreen() } }
    }
}
