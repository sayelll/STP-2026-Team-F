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
        val xDist = 30 * UI.SCALE  // Distance from the edges of the screen on the x-Axis

        // Extendable buttons via logic below
        val extension = uiContainer {
            alpha = 0.0

            val buttonDist = 65 * UI.SCALE

            // Button to start the Simulation
            uiButton("Starte Simulation", Size(UI.BUTTON_WIDTH, UI.BUTTON_HEIGHT)) {
                position(xDist * UI.SCALE, UI.Y_POS * UI.SCALE)
            }.clicked {
                TODO("Implement Simulation Logic")
            }

            // Button to go to the level overview
            uiButton("Zurück zur Übersicht", Size(UI.BUTTON_WIDTH, UI.BUTTON_HEIGHT)) {
                position((xDist+ UI.BUTTON_WIDTH + buttonDist) * UI.SCALE, UI.Y_POS * UI.SCALE)
            }.clicked {
                launch {
                    //TODO("Getter for available levels")

                    val stageList = listOf(Level(1, "First level"), Level(2, "Second level"), Level(3, "Third level"), Level(4, "Forth level"), Level(5, "Fifth level"))      // Temporary implementation
                    sceneContainer.changeTo { LevelOverviewScene(stageList, true) }
                }
            }

            // Button to save the current gamestate and switch to the save notice
            uiButton("Speichern", Size(UI.BUTTON_WIDTH, UI.BUTTON_HEIGHT)) {
                position((xDist + 2 * UI.BUTTON_WIDTH + 2 * buttonDist) * UI.SCALE, UI.Y_POS * UI.SCALE)
            }.clicked {
                launch {
                    //TODO("Implement Save Logic")
                    sceneContainer.changeTo { LevelSavedNotificationScene() }
                }
            }
        }

        // Button and logic for extending and retracting the additional buttons above
        uiContainer {
            val buttonWidth = 90 * UI.SCALE

            // Button logic
            uiButton("+", Size(buttonWidth, UI.BUTTON_HEIGHT)) {
                position((sceneWidth - xDist - buttonWidth) * UI.SCALE , UI.Y_POS * UI.SCALE)
                alpha = 0.5
                textSize = 40 * UI.SCALE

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
