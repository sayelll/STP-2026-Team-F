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
import korlibs.korge.view.align.centerXBetween
import korlibs.korge.view.image
import korlibs.korge.view.position
import korlibs.korge.view.text
import korlibs.math.geom.*
import kotlinx.coroutines.launch
import utils.UI
import utils.renderButton
import model.Point
import model.Sink
import model.Source
import org.bytedeco.opencv.global.opencv_imgcodecs.imread
import service.createGraphScreenTransform
import service.drawGraphToBitmap
import korlibs.korge.view.graphics
import korlibs.math.geom.vector.StrokeInfo
import korlibs.korge.view.container
import model.*
import utils.Constants
import kotlin.math.*

//private const val TEST_IMG_PATH = "src/RoadDetection/resources/Road.png"
//private const val TEST_IMG_PATH = "src/RoadDetection/resources/Road_example_two_roads.png"
//private const val TEST_IMG_PATH = "src/RoadDetection/resources/road_example_complicated.png"
//private const val TEST_IMG_PATH = "src/RoadDetection/resources/road_example_with_crossing.png"
//private const val TEST_IMG_PATH = "src/RoadDetection/resources/road_complicated.png"
//private const val TEST_IMG_PATH = "src/RoadDetection/resources/road_example_1.png"
//private const val TEST_IMG_PATH = "src/RoadDetection/resources/road_example_2.png"
//private const val TEST_IMG_PATH = "src/RoadDetection/resources/road_3.png"
private const val TEST_IMG_PATH = "src/RoadDetection/resources/road_level1.png"




private const val ROAD_STROKE_WIDTH = 7.0
private const val ENDPOINT_LENGTH = 40.0

