package modelTest

import model.Edge
import model.Graph
import model.Point
import model.Sink
import model.Source
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class GraphMiscTest {

    // ── removePoint ───────────────────────────────────────────────────────────

    @Test
    fun removePointRemovesExistingPoint() {
        val graph = Graph()
        val p = Point(1.0, 1.0, 0, graph)
        assertTrue(graph.getPoints().contains(p))
        graph.removePoint(p)
        assertTrue(!graph.getPoints().contains(p))
    }

    @Test
    fun removePointOnAbsentPointDoesNotThrow() {
        val graph = Graph()
        val other = Graph()
        val p = Point(5.0, 5.0, 0, other)  // never added to `graph`
        graph.removePoint(p)  // should be a no-op, not throw
        assertTrue(graph.getPoints().isEmpty())
    }

    @Test
    fun addPointDoesNotDuplicateAlreadyStoredPoint() {
        val graph = Graph()
        val p = Point(3.0, 3.0, 0, graph)
        val sizeAfterFirst = graph.getPoints().size
        graph.addPoint(p)  // point already present → no duplicate
        assertEquals(sizeAfterFirst, graph.getPoints().size)
    }

    // ── distanceToNearestRoadPoint ────────────────────────────────────────────

    @Test
    fun distanceToNearestRoadPointReturnsNullForEmptyGraph() {
        val graph = Graph()
        val source = Source(0.0, 0.0, 0, graph, 0.0, 0, mutableListOf())
        assertNull(graph.distanceToNearestRoadPoint(source))
    }

    @Test
    fun distanceToNearestRoadPointReturnsZeroWhenPointOnRoad() {
        val graph = Graph()
        val p = Point(0.0, 0.0, 0, graph)
        val source = Source(0.0, 0.0, 0, graph, 0.0, 0, mutableListOf())
        val end = Point(10.0, 0.0, 0, graph)
        graph.addEdge(Edge(p, end, p.distanceTo(end), graph))
        // p is a road point at (0,0), source is at (0,0) → distance = 0
        assertEquals(0.0, graph.distanceToNearestRoadPoint(source) ?: -1.0, 0.001)
    }

    @Test
    fun distanceToNearestRoadPointReturnsCorrectDistance() {
        val graph = Graph()
        val roadPoint = Point(3.0, 4.0, 0, graph)
        val end = Point(10.0, 0.0, 0, graph)
        graph.addEdge(Edge(roadPoint, end, roadPoint.distanceTo(end), graph))
        val source = Source(0.0, 0.0, 0, graph, 0.0, 0, mutableListOf())
        // Nearest non-source/sink road point is roadPoint (3,4) → distance = 5
        val dist = graph.distanceToNearestRoadPoint(source)
        assertEquals(5.0, dist ?: -1.0, 0.001)
    }

    // ── getBestPath edge cases ────────────────────────────────────────────────

    @Test
    fun getBestPathReturnsEmptyWhenNoSinks() {
        val graph = Graph()
        val source = Source(0.0, 0.0, 0, graph, 0.0, 0, mutableListOf())
        val result = graph.getBestPath(source, emptyList())
        assertTrue(result.isEmpty())
    }

    @Test
    fun getBestPathReturnsEmptyWhenNoRoadPoints() {
        val graph = Graph()
        val source = Source(0.0, 0.0, 0, graph, 0.0, 0, mutableListOf())
        val sink = Sink(10.0, 0.0, 0, "red", 0, graph)
        // No road points (only source and sink), no path possible
        val result = graph.getBestPath(source, listOf(sink))
        assertTrue(result.isEmpty())
    }

    @Test
    fun getBestPathReturnsPathWhenSinkConnectedViaRoadPoints() {
        val graph = Graph()
        val source = Source(0.0, 0.0, 0, graph, 0.0, 0, mutableListOf())
        val road = Point(5.0, 0.0, 0, graph)
        val sink = Sink(10.0, 0.0, 0, "red", 0, graph)
        graph.addEdge(Edge(road, sink, road.distanceTo(sink), graph))
        // Source is at (0,0), road at (5,0), sink at (10,0). Nearest road to source = road.
        val result = graph.getBestPath(source, listOf(sink))
        // Path from road to sink
        assertTrue(result.isNotEmpty())
    }

    // ── setRoadNetwork bidirectional link ─────────────────────────────────────

    @Test
    fun setRoadNetworkToNullUnlinksExistingRoadNetwork() {
        val graph = Graph()
        val rn = graph.getRoadNetwork()
        // rn.graph === graph at this point
        assertEquals(graph, rn.getGraph())
        graph.setRoadNetwork(null)
        assertNull(rn.getGraph())
    }

    @Test
    fun setRoadNetworkSameInstanceIsNoOp() {
        val graph = Graph()
        val rn = graph.getRoadNetwork()
        graph.setRoadNetwork(rn)  // same instance → no change
        assertEquals(graph, rn.getGraph())
    }
}
