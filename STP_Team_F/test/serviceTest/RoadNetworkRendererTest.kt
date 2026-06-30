package serviceTest

import model.Edge
import model.Graph
import model.Point
import model.Sink
import model.Source
import service.renderer.GraphScreenTransform
import service.renderer.createGraphScreenTransform
import service.renderer.createGraphScreenTransformForLevel
import service.renderer.createTableScreenTransform
import service.renderer.drawGraphToBitmap
import service.renderer.sinkDirectionDegrees
import utils.Constants
import utils.UI
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNotEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

class RoadNetworkRendererTest {

    // ── GraphScreenTransform ──────────────────────────────────────────────────

    @Test
    fun screenXAppliesScaleAndOffset() {
        val t = GraphScreenTransform(minX = 0.0, minY = 0.0, scale = 10.0, offsetX = 5.0, offsetY = 5.0)
        assertEquals(35.0, t.screenX(3.0))
    }

    @Test
    fun screenYAppliesScaleAndOffset() {
        val t = GraphScreenTransform(minX = 0.0, minY = 0.0, scale = 10.0, offsetX = 5.0, offsetY = 5.0)
        assertEquals(25.0, t.screenY(2.0))
    }

    @Test
    fun graphXInvertsScreenX() {
        val t = GraphScreenTransform(minX = 0.0, minY = 0.0, scale = 10.0, offsetX = 5.0, offsetY = 5.0)
        assertEquals(3.0, t.graphX(35.0))
    }

    @Test
    fun graphYInvertsScreenY() {
        val t = GraphScreenTransform(minX = 0.0, minY = 0.0, scale = 10.0, offsetX = 5.0, offsetY = 5.0)
        assertEquals(2.0, t.graphY(25.0))
    }

    @Test
    fun graphDistanceConvertsPixelsToWorldUnits() {
        val t = GraphScreenTransform(minX = 0.0, minY = 0.0, scale = 10.0, offsetX = 0.0, offsetY = 0.0)
        assertEquals(5.0, t.graphDistance(50.0))
    }

    @Test
    fun screenXWithNonZeroMinX() {
        // screenX(5.0) = 0 + (5 - 2) * 10 = 30
        val t = GraphScreenTransform(minX = 2.0, minY = 0.0, scale = 10.0, offsetX = 0.0, offsetY = 0.0)
        assertEquals(30.0, t.screenX(5.0))
    }

    @Test
    fun graphXRoundTripWithNonZeroMinX() {
        val t = GraphScreenTransform(minX = 3.0, minY = 0.0, scale = 4.0, offsetX = 8.0, offsetY = 0.0)
        // screenX(7.0) = 8 + (7 - 3) * 4 = 8 + 16 = 24
        // graphX(24.0) = (24 - 8) / 4 + 3 = 4 + 3 = 7
        assertEquals(7.0, t.graphX(t.screenX(7.0)))
    }

    @Test
    fun graphYRoundTripWithNonZeroMinY() {
        val t = GraphScreenTransform(minX = 0.0, minY = 2.0, scale = 5.0, offsetX = 0.0, offsetY = 10.0)
        // screenY(6.0) = 10 + (6 - 2) * 5 = 10 + 20 = 30
        // graphY(30.0) = (30 - 10) / 5 + 2 = 4 + 2 = 6
        assertEquals(6.0, t.graphY(t.screenY(6.0)))
    }

    @Test
    fun graphDistanceScaleOf2() {
        val t = GraphScreenTransform(minX = 0.0, minY = 0.0, scale = 2.0, offsetX = 0.0, offsetY = 0.0)
        assertEquals(15.0, t.graphDistance(30.0))
    }

    // ── createTableScreenTransform ────────────────────────────────────────────

    @Test
    fun tableTransformSymmetricScreenMapsTableEdgesToWindowEdges() {
        // 900×500: scale = min(900/90, 500/50) = 10, offsetX=0, offsetY=0
        val t = createTableScreenTransform(900, 500)
        assertEquals(0.0, t.screenX(0.0))
        assertEquals(900.0, t.screenX(Constants.ROAD_DETECTION_TABLE_WIDTH_CM))
        assertEquals(0.0, t.screenY(0.0))
        assertEquals(500.0, t.screenY(Constants.ROAD_DETECTION_TABLE_HEIGHT_CM))
    }

