package scenes

import service.renderer.VehicleBitmapCache
import service.SimulationController
import service.server.ServerConnectionClient
import service.server.ServerConnectionService
import service.server.ServerTransitionDetectionCoordinator
import korlibs.image.color.Colors
import korlibs.image.color.RGBA
import korlibs.image.format.readBitmap
import korlibs.image.text.TextAlignment
import korlibs.io.file.std.resourcesVfs
import korlibs.korge.scene.Scene
import korlibs.korge.ui.uiButton
import korlibs.korge.ui.uiContainer
import korlibs.korge.view.Container
import korlibs.korge.view.SContainer
import korlibs.korge.view.roundRect
import korlibs.korge.view.image
import korlibs.korge.view.position
import korlibs.korge.view.Text
import korlibs.korge.view.text
import korlibs.math.geom.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import service.LevelLoading
import utils.UI
import utils.Strings
import utils.localizedText
import utils.renderButton
import model.*
import model.Point
import service.camera.SharedCameraService
import service.camera.RoadDetectionController
import service.renderer.SimulationWeather
import service.camera.ProjectionButtonRegistry
import service.camera.ProjectionInputController
import service.renderer.drawGraphToBitmap
import service.renderer.createTableScreenTransform
import service.renderer.extendRoadDeadEndsToLevelEndpoints
import utils.Constants
import utils.PerformanceLog
import service.renderer.startLevel
import service.renderer.sinkDirectionDegrees
import service.renderer.refreshConnectionWarnings
import service.renderer.refreshTransitionPoints
import utils.ColorMode
import utils.Colorization
import utils.Colorization.currentColorMode
import utils.clickedByMouseOrProjection
import utils.UI.DARK_MODE_BUTTON_BORDER
import utils.UI.SQUARE_OFFSET
import kotlin.collections.zipWithNext

private fun Graph.hasRoads(): Boolean {
    return getEdges().isNotEmpty()
}

