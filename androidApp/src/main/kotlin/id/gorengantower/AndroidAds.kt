package id.gorengantower

import android.app.Activity
import android.app.Application
import android.os.Handler
import android.os.Looper
import android.util.Log
import com.google.android.gms.ads.AdError
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.FullScreenContentCallback
import com.google.android.gms.ads.LoadAdError
import com.google.android.gms.ads.MobileAds
import com.google.android.gms.ads.interstitial.InterstitialAd
import com.google.android.gms.ads.interstitial.InterstitialAdLoadCallback
import com.google.android.gms.ads.rewarded.RewardedAd
import com.google.android.gms.ads.rewarded.RewardedAdLoadCallback
import com.google.android.ump.ConsentInformation
import com.google.android.ump.ConsentRequestParameters
import com.google.android.ump.UserMessagingPlatform
import id.gorengantower.platform.AdsService
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import java.util.concurrent.atomic.AtomicBoolean

/**
 * Google Mobile Ads behind [AdsService]. Consent is gathered with UMP first; no ad is
 * requested until UMP says ads may be requested.
 */
class AndroidAds(
    private val app: Application,
    private val rewardedId: String,
    private val interstitialId: String,
    private val adsRemoved: () -> Boolean,
) : AdsService {
    private val main = Handler(Looper.getMainLooper())
    private val _rewardedReady = MutableStateFlow(false)
    private val _privacyRequired = MutableStateFlow(false)
    override val rewardedReady: StateFlow<Boolean> = _rewardedReady
    override val privacyOptionsRequired: StateFlow<Boolean> = _privacyRequired

    var activity: Activity? = null
    private var consent: ConsentInformation? = null
    private val initStarted = AtomicBoolean(false)
    private var sdkReady = false

    private var rewarded: RewardedAd? = null
    private var interstitial: InterstitialAd? = null
    private var loadingRewarded = false
    private var loadingInterstitial = false
    private var rewardedRetryMs = RETRY_START_MS
    private var interstitialRetryMs = RETRY_START_MS

    /** Call from the activity's onCreate. Shows the consent form if needed, then starts ads. */
    fun gatherConsent(activity: Activity) {
        val info = UserMessagingPlatform.getConsentInformation(activity)
        consent = info
        info.requestConsentInfoUpdate(
            activity,
            ConsentRequestParameters.Builder().build(),
            {
                UserMessagingPlatform.loadAndShowConsentFormIfRequired(activity) { error ->
                    if (error != null) Log.w(TAG, "Consent form: ${error.message}")
                    updatePrivacyRequired()
                    if (info.canRequestAds()) startSdk()
                }
            },
            { error ->
                Log.w(TAG, "Consent update failed: ${error.message}")
                if (info.canRequestAds()) startSdk()
            },
        )
        // Consent from an earlier session is enough to start loading right away.
        if (info.canRequestAds()) startSdk()
    }

    private fun updatePrivacyRequired() {
        _privacyRequired.value = consent?.privacyOptionsRequirementStatus ==
            ConsentInformation.PrivacyOptionsRequirementStatus.REQUIRED
    }

    private fun startSdk() {
        if (!initStarted.compareAndSet(false, true)) return
        Thread {
            MobileAds.initialize(app) {
                main.post { sdkReady = true; loadRewarded(); loadInterstitial() }
            }
        }.start()
    }

    private fun loadRewarded() {
        if (!sdkReady || rewarded != null || loadingRewarded) return
        loadingRewarded = true
        RewardedAd.load(app, rewardedId, AdRequest.Builder().build(), object : RewardedAdLoadCallback() {
            override fun onAdLoaded(ad: RewardedAd) {
                loadingRewarded = false; rewarded = ad; _rewardedReady.value = true
                rewardedRetryMs = RETRY_START_MS
            }
            override fun onAdFailedToLoad(error: LoadAdError) {
                loadingRewarded = false; rewarded = null; _rewardedReady.value = false
                main.postDelayed(::loadRewarded, rewardedRetryMs)
                rewardedRetryMs = (rewardedRetryMs * 2).coerceAtMost(RETRY_MAX_MS)
            }
        })
    }

    private fun loadInterstitial() {
        if (!sdkReady || adsRemoved() || interstitial != null || loadingInterstitial) return
        loadingInterstitial = true
        InterstitialAd.load(app, interstitialId, AdRequest.Builder().build(), object : InterstitialAdLoadCallback() {
            override fun onAdLoaded(ad: InterstitialAd) {
                loadingInterstitial = false; interstitial = ad; interstitialRetryMs = RETRY_START_MS
            }
            override fun onAdFailedToLoad(error: LoadAdError) {
                loadingInterstitial = false; interstitial = null
                main.postDelayed(::loadInterstitial, interstitialRetryMs)
                interstitialRetryMs = (interstitialRetryMs * 2).coerceAtMost(RETRY_MAX_MS)
            }
        })
    }

    override fun showRewarded(onFinished: (earned: Boolean) -> Unit) {
        val ad = rewarded
        val act = activity
        if (ad == null || act == null) { onFinished(false); return }
        var earned = false
        rewarded = null
        _rewardedReady.value = false
        ad.fullScreenContentCallback = object : FullScreenContentCallback() {
            override fun onAdDismissedFullScreenContent() { onFinished(earned); loadRewarded() }
            override fun onAdFailedToShowFullScreenContent(error: AdError) { onFinished(false); loadRewarded() }
        }
        ad.show(act) { earned = true }
    }

    override fun showInterstitial(onFinished: () -> Unit): Boolean {
        val ad = interstitial
        val act = activity
        if (ad == null || act == null || adsRemoved()) { loadInterstitial(); return false }
        interstitial = null
        ad.fullScreenContentCallback = object : FullScreenContentCallback() {
            override fun onAdDismissedFullScreenContent() { onFinished(); loadInterstitial() }
            override fun onAdFailedToShowFullScreenContent(error: AdError) { onFinished(); loadInterstitial() }
        }
        ad.show(act)
        return true
    }

    override fun showPrivacyOptions() {
        val act = activity ?: return
        UserMessagingPlatform.showPrivacyOptionsForm(act) { error ->
            if (error != null) Log.w(TAG, "Privacy options: ${error.message}")
            updatePrivacyRequired()
        }
    }

    private companion object {
        const val TAG = "GorenganAds"
        const val RETRY_START_MS = 15_000L
        const val RETRY_MAX_MS = 5 * 60_000L
    }
}
