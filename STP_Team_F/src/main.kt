import korlibs.korge.*
import korlibs.image.color.*
import korlibs.korge.scene.sceneContainer
import korlibs.math.geom.*
import scenes.RoadViewScene


suspend fun main() = Korge(windowSize = Size(1080 * UI.SCALE, 600 * UI.SCALE), backgroundColor = Colors["#2b2b2b"], title="STP") {
    val sceneContainer = sceneContainer()
    sceneContainer.changeTo { RoadViewScene() }
}

// A collection of static values, used all around the UI
object UI {
    const val SCALE = 1.0                    // Changes the size of the entire window and fits the UI to it, keeping all of its ratios

    const val BUTTON_HEIGHT = 35 * SCALE     // Height of all buttons
    const val BUTTON_WIDTH = 240 * SCALE     // Width of the standard buttons
    const val Y_POS = 520 * SCALE            // Position of all buttons on the y-Axis
}
