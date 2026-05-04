class Edge(
    startPoint: Point,
    endPoint: Point,
    private val weight: Double,
    graph: Graph
) {
    private var graph: Graph = graph
        set(value) {
            if (field === value) return
            val old = field
            field = value
            old.removeEdge(this)
            value.addEdge(this)
        }

    init {
        graph.addEdge(this)
    }

    private var startPoint: Point = startPoint
        set(value) {
            if (field === value) return
            field.edge = null
            field = value
            field.edge = this
        }

    private var endPoint: Point = endPoint
        set(value) {
            if (field === value) return
            field.edge = null
            field = value
            field.edge = this
        }

    init {
        startPoint.edge = this
        endPoint.edge = this
    }

    // Getter & Setter
    fun getWeight(): Double = weight

    fun getGraph(): Graph = this@Edge.graph
    fun setGraph(value: Graph) { this@Edge.graph = value }

    fun getStartPoint(): Point = this@Edge.startPoint
    fun setStartPoint(value: Point) { this@Edge.startPoint = value }

    fun getEndPoint(): Point = this@Edge.endPoint
    fun setEndPoint(value: Point) { this@Edge.endPoint = value }
}
