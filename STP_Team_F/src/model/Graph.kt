package model

import org.jgrapht.alg.shortestpath.DijkstraShortestPath
import org.jgrapht.graph.DefaultWeightedEdge
import org.jgrapht.graph.SimpleDirectedGraph
import org.jgrapht.graph.SimpleDirectedWeightedGraph
import org.jgrapht.graph.SimpleWeightedGraph

class Graph(
    private val roadNetwork: RoadNetwork
) {
    // Attributes

    // Set JGraphT as DataStructure
    private val jGraph = SimpleDirectedWeightedGraph<Point, DefaultWeightedEdge>(DefaultWeightedEdge::class.java)

    // Functions

    // Add start and end point of given edge in Graph
    fun addEdge(edge: Edge) {
        addPoint(edge.getStartPoint())
        addPoint(edge.getEndPoint())
        val e = jGraph.addEdge(edge.getStartPoint(), edge.getEndPoint())
        if (e != null) jGraph.setEdgeWeight(e, edge.getWeight())
    }

    // Delete start and end point of given edge out of Graph
    fun removeEdge(edge: Edge) {
        val e = jGraph.getEdge(edge.getStartPoint(), edge.getEndPoint())
        if (e != null) jGraph.removeEdge(e)
    }

    // Add single point in Graph
    fun addPoint(p: Point) {
        if (!jGraph.containsVertex(p)) {
            jGraph.addVertex(p)
            if (p.getGraph() !== this) p.setGraph(this)
        }
    }

    // Remove single point out of Graph
    fun removePoint(p: Point) {
        jGraph.removeVertex(p)
    }

    // Find best path from source to sink
    fun getBestPath(from: Source, to: Sink): List<Point> {
        val dijkstra = DijkstraShortestPath(jGraph)
        val path = dijkstra.getPath(from, to) ?: return emptyList()
        return path.vertexList
    }

    // Getter & Setter

    fun getRoadNetwork(): RoadNetwork = roadNetwork

}
