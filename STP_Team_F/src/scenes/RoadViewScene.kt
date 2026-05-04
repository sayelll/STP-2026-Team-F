package scenes

import korlibs.korge.input.onClick
import korlibs.korge.scene.Scene
import korlibs.korge.ui.clicked
import korlibs.korge.ui.uiButton
import korlibs.korge.ui.uiContainer
import korlibs.korge.view.SContainer
import korlibs.korge.view.position
import korlibs.math.geom.*
import kotlinx.coroutines.launch

// This is the main screen where the building phase and simulation will take place
class RoadViewScene : Scene() {
    override suspend fun SContainer.sceneMain() {
        var extended = false
        val xDist = 30  // Distance from the edges of the screen on the x-Axis

        // Extendable buttons via logic below
        val extension = uiContainer {
            this.scale = UI.SCALE
            alpha = 0.0

            val buttonDist = 65

            // Button to start the Simulation
            uiButton("Starte Simulation", UI.BUTTON_SIZE) {
                position(xDist, UI.Y_POS)
            }.clicked {
                TODO("Implement Simulation Logic")
            }

            // Button to go to the level overview
            uiButton("Zurück zur Übersicht", UI.BUTTON_SIZE) {
                position(xDist + UI.BUTTON_WIDTH + buttonDist, UI.Y_POS)
            }.clicked {
                launch {
                    //TODO("Getter for available levels")

                    val stageList = listOf(Level(1, "First level"), Level(2, "Second level"), Level(3, "Third level"), Level(4, "Forth level"), Level(5, "Fifth level"))      // Temporary implementation
                    sceneContainer.changeTo { LevelOverviewScene(stageList, true) }
                }
            }

            // Button to save the current gamestate and switch to the save notice
            uiButton("Speichern", UI.BUTTON_SIZE) {
                position(xDist + 2 * UI.BUTTON_WIDTH + 2 * buttonDist, UI.Y_POS)
            }.clicked {
                launch {
                    //TODO("Implement Save Logic")
                    sceneContainer.changeTo { LevelSavedNotificationScene() }
                }
            }
        }

        // Button and logic for extending and retracting the additional buttons above
        uiContainer {
            this.scale = UI.SCALE
            val buttonWidth = 90

            // Button logic
            uiButton("+", Size(buttonWidth, UI.BUTTON_HEIGHT)) {
                position(UI.WINDOW_WIDTH - xDist - buttonWidth , UI.Y_POS)
                alpha = 0.5
                textSize = 40.0

                onClick {
                    if (extended) {
                        extension.alpha = 0.0
                        extended = false
                        this.text = "+"
                    }

                    else {
                        extension.alpha = 1.0
                        extended = true
                        this.text = "-"
                    }

                }
            }
        }
    }

}
