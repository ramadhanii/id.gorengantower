package id.gorengantower.data

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.russhwolf.settings.Settings

/** Persistent player data, exposed as Compose state. Writes go straight to [settings]. */
class GameStore(private val settings: Settings) {
    var bestScore by mutableIntStateOf(settings.getInt(K_BEST, 0)); private set
    var coins by mutableIntStateOf(settings.getInt(K_COINS, 0)); private set
    var soundOn by mutableStateOf(settings.getBoolean(K_SOUND, true)); private set
    var vibrationOn by mutableStateOf(settings.getBoolean(K_VIBRATION, true)); private set
    var skinId by mutableStateOf(settings.getString(K_SKIN, "tempe")); private set
    var plateId by mutableStateOf(settings.getString(K_PLATE, "piring")); private set
    var unlocked by mutableStateOf(
        settings.getString(K_UNLOCKED, "tempe,piring").split(',').filter { it.isNotBlank() }.toSet()
    ); private set
    var lastDailyDay by mutableStateOf(settings.getLongOrNull(K_DAILY)); private set
    /** Cached copy of the purchase state, so ads stay off offline until Play confirms. */
    var adsRemovedCache by mutableStateOf(settings.getBoolean(K_NO_ADS, false)); private set

    /** Returns true if this is a new best. */
    fun submitScore(score: Int): Boolean {
        if (score <= bestScore) return false
        bestScore = score; settings.putInt(K_BEST, score); return true
    }

    fun addCoins(amount: Int) {
        if (amount <= 0) return
        coins += amount; settings.putInt(K_COINS, coins)
    }

    fun spend(amount: Int): Boolean {
        if (amount > coins) return false
        coins -= amount; settings.putInt(K_COINS, coins); return true
    }

    fun unlock(id: String) {
        unlocked = unlocked + id; settings.putString(K_UNLOCKED, unlocked.joinToString(","))
    }

    fun equipSkin(id: String) { skinId = id; settings.putString(K_SKIN, id) }
    fun equipPlate(id: String) { plateId = id; settings.putString(K_PLATE, id) }
    fun setSound(on: Boolean) { soundOn = on; settings.putBoolean(K_SOUND, on) }
    fun setVibration(on: Boolean) { vibrationOn = on; settings.putBoolean(K_VIBRATION, on) }
    fun markDailyClaimed(day: Long) { lastDailyDay = day; settings.putLong(K_DAILY, day) }
    fun setAdsRemoved(removed: Boolean) { adsRemovedCache = removed; settings.putBoolean(K_NO_ADS, removed) }

    private companion object {
        const val K_BEST = "best"; const val K_COINS = "coins"; const val K_SOUND = "sound"
        const val K_VIBRATION = "vibration"; const val K_SKIN = "skin"; const val K_PLATE = "plate"
        const val K_UNLOCKED = "unlocked"; const val K_DAILY = "daily_day"; const val K_NO_ADS = "ads_removed"
    }
}
