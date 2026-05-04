class Edge(
    private val startPoint: Point,
    private val endPoint: Point,
    private val weight: Double,
    initGraph: Graph
) {

    var graph: Graph = initGraph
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

}
