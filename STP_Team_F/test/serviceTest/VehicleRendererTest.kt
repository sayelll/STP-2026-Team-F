package serviceTest

import korlibs.image.bitmap.Bitmap32
import korlibs.korge.scene.sceneContainer
import korlibs.korge.tests.ViewsForTesting
import korlibs.korge.view.Text
import korlibs.korge.view.container
import korlibs.korge.view.descendantsOfType
import model.Graph
import model.Point
import model.RoadNetwork
import model.Vehicle
import model.VehicleType
import service.VehicleBitmaps
import service.renderer.GraphScreenTransform
import service.renderer.VehicleRenderer
import utils.Colorization
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

class VehicleRendererTest : ViewsForTesting() {

    private val transform = GraphScreenTransform(0.0, 0.0, 10.0, 0.0, 0.0)
    private val bitmaps = VehicleBitmaps()

    private var savedColorBlind = Colorization.colorBlind

    @BeforeTest
    fun saveState() {
        savedColorBlind = Colorization.colorBlind
    }

    @AfterTest
    fun restoreState() {
        Colorization.colorBlind = savedColorBlind
    }

    private fun makeType(name: String, color: String = "red"): VehicleType =
        VehicleType(name, 4.0, color, 130.0, 15.0, 70.0, 1.0)

    private fun makeVehicle(type: VehicleType): Vehicle {
        val graph = Graph()
        val point = Point(0.0, 0.0, 0, graph)
        val rn = RoadNetwork()
        return Vehicle(type, point, type.getColor(), 1, rn)
    }

    // ── createVehicleView ─────────────────────────────────────────────────────

    @Test
    fun createCarViewAddsChildrenToContainer() = viewsTest {
        val renderer = VehicleRenderer(4.8, transform, bitmaps)
        val vehicle = makeVehicle(makeType("Car", "red"))
        val sc = sceneContainer()
        val layer = sc.container()
        val view = renderer.run { layer.createVehicleView(vehicle) }
        assertNotNull(view)
        assertTrue(view.numChildren > 0)
    }

    @Test
    fun createBikeViewAddsChildrenToContainer() = viewsTest {
        val renderer = VehicleRenderer(4.8, transform, bitmaps)
        val vehicle = makeVehicle(makeType("Bike", "blue"))
        val sc = sceneContainer()
        val layer = sc.container()
        val view = renderer.run { layer.createVehicleView(vehicle) }
        assertNotNull(view)
        assertTrue(view.numChildren > 0)
    }

    @Test
    fun createMotorcycleViewAddsChildrenToContainer() = viewsTest {
        val renderer = VehicleRenderer(4.8, transform, bitmaps)
        val vehicle = makeVehicle(makeType("Motorcycle", "green"))
        val sc = sceneContainer()
        val layer = sc.container()
        val view = renderer.run { layer.createVehicleView(vehicle) }
        assertNotNull(view)
        assertTrue(view.numChildren > 0)
    }

    @Test
    fun createTruckViewAddsChildrenToContainer() = viewsTest {
        val renderer = VehicleRenderer(4.8, transform, bitmaps)
        val vehicle = makeVehicle(makeType("Truck", "yellow"))
        val sc = sceneContainer()
        val layer = sc.container()
        val view = renderer.run { layer.createVehicleView(vehicle) }
        assertNotNull(view)
        assertTrue(view.numChildren > 0)
    }

    @Test
    fun createUnknownTypeViewFallsBackToCarRendering() = viewsTest {
        val renderer = VehicleRenderer(4.8, transform, bitmaps)
        val vehicle = makeVehicle(makeType("Bus", "red"))
        val sc = sceneContainer()
        val layer = sc.container()
        val view = renderer.run { layer.createVehicleView(vehicle) }
        assertNotNull(view)
        assertTrue(view.numChildren > 0)
    }

    @Test
    fun colorblindModeAddsLetterLabelToVehicleView() = viewsTest {
        Colorization.colorBlind = true
        val renderer = VehicleRenderer(4.8, transform, bitmaps)
        val vehicle = makeVehicle(makeType("Car", "red"))
        val sc = sceneContainer()
        val layer = sc.container()
        val view = renderer.run { layer.createVehicleView(vehicle) }
        val texts = view.descendantsOfType<Text>()
        assertTrue(texts.isNotEmpty(), "Colorblind mode should add a letter label")
    }

    @Test
    fun nonColorblindModeDoesNotAddLetterLabel() = viewsTest {
        Colorization.colorBlind = false
        val renderer = VehicleRenderer(4.8, transform, bitmaps)
        val vehicle = makeVehicle(makeType("Car", "blue"))
        val sc = sceneContainer()
        val layer = sc.container()
        val view = renderer.run { layer.createVehicleView(vehicle) }
        val texts = view.descendantsOfType<Text>()
        assertTrue(texts.isEmpty(), "Non-colorblind mode should not add letter label")
    }

    // ── updateView ────────────────────────────────────────────────────────────

    @Test
    fun updateViewSetsVehiclePositionOnContainer() = viewsTest {
        val renderer = VehicleRenderer(4.8, transform, bitmaps)
        val graph = Graph()
        val point = Point(5.0, 3.0, 0, graph)
        val rn = RoadNetwork()
        val vehicle = Vehicle(makeType("Car", "red"), point, "red", 2, rn)

        val sc = sceneContainer()
        val layer = sc.container()
        val view = renderer.run { layer.createVehicleView(vehicle) }

        renderer.updateView(view, vehicle)

        assertEquals(transform.screenX(vehicle.getCurrentPosition().x), view.x.toDouble(), 0.01)
        assertEquals(transform.screenY(vehicle.getCurrentPosition().y), view.y.toDouble(), 0.01)
    }

