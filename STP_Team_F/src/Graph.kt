class Graph(
    initRoadNetwork: RoadNetwork
){
    // Attributes

    // reciprocal relationship RoadNetwork
    var roadNetwork: RoadNetwork? = null
        set(value) {
            if (field === value) return

            val old = field
            field = value

            old?.graph = null
            value?.graph = this
        }

    // reciprocal relationship Edge
    private val edges = mutableListOf<Edge>()

    fun addEdge(e: Edge) {
        if (edges.contains(e)) return

        edges.add(e)

        if (e.graph !== this) {
            e.graph = this
        }
    }

    fun removeEdge(e: Edge){
        if (!edges.contains(e)) return

        edges.remove(e)
    }

    // reciprocal relationship Point
    private val points = mutableListOf<Point>()

    fun addPoint(p: Point) {
        if (points.contains(p)) return

        points.add(p)

        if (p.graph !== this) {
            p.graph = this
        }
    }

    fun removePoint(p: Point){
        if (!points.contains(p)) return

        points.remove(p)
    }

    // Functions
    fun getBestPath(): List<Point> {
        return emptyList()
    }
}
