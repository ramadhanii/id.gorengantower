package id.gorengantower.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import id.gorengantower.resources.Res
import id.gorengantower.resources.lilita_one
import org.jetbrains.compose.resources.Font

@Composable
fun GText(
    text: String,
    modifier: Modifier = Modifier,
    size: TextUnit = 16.sp,
    color: Color = Palette.ink,
    weight: FontWeight = FontWeight.Bold,
    align: TextAlign = TextAlign.Center,
    font: FontFamily? = null,
) {
    BasicText(
        text, modifier,
        style = TextStyle(color = color, fontSize = size, fontWeight = weight, textAlign = align, fontFamily = font),
    )
}

/** A chunky button with a darker "lip" that presses down. */
@Composable
fun ChunkyButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    color: Color = Palette.chili,
    lip: Color = Palette.chiliDark,
    textColor: Color = Palette.cream,
    enabled: Boolean = true,
    textSize: TextUnit = 18.sp,
) {
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    val shape = RoundedCornerShape(16.dp)
    val drop = if (pressed && enabled) 4.dp else 0.dp
    Box(
        modifier
            .heightIn(min = 56.dp)
            .clip(shape)
            .background(if (enabled) lip else Color(0xFFB9A58C))
            .clickable(source, indication = null, enabled = enabled, role = Role.Button, onClick = onClick),
        propagateMinConstraints = true,
    ) {
        Box(
            Modifier
                .padding(top = drop, bottom = 6.dp - drop)
                .clip(shape)
                .background(if (enabled) color else Color(0xFFD8C8B0))
                .padding(horizontal = 18.dp, vertical = 12.dp),
            contentAlignment = Alignment.Center,
        ) {
            GText(text, size = textSize, color = if (enabled) textColor else Palette.inkSoft)
        }
    }
}

@Composable
fun Panel(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier
            .clip(RoundedCornerShape(24.dp))
            .background(Palette.panel)
            .padding(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        content = content,
    )
}

/** A small drawn coin followed by an amount. */
@Composable
fun CoinBadge(text: String, modifier: Modifier = Modifier) {
    Row(
        modifier.clip(RoundedCornerShape(50)).background(Color(0x33FFFFFF)).padding(horizontal = 12.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Canvas(Modifier.size(18.dp)) {
            drawCircle(Palette.goldDark)
            drawCircle(Palette.gold, radius = size.minDimension * 0.4f)
            drawCircle(Color(0x66FFFFFF), radius = size.minDimension * 0.12f, center = Offset(size.width * 0.38f, size.height * 0.38f))
        }
        Spacer(Modifier.width(6.dp))
        GText(text, size = 16.sp)
    }
}

/** Round icon-ish button drawn with two bars (pause) — no icon library needed. */
@Composable
fun PauseButton(onClick: () -> Unit, modifier: Modifier = Modifier) {
    Box(
        modifier.size(48.dp).clip(CircleShape).background(Color(0x55FFFFFF))
            .clickable(role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(Modifier.size(18.dp)) {
            val w = size.width * 0.3f
            drawRect(Palette.ink, topLeft = Offset(0f, 0f), size = androidx.compose.ui.geometry.Size(w, size.height))
            drawRect(Palette.ink, topLeft = Offset(size.width - w, 0f), size = androidx.compose.ui.geometry.Size(w, size.height))
        }
    }
}

/** Chunky display font for the game title (Lilita One, SIL OFL 1.1). */
@Composable
fun titleFont(): FontFamily = FontFamily(Font(Res.font.lilita_one))
