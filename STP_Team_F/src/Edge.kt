class Edge(
    initStartPoint: Point,
    initEndPoint: Point,
    private val weight: Double,
    initGraph: Graph
) {
    private var graph: Graph = initGraph
        set(value) {
            if (field === value) return
            val old = field
            field = value
            old.removeEdge(this)
            value.addEdge(this)
        }

    init {
        initGraph.addEdge(this)
    }

    private var startPoint: Point = initStartPoint
        set(value) {
            if (field === value) return
            field.edge = null
            field = value
            field.edge = this
        }

    private var endPoint: Point = initEndPoint
        set(value) {
            if (field === value) return
            field.edge = null
            field = value
            field.edge = this
        }

    init {
        initStartPoint.edge = this
        initEndPoint.edge = this
    }

    // Getter & Setter
    fun getWeight(): Double = weight

    fun getGraph(): Graph = graph
    fun setGraph(value: Graph) { graph = value }

    fun getStartPoint(): Point = startPoint
    fun setStartPoint(value: Point) { startPoint = value }

    fun getEndPoint(): Point = endPoint
    fun setEndPoint(value: Point) { endPoint = value }
}
