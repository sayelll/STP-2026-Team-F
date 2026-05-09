package scenes

import korlibs.image.color.Colors
import korlibs.korge.scene.Scene
import korlibs.korge.ui.clicked
import korlibs.korge.ui.uiButton
import korlibs.korge.ui.uiContainer
import korlibs.korge.view.SContainer
import korlibs.korge.view.align.centerXOnStage
import korlibs.korge.view.align.centerYBetween
import korlibs.korge.view.roundRect
import korlibs.korge.view.text
import korlibs.math.geom.RectCorners
import korlibs.math.geom.Size
import kotlinx.coroutines.launch
import model.Graph
import model.Level
import model.Sink
import model.Source
import renderButton

// This screen comes up after saving a level successfully
class LevelSavedNotificationScene : Scene() {
    override suspend fun SContainer.sceneInit() {
        uiContainer {
            this.scale = UI.SCALE

            roundRect(Size(UI.WINDOW_WIDTH / 2, UI.WINDOW_HEIGHT / 2), RectCorners(60, 60, 60, 60)) {
                centerXOnStage()
                centerYBetween(0, UI.WINDOW_HEIGHT * 3/4)

            }

            text("Der Spielzustand wurde erfolgreich gespeichert", 20, Colors.BLACK) {
                centerXOnStage()
                centerYBetween(0, UI.WINDOW_HEIGHT * 3/4)
            }

            // Button to return to the saved levels view
            uiContainer {
                size = UI.DEFAULT_BUTTON_SIZE
                centerXOnStage()
                y = UI.Y_POS

                // Button visual
                renderButton(text = "Zurück zur Übersicht")

                // Button logic
                uiButton {
                    size = parent?.size!!
                    if (UI.HIDE_BUTTONS) { this.alpha = 0.0 }
                }.clicked {
                    launch {
                        //TODO("Getter for saved levels")

                        val savedLevelList = listOf(
                            createExampleLevel(4, "Level begonnen am 04.05.2026", 70.0, 260.0, 730.0, 260.0, "yellow"),
                            createExampleLevel(2, "Level begonnen am 08.12.2021", 90.0, 180.0, 700.0, 300.0, "blue")
                        )     // Temporary implementation
                        sceneContainer.changeTo { LevelOverviewScene(savedLevelList, false) }
                    }
                }

            }


        }
    }

}

private fun createExampleLevel(
    id: Int,
    description: String,
    sourceX: Double,
    sourceY: Double,
    sinkX: Double,
    sinkY: Double,
    color: String
): Level {
    val graph = Graph()
    val source = Source(sourceX, sourceY, 0.0, 1.0, color, 0, graph)
    val sink = Sink(sinkX, sinkY, color, 0, graph)
    return Level(id, description, sink, source)
}
