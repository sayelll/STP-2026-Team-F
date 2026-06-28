package serviceTest

import kotlinx.coroutines.async
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.jsonPrimitive
import service.server.ServerConnectionClient
import testsupport.TrafficServerFixture
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class ServerConnectionWebSocketTest {
    @Test
    fun connectionOpensOnlyAfterAcknowledgmentAndDisconnectContainsRequiredFields() = runBlocking {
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
        } finally {
            client.close()
            server.stop()
        }
    }

    @Test
    fun invalidMessageFormatKeepsConnectionClosed() = runBlocking {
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
        } finally {
            client.close()
            server.stop()
        }
    }
}
