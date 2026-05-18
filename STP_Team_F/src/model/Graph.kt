package model

import java.util.PriorityQueue
import kotlin.math.abs

class Graph(
) {
    // Attributes
    private var edges = mutableListOf<Edge>()
    private var points = mutableListOf<Point>()

    // Sync relation with domain.RoadNetwork
    internal var roadNetwork: RoadNetwork? = null

    // Adding a new Edge, thus we have to add the start and endpoints as well to points
    fun addEdge(edge: Edge) {
        val start = edge.getStartPoint()
        val end = edge.getEndPoint()
        if(!canConnect(start, end)) {
            throw IllegalArgumentException(
                "Points on elevations ${start.getElevation()} and ${end.getElevation()} cannot be connected"
            )
        }
        addPoint(start)
        addPoint(end)
        edges.add(edge)

    }

    fun removeEdge(edge: Edge) {
        val startPoint = edge.getStartPoint()
        val endPoint = edge.getEndPoint()
        // if edge is in the middle of two other points, none of the points should be removed
        if (edges.all {it.getEndPoint() != startPoint}) {
            // startpoint needs to be removed because it has no edge attached to it
            points.remove(startPoint)
        }
        if (edges.all {it.getStartPoint() != endPoint}) {
            // endpoint needs to be removed because it has no edge attached to it
            points.remove(endPoint)
        }
        edges.remove(edge)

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

        val (dist, prev) = runDijkstra(source)

        // TODO:
        //  Cars rigidly take the shortest route.
        //  Replace minByOrNull to get dynamic path finding
        val targetSink = sinks
            .filter { dist[it] != Double.MAX_VALUE }
            .minByOrNull { dist[it]!! }
            ?: throw IllegalStateException(
                "No reachable sink from $source – check graph connectivity"
            )

        return reconstructPath(prev, targetSink)
    }

    private fun runDijkstra(source: Source): Pair<Map<Point, Double>, Map<Point, Point?>> {
        val dist = mutableMapOf<Point, Double>()
        val prev = mutableMapOf<Point, Point?>()
        val visited = mutableSetOf<Point>()
        val queue = PriorityQueue<Pair<Double, Point>>(compareBy { it.first })

        points.forEach { dist[it] = Double.MAX_VALUE }
        dist[source] = 0.0
        prev[source] = null
        queue.add(Pair(0.0, source))

        while (queue.isNotEmpty()) {
            val (currentDist, current) = queue.poll()
            if (!visited.add(current)) continue

            edges
                .filter { it.getStartPoint() == current }
                .forEach { edge ->
                    val neighbor = edge.getEndPoint()
                    val newDist = currentDist + edge.getWeight()
                    if (newDist < (dist[neighbor] ?: Double.MAX_VALUE)) {
                        dist[neighbor] = newDist
                        prev[neighbor] = current
                        queue.add(Pair(newDist, neighbor))
                    }
                }
        }

        return Pair(dist, prev)
    }

    private fun reconstructPath(prev: Map<Point, Point?>, target: Point): MutableList<Point> {
        val path = mutableListOf<Point>()
        var current: Point? = target
        while (current != null) {
            path.add(0, current)
            current = prev[current]
        }
        return path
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
        if (old?.getGraph() === this) {
            old.setGraph(null)
        }
        if (value?.getGraph() !== this) {
            value?.setGraph(this)
        }
    }

    fun getEdges(): List<Edge> = edges

    fun getPoints(): List<Point> = points

    fun getSinks(): List<Sink> = points.filterIsInstance<Sink>()

    fun getSources(): List<Source> = points.filterIsInstance<Source>()

    // another fun
    fun canConnect(start: Point, end: Point): Boolean {
        return abs(start.getElevation() - end.getElevation()) <= 1
    }
}
