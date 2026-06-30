package serviceTest

import korlibs.korge.scene.sceneContainer
import korlibs.korge.tests.ViewsForTesting
import korlibs.korge.view.container
import model.Edge
import model.Graph
import model.Level
import model.Point
import model.Sink
import model.Source
import service.VehicleBitmaps
import service.renderer.startLevel
import utils.UI
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

class RoadNetworkRendererStartLevelTest : ViewsForTesting() {

    private val screenWidth = UI.WINDOW_WIDTH * UI.SCALE  // 1080.0
    private val screenHeight = UI.WINDOW_HEIGHT * UI.SCALE // 600.0

    // ── startLevel – empty graph ──────────────────────────────────────────────

    @Test
    fun startLevelEmptyGraphReturnsGraphValsWithOneSource() = viewsTest {
        val sc = sceneContainer()
        val graph = Graph()
        val source = Source(10.0, 20.0, 0, graph, 90.0, 0, mutableListOf())
        // Sink explicitly on right screen edge so sinkDirectionDegrees doesn't throw
        val sink = Sink(1080.0, 300.0, 0, "red", 0, graph, screenX = screenWidth, screenY = 300.0)
        val level = Level(1, "test", listOf(sink), source)

        val parent = sc.container()
        val graphVals = parent.startLevel(level)

        assertNotNull(graphVals)
        assertEquals(1, graphVals.graphSources.size)
        assertEquals(1, graphVals.graphSinks.size)
        assertEquals(1, graphVals.conts.size)
    }

    @Test
    fun startLevelEmptyGraphSourceGetsDerivedScreenCoordinates() = viewsTest {
        val sc = sceneContainer()
        val graph = Graph()
        val source = Source(10.0, 20.0, 0, graph, 0.0, 0, mutableListOf())
        val sink = Sink(1080.0, 300.0, 0, "red", 0, graph, screenX = screenWidth, screenY = 300.0)
        val level = Level(1, "test", listOf(sink), source)

        val parent = sc.container()
        parent.startLevel(level)

        // updateEndpointScreenCoordinates sets screenX from transform.screenX(source.getX())
        assertTrue(source.getScreenX() >= 0.0, "Source screenX should be updated from default -1")
        assertTrue(source.getScreenY() >= 0.0, "Source screenY should be updated from default -1")
    }

    @Test
    fun startLevelEmptyGraphSinkKeepsExplicitScreenCoordinates() = viewsTest {
        val sc = sceneContainer()
        val graph = Graph()
        val source = Source(10.0, 20.0, 0, graph, 0.0, 0, mutableListOf())
        val sink = Sink(1080.0, 300.0, 0, "blue", 0, graph, screenX = screenWidth, screenY = 300.0)
        val level = Level(1, "test", listOf(sink), source)

        val parent = sc.container()
        parent.startLevel(level)

        // Explicit screenX >= 0 → updateEndpointScreenCoordinates does NOT overwrite it
        assertEquals(screenWidth, sink.getScreenX(), 0.001)
        assertEquals(300.0, sink.getScreenY(), 0.001)
    }

    @Test
    fun startLevelEmptyGraphAddsContainersToParent() = viewsTest {
        val sc = sceneContainer()
        val graph = Graph()
        val source = Source(10.0, 20.0, 0, graph, 90.0, 0, mutableListOf())
        val sink = Sink(1080.0, 300.0, 0, "red", 0, graph, screenX = screenWidth, screenY = 300.0)
        val level = Level(1, "test", listOf(sink), source)

        val parent = sc.container()
        parent.startLevel(level)

        // startLevel adds weatherLayer, simulationLayer, sources/sinks, warningLayer
        assertTrue(parent.numChildren > 0)
    }

    @Test
    fun startLevelWithExplicitDetectedGraphUsesThatGraph() = viewsTest {
        val sc = sceneContainer()
        val levelGraph = Graph()
        val source = Source(10.0, 20.0, 0, levelGraph, 0.0, 0, mutableListOf())
        val sink = Sink(1080.0, 300.0, 0, "red", 0, levelGraph, screenX = screenWidth, screenY = 300.0)
        val level = Level(1, "test", listOf(sink), source)

        // Pass a separate detected graph (overrides level's road network graph)
        val detectedGraph = Graph()
        val parent = sc.container()
        val graphVals = parent.startLevel(level, detectedGraph)

        assertNotNull(graphVals)
        // prepareGraphForLevel returns detectedGraph when non-null
        assertEquals(detectedGraph, graphVals.graph)
    }

    // ── startLevel – with road graph (table coordinates) ─────────────────────

