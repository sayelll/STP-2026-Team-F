package scenes

import korlibs.image.color.RGBA
import korlibs.image.text.TextAlignment
import korlibs.korge.scene.Scene
import korlibs.korge.ui.uiButton
import korlibs.korge.ui.uiContainer
import korlibs.korge.view.Container
import korlibs.korge.view.SContainer
import korlibs.korge.view.align.centerXOnStage
import korlibs.korge.view.align.centerYOnStage
import korlibs.korge.view.position
import korlibs.korge.view.roundRect
import korlibs.math.geom.RectCorners
import korlibs.math.geom.Size
import kotlinx.coroutines.launch
import service.server.ServerConnectionClient
import service.server.ServerConnectionService
import service.server.WorldProperties
import utils.ColorMode
import utils.Colorization
import utils.Colorization.currentColorMode
import utils.Constants
import utils.Constants.onlinePlay
import utils.Strings
import utils.UI
import utils.clickedByMouseOrProjection
import utils.localizedText
import utils.renderButton
import utils.renderPopup
import utils.renderServerFieldMatrix

class OnlineConnectionModeScene : Scene() {
    override suspend fun SContainer.sceneMain() {
        val serverClient = ServerConnectionService.client ?: return

        uiContainer {
            scale = UI.SCALE

            renderPanel(700.0, 430.0)

            localizedText({ Strings.onlineSelectionTitle }, 26, Colorization.text, alignment = TextAlignment.MIDDLE_CENTER) {
                centerXOnStage()
                y = 130.0
            }

            var columns = 2
            var rows = 2
            val createControls = uiContainer {
                position(570.0, 285.0)
            }

            fun renderDimensionControls() {
                createControls.removeChildren()
                createControls.dimensionStepper({ Strings.onlineColumns }, columns, 0.0) { next ->
                    columns = next
                    renderDimensionControls()
                }
                createControls.dimensionStepper({ Strings.onlineRows }, rows, 105.0) { next ->
                    rows = next
                    renderDimensionControls()
                }
            }
            renderDimensionControls()

            // Opens the join flow where an existing world can be selected.
            actionButton({ Strings.onlineJoin }, 270.0, 205.0) {
                launch {
                    sceneContainer.changeTo { JoinWorldFieldSelectionScene() }
                }
            }

            // Creates a new world with the selected dimensions and opens its field selection.
            actionButton({ Strings.onlineCreate }, 570.0, 205.0) {
                launch {
                    if (columns !in 2..10 || rows !in 2..10) {
                        renderPopup(
                            titleProvider = { Strings.onlineInvalidWorldSizeTitle },
                            messageProvider = { Strings.onlineInvalidWorldSizeMessage },
                            primaryButtonProvider = { Strings.ok }
                        )
                        return@launch
                    }

                    try {
                        val worldId = serverClient.createWorld(columns = columns, rows = rows)
                        serverClient.prepareCreatedWorld(worldId, columns, rows)
                        sceneContainer.changeTo { CreateWorldFieldSelectionScene(worldId) }
                    } catch (cause: Throwable) {
                        renderPopup(
                            titleProvider = { Strings.onlineCreateFailedTitle },
                            messageProvider = { cause.message ?: Strings.onlineCreateFailedMessage },
                            primaryButtonProvider = { Strings.ok }
                        )
                    }
                }
            }
        }
    }
}

class CreateWorldFieldSelectionScene(
    private val worldId: String
) : Scene() {
    override suspend fun SContainer.sceneMain() {
        val serverClient = ServerConnectionService.client ?: return
        renderFieldSelectionScene(
            serverClient = serverClient,
            titleProvider = { Strings.onlineCreatedWorldTitle(worldId) },
            launchAction = { action -> launch { action() } },
            onConnected = {
                sceneContainer.changeTo { LevelOverviewScene(Constants.playableLevels.loadLevels(), true) }
            }
        )
    }
}

