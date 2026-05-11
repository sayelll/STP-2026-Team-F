package model

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class VehicleTest {

    private fun testLevel(graph: Graph): Level {
        val testSource = Source(0.0, 0.0, 0.0, 1.0, "red", 1, graph)
        val testSink = Sink(100.0, 0.0, "red", 0, graph)
        return Level(1, "Test Level", testSink, testSource)
    }

    @Test
    fun vehicleMovesTowardsTarget() {
        val graph = Graph()
        val level = testLevel(graph)

        val start = Point(0.0, 0.0, graph)
        val target = Point(10.0, 10.0, graph)


        val vehicle = Vehicle(
            type = VehicleType(
                name = "Car",
                speed = 10.0,
                acceleration = 1.0,
                length = 4.0
            ),
            currentPoint = start,
            color = "red",
            id = 1,
            roadNetwork = level.getRoadNetwork(),
            path = mutableListOf(target)
        )

        vehicle.update(0.5)

        val current = vehicle.getCurrentPoint()
        assertTrue(current.getX() > 0.0, "X sollte sich erhöht haben")
        assertTrue(current.getY() > 0.0, "Y sollte sich erhöht haben")
    }

    @Test
    fun vehicleReachesWaypoint() {
        val graph = Graph()

        val start = Point(0.0, 0.0, graph)
        val target = Point(10.0, 0.0, graph)

        val level = testLevel(graph)

        val vehicle = Vehicle(
            type = VehicleType(
                name = "Car",
                speed = 36.0,
                acceleration = 1.0,
                length = 4.0
            ),
            currentPoint = start,
            color = "blue",
            id = 2,
            roadNetwork = level.getRoadNetwork(),
            path = mutableListOf(target)
        )

        vehicle.update(5.0)

        assertEquals(target.getX(), vehicle.getCurrentPoint().getX(), 0.001)
    }

    @Test
    fun vehicleFollowsMultipleWaypoints() {
        val graph = Graph()

        val level = testLevel(graph)

        val start = Point(0.0, 0.0, graph)
        val middle = Point(10.0, 0.0, graph)
        val end = Point(20.0, 0.0, graph)



        val vehicle = Vehicle(
            type = VehicleType(
                name = "Truck",
                speed = 36.0,
                acceleration = 1.0,
                length = 8.0
            ),
            currentPoint = start,
            color = "green",
            id = 3,
            roadNetwork = level.getRoadNetwork(),
            path = mutableListOf(middle, end)
        )

        vehicle.update(10.0)

        assertEquals(end.getX(), vehicle.getCurrentPoint().getX(), 0.001)
    }

    @Test
    fun vehicleDoesNotMoveWithoutPath() {
        val graph = Graph()
        val level = testLevel(graph)
        val start = Point(0.0, 0.0, graph)

        val vehicle = Vehicle(
            type = VehicleType(
                name = "Car",
                speed = 50.0,
                acceleration = 1.0,
                length = 4.0
            ),
            currentPoint = start,
            color = "yellow",
            id = 4,
            roadNetwork = level.getRoadNetwork()
        )

        vehicle.update(1.0)

        assertEquals(start.getX(), vehicle.getCurrentPoint().getX(), 0.001)
        assertEquals(start.getY(), vehicle.getCurrentPoint().getY(), 0.001)
    }
}
