import korlibs.korge.view.*
import korlibs.image.bitmap.*
import korlibs.image.color.*
import korlibs.image.paint.*
import korlibs.image.vector.*
import korlibs.math.geom.*
import org.jgrapht.graph.SimpleWeightedGraph
import org.jgrapht.graph.DefaultWeightedEdge

// Function that draws a bitmap from a JGraphT-Graph
fun drawGraphToBitmap(jGraph: SimpleWeightedGraph<Point, DefaultWeightedEdge>, width: Int, height: Int): Bitmap {
    // TODO
    val bitmap_img = NativeImage(width, height)

    // Opens a context in order to use vector graphics
    bitmap_img.context2d {
        // Hintergrund säubern (optional, falls die Map transparent sein soll: clear())
        bitmap_img.

        // 3. Kanten (Straßen) zeichnen
        // Wir nutzen einen einzigen stroke-Aufruf für maximale Performance
        lineWidth = 1.0
        strokeStyle = Colors.DARKGREY.withAd(0.5)

        beginPath()
        for (edge in jGraph.edgeSet()) {
            val source = edge.get
            val target = jGraph.getEdgeTarget(edge)
            moveTo(source.getX(), source.getY())
            lineTo(target.getX(), target.getY())
        }
        stroke()

    }
    return bitmap_img
}

// Beispiel für die Einbindung in deine Scene/Container
suspend fun Container.setupRoadMap(jGraph: SimpleWeightedGraph<Point, DefaultWeightedEdge>) {
    val mapWidth = 1024 // An deine Bedürfnisse anpassen
    val mapHeight = 768

    // Das Bild-Objekt in KorGE erstellen (zunächst leer oder mit erstem Render)
    val initialBitmap = drawGraphToBitmap(jGraph, mapWidth, mapHeight)
    val roadImage = image(initialBitmap)

    // Falls du es jede Sekunde aktualisieren willst:
    addFixedUpdater(1.seconds) {
        // Rendert den Graphen neu und tauscht die Textur aus
        // .slice() sorgt dafür, dass das Image die neue Bitmap korrekt übernimmt
        roadImage.bitmap = drawGraphToBitmap(jGraph, mapWidth, mapHeight).slice()
    }
}
