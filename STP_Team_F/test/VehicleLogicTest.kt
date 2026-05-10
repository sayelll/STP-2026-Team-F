package model

import kotlin.test.Test
import kotlin.test.assertEquals

class VehicleTest {
    // For reference: The speed is given in "km/h" which is then converted into "m/s" (dividing by 3.6).
    // Thus, a speed of 36.0 is equivalent to 10 meters (units) per second (time unit).

    // Checks if the Vehicle object moves correctly in a straight line.
    @Test
    fun vehiclePositionMatchesDrivenDistanceOnStraightEdge() {
        // Creates a Level object containing a Graph that is a straight line.
        val graph = Graph()
        val start = Point(0.0, 0.0, graph)
        val target = Point(10.0, 0.0, graph)
        val level = createTestLevel(graph, "Straight Edge Test")

        // Creates a Vehicle object.
        val vehicle = Vehicle(
            type = VehicleType(
                speed = 36.0,
                name = "Car",
                acceleration = 1.0
            ),
            currentPoint = start,
            color = "red",
            id = 10,
            roadNetwork = level.getRoadNetwork(),
            path = mutableListOf(target)
        )

        // Uses the function update() to get the vehicle's new location after 0.5 units of time.
        vehicle.update(0.5)

        // Asserts that the vehicle's position matches the expected position (x=0+0.5*10=5, y=0+0.5*0=0).
        // The tolerance is added to allow small calculation errors due to machine precision.
        val current = vehicle.getCurrentPoint()
        assertEquals(5.0, current.getX(), 0.0001)
        assertEquals(0.0, current.getY(), 0.0001)
        assertEquals(5.0, start.distanceTo(current), 0.0001)
    }

    // Checks if the Vehicle object moves correctly in a diagonal line.
    @Test
    fun vehiclePositionMatchesDrivenDistanceOnDiagonalEdge() {
        // Creates a Level object containing a Graph that is a diagonal line.
        val graph = Graph()
        val start = Point(0.0, 0.0, graph)
        val target = Point(6.0, 8.0, graph)
        val level = createTestLevel(graph, "Diagonal Edge Test")

        // Creates a Vehicle object.
        val vehicle = Vehicle(
            type = VehicleType(
                speed = 36.0,
                name = "Car",
                acceleration = 1.0
            ),
            currentPoint = start,
            color = "red",
            id = 11,
            roadNetwork = level.getRoadNetwork(),
            path = mutableListOf(target)
        )

        // Uses the function update() to get the vehicle's new location after 0.5 units of time.
        vehicle.update(0.5)

        // Asserts that the vehicle's position matches the expected position.
        // The edge length is 10 and the vehicle drives 5 units, so the "progress" t along the line is 0.5.
        // Thus, we get x=0+t*6=0+0.5*6=3, y=0+t*8=0+0.5*8=4.
        // The tolerance is added to allow small calculation errors due to machine precision.
        val current = vehicle.getCurrentPoint()
        assertEquals(3.0, current.getX(), 0.0001)
        assertEquals(4.0, current.getY(), 0.0001)
        assertEquals(5.0, start.distanceTo(current), 0.0001)
    }

    @Test
    fun vehicleReachesWaypoint() {
        // Creates a Level object containing a Graph that is a straight line.
        val graph = Graph()
        val start = Point(0.0, 0.0, graph)
        val target = Point(10.0, 0.0, graph)
        val level = createTestLevel(graph, "Test Level")

        // Creates a Vehicle object.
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

        // Uses the function update() to get the vehicle's new location after 2 units of time.
        vehicle.update(2.0)

        // Asserts that the vehicle arrived at the target point.
        assertEquals(
            target,
            vehicle.getCurrentPoint()
        )
    }

    @Test
    fun vehicleMovesAcrossMultipleWaypointsWithCorrectIntermediatePosition() {
        // Creates a Level object containing a Graph that is a horizontal line followed by a vertical line.
        val graph = Graph()
        val start = Point(0.0, 0.0, graph)
        val middle = Point(10.0, 0.0, graph)
        val end = Point(10.0, 10.0, graph)
        val level = createTestLevel(graph, "Multi Edge Distance Test")

        // Creates a Vehicle object.
        val vehicle = Vehicle(
            type = VehicleType(
                speed = 36.0,
                name = "Car",
                acceleration = 1.0
            ),
            currentPoint = start,
            color = "red",
            id = 12,
            roadNetwork = level.getRoadNetwork(),
            path = mutableListOf(middle, end)
        )

        // Uses the function update() to get the vehicle's new location after 1.5 units of time.
        vehicle.update(1.5)

        // Asserts that the vehicle's position matches the expected position.
        // The vehicle drives 15 units: 10 to the middle point and 5 units up the second edge, ending at (10, 5).
        // The tolerance is added to allow small calculation errors due to machine precision.
        var current = vehicle.getCurrentPoint()
        assertEquals(10.0, current.getX(), 0.0001)
        assertEquals(5.0, current.getY(), 0.0001)
        assertEquals(1, vehicle.getPath().size)
        assertEquals(end, vehicle.getPath().first())

        // Uses the function update() again to get the vehicle's new location after 0.5 units of time.
        vehicle.update(0.5)

        // Asserts that the vehicle arrived at the end point.
        current = vehicle.getCurrentPoint()
        assertEquals(end, current)
        assertEquals(0, vehicle.getPath().size)
    }

    @Test
    fun vehicleDoesNotMoveWithoutPath() {
        // Creates a Level object containing a Graph with a start point for the vehicle but no path.
        val graph = Graph()
        val start = Point(
            0.0,
            0.0,
            graph
        )
        val level = createTestLevel(graph, "Test Level")

        // Creates a Vehicle object.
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

        // Uses the function update() to get the vehicle's new location after 1 unit of time.
        vehicle.update(1.0)

        // Asserts that the vehicle did not move from the start point.
        assertEquals(
            start,
            vehicle.getCurrentPoint()
        )
    }
}

// Creates a dummy Source and Sink to initialize a temporary Level object with a given Graph object.
private fun createTestLevel(graph: Graph, description: String): Level {
    val source = Source(0.0, 0.0, 0.0, 1.0, "red", 0, graph)
    val sink = Sink(20.0, 0.0, "red", 0, graph)
    return Level(1, description, sink, source)
}
