package id.gorengantower.ui

import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import id.gorengantower.AppController
import id.gorengantower.Screen
import id.gorengantower.game.GameTuning
import id.gorengantower.resources.*
import org.jetbrains.compose.resources.stringResource

@Composable
fun HomeScreen(c: AppController) {
    Box(Modifier.fillMaxSize().safeDrawingPadding().padding(20.dp)) {
        Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                when {
                    c.dailyAvailable -> ChunkyButton(
                        stringResource(Res.string.daily_reward, GameTuning.DAILY_REWARD_COINS),
                        onClick = c::claimDaily,
                        color = Palette.gold, lip = Palette.goldDark, textColor = Palette.ink, textSize = 15.sp,
                    )
                    c.dailyJustClaimed > 0 -> GText(
                        stringResource(Res.string.daily_reward_claimed, c.dailyJustClaimed),
                        size = 14.sp, color = Palette.inkSoft,
                    )
                }
                Spacer(Modifier.weight(1f))
                CoinBadge(c.store.coins.toString())
            }
            Spacer(Modifier.height(36.dp))
            GText(stringResource(Res.string.app_name), size = 52.sp, weight = FontWeight.Normal, color = Palette.sambal, font = titleFont())
            Spacer(Modifier.height(6.dp))
            GText(stringResource(Res.string.best_score, c.store.bestScore), size = 20.sp, color = Palette.inkSoft)
            Spacer(Modifier.height(28.dp))
            val pulse by rememberInfiniteTransition().animateFloat(
                0.94f, 1.06f, infiniteRepeatable(tween(700), RepeatMode.Reverse),
            )
            GText(stringResource(Res.string.tap_to_start), Modifier.scale(pulse), size = 24.sp, color = Palette.ink)
        }
        // Sits on the table, below the plate.
        Row(Modifier.fillMaxWidth().align(Alignment.BottomCenter), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            ChunkyButton(stringResource(Res.string.shop), { c.open(Screen.SHOP) }, Modifier.weight(1f),
                color = Palette.leaf, lip = Palette.leafDark)
            ChunkyButton(stringResource(Res.string.settings), { c.open(Screen.SETTINGS) }, Modifier.weight(1f),
                color = Palette.gold, lip = Palette.goldDark, textColor = Palette.ink)
        }
    }
}

@Composable
fun GameHud(c: AppController) {
    c.frame // refresh with the game
    val e = c.engine
    Box(Modifier.fillMaxSize().safeDrawingPadding().padding(16.dp)) {
        PauseButton(c::pause, Modifier.align(Alignment.TopStart))
        Column(Modifier.align(Alignment.TopCenter).padding(top = 24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            GText(e.score.toString(), size = 64.sp, weight = FontWeight.Black, color = Palette.ink)
            if (e.combo >= 2) GText(stringResource(Res.string.combo, e.combo), size = 18.sp, color = Palette.chili)
        }
        if (e.perfectFlash > 0f) {
            val t = e.perfectFlash / GameTuning.PERFECT_FLASH_SECONDS
            GText(
                stringResource(Res.string.perfect),
                Modifier.align(Alignment.Center).scale(1f + (1f - t) * 0.4f),
                size = 40.sp, weight = FontWeight.Black,
                color = Palette.chili.copy(alpha = t.coerceIn(0f, 1f)),
            )
        }
    }
    if (c.paused) {
        Box(Modifier.fillMaxSize().background(Palette.dim), contentAlignment = Alignment.Center) {
            Panel(Modifier.padding(32.dp).widthIn(max = 360.dp)) {
                GText(stringResource(Res.string.paused), size = 32.sp, weight = FontWeight.Black)
                Spacer(Modifier.height(20.dp))
                ChunkyButton(stringResource(Res.string.resume), c::resume, Modifier.fillMaxWidth())
                Spacer(Modifier.height(12.dp))
                ChunkyButton(stringResource(Res.string.home), c::quitRun, Modifier.fillMaxWidth(),
                    color = Palette.inkSoft, lip = Palette.ink)
            }
        }
    }
}

@Composable
fun GameOverScreen(c: AppController) {
    c.services.ads.rewardedReady.collectAsState().value // recompose when an ad finishes loading
    Box(Modifier.fillMaxSize().background(Color(0x66000000)).safeDrawingPadding(), contentAlignment = Alignment.Center) {
        Panel(Modifier.padding(24.dp).widthIn(max = 380.dp)) {
            GText(stringResource(Res.string.game_over), size = 30.sp, weight = FontWeight.Black, color = Palette.sambal)
            Spacer(Modifier.height(12.dp))
            GText(stringResource(Res.string.score), size = 16.sp, color = Palette.inkSoft)
            GText(c.runScore.toString(), size = 56.sp, weight = FontWeight.Black)
            if (c.newBest) GText(stringResource(Res.string.new_best), size = 18.sp, color = Palette.chili)
            else GText(stringResource(Res.string.best_score, c.store.bestScore), size = 16.sp, color = Palette.inkSoft)
            Spacer(Modifier.height(8.dp))
            CoinBadge(
                if (c.coinsDoubled) stringResource(Res.string.coins_earned, c.runCoins * 2)
                else stringResource(Res.string.coins_earned, c.runCoins)
            )
            Spacer(Modifier.height(20.dp))
            if (c.canContinue) {
                ChunkyButton(stringResource(Res.string.continue_ad), c::continueWithAd, Modifier.fillMaxWidth(),
                    color = Palette.gold, lip = Palette.goldDark, textColor = Palette.ink)
                Spacer(Modifier.height(10.dp))
            }
            if (c.coinsDoubled) {
                GText(stringResource(Res.string.coins_doubled), color = Palette.leafDark)
                Spacer(Modifier.height(10.dp))
            } else if (c.canDoubleCoins) {
                ChunkyButton(stringResource(Res.string.double_coins_ad), c::doubleCoinsWithAd, Modifier.fillMaxWidth(),
                    color = Palette.leaf, lip = Palette.leafDark, textSize = 16.sp)
                Spacer(Modifier.height(10.dp))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                ChunkyButton(stringResource(Res.string.home), c::goHome, Modifier.weight(1f),
                    color = Palette.inkSoft, lip = Palette.ink)
                ChunkyButton(stringResource(Res.string.retry), c::retry, Modifier.weight(1f))
            }
        }
    }
}
