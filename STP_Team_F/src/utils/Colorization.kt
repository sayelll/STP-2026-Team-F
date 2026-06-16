package utils

import korlibs.image.color.RGBA
import korlibs.image.color.Colors

enum class ColorMode {
    LIGHT,
    DARK,
    COLORBLIND_LIGHT,
    COLORBLIND_DARK
}

object Colorization {
    var currentColorMode: ColorMode = ColorMode.LIGHT
    var colorBlind = false

    private data class Bundle(
        val background: RGBA,
        val windowBackground: RGBA,
        val menuBorder: RGBA,
        val text: RGBA,
        val menuButton: RGBA,
        val menuButtonText: RGBA,
        val road: RGBA,
        val sinkBackground: RGBA,
        val sourceBackground: RGBA,
        val colorBlindObjective: RGBA,
        val warning: RGBA
    )

    private val light = Bundle(
        background = Colors["#a2a2a2"],
        windowBackground = Colors.WHITE,
        menuBorder = Colors.BLACK,
        text = Colors.BLACK,
        menuButton = Colors.BLACK,
        menuButtonText = Colors.WHITE,
        road = Colors.BLACK,
        sinkBackground = Colors.BLACK,
        sourceBackground = Colors.BLACK,
        colorBlindObjective = Colors.WHITE,
        warning = Colors.RED
    )

    private val current: Bundle
        get() = when (currentColorMode) {
            ColorMode.LIGHT -> light
            ColorMode.DARK -> light             //TODO
            ColorMode.COLORBLIND_LIGHT -> light //TODO
            ColorMode.COLORBLIND_DARK -> light  //TODO
        }

    val background: RGBA get() = current.background
    val windowBackground: RGBA get() = current.windowBackground
    val menuBorder: RGBA get() = current.menuBorder
    val text: RGBA get() = current.text
    val menuButton: RGBA get() = current.menuButton
    val menuButtonText: RGBA get() = current.menuButtonText
    val road: RGBA get() = current.road
    val sinkBackground: RGBA get() = current.sinkBackground
    val sourceBackground: RGBA get() = current.sourceBackground
    val colorBlindObjective: RGBA get() = current.colorBlindObjective
    val warning: RGBA get() = current.warning

    // The Colors used for sinks and sources
    private object ObjectiveColors {
        val RED = Colors.RED
        val BLUE = Colors.BLUE
        val GREEN = Colors.GREEN
        val YELLOW = Colors.YELLOW
    }

    /**
     * Converts a color name String to the RGBA value
     *
     * Input: called on a String variable
     *
     * Output: RGBA value
     */
    fun String.toRGBA(): RGBA {
        return when (lowercase()) {
            "red" -> ObjectiveColors.RED
            "blue" -> ObjectiveColors.BLUE
            "green" -> ObjectiveColors.GREEN
            "yellow" -> ObjectiveColors.YELLOW
            else -> Colors[this]
        }
    }

    /**
     * Converts an RGBA (like Colors.*) value to the colorblind letter
     *
     * Input: called on an RGBA variable
     *
     * Output: single letter in form of a String
     */
    fun RGBA.toLetter(): String {
        return when (this) {
            ObjectiveColors.RED -> "A"
            ObjectiveColors.BLUE -> "B"
            ObjectiveColors.GREEN -> "C"
            ObjectiveColors.YELLOW -> "D"
            else -> toString()
        }
    }

    /**
     * Converts a color name String to the colorblind letter
     *
     * Input: called on a String variable
     *
     * Output: single letter in form of a String
     *
     */
    fun String.toLetter(): String {
        return when (lowercase()) {
            "red" -> "A"
            "blue" -> "B"
            "green" -> "C"
            "yellow" -> "D"
            else -> toString()
        }
    }

}

