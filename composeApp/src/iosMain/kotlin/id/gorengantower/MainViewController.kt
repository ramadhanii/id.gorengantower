package id.gorengantower

import androidx.compose.ui.window.ComposeUIViewController
import com.russhwolf.settings.NSUserDefaultsSettings
import id.gorengantower.platform.*
import id.gorengantower.ui.App
import platform.Foundation.NSDate
import platform.Foundation.NSTimeZone
import platform.Foundation.NSUserDefaults
import platform.Foundation.localTimeZone
import platform.Foundation.timeIntervalSince1970

/** iOS entry point. Not shipped in v1: ads, billing, sound and haptics are stubs to replace. */
fun MainViewController() = ComposeUIViewController {
    App(controller)
}

private val controller by lazy {
    AppController(
        Services(
            sound = NoSound,
            haptics = NoHaptics,
            ads = NoAds(),
            billing = NoBilling(),
            clock = object : Clock {
                override fun nowMillis() = (NSDate().timeIntervalSince1970 * 1000).toLong()
                override fun localEpochDay(): Long {
                    val now = NSDate()
                    val offset = NSTimeZone.localTimeZone.secondsFromGMTForDate(now)
                    return (now.timeIntervalSince1970.toLong() + offset).floorDiv(86_400L)
                }
            },
            settings = NSUserDefaultsSettings(NSUserDefaults.standardUserDefaults),
            appVersion = "1.0.0",
            privacyPolicyUrl = "",
        )
    )
}
