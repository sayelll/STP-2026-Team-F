package domain

class Edge(
    startPoint: Point,
    endPoint: Point,
    private val weight: Double,
    graph: Graph
) {
    private var graph: Graph = graph

    init {
        graph.addEdge(this)
    }

    private var startPoint: Point = startPoint
    private var endPoint: Point = endPoint

    init {
        startPoint.edge = this
        endPoint.edge = this
    }

    // Getter & Setter
    fun getWeight(): Double = weight

    fun getGraph(): Graph = graph
    fun setGraph(value: Graph) {
        if (graph === value) return
        val old = graph
        graph = value
        old.removeEdge(this)
        value.addEdge(this)
    }

    fun getStartPoint(): Point = startPoint
    fun setStartPoint(value: Point) {
        if (startPoint === value) return
        startPoint.edge = null
        startPoint = value
        startPoint.edge = this
    }

    fun getEndPoint(): Point = endPoint
    fun setEndPoint(value: Point) {
        if (endPoint === value) return
        endPoint.edge = null
        endPoint = value
        endPoint.edge = this
    }
}
