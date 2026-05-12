package scenes

import RoadDetection.JavaCV.RoadDetection
import RoadDetection.JavaCV.RoadPoint
import korlibs.image.color.Colors
import korlibs.image.text.TextAlignment
import korlibs.korge.scene.Scene
import korlibs.korge.ui.clicked
import korlibs.korge.ui.uiButton
import korlibs.korge.ui.uiContainer
import korlibs.korge.view.SContainer
import korlibs.korge.view.image
import korlibs.korge.view.position
import korlibs.korge.view.text
import korlibs.math.geom.*
import kotlinx.coroutines.launch
import model.Edge
import model.Graph
import model.Level
import utils.UI
import utils.renderButton
import model.Point
import model.Sink
import model.Source
import model.Vehicle
import model.VehicleType
import org.bytedeco.opencv.global.opencv_imgcodecs.imread
import service.createGraphScreenTransform
import service.drawGraphToBitmap
import kotlin.math.sqrt

private const val TEST_IMG_PATH = "src/RoadDetection/resources/Road.png"


// This is the main screen where the building phase and simulation will take place
class RoadViewScene(
    private val graph: Graph = createRoadDetectionMainLevel()
) : Scene() {
    override suspend fun SContainer.sceneMain() {
        val xDist = 30.0  // Distance from the edges of the screen on the x-Axis
        val roadNetwork = graph.getRoadNetwork()
        val transform = createGraphScreenTransform(graph, UI.WINDOW_WIDTH, UI.WINDOW_HEIGHT)

        //println( "Loaded level ${graph.getId()} with ${graph.getPoints().size ?: 0} points and ${graph.getEdges().size ?: 0} edges" )

        graph.let {
            image(drawGraphToBitmap(it, UI.WINDOW_WIDTH, UI.WINDOW_HEIGHT))
        }

        val path = graph.getPoints().orEmpty()
        for (point in path) {
            println("point_x: " + point.getX())
        }


        // Extendable buttons via logic below
        val extension = uiContainer {
            this.visible = false
            this.mouseEnabled = false
            this.scale = UI.SCALE
            val buttonDist = 75

            // Button to start the Simulation
            uiContainer {
                size = UI.DEFAULT_BUTTON_SIZE
                position(xDist, UI.Y_POS)

                // Button visuals
                renderButton(text = "Starte Simulation")

                // Button logic
                uiButton {
                    size = parent?.size!!
                    if (UI.HIDE_BUTTONS) { this.alpha = 0.0 }
                }.clicked {
                    //TODO("Implement Simulation Logic")

                    print("Simulation logic not implemented yet")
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
                        //TODO("Getter for available levels")

                        val stageList = listOf(
                            createTemporaryLevel(1, "First level"),
                            createTemporaryLevel(2, "Second level"),
                            createTemporaryLevel(3, "Third level"),
                            createTemporaryLevel(4, "Forth level"),
                            createTemporaryLevel(5, "Fifth level")
                        )      // Temporary implementation
                        sceneContainer.changeTo { LevelOverviewScene(stageList, true) }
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
                        //TODO("Implement Save Logic")
                        sceneContainer.changeTo { LevelSavedNotificationScene() }
                    }
                }
            }

        }

        // Button and logic for extending and retracting the additional buttons above
        uiContainer {
            this.scale = UI.SCALE
            this.mouseEnabled = true
            val buttonWidth = 80
            size = Size(buttonWidth, UI.BUTTON_HEIGHT)
            position(UI.WINDOW_WIDTH - (xDist + buttonWidth), UI.Y_POS)

            // Button visuals
            renderButton(buttonWidth)
            val symbol = text("+", 45, Colors.WHITE, alignment = TextAlignment.MIDDLE_CENTER) {
                x = buttonWidth / 2.0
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

fun createRoadDetectionMainLevel(): Graph {
    return createRoadDetectionLevelFromImage(TEST_IMG_PATH)
}

fun createRoadDetectionLevelFromImage(imagePath: String): Graph {
    val graph = Graph()
    val roadPoints = detectRoadPointsFromImage(imagePath)
    addPolylineToGraph(roadPoints, graph)

    //val firstRoadPoint = roadPoints.firstOrNull() ?: RoadPoint(80.0, 120.0)
    //val lastRoadPoint = roadPoints.lastOrNull() ?: RoadPoint(720.0, 120.0)
    //val source = Source(firstRoadPoint.x, firstRoadPoint.y, 0.0, 1.0, "red", 0, graph)
    //val sink = Sink(lastRoadPoint.x, lastRoadPoint.y, "red", 0, graph)
    return graph
    //return Level(1, "Detected road", sink, source)
}

private fun detectRoadPointsFromImage(imagePath: String): List<RoadPoint> {
    val image = imread(imagePath)
    return RoadDetection().detectRoadPolylineRed(image)
}

private fun addPolylineToGraph(polyline: List<RoadPoint>, graph: Graph) {
    if (polyline.isEmpty()) return

    val graphPoints = polyline.map { Point(it.x, it.y, graph) }
    graphPoints.zipWithNext { startPoint, endPoint ->
        val weight = distanceBetween(startPoint, endPoint)
        graph.addEdge(Edge(startPoint, endPoint, weight, graph))
    }
}

private fun distanceBetween(startPoint: Point, endPoint: Point): Double {
    val dx = endPoint.getX() - startPoint.getX()
    val dy = endPoint.getY() - startPoint.getY()
    return sqrt(dx * dx + dy * dy)
}

// Creates a dummy Source and Sink as well as a Graph object to initialize a temporary Level object.
private fun createTemporaryLevel(id: Int, description: String): Level {
    val graph = Graph()
    val source = Source(80.0, 120.0, 0.0, 1.0, "red", 0, graph)
    val sink = Sink(720.0, 120.0, "red", 0, graph)
    return Level(id, description, sink, source)
}
