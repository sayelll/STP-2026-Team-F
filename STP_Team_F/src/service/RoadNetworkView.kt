package service

import korlibs.image.bitmap.*
import korlibs.image.color.*
import model.Graph
import kotlin.math.max

// Function that creates a bitmap of all the edges from a Graph
fun drawGraphToBitmap(graph: Graph, width: Int, height: Int): Bitmap {
    // Use NativeImage to store the bitmap in order to increase performance
    val bitmap_img = NativeImage(width, height)
    val points = graph.getPoints()

    if (points.isEmpty()) return bitmap_img

    val padding = 10.0
    val minX = points.minOf { it.getX() }
    val maxX = points.maxOf { it.getX() }
    val minY = points.minOf { it.getY() }
    val maxY = points.maxOf { it.getY() }
    val graphWidth = max(1.0, maxX - minX)
    val graphHeight = max(1.0, maxY - minY)
    val scale = minOf((width - 2 * padding) / graphWidth, (height - 2 * padding) / graphHeight)
    val offsetX = (width - graphWidth * scale) / 2.0
    val offsetY = (height - graphHeight * scale) / 2.0

    fun screenX(worldX: Double): Double = offsetX + (worldX - minX) * scale
    fun screenY(worldY: Double): Double = offsetY + (worldY - minY) * scale

    // Open a separate drawing context in order to use vector graphics.
    bitmap_img.context2d {
        // Clear background.
        fillStyle = Colors.TRANSPARENT
        fillRect(0, 0, width, height)

        // Set the style of the lines that represent the streets.
        lineWidth = 7.0
        strokeStyle = Colors.BLACK

        // Create one big path.
        beginPath()
        // For every edge in the graph
        for (edge in graph.getEdges()) {
            // get the coordinates of the start- and endpoint
            val startPoint = edge.getStartPoint()
            val target = edge.getEndPoint()

            // and add a line between them to the path.
            moveTo(screenX(startPoint.getX()), screenY(startPoint.getY()))
            lineTo(screenX(target.getX()), screenY(target.getY()))
        }
        // Finally draw the path that contains all edges.
        stroke()
    }
    return bitmap_img
}
