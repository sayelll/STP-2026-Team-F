package serviceTest

import kotlinx.coroutines.async
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeoutOrNull
import model.Edge
import model.Graph
import model.Point
import service.server.ServerConnectionClient
import service.server.ServerTransitionDetectionCoordinator
import testsupport.TrafficServerFixture
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class ServerTransitionDetectionCoordinatorTest {
    @Test
    fun createsUnknownTransitionOnceAndThenReusesServerIdentity() = runBlocking {
        val server = TrafficServerFixture()
        server.start()
        val client = ServerConnectionClient(httpBaseUrl = server.baseUrl)
        try {
            client.prepareWorld()
            val connection = async { client.connectToField("field-0-0") }
            server.receiveJson()
            server.releaseWebSocketResponse.complete(Unit)
            connection.await()

            val graph = Graph()
            val start = Point(40.0, 25.0, 0, graph)
            val roadEnd = Point(89.5, 25.0, 0, graph)
            graph.addEdge(Edge(start, roadEnd, start.distanceTo(roadEnd), graph))
            val coordinator = ServerTransitionDetectionCoordinator(client)

            val first = coordinator.synchronizeNewTransitions(graph, emptyList(), emptyList())
            val createRequest = server.receiveHttpRequest()
            val second = coordinator.synchronizeNewTransitions(graph, emptyList(), emptyList())

            assertEquals("POST", createRequest.method)
            assertEquals("transition-1", first.single().nodeId)
            assertEquals("transition-1", second.single().nodeId)
            assertNull(withTimeoutOrNull(200) { server.receiveHttpRequest() })
        } finally {
            client.close()
            server.stop()
        }
    }
}
