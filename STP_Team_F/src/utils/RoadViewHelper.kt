package utils

import RoadDetection.JavaCV.RoadDetection
import RoadDetection.JavaCV.RoadPoint
import korlibs.image.color.Colors
import korlibs.korge.view.Container
import korlibs.korge.view.graphics
import korlibs.korge.view.image
import korlibs.math.geom.Angle
import korlibs.math.geom.vector.StrokeInfo
import model.Edge
import model.Graph
import model.Level
import model.Point
import model.Sink
import model.Source
import org.bytedeco.opencv.global.opencv_imgcodecs.imread
import scenes.ENDPOINT_LENGTH
import scenes.ROAD_STROKE_WIDTH
import scenes.TEST_IMG_PATH
import service.drawGraphToBitmap
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

fun Container.startLevel(
    level: Level,
    graph: Graph,
) {
    val graph = prepareGraphForLevel(level, graph, false)
    drawLevel(level, graph)
}


// =========== //
// Graph logic //
// =========== //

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


// ====================== //
// Display level elements //
// ====================== //

fun Container.drawLevel(level: Level, graph: Graph) {
    // Draw the level graph
    graph.let {
        image(drawGraphToBitmap(it, UI.WINDOW_WIDTH, UI.WINDOW_HEIGHT))
    }

    // Draw source and sink from level
    val source = level.getSource()
    val sink = level.getSink()

    drawSource(source)
    drawSink(sink)
}

private fun Container.drawSource(source: Source) {
    val posX = source.getX()
    val posY = source.getY()
    val directionDeg = source.getDirection()

    renderSource(posX, posY, directionDeg)
    drawNearestRoad(source, posX, posY, directionDeg)
}

// Depending on the type and screen position, choose the right visual for the source or sink
private fun Container.drawSink(sink: Sink) {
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

    renderSink(clampedX, clampedY, directionDeg, rectWidth, rectHeight)
    drawNearestRoad(sink, clampedX, clampedY, directionDeg)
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

fun createRoadDetectionLevelFromImage(imagePath: String = TEST_IMG_PATH): Graph {
    val graph = Graph()
    val roadPoints = detectRoadPointsFromImage(imagePath)
    print(roadPoints)
    addPolylineToGraph(roadPoints, graph)
    return graph
}

private fun detectRoadPointsFromImage(imagePath: String): List<RoadPoint> {
    val image = imread(imagePath)
    return RoadDetection().detectRoadPolylineRed(image)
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
