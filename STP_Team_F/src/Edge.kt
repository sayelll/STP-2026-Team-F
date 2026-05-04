class Edge(
    initStartPoint: Point,
    initEndPoint: Point,
    private val weight: Double,
    initGraph: Graph
) {
    // Attributes

    // Sync relation with Graph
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

    // Sync relation with Point
    var startPoint: Point = initStartPoint
        set(value) {
            if (field === value) return
            field.edge = null
            field = value
            field.edge = this
        }

    var endPoint: Point = initEndPoint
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

}
