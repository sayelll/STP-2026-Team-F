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
import model.Point
import model.Sink
import model.Source
import org.bytedeco.opencv.global.opencv_imgcodecs.imread
import renderButton
import service.drawGraphToBitmap
import kotlin.math.sqrt

// This is the main screen where the building phase and simulation will take place
class RoadViewScene(
    private val level: Level = createRoadDetectionMainLevel()
) : Scene() {
    override suspend fun SContainer.sceneMain() {
        val xDist = 30.0  // Distance from the edges of the screen on the x-Axis
        val graph = level.getRoadNetwork().getGraph()

        println(
            "Loaded level ${level.getId()} with ${graph?.getPoints()?.size ?: 0} points and ${graph?.getEdges()?.size ?: 0} edges"
        )

        graph?.let {
            image(drawGraphToBitmap(it, UI.WINDOW_WIDTH, UI.WINDOW_HEIGHT))
        }

        // Extendable buttons via logic below
        val extension = uiContainer {
            this.visible = false
            this.mouseEnabled = false
            this.scale = UI.SCALE
            val buttonDist = 65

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
                            createExampleLevel(1, "First level", 80.0, 120.0, 720.0, 120.0, "red"),
                            createExampleLevel(2, "Second level", 90.0, 180.0, 700.0, 300.0, "blue"),
                            createExampleLevel(3, "Third level", 120.0, 330.0, 680.0, 130.0, "green"),
                            createExampleLevel(4, "Forth level", 70.0, 260.0, 730.0, 260.0, "yellow"),
                            createExampleLevel(5, "Fifth level", 140.0, 110.0, 660.0, 340.0, "purple")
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
            val buttonWidth = 90
            size = Size(buttonWidth, UI.BUTTON_HEIGHT)
            position(UI.WINDOW_WIDTH - (xDist + buttonWidth), UI.Y_POS)

            // Button visuals
            renderButton(buttonWidth)
            val symbol = text("+", 50, Colors.WHITE, alignment = TextAlignment.MIDDLE_CENTER) {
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
                    symbol.textSize = 50.0

                    // Retract
                } else {
                    extension.visible = true
                    extension.mouseEnabled = true
                    symbol.text = "-"
                    symbol.textSize = 65.0
                }
            }
        }
    }

}

fun createRoadDetectionMainLevel(): Level {
    return createRoadDetectionLevelFromImage("src/RoadDetection/resources/Test_Road.jpg")
}

fun createRoadDetectionLevelFromImage(imagePath: String): Level {
    val graph = Graph()
    val roadPoints = detectRoadPointsFromImage(imagePath)
    addPolylineToGraph(roadPoints, graph)

    val firstRoadPoint = roadPoints.firstOrNull() ?: RoadPoint(80.0, 120.0)
    val lastRoadPoint = roadPoints.lastOrNull() ?: RoadPoint(720.0, 120.0)
    val source = Source(firstRoadPoint.x, firstRoadPoint.y, 0.0, 1.0, "red", 0, graph)
    val sink = Sink(lastRoadPoint.x, lastRoadPoint.y, "red", 0, graph)

    return Level(1, "Detected road", sink, source)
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

private fun createExampleLevel(
    id: Int,
    description: String,
    sourceX: Double,
    sourceY: Double,
    sinkX: Double,
    sinkY: Double,
    color: String
): Level {
    val graph = Graph()
    val source = Source(sourceX, sourceY, 0.0, 1.0, color, 0, graph)
    val sink = Sink(sinkX, sinkY, color, 0, graph)
    return Level(id, description, sink, source)
}
