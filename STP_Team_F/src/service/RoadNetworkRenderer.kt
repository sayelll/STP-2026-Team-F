package service

import korlibs.image.bitmap.Bitmap
import korlibs.image.bitmap.NativeImage
import korlibs.image.bitmap.context2d
import korlibs.image.color.Colors
import korlibs.image.text.TextAlignment
import korlibs.korge.input.onClick
import korlibs.korge.view.Container
import korlibs.korge.view.text
import korlibs.korge.view.circle
import korlibs.korge.view.container
import korlibs.korge.view.graphics
import korlibs.korge.view.image
import korlibs.korge.view.position
import korlibs.korge.view.roundRect
import korlibs.korge.view.xy
import korlibs.math.geom.Angle
import korlibs.math.geom.RectCorners
import korlibs.math.geom.Size2D
import korlibs.math.geom.vector.LineCap
import korlibs.math.geom.vector.LineJoin
import korlibs.math.geom.vector.StrokeInfo
import model.Graph
import model.Level
import model.Point
import model.Sink
import model.Source
import model.VehicleType
import utils.Constants
import utils.UI
import utils.renderSink
import utils.renderSource
import javax.xml.crypto.dsig.Transform
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.sin
import kotlin.math.sqrt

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

    /**
     * Converts a distance from screen pixels into graph coordinate units.
     *
     * Input: [screenDistance] - distance measured in screen pixels.
     * Output: Equivalent distance in graph coordinates.
     */
    fun graphDistance(screenDistance: Double): Double = screenDistance / scale
}

data class GraphVals(
    val transform: GraphScreenTransform,
    val graph: Graph,
    val graphSources: List<Source>,
    val graphSinks: List<Sink>,
    val simulationLayer: Container,
    var conts: List<SourceDrawContainers>,
    val warningLayer: Container
)

data class SourceDrawContainers(
    val root: Container, val configWindows: List<Container>
)

fun Container.startLevel(
    level: Level,
    graph: Graph,
): GraphVals {
    val graph = prepareGraphForLevel(level, graph, false)
    val transform = createGraphScreenTransform(graph, UI.WINDOW_WIDTH, UI.WINDOW_HEIGHT)
    updateEndpointScreenCoordinates(level, transform)
    val sources = level.getSources()
    val sinks = level.getSinks()
    val graphSources = sources.map { source ->
        Source(
            x = transform.graphX(source.getScreenX()),
            y = transform.graphY(source.getScreenY()),
            elevation = source.getElevation(),
            direction = source.getDirection(),
            spawnRate = source.getSpawnRate(),
            spawnCount = source.getSpawnCount(),
            maxSpawnCount = source.getMaxSpawnCount(),
            vehicleSpawnQueue = source.getVehicleSpawnQueue().toMutableList(),
            spawnTimer = source.getSpawnTimer(),
            graph = Graph(),
            screenX = source.getScreenX(),
            screenY = source.getScreenY()
        )
    }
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
    graph.orientEdgesFromSources(graphSources, graphSinks)

    // Draw the level graph
    image(drawGraphToBitmap(graph, UI.WINDOW_WIDTH, UI.WINDOW_HEIGHT))

    val simulationLayer = container()

    // Draw sources and sinks from level
    val drawContainers = sources.map { source -> drawSource(source) }
    sinks.forEach { sink -> drawSink(sink) }

    val warningLayer = container()
    return GraphVals(transform, graph, graphSources, graphSinks, simulationLayer, drawContainers, warningLayer)
}

