package utils

import korlibs.image.color.Colors
import korlibs.image.color.RGBA
import korlibs.image.text.TextAlignment
import korlibs.math.geom.Size
import korlibs.korge.view.Container
import korlibs.korge.view.centered
import korlibs.korge.view.graphics
import korlibs.korge.view.roundRect
import korlibs.korge.view.solidRect
import korlibs.korge.view.text
import korlibs.math.geom.Angle
import korlibs.math.geom.RectCorners
import service.ENDPOINT_LENGTH
import service.ROAD_STROKE_WIDTH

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

fun Container.renderSource(
    posX : Double,
    posY : Double,
    directionDeg : Double
) {
    x = posX
    y = posY
    rotation = Angle.fromDegrees(directionDeg)

    // Draw Rectangle
    solidRect(ENDPOINT_LENGTH / 1.5, ROAD_STROKE_WIDTH * 3.5, Colors.BLACK) {
        centered
    }


    // Colored triangle shows which color the sinks requires
    val arrow = graphics {
        fill(Colors.RED) {
            moveTo(4.0, 0.0)
            lineTo(-4.0, -5.0)
            lineTo(-4.0, 5.0)
            close()
        }
    }

    // Letter to replace color as an indicator
    val letter = text("A", 20, alignment = TextAlignment.MIDDLE_CENTER)
    arrow.alpha = 1.0
    letter.alpha = 0.0  // temp

    // TODO: if colorblind mode is active turn on letter and turn off arrow and vice versa
}

fun Container.renderSink(
    posX : Double,
    posY : Double,
    directionDeg : Double
) {
    rotation = Angle.fromDegrees(directionDeg)

    val width = UI.WINDOW_WIDTH.toDouble()
    val height = UI.WINDOW_HEIGHT.toDouble()
    val edgeDist = 10.0

    x = when (posX) {
        0.0 -> edgeDist
        width -> width - edgeDist
        else -> posX.coerceIn(edgeDist, width - edgeDist)
    }

    y = when (posY) {
        0.0 -> edgeDist
        height -> height - edgeDist
        else -> posY.coerceIn(edgeDist, height - edgeDist)
    }

    // Funnel shape to indicate vehicles to drive into it
    graphics {
        fill(Colors.BLACK) {
            val height = 12
            val roadSideWidth = 20
            val screenSideWith = 8

            moveTo(-height, -roadSideWidth)
            lineTo(height, -screenSideWith)
            lineTo(height, screenSideWith)
            lineTo(-height, roadSideWidth)
            close()
        }
    }

    // Colored triangle shows which color the sinks requires
    val arrow = graphics {
        fill(Colors.RED) {
            moveTo(4.0, 0.0)
            lineTo(-4.0, -5.0)
            lineTo(-4.0, 5.0)
            close()
        }
    }

    // Letter to replace color as an indicator
    val letter = text("A", 20, alignment = TextAlignment.MIDDLE_CENTER)
    arrow.alpha = 1.0
    letter.alpha = 0.0  // temp

    // TODO: if colorblind mode is active turn on letter and turn off arrow and vice versa
}
