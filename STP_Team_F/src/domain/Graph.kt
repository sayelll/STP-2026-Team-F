package domain

import org.jgrapht.alg.shortestpath.DijkstraShortestPath
import org.jgrapht.graph.DefaultWeightedEdge
import org.jgrapht.graph.SimpleWeightedGraph

class Graph(
) {
    // Attributes

    // Set JGraphT as DataStructure
    private val jGraph = SimpleWeightedGraph<Point, DefaultWeightedEdge>(DefaultWeightedEdge::class.java)

    // Sync relation with domain.RoadNetwork
    private var roadNetwork: RoadNetwork? = null

    // Sync relation with domain.Edge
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

    // Sync relation with domain.Point
    fun addPoint(p: Point) {
        if (!jGraph.containsVertex(p)) {
            jGraph.addVertex(p)
            if (p.getGraph() !== this) p.setGraph(this)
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
    fun setRoadNetwork(value: RoadNetwork?) {
        if (roadNetwork === value) return
        val old = roadNetwork
        roadNetwork = value
        old?.graph = null
        value?.graph = this
    }
}
