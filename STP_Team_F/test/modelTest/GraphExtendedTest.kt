package modelTest

import model.Edge
import model.Graph
import model.Point
import model.Sink
import model.Source
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertSame
import kotlin.test.assertTrue

class GraphExtendedTest {

    // ── getSources ────────────────────────────────────────────────────────────

    @Test
    fun getSourcesReturnsSourceAddedToGraph() {
        val graph = Graph()
        val source = Source(0.0, 0.0, 0, graph, 0.0, 0, mutableListOf())
        val sources = graph.getSources()
        assertEquals(1, sources.size)
        assertSame(source, sources[0])
    }

    @Test
    fun getSourcesIgnoresPlainPoints() {
        val graph = Graph()
        Point(1.0, 1.0, 0, graph)
        assertTrue(graph.getSources().isEmpty())
    }

    @Test
    fun getSourcesIgnoresSinks() {
        val graph = Graph()
        Sink(5.0, 5.0, 0, "red", 0, graph)
        assertTrue(graph.getSources().isEmpty())
    }

    @Test
    fun getSourcesReturnsMultipleSources() {
        val graph = Graph()
        val s1 = Source(0.0, 0.0, 0, graph, 0.0, 0, mutableListOf())
        val s2 = Source(10.0, 0.0, 0, graph, 90.0, 0, mutableListOf())
        val sources = graph.getSources()
        assertEquals(2, sources.size)
        assertTrue(sources.contains(s1))
        assertTrue(sources.contains(s2))
    }

    // ── getSinks ──────────────────────────────────────────────────────────────

    @Test
    fun getSinksReturnsSinkAddedToGraph() {
        val graph = Graph()
        val sink = Sink(5.0, 5.0, 0, "red", 0, graph)
        val sinks = graph.getSinks()
        assertEquals(1, sinks.size)
        assertSame(sink, sinks[0])
    }

    @Test
    fun getSinksIgnoresPlainPoints() {
        val graph = Graph()
        Point(1.0, 1.0, 0, graph)
        assertTrue(graph.getSinks().isEmpty())
    }

    @Test
    fun getSinksIgnoresSources() {
        val graph = Graph()
        Source(0.0, 0.0, 0, graph, 0.0, 0, mutableListOf())
        assertTrue(graph.getSinks().isEmpty())
    }

    @Test
    fun getSinksReturnsMultipleSinks() {
        val graph = Graph()
        val k1 = Sink(0.0, 0.0, 0, "red", 0, graph)
        val k2 = Sink(10.0, 0.0, 0, "blue", 0, graph)
        val sinks = graph.getSinks()
        assertEquals(2, sinks.size)
        assertTrue(sinks.contains(k1))
        assertTrue(sinks.contains(k2))
    }

    @Test
    fun graphWithMixedTypesReturnsOnlySinksAndOnlySources() {
        val graph = Graph()
        val source = Source(0.0, 0.0, 0, graph, 0.0, 0, mutableListOf())
        val sink = Sink(10.0, 0.0, 0, "blue", 0, graph)
        Point(5.0, 0.0, 0, graph)

        assertEquals(1, graph.getSources().size)
        assertEquals(1, graph.getSinks().size)
        assertSame(source, graph.getSources()[0])
        assertSame(sink, graph.getSinks()[0])
    }

    // ── getRoadNetwork ────────────────────────────────────────────────────────

    @Test
    fun getRoadNetworkCreatesNewRoadNetworkWhenNoneExists() {
        val graph = Graph()
        val roadNetwork = graph.getRoadNetwork()
        assertNotNull(roadNetwork)
    }

    @Test
    fun getRoadNetworkReturnedNetworkHoldsGraph() {
        val graph = Graph()
        val roadNetwork = graph.getRoadNetwork()
        // The new road network holds a reference back to the graph
        assertNotNull(roadNetwork.getGraph())
    }

    @Test
    fun getRoadNetworkReturnsSameInstanceWhenAlreadyLinked() {
        val graph = Graph()
        val rn1 = graph.getRoadNetwork()
        // Link via setRoadNetwork so the second call finds it
        graph.setRoadNetwork(rn1)
        val rn2 = graph.getRoadNetwork()
        assertSame(rn1, rn2)
    }
}
