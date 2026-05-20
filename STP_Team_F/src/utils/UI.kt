package utils

import korlibs.image.color.Colors
import korlibs.image.color.RGBA
import korlibs.image.text.TextAlignment
import korlibs.math.geom.Size
import korlibs.korge.view.Container
import korlibs.korge.view.roundRect
import korlibs.korge.view.text
import korlibs.math.geom.RectCorners

// A collection of static values, used all around the utils.UI
object UI {
    const val SCALE = 1.0                                                                   // Changes the size of the entire window and fits the utils.UI to it, keeping all of its ratios [default = 1.0]
    const val HIDE_BUTTONS = true                                                           // Hides uiButtons to have fancier buttons [default = true]

    const val WINDOW_WIDTH = 1080                                                           // Size of the entire window on the x-Axis [default = 1080]
    const val WINDOW_HEIGHT = 600                                                           // Size of the entire window on the y-Axis [default = 600]
    val BACKGROUND_COLOR = Colors["#a2a2a2"]

    const val BUTTON_HEIGHT = 30                                                            // Height of all buttons
    const val BUTTON_WIDTH = 240                                                            // Width of the standard buttons
    val DEFAULT_BUTTON_SIZE = Size(BUTTON_WIDTH, BUTTON_HEIGHT)                             // Size of the default buttons used in all scenes
    const val BUTTON_TEXT_SIZE = 18

    const val Y_POS = 560.0                                                                 // Position of all buttons on the y-Axis
}

fun Container.renderButton(
    width : Int = UI.BUTTON_WIDTH,
    height : Int = UI.BUTTON_HEIGHT,
    text : String = "",
    color : RGBA = Colors.BLACK,) {

    roundRect(Size(width, height), RectCorners(15), color) {
        alpha = 0.4
    }

    text(text, UI.BUTTON_TEXT_SIZE, Colors.WHITE, alignment = TextAlignment.MIDDLE_CENTER) {
        x = width / 2.0
        y = height / 2.0 + 2
    }
}
