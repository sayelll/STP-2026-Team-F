import korlibs.korge.*
import korlibs.image.color.*
import korlibs.korge.scene.sceneContainer
import korlibs.math.geom.*
import scenes.RoadViewScene


suspend fun main() = Korge(windowSize = Size(UI.WINDOW_WIDTH * UI.SCALE, UI.WINDOW_HEIGHT * UI.SCALE), backgroundColor = Colors["#2b2b2b"], title="STP") {
    val sceneContainer = sceneContainer()
    sceneContainer.changeTo { RoadViewScene() }
}

// A collection of static values, used all around the UI
object UI {
    const val SCALE = 1.0                                                                   // Changes the size of the entire window and fits the UI to it, keeping all of its ratios

    const val WINDOW_WIDTH = 1080                                                           // Size of the entire window on the x-Axis
    const val WINDOW_HEIGHT = 600                                                           // Size of the entire window on the y-Axis

    const val BUTTON_HEIGHT = 40                                                            // Height of all buttons
    const val BUTTON_WIDTH = 240                                                            // Width of the standard buttons
    val BUTTON_SIZE = Size(BUTTON_WIDTH, BUTTON_HEIGHT)                                     // Size of the default buttons used in all scenes

    const val Y_POS = 520.0                                                                 // Position of all buttons on the y-Axis
}
