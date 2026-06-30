package modelTest

import model.Edge
import model.Graph
import model.Point
import model.RoadNetwork
import model.Vehicle
import model.VehicleType
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class RoadNetworkIntersectionTest {

    private fun makeType(): VehicleType = VehicleType("Car", 4.0, "red", 50.0, 3.0, 0.0, 2.0)

    /**
     * Creates a 3-way intersection at [center] by connecting three spoke points to it via edges.
     * [center] then has 3 unique neighbors → isIntersection returns true.
     */
    private fun makeIntersectionGraph(): Triple<Graph, Point, Triple<Point, Point, Point>> {
        val graph = Graph()
        val center = Point(5.0, 5.0, 0, graph)
        val spoke1 = Point(0.0, 5.0, 0, graph)
        val spoke2 = Point(10.0, 5.0, 0, graph)
        val spoke3 = Point(5.0, 0.0, 0, graph)
        graph.addEdge(Edge(spoke1, center, spoke1.distanceTo(center), graph))
        graph.addEdge(Edge(spoke2, center, spoke2.distanceTo(center), graph))
        graph.addEdge(Edge(spoke3, center, spoke3.distanceTo(center), graph))
        return Triple(graph, center, Triple(spoke1, spoke2, spoke3))
    }

    private fun makeVehicle(id: Int, rn: RoadNetwork, graph: Graph): Vehicle {
        val p = Point(0.0, 0.0, 0, graph)
        return Vehicle(makeType(), p, "red", id, rn)
    }

    // ── isIntersection ────────────────────────────────────────────────────────

    @Test
    fun isIntersectionReturnsTrueForThreeWayJunction() {
        val (graph, center, _) = makeIntersectionGraph()
        val rn = RoadNetwork(graph)
        assertTrue(rn.isIntersection(center))
    }

    @Test
    fun isIntersectionReturnsFalseForSpokePoint() {
        val (graph, _, spokes) = makeIntersectionGraph()
        val rn = RoadNetwork(graph)
        assertFalse(rn.isIntersection(spokes.first))
    }

    @Test
    fun isIntersectionReturnsFalseWhenGraphIsNull() {
        val graph = Graph()
        val center = Point(5.0, 5.0, 0, graph)
        val rn = RoadNetwork() // no graph
        assertFalse(rn.isIntersection(center))
    }

    // ── registerIntersectionWait ──────────────────────────────────────────────

    @Test
    fun registerIntersectionWaitAddsVehicleToQueue() {
        val (graph, center, spokes) = makeIntersectionGraph()
        val rn = RoadNetwork(graph)
        val v = makeVehicle(1, rn, graph)
        rn.registerIntersectionWait(v, spokes.first, center)
        assertTrue(rn.isVehicleWaitingForIntersection(v, center))
    }

    @Test
    fun registerIntersectionWaitDoesNotDuplicateVehicle() {
        val (graph, center, spokes) = makeIntersectionGraph()
        val rn = RoadNetwork(graph)
        val v = makeVehicle(1, rn, graph)
        rn.registerIntersectionWait(v, spokes.first, center)
        rn.registerIntersectionWait(v, spokes.first, center)
        // Still only one entry — isFirstWaiting should still return true
        assertTrue(rn.isFirstWaitingVehicle(v, spokes.first, center))
    }

    @Test
    fun registerIntersectionWaitDoesNothingForNonIntersection() {
        val (graph, _, spokes) = makeIntersectionGraph()
        val rn = RoadNetwork(graph)
        val v = makeVehicle(1, rn, graph)
        rn.registerIntersectionWait(v, spokes.first, spokes.second)
        assertFalse(rn.isVehicleWaitingForIntersection(v, spokes.second))
    }

    // ── canEnterIntersection ──────────────────────────────────────────────────

    @Test
    fun canEnterIntersectionReturnsTrueWhenAlreadyOccupiedBySameVehicle() {
        val (graph, center, spokes) = makeIntersectionGraph()
        val rn = RoadNetwork(graph)
        val v = makeVehicle(1, rn, graph)
        rn.registerIntersectionWait(v, spokes.first, center)
        rn.requestIntersectionAccess(v, spokes.first, center, 0.0)
        // Vehicle now occupies intersection → canEnter should return true
        assertTrue(rn.canEnterIntersection(v, spokes.first, center, 0.0))
    }

    @Test
    fun canEnterIntersectionReturnsFalseWhenOccupiedByOtherVehicle() {
        val (graph, center, spokes) = makeIntersectionGraph()
        val rn = RoadNetwork(graph)
        val v1 = makeVehicle(1, rn, graph)
        val v2 = makeVehicle(2, rn, graph)
        rn.registerIntersectionWait(v1, spokes.first, center)
        rn.requestIntersectionAccess(v1, spokes.first, center, 0.0)
        // v1 occupies → v2 cannot enter
        assertFalse(rn.canEnterIntersection(v2, spokes.second, center, 0.0))
    }

    @Test
    fun canEnterIntersectionReturnsTrueForNonIntersectionPoint() {
        val (graph, _, spokes) = makeIntersectionGraph()
        val rn = RoadNetwork(graph)
        val v = makeVehicle(1, rn, graph)
        assertTrue(rn.canEnterIntersection(v, spokes.first, spokes.second, 0.0))
    }

    // ── isVehicleWaitingForIntersection ───────────────────────────────────────

    @Test
    fun isVehicleWaitingReturnsFalseForUnknownIntersection() {
        val (graph, center, _) = makeIntersectionGraph()
        val rn = RoadNetwork(graph)
        val v = makeVehicle(1, rn, graph)
        assertFalse(rn.isVehicleWaitingForIntersection(v, center))
    }

    @Test
    fun isVehicleWaitingReturnsTrueAfterRegister() {
        val (graph, center, spokes) = makeIntersectionGraph()
        val rn = RoadNetwork(graph)
        val v = makeVehicle(1, rn, graph)
        rn.registerIntersectionWait(v, spokes.first, center)
        assertTrue(rn.isVehicleWaitingForIntersection(v, center))
    }

    // ── isFirstWaitingVehicle ─────────────────────────────────────────────────

    @Test
    fun isFirstWaitingVehicleReturnsFalseForUnknownIntersection() {
        val (graph, center, spokes) = makeIntersectionGraph()
        val rn = RoadNetwork(graph)
        val v = makeVehicle(1, rn, graph)
        assertFalse(rn.isFirstWaitingVehicle(v, spokes.first, center))
    }

    @Test
    fun isFirstWaitingVehicleReturnsTrueWhenVehicleIsFirst() {
        val (graph, center, spokes) = makeIntersectionGraph()
        val rn = RoadNetwork(graph)
        val v = makeVehicle(1, rn, graph)
        rn.registerIntersectionWait(v, spokes.first, center)
        assertTrue(rn.isFirstWaitingVehicle(v, spokes.first, center))
    }

    @Test
    fun isFirstWaitingVehicleReturnsFalseWhenVehicleIsSecondInQueue() {
        val (graph, center, spokes) = makeIntersectionGraph()
        val rn = RoadNetwork(graph)
        val v1 = makeVehicle(1, rn, graph)
        val v2 = makeVehicle(2, rn, graph)
        rn.registerIntersectionWait(v1, spokes.first, center)
        rn.registerIntersectionWait(v2, spokes.first, center)
        assertFalse(rn.isFirstWaitingVehicle(v2, spokes.first, center))
    }

    // ── requestIntersectionAccess / releaseIntersection ───────────────────────

    @Test
    fun requestIntersectionAccessGrantsAccessToFirstVehicle() {
        val (graph, center, spokes) = makeIntersectionGraph()
        val rn = RoadNetwork(graph)
        val v = makeVehicle(1, rn, graph)
        rn.registerIntersectionWait(v, spokes.first, center)
        assertTrue(rn.requestIntersectionAccess(v, spokes.first, center, 0.0))
    }

    @Test
    fun requestIntersectionAccessDeniesSecondVehicleWhileFirstOccupies() {
        val (graph, center, spokes) = makeIntersectionGraph()
        val rn = RoadNetwork(graph)
        val v1 = makeVehicle(1, rn, graph)
        val v2 = makeVehicle(2, rn, graph)
        rn.registerIntersectionWait(v1, spokes.first, center)
        rn.requestIntersectionAccess(v1, spokes.first, center, 0.0)
        rn.registerIntersectionWait(v2, spokes.second, center)
        assertFalse(rn.requestIntersectionAccess(v2, spokes.second, center, 0.0))
    }

    @Test
    fun releaseIntersectionClearsOccupant() {
        val (graph, center, spokes) = makeIntersectionGraph()
        val rn = RoadNetwork(graph)
        val v = makeVehicle(1, rn, graph)
        rn.registerIntersectionWait(v, spokes.first, center)
        rn.requestIntersectionAccess(v, spokes.first, center, 0.0)
        rn.releaseIntersection(v, center, 1.0, 0.5)
        // After release with clearance=0.5, second vehicle can enter at time > 1.5
        val v2 = makeVehicle(2, rn, graph)
        rn.registerIntersectionWait(v2, spokes.second, center)
        assertTrue(rn.canEnterIntersection(v2, spokes.second, center, 2.0))
    }

    @Test
    fun releaseIntersectionDoesNothingIfNotOccupant() {
        val (graph, center, spokes) = makeIntersectionGraph()
        val rn = RoadNetwork(graph)
        val v1 = makeVehicle(1, rn, graph)
        val v2 = makeVehicle(2, rn, graph)
        rn.registerIntersectionWait(v1, spokes.first, center)
        rn.requestIntersectionAccess(v1, spokes.first, center, 0.0)
        // v2 tries to release but doesn't occupy → no change
        rn.releaseIntersection(v2, center, 1.0, 0.0)
        assertFalse(rn.canEnterIntersection(v2, spokes.second, center, 1.0))
    }

    // ── resetIntersectionStates ───────────────────────────────────────────────

    @Test
    fun resetIntersectionStatesClearsAllStates() {
        val (graph, center, spokes) = makeIntersectionGraph()
        val rn = RoadNetwork(graph)
        val v = makeVehicle(1, rn, graph)
        rn.registerIntersectionWait(v, spokes.first, center)
        rn.resetIntersectionStates()
        assertFalse(rn.isVehicleWaitingForIntersection(v, center))
    }

    // ── removeVehicle ─────────────────────────────────────────────────────────

    @Test
    fun removeVehicleRemovesItFromIntersectionQueues() {
        val (graph, center, spokes) = makeIntersectionGraph()
        val rn = RoadNetwork(graph)
        val v = makeVehicle(1, rn, graph)
        rn.registerIntersectionWait(v, spokes.first, center)
        assertTrue(rn.isVehicleWaitingForIntersection(v, center))
        rn.removeVehicle(v)
        assertFalse(rn.isVehicleWaitingForIntersection(v, center))
    }
}