class JoinWorldFieldSelectionScene : Scene() {
    override suspend fun SContainer.sceneMain() {
        val serverClient = ServerConnectionService.client ?: return
        var worlds = emptyList<WorldProperties>()
        var selectedWorld: WorldProperties? = null
        var selectedFieldId: String? = null
        var inlineError: String? = null
        var worldPage = 0

        uiContainer {
            scale = UI.SCALE
            val root = this

            suspend fun selectWorld(world: WorldProperties) {
                selectedWorld = world
                serverClient.prepareExistingWorld(world)
                selectedFieldId = serverClient.firstSelectableFieldId()
                inlineError = null
            }

            try {
                worlds = serverClient.loadWorlds()
                worlds.firstOrNull()?.let { selectWorld(it) }
            } catch (cause: Throwable) {
                renderPopup(
                    titleProvider = { Strings.onlineWorldsLoadFailedTitle },
                    messageProvider = { cause.message ?: Strings.onlineServerErrorFallback },
                    primaryButtonProvider = { Strings.ok }
                )
            }

            fun render() {
                root.removeChildren()
                renderPanel(920.0, 470.0)

                val verticalOffset = 24.0
                val worldsPerPage = 5
                val maxWorldPage = maxOf(0, (worlds.size - 1) / worldsPerPage)
                worldPage = worldPage.coerceIn(0, maxWorldPage)
                val listX = 150.0
                val listWidth = 440.0
                val listButtonHeight = 38.0
                val matrixX = 655.0
                val matrixY = 165.0 + verticalOffset
                val matrixWidth = 300.0
                val matrixHeight = 205.0

                localizedText({ Strings.onlineJoin }, 26, Colorization.text, alignment = TextAlignment.MIDDLE_CENTER) {
                    centerXOnStage()
                    y = 85.0 + verticalOffset
                }

                localizedText({ Strings.onlineWorldLabel }, 20, Colorization.text, alignment = TextAlignment.MIDDLE_LEFT) {
                    position(listX, 135.0 + verticalOffset)
                }

                worlds
                    .drop(worldPage * worldsPerPage)
                    .take(worldsPerPage)
                    .forEachIndexed { index, world ->
                    val isSelectedWorld = world.worldId == selectedWorld?.worldId

                    // Selects one world from the paginated world list and reloads its fields.
                    actionButton(
                        { world.worldId },
                        listX,
                        165.0 + verticalOffset + index * 42.0,
                        listWidth,
                        listButtonHeight,
                        color = Colorization.buttonBackground,
                        textColor = if (isSelectedWorld) Colorization.configButtonText else Colorization.buttonText,
                        borderColor = if (isSelectedWorld) Colorization.menuButton else Colorization.buttonBackground,
                        darkModeInnerColor = if (isSelectedWorld) Colorization.buttonBackground else Colorization.menuButton,
                        alphaVal = if (isSelectedWorld || currentColorMode == ColorMode.DARK) 1.0 else UI.BUTTON_ALPHA
                    ) {
                        launch {
                            try {
                                selectWorld(world)
                            } catch (cause: Throwable) {
                                inlineError = Strings.onlineFieldsLoadFailed
                                renderPopup(
                                    titleProvider = { Strings.onlineFieldsLoadFailed },
                                    messageProvider = { cause.message ?: Strings.onlineServerErrorFallback },
                                    primaryButtonProvider = { Strings.ok }
                                )
                            }
                            render()
                        }
                    }
                }

                if (worlds.size > worldsPerPage) {
                    // Shows the previous page of available worlds.
                    actionButton(
                        { Strings.previousPage },
                        listX,
                        392.0 + verticalOffset,
                        160.0,
                        40.0,
                        enabled = worldPage > 0
                    ) {
                        worldPage--
                        render()
                    }

                    // Shows the next page of available worlds.
                    actionButton(
                        { Strings.nextPage },
                        listX + 170.0,
                        392.0 + verticalOffset,
                        160.0,
                        40.0,
                        enabled = worldPage < maxWorldPage
                    ) {
                        worldPage++
                        render()
                    }
                }

                if (selectedWorld != null) {
                    uiContainer {
                        size = Size(matrixWidth, matrixHeight)
                        position(matrixX, matrixY)
                        renderServerFieldMatrix(
                            serverClient = serverClient,
                            selectedFieldId = selectedFieldId,
                            width = matrixWidth,
                            height = matrixHeight
                        ) { fieldId ->
                            selectedFieldId = fieldId
                            inlineError = null
                            render()
                        }
                    }

                    localizedText({ inlineError ?: "" }, 18, Colorization.warning, alignment = TextAlignment.MIDDLE_CENTER) {
                        position(matrixX + matrixWidth / 2.0, matrixY + matrixHeight + 28.0)
                    }

                    // Confirms the locally selected field and performs the final FIELD_CONNECT.
                    actionButton(
                        { Strings.onlineContinue },
                        matrixX + (matrixWidth - UI.BUTTON_WIDTH) / 2.0,
                        matrixY + matrixHeight + 60.0,
                        enabled = selectedFieldId != null
                    ) {
                        launch {
                            val result = continueWithSelectedField(serverClient, selectedFieldId) {
                                sceneContainer.changeTo { LevelOverviewScene(Constants.playableLevels.loadLevels(), true) }
                            }
                            selectedFieldId = result.selectedFieldId
                            inlineError = result.inlineError
                            render()
                        }
                    }
                } else {
                    localizedText({ Strings.onlineNoWorldsAvailable }, 20, Colorization.text, alignment = TextAlignment.MIDDLE_CENTER) {
                        position(matrixX + matrixWidth / 2.0, matrixY + 95.0)
                    }
                }
            }

            render()
        }
    }
}

