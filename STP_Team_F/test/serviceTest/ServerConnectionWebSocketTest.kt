package serviceTest

import kotlinx.coroutines.async
import kotlinx.coroutines.CompletableDeferred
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

    @Test
    fun transitionAddedLoadsAndPublishesCompleteTransition() = runBlocking {
        ServerConnectionService.clearConnectionLoss()
        val server = TrafficServerFixture(
            webSocketMessagesAfterConnect = listOf(
                """{"type":"TRANSITION_ADDED","fieldId":"field-0-0","transitionNodeId":"transition-1"}"""
            )
        )
        server.start()
        val client = ServerConnectionClient(httpBaseUrl = server.baseUrl)
        val receivedTransition = CompletableDeferred<String>()
        client.setTransitionAddedListener { transition ->
            receivedTransition.complete(transition.nodeId)
        }

        try {
            client.prepareWorld()
            val connection = async { client.connectToField("field-0-0") }
            server.receiveJson()
            server.releaseWebSocketResponse.complete(Unit)
            connection.await()

            assertEquals(
                "transition-1",
                withTimeout(5_000) { receivedTransition.await() }
            )
        } finally {
            client.close()
            server.stop()
            ServerConnectionService.clearConnectionLoss()
        }
    }
}
