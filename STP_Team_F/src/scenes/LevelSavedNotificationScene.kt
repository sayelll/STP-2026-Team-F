package scenes

import korlibs.image.color.Colors
import korlibs.image.text.TextAlignment
import korlibs.korge.scene.Scene
import korlibs.korge.ui.clicked
import korlibs.korge.ui.uiButton
import korlibs.korge.ui.uiContainer
import korlibs.korge.view.SContainer
import korlibs.korge.view.align.centerXOnStage
import korlibs.korge.view.align.centerYOnStage
import korlibs.korge.view.roundRect
import korlibs.korge.view.text
import korlibs.math.geom.RectCorners
import korlibs.math.geom.Size
import kotlinx.coroutines.launch
import model.Graph
import model.Level
import utils.UI
import utils.renderButton
import model.Sink
import model.Source

// This screen comes up after saving a level successfully
class LevelSavedNotificationScene : Scene() {
    override suspend fun SContainer.sceneInit() {
        uiContainer {
            this.scale = UI.SCALE

            uiContainer {
                val width = 700.0
                val height = 400.0

                roundRect(Size(width, height), RectCorners(20), Colors.BLACK) {
                    centerXOnStage()
                    centerYOnStage()
                }

                roundRect(Size(width - 4, height - 4), RectCorners(18), Colors.WHITE) {
                    centerXOnStage()
                    centerYOnStage()
                }
            }


            text("Der Spielzustand wurde erfolgreich gespeichert. Du kannst jederzeit\n" +
                " unter 'Gespeicherte Level' den Spielstand wiederherstellen und das\n" +
                "                                       Level zu Ende bringen.",
                20, Colors.BLACK, alignment = TextAlignment.MIDDLE_CENTER) {
                centerXOnStage()
                centerYOnStage()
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
                            createTemporaryLevel(4, "Level begonnen am 04.05.2026"),
                            createTemporaryLevel(2, "Level begonnen am 08.12.2021")
                        )     // Temporary implementation
                        sceneContainer.changeTo { LevelOverviewScene(savedLevelList, false) }
                    }
                }

            }


        }
    }

}

// Creates a dummy Source and Sink as well as a Graph object to initialize a temporary Level object.
private fun createTemporaryLevel(id: Int, description: String): Level {
    val graph = Graph()
    val source = Source(80.0, 120.0, 0.0, 1.0, "red", 0, graph)
    val sink = Sink(720.0, 120.0, "red", 0, graph)
    return Level(id, description, sink, source)
}
