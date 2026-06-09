package scenes

import service.SimulationController
import korlibs.image.color.Colors
import korlibs.image.format.readBitmap
import korlibs.image.text.TextAlignment
import korlibs.io.file.std.resourcesVfs
import korlibs.korge.scene.Scene
import korlibs.korge.ui.clicked
import korlibs.korge.ui.uiButton
import korlibs.korge.ui.uiContainer
import korlibs.korge.view.SContainer
import korlibs.korge.view.align.centerXBetween
import korlibs.korge.view.image
import korlibs.korge.view.position
import korlibs.korge.view.text
import korlibs.math.geom.*
import kotlinx.coroutines.launch
import utils.UI
import utils.renderButton
import model.*
import model.Point
import service.RoadDetection
import scenes.SimpleSimulationResult
import utils.Constants
import service.startLevel
import service.sinkDirectionDegrees
import service.refreshConnectionWarnings
import kotlin.collections.zipWithNext

// This is the main screen where the building phase and simulation will take place
class RoadViewScene(
    private var graph : Graph = RoadDetection(false).createRoadDetectionLevelFromImage(),
    private val level : Level
) : Scene() {
    override suspend fun SContainer.sceneMain() {
        // Starts graph logic, including drawing sinks, sources and the graph
        val (transform, graph, graphSources, sink, simulationLayer, drawContainers, warningLayer) = startLevel(level, graph)

        // Motorcycle
        val blueMotorcycleBitmap =
            resourcesVfs["vehicles/blue_motorcycle.png"].readBitmap()
        val redMotorcycleBitmap =
            resourcesVfs["vehicles/red_motorcycle.png"].readBitmap()
        val yellowMotorcycleBitmap =
            resourcesVfs["vehicles/yellow_motorcycle.png"].readBitmap()
        val greenMotorcycleBitmap =
            resourcesVfs["vehicles/green_motorcycle.png"].readBitmap()
        val greyMotorcycleBitmap =
            resourcesVfs["vehicles/grey_motorcycle.png"].readBitmap()

        // Car
        val blueCarBitmap =
            resourcesVfs["vehicles/blue_car.png"].readBitmap()
        val redCarBitmap =
            resourcesVfs["vehicles/red_car.png"].readBitmap()
        val yellowCarBitmap =
            resourcesVfs["vehicles/yellow_car.png"].readBitmap()
        val greenCarBitmap =
            resourcesVfs["vehicles/green_car.png"].readBitmap()
        val greyCarBitmap =
            resourcesVfs["vehicles/grey_car.png"].readBitmap()

        // Truck
        val blueTruckBitmap =
            resourcesVfs["vehicles/blue_truck.png"].readBitmap()
        val redTruckBitmap =
            resourcesVfs["vehicles/red_truck.png"].readBitmap()
        val yellowTruckBitmap =
            resourcesVfs["vehicles/yellow_truck.png"].readBitmap()
        val greenTruckBitmap =
            resourcesVfs["vehicles/green_truck.png"].readBitmap()
        val greyTruckBitmap =
            resourcesVfs["vehicles/grey_truck.png"].readBitmap()


        val levelSources = level.getSources()

        val xDist = Constants.ROAD_VIEW_EDGE_DISTANCE            // Distance from the edges of the screen on the x-Axis
        val extenderWidth = Constants.ROAD_VIEW_EXTENDER_WIDTH   // Width of the +/- button
        var simulationController: SimulationController? = null  // Initiate but don't yet start the Simulation Controller
        var simulationRunning = false
        var symbol = text("")

        val simulationResultText = text("", color = Colors.WHITE) {
            position(40.0, 120.0)
            textSize = 24.0
            visible = false
        }
        fun showSimulationResult(result: SimpleSimulationResult) {
            val successful = !result.isCongested && !result.isDeadlocked

            simulationResultText.text = buildString {
                appendLine(if (successful) "Simulation successful" else "Simulation failed")
                appendLine("Congestion: ${if (result.isCongested) "Yes" else "No"}")
                appendLine("Deadlock: ${if (result.isDeadlocked) "Yes" else "No"}")
                appendLine("Vehicles spawned: ${result.totalVehiclesSpawned}")
            }

            simulationResultText.color = if (successful) Colors.GREEN else Colors.RED
            simulationResultText.visible = true
        }

        // Extendable buttons via logic below
        val extension = uiContainer {
            this.visible = false
            this.mouseEnabled = false
            this.scale = UI.SCALE
            val buttonDist = Constants.ROAD_VIEW_BUTTON_DISTANCE

            // Button to start the Simulation
            uiContainer {
                size = UI.DEFAULT_BUTTON_SIZE
                position(xDist, UI.Y_POS)

                // Error message that shows up when the sim button is pressed but getBestPath doesn't find a path
                val notice = text("Manche Autos können ihre\nEndpunkte nicht erreichen", color = Colors.RED) {
                    centerXBetween(0.0, UI.BUTTON_WIDTH)
                    y = -40.0
                    visible = false
                }

                fun simulationStartNotice(message: String?) {
                    notice.text = message ?: ""
                    notice.visible = message != null
                }

                // Button visuals
                renderButton(text = "Starte Simulation")

                // Button logic
                uiButton {
                    size = parent?.size!!
                    if (UI.HIDE_BUTTONS) {
                        this.alpha = 0.0
                    }
                }.clicked {
                    if (simulationRunning) {
                        println("Simulation läuft bereits. Klick blockiert.")
                        return@clicked
                    }
                    warningLayer.refreshConnectionWarnings(graphSources, sink, graph)
                    val (unconnectedSources, unreachableSinks) = graph.getUnconnectedEndpoints(graphSources, sink)
                    if (unconnectedSources.isNotEmpty() || unreachableSinks.isNotEmpty()) {
                        return@clicked
                    }


                    val maxEndpointDistance = transform.graphDistance(
                        Constants.ROAD_VIEW_ENDPOINT_ALIGNMENT_SCREEN_DISTANCE
                    )
                    val maxEndpointAngleDifference = Constants.ROAD_VIEW_ENDPOINT_ALIGNMENT_MAX_ANGLE_DEGREES
                    val sourcesAreValid = graphSources.all { source ->
                        graph.isEndpointCloseToRoadAndAligned(
                            endpoint = source,
                            directionDegrees = source.getDirection(),
                            maxDistance = maxEndpointDistance,
                            maxAngleDifferenceDegrees = maxEndpointAngleDifference
                        )
                    }
                    val sinksAreValid = sink.all { graphSink ->
                        graph.isEndpointCloseToRoadAndAligned(
                            endpoint = graphSink,
                            directionDegrees = sinkDirectionDegrees(graphSink),
                            maxDistance = maxEndpointDistance,
                            maxAngleDifferenceDegrees = maxEndpointAngleDifference
                        )
                    }
                    if (!sourcesAreValid || !sinksAreValid) {
                        simulationStartNotice("Source oder Sink passt\nnicht zur Straße")
                        return@clicked
                    }

                    val sinksByColor = sink.groupBy { it.getColor() }
                    val sourcePairs = levelSources.zip(graphSources)
                    val sourcePathsByColor: Map<Source, Map<String, List<Point>>> = sourcePairs.associate { (levelSource, graphSource) ->
                        val pathsByColor = levelSource.getVehicleSpawnQueue()
                            .map { it.getColor() }
                            .distinct()
                            .associateWith { color ->
                                graph.getBestPath(graphSource, sinksByColor[color].orEmpty())
                            }
                        levelSource to pathsByColor
                    }

                    // Sink is not reachable though it exists in the graph
                    if (sourcePathsByColor.values.any { pathsByColor -> pathsByColor.values.any { path -> path.isEmpty() } }) {
                        simulationStartNotice("Manche Autos können ihre\nEndpunkte nicht erreichen")
                        // Sink is reachable > start simulation
                    } else {
                        // Retracts the extension until the Simulation is finished
                        this.parent?.visible = false
                        this.parent?.mouseEnabled = false
                        symbol.text = "+"
                        symbol.textSize = 40.0

                        simulationRunning = true
                        simulationResultText.visible = false
                        simulationStartNotice(null)
                        drawContainers.forEach { drawContainer ->
                            drawContainer.configWindows.forEach { configWindow ->
                                configWindow.visible = false
                            }
                        }


                        // simulate vehicle on the simulation layer
                        fun pathWeight(path: List<Point>): Double {
                            return path.zipWithNext().sumOf { (a, b) ->
                                graph.getEdges()
                                    .first { it.getStartPoint() === a && it.getEndPoint() === b }
                                    .getWeight()
                            }
                        }
                        sourcePathsByColor.values.flatMap { it.values }.forEach { path ->
                            println("path weight: ${pathWeight(path)}")
                        }

                        val graphSourcesByLevelSource = levelSources.zip(graphSources).toMap()

                        println("Vehicle bitmaps loaded")
                        println("Blue motorcycle bitmap loaded: ${blueMotorcycleBitmap != null}")
                        println("Red motorcycle bitmap loaded: ${redMotorcycleBitmap != null}")
                        println("Yellow motorcycle bitmap loaded: ${yellowMotorcycleBitmap != null}")
                        println("Green motorcycle bitmap loaded: ${greenMotorcycleBitmap != null}")


                        simulationController?.stopSimulation()
                        simulationController = SimulationController(
                            level = level,
                            simulationLayer = simulationLayer,
                            transform = transform,
                            visualGraph = graph,
                            sourcePathsByColor = sourcePathsByColor,
                            graphSourcesByLevelSource = graphSourcesByLevelSource,
                            graphSinks = sink,
                            pixelsPerMeter = Constants.ROAD_VIEW_SIMULATION_PIXELS_PER_METER,

                            // Motorcycle
                            blueMotorcycleBitmap = blueMotorcycleBitmap,
                            redMotorcycleBitmap = redMotorcycleBitmap,
                            yellowMotorcycleBitmap = yellowMotorcycleBitmap,
                            greenMotorcycleBitmap = greenMotorcycleBitmap,
                            greyMotorcycleBitmap = greyMotorcycleBitmap,

                            // Car
                            blueCarBitmap = blueCarBitmap,
                            redCarBitmap = redCarBitmap,
                            yellowCarBitmap = yellowCarBitmap,
                            greenCarBitmap = greenCarBitmap,
                            greyCarBitmap = greyCarBitmap,

                            // Truck
                            blueTruckBitmap = blueTruckBitmap,
                            redTruckBitmap = redTruckBitmap,
                            yellowTruckBitmap = yellowTruckBitmap,
                            greenTruckBitmap = greenTruckBitmap,
                            greyTruckBitmap = greyTruckBitmap,


                            onSimulationFinished = { result ->
                                simulationRunning = false

                                launch {
                                    sceneContainer.changeTo {
                                        ResultScene(
                                            result = result,
                                            roadGraph = this@RoadViewScene.graph,
                                            roadLevel = this@RoadViewScene.level
                                        )
                                    }
                                }
                            }
                        )
                        simulationController?.startSimulation()
                    }
                }
            }


            // Button to go to the level overview
            uiContainer {
                size = UI.DEFAULT_BUTTON_SIZE
                position(xDist + UI.BUTTON_WIDTH + buttonDist, UI.Y_POS)

                // Button visuals
                renderButton(text = "Zurück zur Übersicht")

                // Button logic
                uiButton {
                    size = parent?.size!!
                    if (UI.HIDE_BUTTONS) { this.alpha = 0.0 }
                }.clicked {
                    launch {
                        sceneContainer.changeTo { LevelOverviewScene(Constants.playableLevels.loadLevels(), true) }
                    }
                }
            }

            // Button to save the current gamestate and switch to the save notice
            uiContainer {
                size = UI.DEFAULT_BUTTON_SIZE
                position(xDist + 2 * UI.BUTTON_WIDTH + 2 * buttonDist, UI.Y_POS)

                // Button visuals
                renderButton(text = "Speichern")

                // Button logic
                uiButton {
                    size = parent?.size!!
                    if (UI.HIDE_BUTTONS) { this.alpha = 0.0 }
                }.clicked {
                    launch {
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
                        val lvl = level     // Don't ask me why this is necessary. It just is.
                        sceneContainer.changeTo { SettingsScene(graph, lvl) }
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
                    extension.mouseEnabled = false
                    symbol.text = "+"
                    symbol.textSize = 40.0
                } else {
                    extension.visible = true
                    extension.mouseEnabled = true
                    symbol.text = "-"
                    symbol.textSize = 52.0
                }
            }
        }
    }
}