// This is the main screen where the building phase and simulation will take place
class RoadViewScene(
    private var graph: Graph = createRoadDetectionMainLevel(),
    private val level: Level
) : Scene() {
    override suspend fun SContainer.sceneMain() {
        val xDist = 30.0  // Distance from the edges of the screen on the x-Axis
        val transform = createGraphScreenTransform(graph, UI.WINDOW_WIDTH, UI.WINDOW_HEIGHT)

        // Attach source and sink to the level graph if replaceExisting = false (default for now)
        // Attach source and sink to the detected graph if replaceExisting = true
        graph = prepareGraphForLevel(level, graph, false)

        for (point in graph.getPoints()){
            println("point: ${point.getX()}, ${point.getY()}")
        }
        for (edge in graph.getEdges()){
            println("edge: (${edge.getStartPoint().getX()}, ${edge.getStartPoint().getY()}), (${edge.getEndPoint().getX()}, ${edge.getEndPoint().getY()}), weight: ${edge.getWeight()}")
        }

        graph.let {
            image(drawGraphToBitmap(it, UI.WINDOW_WIDTH, UI.WINDOW_HEIGHT))
        }

        // Draw sink and source of the level
        drawLevel(level)
        // save container for later use in
        val simulationLayer = container()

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

                // Button logic
                val simButton = uiButton {
                    size = parent?.size!!
                    if (UI.HIDE_BUTTONS) { this.alpha = 0.0 }
                }.clicked {
                    // TODO: temporary implementation until spawn-configuration of Source is implemented
                    //val path = graph.getPoints()

                    val vehicleType = VehicleType("car", 70.0, 4.0, 4.0)

                    // Sink is not reachable though it exists in the graph
                    /*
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

                     */


                    //
                    // getBestPath() muss auf sink, source und graph zugreifen können
                    //      → Als Methode in Level-Class:
                    //        Die Methode braucht dann den Graphen als Argument. Außerdem müssen die Points im Graphen identifiziert werden,
                    //        welche an den Positionen der Sinks stehen.
                    //      → Als Methode in Graph-Class:
                    //        Dann braucht die Methode die Sink und Source als Argument, welche aus dem Level kommen.
                    //
                    val source = level.getSource()
                    val sinks = level.getSinks()
                    val graphSource = Source(
                        transform.graphX(source.getX()),
                        transform.graphY(source.getY()),
                        source.getElevation(),
                        source.getDirection(),
                        source.getSpawnRate(),
                        source.getColor(),
                        source.getSpawnCount(),
                        Graph()
                    )
                    val graphSinks = sinks.map { sink ->
                        Sink(
                            transform.graphX(sink.getX()),
                            transform.graphY(sink.getY()),
                            sink.getElevation(),
                            sink.getColor(),
                            sink.getReceivedCount(),
                            Graph()
                        )
                    }
                    println("Source: (${graphSource.getX()}, ${graphSource.getY()}), Sinks: ${graphSinks.map { "(${it.getX()}, ${it.getY()})" }}")
                    graph.orientEdgesTowardsSinks(graphSinks)
                    var path = graph.getBestPath(graphSource, graphSinks)
                    println("path: $path")
                    println("vorletzter Punkt auf dem Pfad: (${path[path.size - 2].getX()}, ${path[path.size - 2].getY()})")
                    println("letzter Punkt auf dem Pfad: (${path[path.size - 1].getX()}, ${path[path.size - 1].getY()})")
                    for (edge in graph.getEdges()){
                        if (edge.getStartPoint() == (path[path.size - 1])) {
                            edge.setWeight(1000.0)
                        }
                    }
                    path = graph.getBestPath(graphSource, graphSinks)
                    val vehicle = Vehicle(vehicleType, path[0], "yellow", 0, roadNetwork, path)
                    // simulate vehicle on the simulation layer
                    vehicle.drive(simulationLayer, 4.8, transform)
                }

                // TODO: preliminary function that can be called in a continuous updater later on,
                // TODO: whenever the graph doesn't have a sink. (not handled here for performance reasons)
                fun enableSimButton(enable : Boolean) {
                    enabledButton.visible = enable
                    disabledButton.visible = !enable
                    simButton.mouseEnabled = enable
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

// Uses the levels graph instead of constructors graph, if it isn't empty.
// Connects the source and sink to that graph if necessary
private fun prepareGraphForLevel(level: Level, detectedGraph: Graph, replaceExisting: Boolean): Graph {
    val levelGraph = level.getRoadNetwork().getGraph()
    val graph = if (!replaceExisting && levelGraph != null && levelGraph.getEdges().isNotEmpty()) {
        levelGraph
    } else {
        detectedGraph
    }
    if(graph.getEdges().isNotEmpty()) {
        level.attachGraph(graph)
    }
    connectEndpointsToGraph(level, graph)
    return graph
}

// Finds the closest point to the source and sink respectively and adds the missing edges
private fun connectEndpointsToGraph(level: Level, graph: Graph) {
    val source = level.getSource()
    val sink = level.getSink()

    findNearestRoadPoint(
        graph = graph,
        x = source.getX() + ENDPOINT_LENGTH / 2.0 * cos(source.getDirection() * PI / 180.0),
        y = source.getY() + ENDPOINT_LENGTH / 2.0 * sin(source.getDirection() * PI / 180.0),
        source = source,
        sink = sink
    )?.let { roadPoint ->
        addEdgeIfMissing(graph, source, roadPoint)
    }

    val sinkDirection = getSinkDirection(sink)
    findNearestRoadPoint(
        graph = graph,
        x = sink.getX() - ENDPOINT_LENGTH / 2.0 * cos(sinkDirection * PI / 180.0),
        y = sink.getY() - ENDPOINT_LENGTH / 2.0 * sin(sinkDirection * PI / 180.0),
        source = source,
        sink = sink
    )?.let { roadPoint ->
        addEdgeIfMissing(graph, roadPoint, sink)
    }
}

// Returns the closest point to (x, y) that is neither source nor sink
private fun findNearestRoadPoint(graph: Graph, x: Double, y: Double, source: Source, sink: Sink): Point? {
    return graph.getPoints()
        .filter { point -> point !== source && point !== sink }
        .minByOrNull { point ->
            val dx = point.getX() - x
            val dy = point.getY() - y
            sqrt(dx * dx + dy * dy)
        }
}

// Checks if any edge connects start- and end-point and creates a new edge between them if there isn't one
private fun addEdgeIfMissing(graph: Graph, start: Point, end: Point) {
    val edgeExists = graph.getEdges().any { edge ->
        edge.getStartPoint() === start && edge.getEndPoint() === end
    }
    if (!edgeExists) {
        graph.addEdge(Edge(start, end, distanceBetween(start, end), graph))
    }
}

private fun getSinkDirection(sink: Sink): Double {
    val screenWidth = UI.WINDOW_WIDTH * UI.SCALE
    val screenHeight = UI.WINDOW_HEIGHT * UI.SCALE

    return when {
        sink.getX() == 0.0 -> 180.0
        sink.getX() == screenWidth -> 0.0
        sink.getY() == 0.0 -> 270.0
        sink.getY() == screenHeight -> 90.0
        else -> 0.0
    }
}

private fun SContainer.drawLevel(level: Level) {
    // Draw source and sink from level
    val source = level.getSource()
    val sinks = level.getSinks()

    // TODO Can't be used because Level.sink and Level.source is set nullable. (for testing purpose)
    drawSource(source)
    sinks.forEach { sink -> drawSink(sink) }

}

private fun SContainer.drawSource(source: Source) {
    val posX = source.getX()
    val posY = source.getY()
    val directionDeg = source.getDirection()

    val rectWidth = ENDPOINT_LENGTH
    val rectHeight = ROAD_STROKE_WIDTH

    connectSourceWithStreet(source, posX, posY)

    container {
        x = posX
        y = posY
        rotation = Angle.fromDegrees(directionDeg)

        graphics {
            // Draw Rectangle
            fill(Colors.BLACK) {
                roundRect(-rectWidth / 2.0, -rectHeight / 2.0, rectWidth, rectHeight, 6.0)
            }
        }
        // Draw blue arrow
        graphics {
            val strokeInfo = StrokeInfo(thickness = 3.0)
            stroke(Colors.SKYBLUE, strokeInfo) { moveTo(-12.0, 0.0); lineTo(12.0, 0.0) }
            stroke(Colors.SKYBLUE, strokeInfo) { moveTo(12.0, 0.0); lineTo(4.0, -3.0) }
            stroke(Colors.SKYBLUE, strokeInfo) { moveTo(12.0, 0.0); lineTo(4.0, 3.0) }
        }
    }
}

private fun SContainer.connectSourceWithStreet(source: Source, posX: Double, posY: Double) {
    val rectWidth = ENDPOINT_LENGTH
    val directionDeg = source.getDirection()
    val directionRad = directionDeg * PI / 180.0
    val searchRadius = 30.0
    val streetWidth = ROAD_STROKE_WIDTH
    val linkPos = rectWidth / 2.0

    // World coordinates of the road start (arrow tip)
    val startWorldX = posX + linkPos * cos(directionRad)
    val startWorldY = posY + linkPos * sin(directionRad)

    // Search nearest graph point within searchRadius, excluding the source itself
    val nearestPoint = source.getGraph().getPoints()
        .filter { it !== source }
        .filter { p ->
            val dx = p.getX() - startWorldX
            val dy = p.getY() - startWorldY
            sqrt(dx * dx + dy * dy) <= searchRadius
        }
        .minByOrNull { p ->
            val dx = p.getX() - startWorldX
            val dy = p.getY() - startWorldY
            sqrt(dx * dx + dy * dy)
        }

    container {
        x = posX
        y = posY
        rotation = Angle.fromDegrees(directionDeg)

        // Draw road to nearest point before source rect (so rect renders on top)
        if (nearestPoint != null) {
            // Convert world point to local container coordinates
            val dx = nearestPoint.getX() - posX
            val dy = nearestPoint.getY() - posY
            val localX = dx * cos(directionRad) + dy * sin(directionRad)
            val localY = -dx * sin(directionRad) + dy * cos(directionRad)

            // Tension controls how long the curve stays in the source direction before bending
            val tension = sqrt((localX - linkPos) * (localX - linkPos) + localY * localY) / 2.0

            graphics {
                stroke(Colors.BLACK, StrokeInfo(thickness = streetWidth)) {
                    moveTo(linkPos - 4, 0.0)
                    cubicTo(
                        linkPos + tension, 0.0,   // P1: extends in source direction
                        localX - tension, localY,  // P2: arrives parallel to source direction
                        localX, localY
                    )
                }
            }
        }
    }
}

// Depending on the type and screen position, choose the right visual for the source or sink
private fun SContainer.drawSink(sink: Sink) {
    val posX = sink.getX()
    val posY = sink.getY()
    val screenWidth = UI.WINDOW_WIDTH * UI.SCALE
    val screenHeight = UI.WINDOW_HEIGHT * UI.SCALE
    // set street depending on direction parameter
    val rectWidth = ENDPOINT_LENGTH
    val rectHeight = ROAD_STROKE_WIDTH
    var directionDeg = 0.0

    // Throw Exception if position is not on screen edge
    val onEdge = posX == 0.0 || posX == screenWidth
        || posY == 0.0 || posY == screenHeight

    if (!onEdge) throw IllegalArgumentException(
        "Position ($posX, $posY) is not on screen Edge"
    )

    // init the angle depending on sccreenside
    if (posX == 0.0) { // Left Screen
        directionDeg = 180.0
    } else if (posX == UI.WINDOW_WIDTH * UI.SCALE) { // Right Screen

    } else if (posY == 0.0) { // Top Screen
        directionDeg = 270.0
    } else { // Bot Screen
        directionDeg = 90.0
    }

    // For rotated containers (top/bottom edges), width and height swap in world space
    val effectiveW = if (posY == 0.0 || posY == screenHeight) rectHeight else rectWidth
    val effectiveH = if (posY == 0.0 || posY == screenHeight) rectWidth else rectHeight

    // Clamp the center so the visual stays fully on screen
    val clampedX = (posX - effectiveW / 2).coerceIn(0.0, screenWidth - effectiveW) + effectiveW / 2
    val clampedY = (posY - effectiveH / 2).coerceIn(0.0, screenHeight - effectiveH) + effectiveH / 2

    connectSinkWithStreet(sink, clampedX, clampedY, directionDeg)

    container {
        x = clampedX
        y = clampedY
        rotation = Angle.fromDegrees(directionDeg)

        graphics {
            // Draw rectangle
            fill(Colors.BLACK) {
                roundRect(-rectWidth / 2.0, -rectHeight / 2.0, rectWidth, rectHeight, 6.0)
            }
        }
        // Draw blue arrow
        graphics {
            val strokeInfo = StrokeInfo(thickness = 3.0)
            stroke(Colors.SKYBLUE, strokeInfo) { moveTo(-12.0, 0.0); lineTo(12.0, 0.0) }
            stroke(Colors.SKYBLUE, strokeInfo) { moveTo(12.0, 0.0); lineTo(4.0, -3.0) }
            stroke(Colors.SKYBLUE, strokeInfo) { moveTo(12.0, 0.0); lineTo(4.0, 3.0) }
        }
    }
}

private fun SContainer.connectSinkWithStreet(sink: Sink, posX: Double, posY: Double, directionDeg: Double) {
    val rectWidth = ENDPOINT_LENGTH
    val directionRad = directionDeg * PI / 180.0
    val searchRadius = 30.0
    val streetWidth = ROAD_STROKE_WIDTH
    val linkPos = rectWidth / 2.0

    // World coordinates of the road start (opposite side of rect, away from screen edge)
    val startWorldX = posX - linkPos * cos(directionRad)
    val startWorldY = posY - linkPos * sin(directionRad)

    //Find nearest graph point within searchRadius, excluding the sink itself
    val nearestPoint = sink.getGraph().getPoints()
        .filter { it !== sink }
        .filter { p ->
            val dx = p.getX() - startWorldX
            val dy = p.getY() - startWorldY
            sqrt(dx * dx + dy * dy) <= searchRadius
        }
        .minByOrNull { p ->
            val dx = p.getX() - startWorldX
            val dy = p.getY() - startWorldY
            sqrt(dx * dx + dy * dy)
        }

    container {
        x = posX
        y = posY
        rotation = Angle.fromDegrees(directionDeg)

        if (nearestPoint != null) {
            // Convert world point to local container coordinates
            val dx = nearestPoint.getX() - posX
            val dy = nearestPoint.getY() - posY
            val localX = dx * cos(directionRad) + dy * sin(directionRad)
            val localY = -dx * sin(directionRad) + dy * cos(directionRad)

            val tension = sqrt((localX + linkPos) * (localX + linkPos) + localY * localY) / 2.0

            graphics {
                stroke(Colors.BLACK, StrokeInfo(thickness = streetWidth)) {
                    moveTo(-linkPos + 4, 0.0)
                    cubicTo(
                        -linkPos - tension, 0.0,
                        localX + tension, localY,
                        localX, localY
                    )
                }
            }
        }
    }
}

fun createRoadDetectionMainLevel(): Graph {
    return createRoadDetectionLevelFromImage(TEST_IMG_PATH)
}

/**
 * Creates a Graph from one road-detection input image.
 *
 * Arguments:
 * - imagePath: File path to the image that should be analyzed by RoadDetection.
 *
 * Returns:
 * - A Graph whose points and edges represent the detected road network.
 *
 * Behavior:
 * - Runs road detection on the image and receives graph-ready road segments.
 * - Converts those segments into model.Point and model.Edge objects.
 * - Uses segment-based graph construction so crossings and branches do not become one incorrect polyline.
 */
fun createRoadDetectionLevelFromImage(imagePath: String): Graph {
    val graph = Graph()
    val roadSegments = detectRoadSegmentsFromImage(imagePath)
    addRoadSegmentsToGraph(roadSegments, graph)

    //val firstRoadPoint = roadPoints.firstOrNull() ?: RoadPoint(80.0, 120.0)
    //val lastRoadPoint = roadPoints.lastOrNull() ?: RoadPoint(720.0, 120.0)
    //val source = Source(firstRoadPoint.x, firstRoadPoint.y, 0.0, 1.0, "red", 0, graph)
    //val sink = Sink(lastRoadPoint.x, lastRoadPoint.y, "red", 0, graph)
    return graph
    //return Level(1, "Detected road", sink, source)
}

/**
 * Loads an image and detects its red roads as separate graph-ready segments.
 *
 * Arguments:
 * - imagePath: File path to the source image.
 *
 * Returns:
 * - A list of road segments. Each inner list contains ordered RoadPoint values in centimeters.
 *
 * Behavior:
 * - Reads the image with OpenCV imread.
 * - Delegates the image-processing work to RoadDetection.detectRoadSegmentsRed.
 * - Keeps crossings and branches as separate segment endpoints instead of forcing all roads into one path.
 */
private fun detectRoadSegmentsFromImage(imagePath: String): List<List<RoadPoint>> {
    val image = imread(imagePath)
    return RoadDetection().detectRoadSegmentsRed(image)
}

private fun detectRoadPointsFromImage(imagePath: String): List<RoadPoint> {
    val image = imread(imagePath)
    return RoadDetection().detectRoadPolylineRed(image)
}

/**
 * Converts detected road segments into the domain Graph structure used by the game view.
 *
 * Arguments:
 * - roadSegments: Segment lists returned by RoadDetection. Each segment is an ordered road piece.
 * - graph: Graph instance that should receive the generated points and edges.
 *
 * Returns:
 * - Nothing. The provided graph is modified in place.
 *
 * Behavior:
 * - Reuses existing graph points when a new segment endpoint is very close to an already-created point.
 * - This merges branch and crossing coordinates that may differ by a fraction because they came from pixels.
 * - Creates one Edge for every consecutive pair of points inside each segment.
 * - Avoids connecting the end of one independent segment to the start of another unrelated segment.
 */
private fun addRoadSegmentsToGraph(roadSegments: List<List<RoadPoint>>, graph: Graph) {
    val graphPoints = mutableListOf<Point>()

    /**
     * Finds an existing graph point near the detected road point or creates a new one.
     *
     * Arguments:
     * - roadPoint: Detected road coordinate in centimeters.
     *
     * Returns:
     * - A model.Point that belongs to the target graph.
     *
     * Behavior:
     * - Uses a small distance tolerance to merge nearly identical points at crossings and branches.
     * - Creates and remembers a new Point only when no existing point is close enough.
     */
    fun getOrCreateGraphPoint(roadPoint: RoadPoint): Point {
        val existingPoint = graphPoints.firstOrNull { point ->
            val dx = point.getX() - roadPoint.x
            val dy = point.getY() - roadPoint.y
            sqrt(dx * dx + dy * dy) <= 1.0
        }

        if (existingPoint != null) return existingPoint

        val graphPoint = Point(roadPoint.x, roadPoint.y, 0, graph)
        graphPoints.add(graphPoint)
        return graphPoint
    }

    // Each segment is already ordered from one graph node to another, so zipWithNext can safely create
    // edges within that segment without accidentally connecting independent roads.
    for (segment in roadSegments) {
        segment.zipWithNext { startRoadPoint, endRoadPoint ->
            val startPoint = getOrCreateGraphPoint(startRoadPoint)
            val endPoint = getOrCreateGraphPoint(endRoadPoint)
            if (startPoint !== endPoint) {
                val weight = distanceBetween(startPoint, endPoint)
                graph.addEdge(Edge(startPoint, endPoint, weight, graph))
            }
        }
    }
}

private fun addPolylineToGraph(polyline: List<RoadPoint>, graph: Graph) {
    if (polyline.isEmpty()) return

    val graphPoints = polyline.map { Point(it.x, it.y, 0,graph) }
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
    val source = Source(80.0, 120.0, 0,0.0, 1.0, "red", 0, graph)
    val sink = Sink(720.0, 120.0, 0,"red", 0, graph)
    return Level(id, description, listOf(sink), source)
}
