package scenes

import korlibs.image.text.TextAlignment
import korlibs.korge.scene.Scene
import korlibs.korge.ui.clicked
import korlibs.korge.ui.uiButton
import korlibs.korge.ui.uiContainer
import korlibs.korge.view.Container
import korlibs.korge.view.SContainer
import korlibs.korge.view.align.centerXOnStage
import korlibs.korge.view.container
import korlibs.korge.view.position
import korlibs.korge.view.roundRect
import korlibs.math.geom.RectCorners
import korlibs.math.geom.Size
import korlibs.math.geom.Size2D
import kotlinx.coroutines.launch
import model.Graph
import model.Level
import service.camera.ProjectionButtonRegistry
import service.camera.ProjectionInputController
import service.server.ServerConnectionService
import utils.AppLanguage
import utils.ColorMode
import utils.Colorization
import utils.Colorization.colorBlind
import utils.Colorization.currentColorMode
import utils.Constants
import utils.Constants.SETTINGS_MENU_BUTTON_WIDTH
import utils.Strings
import utils.UI
import utils.localizedText
import utils.renderButton
import utils.clickedByMouseOrProjection

// This screen comes up after saving a level successfully
class SettingsScene(
    val roadGraph: Graph,
    val roadLevel: Level,
    val currentPage: Int = 0,
    private val occupiedTableErrorVisible: Boolean = false
) : Scene() {
    override suspend fun SContainer.sceneInit() {
        ProjectionButtonRegistry.clear()
        ProjectionInputController.start(this)
        if (currentPage == 2) {
            runCatching {
                ServerConnectionService.client?.refreshWorldFields()
            }.onFailure { cause ->
                println("[ServerConnection] Could not refresh matrix: ${cause.message}")
            }
        }

        fun refreshSettingsScene() {
            launch {
                sceneContainer.changeTo { SettingsScene(roadGraph, roadLevel, currentPage) }
            }
        }
        val maxSettingsPage = 2

        uiContainer {
            this.scale = UI.SCALE

            // Settings list
            uiContainer {
                size = Size(Constants.SETTINGS_BOX_WIDTH, Constants.SETTINGS_BOX_HEIGHT)
                x = (UI.WINDOW_WIDTH - Constants.SETTINGS_BOX_WIDTH) / 2
                y = (UI.WINDOW_HEIGHT - Constants.SETTINGS_BOX_HEIGHT) / 2

                // Background
                uiContainer {
                    roundRect(Size(Constants.SETTINGS_BOX_WIDTH, Constants.SETTINGS_BOX_HEIGHT), RectCorners(20),
                        Colorization.menuBorder) {
                    }

                    roundRect(Size(Constants.SETTINGS_BOX_WIDTH - Constants.SETTINGS_LINE_HEIGHT, Constants.SETTINGS_BOX_HEIGHT - Constants.SETTINGS_LINE_HEIGHT), RectCorners(18), Colorization.menuButton) {
                        position(2, 2)
                    }
                }

                when (currentPage) {
                    0 -> {
                        // Colorblind mode toggle
                        uiContainer {
                            size = Size(Constants.SETTINGS_BOX_WIDTH - 2 * Constants.SETTINGS_PADDING_X, UI.BUTTON_HEIGHT)
                            position(Constants.SETTINGS_PADDING_X, Constants.SETTINGS_PADDING_Y)

                            localizedText(
                                { Strings.colorBlindMode },
                                Constants.SETTINGS_TEXT_SIZE,
                                Colorization.text,
                                alignment = TextAlignment.MIDDLE_LEFT
                            ) {
                                position(0, UI.BUTTON_HEIGHT / 2 + 6)
                            }

                            // Divider line
                            roundRect(
                                Size(
                                    Constants.SETTINGS_BOX_WIDTH - 2 * Constants.SETTINGS_PADDING_X,
                                    Constants.SETTINGS_LINE_HEIGHT - 1
                                ), RectCorners(2), Colorization.menuBorder
                            ) {
                                position(0, UI.BUTTON_HEIGHT + Constants.SETTINGS_PADDING_Y - Constants.SETTINGS_LINE_HEIGHT / 2)
                            }

                            // Button
                            uiContainer {
                                size = Size(Constants.SETTINGS_BUTTON_WIDTH, UI.BUTTON_HEIGHT)
                                position(
                                    Constants.SETTINGS_BOX_WIDTH - 2 * Constants.SETTINGS_PADDING_X - Constants.SETTINGS_BUTTON_WIDTH,
                                    0
                                )

                                // Button visual
                                renderButton(
                                    Constants.SETTINGS_BUTTON_WIDTH,
                                    textProvider = { if (colorBlind) Strings.disable else Strings.enable },
                                    alphaVal = if (currentColorMode == ColorMode.DARK) 1.0 else UI.BUTTON_ALPHA,
                                    interactable = false
                                )

                                // Button logic
                                val toggleColorBlindAction = {
                                    colorBlind = !colorBlind
                                    refreshSettingsScene()
                                }

                                uiButton {
                                    size = parent!!.size
                                    if (UI.HIDE_BUTTONS) {
                                        this.alpha = 0.0
                                    }
                                }.clickedByMouseOrProjection(toggleColorBlindAction)
                            }
                        }

                        // Friction coefficient switch
                        uiContainer {
                            size = Size(Constants.SETTINGS_BOX_WIDTH - 2 * Constants.SETTINGS_PADDING_X, UI.BUTTON_HEIGHT)
                            position(Constants.SETTINGS_PADDING_X, Constants.SETTINGS_PADDING_Y + Constants.SETTINGS_BUTTON_DIST_Y)

                            localizedText(
                                { Strings.weather },
                                Constants.SETTINGS_TEXT_SIZE,
                                Colorization.text,
                                alignment = TextAlignment.MIDDLE_LEFT
                            ) {
                                position(0, UI.BUTTON_HEIGHT / 2 + 6)
                            }

                            // Divider line
                            roundRect(
                                Size(
                                    Constants.SETTINGS_BOX_WIDTH - 2 * Constants.SETTINGS_PADDING_X,
                                    Constants.SETTINGS_LINE_HEIGHT - 1
                                ), RectCorners(2), Colorization.menuBorder
                            ) {
                                position(0, UI.BUTTON_HEIGHT + Constants.SETTINGS_PADDING_Y - Constants.SETTINGS_LINE_HEIGHT / 2)
                            }

                            var sunButtonVisual = container { }
                            var rainButtonVisual = container { }
                            var snowButtonVisual = container { }

                            fun updateWeatherButtonSelection() {
                                sunButtonVisual.alpha = if (Constants.mu == Constants.WEATHER_SUN) 0.5 else 1.0
                                rainButtonVisual.alpha = if (Constants.mu == Constants.WEATHER_RAIN) 0.5 else 1.0
                                snowButtonVisual.alpha = if (Constants.mu == Constants.WEATHER_SNOW) 0.5 else 1.0
                            }

                            // Sun
                            uiContainer {
                                size = Size(Constants.SETTINGS_BUTTON_WIDTH, UI.BUTTON_HEIGHT)
                                position(
                                    Constants.SETTINGS_BOX_WIDTH - 2 * Constants.SETTINGS_PADDING_X - Constants.SETTINGS_BUTTON_WIDTH,
                                    0
                                )

                                // Button visual
                                sunButtonVisual = renderButton(
                                    Constants.SETTINGS_BUTTON_WIDTH,
                                    textProvider = { Strings.weatherSun },
                                    alphaVal = if (currentColorMode == ColorMode.DARK) 1.0 else UI.BUTTON_ALPHA,
                                    interactable = false
                                )

                                // Button logic
                                val selectSunAction = {
                                    Constants.mu = Constants.WEATHER_SUN
                                    updateWeatherButtonSelection()
                                }

                                uiButton {
                                    size = parent!!.size
                                    if (UI.HIDE_BUTTONS) {
                                        this.alpha = 0.0
                                    }
                                }.clickedByMouseOrProjection(selectSunAction)
                            }

                            // Rain
                            uiContainer {
                                size = Size(Constants.SETTINGS_BUTTON_WIDTH, UI.BUTTON_HEIGHT)
                                position(
                                    Constants.SETTINGS_BOX_WIDTH - 2 * Constants.SETTINGS_PADDING_X - 2 * Constants.SETTINGS_BUTTON_WIDTH - Constants.SETTINGS_BUTTON_DIST_X,
                                    0
                                )

                                // Button visual
                                rainButtonVisual = renderButton(
                                    Constants.SETTINGS_BUTTON_WIDTH,
                                    textProvider = { Strings.weatherRain },
                                    alphaVal = if (currentColorMode == ColorMode.DARK) 1.0 else UI.BUTTON_ALPHA,
                                    interactable = false
                                )

                                // Button logic
                                val selectRainAction = {
                                    Constants.mu = Constants.WEATHER_RAIN
                                    updateWeatherButtonSelection()
                                }

                                uiButton {
                                    size = parent!!.size
                                    if (UI.HIDE_BUTTONS) {
                                        this.alpha = 0.0
                                    }
                                }.clickedByMouseOrProjection(selectRainAction)
                            }

                            // Snow
                            uiContainer {
                                size = Size(Constants.SETTINGS_BUTTON_WIDTH, UI.BUTTON_HEIGHT)
                                position(
                                    Constants.SETTINGS_BOX_WIDTH - 2 * Constants.SETTINGS_PADDING_X - 3 * Constants.SETTINGS_BUTTON_WIDTH - 2 * Constants.SETTINGS_BUTTON_DIST_X,
                                    0
                                )

                                // Button visual
                                snowButtonVisual = renderButton(
                                    Constants.SETTINGS_BUTTON_WIDTH,
                                    textProvider = { Strings.weatherSnow },
                                    alphaVal = if (currentColorMode == ColorMode.DARK) 1.0 else UI.BUTTON_ALPHA,
                                    interactable = false
                                )

                                // Button logic
                                val selectSnowAction = {
                                    Constants.mu = Constants.WEATHER_SNOW
                                    updateWeatherButtonSelection()
                                }

                                uiButton {
                                    size = parent!!.size
                                    if (UI.HIDE_BUTTONS) {
                                        this.alpha = 0.0
                                    }
                                }.clickedByMouseOrProjection(selectSnowAction)
                            }

                            updateWeatherButtonSelection()

                        }

                        // Language switch
                        uiContainer {
                            size = Size(Constants.SETTINGS_BOX_WIDTH - 2 * Constants.SETTINGS_PADDING_X, UI.BUTTON_HEIGHT)
                            position(Constants.SETTINGS_PADDING_X, Constants.SETTINGS_PADDING_Y + 2 * Constants.SETTINGS_BUTTON_DIST_Y)

                            localizedText(
                                { Strings.language },
                                Constants.SETTINGS_TEXT_SIZE,
                                Colorization.text,
                                alignment = TextAlignment.MIDDLE_LEFT
                            ) {
                                position(0, UI.BUTTON_HEIGHT / 2 + 6)
                            }

                            var germanButtonVisual = container { }
                            var englishButtonVisual = container { }

                            fun updateLanguageButtonSelection() {
                                germanButtonVisual.alpha = if (Strings.currentLanguage == AppLanguage.GERMAN) 0.5 else 1.0
                                englishButtonVisual.alpha = if (Strings.currentLanguage == AppLanguage.ENGLISH) 0.5 else 1.0
                            }

                            // German
                            uiContainer {
                                size = Size(Constants.SETTINGS_BUTTON_WIDTH, UI.BUTTON_HEIGHT)
                                position(
                                    Constants.SETTINGS_BOX_WIDTH - 2 * Constants.SETTINGS_PADDING_X - Constants.SETTINGS_BUTTON_WIDTH,
                                    0
                                )

                                // Button visual
                                germanButtonVisual = renderButton(
                                    Constants.SETTINGS_BUTTON_WIDTH,
                                    textProvider = { Strings.languageGerman },
                                    alphaVal = if (currentColorMode == ColorMode.DARK) 1.0 else UI.BUTTON_ALPHA,
                                    interactable = false
                                )

                                // Button logic
                                val selectGermanAction = {
                                    Strings.currentLanguage = AppLanguage.GERMAN
                                    updateLanguageButtonSelection()
                                }

                                uiButton {
                                    size = parent!!.size
                                    if (UI.HIDE_BUTTONS) {
                                        this.alpha = 0.0
                                    }
                                }.clickedByMouseOrProjection(selectGermanAction)
                            }

                            // English
                            uiContainer {
                                size = Size(Constants.SETTINGS_BUTTON_WIDTH, UI.BUTTON_HEIGHT)
                                position(
                                    Constants.SETTINGS_BOX_WIDTH - 2 * Constants.SETTINGS_PADDING_X - 2 * Constants.SETTINGS_BUTTON_WIDTH - Constants.SETTINGS_BUTTON_DIST_X,
                                    0
                                )

                                // Button visual
                                englishButtonVisual = renderButton(
                                    Constants.SETTINGS_BUTTON_WIDTH,
                                    textProvider = { Strings.languageEnglish },
                                    alphaVal = if (currentColorMode == ColorMode.DARK) 1.0 else UI.BUTTON_ALPHA,
                                    interactable = false
                                )

                                // Button logic
                                val selectEnglishAction = {
                                    Strings.currentLanguage = AppLanguage.ENGLISH
                                    updateLanguageButtonSelection()
                                }

                                uiButton {
                                    size = parent!!.size
                                    if (UI.HIDE_BUTTONS) {
                                        this.alpha = 0.0
                                    }
                                }.clickedByMouseOrProjection(selectEnglishAction)
                            }
                            updateLanguageButtonSelection()

                        }
                    }
                    1 -> {
                        // Dark Mode
                        uiContainer {
                            size = Size(Constants.SETTINGS_BOX_WIDTH - 2 * Constants.SETTINGS_PADDING_X, UI.BUTTON_HEIGHT)
                            position(Constants.SETTINGS_PADDING_X, Constants.SETTINGS_PADDING_Y)

                            localizedText(
                                { Strings.darkMode },
                                Constants.SETTINGS_TEXT_SIZE,
                                Colorization.text,
                                alignment = TextAlignment.MIDDLE_LEFT
                            ) {
                                position(0, UI.BUTTON_HEIGHT / 2 + 6)
                            }

                            // Divider line
                            roundRect(
                                Size(
                                    Constants.SETTINGS_BOX_WIDTH - 2 * Constants.SETTINGS_PADDING_X,
                                    Constants.SETTINGS_LINE_HEIGHT - 1
                                ), RectCorners(2), Colorization.menuBorder
                            ) {
                                position(0, UI.BUTTON_HEIGHT + Constants.SETTINGS_PADDING_Y - Constants.SETTINGS_LINE_HEIGHT / 2)
                            }

                            // Button
                            uiContainer {
                                size = Size(Constants.SETTINGS_BUTTON_WIDTH, UI.BUTTON_HEIGHT)
                                position(
                                    Constants.SETTINGS_BOX_WIDTH - 2 * Constants.SETTINGS_PADDING_X - Constants.SETTINGS_BUTTON_WIDTH,
                                    0
                                )

                                // Button visual
                                renderButton(
                                    Constants.SETTINGS_BUTTON_WIDTH,
                                    textProvider = { if (currentColorMode == ColorMode.DARK) Strings.disable else Strings.enable },
                                    alphaVal = if (currentColorMode == ColorMode.DARK) 1.0 else UI.BUTTON_ALPHA,
                                    interactable = false
                                )

                                // Button logic
                                uiButton {
                                    size = parent!!.size
                                    if (UI.HIDE_BUTTONS) {
                                        this.alpha = 0.0
                                    }
                                }.clicked {
                                    currentColorMode = if (currentColorMode == ColorMode.DARK) {
                                        ColorMode.LIGHT
                                    } else {
                                        ColorMode.DARK
                                    }
                                    refreshSettingsScene()
                                }
                            }
                        }

                        // Detection interval
                        uiContainer {
                            size = Size(width - 2 * Constants.SETTINGS_PADDING_X, UI.BUTTON_HEIGHT)
                            position(Constants.SETTINGS_PADDING_X, Constants.SETTINGS_PADDING_Y + Constants.SETTINGS_BUTTON_DIST_Y)

                            localizedText(
                                { Strings.cameraDetectionSpeed },
                                Constants.SETTINGS_TEXT_SIZE,
                                Colorization.text,
                                alignment = TextAlignment.MIDDLE_LEFT
                            ) {
                                position(0, UI.BUTTON_HEIGHT / 2 + 6)
                            }

                            val controlWidth = Constants.SETTINGS_BUTTON_WIDTH
                            val adjustmentButtonWidth = Constants.ADJUSTMENT_BUTTON_WIDTH
                            val speedButtonSpacing = Constants.ADJUSTMENT_BUTTON_SPACING
                            val valueWidth = controlWidth - 2 * adjustmentButtonWidth - 2 * speedButtonSpacing
                            val controlX =
                                Constants.SETTINGS_BOX_WIDTH - 2 * Constants.SETTINGS_PADDING_X - Constants.SETTINGS_BUTTON_WIDTH

                            // Decrease button
                            uiContainer {
                                size = Size(adjustmentButtonWidth, UI.BUTTON_HEIGHT)
                                position(controlX, 0)

                                renderButton(
                                    adjustmentButtonWidth,
                                    textProvider = { "-" },
                                    alphaVal = if (currentColorMode == ColorMode.DARK) 1.0 else UI.BUTTON_ALPHA,
                                    interactable = false
                                )

                                val decreaseDetectionIntervalAction = {
                                    if (Constants.detectionInterval - 1 > 0) {
                                        Constants.detectionInterval--
                                    }
                                }

                                uiButton {
                                    size = parent!!.size
                                    if (UI.HIDE_BUTTONS) {
                                        this.alpha = 0.0
                                    }
                                }.clickedByMouseOrProjection(decreaseDetectionIntervalAction)
                            }

                            // Current speed
                            renderButton(
                                valueWidth,
                                textProvider = { "${Constants.detectionInterval}s" },
                                alphaVal = if (currentColorMode == ColorMode.DARK) 1.0 else UI.BUTTON_ALPHA,
                                interactable = false
                            ).position(
                                controlX + adjustmentButtonWidth + speedButtonSpacing,
                                0
                            )

                            // Increase button
                            uiContainer {
                                size = Size(adjustmentButtonWidth, UI.BUTTON_HEIGHT)
                                position(controlX + controlWidth - adjustmentButtonWidth, 0)

                                renderButton(
                                    adjustmentButtonWidth,
                                    textProvider = { "+" },
                                    alphaVal = if (currentColorMode == ColorMode.DARK) 1.0 else UI.BUTTON_ALPHA,
                                    interactable = false
                                )

                                val increaseDetectionIntervalAction = {
                                    Constants.detectionInterval++
                                }

                                uiButton {
                                    size = parent!!.size
                                    if (UI.HIDE_BUTTONS) {
                                        this.alpha = 0.0
                                    }
                                }.clickedByMouseOrProjection(increaseDetectionIntervalAction)
                            }

                            // Divider line
                            roundRect(
                                Size(
                                    Constants.SETTINGS_BOX_WIDTH - 2 * Constants.SETTINGS_PADDING_X,
                                    Constants.SETTINGS_LINE_HEIGHT - 1
                                ), RectCorners(2), Colorization.menuBorder
                            ) {
                                position(0, UI.BUTTON_HEIGHT + Constants.SETTINGS_PADDING_Y - Constants.SETTINGS_LINE_HEIGHT / 2)
                            }
                        }

                        // Simulation speed
                        uiContainer {
                            size = Size(Constants.SETTINGS_BOX_WIDTH - 2 * Constants.SETTINGS_PADDING_X, UI.BUTTON_HEIGHT)
                            position(Constants.SETTINGS_PADDING_X, Constants.SETTINGS_PADDING_Y + 2 * Constants.SETTINGS_BUTTON_DIST_Y)

                            localizedText(
                                { Strings.simulationSpeed },
                                Constants.SETTINGS_TEXT_SIZE,
                                Colorization.text,
                                alignment = TextAlignment.MIDDLE_LEFT
                            ) {
                                position(0, UI.BUTTON_HEIGHT / 2 + 6)
                            }

                            val controlWidth = Constants.SETTINGS_BUTTON_WIDTH
                            val adjustmentButtonWidth = Constants.ADJUSTMENT_BUTTON_WIDTH
                            val speedButtonSpacing = Constants.ADJUSTMENT_BUTTON_SPACING
                            val valueWidth = controlWidth - 2 * adjustmentButtonWidth - 2 * speedButtonSpacing
                            val controlX =
                                Constants.SETTINGS_BOX_WIDTH - 2 * Constants.SETTINGS_PADDING_X - Constants.SETTINGS_BUTTON_WIDTH

                            // Decrease button
                            uiContainer {
                                size = Size(adjustmentButtonWidth, UI.BUTTON_HEIGHT)
                                position(controlX, 0)

                                renderButton(
                                    adjustmentButtonWidth,
                                    textProvider = { "-" },
                                    alphaVal = if (currentColorMode == ColorMode.DARK) 1.0 else UI.BUTTON_ALPHA,
                                    interactable = false
                                )

                                val decreaseSimulationSpeedAction = {
                                    if (Constants.SIMULATION_SPEED > Constants.MIN_SIMULATION_SPEED) {
                                        Constants.SIMULATION_SPEED--
                                    }
                                }

                                uiButton {
                                    size = parent!!.size
                                    if (UI.HIDE_BUTTONS) {
                                        this.alpha = 0.0
                                    }
                                }.clickedByMouseOrProjection(decreaseSimulationSpeedAction)
                            }

                            // Current speed
                            renderButton(
                                valueWidth,
                                textProvider = { "${Constants.SIMULATION_SPEED}x" },
                                alphaVal = if (currentColorMode == ColorMode.DARK) 1.0 else UI.BUTTON_ALPHA,
                                interactable = false
                            ).position(
                                controlX + adjustmentButtonWidth + speedButtonSpacing,
                                0
                            )

                            // Increase button
                            uiContainer {
                                size = Size(adjustmentButtonWidth, UI.BUTTON_HEIGHT)
                                position(controlX + controlWidth - adjustmentButtonWidth, 0)

                                renderButton(
                                    adjustmentButtonWidth,
                                    textProvider = { "+" },
                                    alphaVal = if (currentColorMode == ColorMode.DARK) 1.0 else UI.BUTTON_ALPHA,
                                    interactable = false
                                )

                                val increaseSimulationSpeedAction = {
                                    if (Constants.SIMULATION_SPEED < Constants.MAX_SIMULATION_SPEED) {
                                        Constants.SIMULATION_SPEED++
                                    }
                                }

                                uiButton {
                                    size = parent!!.size
                                    if (UI.HIDE_BUTTONS) {
                                        this.alpha = 0.0
                                    }
                                }.clickedByMouseOrProjection(increaseSimulationSpeedAction)
                            }
                        }
                    }
                    else -> {
                        // ChArUco calibration board
                        uiContainer {
                            size = Size(Constants.SETTINGS_BOX_WIDTH - 2 * Constants.SETTINGS_PADDING_X, UI.BUTTON_HEIGHT)
                            position(Constants.SETTINGS_PADDING_X, Constants.SETTINGS_PADDING_Y)

                            localizedText(
                                { Strings.charucoCalibration },
                                Constants.SETTINGS_TEXT_SIZE,
                                Colorization.text,
                                alignment = TextAlignment.MIDDLE_LEFT
                            ) {
                                position(0, UI.BUTTON_HEIGHT / 2 + 6)
                            }

                            uiContainer {
                                size = Size(Constants.SETTINGS_BUTTON_WIDTH, UI.BUTTON_HEIGHT)
                                position(
                                    Constants.SETTINGS_BOX_WIDTH - 2 * Constants.SETTINGS_PADDING_X - Constants.SETTINGS_BUTTON_WIDTH,
                                    0
                                )

                                renderButton(
                                    Constants.SETTINGS_BUTTON_WIDTH,
                                    textProvider = { Strings.openCharucoCalibration },
                                    alphaVal = if (currentColorMode == ColorMode.DARK) 1.0 else UI.BUTTON_ALPHA,
                                    interactable = false
                                )

                                val openCharucoCalibrationAction = {
                                    launch {
                                        sceneContainer.changeTo { CharucoCalibrationScene(roadGraph, roadLevel) }
                                    }
                                }

                                uiButton {
                                    size = parent!!.size
                                    if (UI.HIDE_BUTTONS) {
                                        this.alpha = 0.0
                                    }
                                }.clickedByMouseOrProjection(openCharucoCalibrationAction)
                            }

                            // Divider line
                            roundRect(
                                Size(
                                    Constants.SETTINGS_BOX_WIDTH - 2 * Constants.SETTINGS_PADDING_X,
                                    Constants.SETTINGS_LINE_HEIGHT - 1
                                ), RectCorners(2), Colorization.menuBorder
                            ) {
                                position(0, UI.BUTTON_HEIGHT + Constants.SETTINGS_PADDING_Y - Constants.SETTINGS_LINE_HEIGHT / 2)
                            }
                        }

                        // Current online world and entry point for the shared field selection flow.
                        uiContainer {
                            val contentWidth = Constants.SETTINGS_BOX_WIDTH - 2 * Constants.SETTINGS_PADDING_X
                            val sectionHeight = Constants.SETTINGS_BUTTON_DIST_Y
                            size = Size(contentWidth, sectionHeight)
                            position(Constants.SETTINGS_PADDING_X, Constants.SETTINGS_PADDING_Y + Constants.SETTINGS_BUTTON_DIST_Y)

                            localizedText(
                                { Strings.settingsCurrentWorld },
                                Constants.SETTINGS_TEXT_SIZE,
                                Colorization.text,
                                alignment = TextAlignment.MIDDLE_LEFT
                            ) {
                                position(0, UI.BUTTON_HEIGHT / 2 + 6)
                            }

                            val serverClient = ServerConnectionService.client
                            val worldLabel = serverClient?.getCurrentWorldId()?.ifBlank { null }
                                ?: Strings.settingsNoCurrentWorld
                            val displayedWorldLabel = if (worldLabel.length > MAX_DISPLAYED_WORLD_ID_LENGTH) {
                                worldLabel.take(MAX_DISPLAYED_WORLD_ID_LENGTH - 3) + "..."
                            } else {
                                worldLabel
                            }
                            val worldTextSize = if (displayedWorldLabel.length > 28) {
                                16.0
                            } else {
                                Constants.SETTINGS_TEXT_SIZE
                            }
                            localizedText(
                                { displayedWorldLabel },
                                worldTextSize,
                                Colorization.text,
                                alignment = TextAlignment.MIDDLE_LEFT
                            ) {
                                position(contentWidth - UI.BUTTON_WIDTH - 80.0, UI.BUTTON_HEIGHT / 2 + 6)
                            }

                            uiContainer {
                                size = Size(UI.BUTTON_WIDTH, UI.BUTTON_HEIGHT)
                                position(contentWidth - UI.BUTTON_WIDTH, UI.BUTTON_HEIGHT + 8.0)

                                renderButton(
                                    width = UI.BUTTON_WIDTH,
                                    textProvider = { Strings.settingsChangeWorldField },
                                    alphaVal = if (currentColorMode == ColorMode.DARK) 1.0 else UI.BUTTON_ALPHA,
                                    interactable = false
                                )

                                val changeWorldFieldAction = {
                                    launch {
                                        sceneContainer.changeTo {
                                            JoinWorldFieldSelectionScene(
                                                JoinFieldSelectionMode.Settings(
                                                    roadGraph = roadGraph,
                                                    roadLevel = roadLevel,
                                                    returnPage = currentPage
                                                )
                                            )
                                        }
                                    }
                                }

                                uiButton {
                                    size = parent!!.size
                                    if (UI.HIDE_BUTTONS) {
                                        this.alpha = 0.0
                                    }
                                }.clickedByMouseOrProjection(changeWorldFieldAction)
                            }

                            // Divider line
                            roundRect(Size(contentWidth, Constants.SETTINGS_LINE_HEIGHT - 1), RectCorners(2), Colorization.menuBorder) {
                                position(0, sectionHeight - Constants.SETTINGS_LINE_HEIGHT / 2)
                            }
                        }
                    }
                }
            }

            // Buttons
            uiContainer {
                this.scale = UI.SCALE

                // Previous page button
                uiContainer {
                    size = Size2D(SETTINGS_MENU_BUTTON_WIDTH, UI.BUTTON_HEIGHT)
                    x = (UI.WINDOW_WIDTH - Constants.SETTINGS_BOX_WIDTH) / 2
                    y = UI.Y_POS

                    // Button visual
                    renderButton(
                        width = SETTINGS_MENU_BUTTON_WIDTH,
                        textProvider = { Strings.previousPage },
                        alphaVal = if(currentColorMode == ColorMode.DARK) 1.0 else UI.BUTTON_ALPHA,
                        interactable = false
                    )

                    // Button logic
                    val previousSettingsPageAction = {
                        launch {
                            sceneContainer.changeTo {
                                SettingsScene(roadGraph, roadLevel, maxOf(0, currentPage - 1))
                            }
                        }
                    }

                    uiButton {
                        size = parent?.size!!
                        if (UI.HIDE_BUTTONS) { this.alpha = 0.0 }
                    }.clickedByMouseOrProjection(previousSettingsPageAction)
                }

                // Next page button
                uiContainer {
                    size = Size2D(SETTINGS_MENU_BUTTON_WIDTH, UI.BUTTON_HEIGHT)
                    x = (UI.WINDOW_WIDTH - Constants.SETTINGS_BOX_WIDTH) / 2 + (Constants.SETTINGS_BOX_WIDTH - SETTINGS_MENU_BUTTON_WIDTH)
                    y = UI.Y_POS

                    // Button visual
                    renderButton(
                        width = SETTINGS_MENU_BUTTON_WIDTH,
                        textProvider = { Strings.nextPage },
                        alphaVal = if(currentColorMode == ColorMode.DARK) 1.0 else UI.BUTTON_ALPHA,
                        interactable = false
                    )

                    // Button logic
                    val nextSettingsPageAction = {
                        launch {
                            sceneContainer.changeTo {
                                SettingsScene(roadGraph, roadLevel, minOf(maxSettingsPage, currentPage + 1))
                            }
                        }
                    }

                    uiButton {
                        size = parent?.size!!
                        if (UI.HIDE_BUTTONS) { this.alpha = 0.0 }
                    }.clickedByMouseOrProjection(nextSettingsPageAction)
                }

                // Button to return to the saved levels view
                uiContainer {
                    size = Size2D(SETTINGS_MENU_BUTTON_WIDTH, UI.BUTTON_HEIGHT)
                    centerXOnStage()
                    y = UI.Y_POS

                    // Button visual
                    renderButton(
                        width = SETTINGS_MENU_BUTTON_WIDTH,
                        textProvider = { Strings.backToLevel },
                        alphaVal = if(currentColorMode == ColorMode.DARK) 1.0 else UI.BUTTON_ALPHA,
                        interactable = false
                    )

                    // Button logic
                    val backToLevelAction = {
                        launch {
                            sceneContainer.changeTo { RoadViewScene(roadGraph, roadLevel) }
                        }
                    }

                    uiButton {
                        size = parent?.size!!
                        if (UI.HIDE_BUTTONS) {
                            this.alpha = 0.0
                        }
                    }.clickedByMouseOrProjection(backToLevelAction)
                }
            }

            if (occupiedTableErrorVisible) {
                renderOccupiedTableErrorDialog()
            }
        }
        installConnectionLossOverlay(
            launchAction = { action -> launch { action() } },
            onNewConnectionReady = {
                sceneContainer.changeTo { LevelOverviewScene(Constants.playableLevels.loadLevels(), true) }
            }
        )
    }

    private fun Container.renderOccupiedTableErrorDialog() {
        lateinit var dialogOverlay: Container
        dialogOverlay = uiContainer {
            size = Size(UI.WINDOW_WIDTH.toDouble(), UI.WINDOW_HEIGHT.toDouble())

            uiButton {
                size = parent!!.size
                alpha = 0.0
            }.clicked { }

            val dialogWidth = 400.0
            val dialogHeight = 135.0
            val borderThickness = 4.0
            val closeButtonWidth = 120.0
            val closeButtonHeight = 45.0

            uiContainer {
                size = Size(dialogWidth, dialogHeight)
                position(
                    (UI.WINDOW_WIDTH - dialogWidth) / 2,
                    (UI.WINDOW_HEIGHT - dialogHeight) / 2
                )

                roundRect(Size(dialogWidth, dialogHeight), RectCorners(16), Colorization.menuBorder)
                roundRect(
                    Size(dialogWidth - borderThickness, dialogHeight - borderThickness),
                    RectCorners(14),
                    Colorization.menuButton
                ) {
                    position(borderThickness / 2, borderThickness / 2)
                }

                localizedText(
                    { Strings.tableOccupiedError },
                    Constants.SETTINGS_TEXT_SIZE,
                    Colorization.text,
                    alignment = TextAlignment.MIDDLE_CENTER
                ) {
                    position(dialogWidth / 2, 48.0)
                }

                uiContainer {
                    size = Size(closeButtonWidth, closeButtonHeight)
                    position((dialogWidth - closeButtonWidth) / 2, 75.0)

                    roundRect(Size(closeButtonWidth, closeButtonHeight), RectCorners(12), Colorization.menuBorder)
                    roundRect(
                        Size(closeButtonWidth - borderThickness, closeButtonHeight - borderThickness),
                        RectCorners(10),
                        Colorization.menuButton
                    ) {
                        position(borderThickness / 2, borderThickness / 2)
                    }

                    localizedText(
                        { Strings.close },
                        UI.BUTTON_TEXT_SIZE,
                        Colorization.text,
                        alignment = TextAlignment.MIDDLE_CENTER
                    ) {
                        position(closeButtonWidth / 2, closeButtonHeight / 2 + 2)
                    }

                    val closeDialogAction = {
                        dialogOverlay.removeFromParent()
                    }

                    uiButton {
                        size = parent!!.size
                        alpha = 0.0
                    }.clickedByMouseOrProjection(closeDialogAction)
                }
            }
        }
    }

    private companion object {
        const val MAX_DISPLAYED_WORLD_ID_LENGTH = 46
    }
}
