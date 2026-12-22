package id.gorengantower

import id.gorengantower.game.GameEngine
import id.gorengantower.game.GameEvent
import id.gorengantower.game.GameTuning as T
import id.gorengantower.game.Side
import kotlin.test.*

class GameEngineTest {
    private fun engine() = GameEngine()

    @Test fun startsWithBasePieceAndSlidingPieceFromLeft() {
        val e = engine()
        assertEquals(1, e.stack.size)
        assertEquals(T.START_WIDTH, e.top.width)
        assertEquals(Side.LEFT, e.fromSide)
        assertEquals(1, e.current!!.level)
        assertEquals(0, e.score)
    }

    @Test fun slidingPieceMovesAndBouncesInsideTravelRange() {
        val e = engine()
        val x0 = e.current!!.x
        e.step(0.016f)
        assertTrue(e.current!!.x > x0)
        repeat(2000) { e.step(0.016f) }
        val c = e.current!!
        assertTrue(c.x >= -T.TRAVEL_OVERSHOOT && c.right <= T.FIELD_WIDTH + T.TRAVEL_OVERSHOOT)
    }

    @Test fun piecesAlternateSides() {
        val e = engine()
        e.debugSetCurrentX(e.top.x); e.tap()
        assertEquals(Side.RIGHT, e.fromSide)
        e.debugSetCurrentX(e.top.x); e.tap()
        assertEquals(Side.LEFT, e.fromSide)
    }

    @Test fun offsetDropKeepsOnlyOverlapAndDropsOverhang() {
        val e = engine()
        val base = e.top
        e.debugSetCurrentX(base.x + 10f)
        e.tap()
        val placed = e.top
        assertEquals(base.x + 10f, placed.x, 0.001f)
        assertEquals(base.width - 10f, placed.width, 0.001f)
        assertEquals(1, e.offcuts.size)
        assertEquals(10f, e.offcuts[0].width, 0.001f)
        assertEquals(1, e.score)
        assertEquals(0, e.combo)
        assertTrue(e.drainEvents().contains(GameEvent.Drop))
        assertEquals(placed.width, e.current!!.width, 0.001f)
    }

    @Test fun overhangOnLeftSideIsCut() {
        val e = engine()
        val base = e.top
        e.debugSetCurrentX(base.x - 7f)
        e.tap()
        assertEquals(base.x, e.top.x, 0.001f)
        assertEquals(base.width - 7f, e.top.width, 0.001f)
    }

    @Test fun nearlyAlignedDropSnapsAsPerfect() {
        val e = engine()
        val base = e.top
        e.debugSetCurrentX(base.x + base.width * T.PERFECT_TOLERANCE * 0.9f)
        e.tap()
        assertEquals(base.x, e.top.x)
        assertEquals(base.width, e.top.width)
        assertEquals(1, e.combo)
        assertEquals(1, e.perfects)
        assertTrue(e.offcuts.isEmpty())
        assertTrue(e.perfectFlash > 0f)
        assertEquals(listOf<GameEvent>(GameEvent.Perfect(1)), e.drainEvents())
    }

    @Test fun justOutsideToleranceIsNotPerfect() {
        val e = engine()
        val base = e.top
        e.debugSetCurrentX(base.x + base.width * T.PERFECT_TOLERANCE * 1.5f)
        e.tap()
        assertEquals(0, e.combo)
        assertTrue(e.top.width < base.width)
    }

    @Test fun missEndsRun() {
        val e = engine()
        e.debugSetCurrentX(e.top.right + 1f)
        e.tap()
        assertTrue(e.isOver)
        assertNull(e.current)
        assertEquals(0, e.score)
        assertTrue(e.drainEvents().contains(GameEvent.GameOver))
        assertFalse(e.tap())
    }

    @Test fun threePerfectsInARowRestoreWidthCappedAtStart() {
        val e = engine()
        e.debugSetCurrentX(e.top.x + 20f); e.tap() // shrink to START-20
        val shrunk = e.top.width
        repeat(3) { e.debugSetCurrentX(e.top.x); e.tap() }
        assertEquals(3, e.combo)
        assertEquals(shrunk + T.GROWTH_AMOUNT, e.top.width, 0.001f)
        assertTrue(e.drainEvents().contains(GameEvent.Grow))

        // at full width, growth does nothing
        val f = engine()
        repeat(6) { f.debugSetCurrentX(f.top.x); f.tap() }
        assertEquals(T.START_WIDTH, f.top.width)
    }

    @Test fun comboResetsOnImperfectDrop() {
        val e = engine()
        repeat(2) { e.debugSetCurrentX(e.top.x); e.tap() }
        assertEquals(2, e.combo)
        e.debugSetCurrentX(e.top.x + 10f); e.tap()
        assertEquals(0, e.combo)
        assertEquals(2, e.perfects)
    }

    @Test fun speedIncreasesWithHeightAndIsCapped() {
        val e = engine()
        val s0 = e.speed
        repeat(5) { e.debugSetCurrentX(e.top.x); e.tap() }
        assertTrue(e.speed > s0)
        repeat(200) { e.debugSetCurrentX(e.top.x); e.tap() }
        assertEquals(T.MAX_SPEED, e.speed)
    }

    @Test fun reviveOncePerRunResumesAtSameLevel() {
        val e = engine()
        e.debugSetCurrentX(e.top.x); e.tap()
        e.debugSetCurrentX(e.top.right + 5f); e.tap()
        assertTrue(e.isOver)
        assertTrue(e.revive())
        assertFalse(e.isOver)
        assertEquals(2, e.current!!.level)
        assertEquals(1, e.score)
        assertTrue(e.offcuts.isEmpty())
        e.debugSetCurrentX(e.top.right + 5f); e.tap()
        assertFalse(e.revive())
    }

    @Test fun cameraScrollsUpAsStackGrows() {
        val e = engine()
        repeat(20) { e.debugSetCurrentX(e.top.x); e.tap() }
        repeat(120) { e.step(1f / 60f) }
        assertTrue(e.cameraY > 0f)
        assertEquals(e.cameraTarget(), e.cameraY, 0.5f)
    }

    @Test fun hugeFrameGapIsClamped() {
        val e = engine()
        val x0 = e.current!!.x
        e.step(5f)
        assertEquals(x0 + e.speed * T.MAX_DT, e.current!!.x, 0.01f)
    }

    @Test fun resetStartsFresh() {
        val e = engine()
        repeat(4) { e.debugSetCurrentX(e.top.x); e.tap() }
        e.reset()
        assertEquals(0, e.score); assertEquals(0, e.combo); assertEquals(1, e.stack.size)
    }
}
