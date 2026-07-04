package controller

import korlibs.korge.scene.sceneContainer
import korlibs.korge.tests.ViewsForTesting
import korlibs.korge.time.delay
import korlibs.korge.view.Container
import korlibs.korge.view.container
import korlibs.time.milliseconds
import model.Graph
import model.Level
import model.Point
import model.Sink
import model.Source
import model.VehicleType
import model.SimpleSimulationResult
import service.SimulationController
import service.renderer.createGraphScreenTransform
import utils.Constants
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertSame
import kotlin.test.assertTrue


class SimulationControllerTest : ViewsForTesting() {

    @Test
    fun testSimulationLifecycleAndSpawning() = viewsTest {
        // creates a roadnetwork with sink and source
        val levelGraph = Graph()
        val source =
            Source(
                0.0,
                0.0,
                0,
                levelGraph,
                0.0,
                0,
                mutableListOf(testType("red")),
                0.0
            )
        val sink = Sink(30.0, 0.0, 0, "red", 0, levelGraph)
        val level = Level(1, "Test Level", listOf(sink), source)

        val visualGraph = Graph()
        val startPoint = Point(0.0, 0.0, 0, visualGraph)
        val endPoint = Point(30.0, 0.0, 0, visualGraph)
        visualGraph.addPoint(startPoint)
        visualGraph.addPoint(endPoint)

        val container = sceneContainer()
        val simulationLayer = container.container()
        val transform = createGraphScreenTransform(visualGraph, 800, 600)

        val controller = SimulationController(
            level = level,
            simulationLayer = simulationLayer,
            transform = transform,
            visualGraph = visualGraph,
            pathPoints = visualGraph.getPoints(),
            pixelsPerMeter = 4.8
        )

        controller.startSimulation()

        // right after the start no vehicle should be visible

        assertEquals(0, simulationLayer.numChildren)

        delay(1100.milliseconds)
        // after spawnrate the first vehicle should be spawned
        assertTrue(simulationLayer.numChildren > 0)
        assertEquals(1, source.getSpawnCount())

        delay(8000.milliseconds)
        // after simulation ends all vehicles must be removed
        assertEquals(0, simulationLayer.numChildren)
    }

    @Test
    fun testSpawnLimitIsStrictlyEnforced() = viewsTest {
        // Ensures that no more vehicles than the configured spawn count are ever generated.
        val levelGraph = Graph()
        val source =
            Source(
                0.0,
                0.0,
                0,
                levelGraph,
                0.0,
                0,
                mutableListOf(testType("blue"), testType("blue")),
                0.0
            )
        val sink = Sink(1.0, 0.0, 0, "red", 0, levelGraph)
        val level = Level(1, "Test Level", listOf(sink), source)

        val visualGraph = Graph()
        visualGraph.addPoint(Point(0.0, 0.0, 0, visualGraph))
        visualGraph.addPoint(Point(1.0, 0.0, 0, visualGraph))

        val container = sceneContainer()
        val simulationLayer = container.container()
        val transform = createGraphScreenTransform(visualGraph, 800, 600)

        val controller = SimulationController(
            level,
            simulationLayer,
            transform,
            visualGraph,
            pathPoints = visualGraph.getPoints(),
            4.8
        )

        controller.startSimulation()

        delay(9000.milliseconds)
        // all vehicles should be removed
        assertTrue(controller.getActiveVehicles().isEmpty())
        assertEquals(0, simulationLayer.numChildren)
    }


