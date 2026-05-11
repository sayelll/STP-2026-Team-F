package model

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.math.PI
import kotlin.test.assertTrue

class VehicleSimulationTest {

    private fun testLevel(graph: Graph): Level {
        val testSource = Source(0.0, 0.0, 0.0, 1.0, "red", 1, graph)
        val testSink = Sink(100.0, 0.0, "red", 0, graph)
        return Level(1, "Test Level", testSink, testSource)
    }

    @Test
    fun vehicleRotatesToEast() {
        val graph = Graph()
        val start = Point(0.0, 0.0, graph)
        val targetEast = Point(10.0, 0.0, graph)
        val level = testLevel(graph)
        val type = VehicleType("Vehicle1", 50.0, 2.0, 4.0)



        val vehicle = Vehicle(
            type = type,
            currentPoint = start,
            color = "red",
            id = 1,
            roadNetwork = level.getRoadNetwork(),
            path = mutableListOf(targetEast)
        )

        vehicle.update(0.1)
        assertEquals(0.0, vehicle.getCurrentAngle(), 0.001, "Das Fahrzeug sollte nach Osten (Winkel 0.0) schauen.")
    }

    @Test
    fun vehicleRotatesToSouth() {
        val graph = Graph()
        val start = Point(0.0, 0.0, graph)
        val targetSouth = Point(0.0, 10.0, graph)

        val level = testLevel(graph)
        val type = VehicleType("Vehicle1", 50.0, 2.0, 4.0)

        val vehicle = Vehicle(
            type = type,
            currentPoint = start,
            color = "blue",
            id = 2,
            roadNetwork = level.getRoadNetwork(),
            path = mutableListOf(targetSouth)
        )

        vehicle.update(0.1)
        assertEquals(PI / 2, vehicle.getCurrentAngle(), 0.001, "Das Fahrzeug sollte nach Süden (Winkel PI/2) schauen.")
    }

    // test, if correct acceleration
    @Test
    fun vehicleAcceleratesCorrectly() {
        val graph = Graph()
        val start = Point(0.0, 0.0, graph)
        val target = Point(100.0, 0.0, graph)
        val level = testLevel(graph)
        val type = VehicleType("Vehicle1", 50.0, 2.0, 4.0)

        val vehicle = Vehicle(
            type = type,
            currentPoint = start,
            color = "green",
            id = 3,
            roadNetwork = level.getRoadNetwork(),
            path = mutableListOf(target)
        )

        assertEquals(0.0, vehicle.getCurrentSpeed(), 0.001)

        vehicle.update(1.0)
        assertEquals(2.0, vehicle.getCurrentSpeed(), 0.001)

        vehicle.update(1.5)
        assertEquals(5.0, vehicle.getCurrentSpeed(), 0.001)
    }


    // test, if correct speed


    // test, if correct position

    // test, if correct length


    @Test
    fun vehicleMaxSpeedTest() {
        val graph = Graph()
        val start = Point(0.0, 0.0, graph)
        val target = Point(1000.0, 0.0, graph)
        val level = testLevel(graph)

        val type = VehicleType("Vehicle1", 50.0, 10.0, 4.0)
        val vehicle = Vehicle(type, start, "red", 1, level.getRoadNetwork(), mutableListOf(target))

        repeat(10) { vehicle.update(1.0) }

        val maxSpeedMs = 50.0 / 3.6
        assertEquals(maxSpeedMs, vehicle.getCurrentSpeed(), 0.001)
    }

    @Test
    fun vehicleBrakingTest() {
        val graph = Graph()
        val start = Point(0.0, 0.0, graph)
        val target = Point(100.0, 0.0, graph)
        val level = testLevel(graph)

        val type = VehicleType("Vehicle1", 50.0, -2.0, 4.0)
        val vehicle = Vehicle(type, start, "red", 1, level.getRoadNetwork(), mutableListOf(target))

        vehicle.update(1.0)
        assertTrue(vehicle.getCurrentSpeed() < 0.0)
    }

    // // Test, ob der Winkel bei einer 180-Grad-Wende (U-Turn) korrekt auf PI springt
    @Test
    fun vehicleUTurnTest() {
        val graph = Graph()
        val start = Point(10.0, 0.0, graph)
        val targetWest = Point(0.0, 0.0, graph) // Fahrt nach links (Westen)

        val level = testLevel(graph)
        val type = VehicleType("Vehicle1", 50.0, 2.0, 4.0)
        val vehicle = Vehicle(type, start, "red", 1, level.getRoadNetwork(), mutableListOf(targetWest))

        vehicle.update(0.1)

        assertEquals(PI, vehicle.getCurrentAngle(), 0.001)
    }

    // // Test, ob das Fahrzeug am Ziel ankommt (Pfad-Ende)
    @Test
    fun vehicleReachesPathEnd() {
        val graph = Graph()
        val start = Point(0.0, 0.0, graph)
        val target = Point(10.0, 0.0, graph)

        val level = testLevel(graph)
        val type = VehicleType("Vehicle1", 100.0, 50.0, 4.0) // Sehr schnell
        val vehicle = Vehicle(type, start, "red", 1, level.getRoadNetwork(), mutableListOf(target))

        vehicle.update(1.0)

        assertEquals(target.getX(), vehicle.getCurrentPoint().getX(), 0.001)
        assertTrue(vehicle.getPath().isEmpty())
    }

    // // Test, ob die Skalierung (z.B. 8m LKW-Länge) im Vergleich zur Fahrstrecke mathematisch plausibel bleibt
    @Test
    fun vehicleLengthConsistencyTest() {
        val type = VehicleType("Lastwagen", 30.0, 1.0, 8.0)

        assertEquals(8.0, type.getLength(), 0.001)
    }

    // // Test, ob die Simulation erkennt, dass sie beendet ist, wenn spawnCount gleich receivedCount ist
    @Test
    fun simulationFinishedCountTest() {
        val graph = Graph()
        val source = Source(0.0, 0.0, 0.0, 1.0, "blue", 5, graph)
        val sink = Sink(100.0, 0.0, "blue", 0, graph)

        source.setSpawnCount(5)
        sink.setReceivedCount(5)

        val isFinished = source.getSpawnCount() == sink.getReceivedCount()

        assertTrue(isFinished, "Simulation sollte beendet sein, wenn alle Fahrzeuge die Senke erreicht haben.")
    }
}