private fun Container.drawSource(source: Source): SourceDrawContainers {
    val posX = source.getScreenX()
    val posY = source.getScreenY()
    val directionDeg = source.getDirection()
    val root = container { }

    val configWindowWidth = 160.0
    val colorWindowHeight = 45.0
    val typeWindowHeight = 70.0
    val margin = 10.0

    val configWindowX = if (
        posX + configWindowWidth > UI.WINDOW_WIDTH - margin
    ) {
        posX - configWindowWidth
    } else {
        posX
    }

    val colorWindowY = (posY - 140.0).coerceIn(
        margin,
        UI.WINDOW_HEIGHT - colorWindowHeight - typeWindowHeight - margin
    )

    val typeWindowY = colorWindowY + colorWindowHeight + 5.0

    val spawnConfig = SourceConfigService(source, "Spawnrate").apply {
        xy(5, 25)
    }
    ///
    /// RED
    ///

    val redCarConfig = SourceConfigService(source, "Red Cars", VehicleType.REDCAR).apply {
        xy(5, 10)
    }
    val redBikeConfig = SourceConfigService(source, "Red Bikes", VehicleType.REDMOTORCYCLE).apply {
        xy(5, 30)
    }
    val redTruckConfig = SourceConfigService(source, "Red Trucks", VehicleType.REDTRUCK).apply {
        xy(5, 50)
    }

    ///
    /// BLUE
    ///
    val blueCarConfig = SourceConfigService(source, "Blue Cars", VehicleType.BLUECAR).apply {
        xy(5, 10)
    }
    val blueBikeConfig = SourceConfigService(source, "Blue Bikes", VehicleType.BLUEMOTORCYCLE).apply {
        xy(5, 30)
    }
    val blueTruckConfig = SourceConfigService(source, "Blue Trucks", VehicleType.BLUETRUCK).apply {
        xy(5, 50)
    }
    ///
    /// YELLOW
    ///
    val yellowCarConfig = SourceConfigService(source, "Yellow Cars", VehicleType.YELLOWCAR).apply {
        xy(5, 10)
    }
    val yellowBikeConfig = SourceConfigService(source, "Yellow Bikes", VehicleType.YELLOWMOTORCYCLE).apply {
        xy(5, 30)
    }
    val yellowTruckConfig = SourceConfigService(source, "Yellow Trucks", VehicleType.YELLOWTRUCK).apply {
        xy(5, 50)
    }
    ///
    /// GREEN
    ///
    val greenCarConfig = SourceConfigService(source, "Green Cars", VehicleType.GREENCAR).apply {
        xy(5, 10)
    }
    val greenBikeConfig = SourceConfigService(source, "Green Bikes", VehicleType.GREENMOTORCYCLE).apply {
        xy(5, 30)
    }
    val greenTruckConfig = SourceConfigService(source, "Green Trucks", VehicleType.GREENTRUCK).apply {
        xy(5, 50)
    }
    ///
    /// Window - Red
    ///
    val configWindowRed = root.container {
        position(configWindowX, typeWindowY)
        roundRect(
            Size2D(160.0, 70.0), RectCorners(8.0, 8.0, 8.0, 8.0), Colors.LIGHTGRAY
        )

        addChild(redCarConfig)
        addChild(redBikeConfig)
        addChild(redTruckConfig)

        visible = false
    }
    ///
    /// Window - Blue
    ///
    val configWindowBlue = root.container {
        position(configWindowX, typeWindowY)
        roundRect(
            Size2D(160.0, 70.0), RectCorners(8.0, 8.0, 8.0, 8.0), Colors.LIGHTGRAY
        )
        addChild(blueCarConfig)
        addChild(blueBikeConfig)
        addChild(blueTruckConfig)

        visible = false
    }
    ///
    /// Window - Yellow
    ///
    val configWindowYellow = root.container {
        position(configWindowX, typeWindowY)
        roundRect(
            Size2D(160.0, 70.0), RectCorners(8.0, 8.0, 8.0, 8.0), Colors.LIGHTGRAY
        )
        addChild(yellowCarConfig)
        addChild(yellowBikeConfig)
        addChild(yellowTruckConfig)

        visible = false
    }
    ///
    /// Window - Green
    ///
    val configWindowGreen = root.container {
        position(configWindowX, typeWindowY)
        roundRect(
            Size2D(160.0, 70.0), RectCorners(8.0, 8.0, 8.0, 8.0), Colors.LIGHTGRAY
        )
        addChild(greenCarConfig)
        addChild(greenBikeConfig)
        addChild(greenTruckConfig)

        visible = false
    }

    ///
    ///
    ///

    val configWindowColors = root.container {
        position(configWindowX, colorWindowY)
        roundRect(
            Size2D(160.0, 45.0), RectCorners(8.0, 8.0, 8.0, 8.0), Colors.LIGHTGRAY
        )
        addChild(spawnConfig)

        // Kreis 1
        circle(radius = 8.0) {
            x = 20.0
            y = 5.5
            fill = Colors.RED

            onClick {
                configWindowRed.visible = !configWindowRed.visible
                configWindowBlue.visible = false
                configWindowGreen.visible = false
                configWindowYellow.visible = false
            }
        }

        // Kreis 2
        circle(radius = 8.0) {
            x = 55.0
            y = 5.5
            fill = Colors.BLUE

            onClick {
                configWindowBlue.visible = !configWindowBlue.visible
                configWindowRed.visible = false
                configWindowGreen.visible = false
                configWindowYellow.visible = false
            }
        }

        // Kreis 3
        circle(radius = 8.0) {
            x = 90.0
            y = 5.5
            fill = Colors.YELLOW

            onClick {
                configWindowYellow.visible = !configWindowYellow.visible
                configWindowRed.visible = false
                configWindowGreen.visible = false
                configWindowBlue.visible = false
            }
        }

        // Kreis 4
        circle(radius = 8.0) {
            x = 125.0
            y = 5.5
            fill = Colors.GREEN

            onClick {
                configWindowGreen.visible = !configWindowGreen.visible
                configWindowRed.visible = false
                configWindowBlue.visible = false
                configWindowYellow.visible = false
            }
        }

        visible = false
    }


    root.container { drawNearestRoad(source, posX, posY, directionDeg) }
    root.container {
        renderSource(posX, posY, directionDeg)
        onClick {
            configWindowColors.visible = !configWindowColors.visible
            configWindowGreen.visible = false
            configWindowRed.visible = false
            configWindowBlue.visible = false
            configWindowYellow.visible = false

            redCarConfig.update()
            redCarConfig.update(0)
            redBikeConfig.update()
            redBikeConfig.update(0)
            redTruckConfig.update()
            redTruckConfig.update(0)

            blueCarConfig.update()
            blueCarConfig.update(0)
            blueBikeConfig.update()
            blueBikeConfig.update(0)
            blueTruckConfig.update()
            blueTruckConfig.update(0)

            yellowCarConfig.update()
            yellowCarConfig.update(0)
            yellowBikeConfig.update()
            yellowBikeConfig.update(0)
            yellowTruckConfig.update()
            yellowTruckConfig.update(0)

            greenCarConfig.update()
            greenCarConfig.update(0)
            greenBikeConfig.update()
            greenBikeConfig.update(0)
            greenTruckConfig.update()
            greenTruckConfig.update(0)
        }
    }
    return SourceDrawContainers(
        root = root, configWindows = listOf(
            configWindowColors, configWindowRed, configWindowBlue, configWindowYellow, configWindowGreen
        )
    )
}

