package model

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class VehicleTest {

    private fun createTestLevel(graph: Graph): Level {
        return Level(
            id = 1,
            description = "Test Level",
            sink = Sink(
                x = 100.0,
                y = 100.0,
                color = "red",
                receivedCount = 0,
                graph = graph
            ),
            source = Source(
                x = 0.0,
                y = 0.0,
                direction = 0.0,
                spawnRate = 1.0,
                color = "red",
                spawnCount = 0,
                graph = graph
            )
        )
    }

    @Test
    fun vehicleMovesTowardsTarget() {

        val graph = Graph()

        val start = Point(0.0, 0.0, graph)
        val target = Point(10.0, 10.0, graph)

        val level = createTestLevel(graph)

        val vehicle = Vehicle(
            type = VehicleType(
                speed = 10.0,
                name = "Car",
                acceleration = 1.0
            ),
            currentPoint = start,
            color = "red",
            id = 1,
            roadNetwork = level.getRoadNetwork(),
            path = mutableListOf(target)
        )

        vehicle.update(0.5)

        val current = vehicle.getCurrentPoint()

        assertTrue(current.getX() > 0.0)
        assertTrue(current.getY() > 0.0)

        assertTrue(current.getX() < 10.0)
        assertTrue(current.getY() < 10.0)
    }

    @Test
    fun vehicleReachesWaypoint() {

        val graph = Graph()

        val start = Point(0.0, 0.0, graph)
        val target = Point(10.0, 0.0, graph)

        val level = createTestLevel(graph)

        val vehicle = Vehicle(
            type = VehicleType(
                speed = 36.0,
                name = "Car",
                acceleration = 1.0
            ),
            currentPoint = start,
            color = "blue",
            id = 2,
            roadNetwork = level.getRoadNetwork(),
            path = mutableListOf(target)
        )

        vehicle.update(2.0)

        assertEquals(
            target,
            vehicle.getCurrentPoint()
        )
    }

    @Test
    fun vehicleFollowsMultipleWaypoints() {

        val graph = Graph()

        val start = Point(0.0, 0.0, graph)

        val middle = Point(
            10.0,
            0.0,
            graph
        )

        val end = Point(
            20.0,
            0.0,
            graph
        )

        val level = createTestLevel(graph)

        val vehicle = Vehicle(
            type = VehicleType(
                speed = 36.0,
                name = "Truck",
                acceleration = 1.0
            ),
            currentPoint = start,
            color = "green",
            id = 3,
            roadNetwork = level.getRoadNetwork(),
            path = mutableListOf(
                middle,
                end
            )
        )

        vehicle.update(3.0)

        assertEquals(
            end,
            vehicle.getCurrentPoint()
        )
    }
    @Test
    fun vehicleDoesNotMoveWithoutPath() {

        val graph = Graph()

        val start = Point(
            0.0,
            0.0,
            graph
        )

        val level = createTestLevel(graph)

        val vehicle = Vehicle(
            type = VehicleType(
                speed = 50.0,
                name = "Car",
                acceleration = 1.0
            ),
            currentPoint = start,
            color = "yellow",
            id = 4,
            roadNetwork = level.getRoadNetwork()
        )

        vehicle.update(1.0)

        assertEquals(
            start,
            vehicle.getCurrentPoint()
        )
    }
}
