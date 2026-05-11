import korlibs.korge.*
import korlibs.image.color.*
import korlibs.korge.scene.sceneContainer
import korlibs.korge.view.image
import korlibs.math.geom.*
import model.*
import scenes.RoadViewScene
import utils.UI


suspend fun main() = Korge(windowSize = Size(UI.WINDOW_WIDTH * UI.SCALE, UI.WINDOW_HEIGHT * UI.SCALE), backgroundColor = UI.BACKGROUND_COLOR, title="STP") {
    val sceneContainer = sceneContainer()
    sceneContainer.changeTo { RoadViewScene() }
}
