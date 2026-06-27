package serviceTest

import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.JsonElement
import service.server.FieldCoordinate
import service.server.ServerConnectionClient
import service.server.ServerField
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class ServerConnectionClientTest {
    private fun emptyField(
        fieldId: String,
        x: Int,
        y: Int,
        active: Boolean = false
    ): ServerField {
        return ServerField(
            fieldId = fieldId,
            active = active,
            coordinate = FieldCoordinate(x, y),
            parentWorldId = "world-1",
            fieldQuellen = emptyList<JsonElement>(),
            fieldTransitions = emptyList<JsonElement>()
        )
    }

    @Test
    fun selectFieldIdPrefersOriginWhenAvailable() {
        val client = ServerConnectionClient()

        try {
            val fields = listOf(
                emptyField("field-1-1", 1, 1),
                emptyField("field-0-0", 0, 0)
            )

            assertEquals("field-0-0", client.selectFieldId("world-1", fields))
        } finally {
            runBlocking { client.close() }
        }
    }

    @Test
    fun selectFieldIdFallsBackToFirstEmptyField() {
        val client = ServerConnectionClient()

        try {
            val fields = listOf(
                emptyField("field-1-1", 1, 1),
                ServerField(
                    fieldId = "field-0-0",
                    active = true,
                    coordinate = FieldCoordinate(0, 0),
                    parentWorldId = "world-1",
                    fieldQuellen = emptyList(),
                    fieldTransitions = emptyList()
                )
            )

            assertEquals("field-1-1", client.selectFieldId("world-1", fields))
        } finally {
            runBlocking { client.close() }
        }
    }

    @Test
    fun selectFieldIdThrowsWhenNoEmptyFieldExists() {
        val client = ServerConnectionClient()

        try {
            val occupiedField = ServerField(
                fieldId = "field-0-0",
                active = true,
                coordinate = FieldCoordinate(0, 0),
                parentWorldId = "world-1",
                fieldQuellen = emptyList(),
                fieldTransitions = emptyList()
            )

            assertFailsWith<IllegalStateException> {
                client.selectFieldId("world-1", listOf(occupiedField))
            }
        } finally {
            runBlocking { client.close() }
        }
    }
}
