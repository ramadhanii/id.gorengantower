package id.gorengantower.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import id.gorengantower.AppController
import id.gorengantower.Screen
import id.gorengantower.economy.Catalog
import id.gorengantower.economy.Plate
import id.gorengantower.economy.Skin
import id.gorengantower.resources.*
import id.gorengantower.ui.GameRenderer.drawPiece
import org.jetbrains.compose.resources.stringResource

@Composable
private fun ScreenScaffold(c: AppController, title: String, content: @Composable ColumnScope.() -> Unit) {
    Column(Modifier.fillMaxSize().background(Palette.cream).safeDrawingPadding().padding(16.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            ChunkyButton(stringResource(Res.string.back), { c.open(Screen.HOME) },
                color = Palette.inkSoft, lip = Palette.ink, textSize = 16.sp)
            GText(title, Modifier.weight(1f), size = 26.sp, weight = FontWeight.Black)
            CoinBadge(c.store.coins.toString(), Modifier.background(Palette.panel, RoundedCornerShape(50)))
        }
        Spacer(Modifier.height(16.dp))
        content()
    }
}

@Composable
fun ShopScreen(c: AppController) {
    var tab by remember { mutableStateOf(0) }
    val adsRemoved by c.services.billing.adsRemoved.collectAsState()
    val price by c.services.billing.removeAdsPrice.collectAsState()
    ScreenScaffold(c, stringResource(Res.string.shop)) {
        Panel(Modifier.fillMaxWidth()) {
            GText(stringResource(Res.string.remove_ads), size = 20.sp, weight = FontWeight.Black)
            GText(stringResource(Res.string.remove_ads_desc), size = 14.sp, color = Palette.inkSoft, weight = FontWeight.Normal)
            Spacer(Modifier.height(10.dp))
            when {
                adsRemoved == true || c.adsRemoved ->
                    GText(stringResource(Res.string.remove_ads_owned), color = Palette.leafDark)
                price != null ->
                    ChunkyButton(stringResource(Res.string.remove_ads_buy, price!!), c.services.billing::purchaseRemoveAds,
                        Modifier.fillMaxWidth(), color = Palette.gold, lip = Palette.goldDark, textColor = Palette.ink)
                else -> GText(stringResource(Res.string.remove_ads_unavailable), color = Palette.inkSoft)
            }
        }
        Spacer(Modifier.height(16.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            TabChip(stringResource(Res.string.tab_skins), tab == 0, Modifier.weight(1f)) { tab = 0 }
            TabChip(stringResource(Res.string.tab_plates), tab == 1, Modifier.weight(1f)) { tab = 1 }
        }
        Spacer(Modifier.height(12.dp))
        LazyVerticalGrid(GridCells.Adaptive(150.dp), horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxSize()) {
            if (tab == 0) items(Catalog.skins, key = { it.id }) { s -> SkinTile(c, s) }
            else items(Catalog.plates, key = { it.id }) { p -> PlateTile(c, p) }
        }
    }
}

@Composable
private fun TabChip(text: String, selected: Boolean, modifier: Modifier, onClick: () -> Unit) {
    Box(
        modifier.clip(RoundedCornerShape(50))
            .background(if (selected) Palette.chili else Palette.panel)
            .clickable(role = Role.Tab, onClick = onClick).padding(vertical = 12.dp),
        contentAlignment = Alignment.Center,
    ) { GText(text, color = if (selected) Palette.cream else Palette.ink) }
}

@Composable
private fun ShopTile(
    name: String, owned: Boolean, equipped: Boolean, price: Int, affordable: Boolean,
    onClick: () -> Unit, preview: @Composable () -> Unit,
) {
    val shape = RoundedCornerShape(18.dp)
    Column(
        Modifier.clip(shape).background(Palette.panel)
            .border(3.dp, if (equipped) Palette.chili else Color.Transparent, shape)
            .padding(10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(Modifier.fillMaxWidth().height(96.dp).clip(RoundedCornerShape(12.dp))) { preview() }
        Spacer(Modifier.height(6.dp))
        GText(name, size = 15.sp)
        Spacer(Modifier.height(6.dp))
        val label = when {
            equipped -> stringResource(Res.string.equipped)
            owned -> stringResource(Res.string.equip)
            else -> stringResource(Res.string.buy, price)
        }
        ChunkyButton(label, onClick, Modifier.fillMaxWidth(), enabled = !equipped && (owned || affordable),
            color = if (owned) Palette.leaf else Palette.gold, lip = if (owned) Palette.leafDark else Palette.goldDark,
            textColor = if (owned) Palette.cream else Palette.ink, textSize = 14.sp)
    }
}

@Composable
private fun SkinTile(c: AppController, s: Skin) {
    ShopTile(stringResource(s.name), c.owns(s.id), c.store.skinId == s.id, s.price, c.store.coins >= s.price,
        onClick = { c.selectSkin(s) }) {
        val plate = c.plate
        Canvas(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(plate.skyTop.argb(), plate.skyBottom.argb())))) {
            val h = size.height * 0.2f
            val offsets = listOf(0f, 0.06f, -0.04f)
            for (i in 0..2) {
                val w = size.width * 0.62f
                drawPiece(size.width * (0.19f + offsets[i]), size.height * 0.72f - (i + 1) * h, w, h, s, i)
            }
        }
    }
}

