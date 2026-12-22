package id.gorengantower.platform

import kotlinx.coroutines.flow.StateFlow

enum class Sfx { DROP, PERFECT, GAME_OVER }

interface SoundPlayer {
    fun play(sfx: Sfx)
}

interface Haptics {
    fun perfect()
    fun gameOver()
}

interface AdsService {
    /** True when a rewarded ad is loaded and can be shown right now. */
    val rewardedReady: StateFlow<Boolean>
    /** True when the consent framework says an "ad privacy options" entry point must be shown. */
    val privacyOptionsRequired: StateFlow<Boolean>

    /** Shows a rewarded ad. [onFinished] gets true only if the user earned the reward. */
    fun showRewarded(onFinished: (earned: Boolean) -> Unit)

    /**
     * Shows an interstitial if one is loaded and returns true; [onFinished] runs after it closes.
     * Returns false (and never calls [onFinished]) when none is ready.
     */
    fun showInterstitial(onFinished: () -> Unit): Boolean

    fun showPrivacyOptions()
}

interface BillingService {
    /** Null until Play has answered at least once (keeps the cached value meanwhile). */
    val adsRemoved: StateFlow<Boolean?>
    /** Localized price of the remove-ads product, null until Play returns it. */
    val removeAdsPrice: StateFlow<String?>
    fun purchaseRemoveAds()
    fun restorePurchases()
}

interface Clock {
    fun nowMillis(): Long
    /** Days since 1970-01-01 in the device's local time zone. */
    fun localEpochDay(): Long
}

/** Everything the shared app needs from the platform. */
class Services(
    val sound: SoundPlayer,
    val haptics: Haptics,
    val ads: AdsService,
    val billing: BillingService,
    val clock: Clock,
    val settings: com.russhwolf.settings.Settings,
    val appVersion: String,
    val privacyPolicyUrl: String,
)

/** No-op implementations for previews, tests and the iOS stub. */
object NoSound : SoundPlayer { override fun play(sfx: Sfx) {} }
object NoHaptics : Haptics { override fun perfect() {}; override fun gameOver() {} }
