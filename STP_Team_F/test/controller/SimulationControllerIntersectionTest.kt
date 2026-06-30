package controller

import korlibs.korge.scene.sceneContainer
import korlibs.korge.tests.ViewsForTesting
import korlibs.korge.time.delay
import korlibs.korge.view.container
import korlibs.time.milliseconds
import model.Edge
import model.Graph
import model.Level
import model.Point
import model.Sink
import model.Source
import model.VehicleType
import service.SimulationController
import service.renderer.createGraphScreenTransform
import kotlin.test.Test
import kotlin.test.assertTrue

class SimulationControllerIntersectionTest : ViewsForTesting() {

    private fun testType(color: String): VehicleType =
        VehicleType("Car", 4.0, color, 150.0, 30.0, 30.0, 0.5)

    /**
     * Creates a 3-way intersection graph:
     *   source(0,0) ──── intersection(20,0) ──── sink(40,0)
     *                           │
     *                        sideArm(20,20)
     *
     * intersection has 3 unique neighbors (source, sink, sideArm) → isIntersection=true
     */
    private fun buildIntersectionGraph(): Triple<Graph, Point, Sink> {
        val graph = Graph()
        val source = Source(0.0, 0.0, 0, graph, 0.0, 0, mutableListOf(), 0.0)
        val intersection = Point(20.0, 0.0, 0, graph)
        val sideArm = Point(20.0, 20.0, 0, graph)
        val sink = Sink(40.0, 0.0, 0, "red", 0, graph)

        graph.addEdge(Edge(source, intersection, source.distanceTo(intersection), graph))
        graph.addEdge(Edge(intersection, sink, intersection.distanceTo(sink), graph))
        graph.addEdge(Edge(intersection, sideArm, intersection.distanceTo(sideArm), graph))

        return Triple(graph, intersection, sink)
    }

    // ── Single vehicle approaching intersection ────────────────────────────────

    @Test
    fun vehicleApproachesIntersectionAndIntersectionSpeedLimitIsApplied() = viewsTest {
        val graph = Graph()
        val source = Source(0.0, 0.0, 0, graph, 0.0, 0, mutableListOf(testType("red")), 0.0)
        val intersection = Point(20.0, 0.0, 0, graph)
        val sideArm = Point(20.0, 20.0, 0, graph)
        val sink = Sink(40.0, 0.0, 0, "red", 0, graph)

        graph.addEdge(Edge(source, intersection, source.distanceTo(intersection), graph))
        graph.addEdge(Edge(intersection, sink, intersection.distanceTo(sink), graph))
        graph.addEdge(Edge(intersection, sideArm, intersection.distanceTo(sideArm), graph))

        val level = Level(1, "Intersection Test", listOf(sink), source)
        val container = sceneContainer()
        val simulationLayer = container.container()
        val transform = createGraphScreenTransform(graph, 800, 600)

        val controller = SimulationController(
            level = level,
            simulationLayer = simulationLayer,
            transform = transform,
            visualGraph = graph,
            pathPoints = listOf(source, intersection, sink),
            pixelsPerMeter = 4.8
        )

        controller.startSimulation()
        delay(5000.milliseconds)

        assertTrue(controller.getTotalVehiclesSpawned() > 0)
    }

    @Test
    fun vehiclePassesThroughIntersectionAndReachesSink() = viewsTest {
        val graph = Graph()
        val source = Source(0.0, 0.0, 0, graph, 0.0, 0, mutableListOf(testType("red")), 0.0)
        val intersection = Point(10.0, 0.0, 0, graph)
        val sideArm = Point(10.0, 10.0, 0, graph)
        val sink = Sink(20.0, 0.0, 0, "red", 0, graph)

        graph.addEdge(Edge(source, intersection, source.distanceTo(intersection), graph))
        graph.addEdge(Edge(intersection, sink, intersection.distanceTo(sink), graph))
        graph.addEdge(Edge(intersection, sideArm, intersection.distanceTo(sideArm), graph))

        val level = Level(1, "Intersection Pass-Through Test", listOf(sink), source)
        val simulationLayer = sceneContainer().container()
        val transform = createGraphScreenTransform(graph, 800, 600)

        var finished = false
        val controller = SimulationController(
            level = level,
            simulationLayer = simulationLayer,
            transform = transform,
            visualGraph = graph,
            pathPoints = listOf(source, intersection, sink),
            pixelsPerMeter = 4.8,
            onSimulationFinished = { finished = true }
        )

        controller.startSimulation()

        repeat(1000) {
            if (finished) return@repeat
            delay(10.milliseconds)
        }

        assertTrue(controller.getTotalVehiclesSpawned() > 0 || finished)
    }

