package id.gorengantower.ui

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import id.gorengantower.economy.Plate
import id.gorengantower.economy.Skin
import id.gorengantower.economy.Texture
import id.gorengantower.game.GameEngine
import id.gorengantower.game.GameTuning as T

/** Pure drawing of the engine state. Called from a Canvas every frame. */
object GameRenderer {

    fun DrawScope.drawGame(engine: GameEngine, skin: Skin, plate: Plate, showCurrent: Boolean) {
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

    private fun DrawScope.drawSun(plate: Plate, drift: Float) {
        val r = size.width * 0.16f
        val c = Offset(size.width * 0.78f, size.height * 0.16f + drift)
        if (c.y - r > size.height) return
        drawCircle(Color(0x33FFFFFF), r * 1.5f, c)
        drawCircle(Color(0x55FFFFFF), r, c)
    }

    /** A flat gorengan piece: crusty base, golden body, highlight and a texture pattern. */
    fun DrawScope.drawPiece(x: Float, y: Float, w: Float, h: Float, skin: Skin, seed: Int) {
        if (w <= 0f) return
        val r = CornerRadius(minOf(h * 0.45f, w / 2f))
        drawRoundRect(skin.crust.argb(), Offset(x, y), Size(w, h), r)
        drawRoundRect(skin.body.argb(), Offset(x, y), Size(w, h * 0.82f), r)
        drawRoundRect(Color(0x40FFFFFF), Offset(x + h * 0.3f, y + h * 0.14f), Size((w - h * 0.6f).coerceAtLeast(0f), h * 0.16f), CornerRadius(h * 0.1f))
        val detail = skin.detail.argb()
        val inner = h * 0.25f
        when (skin.texture) {
            Texture.DOTS -> { // soybeans
                var px = x + inner + ((seed * 7) % 5) * h * 0.12f
                var i = seed
                while (px < x + w - inner) {
                    val py = y + h * (0.38f + ((i * 37) % 3) * 0.12f)
                    drawOval(detail, Offset(px, py), Size(h * 0.22f, h * 0.16f))
                    px += h * 0.55f; i++
                }
            }
            Texture.STREAKS -> { // shredded veg
                var px = x + inner + (seed % 3) * h * 0.2f
                var i = seed
                while (px < x + w - inner - h * 0.4f) {
                    val py = y + h * (0.3f + ((i * 13) % 4) * 0.1f)
                    drawLine(detail, Offset(px, py), Offset(px + h * 0.45f, py + h * 0.12f), strokeWidth = h * 0.09f)
                    px += h * 0.7f; i++
                }
            }
            Texture.STRIPES -> {
                var px = x + inner
                while (px < x + w - inner) {
                    drawLine(detail.copy(alpha = 0.6f), Offset(px, y + h * 0.25f), Offset(px + h * 0.25f, y + h * 0.65f), strokeWidth = h * 0.08f)
                    px += h * 0.6f
                }
            }
            Texture.BUBBLES -> {
                var px = x + inner + (seed % 4) * h * 0.1f
                var i = seed
                while (px < x + w - inner) {
                    val rr = h * (0.07f + ((i * 11) % 3) * 0.03f)
                    drawCircle(detail, rr, Offset(px, y + h * (0.35f + ((i * 5) % 3) * 0.1f)))
                    px += h * 0.5f; i++
                }
            }
            Texture.SPECKLES -> { // breadcrumbs
                var px = x + inner
                var i = seed
                while (px < x + w - inner) {
                    drawRect(detail, Offset(px, y + h * (0.28f + ((i * 17) % 5) * 0.08f)), Size(h * 0.08f, h * 0.08f))
                    px += h * 0.28f; i++
                }
            }
            Texture.SMOOTH -> {
                drawRoundRect(detail.copy(alpha = 0.35f), Offset(x + inner, y + h * 0.35f), Size((w - inner * 2).coerceAtLeast(0f), h * 0.25f), CornerRadius(h * 0.12f))
            }
        }
    }
}
