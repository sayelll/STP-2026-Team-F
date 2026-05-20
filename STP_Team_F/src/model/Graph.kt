package model

import java.util.PriorityQueue
import kotlin.math.abs

/**
 * Directed weighted graph that represents the road network.
 *
 * Input: Road points and weighted edges.
 * Output: Stores graph data and provides edge orientation and shortest path lookup.
 */
class Graph(
) {
    private var edges = mutableListOf<Edge>()
    private var points = mutableListOf<Point>()

    /**
     * Road network linked to this graph.
     *
     * Input: Set through [setRoadNetwork] or by [RoadNetwork].
     * Output: The linked road network, or null if none is linked.
     */
    internal var roadNetwork: RoadNetwork? = null

    /**
     * Adds an edge and registers its start and end points.
     *
     * Input: [edge] - edge to add.
     * Output: No return value; updates this graph.
     */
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

    /**
     * Removes an edge and removes endpoint points that are no longer connected.
     *
     * Input: [edge] - edge to remove.
     * Output: No return value; updates this graph.
     */
    fun removeEdge(edge: Edge) {
        val startPoint = edge.getStartPoint()
        val endPoint = edge.getEndPoint()
        if (edges.all {it.getEndPoint() != startPoint}) {
            points.remove(startPoint)
        }
        if (edges.all {it.getStartPoint() != endPoint}) {
            points.remove(endPoint)
        }
        edges.remove(edge)

    }

    /**
     * Adds a point if it is not already stored.
     *
     * Input: [p] - point to add.
     * Output: No return value; updates this graph if needed.
     */
    fun addPoint(p: Point) {
        if (points.contains(p)) return
        points.add(p)
    }

    /**
     * Removes a point if it is stored.
     *
     * Input: [p] - point to remove.
     * Output: No return value; updates this graph if needed.
     */
    fun removePoint(p: Point) {
        if (points.contains(p)) {
            points.remove(p)
        }
    }

    /**
     * Orients all edges away from the nearest graph points of the given sources.
     *
     * Input: [sources] - source positions that are snapped to road graph points.
     * Output: No return value; edge start/end points are updated in place.
     */
    fun orientEdgesFromSources(sources: List<Source>) {
        if (sources.isEmpty()) {
            throw IllegalArgumentException("No sources given")
        }

        val startPoints = sources
            .map { findNearestGraphPoint(it) }
            .toSet()
        val dist = mutableMapOf<Point, Double>()
        val visited = mutableSetOf<Point>()
        val queue = PriorityQueue<Pair<Double, Point>>(compareBy { it.first })

        points.forEach { dist[it] = Double.MAX_VALUE }
        startPoints.forEach { startPoint ->
            dist[startPoint] = 0.0
            queue.add(Pair(0.0, startPoint))
        }

        while (queue.isNotEmpty()) {
            val (currentDist, current) = queue.poll()
            if (!visited.add(current)) continue

            edges.forEach { edge ->
                val neighbor = when (current) {
                    edge.getStartPoint() -> edge.getEndPoint()
                    edge.getEndPoint() -> edge.getStartPoint()
                    else -> null
                } ?: return@forEach

                val newDist = currentDist + edge.getWeight()
                if (newDist < (dist[neighbor] ?: Double.MAX_VALUE)) {
                    dist[neighbor] = newDist
                    queue.add(Pair(newDist, neighbor))
                }
            }
        }

        edges.forEach { edge ->
            val startPoint = edge.getStartPoint()
            val endPoint = edge.getEndPoint()
            val startDist = dist[startPoint] ?: Double.MAX_VALUE
            val endDist = dist[endPoint] ?: Double.MAX_VALUE

            if (startDist > endDist) {
                edge.setStartPoint(endPoint)
                edge.setEndPoint(startPoint)
            }
        }
    }

    /**
     * Finds the shortest directed path from a source to any sink in the given list.
     *
     * Input: [source] - requested source position; [sinks] - possible sink positions.
     * Output: Best path as road graph points, or an empty list if no sink is reachable.
     */
    fun getBestPath(source: Source, sinks: List<Sink>): MutableList<Point> {
        if (sinks.isEmpty()) return mutableListOf()

        val startPoint = findNearestGraphPointOrNull(source) ?: return mutableListOf()
        val targetSinks = sinks.mapNotNull { sink -> findNearestGraphPointOrNull(sink) }
        if (targetSinks.isEmpty()) return mutableListOf()

        val (dist, prev) = runDijkstra(startPoint)

        val targetSink = targetSinks
            .filter { (dist[it] ?: Double.MAX_VALUE) != Double.MAX_VALUE }
            .minByOrNull { dist[it] ?: Double.MAX_VALUE }
            ?: return mutableListOf()

        return reconstructPath(prev, targetSink)
    }

    /**
     * Runs Dijkstra's algorithm over the currently directed weighted edges.
     *
     * Input: [source] - graph point where the search starts.
     * Output: Pair of distance map and predecessor map.
     */
    private fun runDijkstra(source: Point): Pair<Map<Point, Double>, Map<Point, Point?>> {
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

    /**
     * Finds the nearest road graph point for a reference point.
     *
     * Input: [referencePoint] - position to match.
     * Output: Nearest graph point that is not a source or sink.
     */
    private fun findNearestGraphPoint(referencePoint: Point): Point {
        return findNearestGraphPointOrNull(referencePoint)
            ?: throw IllegalStateException("No road point found in graph")
    }

    /**
     * Finds the nearest road graph point for a reference point, if available.
     *
     * Input: [referencePoint] - position to match.
     * Output: Nearest road graph point, or null if the graph has no road points.
     */
    private fun findNearestGraphPointOrNull(referencePoint: Point): Point? {
        return points
            .filter { it !is Source && it !is Sink }
            .minByOrNull { it.distanceTo(referencePoint) }
    }

    /**
     * Reconstructs a path from a predecessor map.
     *
     * Input: [prev] - predecessor map from Dijkstra; [target] - target point.
     * Output: Ordered path from source to target.
     */
    private fun reconstructPath(prev: Map<Point, Point?>, target: Point): MutableList<Point> {
        val path = mutableListOf<Point>()
        var current: Point? = target
        while (current != null) {
            path.add(0, current)
            current = prev[current]
        }
        return path
    }

    /**
     * Returns the linked road network or creates one.
     *
     * Input: None.
     * Output: Existing or newly created road network.
     */
    fun getRoadNetwork(): RoadNetwork {
        val existingRoadNetwork = roadNetwork
        if (existingRoadNetwork != null) return existingRoadNetwork

        return RoadNetwork(this)
    }

    /**
     * Links this graph with a road network and keeps the reverse link consistent.
     *
     * Input: [value] - road network to link, or null to unlink.
     * Output: No return value; updates graph-road-network links.
     */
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

    /**
     * Returns all edges stored in the graph.
     *
     * Input: None.
     * Output: List of directed weighted edges.
     */
    fun getEdges(): List<Edge> = edges

    /**
     * Returns all points stored in the graph.
     *
     * Input: None.
     * Output: List of graph points.
     */
    fun getPoints(): List<Point> = points

    /**
     * Returns all sink instances stored in the graph.
     *
     * Input: None.
     * Output: List of sinks.
     */
    fun getSinks(): List<Sink> = points.filterIsInstance<Sink>()

    /**
     * Returns all source instances stored in the graph.
     *
     * Input: None.
     * Output: List of sources.
     */
    fun getSources(): List<Source> = points.filterIsInstance<Source>()

    // another fun
    fun canConnect(start: Point, end: Point): Boolean {
        return abs(start.getElevation() - end.getElevation()) <= 1
    }
}
