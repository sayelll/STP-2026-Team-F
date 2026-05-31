package scenes

import korlibs.image.color.Colors
import korlibs.image.text.TextAlignment
import korlibs.korge.scene.Scene
import korlibs.korge.ui.clicked
import korlibs.korge.ui.uiButton
import korlibs.korge.ui.uiContainer
import korlibs.korge.view.SContainer
import korlibs.korge.view.align.centerXOnStage
import korlibs.korge.view.position
import korlibs.korge.view.roundRect
import korlibs.korge.view.text
import korlibs.math.geom.RectCorners
import korlibs.math.geom.Size
import kotlinx.coroutines.launch
import model.Graph
import model.Level
import utils.UI
import utils.renderButton

// This screen comes up after saving a level successfully
class SettingsScene(
    val roadGraph: Graph,
    val roadLevel: Level
) : Scene() {
    override suspend fun SContainer.sceneInit() {
        uiContainer {
            this.scale = UI.SCALE

            // Settings list
            uiContainer {
                val width = 700.0
                val height = 400.0
                size = Size(width, height)
                x = (UI.WINDOW_WIDTH - width) / 2
                y = (UI.WINDOW_HEIGHT - height) / 2

                val paddingX = 50.0
                val paddingY = 30.0
                val textSize = 26.0
                val lineHeight = 4.0

                // Background
                uiContainer {
                    roundRect(Size(width, height), RectCorners(20), Colors.BLACK) {
                    }

                    roundRect(Size(width - lineHeight, height - lineHeight), RectCorners(18), Colors.WHITE) {
                        position(2, 2)
                    }
                }

                // Colorblind mode toggle
                uiContainer {
                    size = Size(width - 2 * paddingX, UI.BUTTON_HEIGHT)
                    position(paddingX, paddingY)

                    text("Farbenblind Modus", textSize, Colors.BLACK, alignment = TextAlignment.MIDDLE_LEFT) {
                        position(0, UI.BUTTON_HEIGHT / 2 + 6)
                    }

                    roundRect(Size(width - 2 * paddingX, lineHeight - 1), RectCorners(2), Colors.BLACK) {
                        position(0, UI.BUTTON_HEIGHT + paddingY - lineHeight / 2)
                    }

                    // Button
                    uiContainer {
                        val buttonWidth = UI.BUTTON_WIDTH / 1.5
                        val buttonHeight = UI.BUTTON_HEIGHT
                        size = Size(buttonWidth, buttonHeight)
                        position(width - 2 * paddingX - buttonWidth, 0)

                        // Button visual
                        renderButton(buttonWidth, buttonHeight, "")
                        val text = text("", 20, alignment = TextAlignment.MIDDLE_CENTER) {
                            x = buttonWidth / 2.0
                            y = buttonHeight / 2.0 + 2
                        }
                        text.text = if (UI.colorBlind) "Ausschalten" else "Anschalten"

                        // Button logic
                        uiButton {
                            size = parent!!.size
                            if (UI.HIDE_BUTTONS) {
                                this.alpha = 0.0
                            }
                        }.clicked {
                            UI.colorBlind = !UI.colorBlind
                            text.text = if (UI.colorBlind) "Ausschalten" else "Anschalten"
                        }
                    }
                }
            }

            // Button to return to the saved levels view
            uiContainer {
                size = UI.DEFAULT_BUTTON_SIZE
                centerXOnStage()
                y = UI.Y_POS

                // Button visual
                renderButton(text = "Zurück zum Level")

                // Button logic
                uiButton {
                    size = parent?.size!!
                    if (UI.HIDE_BUTTONS) {
                        this.alpha = 0.0
                    }
                }.clicked {
                    launch {
                        sceneContainer.changeTo { RoadViewScene(roadGraph, roadLevel) }
                    }
                }
            }
        }
    }
}