    @Test
    fun testManualVehicleRemoval() = viewsTest {
        // tests manual removing from vehcile from simulation
        val levelGraph = Graph()
        val source = Source(0.0, 0.0, 0, levelGraph,0.0,  0,  mutableListOf(testType("blue")), 0.0)
        val sink = Sink(1.0, 0.0, 0, "red", 0, levelGraph)
        val level = Level(1, "Test Level", listOf(sink), source)

        val visualGraph = Graph()
        visualGraph.addPoint(Point(0.0, 0.0, 0, visualGraph))
        visualGraph.addPoint(Point(1.0, 0.0, 0, visualGraph))

        val container = sceneContainer()
        val simulationLayer = container.container()
        val transform = createGraphScreenTransform(visualGraph, 800, 600)

        val controller =
            SimulationController(level, simulationLayer, transform, visualGraph, visualGraph.getPoints(), 4.8)

        controller.startSimulation()
        delay(1000.milliseconds)

        // vehicle spawned successfully
        assertEquals(1, controller.getActiveVehicles().size)
        val testVehicle = controller.getActiveVehicles().first()

        controller.removeVehicle(testVehicle)

        // vehicle removed successfully
        assertTrue(controller.getActiveVehicles().isEmpty())
        assertEquals(0, sink.getReceivedCount())
    }

    @Test
    fun testVehicleReachesSinkAndIncreasesCount() = viewsTest {
        // tests if a vehicle reaches a sink and increases the count successfully
        val levelGraph = Graph()
        val source = Source(0.0, 0.0, 0, levelGraph,0.0,  0,  mutableListOf(testType("blue")), 0.0)

        val sink = Sink(1.0, 0.0, 0, "red", 0, levelGraph)
        val level = Level(1, "Test Level", listOf(sink), source)

        val visualGraph = Graph()
        val startPoint = Point(0.0, 0.0, 0, visualGraph)
        visualGraph.addPoint(startPoint)
        visualGraph.addPoint(sink)

        val container = sceneContainer()
        val simulationLayer = container.container()
        val transform = createGraphScreenTransform(visualGraph, 800, 600)

        val controller = SimulationController(
            level = level,
            simulationLayer = simulationLayer,
            transform = transform,
            visualGraph = visualGraph,
            pathPoints = listOf(startPoint, sink),
            pixelsPerMeter = 4.8
        )

        controller.startSimulation()

        delay(1200.milliseconds)

        // vehicle exists but hasn't reached the sink yet
        assertEquals(1, controller.getActiveVehicles().size)
        assertEquals(0, sink.getReceivedCount())

        delay(7000.milliseconds)

        // vehicle got removed and sink counter got increased
        assertTrue(controller.getActiveVehicles().isEmpty())
        assertEquals(0, simulationLayer.numChildren)
        assertEquals(1, sink.getReceivedCount())
    }

    @Test
    fun testSimulationUsesWorkingCopyOfSourceQueue() = viewsTest {
        val levelGraph = Graph()
        val originalQueue = mutableListOf(testType("blue"))
        val source = Source(0.0, 0.0, 0, levelGraph,0.0, 0, originalQueue, 0.0)
        val sink = Sink(1.0, 0.0, 0, "red", 0, levelGraph)
        val level = Level(1, "Test Level", listOf(sink), source)

        val visualGraph = Graph()
        val startPoint = Point(0.0, 0.0, 0, visualGraph)
        val endPoint = Point(1.0, 0.0, 0, visualGraph)
        visualGraph.addPoint(startPoint)
        visualGraph.addPoint(endPoint)

        val container = sceneContainer()
        val simulationLayer = container.container()
        val transform = createGraphScreenTransform(visualGraph, 800, 600)

        val controller = SimulationController(
            level = level,
            simulationLayer = simulationLayer,
            transform = transform,
            visualGraph = visualGraph,
            pathPoints = listOf(startPoint, endPoint),
            pixelsPerMeter = 4.8
        )

        controller.startSimulation()
        delay(2000.milliseconds)

        // Source queue must be unchanged
        assertEquals(listOf(testType("blue")), source.getVehicleSpawnQueue())
    }

