package id.gorengantower

import android.content.Context
import android.media.AudioAttributes
import android.media.SoundPool
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import id.gorengantower.platform.Clock
import id.gorengantower.platform.Haptics
import id.gorengantower.platform.Sfx
import id.gorengantower.platform.SoundPlayer
import java.util.TimeZone

class AndroidSound(context: Context) : SoundPlayer {
    private val pool = SoundPool.Builder()
        .setMaxStreams(4)
        .setAudioAttributes(
            AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_GAME)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build()
        ).build()
    private val ids = mapOf(
        Sfx.DROP to pool.load(context, R.raw.sfx_drop, 1),
        Sfx.PERFECT to pool.load(context, R.raw.sfx_perfect, 1),
        Sfx.GAME_OVER to pool.load(context, R.raw.sfx_game_over, 1),
    )

    override fun play(sfx: Sfx) {
        ids[sfx]?.let { pool.play(it, 1f, 1f, 1, 0, 1f) }
    }
}

class AndroidHaptics(context: Context) : Haptics {
    private val vibrator: Vibrator? =
        if (Build.VERSION.SDK_INT >= 31)
            (context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager)?.defaultVibrator
        else
            @Suppress("DEPRECATION") (context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator)

    override fun perfect() = buzz(25, 120)
    override fun gameOver() = buzz(120, 200)

    private fun buzz(ms: Long, amplitude: Int) {
        val v = vibrator ?: return
        if (!v.hasVibrator()) return
        if (Build.VERSION.SDK_INT >= 26) v.vibrate(VibrationEffect.createOneShot(ms, amplitude))
        else @Suppress("DEPRECATION") v.vibrate(ms)
    }
}

object AndroidClock : Clock {
    override fun nowMillis() = System.currentTimeMillis()
    override fun localEpochDay(): Long {
        val now = System.currentTimeMillis()
        return Math.floorDiv(now + TimeZone.getDefault().getOffset(now), 86_400_000L)
    }
}
