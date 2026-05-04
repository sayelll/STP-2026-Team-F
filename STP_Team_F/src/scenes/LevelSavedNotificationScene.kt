package scenes

import korlibs.image.color.Colors
import korlibs.korge.scene.Scene
import korlibs.korge.ui.clicked
import korlibs.korge.ui.uiButton
import korlibs.korge.view.SContainer
import korlibs.korge.view.align.centerXOnStage
import korlibs.korge.view.align.centerYBetween
import korlibs.korge.view.roundRect
import korlibs.korge.view.text
import korlibs.math.geom.RectCorners
import korlibs.math.geom.Size
import kotlinx.coroutines.launch

// This screen comes up after saving a level successfully
class LevelSavedNotificationScene : Scene() {
    override suspend fun SContainer.sceneInit() {
        roundRect(Size(sceneWidth / 2 * scale, sceneHeight / 2), RectCorners(60, 60, 60, 60)) {
            centerXOnStage()
            centerYBetween(0, sceneHeight * 3/4)

        }

        text("Der Spielzustand wurde erfolgreich gespeichert", 20, Colors.BLACK) {
            centerXOnStage()
            centerYBetween(0, sceneHeight * 3/4)
        }

        // Button to return to the saved levels view
        uiButton("Zurück zur Übersicht") {
            size = Size(UI.BUTTON_WIDTH, UI.BUTTON_HEIGHT)
            centerXOnStage()
            y = UI.Y_POS
        }.clicked {
            launch {
                //TODO("Getter for saved levels")

                val savedLevelList = listOf(Level(4, "Level begonnen am 04.05.2026"), Level(2, "Level begonnen am 08.12.2021"))     // Temporary implementation
                sceneContainer.changeTo { LevelOverviewScene(savedLevelList, false) }
            }
        }
    }
}
