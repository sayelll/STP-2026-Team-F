package scenes

import korlibs.image.color.Colors
import korlibs.korge.scene.Scene
import korlibs.korge.ui.clicked
import korlibs.korge.ui.uiButton
import korlibs.korge.ui.uiContainer
import korlibs.korge.view.SContainer
import korlibs.korge.view.align.centerXOnStage
import korlibs.korge.view.align.centerYOnStage
import korlibs.korge.view.roundRect
import korlibs.math.geom.RectCorners
import korlibs.math.geom.Size
import kotlinx.coroutines.launch
import model.Graph
import model.Level
import utils.UI
import utils.renderButton

// This screen comes up after saving a level successfully
class SettingsScene (
    val roadGraph: Graph,
    val roadLevel: Level
): Scene() {
    override suspend fun SContainer.sceneInit() {
        uiContainer {
            this.scale = UI.SCALE

            // Settings list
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
                    if (UI.HIDE_BUTTONS) { this.alpha = 0.0 }
                }.clicked {
                    launch {
                        sceneContainer.changeTo { RoadViewScene(roadGraph, roadLevel) }
                    }
                }
            }
        }
    }

}
