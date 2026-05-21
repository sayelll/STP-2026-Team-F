package scenes

import controller.SimulationController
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
import service.createGraphScreenTransform
import korlibs.korge.view.container
import model.*
import model.Point
import utils.Constants
import utils.createRoadDetectionLevelFromImage
import utils.startLevel
import kotlin.collections.zipWithNext

// This is the main screen where the building phase and simulation will take place
class RoadViewScene(
    private var graph : Graph = createRoadDetectionLevelFromImage(),
    private val level : Level
) : Scene() {
    override suspend fun SContainer.sceneMain() {
        // Starts graph logic, including drawing sinks, sources and the graph
        val (transform, source, sink) = startLevel(level, graph)

        val xDist = 30.0  // Distance from the edges of the screen on the x-Axis
        val extenderWidth = 70

        // save container for later use in
        val simulationLayer = container()

        // Extendable buttons via logic below
        val extension = uiContainer {
            this.visible = false
            this.mouseEnabled = false
            this.scale = UI.SCALE
            val buttonDist = 80

            // Button to start the Simulation
            uiContainer {
                size = UI.DEFAULT_BUTTON_SIZE
                position(xDist, UI.Y_POS)

                // Button visuals
                val enabledButton = container { renderButton(text = "Starte Simulation") }
                val disabledButton = container { renderButton(text = "Simulation nicht startbar", color = Colors.RED) }
                disabledButton.visible = false

                // Error message that shows up when the sim button is pressed but getBestPath doesn't find a path
                val notice = text("Manche Autos können ihre\nEndpunkte nicht erreichen", color = Colors.RED) {
                    centerXBetween(0, UI.BUTTON_WIDTH)
                    y = -40.0
                    visible = false
                }

                fun sinkNotReachableNotice(enable : Boolean) { notice.visible = enable }

                var simulationController: SimulationController? = null

                // Button logic
                val simButton = uiButton {
                    size = parent?.size!!
                    if (UI.HIDE_BUTTONS) {
                        this.alpha = 0.0
                    }
                }.clicked {
                    val path = graph.getBestPath(source, sink)
                    // Sink is not reachable though it exists in the graph
                    if (path.isEmpty()) {
                        sinkNotReachableNotice(true)
                        // Sink is reachable > start simulation
                    } else {
                        sinkNotReachableNotice(false)
                        // simulate vehicle on the simulation layer
                        fun pathWeight(path: List<Point>): Double {
                            return path.zipWithNext().sumOf { (a, b) ->
                                graph.getEdges()
                                    .first { it.getStartPoint() === a && it.getEndPoint() === b }
                                    .getWeight()
                            }
                        }
                        println("path weight: ${pathWeight(path)}")

                        val pathGraph = Graph().apply {
                            path.forEach { addPoint(it) }
                        }
                        simulationController?.stopSimulation()
                        simulationController = SimulationController(
                            level = level,
                            simulationLayer = simulationLayer,
                            transform = transform,
                            visualGraph = pathGraph,
                            pathPoints = path,
                            pixelsPerMeter = 4.8
                        )
                        simulationController.startSimulation()
                    }
                }

                /*
                // Button logic
                val simButton = uiButton {
                    size = parent?.size!!
                    if (UI.HIDE_BUTTONS) { this.alpha = 0.0 }
                }.clicked {
                    // TODO: temporary implementation until it is handled by Simulation Controller
                    //graph = level.getRoadNetwork().getGraph() ?: return@clicked
                    val roadNetwork = graph.getRoadNetwork()
                    val transform = createGraphScreenTransform(graph, UI.WINDOW_WIDTH, UI.WINDOW_HEIGHT)
                    val source = level.getSource()
                    val path = graph.getBestPath(source)

                    // Sink is not reachable though it exists in the graph
                    if(path.isEmpty()){
                        sinkNotReachableNotice(true)

                    // Sink is reachable > start simulation
                    } else {
                        sinkNotReachableNotice(false)
                        val vehicleType = VehicleType("car", 200.0, 20.0, 4.0)
                        val vehicle = Vehicle(vehicleType, path[0], "yellow", 0, roadNetwork, path.drop(1).toMutableList())
                        // simulate vehicle on the simulation layer
                        vehicle.drive(simulationLayer, 4.8, transform)
                    }
                }

                 */

                // TODO: preliminary function that can be called in a continuous updater later on,
                // TODO: whenever the graph doesn't have a sink. (not handled here for performance reasons)
                fun enableSimButton(enable : Boolean) {
                    simButton.mouseEnabled = enable
                    enabledButton.alpha = if (enable) 1.0 else 0.0
                    disabledButton.alpha = if (enable) 0.0 else 1.0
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
                val cogDist = 30
                size = Size(extenderWidth, extenderWidth)
                position(UI.WINDOW_WIDTH - xDist - extenderWidth, UI.Y_POS - UI.BUTTON_HEIGHT - extenderWidth)

                // Button visual
                renderButton(extenderWidth, extenderWidth)
                val cogPng = resourcesVfs["settings_cog.png"].readBitmap()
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
            val symbol = text("+", 45, Colors.WHITE, alignment = TextAlignment.MIDDLE_CENTER) {
                x = extenderWidth / 2.0
                y = UI.BUTTON_HEIGHT / 2.0 + 5
            }

            // Button logic
            uiButton {
                size = parent?.size!!
                if (UI.HIDE_BUTTONS) { this.alpha = 0.0 }
            }.clicked {
                // Extend
                if (extension.visible) {
                    extension.visible = false
                    extension.mouseEnabled = false
                    symbol.text = "+"
                    symbol.textSize = 40.0

                    // Retract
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
