package service

import korlibs.image.bitmap.Bitmap
import korlibs.image.bitmap.NativeImage
import korlibs.image.bitmap.context2d
import korlibs.image.color.Colors
import korlibs.korge.view.Container
import korlibs.korge.view.image
import korlibs.math.geom.vector.LineCap
import korlibs.math.geom.vector.LineJoin
import model.Graph
import model.Level
import model.Sink
import model.Source
import utils.UI
import kotlin.math.max

const val TEST_IMG_PATH = "src/RoadDetection/resources/road_example_1.png"
const val ROAD_STROKE_WIDTH = 7.0
const val ENDPOINT_LENGTH = 40.0

data class GraphScreenTransform(
    private val minX: Double,
    private val minY: Double,
    private val scale: Double,
    private val offsetX: Double,
    private val offsetY: Double
) {
    fun screenX(worldX: Double): Double = offsetX + (worldX - minX) * scale
    fun screenY(worldY: Double): Double = offsetY + (worldY - minY) * scale
    fun graphX(screenX: Double): Double = (screenX - offsetX) / scale + minX
    fun graphY(screenY: Double): Double = (screenY - offsetY) / scale + minY
}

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
    sinks.forEach { sink -> drawSink(sink)}

    return GraphVals(transform, graphSource, graphSinks)
}

fun createGraphScreenTransform(graph: Graph, width: Int, height: Int, padding: Double = 10.0): GraphScreenTransform {
    val points = graph.getPoints().filter { it !is Source && it !is Sink }
    // TODO: NEW DOMAIN MODEL
    //if (points!!.isEmpty()) return null

    val minX = points.minOf { it.getX() }
    val maxX = points.maxOf { it.getX() }
    val minY = points.minOf { it.getY() }
    val maxY = points.maxOf { it.getY() }
    val graphWidth = max(1.0, maxX - minX)
    val graphHeight = max(1.0, maxY - minY)
    val scale = minOf((width - 2 * padding) / graphWidth, (height - 2 * padding) / graphHeight)
    val offsetX = (width - graphWidth * scale) / 2.0
    val offsetY = (height - graphHeight * scale) / 2.0

    return GraphScreenTransform(minX, minY, scale, offsetX, offsetY)
}

// Function that creates a bitmap of all the edges from a Graph
fun drawGraphToBitmap(graph: Graph, width: Int, height: Int): Bitmap {
    // Use NativeImage to store the bitmap in order to increase performance
    val bitmapImg = NativeImage(width, height)
    val transform = createGraphScreenTransform(graph, width, height)

    // Open a separate drawing context in order to use vector graphics.
    bitmapImg.context2d {
        // Clear background.
        fillStyle = Colors.TRANSPARENT
        fillRect(0, 0, width, height)

        // Set the style of the lines that represent the streets.
        val streetWidth = 7.0
        lineWidth = streetWidth
        lineCap = LineCap.ROUND
        lineJoin = LineJoin.ROUND
        strokeStyle = Colors.BLACK

        // Create one big path.
        beginPath()
        // For every edge in the graph
        for (edge in graph.getEdges()) {
            // get the coordinates of the start- and endpoint
            val startPoint = edge.getStartPoint()
            val target = edge.getEndPoint()

            // and add a line between them to the path.
            moveTo(transform.screenX(startPoint.getX()), transform.screenY(startPoint.getY()))
            lineTo(transform.screenX(target.getX()), transform.screenY(target.getY()))
        }
        // Finally draw the path that contains all edges.
        stroke()
    }
    return bitmapImg
}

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
