class Sink(
    x: Double,
    y: Double,
    private val color: String,
    private var receivedCount: Int,
    initGraph: Graph
) : Point(x, y, false, initGraph) {
}
