package model



class Graph(
) {
    // Attributes
    private var edges = mutableListOf<Edge>()
    private var points = mutableListOf<Point>()

    // Sync relation with domain.RoadNetwork
    internal var roadNetwork: RoadNetwork? = null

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

    // Functions

    fun getBestPath(from: Point, to: Point): List<Point> {
        return emptyList()
    }

    // Getter & Setter

    fun getRoadNetwork(): RoadNetwork {
        val existingRoadNetwork = roadNetwork
        if (existingRoadNetwork != null) return existingRoadNetwork

        return RoadNetwork(this)
    }

    fun setRoadNetwork(value: RoadNetwork?) {
        if (roadNetwork === value) return
        val old = roadNetwork
        roadNetwork = value
        if (old?.graph === this) {
            old.graph = null
        }
        if (value?.graph !== this) {
            value?.setGraph(this)
        }
    }

    fun getEdges(): List<Edge> = edges

    fun getPoints(): List<Point> = points
}
