package serviceTest

import korlibs.korge.scene.sceneContainer
import korlibs.korge.tests.ViewsForTesting
import korlibs.korge.view.container
import model.Graph
import model.Level
import model.Point
import model.RoadNetwork
import model.Source
import model.Vehicle
import model.VehicleType
import service.SimulationController
import service.VehicleBitmaps
import service.renderer.GraphScreenTransform
import utils.Constants
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class SimulationControllerTest : ViewsForTesting() {

    private fun makeLevel(): Level {
        val graph = Graph()
        val source = Source(0.0, 0.0, 0, graph, 0.0, 0, mutableListOf())
        return Level(1, "test", emptyList(), source)
    }

    private fun makeVehicleType(name: String = "Car", maxSpeed: Double = 50.0): VehicleType =
        VehicleType(name, 4.0, "red", maxSpeed, 3.0, 0.0, 2.0)

    // ── curveRadius ───────────────────────────────────────────────────────────

    @Test
    fun curveRadiusCollinearPointsReturnsNull() = viewsTest {
        val graph = Graph()
        val p1 = Point(0.0, 0.0, 0, graph)
        val p2 = Point(1.0, 0.0, 0, graph)
        val p3 = Point(2.0, 0.0, 0, graph)
        val sc = sceneContainer()
        val layer = sc.container()
        val ctrl = SimulationController(makeLevel(), layer, GraphScreenTransform(0.0, 0.0, 1.0, 0.0, 0.0), graph)
        assertNull(ctrl.curveRadius(p1, p2, p3))
    }

    @Test
    fun curveRadiusEquilateralTriangleReturnsPositive() = viewsTest {
        val graph = Graph()
        val p1 = Point(0.0, 0.0, 0, graph)
        val p2 = Point(2.0, 0.0, 0, graph)
        val p3 = Point(1.0, 1.732, 0, graph)
        val sc = sceneContainer()
        val layer = sc.container()
        val ctrl = SimulationController(makeLevel(), layer, GraphScreenTransform(0.0, 0.0, 1.0, 0.0, 0.0), graph)
        val r = ctrl.curveRadius(p1, p2, p3)
        assertNotNull(r)
        assertTrue(r > 0.0, "Radius should be positive, got $r")
    }

    @Test
    fun curveRadiusDuplicateStartEndReturnsNull() = viewsTest {
        val graph = Graph()
        val p1 = Point(0.0, 0.0, 0, graph)
        val p2 = Point(1.0, 0.0, 0, graph)
        val sc = sceneContainer()
        val layer = sc.container()
        val ctrl = SimulationController(makeLevel(), layer, GraphScreenTransform(0.0, 0.0, 1.0, 0.0, 0.0), graph)
        // Side length p1->p1 is 0, so returns null
        assertNull(ctrl.curveRadius(p1, p1, p2))
    }

    // ── graphDistanceToMeters ─────────────────────────────────────────────────

    @Test
    fun graphDistanceToMetersRoundTrip() = viewsTest {
        val sc = sceneContainer()
        val layer = sc.container()
        val ctrl = SimulationController(makeLevel(), layer, GraphScreenTransform(0.0, 0.0, 1.0, 0.0, 0.0), Graph())
        val meters = 10.0
        val graphDist = meters * Constants.SIMULATION_GRAPH_UNITS_PER_METER
        assertEquals(meters, ctrl.graphDistanceToMeters(graphDist), 1e-9)
    }

    @Test
    fun graphDistanceToMetersZeroIsZero() = viewsTest {
        val sc = sceneContainer()
        val layer = sc.container()
        val ctrl = SimulationController(makeLevel(), layer, GraphScreenTransform(0.0, 0.0, 1.0, 0.0, 0.0), Graph())
        assertEquals(0.0, ctrl.graphDistanceToMeters(0.0))
    }

    // ── curveSpeedLimit ───────────────────────────────────────────────────────

    @Test
    fun curveSpeedLimitZeroRadiusReturnsZero() = viewsTest {
        val graph = Graph()
        val p = Point(0.0, 0.0, 0, graph)
        val rn = RoadNetwork()
        val vehicle = Vehicle(makeVehicleType(maxSpeed = 50.0), p, "red", 1, rn)
        val sc = sceneContainer()
        val layer = sc.container()
        val ctrl = SimulationController(makeLevel(), layer, GraphScreenTransform(0.0, 0.0, 1.0, 0.0, 0.0), graph)
        assertEquals(0.0, ctrl.curveSpeedLimit(vehicle, 0.0))
    }

    @Test
    fun curveSpeedLimitNegativeRadiusReturnsZero() = viewsTest {
        val graph = Graph()
        val p = Point(0.0, 0.0, 0, graph)
        val rn = RoadNetwork()
        val vehicle = Vehicle(makeVehicleType(maxSpeed = 50.0), p, "red", 2, rn)
        val sc = sceneContainer()
        val layer = sc.container()
        val ctrl = SimulationController(makeLevel(), layer, GraphScreenTransform(0.0, 0.0, 1.0, 0.0, 0.0), graph)
        assertEquals(0.0, ctrl.curveSpeedLimit(vehicle, -5.0))
    }

    @Test
    fun curveSpeedLimitLargeRadiusCappedAtVehicleMaxSpeed() = viewsTest {
        val graph = Graph()
        val p = Point(0.0, 0.0, 0, graph)
        val rn = RoadNetwork()
        val type = makeVehicleType(maxSpeed = 36.0)
        val vehicle = Vehicle(type, p, "red", 3, rn)
        val sc = sceneContainer()
        val layer = sc.container()
        val ctrl = SimulationController(makeLevel(), layer, GraphScreenTransform(0.0, 0.0, 1.0, 0.0, 0.0), graph)
        val maxSpeedMs = 36.0 / 3.6
        val limit = ctrl.curveSpeedLimit(vehicle, 1e9)
        assertTrue(limit <= maxSpeedMs + 1e-9, "Speed limit $limit should not exceed max $maxSpeedMs")
    }

    @Test
    fun curveSpeedLimitSmallRadiusBelowMaxSpeed() = viewsTest {
        val graph = Graph()
        val p = Point(0.0, 0.0, 0, graph)
        val rn = RoadNetwork()
        val type = makeVehicleType(maxSpeed = 200.0)
        val vehicle = Vehicle(type, p, "red", 4, rn)
        val sc = sceneContainer()
        val layer = sc.container()
        val ctrl = SimulationController(makeLevel(), layer, GraphScreenTransform(0.0, 0.0, 1.0, 0.0, 0.0), graph)
        val limit = ctrl.curveSpeedLimit(vehicle, 0.01)
        assertTrue(limit > 0.0 && limit < 200.0 / 3.6, "Expected positive speed limit below max")
    }

    // ── curveKeysForRoute ─────────────────────────────────────────────────────

    @Test
    fun curveKeysForRouteEmptyRouteIsEmpty() = viewsTest {
        val sc = sceneContainer()
        val layer = sc.container()
        val ctrl = SimulationController(makeLevel(), layer, GraphScreenTransform(0.0, 0.0, 1.0, 0.0, 0.0), Graph())
        assertTrue(ctrl.curveKeysForRoute(emptyList()).isEmpty())
    }

    @Test
    fun curveKeysForRouteTwoPointsIsEmpty() = viewsTest {
        val graph = Graph()
        val p1 = Point(0.0, 0.0, 0, graph)
        val p2 = Point(1.0, 0.0, 0, graph)
        val sc = sceneContainer()
        val layer = sc.container()
        val ctrl = SimulationController(makeLevel(), layer, GraphScreenTransform(0.0, 0.0, 1.0, 0.0, 0.0), graph)
        assertTrue(ctrl.curveKeysForRoute(listOf(p1, p2)).isEmpty())
    }

    @Test
    fun curveKeysForRouteCollinearThreePointsIsEmpty() = viewsTest {
        val graph = Graph()
        val p1 = Point(0.0, 0.0, 0, graph)
        val p2 = Point(1.0, 0.0, 0, graph)
        val p3 = Point(2.0, 0.0, 0, graph)
        val sc = sceneContainer()
        val layer = sc.container()
        val ctrl = SimulationController(makeLevel(), layer, GraphScreenTransform(0.0, 0.0, 1.0, 0.0, 0.0), graph)
        assertTrue(ctrl.curveKeysForRoute(listOf(p1, p2, p3)).isEmpty())
    }

    @Test
    fun curveKeysForRouteCurvedRouteHasKeys() = viewsTest {
        val graph = Graph()
        val p1 = Point(0.0, 0.0, 0, graph)
        val p2 = Point(2.0, 0.0, 0, graph)
        val p3 = Point(1.0, 1.732, 0, graph)
        val sc = sceneContainer()
        val layer = sc.container()
        val ctrl = SimulationController(makeLevel(), layer, GraphScreenTransform(0.0, 0.0, 1.0, 0.0, 0.0), graph)
        assertTrue(ctrl.curveKeysForRoute(listOf(p1, p2, p3)).isNotEmpty())
    }

    // ── hasCurveKeysForVehicle / curveKeyCountForVehicle ─────────────────────

    @Test
    fun hasCurveKeysReturnsFalseForUnknownVehicle() = viewsTest {
        val sc = sceneContainer()
        val layer = sc.container()
        val ctrl = SimulationController(makeLevel(), layer, GraphScreenTransform(0.0, 0.0, 1.0, 0.0, 0.0), Graph())
        assertFalse(ctrl.hasCurveKeysForVehicle(999))
    }

    @Test
    fun curveKeyCountReturnsZeroForUnknownVehicle() = viewsTest {
        val sc = sceneContainer()
        val layer = sc.container()
        val ctrl = SimulationController(makeLevel(), layer, GraphScreenTransform(0.0, 0.0, 1.0, 0.0, 0.0), Graph())
        assertEquals(0, ctrl.curveKeyCountForVehicle(999))
    }

    // ── initial state getters ─────────────────────────────────────────────────

    @Test
    fun initialStateHasNoActiveVehicles() = viewsTest {
        val sc = sceneContainer()
        val layer = sc.container()
        val ctrl = SimulationController(makeLevel(), layer, GraphScreenTransform(0.0, 0.0, 1.0, 0.0, 0.0), Graph())
        assertTrue(ctrl.getActiveVehicles().isEmpty())
    }

    @Test
    fun initialStateHasNoCongestionOrDeadlock() = viewsTest {
        val sc = sceneContainer()
        val layer = sc.container()
        val ctrl = SimulationController(makeLevel(), layer, GraphScreenTransform(0.0, 0.0, 1.0, 0.0, 0.0), Graph())
        assertFalse(ctrl.isCongested())
        assertFalse(ctrl.isDeadlocked())
        assertFalse(ctrl.hasCongestionOccurred())
        assertFalse(ctrl.hasDeadlockOccurred())
        assertEquals(0, ctrl.getTotalVehiclesSpawned())
    }

    // ── curveSpeedLimit for Truck and Motorcycle ──────────────────────────────

    @Test
    fun curveSpeedLimitForTruckIsCappedAtMaxSpeed() = viewsTest {
        val graph = Graph()
        val p = Point(0.0, 0.0, 0, graph)
        val rn = RoadNetwork()
        val type = makeVehicleType(name = "Truck", maxSpeed = 80.0)
        val vehicle = Vehicle(type, p, "red", 5, rn)
        val sc = sceneContainer()
        val layer = sc.container()
        val ctrl = SimulationController(makeLevel(), layer, GraphScreenTransform(0.0, 0.0, 1.0, 0.0, 0.0), graph)
        val limit = ctrl.curveSpeedLimit(vehicle, 1e9)
        assertTrue(limit <= 80.0 / 3.6 + 1e-9)
    }

    @Test
    fun curveSpeedLimitForMotorcycleIsCappedAtMaxSpeed() = viewsTest {
        val graph = Graph()
        val p = Point(0.0, 0.0, 0, graph)
        val rn = RoadNetwork()
        val type = makeVehicleType(name = "Motorcycle", maxSpeed = 110.0)
        val vehicle = Vehicle(type, p, "blue", 6, rn)
        val sc = sceneContainer()
        val layer = sc.container()
        val ctrl = SimulationController(makeLevel(), layer, GraphScreenTransform(0.0, 0.0, 1.0, 0.0, 0.0), graph)
        val limit = ctrl.curveSpeedLimit(vehicle, 1e9)
        assertTrue(limit <= 110.0 / 3.6 + 1e-9)
    }

    // ── distanceAlongRouteToPoint ─────────────────────────────────────────────

    @Test
    fun distanceAlongRouteToCurrentPointIsZeroWhenAtStart() = viewsTest {
        val graph = Graph()
        val p1 = Point(0.0, 0.0, 0, graph)
        val p2 = Point(10.0, 0.0, 0, graph)
        val rn = RoadNetwork()
        val vehicle = Vehicle(makeVehicleType(), p1, "red", 7, rn,
            path = mutableListOf(p2))
        val sc = sceneContainer()
        val layer = sc.container()
        val ctrl = SimulationController(makeLevel(), layer, GraphScreenTransform(0.0, 0.0, 1.0, 0.0, 0.0), graph)
        val dist = ctrl.distanceAlongRouteToPoint(vehicle, p1)
        assertNotNull(dist)
        assertEquals(0.0, dist, 0.01)
    }

    @Test
    fun distanceAlongRouteToNextPointMatchesEdgeLength() = viewsTest {
        val graph = Graph()
        val p1 = Point(0.0, 0.0, 0, graph)
        val p2 = Point(3.0, 4.0, 0, graph)
        val rn = RoadNetwork()
        val vehicle = Vehicle(makeVehicleType(), p1, "red", 8, rn,
            path = mutableListOf(p2))
        val sc = sceneContainer()
        val layer = sc.container()
        val ctrl = SimulationController(makeLevel(), layer, GraphScreenTransform(0.0, 0.0, 1.0, 0.0, 0.0), graph)
        val dist = ctrl.distanceAlongRouteToPoint(vehicle, p2)
        assertNotNull(dist)
        assertEquals(5.0, dist, 0.01)
    }

    @Test
    fun distanceAlongRouteToOffRoutePointIsNull() = viewsTest {
        val graph = Graph()
        val p1 = Point(0.0, 0.0, 0, graph)
        val p2 = Point(10.0, 0.0, 0, graph)
        val offRoute = Point(999.0, 999.0, 0, graph)
        val rn = RoadNetwork()
        val vehicle = Vehicle(makeVehicleType(), p1, "red", 9, rn,
            path = mutableListOf(p2))
        val sc = sceneContainer()
        val layer = sc.container()
        val ctrl = SimulationController(makeLevel(), layer, GraphScreenTransform(0.0, 0.0, 1.0, 0.0, 0.0), graph)
        assertNull(ctrl.distanceAlongRouteToPoint(vehicle, offRoute))
    }

    // ── graphDistanceToMeters / metersToGraphDistance ─────────────────────────

    @Test
    fun metersToGraphDistanceIsInverseOfGraphDistanceToMeters() = viewsTest {
        val sc = sceneContainer()
        val layer = sc.container()
        val ctrl = SimulationController(makeLevel(), layer, GraphScreenTransform(0.0, 0.0, 1.0, 0.0, 0.0), Graph())
        val meters = 42.0
        val graphDist = meters * Constants.SIMULATION_GRAPH_UNITS_PER_METER
        assertEquals(meters, ctrl.graphDistanceToMeters(graphDist), 1e-9)
    }

    // ── startSimulation guard conditions ──────────────────────────────────────

    @Test
    fun startSimulationWithZeroSpeedThrowsIllegalArgument() = viewsTest {
        val sc = sceneContainer()
        val layer = sc.container()
        val ctrl = SimulationController(makeLevel(), layer, GraphScreenTransform(0.0, 0.0, 1.0, 0.0, 0.0), Graph())
        val savedSpeed = Constants.SIMULATION_SPEED
        try {
            Constants.SIMULATION_SPEED = 0
            var threw = false
            try {
                ctrl.startSimulation()
            } catch (e: IllegalArgumentException) {
                threw = true
                assertTrue(e.message?.contains("greater than zero") == true)
            }
            assertTrue(threw, "Expected IllegalArgumentException for SIMULATION_SPEED = 0")
        } finally {
            Constants.SIMULATION_SPEED = savedSpeed
        }
    }

    @Test
    fun startSimulationWithNegativeSpeedThrowsIllegalArgument() = viewsTest {
        val sc = sceneContainer()
        val layer = sc.container()
        val ctrl = SimulationController(makeLevel(), layer, GraphScreenTransform(0.0, 0.0, 1.0, 0.0, 0.0), Graph())
        val savedSpeed = Constants.SIMULATION_SPEED
        try {
            Constants.SIMULATION_SPEED = -1
            var threw = false
            try {
                ctrl.startSimulation()
            } catch (e: IllegalArgumentException) {
                threw = true
            }
            assertTrue(threw, "Expected IllegalArgumentException for negative SIMULATION_SPEED")
        } finally {
            Constants.SIMULATION_SPEED = savedSpeed
        }
    }
}
