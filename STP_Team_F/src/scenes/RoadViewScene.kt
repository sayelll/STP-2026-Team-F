package scenes

import korlibs.image.color.Colors
import korlibs.korge.input.onClick
import korlibs.korge.scene.Scene
import korlibs.korge.ui.clicked
import korlibs.korge.ui.uiButton
import korlibs.korge.ui.uiContainer
import korlibs.korge.view.SContainer
import korlibs.korge.view.position
import korlibs.korge.view.text
import korlibs.math.geom.*
import kotlinx.coroutines.launch

class RoadViewScene () : Scene() {

    val xDist = 50 * UI.SCALE          // Distance from the edges of the screen on the x-Axis

    override suspend fun SContainer.sceneMain() {
        var extended = false

        val extension = uiContainer {
            alpha = 0.0

            val buttonWidth = 200 * UI.SCALE
            val buttonDist = 90 * UI.SCALE

            uiButton("Starte Simulation", Size(buttonWidth, UI.BUTTON_HEIGHT)) {
                position(xDist * UI.SCALE, UI.Y_POS * UI.SCALE)
            }.clicked {
                TODO("Implement Simulation Logic")
            }

            uiButton("Züruck zur Übersicht", Size(buttonWidth, UI.BUTTON_HEIGHT)) {
                position((xDist + buttonWidth + buttonDist) * UI.SCALE, UI.Y_POS * UI.SCALE)
            }.clicked {

            }

            uiButton("Speichern", Size(buttonWidth, UI.BUTTON_HEIGHT)) {
                position((xDist + 2 * buttonWidth + 2 * buttonDist) * UI.SCALE, UI.Y_POS * UI.SCALE)
            }.clicked {
                //TODO("Implement Save Logic")
                launch {
                    sceneContainer.changeTo { LevelSavedNotificationScene(buttonWidth, UI.BUTTON_HEIGHT, UI.Y_POS) }
                }
            }
        }

        uiContainer {
            val buttonWidth = 120 * UI.SCALE
            val textSize = 40 * UI.SCALE

            val plus = text("+", textSize, Colors.WHITE) {
                position((sceneWidth - (xDist + buttonWidth / 2 + textSize / 4)) * UI.SCALE, (UI.Y_POS + textSize / 5) * UI.SCALE)
                alpha = 1.0
            }

            val minus = text("-", textSize, Colors.WHITE) {
                position((sceneWidth - (xDist + buttonWidth / 2 + textSize / 4)) * UI.SCALE, (UI.Y_POS + textSize / 5) * UI.SCALE)
                alpha = 0.0
            }

            uiButton(size = Size(buttonWidth, UI.BUTTON_HEIGHT)) {
                position((sceneWidth - xDist - buttonWidth) * UI.SCALE , UI.Y_POS * UI.SCALE)
                alpha = 0.5

                onClick {
                    if (extended) {
                        plus.alpha = 0.0
                        minus.alpha = 1.0
                        extension.alpha = 0.0
                        extended = false
                    }

                    else {
                        plus.alpha = 1.0
                        minus.alpha = 0.0
                        extension.alpha = 1.0
                        extended = true
                    }

                }
            }
        }




    }
}
