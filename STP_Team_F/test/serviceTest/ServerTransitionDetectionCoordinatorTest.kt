package serviceTest

import kotlinx.coroutines.async
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeoutOrNull
import model.Edge
import model.Graph
import model.Point
import model.Level
import model.Source
import service.server.ServerConnectionClient
import service.server.ServerTransitionDetectionCoordinator
import testsupport.TrafficServerFixture
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class ServerTransitionDetectionCoordinatorTest {
    private data class RoadGraph(
        val graph: Graph,
        val source: Source,
        val roadEnd: Point
    )

    private fun roadGraph(): RoadGraph {
        val graph = Graph()
        val source = Source(
            x = 39.0,
            y = 25.0,
            elevation = 0,
            direction = 0.0,
            spawnCount = 0,
            graph = graph,
            vehicleSpawnQueue = mutableListOf()
        )
        val start = Point(40.0, 25.0, 0, graph)
        val roadEnd = Point(89.5, 25.0, 0, graph)
        graph.addEdge(Edge(start, roadEnd, start.distanceTo(roadEnd), graph))
        return RoadGraph(graph, source, roadEnd)
    }

    @Test
    fun createsUnknownTransitionOnceAndThenReusesServerIdentity() = runBlocking {
        val server = TrafficServerFixture()
        server.start()
        val client = ServerConnectionClient(httpBaseUrl = server.baseUrl)
        val firstRoad = roadGraph()
        val level = Level(1, "transition graph", emptyList(), firstRoad.source)
        client.setLevel(level)
        try {
            client.prepareWorld()
            val connection = async { client.connectToField("field-0-0") }
            server.receiveJson()
            server.releaseWebSocketResponse.complete(Unit)
            connection.await()

            val coordinator = ServerTransitionDetectionCoordinator(client)

            val first = coordinator.synchronizeNewTransitions(
                firstRoad.graph,
                listOf(firstRoad.source),
                emptyList()
            )
            val createRequest = server.receiveHttpRequest()
            val secondRoad = roadGraph()
            level.attachGraph(secondRoad.graph)
            val second = coordinator.synchronizeNewTransitions(
                secondRoad.graph,
                listOf(secondRoad.source),
                emptyList()
            )

            assertEquals("POST", createRequest.method)
            assertEquals("transition-1", first.single().nodeId)
            assertEquals("transition-1", second.single().nodeId)
            assertNull(withTimeoutOrNull(200) { server.receiveHttpRequest() })

            val transition = level.getTransitions().single()
            assertTrue(transition.getGraph() === secondRoad.graph)
            assertTrue(secondRoad.graph.getEdges().any {
                it.getStartPoint() === secondRoad.roadEnd && it.getEndPoint() === transition
            })
            assertTrue(secondRoad.graph.getEdges().any {
                it.getStartPoint() === transition && it.getEndPoint() === secondRoad.roadEnd
            })
            val path = secondRoad.graph.getBestPath(
                source = secondRoad.source,
                sinks = emptyList(),
                transitions = listOf(transition)
            )
            assertTrue(path.isNotEmpty())
            assertTrue(path.last() === transition)
        } finally {
            client.close()
            server.stop()
        }
    }

    @Test
    fun refreshesServerTransitionsBeforeCreatingDuplicate() = runBlocking {
        val refreshedFields = TrafficServerFixture.DEFAULT_FIELDS_JSON.replaceFirst(
            "\"fieldTransitions\":[]",
            "\"fieldTransitions\":[${TrafficServerFixture.DEFAULT_TRANSITION_JSON}]"
        )
        val server = TrafficServerFixture(
            fieldResponsesByWorldId = mapOf(
                "world-1" to listOf(TrafficServerFixture.DEFAULT_FIELDS_JSON, refreshedFields)
            )
        )
        server.start()
        val client = ServerConnectionClient(httpBaseUrl = server.baseUrl)
        try {
            client.prepareWorld()
            val connection = async { client.connectToField("field-0-0") }
            server.receiveJson()
            server.releaseWebSocketResponse.complete(Unit)
            connection.await()

            val road = roadGraph()
            val resolved = ServerTransitionDetectionCoordinator(client)
                .synchronizeNewTransitions(road.graph, listOf(road.source), emptyList())

            assertEquals("transition-1", resolved.single().nodeId)
            assertNull(withTimeoutOrNull(200) { server.receiveHttpRequest() })
        } finally {
            client.close()
            server.stop()
        }
    }
}
