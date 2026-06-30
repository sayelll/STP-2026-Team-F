package modelTest

import model.Graph
import model.Sink
import model.Source
import model.VehicleType
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

class SourceExtendedTest {

    private fun makeSource(
        graph: Graph = Graph(),
        spawnQueue: MutableList<VehicleType> = mutableListOf()
    ) = Source(
        x = 0.0, y = 0.0, elevation = 0, graph = graph,
        direction = 0.0, spawnCount = 0, vehicleSpawnQueue = spawnQueue
    )

    private fun carType(color: String = "red") =
        VehicleType("Car", 4.0, color, 130.0, 15.0, 70.0, 1.0)

    private fun bikeType(color: String = "blue") =
        VehicleType("Bike", 2.0, color, 110.0, 30.0, 80.0, 1.0)

    private fun truckType(color: String = "green") =
        VehicleType("Truck", 8.0, color, 80.0, 8.0, 50.0, 1.0)

    // ── Screen coordinates ────────────────────────────────────────────────────

    @Test
    fun screenXAndYDefaultToNegativeOne() {
        val source = makeSource()
        assertEquals(-1.0, source.getScreenX())
        assertEquals(-1.0, source.getScreenY())
    }

    @Test
    fun setScreenXPersistsValue() {
        val source = makeSource()
        source.setScreenX(120.0)
        assertEquals(120.0, source.getScreenX())
    }

    @Test
    fun setScreenYPersistsValue() {
        val source = makeSource()
        source.setScreenY(240.0)
        assertEquals(240.0, source.getScreenY())
    }

    @Test
    fun screenXFromConstructorIsHonored() {
        val graph = Graph()
        val source = Source(
            x = 0.0, y = 0.0, elevation = 0, graph = graph,
            direction = 0.0, spawnCount = 0, vehicleSpawnQueue = mutableListOf(),
            screenX = 300.0, screenY = 400.0
        )
        assertEquals(300.0, source.getScreenX())
        assertEquals(400.0, source.getScreenY())
    }

    // ── addVehicle ────────────────────────────────────────────────────────────

    @Test
    fun addVehicleIncreasesSpawnQueueSize() {
        val source = makeSource()
        source.addVehicle(carType("red"))
        assertEquals(1, source.getVehicleSpawnQueue().size)
    }

    @Test
    fun addVehicleMultipleTimesAddsMultipleEntries() {
        val source = makeSource()
        source.addVehicle(carType("red"))
        source.addVehicle(carType("red"))
        assertEquals(2, source.getVehicleSpawnQueue().size)
    }

    @Test
    fun addVehicleDifferentColorsAreBothTracked() {
        val source = makeSource()
        source.addVehicle(carType("red"))
        source.addVehicle(carType("blue"))
        assertEquals(2, source.getVehicleSpawnQueue().size)
        assertTrue(source.getVehicleSpawnQueue().any { it.getColor() == "red" })
        assertTrue(source.getVehicleSpawnQueue().any { it.getColor() == "blue" })
    }

    @Test
    fun addVehicleUpdatesParametersFromNewType() {
        val source = makeSource()
        // The default parameter for Car/red has speed 130; add one with speed 200
        val fast = VehicleType("Car", 4.0, "red", 200.0, 15.0, 70.0, 1.0)
        source.addVehicle(fast)
        // The stored parameter entry should reflect the new speed
        val params = source.getVehicleTypeParameters("Car", "red")
        assertEquals(200.0, params.getMaxSpeed())
    }

    // ── removeVehicle ─────────────────────────────────────────────────────────

    @Test
    fun removeVehicleDecreasesSpawnQueueByOne() {
        val source = makeSource()
        source.addVehicle(carType("red"))
        source.addVehicle(carType("red"))
        source.removeVehicle(carType("red"))
        assertEquals(1, source.getVehicleSpawnQueue().size)
    }

    @Test
    fun removeVehicleOnEmptyQueueDoesNotThrow() {
        val source = makeSource()
        source.removeVehicle(carType("red"))
        assertTrue(source.getVehicleSpawnQueue().isEmpty())
    }