private fun Container.renderFieldSelectionScene(
    serverClient: ServerConnectionClient,
    titleProvider: () -> String,
    launchAction: (suspend () -> Unit) -> Unit,
    onConnected: suspend () -> Unit
) {
    var selectedFieldId: String? = serverClient.firstSelectableFieldId()
    var inlineError: String? = null

    uiContainer {
        scale = UI.SCALE
        val root = this

        fun render() {
            root.removeChildren()
            renderPanel(760.0, 470.0)
            localizedText(titleProvider, 24, Colorization.text, alignment = TextAlignment.MIDDLE_CENTER) {
                centerXOnStage()
                y = 125.0
            }
            renderFieldSelectionContent(
                serverClient = serverClient,
                selectedFieldId = selectedFieldId,
                inlineError = inlineError,
                matrixY = 145.0,
                onSelected = {
                    selectedFieldId = it
                    inlineError = null
                    render()
                },
                onContinue = {
                    launchAction {
                        val result = continueWithSelectedField(serverClient, selectedFieldId, onConnected)
                        selectedFieldId = result.selectedFieldId
                        inlineError = result.inlineError
                        render()
                    }
                }
            )
        }

        render()
    }
}

private fun Container.renderFieldSelectionContent(
    serverClient: ServerConnectionClient,
    selectedFieldId: String?,
    inlineError: String?,
    matrixY: Double,
    onSelected: (String) -> Unit,
    onContinue: () -> Unit
) {
    val matrixWidth = 360.0
    val matrixHeight = 210.0
    uiContainer {
        size = Size(matrixWidth, matrixHeight)
        position((UI.WINDOW_WIDTH - matrixWidth) / 2.0, matrixY)
        renderServerFieldMatrix(
            serverClient = serverClient,
            selectedFieldId = selectedFieldId,
            width = matrixWidth,
            height = matrixHeight,
            onFieldSelected = onSelected
        )
    }

    localizedText({ inlineError ?: "" }, 18, Colorization.warning, alignment = TextAlignment.MIDDLE_CENTER) {
        centerXOnStage()
        y = matrixY + matrixHeight + 28.0
    }

    // Confirms the locally selected field and performs the final FIELD_CONNECT.
    actionButton(
        { Strings.onlineContinue },
        (UI.WINDOW_WIDTH - UI.BUTTON_WIDTH) / 2.0,
        matrixY + matrixHeight + 60.0,
        enabled = selectedFieldId != null,
        action = onContinue
    )
}

private data class ContinueResult(
    val selectedFieldId: String?,
    val inlineError: String?
)

private suspend fun Container.continueWithSelectedField(
    serverClient: ServerConnectionClient,
    selectedFieldId: String?,
    onConnected: suspend () -> Unit
): ContinueResult {
    if (selectedFieldId == null) {
        return ContinueResult(null, Strings.onlineNoFreeField)
    }

    val updatedFields = try {
        serverClient.refreshWorldFields()
    } catch (cause: Throwable) {
        renderPopup(
            titleProvider = { Strings.onlineFieldsRefreshFailedTitle },
            messageProvider = { cause.message ?: Strings.onlineServerErrorFallback },
            primaryButtonProvider = { Strings.ok }
        )
        return ContinueResult(serverClient.firstSelectableFieldId(), null)
    }

    val selectedFieldStillFree = updatedFields.any { field ->
        field.fieldId == selectedFieldId && serverClient.isSelectableField(field)
    }
    if (!selectedFieldStillFree) {
        return ContinueResult(
            selectedFieldId = serverClient.firstSelectableFieldId(),
            inlineError = Strings.onlineFieldOccupiedInline
        )
    }

    return try {
        serverClient.connectToField(selectedFieldId)
        onlinePlay = true
        onConnected()
        ContinueResult(selectedFieldId, null)
    } catch (cause: Throwable) {
        renderPopup(
            titleProvider = { Strings.onlineWebSocketFailedTitle },
            messageProvider = { cause.message ?: Strings.onlineFieldConnectFailedMessage },
            primaryButtonProvider = { Strings.ok }
        )
        runCatching { serverClient.refreshWorldFields() }
        ContinueResult(serverClient.firstSelectableFieldId(), null)
    }
}