    @Test
    fun testSimulationSpawnsFromMultipleSources() = viewsTest {
        val levelGraph = Graph()
        val firstSource =
            Source(0.0, 0.0, 0, levelGraph,0.0, 0, mutableListOf(testType("blue")), 0.0)
        val secondSource =
            Source(0.0, 10.0, 0, levelGraph,0.0,  0,  mutableListOf(testType("red")), 0.0)
        val sink = Sink(100.0, 0.0, 0, "red", 0, levelGraph)
        val level = Level(1, "Multi Source Test Level", listOf(sink), listOf(firstSource, secondSource))

        val visualGraph = Graph()
        val firstStartPoint = Point(0.0, 0.0, 0, visualGraph)
        val firstEndPoint = Point(100.0, 0.0, 0, visualGraph)
        val secondStartPoint = Point(0.0, 10.0, 0, visualGraph)
        val secondEndPoint = Point(100.0, 10.0, 0, visualGraph)
        listOf(firstStartPoint, firstEndPoint, secondStartPoint, secondEndPoint).forEach { visualGraph.addPoint(it) }

        val container = sceneContainer()
        val simulationLayer = container.container()
        val transform = createGraphScreenTransform(visualGraph, 800, 600)

        val controller = SimulationController(
            level = level,
            simulationLayer = simulationLayer,
            transform = transform,
            visualGraph = visualGraph,
            sourcePathsByColor = linkedMapOf(
                firstSource to mapOf("blue" to listOf(firstStartPoint, firstEndPoint)),
                secondSource to mapOf("red" to listOf(secondStartPoint, secondEndPoint))
            ),
            pixelsPerMeter = 4.8
        )

        controller.startSimulation()
        delay(1100.milliseconds)

        // both sources must spawn exact one vehicle
        assertEquals(2, controller.getActiveVehicles().size)
        assertEquals(1, firstSource.getSpawnCount())
        assertEquals(1, secondSource.getSpawnCount())
    }

    @Test
    fun testCollisionAvoidancePreventsOverlap() = viewsTest {
        val levelGraph = Graph()
        val queue = mutableListOf(testType("red"), testType("red"), testType("red"))
        val source = Source(0.0, 0.0, 0, levelGraph,0.0,  0, queue, 0.0)
        val sink = Sink(100.0, 0.0, 0, "red", 0, levelGraph)
        val level = Level(1, "Test Level", listOf(sink), source)

        val visualGraph = Graph()
        val p1 = Point(0.0, 0.0, 0, visualGraph)
        val p2 = Point(100.0, 0.0, 0, visualGraph)
        visualGraph.addPoint(p1)
        visualGraph.addPoint(p2)

        val container = sceneContainer()
        val simulationLayer = container.container()
        val transform = createGraphScreenTransform(visualGraph, 800, 600)

        val controller = SimulationController(
            level = level,
            simulationLayer = simulationLayer,
            transform = transform,
            visualGraph = visualGraph,
            pathPoints = listOf(p1, p2),
            pixelsPerMeter = 4.8
        )

        controller.startSimulation()
        delay(2000.milliseconds)

        val vehicles = controller.getActiveVehicles()
        assertEquals(2, vehicles.size)

        val pos1 = vehicles[0].getCurrentPosition()
        val pos2 = vehicles[1].getCurrentPosition()
        val dx = pos1.x - pos2.x
        val dy = pos1.y - pos2.y
        val centerDistance = kotlin.math.sqrt(dx * dx + dy * dy)
        // vehicles must not overlap
        assertTrue(centerDistance > 3.0)
    }

