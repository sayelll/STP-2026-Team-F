package serviceTest

import kotlinx.coroutines.async
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeoutOrNull
import model.Edge
import model.Graph
import model.Point
import model.Level
import model.Source
import model.Transition
import service.server.ServerConnectionClient
import service.server.ServerTransitionDetectionCoordinator
import testsupport.TrafficServerFixture
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.milliseconds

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

    private fun transitionJson(
        nodeId: String,
        fromFieldId: String = "field-0-0",
        toFieldId: String = "field-1-0",
        x: Double = 1.0,
        y: Double = 0.5,
        biDirectionalWay: Boolean = true,
        level: Int = 0
    ): String = """
        {
          "nodeId":"$nodeId",
          "fromFieldId":"$fromFieldId",
          "toFieldId":"$toFieldId",
          "coordinate":{"x":$x,"y":$y},
          "biDirectionalWay":$biDirectionalWay,
          "level":$level
        }
    """.trimIndent()

    private fun fieldsWithTransitions(vararg transitions: String): String =
        TrafficServerFixture.DEFAULT_FIELDS_JSON.replaceFirst(
            "\"fieldTransitions\":[]",
            "\"fieldTransitions\":[${transitions.joinToString(",")}]"
        )

    @Test
    fun createsUnknownTransitionOnceAndThenReusesServerIdentity() = runBlocking {
        val fieldsWithTransition = fieldsWithTransitions(TrafficServerFixture.DEFAULT_TRANSITION_JSON)
        val server = TrafficServerFixture(
            fieldResponsesByWorldId = mapOf(
                "world-1" to listOf(
                    TrafficServerFixture.DEFAULT_FIELDS_JSON,
                    TrafficServerFixture.DEFAULT_FIELDS_JSON,
                    fieldsWithTransition
                )
            )
        )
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
            assertNull(withTimeoutOrNull(200.milliseconds) { server.receiveHttpRequest() })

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
        val refreshedFields = fieldsWithTransitions(TrafficServerFixture.DEFAULT_TRANSITION_JSON)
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
            assertNull(withTimeoutOrNull(200.milliseconds) { server.receiveHttpRequest() })
        } finally {
            client.close()
            server.stop()
        }
    }

    @Test
    fun deletesTransitionMissingFromRedetectedGraphOnServerAndLocally() = runBlocking {
        val fieldsWithTransition = fieldsWithTransitions(TrafficServerFixture.DEFAULT_TRANSITION_JSON)
        val server = TrafficServerFixture(
            fieldResponsesByWorldId = mapOf(
                "world-1" to listOf(
                    fieldsWithTransition,
                    fieldsWithTransition,
                    TrafficServerFixture.DEFAULT_FIELDS_JSON
                )
            )
        )
        server.start()

        val graph = Graph()
        val source = Source(
            x = 10.0,
            y = 25.0,
            elevation = 0,
            direction = 0.0,
            spawnCount = 0,
            graph = graph,
            vehicleSpawnQueue = mutableListOf()
        )
        val transition = Transition(
            x = 90.0,
            y = 25.0,
            graph = graph,
            isSending = true,
            fromField = "field-0-0",
            toField = "field-1-0",
            nodeId = "transition-1",
            biDirectionalWay = true
        )
        graph.addEdge(Edge(source, transition, source.distanceTo(transition), graph))
        val level = Level(1, "transition graph", emptyList(), source)
        level.addTransition(transition)
        val client = ServerConnectionClient(httpBaseUrl = server.baseUrl)
        client.setLevel(level)

        try {
            client.prepareWorld()
            val connection = async { client.connectToField("field-0-0") }
            server.receiveJson()
            server.releaseWebSocketResponse.complete(Unit)
            connection.await()

            val resolved = ServerTransitionDetectionCoordinator(client)
                .synchronizeNewTransitions(graph, listOf(source), emptyList())
            val deleteRequest = server.receiveHttpRequest()

            assertTrue(resolved.isEmpty())
            assertEquals("DELETE", deleteRequest.method)
            assertEquals(
                "/worlds/world-1/fields/field-0-0/transitions/transition-1",
                deleteRequest.path
            )
            assertTrue(level.getTransitions().isEmpty())
            assertTrue(graph.getEdges().isEmpty())
            assertTrue(transition !in graph.getPoints())
        } finally {
            client.close()
            server.stop()
        }
    }

    @Test
    fun keepsExistingTransitionWhenRoadEndMovedWithinThreshold() = runBlocking {
        val existingTransition = transitionJson("transition-1", y = 0.54)
        val fieldsWithTransition = fieldsWithTransitions(existingTransition)
        val server = TrafficServerFixture(
            fieldResponsesByWorldId = mapOf(
                "world-1" to listOf(fieldsWithTransition, fieldsWithTransition, fieldsWithTransition)
            ),
            transitionJson = existingTransition
        )
        server.start()

        val road = roadGraph()
        val level = Level(1, "transition graph", emptyList(), road.source)
        val client = ServerConnectionClient(httpBaseUrl = server.baseUrl)
        client.setLevel(level)

        try {
            client.prepareWorld()
            val connection = async { client.connectToField("field-0-0") }
            server.receiveJson()
            server.releaseWebSocketResponse.complete(Unit)
            connection.await()

            val resolved = ServerTransitionDetectionCoordinator(client)
                .synchronizeNewTransitions(road.graph, listOf(road.source), emptyList())

            assertEquals("transition-1", resolved.single().nodeId)
            assertNull(withTimeoutOrNull(200.milliseconds) { server.receiveHttpRequest() })

            val localTransition = level.getTransitions().single()
            assertEquals("transition-1", localTransition.nodeId)
            assertEquals(90.0, localTransition.getX())
            assertEquals(23.0, localTransition.getY())
            assertTrue(road.graph.getEdges().any {
                it.getStartPoint() === road.roadEnd && it.getEndPoint() === localTransition
            })
            assertTrue(road.graph.getEdges().any {
                it.getStartPoint() === localTransition && it.getEndPoint() === road.roadEnd
            })
        } finally {
            client.close()
            server.stop()
        }
    }

    @Test
    fun deletesTransitionWhenRoadEndMovedOutsideThresholdAndCreatesReplacement() = runBlocking {
        val oldTransition = transitionJson("transition-1", y = 0.1)
        val newTransition = transitionJson("transition-2", y = 0.5)
        val oldFields = fieldsWithTransitions(oldTransition)
        val newFields = fieldsWithTransitions(newTransition)
        val server = TrafficServerFixture(
            fieldResponsesByWorldId = mapOf(
                "world-1" to listOf(oldFields, oldFields, newFields)
            ),
            transitionJson = newTransition
        )
        server.start()

        val road = roadGraph()
        val level = Level(1, "transition graph", emptyList(), road.source)
        val client = ServerConnectionClient(httpBaseUrl = server.baseUrl)
        client.setLevel(level)

        try {
            client.prepareWorld()
            val connection = async { client.connectToField("field-0-0") }
            server.receiveJson()
            server.releaseWebSocketResponse.complete(Unit)
            connection.await()

            val resolved = ServerTransitionDetectionCoordinator(client)
                .synchronizeNewTransitions(road.graph, listOf(road.source), emptyList())
            val deleteRequest = server.receiveHttpRequest()
            val createRequest = server.receiveHttpRequest()

            assertEquals("DELETE", deleteRequest.method)
            assertEquals(
                "/worlds/world-1/fields/field-0-0/transitions/transition-1",
                deleteRequest.path
            )
            assertEquals("POST", createRequest.method)
            assertEquals("transition-2", resolved.single().nodeId)
            assertEquals(listOf("transition-2"), level.getTransitions().map { it.nodeId })
            assertFalse(level.getTransitions().any { it.nodeId == "transition-1" })
        } finally {
            client.close()
            server.stop()
        }
    }

    @Test
    fun rebuildsLocalTransitionsFromActiveFieldServerState() = runBlocking {
        val activeTransition = transitionJson("transition-1")
        val foreignTransition = transitionJson(
            nodeId = "transition-foreign",
            fromFieldId = "field-0-1",
            toFieldId = "field-1-1"
        )
        val fields = fieldsWithTransitions(activeTransition, foreignTransition)
        val server = TrafficServerFixture(
            fieldResponsesByWorldId = mapOf("world-1" to listOf(fields, fields, fields))
        )
        server.start()

        val road = roadGraph()
        val foreignGraph = Graph()
        val foreignSource = Source(
            x = 10.0,
            y = 10.0,
            elevation = 0,
            direction = 0.0,
            spawnCount = 0,
            graph = foreignGraph,
            vehicleSpawnQueue = mutableListOf()
        )
        val foreignLocalTransition = Transition(
            x = 90.0,
            y = 25.0,
            graph = foreignGraph,
            fromField = "field-0-1",
            toField = "field-1-1",
            nodeId = "transition-foreign",
            isSending = true,
            biDirectionalWay = true
        )
        foreignGraph.addEdge(
            Edge(
                foreignSource,
                foreignLocalTransition,
                foreignSource.distanceTo(foreignLocalTransition),
                foreignGraph
            )
        )
        val level = Level(
            1,
            "transition graph",
            emptyList(),
            listOf(road.source),
            mutableListOf(foreignLocalTransition)
        )
        val client = ServerConnectionClient(httpBaseUrl = server.baseUrl)
        client.setLevel(level)

        try {
            client.prepareWorld()
            val connection = async { client.connectToField("field-0-0") }
            server.receiveJson()
            server.releaseWebSocketResponse.complete(Unit)
            connection.await()

            ServerTransitionDetectionCoordinator(client)
                .synchronizeNewTransitions(road.graph, listOf(road.source), emptyList())

            assertEquals(listOf("transition-1"), level.getTransitions().map { it.nodeId })
            assertTrue(level.getTransitions().all {
                it.fromField == "field-0-0" || it.toField == "field-0-0"
            })
            assertFalse(foreignGraph.getEdges().any {
                it.getStartPoint() === foreignLocalTransition || it.getEndPoint() === foreignLocalTransition
            })
        } finally {
            client.close()
            server.stop()
        }
    }
}
