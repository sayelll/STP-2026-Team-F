import korlibs.korge.*
import korlibs.korge.scene.sceneContainer
import korlibs.math.geom.*
import scenes.LevelOverviewScene
import utils.Colorization
import utils.Constants
import utils.UI


suspend fun main() = Korge(windowSize = Size(UI.WINDOW_WIDTH * UI.SCALE, UI.WINDOW_HEIGHT * UI.SCALE), backgroundColor = Colorization.applicationBackground, title="STP") {
    Colorization.setThemeChangeListener {
        views.clearColor = Colorization.applicationBackground
    }
    sceneContainer().changeTo { LevelOverviewScene(Constants.playableLevels.loadLevels(), true) }
}
