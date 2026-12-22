package id.gorengantower.platform

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/** Ads that never load. Used until a platform has real ads (iOS stub) and in tests. */
open class NoAds : AdsService {
    override val rewardedReady: StateFlow<Boolean> = MutableStateFlow(false)
    override val privacyOptionsRequired: StateFlow<Boolean> = MutableStateFlow(false)
    override fun showRewarded(onFinished: (earned: Boolean) -> Unit) = onFinished(false)
    override fun showInterstitial(onFinished: () -> Unit): Boolean = false
    override fun showPrivacyOptions() {}
}

/** Billing that has nothing to sell. */
open class NoBilling : BillingService {
    override val adsRemoved: StateFlow<Boolean?> = MutableStateFlow(null)
    override val removeAdsPrice: StateFlow<String?> = MutableStateFlow(null)
    override fun purchaseRemoveAds() {}
    override fun restorePurchases() {}
}
