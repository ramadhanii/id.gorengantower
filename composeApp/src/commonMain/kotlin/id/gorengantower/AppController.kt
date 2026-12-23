package id.gorengantower

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import id.gorengantower.data.GameStore
import id.gorengantower.economy.Catalog
import id.gorengantower.economy.Economy
import id.gorengantower.economy.InterstitialPolicy
import id.gorengantower.economy.Plate
import id.gorengantower.economy.Skin
import id.gorengantower.game.GameEngine
import id.gorengantower.game.GameEvent
import id.gorengantower.game.GameTuning
import id.gorengantower.platform.Services
import id.gorengantower.platform.Sfx

enum class Screen { HOME, GAME, GAME_OVER, SHOP, SETTINGS }

/** App-level state and rules: navigation, run lifecycle, coins, ads pacing. UI calls in, reads state. */
class AppController(val services: Services) {
    val store = GameStore(services.settings)
    val engine = GameEngine()
    private val policy = InterstitialPolicy()

    var screen by mutableStateOf(Screen.HOME); private set
    var paused by mutableStateOf(false); private set
    /** Bumped every frame so the canvas redraws; the engine itself is plain Kotlin. */
    var frame by mutableLongStateOf(0L); private set

    // Results of the current/last run, for the game-over screen.
    var runScore by mutableIntStateOf(0); private set
    var runCoins by mutableIntStateOf(0); private set
    var newBest by mutableStateOf(false); private set
    var coinsDoubled by mutableStateOf(false); private set
    var dailyJustClaimed by mutableIntStateOf(0); private set
    private var adShowing = false

    val adsRemoved: Boolean get() = store.adsRemovedCache
    val skin: Skin get() = Catalog.skin(store.skinId)
    val plate: Plate get() = Catalog.plate(store.plateId)

    val dailyAvailable: Boolean
        get() = Economy.dailyRewardAvailable(store.lastDailyDay, services.clock.localEpochDay())

    val canContinue: Boolean
        get() = screen == Screen.GAME_OVER && !engine.reviveUsed && services.ads.rewardedReady.value

    val canDoubleCoins: Boolean
        get() = screen == Screen.GAME_OVER && !coinsDoubled && runCoins > 0 && services.ads.rewardedReady.value

    /** Seconds since launch, for idle animations like steam. Read only while drawing a frame. */
    var elapsed = 0f; private set

    fun onFrame(dtSeconds: Float) {
        elapsed = (elapsed + dtSeconds) % 3600f
        when (screen) {
            Screen.HOME, Screen.GAME_OVER -> engine.step(dtSeconds)
            Screen.GAME -> if (!paused) { engine.step(dtSeconds); handleEvents() }
            Screen.SHOP, Screen.SETTINGS -> Unit
        }
        frame++
    }

    /** Tap anywhere on the play area. Acts immediately on finger-down. */
    fun onTap() {
        when (screen) {
            Screen.HOME -> startRun()
            Screen.GAME -> if (!paused && engine.tap()) handleEvents()
            else -> Unit
        }
    }

    fun startRun() {
        engine.reset()
        paused = false
        runScore = 0; runCoins = 0; newBest = false; coinsDoubled = false
        screen = Screen.GAME
    }

    private fun handleEvents() {
        for (e in engine.drainEvents()) when (e) {
            GameEvent.Drop -> sfx(Sfx.DROP)
            is GameEvent.Perfect -> { sfx(Sfx.PERFECT); if (store.vibrationOn) services.haptics.perfect() }
            GameEvent.Grow -> Unit
            GameEvent.GameOver -> {
                sfx(Sfx.GAME_OVER)
                if (store.vibrationOn) services.haptics.gameOver()
                finishRun()
            }
        }
    }

    private fun finishRun() {
        val total = Economy.coinsForRun(engine.score, engine.perfects)
        // After a revive the run continues, so only the coins not yet paid out are added.
        store.addCoins(total - runCoins)
        runCoins = total
        runScore = engine.score
        if (store.submitScore(engine.score)) newBest = true
        policy.onGameOver()
        screen = Screen.GAME_OVER
    }

    fun continueWithAd() {
        if (!canContinue || adShowing) return
        adShowing = true
        services.ads.showRewarded { earned ->
            adShowing = false
            if (earned && engine.revive()) { paused = false; screen = Screen.GAME }
        }
    }

    fun doubleCoinsWithAd() {
        if (!canDoubleCoins || adShowing) return
        adShowing = true
        services.ads.showRewarded { earned ->
            adShowing = false
            if (earned && !coinsDoubled) { store.addCoins(runCoins); coinsDoubled = true }
        }
    }

    fun retry() = leaveGameOver { startRun() }
    fun goHome() = leaveGameOver { screen = Screen.HOME }

    /** The only place an interstitial may appear: on the way out of the game-over screen. */
    private fun leaveGameOver(then: () -> Unit) {
        if (adShowing) return
        val now = services.clock.nowMillis()
        if (policy.shouldShow(now, adsRemoved)) {
            adShowing = true
            val shown = services.ads.showInterstitial { adShowing = false; then() }
            if (shown) { policy.onShown(now); return }
            adShowing = false
        }
        then()
    }

    /** Leave a paused run for the home screen. The run still pays its coins and counts for best score. */
    fun quitRun() {
        if (screen != Screen.GAME) return
        val total = Economy.coinsForRun(engine.score, engine.perfects)
        store.addCoins(total - runCoins)
        store.submitScore(engine.score)
        engine.reset()
        paused = false
        screen = Screen.HOME
    }

    fun pause() { if (screen == Screen.GAME) paused = true }
    fun resume() { paused = false }

    fun open(target: Screen) {
        if (target == Screen.SHOP || target == Screen.SETTINGS || target == Screen.HOME) screen = target
    }

    /** System back. Returns false when the app should close. */
    fun onBack(): Boolean = when (screen) {
        Screen.HOME -> false
        Screen.GAME -> { if (paused) resume() else pause(); true }
        Screen.GAME_OVER -> { goHome(); true }
        Screen.SHOP, Screen.SETTINGS -> { screen = Screen.HOME; true }
    }

    fun claimDaily() {
        if (!dailyAvailable) return
        store.addCoins(GameTuning.DAILY_REWARD_COINS)
        store.markDailyClaimed(services.clock.localEpochDay())
        dailyJustClaimed = GameTuning.DAILY_REWARD_COINS
    }

    fun setSound(on: Boolean) = store.setSound(on)

    private fun sfx(s: Sfx) { if (store.soundOn) services.sound.play(s) }

    // ---- Shop ----
    fun owns(id: String) = id in store.unlocked

    /** Buys if needed, then equips. Returns false if the player can't afford it. */
    fun selectSkin(s: Skin): Boolean {
        if (!owns(s.id)) { if (!store.spend(s.price)) return false; store.unlock(s.id) }
        store.equipSkin(s.id); return true
    }

    fun selectPlate(p: Plate): Boolean {
        if (!owns(p.id)) { if (!store.spend(p.price)) return false; store.unlock(p.id) }
        store.equipPlate(p.id); return true
    }

    /** Called with every value Play Billing reports. */
    fun onAdsRemovedChanged(removed: Boolean) = store.setAdsRemoved(removed)
}