    @Test
    fun removeVehicleOnlyRemovesMatchingNameAndColor() {
        val source = makeSource()
        source.addVehicle(carType("red"))
        source.addVehicle(carType("blue"))
        source.removeVehicle(carType("red"))
        assertEquals(1, source.getVehicleSpawnQueue().size)
        assertEquals("blue", source.getVehicleSpawnQueue().first().getColor())
    }

    // ── getVehicleTypeParameters ──────────────────────────────────────────────

    @Test
    fun getVehicleTypeParametersReturnsDefaultForKnownType() {
        val source = makeSource()
        val params = source.getVehicleTypeParameters("Car", "red")
        assertNotNull(params)
        assertEquals("Car", params.getName())
        assertEquals("red", params.getColor())
    }

    @Test
    fun getVehicleTypeParametersReturnsSameInstanceOnSecondCall() {
        val source = makeSource()
        val first = source.getVehicleTypeParameters("Bike", "blue")
        val second = source.getVehicleTypeParameters("Bike", "blue")
        assertTrue(first === second)
    }

    @Test
    fun getVehicleTypeParametersSupportsAllDefaultCombinations() {
        val source = makeSource()
        for (name in listOf("Car", "Bike", "Truck")) {
            for (color in listOf("red", "blue", "yellow", "green")) {
                val params = source.getVehicleTypeParameters(name, color)
                assertEquals(name, params.getName())
                assertEquals(color, params.getColor())
            }
        }
    }

    // ── setVehicleSpawnQueue ──────────────────────────────────────────────────

    @Test
    fun setVehicleSpawnQueueReplacesExistingQueue() {
        val source = makeSource()
        source.addVehicle(carType("red"))
        val newQueue = mutableListOf(bikeType("blue"))
        source.setVehicleSpawnQueue(newQueue)
        assertEquals(1, source.getVehicleSpawnQueue().size)
        assertEquals("Bike", source.getVehicleSpawnQueue().first().getName())
    }

    // ── setVehicleTypeParameters ──────────────────────────────────────────────

    @Test
    fun setVehicleTypeParametersUpdatesParametersList() {
        val source = makeSource()
        val customParams = mutableListOf(
            VehicleType("Car", 4.0, "red", 200.0, 20.0, 100.0, 0.5)
        )
        source.setVehicleTypeParameters(customParams)
        val params = source.getVehicleTypeParameters("Car", "red")
        assertEquals(200.0, params.getMaxSpeed())
    }
}

class SinkExtendedTest {

    @Test
    fun sinkScreenCoordsFromConstructor() {
        val sink = Sink(5.0, 10.0, 0, "green", 3, Graph(), 100.0, 200.0)
        assertEquals(100.0, sink.getScreenX())
        assertEquals(200.0, sink.getScreenY())
    }

    @Test
    fun sinkScreenCoordsDefaultToNegativeOne() {
        val sink = Sink(5.0, 10.0, 0, "blue", 0, Graph())
        assertEquals(-1.0, sink.getScreenX())
        assertEquals(-1.0, sink.getScreenY())
    }

    @Test
    fun setScreenXUpdatesValue() {
        val sink = Sink(0.0, 0.0, 0, "red", 0, Graph())
        sink.setScreenX(75.0)
        assertEquals(75.0, sink.getScreenX())
    }

    @Test
    fun setScreenYUpdatesValue() {
        val sink = Sink(0.0, 0.0, 0, "red", 0, Graph())
        sink.setScreenY(150.0)
        assertEquals(150.0, sink.getScreenY())
    }

    @Test
    fun setScreenXAndYCanBeCalledTogether() {
        val sink = Sink(0.0, 0.0, 0, "yellow", 0, Graph())
        sink.setScreenX(300.0)
        sink.setScreenY(450.0)
        assertEquals(300.0, sink.getScreenX())
        assertEquals(450.0, sink.getScreenY())
    }
}
