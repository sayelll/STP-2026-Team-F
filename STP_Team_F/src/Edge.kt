class Edge(
    initStartPoint: Point,
    initEndPoint: Point,
    private val weight: Double,
    initGraph: Graph
) {
    // Attribute

    // reciprocal relationship Graph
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

    // Attributes

    // reciprocal relationship Point
    var startPoint: Point = initStartPoint
        set(value) {
            if (field === value) return
            field.edge = null   // alten lösen
            field = value
            field.edge = this   // neuen verknüpfen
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
