package serviceTest

import kotlinx.coroutines.async
import kotlinx.coroutines.delay
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import kotlinx.serialization.json.jsonPrimitive
import service.server.ServerConnectionClient
import service.server.ServerConnectionService
import testsupport.TrafficServerFixture
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class ServerConnectionWebSocketTest {
    private suspend fun waitUntil(description: String, condition: () -> Boolean) {
        withTimeout(5_000) {
            while (!condition()) {
                delay(20)
            }
        }
    }

    @Test
    fun httpConnectionCheckLoadsWorldListWithoutCreatingWorld() = runBlocking {
        val server = TrafficServerFixture()
        server.start()
        val client = ServerConnectionClient(httpBaseUrl = server.baseUrl)

        try {
            client.checkHttpConnection()
            val worlds = client.loadWorlds()

            assertEquals(1, worlds.size)
            assertEquals("world-1", worlds.first().worldId)
            assertEquals(2, worlds.first().columns)
            assertNull(server.lastWorldCreationRequest)
        } finally {
            client.close()
            server.stop()
        }
    }

    @Test
    fun prepareExistingWorldUsesSelectedWorldDimensionsAndFields() = runBlocking {
        val server = TrafficServerFixture(
            worldsJson = """
                [
                  {"worldId":"world-2","columns":3,"rows":2,"fieldHeight":100,"fieldWidth":100}
                ]
            """.trimIndent(),
            fieldResponsesByWorldId = mapOf(
                "world-2" to listOf(
                    """
                    [
                      {
                        "fieldId":"field-world-2",
                        "active":false,
                        "coordinate":{"x":0,"y":0},
                        "parentWorldId":"world-2",
                        "fieldQuellen":[],
                        "fieldTransitions":[]
                      }
                    ]
                    """.trimIndent()
                )
            )
        )
        server.start()
        val client = ServerConnectionClient(httpBaseUrl = server.baseUrl)

        try {
            val world = client.loadWorlds().first()
            val fields = client.prepareExistingWorld(world)

            assertEquals("field-world-2", fields.single().fieldId)
            assertEquals(3, client.getConnectedWorldDimensions()?.columns)
            assertEquals(2, client.getConnectedWorldDimensions()?.rows)
            assertEquals("world-2", withTimeout(5_000) { server.requestedFieldWorldIds.receive() })
        } finally {
            client.close()
            server.stop()
        }
    }

    @Test
    fun connectionOpensOnlyAfterAcknowledgmentAndDisconnectContainsRequiredFields() = runBlocking {
        ServerConnectionService.clearConnectionLoss()
        val server = TrafficServerFixture()
        server.start()
        val client = ServerConnectionClient(httpBaseUrl = server.baseUrl)
        try {
            client.prepareWorld()
            val connection = async { client.connectToField("field-0-0") }

            val connectJson = server.receiveJson()
            assertEquals("FIELD_CONNECT", connectJson.getValue("type").jsonPrimitive.content)
            assertEquals("field-0-0", connectJson.getValue("fieldId").jsonPrimitive.content)
            assertFalse(client.checkConnectionStatus())

            server.releaseWebSocketResponse.complete(Unit)
            assertEquals("field-0-0", connection.await())
            assertTrue(client.checkConnectionStatus())

            client.close()
            val disconnectJson = server.receiveJson()
            assertEquals("FIELD_DISCONNECT", disconnectJson.getValue("type").jsonPrimitive.content)
            assertEquals("field-0-0", disconnectJson.getValue("fieldId").jsonPrimitive.content)
            assertNull(ServerConnectionService.connectionLossEvent)
        } finally {
            client.close()
            server.stop()
            ServerConnectionService.clearConnectionLoss()
        }
    }

    @Test
    fun invalidMessageFormatKeepsConnectionClosed() = runBlocking {
        ServerConnectionService.clearConnectionLoss()
        val server = TrafficServerFixture(
            webSocketResponse =
                """{"type":"ERROR","errorCode":"INVALID_MESSAGE_FORMAT","message":"Message could not be parsed"}"""
        )
        server.start()
        val client = ServerConnectionClient(httpBaseUrl = server.baseUrl)
        try {
            client.prepareWorld()
            server.releaseWebSocketResponse.complete(Unit)

            val error = assertFailsWith<IllegalStateException> {
                client.connectToField("field-0-0")
            }
            server.receiveJson()

            assertEquals(
                "INVALID_MESSAGE_FORMAT: Message could not be parsed",
                error.message
            )
            assertFalse(client.checkConnectionStatus())
            assertEquals(null, client.getConnectedFieldId())
            assertNull(ServerConnectionService.connectionLossEvent)
        } finally {
            client.close()
            server.stop()
            ServerConnectionService.clearConnectionLoss()
        }
    }

    @Test
    fun suddenServerStopReportsConnectionLossAndKeepsReconnectTarget() = runBlocking {
        ServerConnectionService.clearConnectionLoss()
        val server = TrafficServerFixture()
        server.start()
        val client = ServerConnectionClient(httpBaseUrl = server.baseUrl)

        try {
            client.prepareWorld()
            val connection = async { client.connectToField("field-0-0") }
            server.receiveJson()
            server.releaseWebSocketResponse.complete(Unit)
            assertEquals("field-0-0", connection.await())
            assertTrue(client.checkConnectionStatus())

            server.stop()

            waitUntil("Connection loss was not reported") {
                !client.checkConnectionStatus() &&
                    ServerConnectionService.connectionLossEvent != null
            }

            val event = ServerConnectionService.connectionLossEvent
            assertEquals("world-1", event?.previousWorldId)
            assertEquals("field-0-0", event?.previousFieldId)
            assertEquals("world-1", client.getLastConnectedWorldId())
            assertEquals("field-0-0", client.getLastConnectedFieldId())
            assertNull(client.getConnectedFieldId())
        } finally {
            client.close()
            runCatching { server.stop() }
            ServerConnectionService.clearConnectionLoss()
        }
    }
}
