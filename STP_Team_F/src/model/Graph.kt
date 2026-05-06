package model



class Graph(
) {
    // Attributes
    private var edges = mutableListOf<Edge>()
    private var points = mutableListOf<Point>()

    // Sync relation with domain.RoadNetwork
    private var roadNetwork: RoadNetwork? = null

    // Adding a new Edge, thus we have to add the start and endpoints as well to points
    fun addEdge(edge: Edge) {
        addPoint(edge.getStartPoint())
        addPoint(edge.getEndPoint())
        edges.add(edge)

    }

    fun removeEdge(edge: Edge) {
        val startPoint = edge.getStartPoint()
        val endPoint = edge.getEndPoint()
        if (edges.all {it.getEndPoint() != startPoint}) {
            // startpoint needs to be removed because it has no edge attached to it
            points.remove(startPoint)
            edges.remove(edge)
        }
        else if (edges.all {it.getStartPoint() != endPoint}) {
            // endpoint needs to be removed because it has no edge attached to it
            points.remove(endPoint)
            edges.remove(edge)
        }
        else {
            // edge is in the middle of two other points
            edges.remove(edge)
        }
    }

    // Add a point, if it is not contained in points yet
    fun addPoint(p: Point) {
        if (points.contains(p)) return
        points.add(p)
    }

    fun removePoint(p: Point) {
        if (points.contains(p)) {
            points.remove(p)
        }
    }

    fun getBestPath(source: Source): MutableList<Point> {
        val sinks = getSinks()
        if (sinks.isEmpty()) throw IllegalStateException(
            "No sink found in graph – cannot compute path for vehicle at $source"
        )

        val dijkstra = DijkstraShortestPath(jGraph)
        val allPaths = dijkstra.getPaths(source)

        // TODO:
        //  Cars rigidly take the shortest route.
        //  Replace minByOrNull { it.weight } to get dynamic path finding
        return sinks
            .mapNotNull { sink -> allPaths.getPath(sink) }
            .minByOrNull { it.weight }
            ?.vertexList?.toMutableList()
            ?: throw IllegalStateException(
                "No reachable sink from $source – check graph connectivity"
            )
    }

    // Getter & Setter

    fun getRoadNetwork(): RoadNetwork? = roadNetwork
    fun setRoadNetwork(value: RoadNetwork?) {
        if (roadNetwork === value) return
        val old = roadNetwork
        roadNetwork = value
        old?.graph = null
        value?.graph = this
    }

    fun getEdges(): List<Edge> = edges

    fun getPoints(): List<Point> = points
}
