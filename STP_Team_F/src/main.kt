import korlibs.korge.*
import korlibs.korge.scene.sceneContainer
import korlibs.math.geom.*
import scenes.LevelOverviewScene
import service.server.ServerConnectionClient
import service.server.ServerConnectionService
import utils.Colorization
import utils.Constants
import utils.UI

suspend fun main() {
    val serverConnectionClient = ServerConnectionClient()
    ServerConnectionService.client = serverConnectionClient

    try {
        // Load the server matrix. A field is occupied only after the user selects it in settings.
        serverConnectionClient.prepareWorld()

        // Initialize window
        Korge(
            windowSize = Size(UI.WINDOW_WIDTH * UI.SCALE, UI.WINDOW_HEIGHT * UI.SCALE),
            backgroundColor = Colorization.applicationBackground,
            title = "Verkehrsinfarkt"
        ) {
            // Create themeChangeListener
            Colorization.setThemeChangeListener {
                views.clearColor = Colorization.applicationBackground
            }
            // Load first Scene
            sceneContainer().changeTo { LevelOverviewScene(Constants.playableLevels.loadLevels(), true) }
        }

    } finally {
        // Close server connection
        try {
            serverConnectionClient.close()
        } finally {
            ServerConnectionService.client = null
        }
    }
}