fun Container.refreshConnectionWarnings(
    graphSources: List<Source>, graphSinks: List<Sink>, graph: Graph, transform: GraphScreenTransform
) {
    removeChildren()

    // Generate warning sign for unconnected source/sink
    val (unconnectedSources, unreachableSinks) = graph.getUnconnectedEndpoints(graphSources, graphSinks)
    graphSources.forEach { graphSource ->
        if (graphSource in unconnectedSources) drawConnectionWarning(graphSource.getScreenX(), graphSource.getScreenY())
    }
    graphSinks.forEach { graphSink ->
        if (graphSink in unreachableSinks) drawConnectionWarning(graphSink.getScreenX(), graphSink.getScreenY())
    }

    // Generate warning sign for dead ends
    val deadEnds = graph.getDeadEndsPoints(graphSources, graphSinks)
    deadEnds.forEach { point ->
        drawConnectionWarning(transform.screenX(point.getX()), transform.screenY(point.getY()))
    }

    // Generate warning sign for unvalid sinks / sources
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
    val sinksAreValid = graphSinks.all { graphSink ->
        graph.isEndpointCloseToRoadAndAligned(
            endpoint = graphSink,
            directionDegrees = sinkDirectionDegrees(graphSink),
            maxDistance = maxEndpointDistance,
            maxAngleDifferenceDegrees = maxEndpointAngleDifference
        )
    }
    // write warnsign on invalid sources / sinks
    if (!sourcesAreValid || !sinksAreValid) {
        graphSources.forEach { source ->
            if (!graph.isEndpointCloseToRoadAndAligned(
                endpoint = source,
                directionDegrees = source.getDirection(),
                maxDistance = maxEndpointDistance,
                maxAngleDifferenceDegrees = maxEndpointAngleDifference
            )) drawConnectionWarning(source.getScreenX(), source.getScreenY())
        }
        graphSinks.forEach { graphSink ->
            if (!graph.isEndpointCloseToRoadAndAligned(
                endpoint = graphSink,
                directionDegrees = sinkDirectionDegrees(graphSink),
                maxDistance = maxEndpointDistance,
                maxAngleDifferenceDegrees = maxEndpointAngleDifference
            )) drawConnectionWarning(graphSink.getScreenX(), graphSink.getScreenY())
        }
    }
}

