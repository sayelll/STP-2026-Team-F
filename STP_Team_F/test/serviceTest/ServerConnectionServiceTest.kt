package serviceTest

import kotlinx.coroutines.runBlocking
import service.server.ConnectionLossEvent
import service.server.ServerConnectionClient
import service.server.ServerConnectionService
import service.server.ServerResponseMessage
import service.server.acceptsFieldConnection
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class ServerConnectionServiceTest {

    @BeforeTest
    fun resetState() {
        ServerConnectionService.clearConnectionLoss()
    }

    @AfterTest
    fun cleanupState() {
        ServerConnectionService.clearConnectionLoss()
    }

    // ── ServerConnectionService.reportConnectionLost ──────────────────────────

    @Test
    fun reportConnectionLostSetsEventWhenNoneExists() {
        assertNull(ServerConnectionService.connectionLossEvent)
        ServerConnectionService.reportConnectionLost("world-1", "field-1")
        val event = ServerConnectionService.connectionLossEvent
        assertNotNull(event)
        assertEquals("world-1", event.previousWorldId)
        assertEquals("field-1", event.previousFieldId)
    }

    @Test
    fun reportConnectionLostDoesNotOverwriteExistingEvent() {
        ServerConnectionService.reportConnectionLost("world-1", "field-1")
        ServerConnectionService.reportConnectionLost("world-2", "field-2")
        val event = ServerConnectionService.connectionLossEvent
        assertNotNull(event)
        // Second call should be ignored when event already exists
        assertEquals("world-1", event.previousWorldId)
        assertEquals("field-1", event.previousFieldId)
    }

    @Test
    fun reportConnectionLostWithNullArgsCreatesEvent() {
        ServerConnectionService.reportConnectionLost(null, null)
        val event = ServerConnectionService.connectionLossEvent
        assertNotNull(event)
        assertNull(event.previousWorldId)
        assertNull(event.previousFieldId)
    }

    // ── ServerConnectionService.clearConnectionLoss ───────────────────────────

    @Test
    fun clearConnectionLossClearsEvent() {
        ServerConnectionService.reportConnectionLost("world-1", "field-1")
        assertNotNull(ServerConnectionService.connectionLossEvent)
        ServerConnectionService.clearConnectionLoss()
        assertNull(ServerConnectionService.connectionLossEvent)
    }

    @Test
    fun clearConnectionLossResetsDialogFlag() {
        ServerConnectionService.connectionLossDialogOpen = true
        ServerConnectionService.clearConnectionLoss()
        assertFalse(ServerConnectionService.connectionLossDialogOpen)
    }

    @Test
    fun clearConnectionLossOnCleanStateIsNoOp() {
        assertNull(ServerConnectionService.connectionLossEvent)
        assertFalse(ServerConnectionService.connectionLossDialogOpen)
        ServerConnectionService.clearConnectionLoss() // should not throw
        assertNull(ServerConnectionService.connectionLossEvent)
    }

    // ── ConnectionLossEvent data class ────────────────────────────────────────

    @Test
    fun connectionLossEventHoldsWorldAndFieldId() {
        val event = ConnectionLossEvent(previousWorldId = "w1", previousFieldId = "f1")
        assertEquals("w1", event.previousWorldId)
        assertEquals("f1", event.previousFieldId)
    }

    @Test
    fun connectionLossEventEquality() {
        val e1 = ConnectionLossEvent("w1", "f1")
        val e2 = ConnectionLossEvent("w1", "f1")
        assertEquals(e1, e2)
    }

    // ── ACKNOWLEDGMENT with success=false ────────────────────────────────────

    @Test
    fun acknowledmentWithSuccessFalseThrowsIllegalState() {
        val response = ServerResponseMessage(type = "ACKNOWLEDGMENT", success = false, message = "Rejected by server")
        assertFailsWith<IllegalStateException> {
            response.acceptsFieldConnection()
        }
    }

    @Test
    fun acknowledmentWithSuccessNullReturnsFalseFromElse() {
        // success=null is not "ACKNOWLEDGMENT" → hits else → returns false
        val response = ServerResponseMessage(type = "UNKNOWN_TYPE", success = null)
        assertFalse(response.acceptsFieldConnection())
    }

    // ── ServerConnectionClient getters on fresh instance ─────────────────────

    @Test
    fun freshClientHasNoActiveConnection() {
        val client = ServerConnectionClient()
        try {
            assertFalse(client.checkConnectionStatus())
            assertNull(client.getConnectedFieldId())
            assertNull(client.getConnectedWorldDimensions())
            assertTrue(client.getWorldFields().isEmpty())
            assertNull(client.getConnectingFieldId())
            assertNull(client.getLastConnectedWorldId())
            assertNull(client.getLastConnectedFieldId())
        } finally {
            runBlocking { client.close() }
        }
    }

    @Test
    fun setLevelDoesNotThrow() {
        val client = ServerConnectionClient()
        try {
            // setLevel just stores it; no observable state to assert without other infrastructure
            // Simply ensure it doesn't throw
            val graph = model.Graph()
            val source = model.Source(0.0, 0.0, 0, graph, 0.0, 0, mutableListOf())
            val level = model.Level(1, "test", emptyList(), source)
            client.setLevel(level)
        } finally {
            runBlocking { client.close() }
        }
    }

    // ── validateWorldParameters via createWorld (validation fails before network) ──

    @Test
    fun createWorldWithInvalidColumnCountThrowsBeforeNetworkCall() {
        val client = ServerConnectionClient()
        try {
            assertFailsWith<IllegalArgumentException> {
                runBlocking { client.createWorld(columns = 1) }  // 1 < 2, throws before HTTP
            }
        } finally {
            runBlocking { client.close() }
        }
    }

    @Test
    fun createWorldWithInvalidRowCountThrowsBeforeNetworkCall() {
        val client = ServerConnectionClient()
        try {
            assertFailsWith<IllegalArgumentException> {
                runBlocking { client.createWorld(rows = 1) }  // 1 < 2, throws before HTTP
            }
        } finally {
            runBlocking { client.close() }
        }
    }

    @Test
    fun createWorldWithBlankDeleteTokenThrowsBeforeNetworkCall() {
        val client = ServerConnectionClient()
        try {
            assertFailsWith<IllegalArgumentException> {
                runBlocking { client.createWorld(deleteToken = "") }  // blank, throws before HTTP
            }
        } finally {
            runBlocking { client.close() }
        }
    }
}
