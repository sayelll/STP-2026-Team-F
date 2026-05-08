import korlibs.korge.*
import korlibs.image.color.*
import korlibs.korge.scene.sceneContainer
import korlibs.korge.view.image
import korlibs.math.geom.*
import model.*
import scenes.RoadViewScene




suspend fun main() = Korge(windowSize = Size(UI.WINDOW_WIDTH * UI.SCALE, UI.WINDOW_HEIGHT * UI.SCALE),
    backgroundColor = Colors["#a2a2a2"], title="STP") {
    val sceneContainer = sceneContainer()
    sceneContainer.changeTo { RoadViewScene() }
}
