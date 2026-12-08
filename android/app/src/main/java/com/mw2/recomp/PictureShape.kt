package com.mw2.recomp

import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * Settings, Graphics, Advanced, "Picture shape", as a run is given it
 * (docs/gameplay.md#picture-shape).
 *
 * 16:9 is the console's picture and the default. 4:3 is the game's own 4:3
 * mode: the runtime tells the title the TV is not widescreen
 * (MW2_PICTURE_43, runtime/render_size.cpp), so its menus and HUD are laid out
 * for 4:3 and its field of view is the 4:3 one, and shows the picture at 4:3
 * between black bars at the sides.
 *
 * Ultrawide passes the device's native aspect ratio as MW2_RENDER=<w>x<h>
 * (e.g. 1280x576 on 20:9), so the engine renders true Hor+ ultrawide with
 * proportionally scaled HUD and menus and zero stretching.
 */
object PictureShape {
    const val NAME = "MW2_PICTURE_43"
    const val RENDER_NAME = "MW2_RENDER"

    /** The console's 16:9: the default. */
    const val WIDE = 0

    /** The 4:3 mode, pillarboxed. */
    const val FOUR_THREE = 1

    /** True ultrawide matching the device screen aspect ratio without stretching. */
    const val ULTRAWIDE = 2

    /** True when the landscape screen is meaningfully wider than 16:9 (e.g. 20:9, 21:9). */
    fun isUltrawideScreen(screenWidth: Int, screenHeight: Int): Boolean {
        val w = max(screenWidth, screenHeight)
        val h = min(screenWidth, screenHeight)
        if (w <= 0 || h <= 0) return false
        return w.toDouble() / h.toDouble() > (16.0 / 9.0) + 0.05
    }

    /**
     * Computes a valid MW2_RENDER size (640..1280 x 360..800, width % 16 == 0,
     * height % 4 == 0, fitting Xbox 360 EDRAM) matching the landscape screen aspect.
     */
    fun renderSizeForScreen(screenWidth: Int, screenHeight: Int): String {
        val w = max(screenWidth, screenHeight)
        val h = min(screenWidth, screenHeight)
        if (w <= 0 || h <= 0) return "1280x720"
        val frameWidth = 1280
        val rawHeight = frameWidth.toDouble() * h.toDouble() / w.toDouble()
        val frameHeight = ((rawHeight / 4.0).roundToInt() * 4).coerceIn(360, 800)
        return "${frameWidth}x${frameHeight}"
    }

    /**
     * The switch, in the order [GameActivity] sets them: "1" for 4:3 where the
     * title offers it, else empty, which the runtime takes as unset
     * (runtime/env.h). When [ULTRAWIDE] is selected with valid screen bounds,
     * MW2_RENDER is also set to the matching frame size.
     */
    fun forRun(
        choice: Int,
        offered: Boolean,
        screenWidth: Int = 0,
        screenHeight: Int = 0,
    ): List<Pair<String, String>> = when {
        offered && choice == FOUR_THREE -> listOf(NAME to "1")
        choice == ULTRAWIDE && screenWidth > 0 && screenHeight > 0 ->
            listOf(NAME to "", RENDER_NAME to renderSizeForScreen(screenWidth, screenHeight))
        else -> listOf(NAME to "")
    }

    /**
     * The shape of the surface the renderer is given when the picture fills
     * the screen: the picture's own, 16:9 or 4:3, so that Fill screen
     * stretches the picture and not black bars (GameActivity.surfaceSize).
     */
    fun surfaceAspect(choice: Int, offered: Boolean): Float =
        if (offered && choice == FOUR_THREE) 4f / 3f else 16f / 9f
}