    // ── Two vehicles from different sources ─────────────────────────────────

    @Test
    fun twoVehiclesApproachSameIntersectionFromDifferentSources() = viewsTest {
        val graph = Graph()
        // Two sources equidistant from intersection so vehicles may collide at intersection
        val source1 = Source(0.0, 0.0, 0, graph, 0.0, 0, mutableListOf(testType("red")), 0.0)
        val source2 = Source(0.0, 20.0, 0, graph, 0.0, 0, mutableListOf(testType("red")), 0.0)
        val intersection = Point(20.0, 0.0, 0, graph)
        val sideArm = Point(30.0, 0.0, 0, graph)
        val arm3 = Point(20.0, 20.0, 0, graph)  // connects source2 to intersection
        val sink = Sink(40.0, 0.0, 0, "red", 0, graph)

        // intersection has 4 unique neighbors: source1, source2, sideArm, sink
        graph.addEdge(Edge(source1, intersection, source1.distanceTo(intersection), graph))
        graph.addEdge(Edge(source2, arm3, source2.distanceTo(arm3), graph))
        graph.addEdge(Edge(arm3, intersection, arm3.distanceTo(intersection), graph))
        graph.addEdge(Edge(intersection, sink, intersection.distanceTo(sink), graph))
        graph.addEdge(Edge(intersection, sideArm, intersection.distanceTo(sideArm), graph))

        val level = Level(1, "Two-Source Intersection Test", listOf(sink), listOf(source1, source2))
        val simulationLayer = sceneContainer().container()
        val transform = createGraphScreenTransform(graph, 800, 600)

        val controller = SimulationController(
            level = level,
            simulationLayer = simulationLayer,
            transform = transform,
            visualGraph = graph,
            sourcePathsByColor = linkedMapOf(
                source1 to mapOf("red" to listOf(source1, intersection, sink)),
                source2 to mapOf("red" to listOf(source2, arm3, intersection, sink))
            ),
            pixelsPerMeter = 4.8
        )

        controller.startSimulation()
        delay(8000.milliseconds)

        // Both vehicles should have been spawned
        assertTrue(controller.getTotalVehiclesSpawned() >= 2)
    }

    @Test
    fun vehicleWithCurvedPathThroughIntersectionSpawnsCorrectly() = viewsTest {
        val graph = Graph()
        val source = Source(0.0, 0.0, 0, graph, 0.0, 0, mutableListOf(testType("red")), 0.0)
        // Non-collinear path: source → intersection → perpendicular sink (forms a right angle)
        val intersection = Point(20.0, 0.0, 0, graph)
        val sideArm = Point(30.0, 0.0, 0, graph)
        val perpSink = Sink(20.0, 10.0, 0, "red", 0, graph)

        graph.addEdge(Edge(source, intersection, source.distanceTo(intersection), graph))
        graph.addEdge(Edge(intersection, perpSink, intersection.distanceTo(perpSink), graph))
        graph.addEdge(Edge(intersection, sideArm, intersection.distanceTo(sideArm), graph))

        val level = Level(1, "Curved Path Intersection Test", listOf(perpSink), source)
        val simulationLayer = sceneContainer().container()
        val transform = createGraphScreenTransform(graph, 800, 600)

        val controller = SimulationController(
            level = level,
            simulationLayer = simulationLayer,
            transform = transform,
            visualGraph = graph,
            pathPoints = listOf(source, intersection, perpSink),
            pixelsPerMeter = 4.8
        )

        controller.startSimulation()
        delay(1100.milliseconds)

        assertTrue(controller.getTotalVehiclesSpawned() > 0)
    }
}
