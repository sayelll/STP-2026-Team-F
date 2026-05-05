import org.jgrapht.graph.DefaultWeightedEdge
import org.jgrapht.graph.SimpleWeightedGraph
import org.jgrapht.alg.shortestpath.DijkstraShortestPath

class Graph(
) {
    // Attributes

    // Set JGraphT as DataStructure
    private val jGraph = SimpleWeightedGraph<Point, DefaultWeightedEdge>(DefaultWeightedEdge::class.java)

    // Sync relation with RoadNetwork
    private var roadNetwork: RoadNetwork? = null
        set(value) {
            if (field === value) return

            val old = field
            field = value

            old?.graph = null
            value?.graph = this
        }

    // Sync relation with Edge
    fun addEdge(edge: Edge) {
        addPoint(edge.getStartPoint())
        addPoint(edge.getEndPoint())
        val e = jGraph.addEdge(edge.getStartPoint(), edge.getEndPoint())
        if (e != null) jGraph.setEdgeWeight(e, edge.getWeight())
    }

    fun removeEdge(edge: Edge) {
        val e = jGraph.getEdge(edge.getStartPoint(), edge.getEndPoint())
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
        jGraph.removeVertex(p)
    }

    // Functions

    fun getBestPath(from: Point, to: Point): List<Point> {
        val dijkstra = DijkstraShortestPath(jGraph)
        val path = dijkstra.getPath(from, to) ?: return emptyList()
        return path.vertexList
    }

    // Getter & Setter

    fun getRoadNetwork(): RoadNetwork? = roadNetwork
    fun setRoadNetwork(value: RoadNetwork?) { roadNetwork = value }
}
