package modelTest

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertSame
import kotlin.test.assertTrue
import model.Graph
import model.Level
import model.Sink
import model.Source
import model.Transition

class TransitionTest {

    @Test
    fun transitionStoresItsAttributes() {
        val graph = Graph()

        val transition = Transition(
            x = 100.0,
            y = 50.0,
            graph = graph,
            isSending = true,
            fromField = "field-a",
            toField = "field-b",
            nodeId = "transition-1"
        )

        assertEquals(100.0, transition.getX())
        assertEquals(50.0, transition.getY())
        assertEquals(0, transition.getElevation())

        assertEquals("transition-1", transition.nodeId)
        assertEquals("field-a", transition.fromField)
        assertEquals("field-b", transition.toField)
    }

    @Test
    fun sendingTransitionIsNotReceiving() {
        val graph = Graph()

        val transition = Transition(
            x = 100.0,
            y = 50.0,
            graph = graph,
            isSending = true,
            fromField = "field-a",
            toField = "field-b",
            nodeId = "transition-2"
        )

        assertTrue(transition.isSending)
        assertFalse(transition.isReceiving)
    }

    @Test
    fun receivingTransitionIsNotSending() {
        val graph = Graph()

        val transition = Transition(
            x = 0.0,
            y = 40.0,
            graph = graph,
            isSending = false,
            fromField = "field-b",
            toField = "field-a",
            nodeId = "transition-3"
        )

        assertFalse(transition.isSending)
        assertTrue(transition.isReceiving)
    }

    @Test
    fun levelStoresAndRemovesTransition() {
        val graph = Graph()

        val source = Source(
            x = 0.0,
            y = 0.0,
            elevation = 0,
            direction = 0.0,
            spawnCount = 0,
            graph = graph,
            vehicleSpawnQueue = mutableListOf()
        )

        val sink = Sink(
            x = 100.0,
            y = 50.0,
            elevation = 0,
            color = "red",
            receivedCount = 0,
            graph = graph
        )

        val level = Level(
            id = 1,
            description = "Transition test level",
            sinks = listOf(sink),
            source = source
        )

        val transition = Transition(
            x = 100.0,
            y = 25.0,
            graph = graph,
            isSending = true,
            fromField = "field-a",
            toField = "field-b",
            nodeId = "transition-4"
        )

        level.addTransition(transition)

        assertEquals(1, level.getTransitions().size)
        assertSame(transition, level.getTransitions().first())

        level.removeTransition(transition)

        assertTrue(level.getTransitions().isEmpty())
    }
}
