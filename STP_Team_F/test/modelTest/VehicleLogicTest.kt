package modelTest

import model.Graph
import model.Level
import model.Point
import model.Sink
import model.Source
import model.Vehicle
import model.VehicleType
import kotlin.math.PI
import kotlin.math.sqrt
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertSame
import kotlin.test.assertTrue

class VehicleLogicTest {
    // Speed is stored as km/h and converted by Vehicle to m/s by dividing by 3.6.
    // 36.0 km/h equals 10 distance units per second in these tests.
    // Acceleration is intentionally high so the vehicle reaches max speed in the first update.

    @Test
    fun vehiclePositionMatchesDrivenDistanceOnStraightEdge() {
        val graph = Graph()
        val start = Point(0.0, 0.0, 0, graph)
        val target = Point(10.0, 0.0, 0, graph)
        val level = createTestLevel(graph, "Straight Edge Test")

        val vehicle = Vehicle(
            type = testVehicleType(),
            currentPoint = start,
            color = "red",
            id = 10,
            roadNetwork = level.getRoadNetwork(),
            path = mutableListOf(target)
        )

        vehicle.update(1.0)

        val current = vehicle.getCurrentPosition()
        assertEquals(10.0, current.x, 0.0001)
        assertEquals(0.0, current.y, 0.0001)
        assertEquals(10.0, current.x - start.getX(), 0.0001)
    }

    @Test
    fun vehicleMovementDoesNotAddIntermediatePositionsToGraph() {
        val graph = Graph()
        val start = Point(0.0, 0.0, 0, graph)
        val target = Point(10.0, 0.0, 0, graph)
        val level = createTestLevel(graph, "Graph Mutation Test")
        val originalPoints = graph.getPoints().toList()

        val vehicle = Vehicle(
            type = testVehicleType(),
            currentPoint = start,
            color = "red",
            id = 14,
            roadNetwork = level.getRoadNetwork(),
            path = mutableListOf(target)
        )

        vehicle.update(0.5)

        assertEquals(originalPoints, graph.getPoints())
    }

    @Test
    fun vehiclePositionMatchesDrivenDistanceOnDiagonalEdge() {
        val graph = Graph()
        val start = Point(0.0, 0.0, 0, graph)
        val target = Point(6.0, 8.0, 0, graph)
        val level = createTestLevel(graph, "Diagonal Edge Test")

        val vehicle = Vehicle(
            type = testVehicleType(),
            currentPoint = start,
            color = "red",
            id = 11,
            roadNetwork = level.getRoadNetwork(),
            path = mutableListOf(target)
        )

        vehicle.update(0.5)

        val current = vehicle.getCurrentPosition()
        assertEquals(1.5, current.x, 0.0001)
        assertEquals(2.0, current.y, 0.0001)
        assertEquals(2.5, sqrt(current.x * current.x + current.y * current.y), 0.0001)
    }

    @Test
    fun vehicleReachesWaypoint() {
        val graph = Graph()
        val start = Point(0.0, 0.0, 0, graph)
        val target = Point(10.0, 0.0, 0, graph)
        val level = createTestLevel(graph, "Waypoint Test")

        val vehicle = Vehicle(
            type = testVehicleType(),
            currentPoint = start,
            color = "blue",
            id = 2,
            roadNetwork = level.getRoadNetwork(),
            path = mutableListOf(target)
        )

        vehicle.update(2.0)

        assertEquals(target, vehicle.getCurrentPoint())
    }

