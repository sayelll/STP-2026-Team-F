package utils

import RoadDetection.JavaCV.RoadDetection
import RoadDetection.JavaCV.RoadPoint
import korlibs.image.color.Colors
import korlibs.korge.view.Container
import korlibs.korge.view.container
import korlibs.korge.view.graphics
import korlibs.korge.view.image
import korlibs.math.geom.Angle
import korlibs.math.geom.getX
import korlibs.math.geom.getY
import korlibs.math.geom.vector.StrokeInfo
import model.Edge
import model.Graph
import model.Level
import model.Point
import model.Sink
import model.Source
import org.bytedeco.opencv.global.opencv_imgcodecs.imread
import service.GraphScreenTransform
import service.createGraphScreenTransform
import service.drawGraphToBitmap
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

const val TEST_IMG_PATH = "src/RoadDetection/resources/Road.png"
const val ROAD_STROKE_WIDTH = 7.0
const val ENDPOINT_LENGTH = 40.0

data class GraphVals(val transform: GraphScreenTransform, val graphSource: Source, val graphSinks: List<Sink>)

fun Container.startLevel(
    level: Level,
    graph: Graph,
): GraphVals {
    val graph = prepareGraphForLevel(level, graph, false)
    val transform = createGraphScreenTransform(graph, UI.WINDOW_WIDTH, UI.WINDOW_HEIGHT)
    updateEndpointScreenCoordinates(level, transform)
    val source = level.getSource()
    val sinks = level.getSinks()
    val graphSource = Source(
        x = transform.graphX(source.getScreenX()),
        y = transform.graphY(source.getScreenY()),
        elevation = source.getElevation(),
        direction = source.getDirection(),
        spawnRate = source.getSpawnRate(),
        color = source.getColor(),
        spawnCount = source.getSpawnCount(),
        maxSpawnCount = source.getMaxSpawnCount(),
        vehicleSpawnQueue = source.getVehicleSpawnQueue().toMutableList(),
        spawnTimer = source.getSpawnTimer(),
        graph = Graph(),
        screenX = source.getScreenX(),
        screenY = source.getScreenY()
    )
    val graphSinks = sinks.map { sink ->
        Sink(
            x = transform.graphX(sink.getScreenX()),
            y = transform.graphY(sink.getScreenY()),
            elevation = sink.getElevation(),
            color = sink.getColor(),
            receivedCount = sink.getReceivedCount(),
            graph = Graph(),
            screenX = sink.getScreenX(),
            screenY = sink.getScreenY()
        )
    }
    graph.orientEdgesFromSources(listOf(graphSource))

    // Draw the level graph
    image(drawGraphToBitmap(graph, UI.WINDOW_WIDTH, UI.WINDOW_HEIGHT))

    // Draw source and sink from level
    drawSource(level.getSource())
    drawSink(level.getSinks())

    return GraphVals(transform, graphSource, graphSinks)
}


// =========== //
// Graph logic //
// =========== //

// Uses the levels graph instead of constructors graph, if it isn't empty.
private fun prepareGraphForLevel(level: Level, detectedGraph: Graph, replaceExisting: Boolean): Graph {
    val levelGraph = level.getRoadNetwork().getGraph()
    val graph = if (!replaceExisting && levelGraph != null && levelGraph.getEdges().isNotEmpty()) {
        levelGraph
    } else {
        detectedGraph
    }
    if (graph.getEdges().isNotEmpty()) {
        level.attachGraph(graph)
    }
    return graph
}

private fun updateEndpointScreenCoordinates(level: Level, transform: GraphScreenTransform) {
    val source = level.getSource()
    if (source.getScreenX() < 0.0) {
        source.setScreenX(transform.screenX(source.getX()))
    }
    if (source.getScreenY() < 0.0) {
        source.setScreenY(transform.screenY(source.getY()))
    }

    level.getSinks().forEach { sink ->
        if (sink.getScreenX() < 0.0) {
            sink.setScreenX(transform.screenX(sink.getX()))
        }
        if (sink.getScreenY() < 0.0) {
            sink.setScreenY(transform.screenY(sink.getY()))
        }
    }
}

private fun getSinkDirection(sink: Sink): Double {
    val screenWidth = UI.WINDOW_WIDTH * UI.SCALE
    val screenHeight = UI.WINDOW_HEIGHT * UI.SCALE

    return when {
        sink.getScreenX() == 0.0 -> 180.0
        sink.getScreenX() == screenWidth -> 0.0
        sink.getScreenY() == 0.0 -> 270.0
        sink.getScreenY() == screenHeight -> 90.0
        else -> 0.0
    }
}


// ====================== //
// Display level elements //
// ====================== //

private fun Container.drawSource(source: Source) {
    val posX = source.getX()
    val posY = source.getY()
    val directionDeg = source.getDirection()

    container { renderSource(posX, posY, directionDeg) }
    container { drawNearestRoad(source, posX, posY, directionDeg) }
}

// Depending on the type and screen position, choose the right visual for the source or sink
private fun Container.drawSink(sinks: List<Sink>) {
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

    // init the angle depending on screen side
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

    container { renderSink(clampedX, clampedY, directionDeg, rectWidth, rectHeight) }
    container { drawNearestRoad(sink, clampedX, clampedY, directionDeg) }
}

private fun Container.drawNearestRoad(
    point: Point,
    posX: Double,
    posY: Double,
    directionDeg: Double
) {
    x = posX
    y = posY
    rotation = Angle.fromDegrees(directionDeg)

    val streetWidth = ROAD_STROKE_WIDTH
    val linkPos = ENDPOINT_LENGTH / 2.0
    val directionRad = directionDeg * PI / 180.0

    // World coordinates of the road start (opposite side of rect, away from screen edge)
    val startWorldX = posX - linkPos * cos(directionRad)
    val startWorldY = posY - linkPos * sin(directionRad)

    val nearestPoint = nearestPoint(point, startWorldX, startWorldY)

    if (nearestPoint != null) {
        // Convert world point to local container coordinates
        val dx = nearestPoint.getX() - posX
        val dy = nearestPoint.getY() - posY
        val localX = dx * cos(directionRad) + dy * sin(directionRad)
        val localY = -dx * sin(directionRad) + dy * cos(directionRad)

        val tension = sqrt((localX + linkPos) * (localX + linkPos) + localY * localY) / 2.0

        val c1x = if (point is Source) linkPos + tension else -linkPos - tension
        val c2x = if (point is Source) localX - tension else localX + tension

        graphics {
            stroke(Colors.BLACK, StrokeInfo(thickness = streetWidth)) {
                moveTo(-linkPos + 4, 0.0)
                cubicTo(
                    c1x, 0.0,
                    c2x, localY,
                    localX, localY
                )
            }
        }
    }
}

private fun nearestPoint(
    point: Point,
    startWorldX : Double,
    startWorldY : Double
) : Point? {
    val searchRadius = 30.0
    val result = point.getGraph().getPoints()
        .filter { it !== point }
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
    return result
}


// ============== //
// Road Detection //
// ============== //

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
fun createRoadDetectionLevelFromImage(imagePath: String = TEST_IMG_PATH): Graph {
    val graph = Graph()
    val roadPoints = detectRoadPointsFromImage(imagePath)
    addPolylineToGraph(roadPoints, graph)
    return graph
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

    val graphPoints = polyline.map { Point(it.x, it.y, 0, graph) }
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
