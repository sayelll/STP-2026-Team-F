package scenes

import korlibs.image.color.Colors
import korlibs.image.text.TextAlignment
import korlibs.korge.scene.Scene
import korlibs.korge.ui.clicked
import korlibs.korge.ui.uiButton
import korlibs.korge.ui.uiContainer
import korlibs.korge.view.SContainer
import korlibs.korge.view.position
import korlibs.korge.view.text
import korlibs.math.geom.*
import kotlinx.coroutines.launch
import model.Graph
import model.Level
import model.Sink
import model.Source
import renderButton

// This is the main screen where the building phase and simulation will take place
class RoadViewScene : Scene() {
    override suspend fun SContainer.sceneMain() {
        val xDist = 30.0  // Distance from the edges of the screen on the x-Axis

        // Extendable buttons via logic below
        val extension = uiContainer {
            this.visible = false
            this.mouseEnabled = false
            this.scale = UI.SCALE
            val buttonDist = 65

            // Button to start the Simulation
            uiContainer {
                size = UI.DEFAULT_BUTTON_SIZE
                position(xDist, UI.Y_POS)

                // Button visuals
                renderButton(text = "Starte Simulation")

                // Button logic
                uiButton {
                    size = parent?.size!!
                    if (UI.HIDE_BUTTONS) { this.alpha = 0.0 }
                }.clicked {
                    //TODO("Implement Simulation Logic")

                    print("Simulation logic not implemented yet")
                }
            }
            // Button to go to the level overview
            uiContainer {
                size = UI.DEFAULT_BUTTON_SIZE
                position(xDist + UI.BUTTON_WIDTH + buttonDist, UI.Y_POS)

                // Button visuals
                renderButton(text = "Zurück zur Übersicht")

                // Button logic
                uiButton {
                    size = parent?.size!!
                    if (UI.HIDE_BUTTONS) { this.alpha = 0.0 }
                }.clicked {
                    launch {
                        //TODO("Getter for available levels")

                        val stageList = listOf(
                            createTemporaryLevel(1, "First level"),
                            createTemporaryLevel(2, "Second level"),
                            createTemporaryLevel(3, "Third level"),
                            createTemporaryLevel(4, "Forth level"),
                            createTemporaryLevel(5, "Fifth level")
                        )      // Temporary implementation
                        sceneContainer.changeTo { LevelOverviewScene(stageList, true) }
                    }
                }
            }

            // Button to save the current gamestate and switch to the save notice
            uiContainer {
                size = UI.DEFAULT_BUTTON_SIZE
                position(xDist + 2 * UI.BUTTON_WIDTH + 2 * buttonDist, UI.Y_POS)

                // Button visuals
                renderButton(text = "Speichern")

                // Button logic
                uiButton {
                    size = parent?.size!!
                    if (UI.HIDE_BUTTONS) { this.alpha = 0.0 }
                }.clicked {
                    launch {
                        //TODO("Implement Save Logic")
                        sceneContainer.changeTo { LevelSavedNotificationScene() }
                    }
                }
            }

        }

        // Button and logic for extending and retracting the additional buttons above
        uiContainer {
            this.scale = UI.SCALE
            this.mouseEnabled = true
            val buttonWidth = 90
            size = Size(buttonWidth, UI.BUTTON_HEIGHT)
            position(UI.WINDOW_WIDTH - (xDist + buttonWidth), UI.Y_POS)

            // Button visuals
            renderButton(buttonWidth)
            val symbol = text("+", 50, Colors.WHITE, alignment = TextAlignment.MIDDLE_CENTER) {
                x = buttonWidth / 2.0
                y = UI.BUTTON_HEIGHT / 2.0 + 5
            }

            // Button logic
            uiButton {
                size = parent?.size!!
                if (UI.HIDE_BUTTONS) { this.alpha = 0.0 }
            }.clicked {
                // Extend
                if (extension.visible) {
                    extension.visible = false
                    extension.mouseEnabled = false
                    symbol.text = "+"
                    symbol.textSize = 50.0

                    // Retract
                } else {
                    extension.visible = true
                    extension.mouseEnabled = true
                    symbol.text = "-"
                    symbol.textSize = 65.0
                }
            }
        }
    }

}

// Creates a dummy Graph, Source and Sink to initialize a temporary Level object.
private fun createTemporaryLevel(id: Int, description: String): Level {
    val graph = Graph()
    val source = Source(80.0, 120.0, 0.0, 1.0, "red", 0, graph)
    val sink = Sink(720.0, 120.0, "red", 0, graph)
    return Level(id, description, sink, source)
}
