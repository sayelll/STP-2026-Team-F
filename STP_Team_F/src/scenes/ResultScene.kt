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
import scenes.SimpleSimulationResult
import model.Graph
import model.Level
import utils.UI
import utils.renderButton

// Data container for passing simulation results to this scene
data class SimpleSimulationResult(
    val isCongested: Boolean,  // is blocked source
    val isDeadlocked: Boolean, // traffic jam
    val totalVehiclesSpawned: Int
)

class ResultScene(
    // Constructor
    private val result: SimpleSimulationResult,
    private val roadGraph: Graph,
    private val roadLevel: Level
) : Scene() {

    override suspend fun SContainer.sceneMain() {
        uiContainer {
            this.scale = UI.SCALE

            // Card Container
            uiContainer {
                val width = 800.0
                val height = 500.0
                size = Size(width, height)
                x = (UI.WINDOW_WIDTH - width) / 2
                y = (UI.WINDOW_HEIGHT - height) / 2

                val paddingX = 60.0
                val borderThickness = 4.0

                // backgroud card - (outside black, inside white)
                roundRect(Size(width, height), RectCorners(20), Colors.BLACK)
                roundRect(Size(width - borderThickness, height - borderThickness), RectCorners(18), Colors.WHITE) {
                    position(borderThickness / 2, borderThickness / 2)
                }

                val hasFailed = result.isCongested || result.isDeadlocked
                val titleText = if (hasFailed) "Simulation Fehlgeschlagen :("
                else "Simulation Erfolgreich"

                // 1. title
                text(titleText, 32.0, Colors.BLACK, alignment = TextAlignment.MIDDLE_LEFT) {
                    position(paddingX, 70.0)
                }

                // 2. statistic
                text("Fahrzeuge insgesamt: ${result.totalVehiclesSpawned}", 24.0, Colors.BLACK, alignment = TextAlignment.MIDDLE_LEFT) {
                    position(paddingX, 160.0)
                }

                val congestionText = if (result.isCongested) "ja" else "Nein"
                text("Verstopfung: " + congestionText, 24.0, Colors.BLACK, alignment = TextAlignment.MIDDLE_LEFT) {
                    position(paddingX, 230.0)
                }

                val deadlockText = if (result.isDeadlocked) "ja" else "Nein"
                text("Verklemmung: " + deadlockText, 24.0, Colors.BLACK, alignment = TextAlignment.MIDDLE_LEFT) {
                    position(paddingX, 300.0)
                }

                // Dynamic Fault Indication
                if(hasFailed){
                    text("Fehler:", 24.0, Colors.BLACK, alignment = TextAlignment.MIDDLE_LEFT) {
                        position(paddingX, 390.0)
                    }

                    var currentY = 390.0

                    if (result.isCongested) {
                        text("„Quelle blockiert“", 24.0, Colors.BLACK, alignment = TextAlignment.MIDDLE_LEFT) {
                            position(paddingX + 150.0, currentY)
                        }
                        currentY += 35.0
                    }

                    if (result.isDeadlocked) {
                        text("Verkehr blockiert (Verklemmung). Der Verkehr war zu lange im Stillstand.", 24.0, Colors.BLACK, alignment = TextAlignment.MIDDLE_LEFT) {
                            position(paddingX + 150.0, currentY)
                        }
                        currentY += 35.0
                    }

                    if (!result.isCongested && !result.isDeadlocked) {
                        text("Unbekannter Fehler", 24.0, Colors.BLACK, alignment = TextAlignment.MIDDLE_LEFT) {
                            position(paddingX + 150.0, currentY)
                        }
                    }
                }
            }

            // button "back to simulation" at the bottom
            uiContainer {
                size = UI.DEFAULT_BUTTON_SIZE
                centerXOnStage()
                y = UI.Y_POS

                // button visual
                renderButton(text = "Zurück zur Simulation")

                // button logic
                uiButton {
                    size = parent?.size!!
                    if (UI.HIDE_BUTTONS) {
                        this.alpha = 0.0
                    }
                }.clicked {
                    launch {
                        // switch to simulation with old graph and level
                        sceneContainer.changeTo { RoadViewScene(roadGraph, roadLevel) }
                    }
                }
            }
        }
    }
}
