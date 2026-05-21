package service

import korlibs.image.bitmap.*
import korlibs.image.color.*
import korlibs.math.geom.vector.LineCap
import korlibs.math.geom.vector.LineJoin
import model.Graph
import model.Sink
import model.Source
import kotlin.math.max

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
    val bitmap_img = NativeImage(width, height)
    val transform = createGraphScreenTransform(graph, width, height) ?: return bitmap_img

    // Open a separate drawing context in order to use vector graphics.
    bitmap_img.context2d {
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
    return bitmap_img
}
