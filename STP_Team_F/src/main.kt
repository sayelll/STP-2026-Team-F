import korlibs.korge.*
import korlibs.image.color.*
import korlibs.korge.scene.sceneContainer
import korlibs.math.geom.*
import scenes.RoadViewScene


suspend fun main() = Korge(windowSize = Size(1080 * UI.SCALE, 600 * UI.SCALE), backgroundColor = Colors["#2b2b2b"], title="STP") {
    val sceneContainer = sceneContainer()
    sceneContainer.changeTo { RoadViewScene() }
}

object UI {
    const val SCALE = 1.0

    const val BUTTON_HEIGHT = 50 * SCALE   // Height of the buttons
    const val Y_POS = 500 * SCALE       // Position of the buttons on the y-Axis
}