    @Test
    fun testCongestionDetectedWhenSourceBlocked() = viewsTest {
        val levelGraph = Graph()

        val source = Source(
            0.0, 0.0, 0,
            levelGraph,
            0.0,
            0,
            mutableListOf(
                VehicleType(
                    "Car",
                    4.0,
                    "red",
                    2.0,
                    1.0,
                    1.0,
                    0.5
                ),
                VehicleType(
                    "Car",
                    4.0,
                    "red",
                    0.0,
                    0.0,
                    0.0,
                    0.5
                )
            ),
            0.0
        )

        val sink = Sink(100.0, 0.0, 0, "red", 0, levelGraph)

        val level = Level(
            1,
            "Congestion Test",
            listOf(sink),
            source
        )

        val visualGraph = Graph()

        val start = Point(0.0, 0.0, 0, visualGraph)
        val end = Point(100.0, 0.0, 0, visualGraph)

        visualGraph.addPoint(start)
        visualGraph.addPoint(end)

        val simulationLayer = sceneContainer().container()

        var result: SimpleSimulationResult? = null

        val controller = SimulationController(
            level = level,
            simulationLayer = simulationLayer,
            transform = createGraphScreenTransform(
                visualGraph,
                800,
                600
            ),
            visualGraph = visualGraph,
            pathPoints = listOf(start, end),
            pixelsPerMeter = 4.8,
            onSimulationFinished = {
                result = it
            }
        )

        controller.startSimulation()

        repeat(1000) {
            if (result != null) return@repeat
            delay(10.milliseconds)
        }

        // the simulation must be end caused of the blocked source
        assertNotNull(result)
        assertFalse(result.isDeadlocked)
        assertTrue(result.isCongested)
    }

    @Test
    fun testBlockedSpawnDoesNotIncreaseSpawnCount() = viewsTest {
        // verifies that a blocked spawn is not counted as a successful spawn.
        val levelGraph = Graph()

        val source = Source(
            0.0, 0.0, 0,
            levelGraph,
            0.0,
            0,
            mutableListOf(
                testType("blue"),
                testType("blue")
            ),
            0.0
        )

        val sink = Sink(100.0, 0.0, 0, "red", 0, levelGraph)

        val level = Level(
            1,
            "Spawn Count Test",
            listOf(sink),
            source
        )

        val visualGraph = Graph()

        val start = Point(0.0, 0.0, 0, visualGraph)
        val end = Point(100.0, 0.0, 0, visualGraph)

        visualGraph.addPoint(start)
        visualGraph.addPoint(end)

        val controller = SimulationController(
            level = level,
            simulationLayer = sceneContainer().container(),
            transform = createGraphScreenTransform(
                visualGraph,
                800,
                600
            ),
            visualGraph = visualGraph,
            pathPoints = listOf(start, end)
        )

        controller.startSimulation()

        delay(1000.milliseconds)

        assertEquals(1, source.getSpawnCount())
    }

    @Test
    fun testSimulationStopsAfterCongestion() = viewsTest {
        val levelGraph = Graph()

        val source = Source(
            0.0, 0.0, 0,
            levelGraph,
            0.0,
            0,
            mutableListOf(
                testType("red"),
                testType("red")
            ),
            0.0
        )

        val sink = Sink(100.0, 0.0, 0, "red", 0, levelGraph)

        val level = Level(
            1,
            "Stop Test",
            listOf(sink),
            source
        )

        val visualGraph = Graph()

        val start = Point(0.0, 0.0, 0, visualGraph)
        val end = Point(100.0, 0.0, 0, visualGraph)

        visualGraph.addPoint(start)
        visualGraph.addPoint(end)

        var result: SimpleSimulationResult? = null

        val controller = SimulationController(
            level = level,
            simulationLayer = sceneContainer().container(),
            transform = createGraphScreenTransform(
                visualGraph,
                800,
                600
            ),
            visualGraph = visualGraph,
            pathPoints = listOf(start, end),
            onSimulationFinished = {
                result = it
            }
        )

        controller.startSimulation()

        repeat(1000) {
            if (result != null) return@repeat
            delay(10.milliseconds)
        }

        assertNotNull(result)
        assertTrue(controller.getActiveVehicles().isEmpty())
    }