@Composable
private fun PlateTile(c: AppController, p: Plate) {
    ShopTile(stringResource(p.name), c.owns(p.id), c.store.plateId == p.id, p.price, c.store.coins >= p.price,
        onClick = { c.selectPlate(p) }) {
        Canvas(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(p.skyTop.argb(), p.skyBottom.argb())))) {
            val tableTop = size.height * 0.72f
            drawRect(p.table.argb(), Offset(0f, tableTop), Size(size.width, size.height - tableTop))
            val pw = size.width * 0.8f
            val ph = size.height * 0.16f
            val px = (size.width - pw) / 2f
            drawRoundRect(p.plateRim.argb(), Offset(px, tableTop - ph * 0.6f), Size(pw, ph), CornerRadius(ph))
            drawRoundRect(p.plate.argb(), Offset(px + pw * 0.05f, tableTop - ph * 0.7f), Size(pw * 0.9f, ph * 0.6f), CornerRadius(ph))
            val h = size.height * 0.16f
            drawPiece(size.width * 0.22f, tableTop - ph * 0.7f - h, size.width * 0.56f, h, c.skin, 1)
        }
    }
}

@Composable
fun SettingsScreen(c: AppController) {
    val uri = LocalUriHandler.current
    val privacyRequired by c.services.ads.privacyOptionsRequired.collectAsState()
    var restored by remember { mutableStateOf(false) }
    ScreenScaffold(c, stringResource(Res.string.settings)) {
        Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            ToggleRow(stringResource(Res.string.sound), c.store.soundOn) { c.store.setSound(it) }
            ToggleRow(stringResource(Res.string.vibration), c.store.vibrationOn) { c.store.setVibration(it) }
            ChunkyButton(
                if (restored) stringResource(Res.string.restore_done) else stringResource(Res.string.restore_purchase),
                { c.services.billing.restorePurchases(); restored = true },
                Modifier.fillMaxWidth(), color = Palette.leaf, lip = Palette.leafDark,
            )
            ChunkyButton(stringResource(Res.string.privacy_policy), { uri.openUri(c.services.privacyPolicyUrl) },
                Modifier.fillMaxWidth(), color = Palette.inkSoft, lip = Palette.ink)
            if (privacyRequired) {
                ChunkyButton(stringResource(Res.string.ad_privacy), c.services.ads::showPrivacyOptions,
                    Modifier.fillMaxWidth(), color = Palette.inkSoft, lip = Palette.ink)
            }
            Spacer(Modifier.height(8.dp))
            GText(stringResource(Res.string.version, c.services.appVersion), size = 13.sp, color = Palette.inkSoft,
                modifier = Modifier.fillMaxWidth())
        }
    }
}

@Composable
private fun ToggleRow(label: String, on: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(Palette.panel)
            .clickable(role = Role.Switch) { onChange(!on) }.padding(horizontal = 18.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        GText(label, Modifier.weight(1f), size = 18.sp, align = androidx.compose.ui.text.style.TextAlign.Start)
        Box(
            Modifier.clip(RoundedCornerShape(50)).background(if (on) Palette.leaf else Color(0xFFC9B79C))
                .padding(horizontal = 14.dp, vertical = 6.dp)
        ) { GText(if (on) stringResource(Res.string.on) else stringResource(Res.string.off), color = Palette.cream, size = 14.sp) }
    }
}