    @Test
    fun startLevelWithRoadsUsesTableTransform() = viewsTest {
        // Table: width=90cm, height=50cm; window: 1080×600 → scale=12, offset=0
        // So screenX(90) = 1080 (right edge), screenX(0) = 0 (left edge)
        val sc = sceneContainer()
        val graph = Graph()
        val source = Source(0.0, 25.0, 0, graph, 0.0, 0, mutableListOf())
        val p1 = Point(30.0, 25.0, 0, graph)
        val p2 = Point(60.0, 25.0, 0, graph)
        graph.addEdge(Edge(p1, p2, p1.distanceTo(p2), graph))
        // Sink default screenX=-1 → gets updated to transform.screenX(90)=1080 (right edge)
        val sink = Sink(90.0, 25.0, 0, "red", 0, graph)
        val level = Level(1, "test", listOf(sink), source)

        val parent = sc.container()
        val graphVals = parent.startLevel(level)

        assertNotNull(graphVals)
        assertEquals(1, graphVals.graphSources.size)
        assertEquals(1, graphVals.graphSinks.size)
    }

    @Test
    fun startLevelWithRoadsSinkGetsDerivedScreenCoordinates() = viewsTest {
        val sc = sceneContainer()
        val graph = Graph()
        val source = Source(0.0, 25.0, 0, graph, 0.0, 0, mutableListOf())
        val p1 = Point(30.0, 25.0, 0, graph)
        val p2 = Point(60.0, 25.0, 0, graph)
        graph.addEdge(Edge(p1, p2, p1.distanceTo(p2), graph))
        val sink = Sink(90.0, 25.0, 0, "red", 0, graph)  // default screenX=-1
        val level = Level(1, "test", listOf(sink), source)

        val parent = sc.container()
        parent.startLevel(level)

        // screenX should be updated to transform.screenX(90) = 1080 (right edge)
        assertEquals(screenWidth, sink.getScreenX(), 0.001)
        assertEquals(300.0, sink.getScreenY(), 0.001)
    }

    @Test
    fun startLevelWithRoadsCreatesSourceDrawContainers() = viewsTest {
        val sc = sceneContainer()
        val graph = Graph()
        val source = Source(0.0, 25.0, 0, graph, 0.0, 0, mutableListOf())
        val p1 = Point(30.0, 25.0, 0, graph)
        val p2 = Point(60.0, 25.0, 0, graph)
        graph.addEdge(Edge(p1, p2, p1.distanceTo(p2), graph))
        val sink = Sink(90.0, 25.0, 0, "green", 0, graph)
        val level = Level(1, "test", listOf(sink), source)

        val parent = sc.container()
        val graphVals = parent.startLevel(level)

        assertEquals(1, graphVals.conts.size)
        assertNotNull(graphVals.conts.first().root)
        assertTrue(graphVals.conts.first().configWindows.isNotEmpty())
    }

    @Test
    fun startLevelWithRoadsCreatesAllGraphValsLayers() = viewsTest {
        val sc = sceneContainer()
        val graph = Graph()
        val source = Source(0.0, 25.0, 0, graph, 0.0, 0, mutableListOf())
        val p1 = Point(30.0, 25.0, 0, graph)
        val p2 = Point(60.0, 25.0, 0, graph)
        graph.addEdge(Edge(p1, p2, p1.distanceTo(p2), graph))
        val sink = Sink(90.0, 25.0, 0, "blue", 0, graph)
        val level = Level(1, "test", listOf(sink), source)

        val parent = sc.container()
        val graphVals = parent.startLevel(level)

        assertNotNull(graphVals.weatherLayer)
        assertNotNull(graphVals.simulationLayer)
        assertNotNull(graphVals.warningLayer)
        assertNotNull(graphVals.roadNetworkLayer)
        assertNotNull(graphVals.transform)
    }

    // ── startLevel – multiple sources and sinks ───────────────────────────────

    @Test
    fun startLevelWithMultipleSinksReturnsAllSinks() = viewsTest {
        val sc = sceneContainer()
        val graph = Graph()
        val source = Source(0.0, 25.0, 0, graph, 0.0, 0, mutableListOf())
        val sink1 = Sink(1080.0, 150.0, 0, "red", 0, graph, screenX = screenWidth, screenY = 150.0)
        val sink2 = Sink(1080.0, 450.0, 0, "blue", 0, graph, screenX = screenWidth, screenY = 450.0)
        val level = Level(1, "test", listOf(sink1, sink2), source)

        val parent = sc.container()
        val graphVals = parent.startLevel(level)

        assertEquals(2, graphVals.graphSinks.size)
    }
}
