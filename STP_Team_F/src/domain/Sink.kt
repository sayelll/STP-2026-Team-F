package domain

class Sink(
    x: Double,
    y: Double,
    private val color: String,
    private var receivedCount: Int,
    private var graph: Graph
) : Point(x, y, graph) {

    // Getter & Setter

    fun getColor(): String = color

    fun getReceivedCount(): Int = receivedCount
    fun setReceivedCount(value: Int) { receivedCount = value }
}
