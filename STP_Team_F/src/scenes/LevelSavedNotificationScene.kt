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

class LevelSavedNotificationScene () : Scene() {
    override suspend fun SContainer.sceneInit() {
        roundRect(Size(sceneWidth / 2 * scale, sceneHeight / 2), RectCorners(60, 60, 60, 60)) {
            centerXOnStage()
            centerYBetween(0, sceneHeight * 3/4)

        }

        text("Der Spielzustand wurde erfolgreich gespeichert", 20, Colors.BLACK) {
            centerXOnStage()
            centerYBetween(0, sceneHeight * 3/4)
        }

        uiButton("Zurück zur Übersicht") {
            size = Size(UI.BUTTON_WIDTH, UI.BUTTON_HEIGHT)
            centerXOnStage()
            y = UI.Y_POS
        }.clicked {
            launch {
                //TODO("Getter for list of available levels")

                val stageList = listOf(Level(1, "First level"), Level(2, "Second level"), Level(3, "Third level"), Level(4, "Forth level"), Level(5, "Fifth level"))      // Temporary implementation
                sceneContainer.changeTo { LevelOverviewScene(stageList, true) }
            }
        }
    }
}
