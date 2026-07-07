import korlibs.korge.*
import korlibs.korge.scene.sceneContainer
import korlibs.math.geom.*
import scenes.CalibrationExitTarget
import scenes.CharucoCalibrationScene
import service.SoundEffects
import service.server.ServerConnectionService
import utils.Colorization
import utils.UI

suspend fun main() {
    try {
        // Initialize window
        Korge(
            windowSize = Size(UI.WINDOW_WIDTH * UI.SCALE, UI.WINDOW_HEIGHT * UI.SCALE),
            backgroundColor = Colorization.applicationBackground,
            title = "Verkehrsinfarkt"
        ) {
            SoundEffects.load()
            // Create themeChangeListener
            Colorization.setThemeChangeListener {
                views.clearColor = Colorization.applicationBackground
            }
            // Load first Scene
            sceneContainer().changeTo {
                CharucoCalibrationScene(exitTarget = CalibrationExitTarget.SERVER_CONNECT)
            }
        }
    } finally {
        runCatching { ServerConnectionService.client?.close() }
        ServerConnectionService.client = null
    }
}
