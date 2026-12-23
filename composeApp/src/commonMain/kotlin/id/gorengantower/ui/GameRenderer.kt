package id.gorengantower.ui

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.lerp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import id.gorengantower.economy.Plate
import id.gorengantower.economy.Skin
import id.gorengantower.economy.Texture
import id.gorengantower.game.GameEngine
import id.gorengantower.game.GameTuning as T

/** Pure drawing of the engine state. Called from a Canvas every frame. */
object GameRenderer {

    fun DrawScope.drawGame(engine: GameEngine, skin: Skin, plate: Plate, showCurrent: Boolean, time: Float = 0f) {
        // The field keeps a portrait shape; on wide screens (tablets, landscape) it is centered.
        val fieldW = minOf(size.width, size.height * 0.62f)
        val scale = fieldW / T.FIELD_WIDTH
        val offsetX = (size.width - fieldW) / 2f
        val pieceH = T.PIECE_HEIGHT * scale
        // Screen y of the plate's top surface when the camera is at 0.
        val baseY = size.height * 0.76f
        val cam = engine.cameraY

        fun screenTop(worldY: Float) = baseY - (worldY - cam) * scale - pieceH

        // Sky: scrolls very slowly through the gradient as the tower rises.
        drawRect(Brush.verticalGradient(listOf(plate.skyTop.argb(), plate.skyBottom.argb())))
        drawSun(plate, cam * scale * 0.15f)

        // Table and plate scroll away with the camera.
        val tableTop = baseY + cam * scale + pieceH * 0.9f
        if (tableTop < size.height) {
            drawRect(plate.table.argb(), Offset(0f, tableTop), Size(size.width, size.height - tableTop))
            drawRect(Color(0x22000000), Offset(0f, tableTop), Size(size.width, pieceH * 0.25f))
        }
        val plateW = (T.START_WIDTH + 22f) * scale
        val plateX = offsetX + (fieldW - plateW) / 2f
        val plateY = baseY + cam * scale
        if (plateY < size.height + pieceH) {
            drawRoundRect(plate.plateRim.argb(), Offset(plateX, plateY - pieceH * 0.05f), Size(plateW, pieceH * 0.95f), CornerRadius(pieceH))
            drawRoundRect(plate.plate.argb(), Offset(plateX + plateW * 0.04f, plateY - pieceH * 0.12f), Size(plateW * 0.92f, pieceH * 0.6f), CornerRadius(pieceH))
        }

        // Stack. Only draw what is on screen.
        for (b in engine.stack) {
            val top = screenTop(b.level * T.PIECE_HEIGHT)
            if (top > size.height || top + pieceH < 0f) continue
            drawPiece(offsetX + b.x * scale, top, b.width * scale, pieceH, skin, b.level)
        }

        // Garnish and steam on the top of the tower.
        val topBlock = engine.top
        val topY = screenTop(topBlock.level * T.PIECE_HEIGHT)
        if (topY > -pieceH * 4 && topY < size.height) {
            val tx = offsetX + topBlock.x * scale
            val tw = topBlock.width * scale
            // Garnish size is fixed so it reads well however thin the pieces are.
            val garnish = 14f * scale
            drawSteam(tx, topY, tw, garnish, time)
            drawChili(tx, topY, tw, garnish)
        }

        // Perfect: a glow ring around the top piece.
        if (engine.perfectFlash > 0f) {
            val t = engine.perfectFlash / T.PERFECT_FLASH_SECONDS // 1 -> 0
            val b = engine.top
            val grow = (1f - t) * pieceH * 0.8f
            drawRoundRect(
                Color.White.copy(alpha = t * 0.9f),
                Offset(offsetX + b.x * scale - grow, screenTop(b.level * T.PIECE_HEIGHT) - grow),
                Size(b.width * scale + grow * 2, pieceH + grow * 2),
                CornerRadius(pieceH * 0.45f + grow),
                style = Stroke(width = pieceH * 0.18f),
            )
        }

        if (showCurrent) engine.current?.let { c ->
            val top = screenTop(c.level * T.PIECE_HEIGHT)
            drawPiece(offsetX + c.x * scale, top, c.width * scale, pieceH, skin, c.level)
        }

        for (o in engine.offcuts) {
            val top = screenTop(o.y)
            val w = o.width * scale
            val left = offsetX + o.x * scale
            rotate(o.angle, pivot = Offset(left + w / 2f, top + pieceH / 2f)) {
                drawPiece(left, top, w, pieceH, skin, 7)
            }
        }
    }