private fun ServerConnectionClient.firstSelectableFieldId(): String? =
    getWorldFields().firstOrNull { field -> isSelectableField(field) }?.fieldId

private fun Container.renderPanel(width: Double, height: Double) {
    roundRect(Size(width, height), RectCorners(20), Colorization.menuBorder) {
        centerXOnStage()
        centerYOnStage()
    }
    roundRect(Size(width - 4, height - 4), RectCorners(18), Colorization.menuButton) {
        centerXOnStage()
        centerYOnStage()
    }
}

private fun Container.actionButton(
    textProvider: () -> String,
    x: Double,
    y: Double,
    width: Double = UI.BUTTON_WIDTH,
    height: Double = UI.BUTTON_HEIGHT,
    enabled: Boolean = true,
    color: RGBA = Colorization.buttonBackground,
    textColor: RGBA = Colorization.buttonText,
    borderColor: RGBA = color,
    darkModeInnerColor: RGBA = Colorization.menuButton,
    alphaVal: Double = if (enabled && currentColorMode == ColorMode.DARK) 1.0 else UI.BUTTON_ALPHA,
    action: () -> Unit
) {
    uiContainer {
        size = Size(width, height)
        position(x, y)
        renderButton(
            width = width,
            height = height,
            textProvider = textProvider,
            color = color,
            textColor = textColor,
            borderColor = borderColor,
            darkModeInnerColor = darkModeInnerColor,
            alphaVal = alphaVal,
            interactable = false
        )
        if (enabled) {
            uiButton {
                size = parent!!.size
                if (UI.HIDE_BUTTONS) alpha = 0.0
            }.clickedByMouseOrProjection(action)
        }
    }
}

private fun Container.dimensionStepper(
    labelProvider: () -> String,
    value: Int,
    y: Double,
    onValueChanged: (Int) -> Unit
) {
    val controlWidth = UI.BUTTON_WIDTH
    val adjustmentButtonWidth = Constants.ADJUSTMENT_BUTTON_WIDTH
    val buttonSpacing = Constants.ADJUSTMENT_BUTTON_SPACING
    val valueWidth = controlWidth - 2 * adjustmentButtonWidth - 2 * buttonSpacing
    val controlX = 0.0

    localizedText(labelProvider, 20, Colorization.text, alignment = TextAlignment.MIDDLE_CENTER) {
        position(controlX + controlWidth / 2.0, y + 2.0)
    }

    // - Button for row / column
    uiContainer {
        size = Size(adjustmentButtonWidth, UI.BUTTON_HEIGHT)
        position(controlX, y + 18.0)

        renderButton(
            width = adjustmentButtonWidth,
            textProvider = { "-" },
            alphaVal = if (currentColorMode == ColorMode.DARK) 1.0 else UI.BUTTON_ALPHA,
            interactable = false
        )

        // 2 is the lower limit for rows / columns
        val decreaseValueAction = {
            if (value > 2) {
                onValueChanged((value - 1).coerceIn(2, 10))
            }
        }

        uiButton {
            size = parent!!.size
            if (UI.HIDE_BUTTONS) {
                alpha = 0.0
            }
        }.clickedByMouseOrProjection(decreaseValueAction)
    }

    // Value for row / column
    renderButton(
        width = valueWidth,
        textProvider = { value.toString() },
        alphaVal = if (currentColorMode == ColorMode.DARK) 1.0 else UI.BUTTON_ALPHA,
        interactable = false
    ).position(
        controlX + adjustmentButtonWidth + buttonSpacing,
        y + 18.0
    )

    // + Button for row / column
    uiContainer {
        size = Size(adjustmentButtonWidth, UI.BUTTON_HEIGHT)
        position(controlX + controlWidth - adjustmentButtonWidth, y + 18.0)

        renderButton(
            width = adjustmentButtonWidth,
            textProvider = { "+" },
            alphaVal = if (currentColorMode == ColorMode.DARK) 1.0 else UI.BUTTON_ALPHA,
            interactable = false
        )

        // 10 is the upper limit for rows / columns
        val increaseValueAction = {
            if (value < 10) {
                onValueChanged((value + 1).coerceIn(2, 10))
            }
        }

        uiButton {
            size = parent!!.size
            if (UI.HIDE_BUTTONS) {
                alpha = 0.0
            }
        }.clickedByMouseOrProjection(increaseValueAction)
    }
}
