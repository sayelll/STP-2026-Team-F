import korlibs.korge.view.*
import korlibs.image.bitmap.*
import korlibs.image.color.*
import korlibs.image.paint.*
import korlibs.image.vector.*
import korlibs.math.geom.*
import model.Graph

// Function that creates a bitmap of all the edges from a Graph
fun drawGraphToBitmap(graph: Graph, width: Int, height: Int): Bitmap {
    // Use NativeImage to store the bitmap in order to increase performance
    val bitmap_img = NativeImage(width, height)

    // Open a separate drawing context in order to use vector graphics.
    bitmap_img.context2d {
        // Clear background.
        fillStyle = Colors.TRANSPARENT
        fillRect(0, 0, width, height)

        // Set the style of the lines that represent the streets.
        lineWidth = 1.0
        strokeStyle = Colors.DARKGREY.withAd(0.5)

        // Create one big path.
        beginPath()
        // For every edge in the graph
        for (edge in graph.getAllEdges()) {
            // get the coordinates of the start- and endpoint
            val startPoint = edge.getStartPoint()
            val target = edge.getEndPoint()

            // and add a line between them to the path.
            moveTo(startPoint.getX(), startPoint.getY())
            lineTo(target.getX(), target.getY())
        }
        // Finally draw the path that contains all edges.
        stroke()
    }
    return bitmap_img
}