    @Test
    fun tableTransformWidthConstrainedAddsVerticalOffset() {
        // 900×600: scale = min(10, 12) = 10, offsetX=0, offsetY=(600-500)/2=50
        val t = createTableScreenTransform(900, 600)
        assertEquals(50.0, t.screenY(0.0))
        assertEquals(550.0, t.screenY(Constants.ROAD_DETECTION_TABLE_HEIGHT_CM))
    }

    @Test
    fun tableTransformHeightConstrainedAddsHorizontalOffset() {
        // 1080×500: scale = min(12, 10) = 10, offsetX=(1080-900)/2=90, offsetY=0
        val t = createTableScreenTransform(1080, 500)
        assertEquals(90.0, t.screenX(0.0))
        assertEquals(990.0, t.screenX(Constants.ROAD_DETECTION_TABLE_WIDTH_CM))
    }

    @Test
    fun tableTransformMinXAndMinYAreZero() {
        val t = createTableScreenTransform(900, 500)
        // graphX(0) = (0 - offsetX) / scale + 0 → should map screen 0 back to 0 when offsetX=0
        assertEquals(0.0, t.graphX(0.0))
        assertEquals(0.0, t.graphY(0.0))
    }

    // ── sinkDirectionDegrees ──────────────────────────────────────────────────

    @Test
    fun sinkOnLeftEdgeReturns180() {
        val graph = Graph()
        val sink = Sink(0.0, 0.0, 0, "red", 0, graph, screenX = 0.0, screenY = 100.0)
        assertEquals(180.0, sinkDirectionDegrees(sink))
    }

    @Test
    fun sinkOnRightEdgeReturns0() {
        val screenWidth = (UI.WINDOW_WIDTH * UI.SCALE).toDouble()
        val graph = Graph()
        val sink = Sink(0.0, 0.0, 0, "blue", 0, graph, screenX = screenWidth, screenY = 100.0)
        assertEquals(0.0, sinkDirectionDegrees(sink))
    }

    @Test
    fun sinkOnTopEdgeReturns270() {
        val graph = Graph()
        val sink = Sink(0.0, 0.0, 0, "green", 0, graph, screenX = 200.0, screenY = 0.0)
        assertEquals(270.0, sinkDirectionDegrees(sink))
    }

    @Test
    fun sinkOnBottomEdgeReturns90() {
        val screenHeight = (UI.WINDOW_HEIGHT * UI.SCALE).toDouble()
        val graph = Graph()
        val sink = Sink(0.0, 0.0, 0, "yellow", 0, graph, screenX = 200.0, screenY = screenHeight)
        assertEquals(90.0, sinkDirectionDegrees(sink))
    }

    @Test
    fun sinkNotOnAnyEdgeThrowsIllegalArgument() {
        val graph = Graph()
        val sink = Sink(0.0, 0.0, 0, "red", 0, graph, screenX = 100.0, screenY = 100.0)
        assertFailsWith<IllegalArgumentException> { sinkDirectionDegrees(sink) }
    }

    // ── createGraphScreenTransform ────────────────────────────────────────────

    @Test
    fun emptyGraphReturnsDefaultTransform() {
        val graph = Graph()
        val t = createGraphScreenTransform(graph, 1080, 600)
        // DEFAULT transform maps screenX(0) to a specific value (not 0); just check it's not null
        val sx = t.screenX(0.0)
        val sy = t.screenY(0.0)
        // The default transform has offsetX=10, so screenX(0) will be non-zero
        assertNotEquals(0.0, sx)
    }

    @Test
    fun graphWithSourceOnlyReturnsDefaultTransform() {
        // Source is filtered out → effectively empty → returns DEFAULT
        val graph = Graph()
        Source(0.0, 0.0, 0, graph, 0.0, 0, mutableListOf())
        val t = createGraphScreenTransform(graph, 1080, 600)
        val tEmpty = createGraphScreenTransform(Graph(), 1080, 600)
        assertEquals(tEmpty.screenX(5.0), t.screenX(5.0))
    }

    @Test
    fun graphWithTwoPlainPointsProducesCorrectTransform() {
        // p1=(0,0), p2=(10,10); width=120, height=120, padding=10
        // graphWidth=10, graphHeight=10; scale=min(100/10,100/10)=10
        // offsetX=(120-10*10)/2=10, offsetY=10, minX=0, minY=0
        val graph = Graph()
        Point(0.0, 0.0, 0, graph)
        Point(10.0, 10.0, 0, graph)
        val t = createGraphScreenTransform(graph, 120, 120, 10.0)
        // screenX(0) = 10 + (0-0)*10 = 10
        assertEquals(10.0, t.screenX(0.0))
        // screenX(10) = 10 + (10-0)*10 = 110
        assertEquals(110.0, t.screenX(10.0))
    }

