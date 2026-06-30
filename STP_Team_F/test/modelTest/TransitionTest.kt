package modelTest

import model.Graph
import model.Point
import model.Transition
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertSame
import kotlin.test.assertTrue

class TransitionTest {

    @Test
    fun transitionHoldsCorrectCoordinates() {
        val graph = Graph()
        val t = Transition(5.0, 7.0, graph, isSending = true, fromField = "A", toField = "B")
        assertEquals(5.0, t.getX())
        assertEquals(7.0, t.getY())
    }

    @Test
    fun transitionIsSendingFlag() {
        val graph = Graph()
        val sending = Transition(0.0, 0.0, graph, isSending = true, fromField = "X", toField = "Y")
        val receiving = Transition(1.0, 1.0, graph, isSending = false, fromField = "Y", toField = "X")
        assertTrue(sending.isSending)
        assertFalse(receiving.isSending)
    }

    @Test
    fun transitionFieldNamesAreStored() {
        val graph = Graph()
        val t = Transition(0.0, 0.0, graph, isSending = false, fromField = "field-1", toField = "field-2")
        assertEquals("field-1", t.fromField)
        assertEquals("field-2", t.toField)
    }

    @Test
    fun transitionBelongsToItsGraph() {
        val graph = Graph()
        val t = Transition(3.0, 4.0, graph, isSending = true, fromField = "F", toField = "G")
        assertSame(graph, t.getGraph())
    }

    @Test
    fun transitionIsAPoint() {
        val graph = Graph()
        val t = Transition(1.0, 2.0, graph, isSending = false, fromField = "a", toField = "b")
        assertTrue(t is Point)
    }
}