    /** Three wisps of steam rising and fading in a loop. */
    private fun DrawScope.drawSteam(x: Float, top: Float, w: Float, h: Float, time: Float) {
        for (k in 0..2) {
            val phase = (time * 0.45f + k / 3f) % 1f
            val alpha = sin(phase * PI.toFloat()) * 0.5f
            val cx = x + w * (0.3f + 0.2f * k)
            val baseY = top - h * 0.15f - phase * h * 2.2f
            val len = h * 1.3f
            val path = Path()
            for (j in 0..8) {
                val t = j / 8f
                val px = cx + sin(t * 2 * PI.toFloat() + time * 2.2f + k) * h * 0.16f
                val py = baseY - t * len
                if (j == 0) path.moveTo(px, py) else path.lineTo(px, py)
            }
            drawPath(path, Color.White.copy(alpha = alpha * 0.25f), style = Stroke(width = h * 0.4f, cap = StrokeCap.Round)) // soft halo
            drawPath(path, Color.White.copy(alpha = alpha), style = Stroke(width = h * 0.2f, cap = StrokeCap.Round))
        }
    }

    /** A cabe rawit lying on the top piece. */
    private fun DrawScope.drawChili(x: Float, top: Float, w: Float, h: Float) {
        val len = minOf(h * 1.2f, w * 0.55f)
        if (len < h * 0.4f) return
        val sx = x + w * 0.62f - len / 2f
        val sy = top - len * 0.02f
        val thick = len * 0.2f
        fun pod(dy: Float) = Path().apply {
            moveTo(sx, sy + dy)
            quadraticTo(sx + len * 0.5f, sy + len * 0.18f + dy, sx + len, sy - len * 0.1f + dy)
        }
        drawPath(pod(thick * 0.25f), Color(0x33000000), style = Stroke(thick, cap = StrokeCap.Round))
        drawPath(pod(0f), Color(0xFF3F9A36), style = Stroke(thick, cap = StrokeCap.Round))
        drawPath(pod(-thick * 0.22f), Color(0x66FFFFFF), style = Stroke(thick * 0.25f, cap = StrokeCap.Round))
        // Stem curling up from the thick end.
        drawLine(Color(0xFF2A6B22), Offset(sx, sy), Offset(sx - thick * 0.6f, sy - thick * 0.9f), thick * 0.35f, cap = StrokeCap.Round)
    }

    private fun DrawScope.drawSun(plate: Plate, drift: Float) {
        val r = size.width * 0.16f
        val c = Offset(size.width * 0.78f, size.height * 0.16f + drift)
        if (c.y - r > size.height) return
        drawCircle(Color(0x33FFFFFF), r * 1.5f, c)
        drawCircle(Color(0x55FFFFFF), r, c)
    }

    /** Stable pseudo-random in [0, 1): the same (a, b) always gives the same value, so pieces don't flicker. */
    private fun hash(a: Int, b: Int): Float {
        var n = a * 374761393 + b * 668265263
        n = (n xor (n ushr 13)) * 1274126177
        return ((n xor (n ushr 16)) and 0xFFFF) / 65536f
    }

    private class Look(val rough: Float, val bump: Float)

    private fun look(t: Texture) = when (t) {
        Texture.DOTS -> Look(0.07f, 0.34f)     // tempe: lumpy batter
        Texture.STREAKS -> Look(0.17f, 0.42f)  // bakwan: ragged, crispy edges
        Texture.STRIPES -> Look(0.05f, 0.5f)   // pisang: smooth-ish
        Texture.BUBBLES -> Look(0.06f, 0.45f)  // cireng: puffy
        Texture.SPECKLES -> Look(0.06f, 0.16f) // risol: fuzzy breadcrumbs
        Texture.SMOOTH -> Look(0.03f, 0.6f)    // tahu: clean skin
    }