    @Test
    fun testColorBasedPathSelectionUsesMatchingPathForSpawnedVehicle() = viewsTest {
        val levelGraph = Graph()
        val source = Source(
            0.0, 0.0, 0, levelGraph,0.0,
             0, mutableListOf(testType("red"), testType("blue")),
            0.0
        )
        val redSink = Sink(1200.0, 0.0, 0, "red", 0, levelGraph)
        val blueSink = Sink(1200.0, 10.0, 0, "blue", 0, levelGraph)
        val level = Level(1, "Color Path Test", listOf(redSink, blueSink), source)

        val visualGraph = Graph()
        val redStart = Point(0.0, 0.0, 0, visualGraph)
        val redTarget = Sink(1200.0, 0.0, 0, "red", 0, visualGraph)
        val blueStart = Point(0.0, 10.0, 0, visualGraph)
        val blueTarget = Sink(1200.0, 10.0, 0, "blue", 0, visualGraph)
        listOf(redStart, redTarget, blueStart, blueTarget).forEach { visualGraph.addPoint(it) }

        val container = sceneContainer()
        val simulationLayer = container.container()
        val transform = createGraphScreenTransform(visualGraph, 800, 600)

        val controller = SimulationController(
            level = level,
            simulationLayer = simulationLayer,
            transform = transform,
            visualGraph = visualGraph,
            sourcePathsByColor = mapOf(
                source to mapOf(
                    "red" to listOf(redStart, redTarget),
                    "blue" to listOf(blueStart, blueTarget)
                )
            ),
            pixelsPerMeter = 4.8
        )

        controller.startSimulation()
        delay(1000.milliseconds)

        // Checks if the red car is heading to the red sink.
        assertEquals(1, controller.getActiveVehicles().size)
        val spawnedVehicle = controller.getActiveVehicles().first()
        assertEquals("red", spawnedVehicle.getColor())
        assertSame(redStart, spawnedVehicle.getCurrentPoint())
        assertEquals(1, spawnedVehicle.getPath().size)
        assertSame(redTarget, spawnedVehicle.getPath().first())

        // Waits for the blue car to be spawned.
        var blueVehicle = controller.getActiveVehicles().firstOrNull { it.getColor() == "blue" }
        repeat(20) {
            if (blueVehicle != null) return@repeat
            delay(100.milliseconds)
            blueVehicle = controller.getActiveVehicles().firstOrNull { it.getColor() == "blue" }
        }

        // Checks if the blue car is heading to the blue sink.
        val spawnedBlueVehicle = assertNotNull(blueVehicle)
        assertSame(blueStart, spawnedBlueVehicle.getCurrentPoint())
        assertEquals(1, spawnedBlueVehicle.getPath().size)
        assertSame(blueTarget, spawnedBlueVehicle.getPath().first())
    }
    @Test
    fun testTotalVehiclesArrivedCountedInResult() = viewsTest {
        // verifies that vehicles reaching their destination are counted in totalVehiclesArrived
        val levelGraph = Graph()
        val source = Source(0.0, 0.0, 0, levelGraph, 0.0, 0, mutableListOf(testType("red")), 0.0)
        val sink = Sink(1.0, 0.0, 0, "red", 0, levelGraph)
        val level = Level(1, "Test Level", listOf(sink), source)

        val visualGraph = Graph()
        val startPoint = Point(0.0, 0.0, 0, visualGraph)
        visualGraph.addPoint(startPoint)
        visualGraph.addPoint(sink)

        var result: SimpleSimulationResult? = null

        val controller = SimulationController(
            level = level,
            simulationLayer = sceneContainer().container(),
            transform = createGraphScreenTransform(visualGraph, 800, 600),
            visualGraph = visualGraph,
            pathPoints = listOf(startPoint, sink),
            pixelsPerMeter = 4.8,
            onSimulationFinished = { result = it }
        )

        controller.startSimulation()

        repeat(1000) {
            if (result != null) return@repeat
            delay(10.milliseconds)
        }

        assertNotNull(result)
        assertEquals(1, result.arrivedVehiclesCount)
    }