    @Test
    fun graphWithTwoPointsAsymmetricWidthConstraint() {
        // p1=(0,0), p2=(20,5); width=220, height=100, padding=10
        // graphWidth=20, graphHeight=5; scale=min(200/20,80/5)=min(10,16)=10
        val graph = Graph()
        Point(0.0, 0.0, 0, graph)
        Point(20.0, 5.0, 0, graph)
        val t = createGraphScreenTransform(graph, 220, 100, 10.0)
        // screenX(0) = offsetX + 0*10
        // offsetX = (220 - 20*10)/2 = 10
        assertEquals(10.0, t.screenX(0.0))
        assertEquals(210.0, t.screenX(20.0))
    }

    // ── createGraphScreenTransformForLevel ────────────────────────────────────

    @Test
    fun levelWithTableCoordinatesUsesTableTransform() {
        // Points within table bounds (0..90, 0..50) → table transform
        val graph = Graph()
        Point(10.0, 10.0, 0, graph)
        Point(80.0, 40.0, 0, graph)
        val t = createGraphScreenTransformForLevel(graph, 1080, 600)
        val tableT = createTableScreenTransform(1080, 600)
        assertEquals(tableT.screenX(0.0), t.screenX(0.0))
        assertEquals(tableT.screenY(0.0), t.screenY(0.0))
    }

    @Test
    fun levelWithNonTableCoordinatesUsesGraphTransform() {
        // Points outside table bounds → graph screen transform
        val graph = Graph()
        Point(200.0, 100.0, 0, graph)
        Point(500.0, 400.0, 0, graph)
        val t = createGraphScreenTransformForLevel(graph, 1080, 600)
        val graphT = createGraphScreenTransform(graph, 1080, 600)
        assertEquals(graphT.screenX(200.0), t.screenX(200.0))
    }

    // ── drawGraphToBitmap ─────────────────────────────────────────────────────

    @Test
    fun drawGraphToBitmapEmptyGraphReturnsCorrectDimensions() {
        val graph = Graph()
        val bitmap = drawGraphToBitmap(graph, 100, 80)
        assertNotNull(bitmap)
        assertEquals(100, bitmap.width)
        assertEquals(80, bitmap.height)
    }

    @Test
    fun drawGraphToBitmapWithEdgesReturnsCorrectDimensions() {
        val graph = Graph()
        val p1 = Point(0.0, 0.0, 0, graph)
        val p2 = Point(10.0, 10.0, 0, graph)
        graph.addEdge(Edge(p1, p2, p1.distanceTo(p2), graph))
        val bitmap = drawGraphToBitmap(graph, 200, 150)
        assertNotNull(bitmap)
        assertEquals(200, bitmap.width)
        assertEquals(150, bitmap.height)
    }

    @Test
    fun drawGraphToBitmapWithExplicitTransformProducesCorrectDimensions() {
        val graph = Graph()
        val p1 = Point(0.0, 0.0, 0, graph)
        val p2 = Point(5.0, 5.0, 0, graph)
        graph.addEdge(Edge(p1, p2, p1.distanceTo(p2), graph))
        val transform = GraphScreenTransform(0.0, 0.0, 10.0, 0.0, 0.0)
        val bitmap = drawGraphToBitmap(graph, 100, 100, transform)
        assertNotNull(bitmap)
        assertEquals(100, bitmap.width)
        assertEquals(100, bitmap.height)
    }

    @Test
    fun drawGraphToBitmapWithMultipleEdgesReturnsBitmap() {
        val graph = Graph()
        val p1 = Point(0.0, 0.0, 0, graph)
        val p2 = Point(10.0, 0.0, 0, graph)
        val p3 = Point(5.0, 10.0, 0, graph)
        graph.addEdge(Edge(p1, p2, p1.distanceTo(p2), graph))
        graph.addEdge(Edge(p2, p3, p2.distanceTo(p3), graph))
        val bitmap = drawGraphToBitmap(graph, 300, 300)
        assertNotNull(bitmap)
        assertEquals(300, bitmap.width)
    }
}