    /** A rounded slab with a bumpy, fried-batter outline. */
    private fun batterPath(x: Float, y: Float, w: Float, h: Float, lk: Look, seed: Int): Path {
        // Sample a rounded rectangle's outline (straight edges + quarter-circle corners) with outward normals.
        val r = minOf(h * 0.5f, w / 2f)
        val pts = ArrayList<Offset>()
        val nrm = ArrayList<Offset>()
        val step = h * lk.bump
        fun edge(x0: Float, y0: Float, x1: Float, y1: Float, n: Offset) {
            val len = kotlin.math.hypot(x1 - x0, y1 - y0)
            val k = maxOf(1, (len / step).toInt())
            for (i in 0 until k) { pts += Offset(x0 + (x1 - x0) * i / k, y0 + (y1 - y0) * i / k); nrm += n }
        }
        fun corner(cx: Float, cy: Float, startAngle: Double) {
            for (j in 0 until 3) {
                val a = startAngle + PI / 2 * j / 3
                val c = Offset(cos(a).toFloat(), sin(a).toFloat())
                pts += Offset(cx + r * c.x, cy + r * c.y); nrm += c
            }
        }
        edge(x + r, y, x + w - r, y, Offset(0f, -1f)); corner(x + w - r, y + r, -PI / 2)
        edge(x + w, y + r, x + w, y + h - r, Offset(1f, 0f)); corner(x + w - r, y + h - r, 0.0)
        edge(x + w - r, y + h, x + r, y + h, Offset(0f, 1f)); corner(x + r, y + h - r, PI / 2)
        edge(x, y + h - r, x, y + r, Offset(-1f, 0f)); corner(x + r, y + r, PI)
        val amp = h * lk.rough
        val q = pts.mapIndexed { i, p -> val d = (hash(seed, i) - 0.35f) * amp; p + nrm[i] * d }
        fun mid(a: Offset, b: Offset) = Offset((a.x + b.x) / 2, (a.y + b.y) / 2)
        return Path().apply {
            val m = q.size
            val s0 = mid(q[m - 1], q[0])
            moveTo(s0.x, s0.y)
            for (i in 0 until m) {
                val c = q[i]; val e = mid(q[i], q[(i + 1) % m])
                quadraticTo(c.x, c.y, e.x, e.y)
            }
            close()
        }
    }

    /** A fried gorengan piece: bumpy batter, golden-to-brown shading, browner ends, oil shine, filling details. */
    fun DrawScope.drawPiece(x: Float, y: Float, w: Float, h: Float, skin: Skin, seed: Int) {
        if (w <= 0f) return
        val lk = look(skin.texture)
        // Each piece is fried a little more or less than its neighbours.
        val fry = hash(seed, 999) - 0.5f
        val crust = skin.crust.argb()
        val body = if (fry > 0f) lerp(skin.body.argb(), crust, fry * 0.45f) else lerp(skin.body.argb(), Color.White, -fry * 0.25f)
        val detail = skin.detail.argb()
        val path = batterPath(x, y, w, h, lk, seed)

        translate(0f, h * 0.1f) { drawPath(path, Color(0x30000000)) } // soft shadow on the piece below
        drawPath(path, crust)
        clipPath(path) {
            // Golden top fading to a well-fried bottom.
            drawRect(
                Brush.verticalGradient(
                    0f to lerp(body, Color.White, 0.18f), 0.55f to body, 1f to lerp(body, crust, 0.85f),
                    startY = y, endY = y + h,
                ),
                Offset(x - h, y - h), Size(w + 2 * h, h * 3),
            )
            // Ends fry darker than the middle.
            val edge = minOf(h * 0.9f, w * 0.35f)
            drawRect(Brush.horizontalGradient(listOf(crust.copy(alpha = 0.55f), Color.Transparent), startX = x, endX = x + edge), Offset(x - h, y - h), Size(edge + h, h * 3))
            drawRect(Brush.horizontalGradient(listOf(Color.Transparent, crust.copy(alpha = 0.55f)), startX = x + w - edge, endX = x + w), Offset(x + w - edge, y - h), Size(edge + h, h * 3))
            drawDetails(x, y, w, h, skin.texture, body, crust, detail, seed)
        }
        drawPath(path, lerp(crust, Color.Black, 0.25f).copy(alpha = 0.45f), style = Stroke(width = h * 0.05f))
        // Oil shine along the top.
        val shineW = (w - h * 1.1f).coerceAtLeast(0f)
        if (shineW > 0f) drawRoundRect(Color(0x55FFFFFF), Offset(x + h * 0.55f, y + h * 0.16f), Size(shineW * 0.6f, h * 0.11f), CornerRadius(h * 0.06f))
        if (shineW > h) drawCircle(Color(0x66FFFFFF), h * 0.05f, Offset(x + h * 0.55f + shineW * 0.68f, y + h * 0.21f))
    }

