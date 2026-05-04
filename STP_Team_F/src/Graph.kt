import org.jgrapht.graph.DefaultWeightedEdge
import org.jgrapht.graph.SimpleWeightedGraph
import org.jgrapht.alg.shortestpath.DijkstraShortestPath

class Graph(
) {
    // Attributes

    // Set JGraphT as DataStructure
    private val jGraph = SimpleWeightedGraph<Point, DefaultWeightedEdge>(DefaultWeightedEdge::class.java)

    // Sync relation with RoadNetwork
    var roadNetwork: RoadNetwork? = null
        set(value) {
            if (field === value) return

            val old = field
            field = value

            old?.graph = null
            value?.graph = this
        }

    // Sync relation with Edge
    fun addEdge(start: Point, end: Point, weight: Double = 1.0) {
        // Nodes müssen zuerst im Graph sein
        addPoint(start)
        addPoint(end)
        val e = jGraph.addEdge(start, end)
        if (e != null) jGraph.setEdgeWeight(e, weight)
    }

    fun removeEdge(start: Point, end: Point) {
        val e = jGraph.getEdge(start, end)
        if (e != null) jGraph.removeEdge(e)
    }

    // Sync relation with Point
    fun addPoint(p: Point) {
        if (!jGraph.containsVertex(p)) {
            jGraph.addVertex(p)
            if (p.graph !== this) p.graph = this
        }
    }

    fun removePoint(p: Point) {
        jGraph.removeVertex(p) // entfernt auch alle angehängten Edges
    }

    // Functions

    fun getBestPath(from: Point, to: Point): List<Point> {
        val dijkstra = DijkstraShortestPath(jGraph)
        val path = dijkstra.getPath(from, to) ?: return emptyList()
        return path.vertexList
    }
}
