package model

class Sink(
    x: Double,
    y: Double,
    elevation: Int,
    private val color: String,
    private var receivedCount: Int,
    graph: Graph
) : Point(x, y, graph, elevation) {

    // Getter & Setter

    fun getColor(): String = color

    fun getReceivedCount(): Int = receivedCount
    fun setReceivedCount(value: Int) { receivedCount = value }
}
