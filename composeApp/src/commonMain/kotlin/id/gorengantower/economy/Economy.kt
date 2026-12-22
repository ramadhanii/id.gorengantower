package id.gorengantower.economy

import id.gorengantower.game.GameTuning as T

object Economy {
    fun coinsForRun(score: Int, perfects: Int): Int =
        score / T.SCORE_PER_COIN + perfects * T.COINS_PER_PERFECT

    /** Daily reward is available once per local calendar day. Days are epoch days in device local time. */
    fun dailyRewardAvailable(lastClaimDay: Long?, today: Long): Boolean =
        lastClaimDay == null || today != lastClaimDay
}

/**
 * When an interstitial may show: only on game-over -> retry/home, at most once every
 * [T.INTERSTITIAL_EVERY_N_GAME_OVERS] game overs, never in the first
 * [T.INTERSTITIAL_GRACE_RUNS] runs of a session, at least [T.INTERSTITIAL_MIN_INTERVAL_MS] apart,
 * and never once ads are removed. One instance lives for one app session.
 */
class InterstitialPolicy(
    private val everyN: Int = T.INTERSTITIAL_EVERY_N_GAME_OVERS,
    private val graceRuns: Int = T.INTERSTITIAL_GRACE_RUNS,
    private val minIntervalMs: Long = T.INTERSTITIAL_MIN_INTERVAL_MS,
) {
    private var gameOvers = 0
    private var sinceLastShown = 0
    private var lastShownAt: Long? = null

    fun onGameOver() { gameOvers++; sinceLastShown++ }

    fun shouldShow(nowMs: Long, adsRemoved: Boolean): Boolean {
        if (adsRemoved) return false
        if (gameOvers <= graceRuns) return false
        if (sinceLastShown < everyN) return false
        val last = lastShownAt
        return last == null || nowMs - last >= minIntervalMs
    }

    fun onShown(nowMs: Long) { lastShownAt = nowMs; sinceLastShown = 0 }
}
