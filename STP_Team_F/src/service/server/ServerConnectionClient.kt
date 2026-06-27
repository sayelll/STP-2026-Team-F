package service.server

import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.engine.cio.CIO
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.plugins.websocket.DefaultClientWebSocketSession
import io.ktor.client.plugins.websocket.WebSockets
import io.ktor.client.plugins.websocket.webSocketSession
import io.ktor.client.request.get
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.http.ContentType
import io.ktor.http.contentType
import io.ktor.http.isSuccess
import io.ktor.serialization.kotlinx.json.json
import io.ktor.websocket.CloseReason
import io.ktor.websocket.Frame
import io.ktor.websocket.close
import io.ktor.websocket.readText
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.cancel
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.channels.consumeEach
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeout
import kotlinx.serialization.encodeToString
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import utils.Constants.baseUrl
import kotlin.time.Duration.Companion.milliseconds

@Serializable
data class FieldCoordinate(
    val x: Int,
    val y: Int
)

@Serializable
data class WorldCreationRequest(
    val columns: Int,
    val rows: Int,
    val fieldHeight: Int,
    val fieldWidth: Int,
    val deleteToken: String
)

@Serializable
data class WorldCreationResponse(
    val worldId: String
)

@Serializable
data class ServerField(
    val fieldId: String,
    val active: Boolean,
    val coordinate: FieldCoordinate,
    val parentWorldId: String,
    val fieldQuellen: List<JsonElement> = emptyList(),
    val fieldTransitions: List<JsonElement> = emptyList()
)

@Serializable
private data class FieldConnectMessage(
    val type: String = "FIELD_CONNECT",
    val fieldId: String
)

@Serializable
private data class FieldDisconnectMessage(
    val type: String = "FIELD_DISCONNECT",
    val fieldId: String
)

