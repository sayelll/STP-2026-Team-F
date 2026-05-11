package modelTest

import model.Graph
import model.Level
import model.Point
import model.Sink
import model.Source
import model.Vehicle
import model.VehicleType
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class VehicleTest {

    @Test
    fun vehicleMovesTowardsTarget() {

        val graph = Graph()

        val start = Point(0.0, 0.0, graph)
        val target = Point(10.0, 10.0, graph)

        val level = Level(
            id = 1,
            description = "Test",
            Sink(10.0, 10.0, "red", 5, Graph()),
            Source(100.0, 100.0, 0.0, 10.0, "red", 10, Graph())

        )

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

        val level = Level(
            id = 1,
            description = "Test Level",
            Sink(10.0, 10.0, "red", 5, Graph()),
            Source(100.0, 100.0, 0.0, 10.0, "red", 10, Graph())
        )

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

        val level = Level(
            id = 1,
            description = "Test Level",
            Sink(10.0, 10.0, "red", 5, Graph()),
            Source(100.0, 100.0, 0.0, 10.0, "red", 10, Graph())
        )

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

        val level = Level(
            id = 1,
            description = "Test Level",
            Sink(10.0, 10.0, "red", 5, Graph()),
            Source(100.0, 100.0, 0.0, 10.0, "red", 10, Graph())
        )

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
