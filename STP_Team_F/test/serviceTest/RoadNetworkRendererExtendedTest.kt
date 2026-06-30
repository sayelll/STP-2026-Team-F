package serviceTest

import model.Edge
import model.Graph
import model.Level
import model.Point
import model.Sink
import model.Source
import service.renderer.GraphScreenTransform
import service.renderer.extendRoadDeadEndsToLevelEndpoints
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class RoadNetworkRendererExtendedTest {

    private fun makeTransform(scale: Double = 1.0) =
        GraphScreenTransform(0.0, 0.0, scale, 0.0, 0.0)

    private fun makeLevel(sourceScreenX: Double = 0.0, sourceScreenY: Double = 0.0): Level {
        val graph = Graph()
        val source = Source(
            sourceScreenX, sourceScreenY, 0, graph, 0.0, 0, mutableListOf(),
            screenX = sourceScreenX, screenY = sourceScreenY
        )
        return Level(1, "test", emptyList(), source)
    }

    // ── extendRoadDeadEndsToLevelEndpoints ────────────────────────────────────

    @Test
    fun emptyGraphIsNotModified() {
        val level = makeLevel(sourceScreenX = 10.0)
        val graph = Graph()
        extendRoadDeadEndsToLevelEndpoints(level, graph, makeTransform())
        assertEquals(0, graph.getEdges().size)
    }

    @Test
    fun deadEndNearSourceGetsExtended() {
        val graph = Graph()
        val p1 = Point(0.0, 0.0, 0, graph)
        val p2 = Point(5.0, 0.0, 0, graph)
        graph.addEdge(Edge(p1, p2, p1.distanceTo(p2), graph))
        val edgesBefore = graph.getEdges().size

        val level = makeLevel(sourceScreenX = 7.0, sourceScreenY = 0.0)
        extendRoadDeadEndsToLevelEndpoints(level, graph, makeTransform(), maxScreenDistance = 10.0)

        assertTrue(graph.getEdges().size > edgesBefore, "Expected a dead-end extension edge")
    }

    @Test
    fun deadEndTooFarFromSourceIsNotExtended() {
        val graph = Graph()
        val p1 = Point(0.0, 0.0, 0, graph)
        val p2 = Point(5.0, 0.0, 0, graph)
        graph.addEdge(Edge(p1, p2, p1.distanceTo(p2), graph))
        val edgesBefore = graph.getEdges().size

        val level = makeLevel(sourceScreenX = 1000.0, sourceScreenY = 1000.0)
        extendRoadDeadEndsToLevelEndpoints(level, graph, makeTransform(), maxScreenDistance = 10.0)

        assertEquals(edgesBefore, graph.getEdges().size, "No edge should be added when too far")
    }

    @Test
    fun sinkAlsoUsedAsExtensionTarget() {
        val graph = Graph()
        val p1 = Point(50.0, 50.0, 0, graph)
        val p2 = Point(55.0, 50.0, 0, graph)
        graph.addEdge(Edge(p1, p2, p1.distanceTo(p2), graph))

        val sourceGraph = Graph()
        val source = Source(0.0, 0.0, 0, sourceGraph, 0.0, 0, mutableListOf(), screenX = 0.0, screenY = 0.0)
        val sink = Sink(60.0, 50.0, 0, "red", 0, graph, screenX = 60.0, screenY = 50.0)
        val level = Level(1, "test", listOf(sink), source)

        val edgesBefore = graph.getEdges().size
        extendRoadDeadEndsToLevelEndpoints(level, graph, makeTransform(), maxScreenDistance = 10.0)

        assertTrue(graph.getEdges().size > edgesBefore, "Expected extension towards sink")
    }

    @Test
    fun twoSourcesCascadeExtensionsAlongDeadEnd() {
        // p1-p2 is the only road; p2 is the dead end.
        // s1 is at (6,0) → extends p2 to (6,0); the new point (6,0) becomes the next dead end.
        // s2 is at (7,0) → extends (6,0) to (7,0) (cascade). Total: 2 new edges.
        val graph = Graph()
        val p1 = Point(0.0, 0.0, 0, graph)
        val p2 = Point(5.0, 0.0, 0, graph)
        graph.addEdge(Edge(p1, p2, p1.distanceTo(p2), graph))
        val edgesBefore = graph.getEdges().size

        val sourceGraph = Graph()
        val s1 = Source(6.0, 0.0, 0, sourceGraph, 0.0, 0, mutableListOf(), screenX = 6.0, screenY = 0.0)
        val s2 = Source(7.0, 0.0, 0, sourceGraph, 0.0, 0, mutableListOf(), screenX = 7.0, screenY = 0.0)
        val level = Level(1, "test", emptyList(), listOf(s1, s2))

        extendRoadDeadEndsToLevelEndpoints(level, graph, makeTransform(), maxScreenDistance = 10.0)

        // s1 extends p2 → (6,0); s2 extends (6,0) → (7,0) via cascade
        assertEquals(edgesBefore + 2, graph.getEdges().size, "Expected two cascade extension edges")
    }

    @Test
    fun differentElevationsAreNotConnected() {
        val graph = Graph()
        val p1 = Point(0.0, 0.0, 0, graph)
        val p2 = Point(5.0, 0.0, 0, graph)
        graph.addEdge(Edge(p1, p2, p1.distanceTo(p2), graph))
        val edgesBefore = graph.getEdges().size

        // source elevation 0, but source screen coordinates match dead end on elevation 1
        val sourceGraph = Graph()
        val source = Source(7.0, 0.0, 1, sourceGraph, 0.0, 0, mutableListOf(), screenX = 7.0, screenY = 0.0)
        val level = Level(1, "test", emptyList(), source)

        extendRoadDeadEndsToLevelEndpoints(level, graph, makeTransform(), maxScreenDistance = 10.0)

        // Source elevation 1, dead ends have elevation 0 → no match
        assertEquals(edgesBefore, graph.getEdges().size, "Different elevations should not be connected")
    }
}