class ServerConnectionClient(
    private val httpBaseUrl: String = baseUrl,
    private val defaultColumns: Int = 2,
    private val defaultRows: Int = 2,
    private val defaultFieldHeight: Int = 100,
    private val defaultFieldWidth: Int = 100,
    private val defaultDeleteToken: String = "team-f-token",
    private val defaultPreferredCoordinate: FieldCoordinate = FieldCoordinate(0, 0)
) {
    private val json = Json {
        ignoreUnknownKeys = true
    }

    private val client = HttpClient(CIO) {
        install(ContentNegotiation) {
            json(this@ServerConnectionClient.json)
        }
        install(WebSockets) {
            pingInterval = 20_000
        }
    }

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private var websocketSession: DefaultClientWebSocketSession? = null
    private var incomingJob: Job? = null
    private var currentWorldId: String? = null
    private var currentFieldId: String? = null
    private var connectionOpen = false
    private var closed = false

    /**
     * Runs POST /worlds, which creates a new world of a given size
     *
     * Input:
     * * [columns], [rows]: Int - decides the size of the matrix of fields that make up a world
     * * [fieldHeight], [fieldWidth]: Int - decides the size of a single field (= table)
     * * [deleteToken]: String - needs to be provided for the creation to allow later deletion of the world
     *
     * Output:
     * * worldID: String - the server assigns the newly created world an ID that can be used to identify it
     */
    suspend fun createWorld(
        columns: Int = defaultColumns,
        rows: Int = defaultRows,
        fieldHeight: Int = defaultFieldHeight,
        fieldWidth: Int = defaultFieldWidth,
        deleteToken: String = defaultDeleteToken
    ): String {
        validateWorldParameters(columns, rows, fieldHeight, fieldWidth, deleteToken)

        val response = client.post("$httpBaseUrl/worlds") {
            contentType(ContentType.Application.Json)
            setBody(
                WorldCreationRequest(
                    columns = columns,
                    rows = rows,
                    fieldHeight = fieldHeight,
                    fieldWidth = fieldWidth,
                    deleteToken = deleteToken
                )
            )
        }

        if (!response.status.isSuccess()) {
            throw IllegalStateException("Server rejected world creation with ${response.status}")
        }

        return response.body<WorldCreationResponse>().worldId
    }

    /**
     * Runs GET /worlds/{worldId}/fields, which returns a list of all fields in a given world
     *
     * Input: [worldId]: String - identifier created by the server upon creating a world
     *
     * Output: List of all fields, which include the following parameters
     * * fieldId: String - identifier automatically assigned by the server
     * * active: Bool - activity status of the field
     * * coordinate: Object - x and y value of the field in the world (startpoint 0,0 at the bottom left)
     *     * x: Int
     *     * y: Int
     * * parentWorldId: String - worldId of the world the field is a part of
     * * fieldQuellen: List - list of all sources registered to that field
     *     * Object
     *         * fieldId: String
     *         * nodeId: String
     *         * coordinate: Object
     *         * spawnInterval: Double >= 0.1
     * * fieldTransitions: List - list of all transitions registered to that field
     *     * Object
     *         * nodeId: String
     *         * fromFieldId: String
     *         * toFieldId: String
     *         * coordinate: Object
     *         * biDirectionalWay: Bool
     *         * level: Int
     */
    suspend fun loadWorldFields(worldId: String): List<ServerField> {
        require(worldId.isNotBlank()) { "worldId must not be blank" }

        val response = client.get("$httpBaseUrl/worlds/$worldId/fields")
        if (!response.status.isSuccess()) {
            throw IllegalStateException("Server rejected field lookup for $worldId with ${response.status}")
        }

        return response.body()
    }

    /**
     * Selects a fitting field to project our table onto, using the following criteria
     * * the field is inactive (active == false)
     * * the fields source and transition lists are empty
     * From these fields [preferredCoordinate] is chosen, if possible. Otherwise, the first available is chosen instead
     *
     * Input:
     * * [worldId]: String - identifier created by the server upon creating a world
     * * [fields]: List - list of all fields that are to be considered, usually gained from world creation directly
     * * [preferredCoordinate]: [FieldCoordinate] - position that is chosen if valid and available
     *
     * Output: fieldId: String - returns the chosen ID, which adheres to all the defined criteria
     */
    fun selectFieldId(
        worldId: String,
        fields: List<ServerField>,
        preferredCoordinate: FieldCoordinate = defaultPreferredCoordinate
    ): String {
        val availableFields = fields.filter { field ->
            !field.active && field.fieldQuellen.isEmpty() && field.fieldTransitions.isEmpty()
        }

        val selectedField = availableFields.firstOrNull { field ->
            field.coordinate == preferredCoordinate
        } ?: availableFields.firstOrNull()
            ?: throw IllegalStateException(
                "No empty field available in world $worldId for coordinate ${preferredCoordinate.x},${preferredCoordinate.y}"
            )

        return selectedField.fieldId
    }

    /**
     * Connects to the server through the following steps
     * * create new world
     * * select field within the newly created world
     * * send FIELD_CONNECT to create a connection
     * * open a coroutine to consume incoming frames
     *
     * If the connection fails, it is closed and the cause is thrown
     *
     * Input:
     * * [columns], [rows]: Int - decides the size of the matrix of fields that make up a world
     * * [fieldHeight], [fieldWidth]: Int - decides the size of a single field (= table)
     * * [deleteToken]: String - needs to be provided for the creation to allow later deletion of the world
     * * [preferredCoordinate]: [FieldCoordinate] - position that is chosen if valid and available
     *
     * Output: fieldId: String - returns the ID of the field inside the newly created world that this table is assigned to
     */
    suspend fun connect(
        columns: Int = defaultColumns,
        rows: Int = defaultRows,
        fieldHeight: Int = defaultFieldHeight,
        fieldWidth: Int = defaultFieldWidth,
        deleteToken: String = defaultDeleteToken,
        preferredCoordinate: FieldCoordinate = defaultPreferredCoordinate
    ): String {
        check(!closed) { "ServerConnectionClient has already been closed." }

        val worldId = createWorld(columns, rows, fieldHeight, fieldWidth, deleteToken)
        val fieldId = selectFieldId(
            worldId = worldId,
            fields = loadWorldFields(worldId),
            preferredCoordinate = preferredCoordinate
        )

        val session = client.webSocketSession(urlString = websocketUrl("/ws/fields"))
        websocketSession = session
        currentWorldId = worldId
        currentFieldId = fieldId

        try {
            session.send(Frame.Text(json.encodeToString(FieldConnectMessage(fieldId = fieldId))))
            awaitAcknowledgment(session, fieldId)
            connectionOpen = true
            incomingJob = scope.launch {
                try {
                    session.incoming.consumeEach { }
                } finally {
                    connectionOpen = false
                }
            }
            return fieldId
        } catch (cause: Throwable) {
            close()
            throw cause
        }
    }

    /**
     * Returns the status of the server connection
     *
     * Input: None
     *
     * Output: connectionOpen: Bool - status of the connection (true => connection is active)
     */
    fun checkConnectionStatus(): Boolean {
        return connectionOpen
    }

    /**
     * Returns the current fieldId
     *
     * Input: None
     *
     * Output: currentFieldId: String - ID of the field this table is currently assigned to
     */
    fun getConnectedFieldId(): String? = currentFieldId

    /**
     * Closes the server connection if it is currently open by sending a FIELD_DISCONNECT
     *
     * Input: None
     *
     * Output: None
     */
    suspend fun close() {
        if (closed) return

        val session = websocketSession
        val fieldId = currentFieldId

        if (session != null) {
            if (fieldId != null) {
                runCatching {
                    session.send(Frame.Text(json.encodeToString(FieldDisconnectMessage(fieldId = fieldId))))
                }
            }

            runCatching {
                session.close(CloseReason(CloseReason.Codes.NORMAL, "FIELD_DISCONNECT"))
            }
        }

        runCatching {
            incomingJob?.cancelAndJoin()
        }
        incomingJob = null
        websocketSession = null
        currentWorldId = null
        currentFieldId = null
        connectionOpen = false
        runCatching { client.close() }
        scope.cancel()
        closed = true
    }

    private fun websocketUrl(path: String): String {
        val normalizedBaseUrl = httpBaseUrl.trimEnd('/')
        return when {
            normalizedBaseUrl.startsWith("https://") ->
                normalizedBaseUrl.replaceFirst("https://", "wss://") + path

            normalizedBaseUrl.startsWith("http://") ->
                normalizedBaseUrl.replaceFirst("http://", "ws://") + path

            else -> "wss://$normalizedBaseUrl$path"
        }
    }

    private suspend fun awaitAcknowledgment(
        session: DefaultClientWebSocketSession,
        fieldId: String
    ) {
        try {
            withTimeout(10_000.milliseconds) {
                while (true) {
                    when (val frame = session.incoming.receive()) {
                        is Frame.Text -> {
                            if (frame.readText().contains("ACKNOWLEDGMENT", ignoreCase = true)) {
                                return@withTimeout
                            }
                        }

                        is Frame.Close -> {
                            throw IllegalStateException(
                                "Server closed the websocket before acknowledging field $fieldId"
                            )
                        }

                        else -> Unit
                    }
                }
            }
        } catch (cause: TimeoutCancellationException) {
            throw IllegalStateException("Timed out waiting for ACKNOWLEDGMENT for field $fieldId", cause)
        }
    }

    private fun validateWorldParameters(
        columns: Int,
        rows: Int,
        fieldHeight: Int,
        fieldWidth: Int,
        deleteToken: String
    ) {
        require(columns in 2..10) { "columns must be between 2 and 10" }
        require(rows in 2..10) { "rows must be between 2 and 10" }
        require(fieldHeight in 10..200) { "fieldHeight must be between 10 and 200" }
        require(fieldWidth in 10..200) { "fieldWidth must be between 10 and 200" }
        require(deleteToken.isNotBlank()) { "deleteToken must not be blank" }
    }
}