    private fun DrawScope.drawDetails(x: Float, y: Float, w: Float, h: Float, t: Texture, body: Color, crust: Color, detail: Color, seed: Int) {
        val inset = h * 0.22f
        val left = x + inset
        val right = x + w - inset
        fun rnd(i: Int, k: Int) = hash(seed * 31 + k, i)
        when (t) {
            Texture.DOTS -> { // tempe: soybeans peeking through the batter, two staggered rows
                val shade = lerp(detail, crust, 0.35f)
                for (row in 0..1) {
                    var px = left + (if (row == 1) h * 0.2f else 0f) + rnd(row, 1) * h * 0.15f
                    var i = row * 100
                    while (px < right - h * 0.2f) {
                        val py = y + h * (if (row == 0) 0.3f else 0.55f) + rnd(i, 2) * h * 0.06f
                        val bw = h * (0.24f + rnd(i, 3) * 0.06f)
                        drawOval(shade, Offset(px, py + h * 0.025f), Size(bw, h * 0.17f))
                        drawOval(detail, Offset(px, py), Size(bw, h * 0.15f))
                        drawLine(shade.copy(alpha = 0.6f), Offset(px + bw * 0.5f, py + h * 0.03f), Offset(px + bw * 0.5f, py + h * 0.12f), h * 0.02f)
                        px += h * (0.36f + rnd(i, 4) * 0.08f); i++
                    }
                }
            }
            Texture.STREAKS -> { // bakwan: cabbage, carrot and scallion strands in crispy batter
                val cabbage = Color(0xFFF1E3A2)
                val carrot = Color(0xFFE36F22)
                var px = left
                var i = 0
                while (px < right) {
                    val c = when (i % 3) { 0 -> cabbage; 1 -> carrot; else -> detail }
                    val py = y + h * (0.25f + rnd(i, 1) * 0.5f)
                    val len = h * (0.25f + rnd(i, 2) * 0.25f)
                    val ang = (rnd(i, 3) - 0.5f) * 1.6f
                    drawLine(c, Offset(px, py), Offset(px + len * cos(ang), py + len * sin(ang)), h * 0.07f, cap = StrokeCap.Round)
                    px += h * (0.18f + rnd(i, 4) * 0.14f); i++
                }
                // Crunchy dark bits.
                for (k in 0 until (w / (h * 0.5f)).toInt()) drawCircle(lerp(crust, Color.Black, 0.2f), h * 0.04f, Offset(left + rnd(k, 5) * (right - left), y + h * (0.2f + rnd(k, 6) * 0.6f)))
            }
            Texture.STRIPES -> { // pisang goreng: banana ridges and caramel spots
                for (k in 0..2) {
                    val py = y + h * (0.33f + k * 0.15f)
                    drawLine(crust.copy(alpha = 0.35f), Offset(left + h * 0.1f, py), Offset(right - h * 0.1f, py + h * 0.03f), h * 0.04f, cap = StrokeCap.Round)
                    drawLine(detail.copy(alpha = 0.5f), Offset(left + h * 0.1f, py - h * 0.05f), Offset(right - h * 0.1f, py - h * 0.02f), h * 0.03f, cap = StrokeCap.Round)
                }
                for (k in 0 until (w / (h * 0.8f)).toInt()) drawOval(lerp(crust, Color.Black, 0.15f).copy(alpha = 0.6f), Offset(left + rnd(k, 1) * (right - left), y + h * (0.3f + rnd(k, 2) * 0.4f)), Size(h * 0.14f, h * 0.08f))
            }
            Texture.BUBBLES -> { // cireng: puffed blisters with a toasted rim
                var px = left
                var i = 0
                while (px < right) {
                    val rr = h * (0.06f + rnd(i, 1) * 0.07f)
                    val c = Offset(px + rr, y + h * (0.3f + rnd(i, 2) * 0.4f))
                    drawCircle(lerp(body, crust, 0.6f), rr * 1.15f, c + Offset(0f, rr * 0.25f))
                    drawCircle(detail, rr, c)
                    drawCircle(Color(0x88FFFFFF), rr * 0.35f, c - Offset(rr * 0.3f, rr * 0.3f))
                    px += h * (0.25f + rnd(i, 3) * 0.25f); i++
                }
            }
            Texture.SPECKLES -> { // risol: dense breadcrumb coating
                val dark = lerp(crust, Color.Black, 0.15f)
                var i = 0
                val count = (w * h / (h * h * 0.035f)).toInt()
                while (i < count) {
                    val c = if (i % 3 == 0) dark else detail
                    val px = x + rnd(i, 1) * w
                    val py = y + h * (0.12f + rnd(i, 2) * 0.76f)
                    val sz = h * (0.04f + rnd(i, 3) * 0.05f)
                    drawRect(c, Offset(px, py), Size(sz, sz * (0.6f + rnd(i, 4))))
                    i++
                }
            }
            Texture.SMOOTH -> { // tahu: puffy skin with a pale middle and a few wrinkles
                drawRoundRect(detail.copy(alpha = 0.45f), Offset(left + h * 0.15f, y + h * 0.32f), Size((right - left - h * 0.3f).coerceAtLeast(0f), h * 0.28f), CornerRadius(h * 0.14f))
                var px = left + h * 0.3f
                var i = 0
                while (px < right - h * 0.4f) {
                    val py = y + h * (0.55f + rnd(i, 1) * 0.15f)
                    drawLine(crust.copy(alpha = 0.4f), Offset(px, py), Offset(px + h * 0.22f, py - h * 0.04f), h * 0.03f, cap = StrokeCap.Round)
                    px += h * (0.5f + rnd(i, 2) * 0.4f); i++
                }
            }
        }
    }
}
