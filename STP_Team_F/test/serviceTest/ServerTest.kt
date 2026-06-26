package serviceTest

import io.ktor.http.HttpStatusCode
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import service.server.ServerClient
import kotlin.test.Test
import kotlin.test.assertFailsWith
import kotlin.test.assertEquals
import kotlin.test.assertTrue

@Serializable
private data class WorldBody(
    val worldId: String,
    val columns: Int,
    val rows: Int,
    val fieldHeight: Int,
    val fieldWidth: Int
)

class ServerTest {
    private val json = Json {
        ignoreUnknownKeys = true
    }

    @Test
    fun serverConnectionTest() = runBlocking {
        val client = ServerClient()

        try {
            val status = client.checkConnectionStatus()
            assertEquals(HttpStatusCode.OK, status)
        } finally {
            client.close()
        }
    }

    @Test
    fun validWorldsTest() = runBlocking {
        val client = ServerClient()

        try {
            val worldsBody = client.getWorlds()
            assertTrue(
                worldsBody.trimStart().startsWith("["),
                "Expected getWorlds() to return a JSON array, got: $worldsBody"
            )
            val worlds = json.decodeFromString<List<WorldBody>>(worldsBody)

            assertTrue(worlds.isNotEmpty(), "Expected at least one world in the response")
            assertTrue(
                worlds.all { world ->
                    world.worldId.isNotBlank() &&
                        world.columns > 0 &&
                        world.rows > 0 &&
                        world.fieldHeight > 0 &&
                        world.fieldWidth > 0
                },
                "Expected each world entry to contain valid dimensions and a non-blank id"
            )
        } finally {
            client.close()
        }
    }

    @Test
    fun serverConnectionClosesTest() {
        val client = ServerClient()

        client.close()

        assertFailsWith<IllegalStateException> {
            runBlocking {
                client.checkConnectionStatus()
            }
        }
    }
}
