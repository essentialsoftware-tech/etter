package tech.essentialsoftware.etter

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import tech.essentialsoftware.etter.data.SettingsStore
import tech.essentialsoftware.etter.ui.EtterApp
import tech.essentialsoftware.etter.ui.EtterTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val settings = SettingsStore(this)
        setContent {
            EtterTheme {
                EtterApp(settings)
            }
        }
    }
}
