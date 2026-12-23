package id.gorengantower.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import id.gorengantower.AppController
import id.gorengantower.Screen
import id.gorengantower.ui.GameRenderer.drawGame

@Composable
fun App(controller: AppController) {
    // Frame loop: runs while the app is visible; withFrameNanos pauses when it is not.
    LaunchedEffect(controller) {
        var last = 0L
        while (true) {
            withFrameNanos { now ->
                if (last != 0L) controller.onFrame((now - last) / 1_000_000_000f)
                last = now
            }
        }
    }
    LaunchedEffect(controller) {
        controller.services.billing.adsRemoved.collect { removed ->
            if (removed != null) controller.onAdsRemovedChanged(removed)
        }
    }
    LifecycleEventEffect(Lifecycle.Event.ON_PAUSE) { controller.pause() }

    Box(Modifier.fillMaxSize()) {
        Canvas(
            Modifier
                .fillMaxSize()
                .pointerInput(controller) {
                    // React on finger-down, not on release, so the drop feels instant.
                    awaitEachGesture {
                        awaitFirstDown()
                        controller.onTap()
                    }
                }
        ) {
            controller.frame // read so the canvas redraws every frame
            drawGame(
                controller.engine, controller.skin, controller.plate,
                showCurrent = controller.screen == Screen.GAME,
                time = controller.elapsed,
            )
        }
        when (controller.screen) {
            Screen.HOME -> HomeScreen(controller)
            Screen.GAME -> GameHud(controller)
            Screen.GAME_OVER -> GameOverScreen(controller)
            Screen.SHOP -> ShopScreen(controller)
            Screen.SETTINGS -> SettingsScreen(controller)
        }
    }
}