    @Test
    fun vehicleMovesAcrossMultipleWaypointsWithCorrectIntermediatePosition() {
        val graph = Graph()
        val start = Point(0.0, 0.0, 0, graph)
        val middle = Point(10.0, 0.0, 0, graph)
        val end = Point(10.0, 10.0, 0, graph)
        val level = createTestLevel(graph, "Multi Edge Distance Test")

        val vehicle = Vehicle(
            type = testVehicleType(),
            currentPoint = start,
            color = "red",
            id = 12,
            roadNetwork = level.getRoadNetwork(),
            path = mutableListOf(middle, end)
        )

        vehicle.update(1.0)

        val current = vehicle.getCurrentPosition()
        assertEquals(10.0, current.x, 0.0001)
        assertEquals(0.0, current.y, 0.0001)
        assertEquals(1, vehicle.getPath().size)
        assertEquals(end, vehicle.getPath().first())

        vehicle.update(1.0)

        assertEquals(end, vehicle.getCurrentPoint())
        assertEquals(0, vehicle.getPath().size)
    }

    @Test
    fun vehicleDoesNotMoveWithoutPath() {
        val graph = Graph()
        val start = Point(0.0, 0.0, 0, graph)
        val level = createTestLevel(graph, "No Path Test")

        val vehicle = Vehicle(
            type = testVehicleType(speed = 50.0),
            currentPoint = start,
            color = "yellow",
            id = 4,
            roadNetwork = level.getRoadNetwork()
        )

        vehicle.update(1.0)

        assertEquals(start, vehicle.getCurrentPoint())
        assertEquals(0.0, vehicle.getCurrentSpeed(), 0.0001)
    }

    @Test
    fun vehicleAcceleratesBeforeReachingMaxSpeed() {
        val graph = Graph()
        val start = Point(0.0, 0.0, 0, graph)
        val target = Point(100.0, 0.0, 0, graph)
        val level = createTestLevel(graph, "Acceleration Test")

        val vehicle = Vehicle(
            type = testVehicleType(speed = 36.0, acceleration = 2.0),
            currentPoint = start,
            color = "green",
            id = 5,
            roadNetwork = level.getRoadNetwork(),
            path = mutableListOf(target)
        )

        vehicle.update(0.5)

        assertEquals(5.0, vehicle.getCurrentSpeed(), 0.0001)
        assertEquals(2.5, vehicle.getCurrentPosition().x, 0.0001)
        assertEquals(0.0, vehicle.getCurrentPosition().y, 0.0001)
    }

    @Test
    fun vehicleSpeedIsCappedAtVehicleTypeMaxSpeed() {
        val graph = Graph()
        val start = Point(0.0, 0.0, 0, graph)
        val target = Point(100.0, 0.0, 0, graph)
        val level = createTestLevel(graph, "Max Speed Test")

        val vehicle = Vehicle(
            type = testVehicleType(speed = 36.0, acceleration = 100.0),
            currentPoint = start,
            color = "purple",
            id = 6,
            roadNetwork = level.getRoadNetwork(),
            path = mutableListOf(target)
        )

        vehicle.update(1.0)

        assertEquals(10.0, vehicle.getCurrentSpeed(), 0.0001)
        assertEquals(10.0, vehicle.getCurrentPosition().x, 0.0001)
    }

    @Test
    fun vehicleSlowsSmoothlyTowardsTemporarySpeedLimit() {
        val graph = Graph()
        val start = Point(0.0, 0.0, 0, graph)
        val target = Point(100.0, 0.0, 0, graph)
        val level = createTestLevel(graph, "Temporary Speed Limit Test")

        val vehicle = Vehicle(
            type = VehicleType.BLUECAR,
            currentPoint = start,
            color = "blue",
            id = 15,
            roadNetwork = level.getRoadNetwork(),
            path = mutableListOf(target)
        )

        vehicle.update(1.0)
        assertEquals(10.0, vehicle.getCurrentSpeed(), 0.0001)

        vehicle.update(0.5, speedLimit = 3.0)

        assertEquals(5.0, vehicle.getCurrentSpeed(), 0.0001)
        assertEquals(12.5, vehicle.getCurrentPosition().x, 0.0001)

        vehicle.update(0.5, speedLimit = 3.0)
        assertEquals(3.0, vehicle.getCurrentSpeed(), 0.0001)
        assertEquals(14.0, vehicle.getCurrentPosition().x, 0.0001)
    }

