package model

import java.util.PriorityQueue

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

    fun orientEdgesTowardsSinks(sinks: List<Sink>) {
        if (sinks.isEmpty()) {
            throw IllegalArgumentException("No sinks given")
        }

        val targetPoints = sinks
            .map { findNearestGraphPoint(it) }
            .toSet()
        val dist = mutableMapOf<Point, Double>()
        val visited = mutableSetOf<Point>()
        val queue = PriorityQueue<Pair<Double, Point>>(compareBy { it.first })

        points.forEach { dist[it] = Double.MAX_VALUE }
        targetPoints.forEach { targetPoint ->
            dist[targetPoint] = 0.0
            queue.add(Pair(0.0, targetPoint))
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

            if (startDist < endDist) {
                edge.setStartPoint(endPoint)
                edge.setEndPoint(startPoint)
            }
        }
    }

    fun getBestPath(source: Source, sinks: List<Sink>): MutableList<Point> {
        if (sinks.isEmpty()) {
            throw IllegalArgumentException("No sinks given")
        }

        val startPoint = findNearestGraphPoint(source)
        val targetPoints = sinks
            .map { findNearestGraphPoint(it) }
            .toSet()
        println("startPoint: (${startPoint.getX()}, ${startPoint.getY()})")
        for (target in targetPoints) {
            println("target: ${target.getX()}, ${target.getY()}")
        }
        val dist = mutableMapOf<Point, Double>()
        val prev = mutableMapOf<Point, Point?>()
        val visited = mutableSetOf<Point>()
        val queue = PriorityQueue<Pair<Double, Point>>(compareBy { it.first })

        points.forEach { dist[it] = Double.MAX_VALUE }
        dist[startPoint] = 0.0
        prev[startPoint] = null
        queue.add(Pair(0.0, startPoint))

        while (queue.isNotEmpty()) {
            val (currentDist, current) = queue.poll()
            if (!visited.add(current)) continue

            if (current in targetPoints) {
                return reconstructPath(prev, current)
            }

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

        throw IllegalStateException("No reachable sink from source")
    }

    private fun findNearestGraphPoint(referencePoint: Point): Point {
        return points
            .filter { it !is Source && it !is Sink }
            .minByOrNull { it.distanceTo(referencePoint) }
            ?: throw IllegalStateException("No road point found in graph")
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

    // graph hat gar keine Sinks -> Ein Punkt weiß nicht, dass er eine Sink ist!
    fun getSinks(): List<Sink> = points.filterIsInstance<Sink>()

    fun getSources(): List<Source> = points.filterIsInstance<Source>()
}
