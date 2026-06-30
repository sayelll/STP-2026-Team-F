package modelTest

import model.Graph
import model.Point
import model.Position
import model.toPosition
import kotlin.test.Test
import kotlin.test.assertEquals

class PositionTest {

    @Test
    fun distanceToPointIsEuclidean() {
        val pos = Position(3.0, 0.0)
        val point = Point(0.0, 4.0, 0, Graph())
        assertEquals(5.0, pos.distanceTo(point), 0.0001)
    }

    @Test
    fun distanceToSamePointIsZero() {
        val pos = Position(7.0, 3.0)
        val point = Point(7.0, 3.0, 0, Graph())
        assertEquals(0.0, pos.distanceTo(point), 0.0001)
    }

    @Test
    fun interpolateToAtHalfwayPoint() {
        val pos = Position(0.0, 0.0)
        val target = Point(10.0, 6.0, 0, Graph())
        val mid = pos.interpolateTo(target, 0.5)
        assertEquals(5.0, mid.x, 0.0001)
        assertEquals(3.0, mid.y, 0.0001)
    }

    @Test
    fun interpolateToAtT0ReturnsSource() {
        val pos = Position(2.0, 4.0)
        val target = Point(20.0, 40.0, 0, Graph())
        val result = pos.interpolateTo(target, 0.0)
        assertEquals(2.0, result.x, 0.0001)
        assertEquals(4.0, result.y, 0.0001)
    }

    @Test
    fun interpolateToAtT1ReturnsTarget() {
        val pos = Position(2.0, 4.0)
        val target = Point(20.0, 40.0, 0, Graph())
        val result = pos.interpolateTo(target, 1.0)
        assertEquals(20.0, result.x, 0.0001)
        assertEquals(40.0, result.y, 0.0001)
    }

    @Test
    fun toPositionExtensionCopiesCoordinates() {
        val graph = Graph()
        val point = Point(8.0, 13.0, 0, graph)
        val pos = point.toPosition()
        assertEquals(8.0, pos.x, 0.0001)
        assertEquals(13.0, pos.y, 0.0001)
    }

    @Test
    fun positionIsADataClass() {
        val a = Position(1.0, 2.0)
        val b = Position(1.0, 2.0)
        assertEquals(a, b)
    }
}
