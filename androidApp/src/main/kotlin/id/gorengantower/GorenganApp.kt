package id.gorengantower

import android.app.Application
import com.russhwolf.settings.SharedPreferencesSettings
import id.gorengantower.platform.Services

/** Holds the single game controller and platform services for the whole process. */
class GorenganApp : Application() {
    lateinit var controller: AppController; private set
    lateinit var ads: AndroidAds; private set
    lateinit var billing: AndroidBilling; private set

    override fun onCreate() {
        super.onCreate()
        val settings = SharedPreferencesSettings(getSharedPreferences("gorengan", MODE_PRIVATE))
        billing = AndroidBilling(this)
        ads = AndroidAds(this, BuildConfig.REWARDED_ID, BuildConfig.INTERSTITIAL_ID) { controller.adsRemoved }
        controller = AppController(
            Services(
                sound = AndroidSound(this),
                haptics = AndroidHaptics(this),
                ads = ads,
                billing = billing,
                clock = AndroidClock,
                settings = settings,
                appVersion = BuildConfig.VERSION_NAME,
                privacyPolicyUrl = BuildConfig.PRIVACY_POLICY_URL,
            )
        )
        billing.refresh()
    }
}
