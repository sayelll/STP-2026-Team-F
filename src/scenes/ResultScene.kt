package scenes

import korlibs.image.text.TextAlignment
import korlibs.korge.scene.Scene
import korlibs.korge.ui.uiButton
import korlibs.korge.ui.uiContainer
import korlibs.korge.view.SContainer
import korlibs.korge.view.align.centerXOnStage
import korlibs.korge.view.position
import korlibs.korge.view.roundRect
import korlibs.math.geom.RectCorners
import korlibs.math.geom.Size
import kotlinx.coroutines.launch
import model.Graph
import model.Level
import service.camera.ProjectionButtonRegistry
import service.camera.ProjectionInputController
import utils.ColorMode
import utils.Colorization
import utils.Colorization.currentColorMode
import utils.Constants
import utils.Strings
import utils.UI
import utils.localizedText
import utils.renderButton
import utils.clickedByMouseOrProjection

// Data container for passing simulation results to this scene
data class SimpleSimulationResult(
    val isCongested: Boolean,
    val isDeadlocked: Boolean,
    val totalVehiclesSpawned: Int,
    val arrivedVehiclesCount: Int,
    val averageSpeedKmh: Double,
    val simulationDurationSeconds: Double
)

class ResultScene(
    // Constructor
    private val result: SimpleSimulationResult,
    private val roadGraph: Graph,
    private val roadLevel: Level
) : Scene() {

    override suspend fun SContainer.sceneMain() {
        ProjectionButtonRegistry.clear()
        ProjectionInputController.start(this)

        uiContainer {
            this.scale = UI.SCALE

            // Card Container
            uiContainer {
                val width = 800.0
                val height = 460.0
                size = Size(width, height)
                x = (UI.WINDOW_WIDTH - width) / 2
                y = (UI.WINDOW_HEIGHT - height) / 2

                val paddingX = 60.0
                val borderThickness = 4.0

                // Background card
                roundRect(Size(width, height), RectCorners(20), Colorization.menuBorder)
                roundRect(Size(width - borderThickness, height - borderThickness), RectCorners(18), Colorization.menuButton) {
                    position(borderThickness / 2, borderThickness / 2)
                }

                val hasFailed = result.isCongested || result.isDeadlocked

                // 1. title
                localizedText({
                    if (hasFailed) Strings.simulationFailed else Strings.simulationSuccessful
                }, 32.0, Colorization.text, alignment = TextAlignment.MIDDLE_LEFT) {
                    position(paddingX, 70.0)
                }

                // 2. statistic
                localizedText({
                    "${Strings.vehiclesSpawned} ${result.totalVehiclesSpawned}"
                }, 24.0, Colorization.text, alignment = TextAlignment.MIDDLE_LEFT) {
                    position(paddingX, 135.0)
                }

                localizedText({
                    "${Strings.arrivedVehicles} ${result.arrivedVehiclesCount}"
                }, 24.0, Colorization.text, alignment = TextAlignment.MIDDLE_LEFT) {
                    position(paddingX, 168.0)
                }

                localizedText({
                    "${Strings.congestion} ${Strings.booleanLabel(result.isCongested)}"
                }, 24.0, Colorization.text, alignment = TextAlignment.MIDDLE_LEFT) {
                    position(paddingX, 201.0)
                }

                localizedText({
                    "${Strings.deadlock} ${Strings.booleanLabel(result.isDeadlocked)}"
                }, 24.0, Colorization.text, alignment = TextAlignment.MIDDLE_LEFT) {
                    position(paddingX, 234.0)
                }

                localizedText({
                    "${Strings.averageSpeed} ${"%.1f".format(result.averageSpeedKmh)} km/h"
                }, 24.0, Colorization.text, alignment = TextAlignment.MIDDLE_LEFT) {
                    position(paddingX, 267.0)
                }

                localizedText({
                    "${Strings.simulationDuration} ${"%.1f".format(result.simulationDurationSeconds)} ${Strings.seconds}"
                }, 24.0, Colorization.text, alignment = TextAlignment.MIDDLE_LEFT) {
                    position(paddingX, 300.0)
                }

                // Dynamic Fault Indication
                if(hasFailed){
                    localizedText({ Strings.error }, 24.0, Colorization.text, alignment = TextAlignment.MIDDLE_LEFT) {
                        position(paddingX, 340.0)
                    }

                    var currentY = 376.0

                    if (result.isCongested) {
                        localizedText({ Strings.sourceBlocked }, 20.0, Colorization.text, alignment = TextAlignment.MIDDLE_LEFT) {
                            position(paddingX, currentY)
                        }
                        currentY += 32.0
                    }

                    if (result.isDeadlocked) {
                        localizedText({ Strings.deadlockExplanation }, 20.0, Colorization.text, alignment = TextAlignment.MIDDLE_LEFT) {
                            position(paddingX, currentY)
                        }
                        currentY += 32.0
                    }

                    if (!result.isCongested && !result.isDeadlocked) {
                        localizedText({ Strings.unknownError }, 20.0, Colorization.text, alignment = TextAlignment.MIDDLE_LEFT) {
                            position(paddingX, currentY)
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
                renderButton(
                    textProvider = { Strings.backToSimulation },
                    alphaVal = if(currentColorMode == ColorMode.DARK) 1.0 else UI.BUTTON_ALPHA
                )

                // button logic
                val backToSimulationAction = {
                    launch {
                        // switch to simulation with old graph and level
                        sceneContainer.changeTo { RoadViewScene(roadGraph, roadLevel) }
                    }
                }

                uiButton {
                    size = parent?.size!!
                    if (UI.HIDE_BUTTONS) {
                        this.alpha = 0.0
                    }
                }.clickedByMouseOrProjection(backToSimulationAction)
            }
        }
        installConnectionLossOverlay(
            launchAction = { action -> launch { action() } },
            onNewConnectionReady = {
                sceneContainer.changeTo { LevelOverviewScene(Constants.playableLevels.loadLevels(), true) }
            }
        )
    }
}