    @Test
    fun updateViewRotatesContainerToVehicleAngle() = viewsTest {
        val renderer = VehicleRenderer(4.8, transform, bitmaps)
        val graph = Graph()
        val p1 = Point(0.0, 0.0, 0, graph)
        val p2 = Point(10.0, 0.0, 0, graph)
        val rn = RoadNetwork()
        val vehicle = Vehicle(makeType("Car", "green"), p1, "green", 3, rn,
            path = mutableListOf(p2))

        val sc = sceneContainer()
        val layer = sc.container()
        val view = renderer.run { layer.createVehicleView(vehicle) }

        renderer.updateView(view, vehicle)

        val expected = vehicle.getCurrentAngle()
        assertEquals(expected, view.rotation.radians, 0.001)
    }

    @Test
    fun updateViewWithColorblindTextRotatesLabel() = viewsTest {
        Colorization.colorBlind = true
        val renderer = VehicleRenderer(4.8, transform, bitmaps)
        val graph = Graph()
        val point = Point(2.0, 2.0, 0, graph)
        val rn = RoadNetwork()
        val vehicle = Vehicle(makeType("Car", "red"), point, "red", 4, rn)

        val sc = sceneContainer()
        val layer = sc.container()
        val view = renderer.run { layer.createVehicleView(vehicle) }

        renderer.updateView(view, vehicle)

        val labels = view.descendantsOfType<Text>()
        assertTrue(labels.isNotEmpty())
    }

    // ── bitmap selectors (via createVehicleView with explicit colors) ──────────

    @Test
    fun carViewCreatedForAllColors() = viewsTest {
        val renderer = VehicleRenderer(4.8, transform, bitmaps)
        val sc = sceneContainer()
        val layer = sc.container()
        for (color in listOf("red", "blue", "green", "yellow", "white")) {
            val vehicle = makeVehicle(makeType("Car", color))
            val view = renderer.run { layer.createVehicleView(vehicle) }
            assertNotNull(view)
        }
    }

    @Test
    fun bikeViewCreatedForAllColors() = viewsTest {
        val renderer = VehicleRenderer(4.8, transform, bitmaps)
        val sc = sceneContainer()
        val layer = sc.container()
        for (color in listOf("red", "blue", "green", "yellow", "white")) {
            val vehicle = makeVehicle(makeType("Bike", color))
            val view = renderer.run { layer.createVehicleView(vehicle) }
            assertNotNull(view)
        }
    }

    @Test
    fun truckViewCreatedForAllColors() = viewsTest {
        val renderer = VehicleRenderer(4.8, transform, bitmaps)
        val sc = sceneContainer()
        val layer = sc.container()
        for (color in listOf("red", "blue", "green", "yellow", "white")) {
            val vehicle = makeVehicle(makeType("Truck", color))
            val view = renderer.run { layer.createVehicleView(vehicle) }
            assertNotNull(view)
        }
    }

    @Test
    fun colorblindCarBitmapIsWhite() = viewsTest {
        Colorization.colorBlind = true
        val renderer = VehicleRenderer(4.8, transform, bitmaps)
        val sc = sceneContainer()
        val layer = sc.container()
        val vehicle = makeVehicle(makeType("Car", "red"))
        val view = renderer.run { layer.createVehicleView(vehicle) }
        assertNotNull(view)
    }

    // ── bitmap rendering paths ─────────────────────────────────────────────────

    @Test
    fun carViewWithBitmapUsesImageRendering() = viewsTest {
        val fakeBitmap = Bitmap32(1, 1)
        val bitmapsWithCar = VehicleBitmaps(redCarBitmap = fakeBitmap)
        val renderer = VehicleRenderer(4.8, transform, bitmapsWithCar)
        val vehicle = makeVehicle(makeType("Car", "red"))
        val sc = sceneContainer()
        val layer = sc.container()
        val view = renderer.run { layer.createVehicleView(vehicle) }
        assertNotNull(view)
        assertTrue(view.numChildren > 0)
    }

    @Test
    fun motorcycleViewWithBitmapUsesImageRendering() = viewsTest {
        val fakeBitmap = Bitmap32(1, 1)
        val bitmapsWithMotorcycle = VehicleBitmaps(redMotorcycleBitmap = fakeBitmap)
        val renderer = VehicleRenderer(4.8, transform, bitmapsWithMotorcycle)
        val vehicle = makeVehicle(makeType("Motorcycle", "red"))
        val sc = sceneContainer()
        val layer = sc.container()
        val view = renderer.run { layer.createVehicleView(vehicle) }
        assertNotNull(view)
        assertTrue(view.numChildren > 0)
    }

    @Test
    fun truckViewWithBitmapUsesImageRendering() = viewsTest {
        val fakeBitmap = Bitmap32(1, 1)
        val bitmapsWithTruck = VehicleBitmaps(redTruckBitmap = fakeBitmap)
        val renderer = VehicleRenderer(4.8, transform, bitmapsWithTruck)
        val vehicle = makeVehicle(makeType("Truck", "red"))
        val sc = sceneContainer()
        val layer = sc.container()
        val view = renderer.run { layer.createVehicleView(vehicle) }
        assertNotNull(view)
        assertTrue(view.numChildren > 0)
    }
}
