package id.gorengantower

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.OnBackPressedCallback
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import id.gorengantower.ui.App

class MainActivity : ComponentActivity() {
    private val app get() = application as GorenganApp

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        app.ads.activity = this
        app.billing.activity = this
        app.ads.gatherConsent(this)

        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                if (!app.controller.onBack()) {
                    isEnabled = false
                    onBackPressedDispatcher.onBackPressed()
                    isEnabled = true
                }
            }
        })

        setContent { App(app.controller) }
    }

    override fun onResume() {
        super.onResume()
        app.ads.activity = this
        app.billing.activity = this
        app.billing.refresh() // picks up purchases completed outside the app (pending, promo codes)
    }

    override fun onDestroy() {
        if (app.ads.activity === this) app.ads.activity = null
        if (app.billing.activity === this) app.billing.activity = null
        super.onDestroy()
    }
}
