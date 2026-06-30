package serviceTest

import korlibs.korge.scene.sceneContainer
import korlibs.korge.tests.ViewsForTesting
import korlibs.korge.view.container
import model.Graph
import model.Sink
import model.Source
import service.renderer.GraphScreenTransform
import service.renderer.refreshConnectionWarnings
import utils.UI
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class RoadNetworkRendererWarningTest : ViewsForTesting() {

    private val transform = GraphScreenTransform(0.0, 0.0, 1.0, 0.0, 0.0)
    private val screenWidth = UI.WINDOW_WIDTH * UI.SCALE   // 1080.0
    private val screenHeight = UI.WINDOW_HEIGHT * UI.SCALE // 600.0

    private fun makeSource(screenX: Double, screenY: Double): Source =
        Source(0.0, 0.0, 0, Graph(), 0.0, 0, mutableListOf(), screenX = screenX, screenY = screenY)

    // Sinks must be on a screen edge so sinkDirectionDegrees() doesn't throw
    private fun makeEdgeSink(screenX: Double, screenY: Double): Sink =
        Sink(0.0, 0.0, 0, "red", 0, Graph(), screenX = screenX, screenY = screenY)

    // ── refreshConnectionWarnings ─────────────────────────────────────────────

    @Test
    fun noSourcesNoSinksAddsNoChildren() = viewsTest {
        val sc = sceneContainer()
        val layer = sc.container()
        layer.refreshConnectionWarnings(emptyList(), emptyList(), Graph(), transform)
        assertEquals(0, layer.numChildren)
    }

    @Test
    fun unconnectedSourceInEmptyGraphAddsWarning() = viewsTest {
        val sc = sceneContainer()
        val layer = sc.container()
        val source = makeSource(540.0, 300.0)
        layer.refreshConnectionWarnings(listOf(source), emptyList(), Graph(), transform)
        assertTrue(layer.numChildren > 0)
    }

    @Test
    fun multipleUnconnectedSourcesAddMultipleWarnings() = viewsTest {
        val sc = sceneContainer()
        val layer = sc.container()
        val s1 = makeSource(540.0, 300.0)
        val s2 = makeSource(270.0, 300.0)
        layer.refreshConnectionWarnings(listOf(s1, s2), emptyList(), Graph(), transform)
        assertTrue(layer.numChildren >= 2)
    }

    @Test
    fun refreshClearsOldWarningsOnSecondCall() = viewsTest {
        val sc = sceneContainer()
        val layer = sc.container()
        val source = makeSource(540.0, 300.0)
        layer.refreshConnectionWarnings(listOf(source), emptyList(), Graph(), transform)
        assertTrue(layer.numChildren > 0)
        layer.refreshConnectionWarnings(emptyList(), emptyList(), Graph(), transform)
        assertEquals(0, layer.numChildren)
    }

    @Test
    fun unreachableSinkOnEdgeAddsWarning() = viewsTest {
        val sc = sceneContainer()
        val layer = sc.container()
        val sink = makeEdgeSink(0.0, 150.0) // left edge → sinkDirectionDegrees returns 180.0
        layer.refreshConnectionWarnings(emptyList(), listOf(sink), Graph(), transform)
        assertTrue(layer.numChildren > 0)
    }

    // ── drawWarningSign branches ──────────────────────────────────────────────

    @Test
    fun warningSignTopLeftEdge() = viewsTest {
        // posY == 0.0 && posX <= screenWidth / 2
        val sc = sceneContainer()
        val layer = sc.container()
        layer.refreshConnectionWarnings(listOf(makeSource(270.0, 0.0)), emptyList(), Graph(), transform)
        assertTrue(layer.numChildren > 0)
    }

    @Test
    fun warningSignTopRightEdge() = viewsTest {
        // posY == 0.0 && posX > screenWidth / 2
        val sc = sceneContainer()
        val layer = sc.container()
        layer.refreshConnectionWarnings(listOf(makeSource(810.0, 0.0)), emptyList(), Graph(), transform)
        assertTrue(layer.numChildren > 0)
    }

    @Test
    fun warningSignRightTopEdge() = viewsTest {
        // posX == screenWidth && posY <= screenHeight / 2
        val sc = sceneContainer()
        val layer = sc.container()
        layer.refreshConnectionWarnings(listOf(makeSource(screenWidth, 150.0)), emptyList(), Graph(), transform)
        assertTrue(layer.numChildren > 0)
    }

    @Test
    fun warningSignRightBottomEdge() = viewsTest {
        // posX == screenWidth && posY > screenHeight / 2
        val sc = sceneContainer()
        val layer = sc.container()
        layer.refreshConnectionWarnings(listOf(makeSource(screenWidth, 450.0)), emptyList(), Graph(), transform)
        assertTrue(layer.numChildren > 0)
    }

    @Test
    fun warningSignBottomRightEdge() = viewsTest {
        // posY == screenHeight && posX >= screenWidth / 2
        val sc = sceneContainer()
        val layer = sc.container()
        layer.refreshConnectionWarnings(listOf(makeSource(810.0, screenHeight)), emptyList(), Graph(), transform)
        assertTrue(layer.numChildren > 0)
    }

    @Test
    fun warningSignBottomLeftEdge() = viewsTest {
        // posY == screenHeight && posX < screenWidth / 2
        val sc = sceneContainer()
        val layer = sc.container()
        layer.refreshConnectionWarnings(listOf(makeSource(270.0, screenHeight)), emptyList(), Graph(), transform)
        assertTrue(layer.numChildren > 0)
    }

    @Test
    fun warningSignLeftBottomEdge() = viewsTest {
        // posX == 0.0 && posY >= screenHeight / 2
        val sc = sceneContainer()
        val layer = sc.container()
        layer.refreshConnectionWarnings(listOf(makeSource(0.0, 450.0)), emptyList(), Graph(), transform)
        assertTrue(layer.numChildren > 0)
    }

    @Test
    fun warningSignLeftTopEdge() = viewsTest {
        // posX == 0.0 && posY <= screenHeight / 2
        val sc = sceneContainer()
        val layer = sc.container()
        layer.refreshConnectionWarnings(listOf(makeSource(0.0, 150.0)), emptyList(), Graph(), transform)
        assertTrue(layer.numChildren > 0)
    }

    @Test
    fun warningSignNearTopLeftBelowTextSize() = viewsTest {
        // 0.0 < posY <= textSize(24) && posX <= screenWidth / 2
        val sc = sceneContainer()
        val layer = sc.container()
        layer.refreshConnectionWarnings(listOf(makeSource(270.0, 12.0)), emptyList(), Graph(), transform)
        assertTrue(layer.numChildren > 0)
    }

    @Test
    fun warningSignNearTopRightBelowTextSize() = viewsTest {
        // 0.0 < posY <= textSize(24) && posX > screenWidth / 2
        val sc = sceneContainer()
        val layer = sc.container()
        layer.refreshConnectionWarnings(listOf(makeSource(810.0, 12.0)), emptyList(), Graph(), transform)
        assertTrue(layer.numChildren > 0)
    }

    @Test
    fun warningSignCenterUsesElseBranch() = viewsTest {
        // else: interior position not matching any edge condition
        val sc = sceneContainer()
        val layer = sc.container()
        layer.refreshConnectionWarnings(listOf(makeSource(540.0, 300.0)), emptyList(), Graph(), transform)
        assertTrue(layer.numChildren > 0)
    }
}
