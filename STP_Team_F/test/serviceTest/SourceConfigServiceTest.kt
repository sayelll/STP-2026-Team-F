package serviceTest

import korlibs.korge.scene.sceneContainer
import korlibs.korge.tests.ViewsForTesting
import korlibs.korge.view.container
import model.Graph
import model.Source
import model.VehicleType
import service.renderer.SourceConfigService
import service.renderer.createParameterList
import utils.Colorization
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

class SourceConfigServiceTest : ViewsForTesting() {

    private var savedColorBlind = Colorization.colorBlind

    @BeforeTest
    fun saveState() {
        savedColorBlind = Colorization.colorBlind
        SourceConfigService.closeAll()
    }

    @AfterTest
    fun restoreState() {
        Colorization.colorBlind = savedColorBlind
        SourceConfigService.closeAll()
    }

    private fun makeSource(): Source {
        val graph = Graph()
        return Source(100.0, 100.0, 0, graph, 0.0, 0, mutableListOf())
    }

    private fun makeType(name: String, color: String = "red"): VehicleType =
        VehicleType(name, 4.0, color, 130.0, 15.0, 70.0, 1.0)

    // ── SourceConfigService.show / closeAll ───────────────────────────────────

    @Test
    fun sourceConfigServiceIsInitiallyInvisible() = viewsTest {
        val sc = sceneContainer()
        sc.container()
        val source = makeSource()
        val service = SourceConfigService(source)
        assertFalse(service.visible)
    }

    @Test
    fun showMakesServiceVisible() = viewsTest {
        val sc = sceneContainer()
        sc.addChild(SourceConfigService(makeSource()).also { it.show() })
        assertTrue(sc.children.filterIsInstance<SourceConfigService>().any { it.visible })
    }

    @Test
    fun closeAllHidesAllInstances() = viewsTest {
        val sc = sceneContainer()
        val service = SourceConfigService(makeSource())
        sc.addChild(service)
        service.show()
        assertTrue(service.visible)
        SourceConfigService.closeAll()
        assertFalse(service.visible)
    }

    @Test
    fun showingSecondServiceClosesFirst() = viewsTest {
        val sc = sceneContainer()
        val s1 = SourceConfigService(makeSource())
        val s2 = SourceConfigService(makeSource())
        sc.addChild(s1)
        sc.addChild(s2)
        s1.show()
        assertTrue(s1.visible)
        s2.show()
        assertFalse(s1.visible, "First should be hidden after second is shown")
        assertTrue(s2.visible)
    }

    // ── createParameterList ───────────────────────────────────────────────────

    @Test
    fun createParameterListForCarReturnsContainerWithChildren() = viewsTest {
        val sc = sceneContainer()
        val parent = sc.container()
        val type = makeType("Car", "red")
        val container = parent.createParameterList(type)
        assertNotNull(container)
    }

    @Test
    fun createParameterListForBikeReturnsContainer() = viewsTest {
        val sc = sceneContainer()
        val parent = sc.container()
        val type = makeType("Bike", "blue")
        val container = parent.createParameterList(type)
        assertNotNull(container)
    }

    @Test
    fun createParameterListForTruckReturnsContainer() = viewsTest {
        val sc = sceneContainer()
        val parent = sc.container()
        val type = makeType("Truck", "green")
        val container = parent.createParameterList(type)
        assertNotNull(container)
    }

    @Test
    fun createParameterListIsInitiallyInvisible() = viewsTest {
        val sc = sceneContainer()
        val parent = sc.container()
        val type = makeType("Car", "yellow")
        val container = parent.createParameterList(type)
        assertFalse(container.visible, "Parameter list should start hidden")
    }

    @Test
    fun createParameterListInColorblindModeWorks() = viewsTest {
        Colorization.colorBlind = true
        val sc = sceneContainer()
        val parent = sc.container()
        val type = makeType("Car", "red")
        val container = parent.createParameterList(type)
        assertNotNull(container)
    }

    // ── SourceConfigService constructor/init (rendering) ──────────────────────

    @Test
    fun sourceConfigServiceCreatesChildrenFromInit() = viewsTest {
        val sc = sceneContainer()
        val source = makeSource()
        val service = SourceConfigService(source)
        sc.addChild(service)
        assertTrue(service.numChildren > 0)
    }

    @Test
    fun sourceConfigServiceInColorblindModeCreatesChildren() = viewsTest {
        Colorization.colorBlind = true
        val sc = sceneContainer()
        val source = makeSource()
        val service = SourceConfigService(source)
        sc.addChild(service)
        assertTrue(service.numChildren > 0)
    }
}