private fun Container.drawConnectionWarning(posX: Double, posY: Double) {
    val warningSignSize = 24
    val screenWidth = UI.WINDOW_WIDTH * UI.SCALE
    val screenHeight = UI.WINDOW_HEIGHT * UI.SCALE

    text("!", warningSignSize, Colors.RED, alignment = TextAlignment.MIDDLE_CENTER) {
        when {
            // ScreenEdgePoints
            posY == 0.0 && posX <= screenWidth / 2 -> xy(posX + textSize, posY + textSize / 2)
            posY == 0.0 && screenWidth / 2 < posX -> xy(posX - textSize, posY - textSize / 2)

            posX == screenWidth && posY <= screenHeight / 2 -> xy(posX - textSize / 2, posY + textSize)
            posX == screenWidth && screenHeight / 2 < posY -> xy(posX - textSize / 2, posY - textSize)

            posY == screenHeight && screenWidth / 2 <= posX -> xy(posX - textSize, posY - textSize / 2)
            posY == screenHeight && posX < screenWidth / 2 -> xy(posX + textSize, posY - textSize / 2)

            posX == 0.0 && screenHeight / 2 <= posY -> xy(posX + textSize / 2, posY - textSize)
            posX == 0.0 && posY <= screenHeight / 2 -> xy(posX + textSize / 2, posY + textSize)

            // Source near top edge
            0.0 < posY && posY <= textSize && posX <= screenWidth / 2 -> xy(posX + textSize, posY)
            0.0 < posY && posY <= textSize && screenWidth / 2 < posX -> xy(posX - textSize, posY)

            // Else case for source
            else -> xy(posX, posY - textSize)
        }
    }
}

// Depending on the type and screen position, choose the right visual for the source or sink
private fun Container.drawSink(sink: Sink) {
    val posX = sink.getScreenX()
    val posY = sink.getScreenY()
    val directionDeg = sinkDirectionDegrees(sink)

    container { drawNearestRoad(sink, posX, posY, directionDeg) }
    container { renderSink(posX, posY, directionDeg, sink.getColor()) }
}

/**
 * Determines the outward-facing direction of a sink from its screen-edge position.
 *
 * Input: [sink] - sink with screen coordinates on one of the window edges.
 * Output: Direction in degrees used for drawing and endpoint alignment checks.
 */
fun sinkDirectionDegrees(sink: Sink): Double {
    val posX = sink.getScreenX()
    val posY = sink.getScreenY()
    val screenWidth = UI.WINDOW_WIDTH * UI.SCALE
    val screenHeight = UI.WINDOW_HEIGHT * UI.SCALE

    val onEdge = posX == 0.0 || posX == screenWidth || posY == 0.0 || posY == screenHeight

    if (!onEdge) throw IllegalArgumentException(
        "Position ($posX, $posY) is not on screen Edge"
    )

    return when {
        posX == 0.0 -> 180.0
        posX == screenWidth -> 0.0
        posY == 0.0 -> 270.0
        else -> 90.0
    }
}

