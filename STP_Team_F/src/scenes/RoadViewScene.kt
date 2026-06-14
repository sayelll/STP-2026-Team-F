package scenes

import service.VehicleBitmaps
import service.SimulationController
import korlibs.image.color.Colors
import korlibs.image.color.RGBA
import korlibs.image.format.readBitmap
import korlibs.image.text.TextAlignment
import korlibs.io.file.std.resourcesVfs
import korlibs.korge.scene.Scene
import korlibs.korge.ui.clicked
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
import kotlinx.coroutines.launch
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import utils.UI
import utils.Strings
import utils.localizedText
import utils.renderButton
import model.*
import model.Point
import service.CameraRoadDetectionService
import service.RoadDetection
import service.drawGraphToBitmap
import utils.Constants
import service.startLevel
import service.sinkDirectionDegrees
import service.refreshConnectionWarnings
import kotlin.collections.zipWithNext

private fun Graph.hasRoads(): Boolean  {
    return getEdges().isNotEmpty()
}

// This is the main screen where the building phase and simulation will take place
class RoadViewScene(
    private var graph : Graph? = null,
    private val level : Level
) : Scene() {
    override suspend fun SContainer.sceneMain() {
        // Motorcycle
        val blueMotorcycleBitmap =
            resourcesVfs["vehicles/blue_motorcycle.png"].readBitmap()
        val redMotorcycleBitmap =
            resourcesVfs["vehicles/red_motorcycle.png"].readBitmap()
        val yellowMotorcycleBitmap =
            resourcesVfs["vehicles/yellow_motorcycle.png"].readBitmap()
        val greenMotorcycleBitmap =
            resourcesVfs["vehicles/green_motorcycle.png"].readBitmap()
        val whiteMotorcycleBitmap =
            resourcesVfs["vehicles/white_motorcycle.png"].readBitmap()

        // Car
        val blueCarBitmap =
            resourcesVfs["vehicles/blue_car.png"].readBitmap()
        val redCarBitmap =
            resourcesVfs["vehicles/red_car.png"].readBitmap()
        val yellowCarBitmap =
            resourcesVfs["vehicles/yellow_car.png"].readBitmap()
        val greenCarBitmap =
            resourcesVfs["vehicles/green_car.png"].readBitmap()
        val whiteCarBitmap =
            resourcesVfs["vehicles/white_car.png"].readBitmap()

        // Truck
        val blueTruckBitmap =
            resourcesVfs["vehicles/blue_truck.png"].readBitmap()
        val redTruckBitmap =
            resourcesVfs["vehicles/red_truck.png"].readBitmap()
        val yellowTruckBitmap =
            resourcesVfs["vehicles/yellow_truck.png"].readBitmap()
        val greenTruckBitmap =
            resourcesVfs["vehicles/green_truck.png"].readBitmap()
        val whiteTruckBitmap =
            resourcesVfs["vehicles/white_truck.png"].readBitmap()
        val vehicleBitmaps = VehicleBitmaps(
            blueCarBitmap = blueCarBitmap,
            redCarBitmap = redCarBitmap,
            yellowCarBitmap = yellowCarBitmap,
            greenCarBitmap = greenCarBitmap,
            whiteCarBitmap = whiteCarBitmap,

            blueMotorcycleBitmap = blueMotorcycleBitmap,
            redMotorcycleBitmap = redMotorcycleBitmap,
            yellowMotorcycleBitmap = yellowMotorcycleBitmap,
            greenMotorcycleBitmap = greenMotorcycleBitmap,
            whiteMotorcycleBitmap = whiteMotorcycleBitmap,

            blueTruckBitmap = blueTruckBitmap,
            redTruckBitmap = redTruckBitmap,
            yellowTruckBitmap = yellowTruckBitmap,
            greenTruckBitmap = greenTruckBitmap,
            whiteTruckBitmap = whiteTruckBitmap
        )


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
        val graphVals = startLevel(level, initialGraph, vehicleBitmaps)
        val transform = graphVals.transform
        var activeGraph = graphVals.graph
        val graphSources = graphVals.graphSources
        val sink = graphVals.graphSinks
        val simulationLayer = graphVals.simulationLayer
        val drawContainers = graphVals.conts
        val warningLayer = graphVals.warningLayer
        val roadNetworkLayer = graphVals.roadNetworkLayer
        val levelSources = level.getSources()

        val xDist = Constants.ROAD_VIEW_EDGE_DISTANCE            // Distance from the edges of the screen on the x-Axis
        val extenderWidth = Constants.ROAD_VIEW_EXTENDER_WIDTH   // Width of the +/- button
        var simulationController: SimulationController? = null   // Initiate but don't yet start the Simulation Controller
        var simulationRunning = false
        var roadDetectionRunning = false
        val cameraRoadDetectionService = CameraRoadDetectionService(
            detector = RoadDetection(debugEnabled = false)
        )
        var symbol = text("")

        val simulationResultText = text("", color = Colors.WHITE) {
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

        fun reloadRoadNetwork(detectedGraph: Graph) {
            if (simulationRunning) {
                println(Strings.simulationAlreadyRunning)
                return
            }

            val graphToDisplay = detectedGraph
            if (graphToDisplay.getEdges().isNotEmpty()) {
                graphToDisplay.orientEdgesFromSources(graphSources, sink)
            }

            roadNetworkLayer.removeChildren()
            roadNetworkLayer.image(drawGraphToBitmap(graphToDisplay, UI.WINDOW_WIDTH, UI.WINDOW_HEIGHT))

            // Only replace the Level state after the redraw above has completed successfully.
            level.attachGraph(graphToDisplay)
            activeGraph = graphToDisplay
            this@RoadViewScene.graph = graphToDisplay
            simulationResultText.visible = false
            roadDetectionStatusText.visible = false
        }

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

        // Extendable buttons via logic below
        val extension = uiContainer {
            this.visible = false
            this.mouseEnabled = false
            this.scale = UI.SCALE
            val buttonDist = Constants.ROAD_VIEW_BUTTON_DISTANCE
            val detectionButtonGap = 12.0
            val simulationWarningHeight = 45.0
            val simulationButtonY = UI.Y_POS
            val staticDetectionButtonY = simulationButtonY - simulationWarningHeight - UI.BUTTON_HEIGHT - detectionButtonGap
            val cameraDetectionButtonY = staticDetectionButtonY - UI.BUTTON_HEIGHT - detectionButtonGap

            // Button to reload the RoadNetwork from the static default image
            uiContainer {
                size = UI.DEFAULT_BUTTON_SIZE
                position(xDist, staticDetectionButtonY)

                // Button visuals
                renderButton(textProvider = { Strings.startStaticDetection })

                // Button logic
                uiButton {
                    size = parent?.size!!
                    if (UI.HIDE_BUTTONS) {
                        this.alpha = 0.0
                    }
                }.clicked {
                    if (simulationRunning) {
                        println(Strings.simulationAlreadyRunning)
                        return@clicked
                    }
                    if (roadDetectionRunning) {
                        println(Strings.roadDetectionRunning)
                        return@clicked
                    }

                    showRoadDetectionStatus("${Strings.startStaticDetection} ...")
                    roadDetectionRunning = true
                    launch {
                        try {
                            val detectedGraph = RoadDetection(debugEnabled = false)
                                .createRoadDetectionLevelFromImage(Constants.ROAD_DETECTION_DEFAULT_IMAGE_PATH)
                            reloadRoadNetwork(detectedGraph)
                            showRoadDetectionStatus(null)
                        } catch (error: Exception) {
                            val message = "${Strings.error} ${error.message}"
                            println(message)
                            showRoadDetectionStatus(message, Colors.RED)
                        } finally {
                            roadDetectionRunning = false
                        }
                    }
                }
            }

            // Button to reload the RoadNetwork from one camera snapshot
            uiContainer {
                size = UI.DEFAULT_BUTTON_SIZE
                position(xDist, cameraDetectionButtonY)

                // Button visuals
                renderButton(textProvider = { Strings.startCameraDetection })

                // Button logic
                uiButton {
                    size = parent?.size!!
                    if (UI.HIDE_BUTTONS) {
                        this.alpha = 0.0
                    }
                }.clicked {
                    if (simulationRunning) {
                        println(Strings.simulationAlreadyRunning)
                        return@clicked
                    }
                    if (roadDetectionRunning) {
                        println(Strings.roadDetectionRunning)
                        return@clicked
                    }

                    showRoadDetectionStatus("${Strings.startCameraDetection} ...")
                    roadDetectionRunning = true
                    launch {
                        try {
                            val detectedGraph = withContext(Dispatchers.IO) {
                                cameraRoadDetectionService.createGraphFromCameraSnapshot()
                            }
                            reloadRoadNetwork(detectedGraph)
                            showRoadDetectionStatus(null)
                        } catch (error: Exception) {
                            val message = "${Strings.cameraDetectionFailed}: ${error.message}"
                            println(message)
                            showRoadDetectionStatus(message, Colors.RED)
                        } finally {
                            roadDetectionRunning = false
                        }
                    }
                }
            }

            // Button to start the Simulation
            uiContainer {
                size = UI.DEFAULT_BUTTON_SIZE
                position(xDist, UI.Y_POS)

                // Error message that shows up when the sim button is pressed but getBestPath doesn't find a path
                val notice = localizedText({ Strings.unreachableEndpoints }, UI.BUTTON_TEXT_SIZE - 2, Colors.RED, alignment = TextAlignment.TOP_LEFT) {
                    x = 0.0
                    y = -40.0
                    visible = false
                }

                fun simulationStartNotice(visible: Boolean) {
                    notice.visible = visible
                }

                // Button visuals
                renderButton(textProvider = { Strings.startSimulation })

                // Button logic
                uiButton {
                    size = parent?.size!!
                    if (UI.HIDE_BUTTONS) {
                        this.alpha = 0.0
                    }
                }.clicked {
                    if (simulationRunning) {
                        println(Strings.simulationAlreadyRunning)
                        return@clicked
                    }
                    if (activeGraph.getEdges().isEmpty()) {
                        println(Strings.noRoadNetworkLoaded)
                        return@clicked
                    }

                    val errors = mutableListOf<RoadViewWarning>()

                    warningLayer.refreshConnectionWarnings(graphSources, sink, activeGraph, transform)

                    /* Error warning: unconnected source / sink */

                    val (unconnectedSources, unreachableSinks) = activeGraph.getUnconnectedEndpoints(graphSources, sink)
                    unconnectedSources.forEach { source ->
                        errors.add(RoadViewWarning.UNCONNECTED_SOURCE)
                    }
                    unreachableSinks.forEach { unreachableSink ->
                        errors.add(RoadViewWarning.UNCONNECTED_SINK)
                    }

                    /* Error warning: open roads */
                    val maxEndpointDistance = transform.graphDistance(
                        Constants.ROAD_VIEW_ENDPOINT_ALIGNMENT_SCREEN_DISTANCE
                    )
                    val openRoads = activeGraph.getOpenRoads(graphSources, sink, maxEndpointDistance)

                    for (point in openRoads) {
                        errors.add(RoadViewWarning.OPEN_ROAD)
                    }

                    /* Error warning: invalid Source / Sink */

                    val maxEndpointAngleDifference = Constants.ROAD_VIEW_ENDPOINT_ALIGNMENT_MAX_ANGLE_DEGREES

                    graphSources.forEach { source ->
                            if (!activeGraph.isEndpointCloseToRoadAndAligned(
                                endpoint = source,
                                directionDegrees = source.getDirection(),
                                maxDistance = maxEndpointDistance,
                                maxAngleDifferenceDegrees = maxEndpointAngleDifference
                            )) {
                            errors.add(RoadViewWarning.INVALID_SOURCE_POSITION)
                        }
                    }
                    sink.forEach { graphSink ->
                        if (!activeGraph.isEndpointCloseToRoadAndAligned(
                                endpoint = graphSink,
                                directionDegrees = sinkDirectionDegrees(graphSink),
                                maxDistance = maxEndpointDistance,
                                maxAngleDifferenceDegrees = maxEndpointAngleDifference
                            )) {
                            errors.add(RoadViewWarning.INVALID_SINK_POSITION)
                        }
                    }

                    if (errors.isNotEmpty()) {
                        val deduplicatedErrors = errors
                            .groupBy { it }
                            .map { (warning, occurrences) ->
                                warning to occurrences.size
                            }
                        val lineHeight = 22.0
                        val padding = 10.0
                        warningBgRect!!.height = deduplicatedErrors.size * lineHeight + padding * 2
                        warningEntries = deduplicatedErrors
                        warningErrorText!!.text = formatWarningText(deduplicatedErrors)
                        warningOverlay!!.visible = true
                        return@clicked
                    }

                    warningOverlay!!.visible = false

                    val sinksByColor = sink.groupBy { it.getColor() }
                    val sourcePairs = levelSources.zip(graphSources)
                    val sourcePathsByColor: Map<Source, Map<String, List<Point>>> = sourcePairs.associate { (levelSource, graphSource) ->
                        val pathsByColor = levelSource.getVehicleSpawnQueue()
                            .map { it.getColor() }
                            .distinct()
                            .associateWith { color ->
                                activeGraph.getBestPath(graphSource, sinksByColor[color].orEmpty())
                            }
                        levelSource to pathsByColor
                    }

                    // Sink is not reachable though it exists in the graph
                    if (sourcePathsByColor.values.any { pathsByColor -> pathsByColor.values.any { path -> path.isEmpty() } }) {
                        simulationStartNotice(true)
                        // Sink is reachable > start simulation
                    } else {
                        // Retracts the extension until the Simulation is finished
                        this.parent?.visible = false
                        this.parent?.mouseEnabled = false
                        symbol.text = "+"
                        symbol.textSize = 40.0

                        cameraRoadDetectionService.close()
                        simulationRunning = true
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
                        sourcePathsByColor.values.flatMap { it.values }.forEach { path ->
                            if (Constants.DEBUG_SIMULATION) {
                                println("path weight: ${pathWeight(path)}")
                            }
                        }

                        val graphSourcesByLevelSource = levelSources.zip(graphSources).toMap()

                        simulationController?.stopSimulation()
                        val vehicleBitmaps = VehicleBitmaps(
                            blueCarBitmap = blueCarBitmap,
                            redCarBitmap = redCarBitmap,
                            yellowCarBitmap = yellowCarBitmap,
                            greenCarBitmap = greenCarBitmap,
                            whiteCarBitmap = whiteCarBitmap,

                            blueMotorcycleBitmap = blueMotorcycleBitmap,
                            redMotorcycleBitmap = redMotorcycleBitmap,
                            yellowMotorcycleBitmap = yellowMotorcycleBitmap,
                            greenMotorcycleBitmap = greenMotorcycleBitmap,
                            whiteMotorcycleBitmap = whiteMotorcycleBitmap,

                            blueTruckBitmap = blueTruckBitmap,
                            redTruckBitmap = redTruckBitmap,
                            yellowTruckBitmap = yellowTruckBitmap,
                            greenTruckBitmap = greenTruckBitmap,
                            whiteTruckBitmap = whiteTruckBitmap
                        )

                        simulationController = SimulationController(
                            level = level,
                            simulationLayer = simulationLayer,
                            transform = transform,
                            visualGraph = activeGraph,
                            sourcePathsByColor = sourcePathsByColor,
                            graphSourcesByLevelSource = graphSourcesByLevelSource,
                            graphSinks = sink,
                            pixelsPerMeter = Constants.ROAD_VIEW_SIMULATION_PIXELS_PER_METER,
                            vehicleBitmaps = vehicleBitmaps,

                            onSimulationFinished = { result ->
                                simulationRunning = false

                                launch {
                                    cameraRoadDetectionService.close()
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
                        simulationController.startSimulation()
                    }
                }
            }


            // Button to go to the level overview
            uiContainer {
                size = UI.DEFAULT_BUTTON_SIZE
                position(xDist + UI.BUTTON_WIDTH + buttonDist, UI.Y_POS)

                // Button visuals
                renderButton(textProvider = { Strings.backToOverview })

                // Button logic
                uiButton {
                    size = parent?.size!!
                    if (UI.HIDE_BUTTONS) { this.alpha = 0.0 }
                }.clicked {
                    launch {
                        cameraRoadDetectionService.close()
                        sceneContainer.changeTo { LevelOverviewScene(Constants.playableLevels.loadLevels(), true) }
                    }
                }
            }

            // Button to save the current gamestate and switch to the save notice
            uiContainer {
                size = UI.DEFAULT_BUTTON_SIZE
                position(xDist + 2 * UI.BUTTON_WIDTH + 2 * buttonDist, UI.Y_POS)

                // Button visuals
                renderButton(textProvider = { Strings.save })

                // Button logic
                uiButton {
                    size = parent?.size!!
                    if (UI.HIDE_BUTTONS) { this.alpha = 0.0 }
                }.clicked {
                    launch {
                        cameraRoadDetectionService.close()
                        Constants.savedLevels.saveLevel(level)
                        sceneContainer.changeTo { LevelSavedNotificationScene() }
                    }
                }
            }

            // Button to open an options and accessibility menu
            uiContainer {
                scale = UI.SCALE
                val cogDist = Constants.ROAD_VIEW_SETTINGS_ICON_INSET
                size = Size(extenderWidth, extenderWidth)
                position(UI.WINDOW_WIDTH - xDist - extenderWidth, UI.Y_POS - UI.BUTTON_HEIGHT - extenderWidth)

                // Button visual
                renderButton(extenderWidth, extenderWidth)
                val cogPng = resourcesVfs["images/settings_cog.png"].readBitmap()
                image(cogPng) {
                    size = Size(extenderWidth - cogDist, extenderWidth - cogDist)
                    position(cogDist / 2, cogDist / 2)
                }

                // Button logic
                uiButton {
                    size = parent!!.size
                    if (UI.HIDE_BUTTONS) { this.alpha = 0.0 }
                }.clicked {
                    launch {
                        cameraRoadDetectionService.close()
                        val lvl = level     // Don't ask me why this is necessary. It just is.
                        sceneContainer.changeTo { SettingsScene(activeGraph, lvl) }
                    }
                }
            }
        }


        // Button and logic for extending and retracting the additional buttons above
        uiContainer {
            this.scale = UI.SCALE
            this.mouseEnabled = true
            size = Size(extenderWidth, UI.BUTTON_HEIGHT)
            position(UI.WINDOW_WIDTH - (xDist + extenderWidth), UI.Y_POS)

            // Button visuals
            renderButton(extenderWidth)
            symbol = text("+", 45, Colors.WHITE, alignment = TextAlignment.MIDDLE_CENTER) {
                x = extenderWidth / 2.0
                y = UI.BUTTON_HEIGHT / 2.0 + 5
            }

            // Button logic
            uiButton {
                size = parent?.size!!
                if (UI.HIDE_BUTTONS) { this.alpha = 0.0 }
            }.clicked {
                if (simulationRunning) {
                    return@clicked
                } else if (extension.visible) {
                    extension.visible = false
                    //extension.mouseEnabled = false
                    symbol.text = "+"
                    symbol.textSize = 40.0
                } else {
                    extension.visible = true
                    //extension.mouseEnabled = true
                    symbol.text = "-"
                    symbol.textSize = 52.0
                }
            }
        }

        // Non-modal warning box shown top-left when simulation cannot be started
        warningOverlay = uiContainer {
            visible = false
            mouseEnabled = false

            val padding = 10.0

            warningBgRect = roundRect(Size(300.0, 100.0), RectCorners(10), Colors.WHITE) {
                position(padding, padding)
                alpha = 0.9
            }

            warningErrorText = localizedText({ formatWarningText(warningEntries) }, UI.BUTTON_TEXT_SIZE - 2, Colors.RED, alignment = TextAlignment.TOP_LEFT) {
                position(padding * 2, padding * 2)
            }
        }
    }
}

private enum class RoadViewWarning {
    UNCONNECTED_SOURCE,
    UNCONNECTED_SINK,
    OPEN_ROAD,
    INVALID_SOURCE_POSITION,
    INVALID_SINK_POSITION
}

private fun RoadViewWarning.localizedLabel(): String {
    return when (this) {
        RoadViewWarning.UNCONNECTED_SOURCE -> Strings.roadViewUnconnectedSource
        RoadViewWarning.UNCONNECTED_SINK -> Strings.roadViewUnconnectedSink
        RoadViewWarning.OPEN_ROAD -> Strings.roadViewOpenRoad
        RoadViewWarning.INVALID_SOURCE_POSITION -> Strings.roadViewInvalidSourcePosition
        RoadViewWarning.INVALID_SINK_POSITION -> Strings.roadViewInvalidSinkPosition
    }
}