// This is the main screen where the building phase and simulation will take place
class RoadViewScene(
    private var graph: Graph? = null,
    private val level: Level
) : Scene() {
    private var transitionListenerClient: ServerConnectionClient? = null

    private val cameraRoadDetectionService =
        SharedCameraService.cameraRoadDetectionService         // Service for the Road Detection with a camera
    private val roadDetectionController =
        RoadDetectionController(cameraRoadDetectionService)        // Controller for the Road Detection Service

    /**
     * stops the controller, when this Scene is destroyed
     */
    override suspend fun sceneAfterDestroy() {
        roadDetectionController.stop()
        clearTransitionAddedListener()
    }

    /**
     * stops the controller, when the scene is changed.
     */
    override suspend fun sceneBeforeLeaving() {
        roadDetectionController.stop()
        clearTransitionAddedListener()
    }

    /**
     * Builds the complete UI, the road view, and the control elements of the scene.
     */
    override suspend fun SContainer.sceneMain() {
        val sceneStart = System.nanoTime()
        ProjectionButtonRegistry.clear()
        ProjectionInputController.start(this)
        Colorization.simulationRoadColorsActive = false

        val vehicleBitmaps = VehicleBitmapCache.load()

        // Starts graph logic, including drawing sinks, sources and the graph
        // First attempt: use the graph passed directly to RoadViewScene.
        val initialGraph = graph
        // If not : Take the graph from the level, but only if it has roads/edges.
            ?: level.getRoadNetwork().getGraph()?.takeIf { it.hasRoads() }
            // if not, Create an empty graph.
            ?: Graph()
        // This is important for saving later. The scene itself also stores this graph.
        if (initialGraph.hasRoads()) {
            level.attachGraph(initialGraph)
            this@RoadViewScene.graph = initialGraph
        }
        val graphVals = PerformanceLog.measure("RoadViewScene.startLevel call") {
            startLevel(level, initialGraph, vehicleBitmaps)
        }
        var transform = graphVals.transform
        var activeGraph = graphVals.graph
        var graphSources = graphVals.graphSources
        var sink = graphVals.graphSinks
        val weatherLayer = graphVals.weatherLayer
        val simulationLayer = graphVals.simulationLayer
        val transitionLayer = graphVals.transitionLayer
        val drawContainers = graphVals.conts
        val warningLayer = graphVals.warningLayer
        val roadNetworkLayer = graphVals.roadNetworkLayer
        val levelSources = level.getSources()

        fun visibleTransitionsForConnectedField(): List<Transition> {
            val fieldId = transitionListenerClient
                ?.getConnectedFieldId()
                ?.takeIf { it.isNotBlank() }
                ?: return level.getTransitions()

            return level.getTransitions().filter { transition ->
                transition.fromField == fieldId || transition.toField == fieldId
            }
        }

        fun refreshVisibleTransitions() {
            transitionLayer.refreshTransitionPoints(
                transitions = visibleTransitionsForConnectedField(),
                transform = transform
            )
        }

        val serverTransitionCoordinator = ServerConnectionService.activeOnlineClient()?.let { client ->
            client.setLevel(level)
            transitionListenerClient = client
            client.setTransitionAddedListener { serverTransition ->
                val connectedFieldId = client.getConnectedFieldId()
                    ?.takeIf { it.isNotBlank() }
                    ?: return@setTransitionAddedListener
                if (
                    serverTransition.fromFieldId != connectedFieldId &&
                    serverTransition.toFieldId != connectedFieldId
                ) {
                    return@setTransitionAddedListener
                }

                withContext(Dispatchers.Main) {
                    refreshVisibleTransitions()
                    activeGraph.orientEdgesFromSources(
                        graphSources,
                        sink,
                        level.getTransitions()
                    )
                }
            }
            refreshVisibleTransitions()
            ServerTransitionDetectionCoordinator(client)
        }

        val xDist = Constants.ROAD_VIEW_EDGE_DISTANCE            // Distance from the edges of the screen on the x-Axis
        val extenderWidth = Constants.ROAD_VIEW_EXTENDER_WIDTH   // Width of the +/- button
        var simulationController: SimulationController? =
            null   // Initiate but don't yet start the Simulation Controller
        var simulationRunning = false
        var simulationStartInProgress = false
        var sceneNavigationInProgress = false
        var roadDetectionRunning = false
        val simulationWeather = SimulationWeather(weatherLayer)

        fun navigateOnce(action: suspend () -> Unit) {
            if (sceneNavigationInProgress) return
            sceneNavigationInProgress = true
            launch {
                try {
                    action()
                } finally {
                    sceneNavigationInProgress = false
                }
            }
        }

        //var symbol = text("")

        val simulationResultText = text("", color = Colorization.buttonText) {
            position(40.0, 120.0)
            textSize = 24.0
            visible = false
        }
        val roadDetectionStatusText = text("", color = Colors.WHITE) {
            position(40.0, 170.0)
            textSize = 20.0
            visible = false
        }

        fun showRoadDetectionStatus(message: String?, color: RGBA = Colors.WHITE) {
            if (message.isNullOrBlank()) {
                roadDetectionStatusText.visible = false
                return
            }

            roadDetectionStatusText.text = message
            roadDetectionStatusText.color = color
            roadDetectionStatusText.visible = true
        }

        fun refreshWeatherVisualization() {
            simulationWeather.applyCurrentWeather()
        }

        fun reloadRoadNetwork(detectedGraph: Graph) {
            if (simulationRunning) {
                println(Strings.simulationAlreadyRunning)
                return
            }

            Colorization.simulationRoadColorsActive = false
            transform = createTableScreenTransform(UI.WINDOW_WIDTH, UI.WINDOW_HEIGHT)

            /*
 * Reposition transition markers whenever the graph transform changes.
 */
            transitionLayer.refreshTransitionPoints(
                transitions = visibleTransitionsForConnectedField(),
                transform = transform
            )
            extendRoadDeadEndsToLevelEndpoints(level, detectedGraph, transform)
            graphSources = level.getSources().map { source ->
                Source(
                    x = transform.graphX(source.getScreenX()),
                    y = transform.graphY(source.getScreenY()),
                    elevation = source.getElevation(),
                    direction = source.getDirection(),
                    spawnCount = source.getSpawnCount(),
                    vehicleSpawnQueue = source.getVehicleSpawnQueue().toMutableList(),
                    graph = Graph(),
                    screenX = source.getScreenX(),
                    screenY = source.getScreenY()
                )
            }
            sink = level.getSinks().map { levelSink ->
                Sink(
                    x = transform.graphX(levelSink.getScreenX()),
                    y = transform.graphY(levelSink.getScreenY()),
                    elevation = levelSink.getElevation(),
                    color = levelSink.getColor(),
                    receivedCount = levelSink.getReceivedCount(),
                    graph = Graph(),
                    screenX = levelSink.getScreenX(),
                    screenY = levelSink.getScreenY()
                )
            }

            if (detectedGraph.getEdges().isNotEmpty()) {
                detectedGraph.orientEdgesFromSources(
                    graphSources,
                    sink,
                    level.getTransitions()
                )
            }

            launch {
                val roadBitmap = withContext(Dispatchers.Default) {
                    drawGraphToBitmap(detectedGraph, UI.WINDOW_WIDTH, UI.WINDOW_HEIGHT, transform)
                }
                if (simulationRunning) return@launch

                roadNetworkLayer.removeChildren()
                roadNetworkLayer.image(roadBitmap)

                // Only replace the Level state after the redraw above has completed successfully.
                level.attachGraph(detectedGraph)
                activeGraph = detectedGraph
                this@RoadViewScene.graph = detectedGraph
                serverTransitionCoordinator?.let { coordinator ->
                    launch {
                        runCatching {
                            coordinator.synchronizeNewTransitions(
                                graph = detectedGraph,
                                sources = graphSources,
                                sinks = sink
                            )
                        }.onSuccess {
                            val transitions = level.getTransitions()

                            detectedGraph.orientEdgesFromSources(
                                graphSources,
                                sink,
                                transitions
                            )

                            transitionLayer.refreshTransitionPoints(
                                transitions = visibleTransitionsForConnectedField(),
                                transform = transform
                            )
                        }.onFailure { cause ->
                            println("Transition synchronization failed: ${cause.message}")
                        }
                    }
                }
                simulationResultText.visible = false
                roadDetectionStatusText.visible = false
            }
        }

        refreshWeatherVisualization()

        var warningEntries: List<Pair<RoadViewWarning, Int>> = emptyList()
        var warningOverlay: Container? = null
        var warningErrorText: Text? = null
        var warningBgRect: Container? = null

        fun formatWarningText(entries: List<Pair<RoadViewWarning, Int>>): String {
            return entries.joinToString("\n") { (warning, count) ->
                val label = warning.localizedLabel()
                if (count > 1) "$label ($count)" else label
            }
        }

        val roadViewScene = this

        // Extendable buttons via logic below
        val extension = uiContainer extensionControls@{
            this.visible = false
            this.mouseEnabled = false
            this.scale = UI.SCALE
            val buttonDist = Constants.ROAD_VIEW_BUTTON_DISTANCE
            val detectionButtonGap = 12.0
            val simulationButtonY = UI.Y_POS
            val cameraDetectionButtonY = simulationButtonY - UI.BUTTON_HEIGHT - detectionButtonGap

            // Button to reload the RoadNetwork from one camera snapshot
            uiContainer {
                size = UI.DEFAULT_BUTTON_SIZE
                position(xDist, cameraDetectionButtonY)

                // Button visuals
                renderButton(
                    textProvider = { Strings.startCameraDetection },
                    alphaVal = if (currentColorMode == ColorMode.DARK) 1.0 else UI.BUTTON_ALPHA
                )

                // Button logic
                val startCameraDetectionAction = {
                    when {
                        simulationRunning -> println(Strings.simulationAlreadyRunning)
                        roadDetectionRunning -> println(Strings.roadDetectionRunning)
                        else -> {
                            warningLayer.removeChildren()
                            warningOverlay?.visible = false
                            warningErrorText?.text = ""
                            warningEntries = emptyList()
                            showRoadDetectionStatus("${Strings.startCameraDetection} ...")
                            roadDetectionRunning = true
                            this@extensionControls.visible = false
                            this@extensionControls.mouseEnabled = false

                            roadDetectionController.start(roadViewScene) { graph -> reloadRoadNetwork(graph) }
                        }
                    }
                }

                uiButton {
                    size = parent?.size!!
                    if (UI.HIDE_BUTTONS) {
                        this.alpha = 0.0
                    }
                }.clickedByMouseOrProjection(startCameraDetectionAction)
            }

            // Button to start the Simulation
            uiContainer {
                size = UI.DEFAULT_BUTTON_SIZE
                position(xDist, UI.Y_POS)

                // Error message that shows up when the sim button is pressed but getBestPath doesn't find a path
                val notice = localizedText(
                    { Strings.unreachableEndpoints },
                    UI.BUTTON_TEXT_SIZE - 2,
                    Colorization.warning,
                    alignment = TextAlignment.TOP_LEFT
                ) {
                    x = 0.0
                    y = -40.0
                    visible = false
                }

                fun simulationStartNotice(visible: Boolean) {
                    notice.visible = visible
                }

                // Button visuals
                renderButton(
                    textProvider = { Strings.startSimulation },
                    alphaVal = if (currentColorMode == ColorMode.DARK) 1.0 else UI.BUTTON_ALPHA
                )

                data class SimulationStartPreflight(
                    val graph: Graph,
                    val graphSources: List<Source>,
                    val graphSinks: List<Sink>,
                    val errors: List<RoadViewWarning>,
                    val sourcePathsByColor: Map<Source, Map<String, List<Point>>>,
                    val hasUnreachablePath: Boolean
                )

                fun startSimulationAction() {
                    if (simulationRunning || simulationStartInProgress) {
                        println(Strings.simulationAlreadyRunning)
                        return
                    }
                    simulationStartInProgress = true
                    roadDetectionRunning = false
                    roadDetectionController.stop()
                    val extensionContainer = this.parent
                    if (activeGraph.getEdges().isEmpty()) {
                        println(Strings.noRoadNetworkLoaded)
                        simulationStartInProgress = false
                        return
                    }

                    launch {
                        try {
                            val graphForStart = activeGraph
                            val graphSourcesForStart = graphSources.toList()
                            val graphSinksForStart = sink.toList()
                            val transitionsForStart = level.getTransitions()
                            val maxEndpointDistance = transform.graphDistance(
                                Constants.ROAD_VIEW_ENDPOINT_ALIGNMENT_SCREEN_DISTANCE
                            )
                            val maxEndpointAngleDifference =
                                Constants.ROAD_VIEW_ENDPOINT_ALIGNMENT_MAX_ANGLE_DEGREES

                            val preflight = PerformanceLog.measureSuspend("RoadViewScene.startSimulation.preflight") {
                                withContext(Dispatchers.Default) {
                                    val errors = mutableListOf<RoadViewWarning>()

                                if (graphForStart.hasInvalidTransitionConnection(transitionsForStart)) {
                                    errors.add(RoadViewWarning.INVALID_TRANSITION_CONNECTION)
                                }

                                val (unconnectedSources, unreachableSinks) =
                                    graphForStart.getUnconnectedEndpoints(
                                        sources = graphSourcesForStart,
                                        sinks = graphSinksForStart,
                                        transitions = transitionsForStart
                                    )
                                unconnectedSources.forEach { _ ->
                                    errors.add(RoadViewWarning.UNCONNECTED_SOURCE)
                                }
                                unreachableSinks.forEach { _ ->
                                    errors.add(RoadViewWarning.UNCONNECTED_SINK)
                                }

                                graphForStart.getOpenRoads(
                                    graphSourcesForStart,
                                    graphSinksForStart,
                                    maxEndpointDistance
                                ).forEach { _ ->
                                    errors.add(RoadViewWarning.OPEN_ROAD)
                                }

                                graphSourcesForStart.forEach { source ->
                                    if (!graphForStart.isEndpointCloseToRoadAndAligned(
                                            endpoint = source,
                                            directionDegrees = source.getDirection(),
                                            maxDistance = maxEndpointDistance,
                                            maxAngleDifferenceDegrees = maxEndpointAngleDifference
                                        )
                                    ) {
                                        errors.add(RoadViewWarning.INVALID_SOURCE_POSITION)
                                    }
                                }
                                graphSinksForStart.forEach { graphSink ->
                                    if (!graphForStart.isEndpointCloseToRoadAndAligned(
                                            endpoint = graphSink,
                                            directionDegrees = sinkDirectionDegrees(graphSink),
                                            maxDistance = maxEndpointDistance,
                                            maxAngleDifferenceDegrees = maxEndpointAngleDifference
                                        )
                                    ) {
                                        errors.add(RoadViewWarning.INVALID_SINK_POSITION)
                                    }
                                }

                                val sinksByColor = graphSinksForStart.groupBy { it.getColor() }
                                val sourcePathsByColor: Map<Source, Map<String, List<Point>>> =
                                    levelSources.zip(graphSourcesForStart).associate { (levelSource, graphSource) ->
                                        val pathsByColor = levelSource.getVehicleSpawnQueue()
                                            .map { it.getColor() }
                                            .distinct()
                                            .associateWith { color ->
                                                graphForStart.getBestPath(
                                                    source = graphSource,
                                                    sinks = sinksByColor[color].orEmpty(),
                                                    transitions = transitionsForStart
                                                )
                                            }
                                        levelSource to pathsByColor
                                    }

                                    SimulationStartPreflight(
                                        graph = graphForStart,
                                        graphSources = graphSourcesForStart,
                                        graphSinks = graphSinksForStart,
                                        errors = errors,
                                        sourcePathsByColor = sourcePathsByColor,
                                        hasUnreachablePath = sourcePathsByColor.values.any { pathsByColor ->
                                            pathsByColor.values.any { path -> path.isEmpty() }
                                        }
                                    )
                                }
                            }

                            if (activeGraph !== preflight.graph) {
                                println("Road network changed while simulation start was preparing.")
                                return@launch
                            }

                            warningLayer.refreshConnectionWarnings(
                                graphSources = preflight.graphSources,
                                graphSinks = preflight.graphSinks,
                                transitions = transitionsForStart,
                                graph = preflight.graph,
                                transform = transform
                            )

                            if (preflight.errors.isNotEmpty()) {
                                val deduplicatedErrors = preflight.errors
                                    .groupBy { it }
                                    .map { (warning, occurrences) ->
                                        warning to occurrences.size
                                }
                                val lineHeight = 22.0
                                val padding = 10.0
                                val totalLines = deduplicatedErrors.sumOf { (warning, _) ->
                                    warning.localizedLabel().count { it == '\n' } + 1
                                }
                                warningBgRect!!.height = totalLines * lineHeight + padding * 2
                                warningEntries = deduplicatedErrors
                                warningErrorText!!.text = formatWarningText(deduplicatedErrors)
                                warningOverlay!!.visible = true
                                return@launch
                            }

                            warningOverlay!!.visible = false

                            if (preflight.hasUnreachablePath) {
                                simulationStartNotice(true)
                                return@launch
                            }

                            if (Constants.onlinePlay) {
                                val serverConnection = ServerConnectionService.activeOnlineClient()
                                if (serverConnection == null) {
                                    println("Server connection has not been initialized or is not active.")
                                    return@launch
                                }

                                val fieldId = serverConnection.getConnectedFieldId()
                                if (fieldId.isNullOrBlank()) {
                                    println("Server connection does not have an assigned field.")
                                    return@launch
                                }

                                println("Registered server field $fieldId")
                            }

                            // Retracts the extension until the Simulation is finished
                            extensionContainer?.visible = false
                            extensionContainer?.mouseEnabled = false

                            val simulationRoadBitmap =
                                PerformanceLog.measureSuspend("RoadViewScene.startSimulation.drawSimulationRoadBitmap") {
                                    withContext(Dispatchers.Default) {
                                        drawGraphToBitmap(
                                            activeGraph,
                                            UI.WINDOW_WIDTH,
                                            UI.WINDOW_HEIGHT,
                                            transform
                                        )
                                    }
                            }

                            simulationRunning = true
                            Colorization.simulationRoadColorsActive = true
                            roadNetworkLayer.removeChildren()
                            roadNetworkLayer.image(simulationRoadBitmap)
                            simulationResultText.visible = false
                            simulationStartNotice(false)
                            drawContainers.forEach { drawContainer ->
                                drawContainer.configWindows.forEach { configWindow ->
                                    configWindow.visible = false
                                }
                            }

                            // simulate vehicle on the simulation layer
                            fun pathWeight(path: List<Point>): Double {
                                return path.zipWithNext().sumOf { (a, b) ->
                                    activeGraph.getEdges()
                                        .first { it.getStartPoint() === a && it.getEndPoint() === b }
                                        .getWeight()
                                }
                            }
                            preflight.sourcePathsByColor.values.flatMap { it.values }.forEach { path ->
                                if (Constants.DEBUG_SIMULATION) {
                                    println("path weight: ${pathWeight(path)}")
                                }
                            }

                            val graphSourcesByLevelSource = levelSources.zip(preflight.graphSources).toMap()

                            simulationController?.stopSimulation()
                            simulationController = SimulationController(
                                level = level,
                                simulationLayer = simulationLayer,
                                transform = transform,
                                visualGraph = activeGraph,
                                sourcePathsByColor = preflight.sourcePathsByColor,
                                graphSourcesByLevelSource = graphSourcesByLevelSource,
                                graphSinks = preflight.graphSinks,
                                pixelsPerMeter = Constants.ROAD_VIEW_SIMULATION_PIXELS_PER_METER,
                                vehicleBitmaps = vehicleBitmaps,

                                onSimulationFinished = { result ->
                                    simulationRunning = false

                                    this@RoadViewScene.launch {
                                        sceneContainer.changeTo {
                                            ResultScene(
                                                result = result,
                                                roadGraph = activeGraph,
                                                roadLevel = this@RoadViewScene.level
                                            )
                                        }
                                    }
                                }
                            )
                            PerformanceLog.measure("RoadViewScene.SimulationController.startSimulation") {
                                simulationController.startSimulation()
                            }
                        } catch (cause: Throwable) {
                            println("Failed to start simulation: ${cause.message}")
                            simulationRunning = false
                            extensionContainer?.visible = true
                            extensionContainer?.mouseEnabled = true
                            simulationResultText.visible = false
                        } finally {
                            simulationStartInProgress = false
                        }
                    }
                }

                // Button logic
                uiButton {
                    size = parent?.size!!
                    if (UI.HIDE_BUTTONS) {
                        this.alpha = 0.0
                    }
                }.clickedByMouseOrProjection(::startSimulationAction)
            }


            // Button to go to the level overview
            uiContainer {
                size = UI.DEFAULT_BUTTON_SIZE
                position(xDist + UI.BUTTON_WIDTH + buttonDist, UI.Y_POS)

                // Button visuals
                renderButton(
                    textProvider = { Strings.backToOverview },
                    alphaVal = if (currentColorMode == ColorMode.DARK) 1.0 else UI.BUTTON_ALPHA
                )
                // Button logic
                val backToOverviewAction = {
                    navigateOnce {
                        val playableLevels = LevelLoading.playableLevels()
                        sceneContainer.changeTo { LevelOverviewScene(playableLevels, true) }
                    }
                }

                uiButton {
                    size = parent?.size!!
                    if (UI.HIDE_BUTTONS) {
                        this.alpha = 0.0
                    }
                }.clickedByMouseOrProjection(backToOverviewAction)
            }

            // Button to save the current gamestate and switch to the save notice
            uiContainer {
                size = UI.DEFAULT_BUTTON_SIZE
                position(xDist + 2 * UI.BUTTON_WIDTH + 2 * buttonDist, UI.Y_POS)

                // Button visuals
                renderButton(
                    textProvider = { Strings.save },
                    alphaVal = if (currentColorMode == ColorMode.DARK) 1.0 else UI.BUTTON_ALPHA
                )
                // Button logic
                val saveLevelAction = {
                    navigateOnce {
                        LevelLoading.saveLevel(level)
                        sceneContainer.changeTo { LevelSavedNotificationScene() }
                    }
                }

                uiButton {
                    size = parent?.size!!
                    if (UI.HIDE_BUTTONS) {
                        this.alpha = 0.0
                    }
                }.clickedByMouseOrProjection(saveLevelAction)
            }

            // Button to open an options and accessibility menu
            uiContainer {
                scale = UI.SCALE
                val cogDist = Constants.ROAD_VIEW_SETTINGS_ICON_INSET
                size = Size(extenderWidth, extenderWidth)
                position(UI.WINDOW_WIDTH - xDist - extenderWidth, UI.Y_POS - UI.BUTTON_HEIGHT - extenderWidth)

                // Button visual
                renderButton(
                    extenderWidth,
                    extenderWidth,
                    alphaVal = if (currentColorMode == ColorMode.DARK) 1.0 else UI.BUTTON_ALPHA,
                    interactable = false
                )

                //val cogPath = if(currentColorMode == ColorMode.DARK) "images/settings_cog_black.png" else "images/settings_cog_white.png"
                val cogPng = resourcesVfs["images/settings_cog_white.png"].readBitmap()
                image(cogPng) {
                    size = Size(extenderWidth - cogDist, extenderWidth - cogDist)
                    position(cogDist / 2, cogDist / 2)
                }

                // Button logic
                val openSettingsAction = {
                    navigateOnce {
                        val lvl = level     // Don't ask me why this is necessary. It just is.
                        sceneContainer.changeTo { SettingsScene(activeGraph, lvl) }
                    }
                }

                uiButton {
                    size = parent!!.size
                    if (UI.HIDE_BUTTONS) {
                        this.alpha = 0.0
                    }
                }.clickedByMouseOrProjection(openSettingsAction)
            }
        }


        // Button and logic for extending and retracting the additional buttons above
        uiContainer {
            this.scale = UI.SCALE
            this.mouseEnabled = true
            size = Size(extenderWidth, UI.BUTTON_HEIGHT)
            position(UI.WINDOW_WIDTH - (xDist + extenderWidth), UI.Y_POS)

            // Button visuals
            renderButton(
                extenderWidth,
                alphaVal = if (currentColorMode == ColorMode.DARK) 1.0 else UI.BUTTON_ALPHA,
                interactable = false
            )

            // Interact Square
            uiContainer {
                val squareLen = UI.BUTTON_HEIGHT - SQUARE_OFFSET
                x = extenderWidth / 2 - squareLen / 2
                y = SQUARE_OFFSET / 2.0

                roundRect(
                    Size(squareLen, squareLen),
                    RectCorners(8),
                    Colorization.buttonSquareOuter
                )
                roundRect(
                    Size(squareLen - DARK_MODE_BUTTON_BORDER, squareLen - DARK_MODE_BUTTON_BORDER),
                    RectCorners(6),
                    Colorization.buttonSquareInner
                )
                {
                    x = DARK_MODE_BUTTON_BORDER / 2.0
                    y = DARK_MODE_BUTTON_BORDER / 2.0
                }
            }

            /*
            symbol = text("+", 45, Colorization.buttonText, alignment = TextAlignment.MIDDLE_CENTER) {
                x = extenderWidth / 2.0
                y = UI.BUTTON_HEIGHT / 2.0 + 5
            }

             */

            // Button logic
            val toggleExtensionAction = {
                if (simulationRunning) {
                    Unit
                } else if (extension.visible) {
                    extension.visible = false
                    /*
                    extension.mouseEnabled = false
                    symbol.text = "+"
                    symbol.textSize = 40.0

                     */
                } else {
                    if (roadDetectionRunning) {
                        roadDetectionController.stop()
                        roadDetectionRunning = false
                        showRoadDetectionStatus(null)
                    }
                    extension.visible = true
                    /*
                    extension.mouseEnabled = true
                    symbol.text = "-"
                    symbol.textSize = 52.0

                     */
                }
            }

            uiButton {
                size = parent?.size!!
                if (UI.HIDE_BUTTONS) {
                    this.alpha = 0.0
                }
            }.clickedByMouseOrProjection(toggleExtensionAction)
        }


        // Non-modal warning box shown top-left when simulation cannot be started
        warningOverlay = uiContainer {
            visible = false
            mouseEnabled = false

            val padding = 10.0

            warningBgRect = roundRect(Size(440.0, 100.0), RectCorners(10), Colorization.popUpBackground) {
                position(padding, padding)
                alpha = Colorization.popUpBackgroundAlpha
            }

            warningErrorText = localizedText(
                { formatWarningText(warningEntries) },
                UI.BUTTON_TEXT_SIZE - 2,
                Colorization.warning,
                alignment = TextAlignment.TOP_LEFT
            ) {
                position(padding * 2, padding * 2)
            }
        }
        installConnectionLossOverlay(
            launchAction = { action -> launch { action() } },
            onConnectionLossVisible = {
                if (roadDetectionRunning) {
                    roadDetectionController.stop()
                    roadDetectionRunning = false
                    showRoadDetectionStatus(null)
                }
                if (simulationRunning || simulationStartInProgress) {
                    simulationController?.stopSimulation(showResultScreen = false)
                    simulationRunning = false
                    simulationStartInProgress = false
                    Colorization.simulationRoadColorsActive = false
                    roadNetworkLayer.removeChildren()
                    roadNetworkLayer.image(drawGraphToBitmap(activeGraph, UI.WINDOW_WIDTH, UI.WINDOW_HEIGHT, transform))
                    extension.visible = true
                    extension.mouseEnabled = true
                }
            },
            onNewConnectionReady = {
                val playableLevels = LevelLoading.playableLevels()
                sceneContainer.changeTo { LevelOverviewScene(playableLevels, true) }
            }
        )
        PerformanceLog.logIfSlow("RoadViewScene.sceneMain total", sceneStart)
    }

    private fun clearTransitionAddedListener() {
        transitionListenerClient?.setTransitionAddedListener(null)
        transitionListenerClient = null
    }
}


private enum class RoadViewWarning {
    UNCONNECTED_SOURCE,
    UNCONNECTED_SINK,
    OPEN_ROAD,
    INVALID_SOURCE_POSITION,
    INVALID_SINK_POSITION,
    INVALID_TRANSITION_CONNECTION
}

private fun RoadViewWarning.localizedLabel(): String {
    return when (this) {
        RoadViewWarning.UNCONNECTED_SOURCE -> Strings.roadViewUnconnectedSource
        RoadViewWarning.UNCONNECTED_SINK -> Strings.roadViewUnconnectedSink
        RoadViewWarning.OPEN_ROAD -> Strings.roadViewOpenRoad
        RoadViewWarning.INVALID_SOURCE_POSITION -> Strings.roadViewInvalidSourcePosition
        RoadViewWarning.INVALID_SINK_POSITION -> Strings.roadViewInvalidSinkPosition
        RoadViewWarning.INVALID_TRANSITION_CONNECTION -> Strings.roadViewInvalidTransitionConnection
    }
}
