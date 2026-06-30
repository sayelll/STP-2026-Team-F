package scenes

import korlibs.image.color.Colors
import korlibs.image.format.readBitmap
import korlibs.image.text.TextAlignment
import korlibs.io.file.std.localVfs
import korlibs.korge.scene.Scene
import korlibs.korge.ui.uiButton
import korlibs.korge.ui.uiContainer
import korlibs.korge.view.Container
import korlibs.korge.view.SContainer
import korlibs.korge.view.align.centerXOnStage
import korlibs.korge.view.image
import korlibs.korge.view.text
import korlibs.math.geom.Size2D
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import model.Graph
import model.Level
import service.camera.CharucoCalibrationService
import service.camera.ProjectionButtonRegistry
import service.camera.ProjectionInputController
import service.camera.SharedCameraService
import utils.ColorMode
import utils.Colorization.currentColorMode
import utils.Constants
import utils.Strings
import utils.UI
import utils.clickedByMouseOrProjection
import utils.renderButton

class CharucoCalibrationScene(
    private val roadGraph: Graph,
    private val roadLevel: Level
) : Scene() {
    private val cameraRoadDetectionService = SharedCameraService.cameraRoadDetectionService

    override suspend fun sceneAfterDestroy() {
        cameraRoadDetectionService.close()
    }

    override suspend fun sceneBeforeLeaving() {
        cameraRoadDetectionService.close()
    }

    override suspend fun SContainer.sceneMain() {
        ProjectionButtonRegistry.clear()
        ProjectionInputController.start(this)

        val boardPath = CharucoCalibrationService.writeProjectionBoard()
        val boardBitmap = localVfs(boardPath.toString()).readBitmap()

        image(boardBitmap) {
            scaleX = UI.WINDOW_WIDTH.toDouble() / boardBitmap.width
            scaleY = UI.WINDOW_HEIGHT.toDouble() / boardBitmap.height
        }

        val statusText = text("", textSize = 22.0, color = Colors.WHITE, alignment = TextAlignment.MIDDLE_CENTER) {
            centerXOnStage()
            y = 500.0
            visible = false
        }

        lateinit var controls: Container
        controls = uiContainer {
            this.scale = UI.SCALE

            uiContainer {
                size = Size2D(Constants.SETTINGS_MENU_BUTTON_WIDTH, UI.BUTTON_HEIGHT)
                x = (UI.WINDOW_WIDTH - Constants.SETTINGS_MENU_BUTTON_WIDTH) / 2.0 - 130.0
                y = UI.Y_POS

                renderButton(
                    width = Constants.SETTINGS_MENU_BUTTON_WIDTH,
                    textProvider = { Strings.runCharucoCalibration },
                    alphaVal = if(currentColorMode == ColorMode.DARK) 1.0 else UI.BUTTON_ALPHA
                )

                val runCalibrationAction = {
                    launch {
                        statusText.visible = false
                        controls.visible = false
                        delay(500)

                        val result = runCatching {
                            cameraRoadDetectionService.createCalibrationFromCameraSnapshot()
                        }

                        controls.visible = true
                        statusText.visible = true
                        statusText.color = if (result.getOrNull()?.success == true) Colors.LIGHTGREEN else Colors.RED
                        statusText.text = if (result.getOrNull()?.success == true) {
                            Strings.charucoCalibrationReady
                        } else {
                            val missingIds = result.getOrNull()?.missingCornerIds?.joinToString(", ")
                            if (missingIds.isNullOrBlank()) {
                                Strings.charucoCalibrationFailed
                            } else {
                                "${Strings.charucoCalibrationFailed}: $missingIds"
                            }
                        }
                    }
                }

                uiButton {
                    size = parent?.size!!
                    if (UI.HIDE_BUTTONS) this.alpha = 0.0
                }.clickedByMouseOrProjection(runCalibrationAction)
            }

            uiContainer {
                size = Size2D(Constants.SETTINGS_MENU_BUTTON_WIDTH, UI.BUTTON_HEIGHT)
                x = (UI.WINDOW_WIDTH - Constants.SETTINGS_MENU_BUTTON_WIDTH) / 2.0 + 130.0
                y = UI.Y_POS

                renderButton(
                    width = Constants.SETTINGS_MENU_BUTTON_WIDTH,
                    textProvider = { Strings.backToLevel },
                    alphaVal = if(currentColorMode == ColorMode.DARK) 1.0 else UI.BUTTON_ALPHA
                )

                val backToSettingsAction = {
                    launch {
                        sceneContainer.changeTo { SettingsScene(roadGraph, roadLevel, 2) }
                    }
                }

                uiButton {
                    size = parent?.size!!
                    if (UI.HIDE_BUTTONS) this.alpha = 0.0
                }.clickedByMouseOrProjection(backToSettingsAction)
            }
        }
        installConnectionLossOverlay(
            launchAction = { action -> launch { action() } },
            onConnectionLossVisible = {
                cameraRoadDetectionService.close()
            },
            onNewConnectionReady = {
                sceneContainer.changeTo { LevelOverviewScene(Constants.playableLevels.loadLevels(), true) }
            }
        )
    }
}
