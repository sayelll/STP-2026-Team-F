package utils

import korlibs.image.color.RGBA
import korlibs.image.color.Colors

enum class ColorMode {
    LIGHT,
    DARK,
}

object Colorization {
    private var themeChangeListener: (() -> Unit)? = null

    var currentColorMode: ColorMode = ColorMode.DARK
        set(value) {
            if (field == value) return
            field = value
            themeChangeListener?.invoke()
        }

    var colorBlind = false
        set(value) {
            if (field == value) return
            field = value
            themeChangeListener?.invoke()
        }

    fun setThemeChangeListener(listener: (() -> Unit)?) {
        themeChangeListener = listener
    }

    private data class Bundle(
        val applicationBackground: RGBA,
        val popUpBackground: RGBA,
        val menuBorder: RGBA,
        val menuButton: RGBA,
        val text: RGBA,
        val buttonBackground: RGBA,
        val buttonText: RGBA,
        val roadLevel0: RGBA,
        val roadLevel1: RGBA,
        val roadLevel2: RGBA,
        val sinkBackground: RGBA,
        val sourceBackground: RGBA,
        val colorBlindObjective: RGBA,
        val warning: RGBA
    )

    private val light = Bundle(
        applicationBackground = Colors["#a2a2a2"],
        popUpBackground = Colors.WHITE,
        menuBorder = Colors.BLACK,
        menuButton = Colors.WHITE,
        text = Colors.BLACK,
        buttonBackground = Colors.BLACK,
        buttonText = Colors.WHITE,
        roadLevel0 = Colors.BLACK,
        roadLevel1 = Colors["#2e6b4f"],
        roadLevel2 = Colors["#2e5f8f"],
        sinkBackground = Colors.BLACK,
        sourceBackground = Colors.BLACK,
        colorBlindObjective = Colors.WHITE,
        warning = Colors.RED
    )

    private val dark = Bundle(
        applicationBackground = Colors.BLACK,
        popUpBackground = Colors.DARKGRAY,
        menuBorder = Colors.WHITE,
        menuButton = Colors.BLACK,
            //Colors["#332e2c"],
        text = Colors.WHITE,
        buttonBackground = Colors.WHITE,
        buttonText = Colors.BLACK,
        roadLevel0 = Colors.WHITE,
        roadLevel1 = Colors["#2e6b4f"],
        roadLevel2 = Colors["#2e5f8f"],
        sinkBackground = Colors.LIGHTGRAY,
        sourceBackground = Colors.LIGHTGRAY,
        colorBlindObjective = Colors.BLACK,
        warning = Colors.RED
    )

    private val current: Bundle
        get() = when (currentColorMode) {
            ColorMode.LIGHT -> light
            ColorMode.DARK -> dark
        }

    val applicationBackground: RGBA get() = current.applicationBackground
    val popUpBackground: RGBA get() = current.popUpBackground
    val menuBorder: RGBA get() = current.menuBorder
    val menuButton: RGBA get() = current.menuButton
    val text: RGBA get() = current.text
    val buttonBackground: RGBA get() = current.buttonBackground
    val buttonText: RGBA get() = current.buttonText
    val roadLevel0: RGBA get() = current.roadLevel0
    val roadLevel1: RGBA get() = current.roadLevel1
    val roadLevel2: RGBA get() = current.roadLevel2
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
