package id.gorengantower

import id.gorengantower.economy.Economy
import id.gorengantower.economy.InterstitialPolicy
import kotlin.test.*

class EconomyTest {
    @Test fun coinsFromScoreAndPerfects() {
        assertEquals(0, Economy.coinsForRun(0, 0))
        assertEquals(15 + 16, Economy.coinsForRun(30, 8))
    }

    @Test fun dailyRewardOncePerDay() {
        assertTrue(Economy.dailyRewardAvailable(null, 100))
        assertFalse(Economy.dailyRewardAvailable(100, 100))
        assertTrue(Economy.dailyRewardAvailable(100, 101))
    }
}

class InterstitialPolicyTest {
    private val min = 60_000L

    @Test fun neverInFirstTwoRuns() {
        val p = InterstitialPolicy()
        p.onGameOver(); assertFalse(p.shouldShow(0, false))
        p.onGameOver(); assertFalse(p.shouldShow(0, false))
        p.onGameOver(); assertTrue(p.shouldShow(0, false))
    }

    @Test fun atMostEveryThirdGameOverAndSixtySecondsApart() {
        val p = InterstitialPolicy()
        repeat(3) { p.onGameOver() }
        assertTrue(p.shouldShow(1_000, false)); p.onShown(1_000)
        p.onGameOver(); assertFalse(p.shouldShow(500_000, false))
        p.onGameOver(); assertFalse(p.shouldShow(500_000, false))
        p.onGameOver(); assertTrue(p.shouldShow(1_000 + min, false))
        assertFalse(p.shouldShow(1_000 + min - 1, false))
    }

    @Test fun sixtySecondRuleHoldsEvenAfterThreeGameOvers() {
        val p = InterstitialPolicy()
        repeat(3) { p.onGameOver() }
        p.onShown(10_000)
        repeat(3) { p.onGameOver() }
        assertFalse(p.shouldShow(30_000, false))
        assertTrue(p.shouldShow(70_000, false))
    }

    @Test fun neverWhenAdsRemoved() {
        val p = InterstitialPolicy()
        repeat(10) { p.onGameOver() }
        assertFalse(p.shouldShow(0, true))
    }
}
