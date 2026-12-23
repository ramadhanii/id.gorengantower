package id.gorengantower

import android.app.Activity
import android.graphics.Bitmap
import android.os.Bundle
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.asAndroidBitmap
import id.gorengantower.ui.StoreArt
import java.io.File

/**
 * Debug-only: renders the store/launcher artwork to PNGs in the app's external files dir ("art/").
 *   adb shell am start -n id.gorengantower.debug/id.gorengantower.ArtActivity
 *   adb pull /sdcard/Android/data/id.gorengantower.debug/files/art
 */
class ArtActivity : ComponentActivity() {
    private class Job(val name: String, val w: Int, val h: Int, val content: @Composable () -> Unit)

    private val jobs = listOf(
        Job("feature-1024x500", 1024, 500) { StoreArt.Feature() },
        Job("icon-512", 512, 512) { StoreArt.Icon(background = true) },
        Job("ic_launcher_foreground", 432, 432) { StoreArt.Icon(background = false) },
        Job("ic_launcher_background", 432, 432) { StoreArt.IconBackground() },
    )

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val dir = File(getExternalFilesDir(null), "art").apply { mkdirs() }
        setContent {
            var index by remember { mutableIntStateOf(0) }
            if (index < jobs.size) {
                val job = jobs[index]
                key(index) {
                    StoreArt.Capture(job.w, job.h, job.content) { image ->
                        File(dir, "${job.name}.png").outputStream().use {
                            image.asAndroidBitmap().copy(Bitmap.Config.ARGB_8888, false).compress(Bitmap.CompressFormat.PNG, 100, it)
                        }
                        Log.i("ArtActivity", "wrote ${job.name}.png")
                        index++
                    }
                }
            } else {
                Log.i("ArtActivity", "done")
                setResult(Activity.RESULT_OK); finish()
            }
        }
    }
}