    @Test
    fun vehicleUpdatesAngleTowardsCurrentTarget() {
        val graph = Graph()
        val start = Point(0.0, 0.0, 0, graph)
        val target = Point(0.0, 10.0, 0, graph)
        val level = createTestLevel(graph, "Angle Test")

        val vehicle = Vehicle(
            type = testVehicleType(),
            currentPoint = start,
            color = "orange",
            id = 7,
            roadNetwork = level.getRoadNetwork(),
            path = mutableListOf(target)
        )

        vehicle.update(0.1)

        assertEquals(PI / 2.0, vehicle.getCurrentAngle(), 0.0001)
    }

    @Test
    fun vehicleArrivingAtSinkIncrementsReceivedCountAndLeavesRoadNetwork() {
        val graph = Graph()
        val source = Source(
            0.0, 0.0, 0, 0.0, 1.0, 0, 0,
            vehicleSpawnQueue = mutableListOf<VehicleType>(),
            graph = graph
        )
        val sink = Sink(10.0, 0.0, 0, "red", 0, graph)
        val level = Level(1, "Sink Arrival Test", listOf(sink), source)

        val vehicle = Vehicle(
            type = testVehicleType(),
            currentPoint = source,
            color = "red",
            id = 8,
            roadNetwork = level.getRoadNetwork(),
            path = mutableListOf(sink)
        )

        assertTrue(level.getRoadNetwork().getVehicles().contains(vehicle))

        vehicle.update(10.0)

        assertEquals(sink, vehicle.getCurrentPoint())
        assertEquals(1, sink.getReceivedCount())
        assertFalse(level.getRoadNetwork().getVehicles().contains(vehicle))
    }

    @Test
    fun setRoadNetworkMovesVehicleBetweenNetworks() {
        val firstGraph = Graph()
        val secondGraph = Graph()
        val start = Point(0.0, 0.0, 0, firstGraph)
        val firstLevel = createTestLevel(firstGraph, "First Network")
        val secondLevel = createTestLevel(secondGraph, "Second Network")

        val vehicle = Vehicle(
            type = testVehicleType(),
            currentPoint = start,
            color = "white",
            id = 9,
            roadNetwork = firstLevel.getRoadNetwork()
        )

        vehicle.setRoadNetwork(secondLevel.getRoadNetwork())

        assertSame(secondLevel.getRoadNetwork(), vehicle.getRoadNetwork())
        assertFalse(firstLevel.getRoadNetwork().getVehicles().contains(vehicle))
        assertTrue(secondLevel.getRoadNetwork().getVehicles().contains(vehicle))
    }

    @Test
    fun setPointKeepsVehicleAndPointInSync() {
        val graph = Graph()
        val point = Point(5.0, 6.0, 0, graph)
        val level = createTestLevel(graph, "Point Sync Test")
        val vehicle = Vehicle(
            type = testVehicleType(),
            currentPoint = point,
            color = "black",
            id = 13,
            roadNetwork = level.getRoadNetwork()
        )

        vehicle.setPoint(point)

        assertSame(point, vehicle.getPoint())
        assertSame(vehicle, point.getVehicle())

        vehicle.setPoint(null)

        assertNull(vehicle.getPoint())
        assertNull(point.getVehicle())
    }
}

private fun testVehicleType(speed: Double = 36.0, acceleration: Double = 100.0): VehicleType {
    return VehicleType.BLUECAR
}

private fun createTestLevel(graph: Graph, description: String): Level {
    val source = Source(
        0.0, 0.0, 0, 0.0, 1.0, 0, 0,
        vehicleSpawnQueue = mutableListOf<VehicleType>(),
        graph = graph
    )
    val sink = Sink(20.0, 0.0, 0, "red", 0, graph)
    return Level(1, description, listOf(sink), source)
}
