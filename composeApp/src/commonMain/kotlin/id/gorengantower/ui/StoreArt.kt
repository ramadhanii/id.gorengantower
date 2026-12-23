package id.gorengantower.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import id.gorengantower.economy.Catalog
import id.gorengantower.ui.GameRenderer.drawChili
import id.gorengantower.ui.GameRenderer.drawPiece
import kotlin.math.PI
import kotlin.math.sin

/**
 * Store and launcher artwork, drawn with the game's own renderer so it always matches the game.
 * Rendered to PNG by the debug-only ArtActivity (see androidApp/src/debug and store/README-graphics.md).
 */
object StoreArt {

    /** Renders [content] at exactly [width]×[height] pixels (1 dp = 1 px) and hands back the image. */
    @Composable
    fun Capture(width: Int, height: Int, content: @Composable () -> Unit, onCaptured: (ImageBitmap) -> Unit) {
        val layer = rememberGraphicsLayer()
        CompositionLocalProvider(LocalDensity provides Density(1f, 1f)) {
            Box(
                Modifier
                    .requiredSize(width.dp, height.dp)
                    .drawWithContent {
                        layer.record { this@drawWithContent.drawContent() }
                        drawLayer(layer)
                    }
            ) { content() }
        }
        LaunchedEffect(layer) {
            // Two frames: one to lay out and load the font, one to record.
            kotlinx.coroutines.delay(kotlin.time.Duration.parse("600ms"))
            onCaptured(layer.toImageBitmap())
        }
    }

    private val towerSkins = listOf("tempe", "tahu", "bakwan", "pisang", "cireng", "risol").map { Catalog.skin(it) }

    /** Static steam: three wisps, fully visible. */
    private fun DrawScope.steam(cx: Float, baseY: Float, size: Float, alpha: Float = 0.75f) {
        for (k in 0..2) {
            val x0 = cx + (k - 1) * size * 0.42f
            val y0 = baseY - (if (k == 1) size * 0.25f else 0f)
            val len = size * 1.2f
            val path = Path()
            for (j in 0..12) {
                val t = j / 12f
                val px = x0 + sin(t * 2 * PI.toFloat() + k * 1.7f) * size * 0.14f
                val py = y0 - t * len
                if (j == 0) path.moveTo(px, py) else path.lineTo(px, py)
            }
            val a = alpha * (if (k == 1) 1f else 0.8f)
            drawPath(path, Color.White.copy(alpha = a * 0.3f), style = Stroke(size * 0.34f, cap = StrokeCap.Round))
            drawPath(path, Color.White.copy(alpha = a), style = Stroke(size * 0.16f, cap = StrokeCap.Round))
        }
    }

    /** A plate with a wobbly tower of mixed gorengan; returns the top piece's (x, y, w). */
    private fun DrawScope.tower(cx: Float, plateY: Float, pieceW: Float, pieceH: Float, count: Int, offsets: List<Float>): Triple<Float, Float, Float> {
        val plateW = pieceW * 1.35f
        drawRoundRect(Color(0xFFD9CFC0), Offset(cx - plateW / 2, plateY - pieceH * 0.05f), Size(plateW, pieceH * 0.95f), CornerRadius(pieceH))
        drawRoundRect(Color(0xFFFBF7F0), Offset(cx - plateW * 0.46f, plateY - pieceH * 0.12f), Size(plateW * 0.92f, pieceH * 0.6f), CornerRadius(pieceH))
        var top = Triple(0f, 0f, 0f)
        for (i in 0 until count) {
            val w = pieceW * (1f - i * 0.035f)
            val x = cx - w / 2 + offsets[i % offsets.size] * pieceW
            val y = plateY - (i + 1) * pieceH
            drawPiece(x, y, w, pieceH, towerSkins[i % towerSkins.size], i + 3)
            top = Triple(x, y, w)
        }
        return top
    }

    /** Play Store feature graphic, 1024×500. */
    @Composable
    fun Feature() {
        Box(Modifier.fillMaxSize()) {
            Canvas(Modifier.fillMaxSize()) {
                drawRect(Brush.verticalGradient(listOf(Color(0xFFFFE8C7), Color(0xFFFFC98B))))
                drawCircle(Color(0x33FFFFFF), 190f, Offset(900f, 90f))
                drawCircle(Color(0x55FFFFFF), 125f, Offset(900f, 90f))
                val tableY = 440f
                drawRect(Color(0xFF8B5A3C), Offset(0f, tableY), Size(size.width, size.height - tableY))
                drawRect(Color(0x22000000), Offset(0f, tableY), Size(size.width, 10f))
                val (tx, ty, tw) = tower(
                    cx = 770f, plateY = tableY - 18f, pieceW = 290f, pieceH = 40f, count = 8,
                    offsets = listOf(0f, -0.06f, 0.05f, -0.03f, 0.07f, -0.05f, 0.02f, -0.02f),
                )
                drawChili(tx, ty, tw, 70f)
                steam(tx + tw * 0.45f, ty - 14f, 44f)
            }
            Column(Modifier.offset(56.dp, 92.dp)) {
                val shadow = Shadow(Color(0x40000000), Offset(0f, 5f), 6f)
                BasicText(
                    "Gorengan\nTower",
                    style = TextStyle(color = Palette.sambal, fontSize = 112.sp, lineHeight = 112.sp, fontFamily = titleFont(), shadow = shadow),
                )
                BasicText(
                    "Susun setinggi mungkin!",
                    Modifier.offset(6.dp, 14.dp),
                    style = TextStyle(color = Palette.inkSoft, fontSize = 34.sp, fontWeight = FontWeight.Bold),
                )
            }
        }
    }

    /**
     * The icon artwork on a [canvas]-pixel square. [background] draws the warm gradient (Play icon);
     * without it the art is a transparent adaptive-icon foreground, kept inside the 66/108 safe zone.
     */
    @Composable
    fun Icon(background: Boolean) {
        Canvas(Modifier.fillMaxSize()) {
            val s = size.minDimension
            if (background) drawIconBackground()
            // Fit the art into the adaptive-icon safe zone when it is a foreground layer.
            val k = if (background) 1f else 0.74f
            val cx = s / 2
            val pieceW = s * 0.56f * k
            val pieceH = s * 0.118f * k
            val plateY = s / 2 + s * 0.27f * k
            val (tx, ty, tw) = tower(cx, plateY, pieceW, pieceH, 4, listOf(0f, 0.07f, -0.06f, 0.04f))
            drawChili(tx, ty, tw, pieceH * 1.9f)
            steam(tx + tw * 0.42f, ty - pieceH * 0.35f, pieceH * 0.9f)
        }
    }

    /** Adaptive-icon background layer: the same warm gradient with a soft sun. */
    @Composable
    fun IconBackground() {
        Canvas(Modifier.fillMaxSize()) { drawIconBackground() }
    }

    private fun DrawScope.drawIconBackground() {
        val s = size.minDimension
        drawRect(Brush.verticalGradient(listOf(Color(0xFFFFC56B), Color(0xFFF08A3A))))
        drawCircle(Color(0x33FFFFFF), s * 0.2f, Offset(s * 0.76f, s * 0.24f))
        drawCircle(Color(0x40FFFFFF), s * 0.13f, Offset(s * 0.76f, s * 0.24f))
    }
}