private fun Container.drawNearestRoad(
    point: Point, posX: Double, posY: Double, directionDeg: Double
) {
    x = posX
    y = posY
    rotation = Angle.fromDegrees(directionDeg)

    val streetWidth = Constants.ROAD_RENDERER_STROKE_WIDTH
    val linkPos = Constants.ROAD_RENDERER_ENDPOINT_LENGTH / 2.0
    val directionRad = directionDeg * PI / 180.0

    // World coordinates of the road start (opposite side of rect, away from screen edge)
    val startWorldX = if (point is Source) posX + linkPos * cos(directionRad) else posX - linkPos * cos(directionRad)
    val startWorldY = if (point is Source) posY + linkPos * sin(directionRad) else posY - linkPos * sin(directionRad)

    val nearestPoint = nearestPoint(point, startWorldX, startWorldY)

    if (nearestPoint != null) {
        // Convert world point to local container coordinates
        val dx = nearestPoint.getX() - posX
        val dy = nearestPoint.getY() - posY
        val localX = dx * cos(directionRad) + dy * sin(directionRad)
        val localY = -dx * sin(directionRad) + dy * cos(directionRad)

        // Tension controls how long the curve stays in the source direction before bending
        val tension =
            if (point is Source) sqrt((localX - linkPos) * (localX - linkPos) + localY * localY) / 2.0 else sqrt((localX + linkPos) * (localX + linkPos) + localY * localY) / 2.0

        val moveX = if (point is Source) {
            linkPos - Constants.ROAD_RENDERER_ENDPOINT_TRIM
        } else {
            -linkPos + Constants.ROAD_RENDERER_ENDPOINT_TRIM
        }
        val c1x = if (point is Source) linkPos + tension else -linkPos - tension
        val c2x = if (point is Source) localX - tension else localX + tension

        val roadColor = roadColorForElevation(maxOf(point.getElevation(), nearestPoint.getElevation()))

        graphics {
            stroke(roadColor, StrokeInfo(thickness = streetWidth)) {
                moveTo(moveX, 0.0)
                cubicTo(
                    c1x, 0.0, c2x, localY, localX, localY
                )
            }
        }
    }
}

private fun nearestPoint(
    point: Point, startWorldX: Double, startWorldY: Double
): Point? {
    val searchRadius = Constants.ROAD_RENDERER_NEAREST_ROAD_SEARCH_RADIUS
    val result = point.getGraph().getPoints().filter { it !== point }.filter { p ->
            val dx = p.getX() - startWorldX
            val dy = p.getY() - startWorldY
            sqrt(dx * dx + dy * dy) <= searchRadius
        }.minByOrNull { p ->
            val dx = p.getX() - startWorldX
            val dy = p.getY() - startWorldY
            sqrt(dx * dx + dy * dy)
        }
    return result
}

fun createGraphScreenTransform(
    graph: Graph, width: Int, height: Int, padding: Double = Constants.ROAD_RENDERER_GRAPH_PADDING
): GraphScreenTransform {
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
        lineWidth = Constants.ROAD_RENDERER_STROKE_WIDTH
        lineCap = LineCap.ROUND
        lineJoin = LineJoin.ROUND

        // For every edge in the graph
        for (edge in graph.getEdges()) {
            // get the coordinates of the start- and endpoint
            val startPoint = edge.getStartPoint()
            val target = edge.getEndPoint()
            strokeStyle = roadColorForElevation(maxOf(startPoint.getElevation(), target.getElevation()))

            // and add a line between them to the path.
            beginPath()
            moveTo(transform.screenX(startPoint.getX()), transform.screenY(startPoint.getY()))
            lineTo(transform.screenX(target.getX()), transform.screenY(target.getY()))
            stroke()
        }
    }
    return bitmapImg
}

/**
 * Selects the visible road color for a graph edge elevation.
 *
 * Arguments:
 * - elevation: Highest elevation of the edge endpoints.
 *
 * Returns:
 * - A subtle road color for the current UI color mode.
 *
 * Behavior:
 * - Keeps elevated roads distinguishable in both colorful and colorblind mode.
 * - Falls back to the level-0 color for unsupported or unknown elevations.
 */
private fun roadColorForElevation(elevation: Int) = if (UI.colorBlind) {
    when (elevation) {
        1 -> Constants.ROAD_RENDERER_COLORBLIND_LEVEL_ONE_ROAD_COLOR
        2 -> Constants.ROAD_RENDERER_COLORBLIND_LEVEL_TWO_ROAD_COLOR
        else -> Constants.ROAD_RENDERER_COLORBLIND_LEVEL_ZERO_ROAD_COLOR
    }
} else {
    when (elevation) {
        1 -> Constants.ROAD_RENDERER_LEVEL_ONE_ROAD_COLOR
        2 -> Constants.ROAD_RENDERER_LEVEL_TWO_ROAD_COLOR
        else -> Constants.ROAD_RENDERER_LEVEL_ZERO_ROAD_COLOR
    }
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
    level.getSources().forEach { source ->
        if (source.getScreenX() < 0.0) {
            source.setScreenX(transform.screenX(source.getX()))
        }
        if (source.getScreenY() < 0.0) {
            source.setScreenY(transform.screenY(source.getY()))
        }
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
