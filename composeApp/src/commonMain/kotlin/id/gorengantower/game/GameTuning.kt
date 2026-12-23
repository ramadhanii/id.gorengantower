package id.gorengantower.game

/**
 * Every gameplay and economy number in one place. World units: the play field is
 * [FIELD_WIDTH] wide; the renderer scales it to the screen width.
 */
object GameTuning {
    const val FIELD_WIDTH = 100f
    const val PIECE_HEIGHT = 7f
    const val START_WIDTH = 62f

    /** Horizontal slide speed in world units per second. */
    const val BASE_SPEED = 55f
    const val SPEED_PER_LEVEL = 2.2f
    const val MAX_SPEED = 135f

    /** The moving piece travels this far past either side of the field before turning back. */
    const val TRAVEL_OVERSHOOT = 18f

    /** Offset within this fraction of the piece width counts as perfect and snaps. */
    const val PERFECT_TOLERANCE = 0.04f

    /** Every N perfects in a row restores width. */
    const val PERFECTS_FOR_GROWTH = 3
    const val GROWTH_AMOUNT = 5f

    /** Falling offcut physics. */
    const val GRAVITY = 260f

    /** Seconds the "Perfect!" pop stays visible. */
    const val PERFECT_FLASH_SECONDS = 0.7f

    /** Largest frame step we simulate; a longer gap (app resumed, hitch) is clamped. */
    const val MAX_DT = 1f / 30f

    /** How many stacked levels stay visible below the moving piece before the camera scrolls. */
    const val CAMERA_LEAD_LEVELS = 12
    const val CAMERA_LERP_PER_SECOND = 6f

    // ---- Economy ----
    /** Coins for a run = score / SCORE_PER_COIN + perfects * COINS_PER_PERFECT. */
    const val SCORE_PER_COIN = 2
    const val COINS_PER_PERFECT = 2
    const val DAILY_REWARD_COINS = 20

    // ---- Interstitial pacing ----
    const val INTERSTITIAL_EVERY_N_GAME_OVERS = 3
    const val INTERSTITIAL_GRACE_RUNS = 2
    const val INTERSTITIAL_MIN_INTERVAL_MS = 60_000L
}
