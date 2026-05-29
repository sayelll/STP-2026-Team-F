package controller

import korlibs.korge.scene.sceneContainer
import korlibs.korge.tests.ViewsForTesting
import korlibs.korge.time.delay
import korlibs.korge.view.container
import korlibs.time.milliseconds
import model.Graph
import model.Level
import model.Point
import model.Sink
import model.Source
import model.VehicleType
import service.SimulationController
import service.createGraphScreenTransform
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class SimulationControllerTest : ViewsForTesting() {

    @Test
    fun testSimulationLifecycleAndSpawning() = viewsTest {
        val levelGraph = Graph()
        val source =
            Source(
                0.0,
                0.0,
                0,
                0.0,
                0.1,
                "red",
                0,
                2,
                mutableListOf(VehicleType.BLUECAR, VehicleType.BLUECAR),
                0.0,
                levelGraph
            )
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
            pathPoints = visualGraph.getPoints(),
            pixelsPerMeter = 4.8
        )

        controller.startSimulation()

        assertEquals(0, simulationLayer.numChildren)

        delay(150.milliseconds)
        assertTrue(simulationLayer.numChildren > 0)
        assertEquals(1, source.getSpawnCount())

        delay(2000.milliseconds)

        assertEquals(0, simulationLayer.numChildren)
    }

    @Test
    fun testSpawnLimitIsStrictlyEnforced() = viewsTest {
        val levelGraph = Graph()
        val source =
            Source(
                0.0,
                0.0,
                0,
                0.0,
                0.1,
                "red",
                0,
                2,
                mutableListOf(VehicleType.BLUECAR, VehicleType.BLUECAR),
                0.0,
                levelGraph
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

        delay(2500.milliseconds)

        assertTrue(controller.getActiveVehicles().isEmpty())
        assertEquals(0, simulationLayer.numChildren)
    }


    @Test
    fun testManualVehicleRemoval() = viewsTest {
        val levelGraph = Graph()
        val source = Source(0.0, 0.0, 0, 0.0, 0.1, "red", 0, 2, mutableListOf(VehicleType.BLUECAR), 0.0, levelGraph)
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
        delay(150.milliseconds)

        assertEquals(1, controller.getActiveVehicles().size)
        val testVehicle = controller.getActiveVehicles().first()

        controller.removeVehicle(testVehicle)

        assertTrue(controller.getActiveVehicles().isEmpty())
        assertEquals(0, sink.getReceivedCount())
    }

    @Test
    fun testVehicleReachesSinkAndIncreasesCount() = viewsTest {
        val levelGraph = Graph()
        val source = Source(0.0, 0.0, 0, 0.0, 0.1, "red", 0, 1, mutableListOf(VehicleType.BLUECAR), 0.0, levelGraph)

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

        delay(150.milliseconds)
        assertEquals(1, controller.getActiveVehicles().size)
        assertEquals(0, sink.getReceivedCount())

        delay(2000.milliseconds)

        assertTrue(controller.getActiveVehicles().isEmpty())
        assertEquals(0, simulationLayer.numChildren)
        assertEquals(1, sink.getReceivedCount())
    }

    @Test
    fun testSimulationUsesWorkingCopyOfSourceQueue() = viewsTest {
        val levelGraph = Graph()
        val originalQueue = mutableListOf(VehicleType.BLUECAR)
        val source = Source(0.0, 0.0, 0, 0.0, 0.1, "red", 0, 1, originalQueue, 0.0, levelGraph)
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

        assertEquals(listOf(VehicleType.BLUECAR), source.getVehicleSpawnQueue())
    }

    @Test
    fun testSimulationSpawnsFromMultipleSources() = viewsTest {
        val levelGraph = Graph()
        val firstSource = Source(0.0, 0.0, 0, 0.0, 0.1, "red", 0, 1, mutableListOf(VehicleType.BLUECAR), 0.0, levelGraph)
        val secondSource = Source(0.0, 10.0, 0, 0.0, 0.1, "blue", 0, 1, mutableListOf(VehicleType.REDCAR), 0.0, levelGraph)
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
            sourcePaths = linkedMapOf(
                firstSource to listOf(firstStartPoint, firstEndPoint),
                secondSource to listOf(secondStartPoint, secondEndPoint)
            ),
            pixelsPerMeter = 4.8
        )

        controller.startSimulation()
        delay(150.milliseconds)

        assertEquals(2, controller.getActiveVehicles().size)
        assertEquals(1, firstSource.getSpawnCount())
        assertEquals(1, secondSource.getSpawnCount())
    }

    @Test
    fun testCollisionAvoidancePreventsOverlap() = viewsTest {
        val levelGraph = Graph()
        // Wir nehmen die Geschwindigkeit raus, damit der Test stabiler ist
        val queue = mutableListOf(VehicleType.BLUECAR, VehicleType.BLUECAR)

        // spawnRate auf 0.5s erhöhen, damit die Autos nicht sofort ineinander spawnen
        val source = Source(0.0, 0.0, 0, 0.0, 0.5, "red", 0, 2, queue, 0.0, levelGraph)
        val sink = Sink(100.0, 0.0, 0, "red", 0, levelGraph)
        val level = Level(1, "Test Level", listOf(sink), source)

        val visualGraph = Graph()
        val startPoint = Point(0.0, 0.0, 0, visualGraph)
        val endPoint = Point(100.0, 0.0, 0, visualGraph)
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
        delay(1500.milliseconds)
        val vehicles = controller.getActiveVehicles()
        assertEquals(2, vehicles.size)

        val car1 = vehicles[0]
        val car2 = vehicles[1]

        val pos1 = car1.getCurrentPosition()
        val pos2 = car2.getCurrentPosition()

        val dx = pos1.x - pos2.x
        val dy = pos1.y - pos2.y
        val centerDistance = kotlin.math.sqrt(dx * dx + dy * dy)
        assertTrue(
            centerDistance > 3.0
        )
    }
}