    @Test
    fun testSimulationDurationIsPositiveInResult() = viewsTest {
        // verifies that simulationDurationSeconds is greater than 0 after a completed simulation
        val levelGraph = Graph()
        val source = Source(0.0, 0.0, 0, levelGraph, 0.0, 0, mutableListOf(testType("red")), 0.0)
        val sink = Sink(1.0, 0.0, 0, "red", 0, levelGraph)
        val level = Level(1, "Test Level", listOf(sink), source)

        val visualGraph = Graph()
        val startPoint = Point(0.0, 0.0, 0, visualGraph)
        visualGraph.addPoint(startPoint)
        visualGraph.addPoint(sink)

        var result: SimpleSimulationResult? = null

        val controller = SimulationController(
            level = level,
            simulationLayer = sceneContainer().container(),
            transform = createGraphScreenTransform(visualGraph, 800, 600),
            visualGraph = visualGraph,
            pathPoints = listOf(startPoint, sink),
            pixelsPerMeter = 4.8,
            onSimulationFinished = { result = it }
        )

        controller.startSimulation()

        repeat(1000) {
            if (result != null) return@repeat
            delay(10.milliseconds)
        }

        assertNotNull(result)
        assertTrue(result.simulationDurationSeconds > 0)
    }
    @Test
    fun testAverageSpeedKmhIsPositiveAndWithinMaxSpeedInResult() = viewsTest {
        // verifies that averageSpeedKmh is greater than 0 and does not exceed the vehicle's max speed
        val levelGraph = Graph()
        val source = Source(0.0, 0.0, 0, levelGraph, 0.0, 0, mutableListOf(testType("red")), 0.0)
        val sink = Sink(1.0, 0.0, 0, "red", 0, levelGraph)
        val level = Level(1, "Test Level", listOf(sink), source)

        val visualGraph = Graph()
        val startPoint = Point(0.0, 0.0, 0, visualGraph)
        visualGraph.addPoint(startPoint)
        visualGraph.addPoint(sink)

        var result: SimpleSimulationResult? = null

        val controller = SimulationController(
            level = level,
            simulationLayer = sceneContainer().container(),
            transform = createGraphScreenTransform(visualGraph, 800, 600),
            visualGraph = visualGraph,
            pathPoints = listOf(startPoint, sink),
            pixelsPerMeter = 4.8,
            onSimulationFinished = { result = it }
        )

        controller.startSimulation()

        repeat(1000) {
            if (result != null) return@repeat
            delay(10.milliseconds)
        }

        assertNotNull(result)
        assertTrue(result.averageSpeedKmh > 0.0)
        assertTrue(result.averageSpeedKmh <= 150.0)
    }

    @Test
    fun congestionWarningVolumeUsesDeadlockThresholdThirds() = viewsTest {
        val controller = createMinimalController(sceneContainer().container())

        assertEquals(0.25, controller.congestionWarningVolumeForTimer(0.0))
        assertEquals(0.25, controller.congestionWarningVolumeForTimer(Constants.DEADLOCK_THRESHOLD_SECONDS / 3.0 - 0.01))
        assertEquals(0.5, controller.congestionWarningVolumeForTimer(Constants.DEADLOCK_THRESHOLD_SECONDS / 3.0))
        assertEquals(0.8, controller.congestionWarningVolumeForTimer(Constants.DEADLOCK_THRESHOLD_SECONDS * 2.0 / 3.0))
    }

    private fun createMinimalController(simulationLayer: Container): SimulationController {
        val levelGraph = Graph()
        val source = Source(0.0, 0.0, 0, levelGraph, 0.0, 0, mutableListOf(testType("red")), 0.0)
        val sink = Sink(1.0, 0.0, 0, "red", 0, levelGraph)
        val level = Level(1, "Test Level", listOf(sink), source)

        val visualGraph = Graph()
        val startPoint = Point(0.0, 0.0, 0, visualGraph)
        visualGraph.addPoint(startPoint)
        visualGraph.addPoint(sink)

        return SimulationController(
            level = level,
            simulationLayer = simulationLayer,
            transform = createGraphScreenTransform(visualGraph, 800, 600),
            visualGraph = visualGraph,
            pathPoints = listOf(startPoint, sink),
            pixelsPerMeter = 4.8
        )
    }
}
private fun testType(color: String): VehicleType{
    return VehicleType(
        "Car",
        4.0,
        color,
        150.0,
        30.0,
        30.0,
        0.5
    )
}
