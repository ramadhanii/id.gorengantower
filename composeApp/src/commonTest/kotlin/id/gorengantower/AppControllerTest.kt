package id.gorengantower

import com.russhwolf.settings.MapSettings
import id.gorengantower.economy.Catalog
import id.gorengantower.economy.Economy
import id.gorengantower.game.GameTuning
import id.gorengantower.platform.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlin.test.*

private class FakeClock(var now: Long = 0, var day: Long = 100) : Clock {
    override fun nowMillis() = now
    override fun localEpochDay() = day
}

private class FakeAds : NoAds() {
    override val rewardedReady = MutableStateFlow(true)
    var rewardEarned = true
    var interstitialsShown = 0
    var rewardedShown = 0
    override fun showRewarded(onFinished: (earned: Boolean) -> Unit) { rewardedShown++; onFinished(rewardEarned) }
    override fun showInterstitial(onFinished: () -> Unit): Boolean { interstitialsShown++; onFinished(); return true }
}

class AppControllerTest {
    private val clock = FakeClock()
    private val ads = FakeAds()
    private fun controller() = AppController(
        Services(NoSound, NoHaptics, ads, NoBilling(), clock, MapSettings(), "test", "")
    )

    private fun AppController.perfectDrop() { engine.debugSetCurrentX(engine.top.x); onTap() }
    private fun AppController.miss() { engine.debugSetCurrentX(engine.top.right + 5f); onTap() }

    @Test fun tapOnHomeStartsRun() {
        val c = controller()
        c.onTap()
        assertEquals(Screen.GAME, c.screen)
    }

    @Test fun gameOverAwardsCoinsAndBest() {
        val c = controller()
        c.startRun()
        repeat(4) { c.perfectDrop() }
        c.miss()
        assertEquals(Screen.GAME_OVER, c.screen)
        val expected = Economy.coinsForRun(4, 4)
        assertEquals(expected, c.store.coins)
        assertEquals(4, c.store.bestScore)
        assertTrue(c.newBest)
    }

    @Test fun continueOncePerRunAndCoinsNotPaidTwice() {
        val c = controller()
        c.startRun()
        repeat(4) { c.perfectDrop() }
        c.miss()
        assertTrue(c.canContinue)
        c.continueWithAd()
        assertEquals(Screen.GAME, c.screen)
        repeat(2) { c.perfectDrop() }
        c.miss()
        assertFalse(c.canContinue)
        assertEquals(Economy.coinsForRun(6, 6), c.store.coins)
    }

    @Test fun noContinueWhenRewardNotEarned() {
        val c = controller()
        ads.rewardEarned = false
        c.startRun(); c.miss()
        c.continueWithAd()
        assertEquals(Screen.GAME_OVER, c.screen)
    }

    @Test fun doubleCoinsOnce() {
        val c = controller()
        c.startRun(); repeat(10) { c.perfectDrop() }; c.miss()
        val before = c.store.coins
        c.doubleCoinsWithAd(); c.doubleCoinsWithAd()
        assertEquals(before * 2, c.store.coins)
        assertEquals(1, ads.rewardedShown)
    }

    @Test fun interstitialOnlyAfterGraceAndWhenLeavingGameOver() {
        val c = controller()
        repeat(2) { c.startRun(); c.miss(); assertEquals(0, ads.interstitialsShown); c.retry() }
        assertEquals(0, ads.interstitialsShown)
        c.miss()
        assertEquals(0, ads.interstitialsShown) // not on the game-over itself
        c.retry()
        assertEquals(1, ads.interstitialsShown)
        assertEquals(Screen.GAME, c.screen)
    }

    @Test fun noInterstitialWhenAdsRemoved() {
        val c = controller()
        c.onAdsRemovedChanged(true)
        repeat(6) { c.startRun(); c.miss(); clock.now += 120_000; c.retry() }
        assertEquals(0, ads.interstitialsShown)
    }

    @Test fun dailyRewardOncePerDay() {
        val c = controller()
        assertTrue(c.dailyAvailable)
        c.claimDaily(); c.claimDaily()
        assertEquals(GameTuning.DAILY_REWARD_COINS, c.store.coins)
        assertFalse(c.dailyAvailable)
        clock.day++
        assertTrue(c.dailyAvailable)
    }

    @Test fun shopBuysOnlyWithEnoughCoinsThenEquips() {
        val c = controller()
        val tahu = Catalog.skins[1]
        assertFalse(c.selectSkin(tahu))
        c.store.addCoins(tahu.price)
        assertTrue(c.selectSkin(tahu))
        assertEquals(0, c.store.coins)
        assertEquals("tahu", c.store.skinId)
        assertTrue(c.selectSkin(Catalog.skins[0])) // owned default: free
        assertEquals(0, c.store.coins)
    }

    @Test fun pausedRunIgnoresTaps() {
        val c = controller()
        c.startRun(); c.pause()
        val x = c.engine.current!!.x
        c.onTap(); c.onFrame(0.016f)
        assertEquals(0, c.engine.score)
        assertEquals(x, c.engine.current!!.x)
    }
}
