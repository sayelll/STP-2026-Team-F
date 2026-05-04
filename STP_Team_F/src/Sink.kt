class Sink(
    x: Double,
    y: Double,
    private val color: String,
    private var receivedCount: Int,
    initGraph: Graph
) : Point(x, y, false, initGraph) {

    // Getter & Setter

    fun getColor(): String = color

    fun getReceivedCount(): Int = receivedCount
    fun setReceivedCount(value: Int) { receivedCount = value }
}
