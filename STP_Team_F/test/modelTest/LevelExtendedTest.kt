package modelTest

import model.Graph
import model.Level
import model.Sink
import model.Source
import model.Transition
import model.VehicleType
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertSame
import kotlin.test.assertTrue

class LevelExtendedTest {

    private fun makeSource(graph: Graph) = Source(
        x = 0.0, y = 0.0, elevation = 0, graph = graph,
        direction = 0.0, spawnCount = 0, vehicleSpawnQueue = mutableListOf()
    )

    private fun makeSink(graph: Graph) = Sink(10.0, 0.0, 0, "red", 0, graph)

    // ── getSources ───────────────────────────────────────────────────────────

    @Test
    fun getSingleSourceReturnsListWithOneElement() {
        val graph = Graph()
        val source = makeSource(graph)
        val level = Level(1, "test", listOf(makeSink(graph)), source)
        assertEquals(1, level.getSources().size)
        assertSame(source, level.getSources().first())
    }

    @Test
    fun getMultipleSourcesPreservesOrder() {
        val graph = Graph()
        val s1 = makeSource(graph)
        val s2 = Source(1.0, 1.0, 0, graph, 90.0, 0, mutableListOf())
        val level = Level(2, "multi-source", listOf(makeSink(graph)), listOf(s1, s2))
        assertEquals(2, level.getSources().size)
        assertSame(s1, level.getSources()[0])
        assertSame(s2, level.getSources()[1])
    }

    @Test
    fun levelRequiresAtLeastOneSource() {
        val graph = Graph()
        var threw = false
        try {
            Level(3, "empty", listOf(makeSink(graph)), emptyList<Source>())
        } catch (e: IllegalArgumentException) {
            threw = true
        }
        assertTrue(threw)
    }

    // ── Transitions ──────────────────────────────────────────────────────────

    @Test
    fun getTransitionsIsEmptyByDefault() {
        val graph = Graph()
        val level = Level(4, "transitions", listOf(makeSink(graph)), makeSource(graph))
        assertTrue(level.getTransitions().isEmpty())
    }

    @Test
    fun addTransitionAppendsToList() {
        val graph = Graph()
        val level = Level(5, "add-transition", listOf(makeSink(graph)), makeSource(graph))
        val t = Transition(3.0, 3.0, graph, isSending = true, fromField = "F1", toField = "F2")
        level.addTransition(t)
        assertEquals(1, level.getTransitions().size)
        assertSame(t, level.getTransitions().first())
    }

    @Test
    fun removeTransitionRemovesFromList() {
        val graph = Graph()
        val level = Level(6, "remove-transition", listOf(makeSink(graph)), makeSource(graph))
        val t = Transition(0.0, 0.0, graph, isSending = false, fromField = "A", toField = "B")
        level.addTransition(t)
        level.removeTransition(t)
        assertTrue(level.getTransitions().isEmpty())
    }

    @Test
    fun multipleTransitionsCanBeAddedAndRemoved() {
        val graph = Graph()
        val level = Level(7, "multi-trans", listOf(makeSink(graph)), makeSource(graph))
        val t1 = Transition(1.0, 0.0, graph, true, "F1", "F2")
        val t2 = Transition(2.0, 0.0, graph, false, "F2", "F1")
        level.addTransition(t1)
        level.addTransition(t2)
        assertEquals(2, level.getTransitions().size)
        level.removeTransition(t1)
        assertEquals(1, level.getTransitions().size)
        assertSame(t2, level.getTransitions().first())
    }

    // ── attachGraph ──────────────────────────────────────────────────────────

    @Test
    fun attachGraphReplacesGraphOnRoadNetwork() {
        val graph1 = Graph()
        val graph2 = Graph()
        val level = Level(8, "attach", listOf(makeSink(graph1)), makeSource(graph1))
        level.attachGraph(graph2)
        assertSame(graph2, level.getRoadNetwork().getGraph())
    }

    // ── savedAt / saveStateId ────────────────────────────────────────────────

    @Test
    fun savedAtIsNullByDefault() {
        val graph = Graph()
        val level = Level(9, "default-save", listOf(makeSink(graph)), makeSource(graph))
        assertNull(level.getSavedAt())
    }

    @Test
    fun setSavedAtPersistsValue() {
        val graph = Graph()
        val level = Level(10, "saved-at", listOf(makeSink(graph)), makeSource(graph))
        level.setSavedAt("2024-06-30T10:00:00")
        assertEquals("2024-06-30T10:00:00", level.getSavedAt())
    }

    @Test
    fun saveStateIdIsNullByDefault() {
        val graph = Graph()
        val level = Level(11, "state-id", listOf(makeSink(graph)), makeSource(graph))
        assertNull(level.getSaveStateId())
    }

    @Test
    fun setSaveStateIdPersistsValue() {
        val graph = Graph()
        val level = Level(12, "save-state", listOf(makeSink(graph)), makeSource(graph))
        level.setSaveStateId("test-uuid-1234")
        assertEquals("test-uuid-1234", level.getSaveStateId())
    }

    @Test
    fun setSavedAtCanBeResetToNull() {
        val graph = Graph()
        val level = Level(13, "reset-save", listOf(makeSink(graph)), makeSource(graph))
        level.setSavedAt("2024-01-01T00:00:00")
        level.setSavedAt(null)
        assertNull(level.getSavedAt())
    }
}
