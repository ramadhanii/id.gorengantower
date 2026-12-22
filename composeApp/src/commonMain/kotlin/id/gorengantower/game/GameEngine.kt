package id.gorengantower.game

import id.gorengantower.game.GameTuning as T
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

/** A stacked piece. [x] is the left edge in world units, [level] 0 is the first piece on the plate. */
data class Block(val x: Float, val width: Float, val level: Int) {
    val right get() = x + width
}

/** A piece (or cut-off part) falling away. Positions in world units, y grows upward. */
data class Offcut(
    var x: Float,
    val width: Float,
    var y: Float,
    var vx: Float,
    var vy: Float,
    var angle: Float,
    val spin: Float,
)

enum class Side { LEFT, RIGHT }

sealed interface GameEvent {
    data object Drop : GameEvent
    data class Perfect(val combo: Int) : GameEvent
    data object Grow : GameEvent
    data object GameOver : GameEvent
}

/**
 * The whole game, as plain state + [step] / [tap]. No drawing, no platform code.
 * The renderer reads the public properties every frame.
 */
class GameEngine {
    val stack = ArrayList<Block>()
    val offcuts = ArrayList<Offcut>()

    /** The sliding piece. Null when the run is over. */
    var current: Block? = null
        private set
    private var direction = 1f
    var fromSide = Side.LEFT
        private set

    var score = 0
        private set
    var combo = 0
        private set
    var perfects = 0
        private set
    var isOver = false
        private set
    var reviveUsed = false
        private set

    /** Smoothed camera position, in world units of height scrolled. */
    var cameraY = 0f
        private set
    /** Seconds left on the "Perfect!" pop; 0 when hidden. */
    var perfectFlash = 0f
        private set
    var lastPerfectCombo = 0
        private set

    private val events = ArrayList<GameEvent>()

    init { reset() }

    fun reset() {
        stack.clear(); offcuts.clear(); events.clear()
        score = 0; combo = 0; perfects = 0
        isOver = false; reviveUsed = false
        cameraY = 0f; perfectFlash = 0f
        val baseX = (T.FIELD_WIDTH - T.START_WIDTH) / 2f
        stack += Block(baseX, T.START_WIDTH, 0)
        fromSide = Side.RIGHT // so the first moving piece comes from the left
        spawnNext()
    }

    val top: Block get() = stack.last()

    val speed: Float get() = min(T.MAX_SPEED, T.BASE_SPEED + T.SPEED_PER_LEVEL * score)

    fun drainEvents(): List<GameEvent> {
        if (events.isEmpty()) return emptyList()
        val out = events.toList(); events.clear(); return out
    }

    fun step(rawDt: Float) {
        val dt = rawDt.coerceIn(0f, T.MAX_DT)
        current?.let { c ->
            val minX = -T.TRAVEL_OVERSHOOT
            val maxX = T.FIELD_WIDTH + T.TRAVEL_OVERSHOOT - c.width
            var nx = c.x + direction * speed * dt
            if (nx > maxX) { nx = maxX - (nx - maxX); direction = -1f }
            if (nx < minX) { nx = minX + (minX - nx); direction = 1f }
            current = c.copy(x = nx.coerceIn(minX, maxX))
        }
        val it = offcuts.iterator()
        while (it.hasNext()) {
            val o = it.next()
            o.vy -= T.GRAVITY * dt
            o.x += o.vx * dt
            o.y += o.vy * dt
            o.angle += o.spin * dt
            if (o.y < cameraY - T.PIECE_HEIGHT * 20) it.remove()
        }
        if (perfectFlash > 0f) perfectFlash = max(0f, perfectFlash - dt)
        val target = cameraTarget()
        cameraY += (target - cameraY) * min(1f, T.CAMERA_LERP_PER_SECOND * dt)
    }

    fun cameraTarget(): Float =
        max(0f, (top.level + 1 - T.CAMERA_LEAD_LEVELS) * T.PIECE_HEIGHT)

    /** Drops the sliding piece. Returns false if nothing happened (run over). */
    fun tap(): Boolean {
        val c = current ?: return false
        val below = top
        val left = max(c.x, below.x)
        val right = min(c.right, below.right)
        val overlap = right - left

        if (overlap <= 0f) {
            offcuts += falling(c.x, c.width, c.level, if (c.x < below.x) -20f else 20f)
            current = null
            isOver = true
            combo = 0
            events += GameEvent.GameOver
            return true
        }

        val placed: Block
        if (abs(c.x - below.x) <= T.PERFECT_TOLERANCE * below.width) {
            combo++
            perfects++
            lastPerfectCombo = combo
            perfectFlash = T.PERFECT_FLASH_SECONDS
            events += GameEvent.Perfect(combo)
            if (combo % T.PERFECTS_FOR_GROWTH == 0 && c.width < T.START_WIDTH) {
                val newWidth = min(T.START_WIDTH, c.width + T.GROWTH_AMOUNT)
                val nx = (below.x - (newWidth - c.width) / 2f)
                    .coerceIn(0f, T.FIELD_WIDTH - newWidth)
                placed = Block(nx, newWidth, c.level)
                events += GameEvent.Grow
            } else {
                placed = Block(below.x, c.width, c.level)
            }
        } else {
            combo = 0
            placed = Block(left, overlap, c.level)
            // the overhang that falls away
            if (c.x < below.x) offcuts += falling(c.x, below.x - c.x, c.level, -25f)
            if (c.right > below.right) offcuts += falling(below.right, c.right - below.right, c.level, 25f)
            events += GameEvent.Drop
        }
        stack += placed
        score++
        spawnNext()
        return true
    }

    /** Continue after a miss: the missed piece is gone and a fresh one slides in. Once per run. */
    fun revive(): Boolean {
        if (!isOver || reviveUsed) return false
        reviveUsed = true
        isOver = false
        offcuts.clear()
        fromSide = if (fromSide == Side.LEFT) Side.RIGHT else Side.LEFT // keep the same side
        spawnNext()
        return true
    }

    private fun spawnNext() {
        val w = top.width
        val level = top.level + 1
        fromSide = if (fromSide == Side.LEFT) Side.RIGHT else Side.LEFT
        if (fromSide == Side.LEFT) {
            current = Block(-T.TRAVEL_OVERSHOOT, w, level); direction = 1f
        } else {
            current = Block(T.FIELD_WIDTH + T.TRAVEL_OVERSHOOT - w, w, level); direction = -1f
        }
    }

    private fun falling(x: Float, width: Float, level: Int, vx: Float) = Offcut(
        x = x, width = width, y = level * T.PIECE_HEIGHT,
        vx = vx, vy = 20f, angle = 0f, spin = if (vx < 0) -90f else 90f,
    )

    /** Test hook: place the sliding piece's left edge directly. */
    internal fun debugSetCurrentX(x: Float) {
        current = current?.copy(x = x)
    }
}
