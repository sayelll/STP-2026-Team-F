package scenes

import io.ktor.http.HttpStatusCode
import korlibs.korge.scene.SceneContainer
import korlibs.korge.scene.sceneContainer
import korlibs.korge.tests.ViewsForTesting
import korlibs.korge.time.delay
import korlibs.korge.ui.UIButton
import korlibs.korge.view.Container
import korlibs.korge.view.Text
import korlibs.korge.view.View
import korlibs.korge.view.descendantsOfType
import korlibs.time.milliseconds
import service.camera.ProjectionButtonRegistry
import service.server.ServerConnectionClient
import service.server.ServerConnectionService
import testsupport.TrafficServerFixture
import utils.Constants
import utils.Strings
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.test.fail

class OnlineConnectionModeCreate : ViewsForTesting() {

    private fun buttonForLabel(
        label: Text
    ): UIButton? {
        var current: View? = label

        repeat(8) {
            val container =
                current?.parent as? Container
                    ?: return null

            container.children
                .filterIsInstance<UIButton>()
                .singleOrNull()
                ?.let { return it }

            current = container
        }

        return null
    }

    private fun Container.findButtonWithText(
        expectedText: String
    ): UIButton? {
        return descendantsOfType<Text>()
            .firstNotNullOfOrNull { label ->
                if (label.text == expectedText) {
                    buttonForLabel(label)
                } else {
                    null
                }
            }
    }

    private fun Container.findButtonsWithText(
        expectedText: String
    ): List<UIButton> {
        return descendantsOfType<Text>()
            .filter { it.text == expectedText }
            .mapNotNull(::buttonForLabel)
            .distinct()
    }

    private fun Container.findCellButton(
        coordinate: String
    ): UIButton? {
        return descendantsOfType<Text>()
            .firstOrNull { it.text == coordinate }
            ?.let(::buttonForLabel)
    }

    private fun invokeButton(
        button: UIButton
    ) {
        val bounds = button.getGlobalBounds()

        val registeredButton =
            ProjectionButtonRegistry.buttonAt(
                bounds.x + bounds.width / 2.0,
                bounds.y + bounds.height / 2.0
            ) ?: fail(
                "No registered action for button at $bounds"
            )

        registeredButton.action()
    }

    private fun currentTexts(): List<String> {
        return views.stage
            .descendantsOfType<Text>()
            .map { it.text }
            .filter { it.isNotBlank() }
    }

    private suspend fun waitForButton(
        text: String,
        frames: Int = 600
    ): UIButton {
        repeat(frames) {
            views.stage
                .findButtonWithText(text)
                ?.let { return it }

            views.stage.delay(16.milliseconds)
        }

        fail(
            "Button '$text' was not found. " +
                "Visible texts: ${currentTexts().distinct()}"
        )
    }

    private suspend fun waitForButtons(
        text: String,
        amount: Int,
        frames: Int = 600
    ): List<UIButton> {
        repeat(frames) {
            val buttons =
                views.stage.findButtonsWithText(text)

            if (buttons.size >= amount) {
                return buttons
            }

            views.stage.delay(16.milliseconds)
        }

        fail(
            "Expected at least $amount buttons with text '$text'. " +
                "Visible texts: ${currentTexts().distinct()}"
        )
    }

    private suspend fun waitForCellButton(
        coordinate: String,
        frames: Int = 600
    ): UIButton {
        repeat(frames) {
            views.stage
                .findCellButton(coordinate)
                ?.let { return it }

            views.stage.delay(16.milliseconds)
        }

        fail(
            "Selectable matrix cell '$coordinate' was not found. " +
                "Visible texts: ${currentTexts().distinct()}"
        )
    }

    private suspend fun waitForText(
        text: String,
        frames: Int = 600
    ) {
        repeat(frames) {
            if (text in currentTexts()) {
                return
            }

            views.stage.delay(16.milliseconds)
        }

        fail(
            "Text '$text' was not found. " +
                "Visible texts: ${currentTexts().distinct()}"
        )
    }

    private suspend fun waitUntil(
        message: String,
        frames: Int = 600,
        predicate: () -> Boolean
    ) {
        repeat(frames) {
            if (predicate()) {
                return
            }

            views.stage.delay(16.milliseconds)
        }

        fail(message)
    }

    private suspend inline fun <reified T> waitForScene(
        container: SceneContainer,
        frames: Int = 600
    ): T {
        repeat(frames) {
            val scene = container.currentScene as? T

            if (scene != null) {
                return scene
            }

            views.stage.delay(16.milliseconds)
        }

        fail(
            "Scene ${T::class.simpleName} was not reached. " +
                "Current scene: ${container.currentScene}"
        )
    }

    private suspend fun cleanupConnection() {
        val client =
            ServerConnectionService.client

        ServerConnectionService.client = null

        try {
            client?.close()
        } catch (_: Throwable) {
        }

        ServerConnectionService.clearConnectionLoss()
        ProjectionButtonRegistry.clear()
    }

    private suspend fun waitForNoButton(
        text: String,
        frames: Int = 600
    ) {
        repeat(frames) {
            if (
                views.stage.findButtonWithText(text) == null
            ) {
                return
            }

            views.stage.delay(16.milliseconds)
        }

        fail(
            "Button '$text' was still available. " +
                "Visible texts: ${currentTexts().distinct()}"
        )
    }

    private suspend fun waitForNoText(
        text: String,
        frames: Int = 600
    ) {
        repeat(frames) {
            if (text !in currentTexts()) {
                return
            }

            views.stage.delay(16.milliseconds)
        }

        fail(
            "Text '$text' was still visible."
        )
    }

    private fun worldsJson(
        count: Int
    ): String {
        return (1..count).joinToString(
            prefix = "[",
            postfix = "]"
        ) { index ->
            """
        {
          "worldId":"world-$index",
          "columns":2,
          "rows":2,
          "fieldHeight":100,
          "fieldWidth":100
        }
        """.trimIndent()
        }
    }

    private fun allOccupiedFieldsJson(): String {
        return """
            [
              {
                "fieldId":"field-0-0",
                "active":true,
                "coordinate":{"x":0,"y":0},
                "parentWorldId":"world-1",
                "fieldQuellen":[],
                "fieldTransitions":[]
              },
              {
                "fieldId":"field-1-0",
                "active":true,
                "coordinate":{"x":100,"y":0},
                "parentWorldId":"world-1",
                "fieldQuellen":[],
                "fieldTransitions":[]
              },
              {
                "fieldId":"field-0-1",
                "active":true,
                "coordinate":{"x":0,"y":100},
                "parentWorldId":"world-1",
                "fieldQuellen":[],
                "fieldTransitions":[]
              },
              {
                "fieldId":"field-1-1",
                "active":true,
                "coordinate":{"x":100,"y":100},
                "parentWorldId":"world-1",
                "fieldQuellen":[],
                "fieldTransitions":[]
              }
            ]
        """.trimIndent()
    }

    @Test
    fun onlineScenesReturnWithoutRenderingWhenClientIsMissing() =
        viewsTest {
            cleanupConnection()

            val container = sceneContainer()

            container.changeTo {
                OnlineConnectionModeScene()
            }

            waitForScene<OnlineConnectionModeScene>(
                container
            )

            views.stage.delay(32.milliseconds)

            assertFalse(
                Strings.onlineSelectionTitle
                    in currentTexts()
            )

            container.changeTo {
                CreateWorldFieldSelectionScene(
                    "world-without-client"
                )
            }

            waitForScene<CreateWorldFieldSelectionScene>(
                container
            )

            views.stage.delay(32.milliseconds)

            assertFalse(
                Strings.onlineCreatedWorldTitle(
                    "world-without-client"
                ) in currentTexts()
            )

            container.changeTo {
                JoinWorldFieldSelectionScene()
            }

            waitForScene<JoinWorldFieldSelectionScene>(
                container
            )

            views.stage.delay(32.milliseconds)

            assertFalse(
                Strings.onlineJoin in currentTexts()
            )

            assertNull(
                ServerConnectionService.client
            )
        }

    @Test
    fun onlineModeDisplaysControlsAndStepperBoundaries() =
        viewsTest {
            cleanupConnection()

            val client = ServerConnectionClient(
                trustManagerProvider = null
            )

            ServerConnectionService.client = client

            try {
                val container = sceneContainer()

                container.changeTo {
                    OnlineConnectionModeScene()
                }

                waitForScene<OnlineConnectionModeScene>(
                    container
                )

                waitForText(
                    Strings.onlineSelectionTitle
                )

                waitForText(
                    Strings.onlineColumns
                )

                waitForText(
                    Strings.onlineRows
                )

                waitForButton(
                    Strings.onlineJoin
                )

                waitForButton(
                    Strings.onlineCreate
                )

                /*
                 * Two steppers exist:
                 * columns and rows.
                 */
                waitForButtons("-", 2)
                waitForButtons("+", 2)

                assertTrue(
                    currentTexts().count {
                        it == "2"
                    } >= 2
                )

                /*
                 * The lower boundary is 2.
                 */
                waitForButtons("-", 2)
                    .first()
                    .simulateClick()

                views.stage.delay(32.milliseconds)

                assertFalse(
                    "1" in currentTexts()
                )

                /*
                 * Increase the column value from 2 to 10.
                 * Buttons must be located again after every
                 * re-render.
                 */
                repeat(8) {
                    waitForButtons("+", 2)
                        .first()
                        .simulateClick()

                    views.stage.delay(16.milliseconds)
                }

                waitForText("10")

                /*
                 * One more click must not exceed 10.
                 */
                waitForButtons("+", 2)
                    .first()
                    .simulateClick()

                views.stage.delay(32.milliseconds)

                assertTrue(
                    "10" in currentTexts()
                )

                assertFalse(
                    "11" in currentTexts()
                )

                /*
                 * The normal decrease branch must also run.
                 */
                waitForButtons("-", 2)
                    .first()
                    .simulateClick()

                waitForText("9")
            } finally {
                cleanupConnection()
            }
        }

    @Test
    fun createWorldFailureDisplaysErrorPopup() =
        viewsTest {
            cleanupConnection()

            val server = TrafficServerFixture(
                worldStatus = HttpStatusCode.ServiceUnavailable
            )

            server.start()

            val client = ServerConnectionClient(
                httpBaseUrl = server.baseUrl,
                trustManagerProvider = null
            )

            ServerConnectionService.client = client

            try {
                val container = sceneContainer()

                container.changeTo {
                    OnlineConnectionModeScene()
                }

                waitForScene<OnlineConnectionModeScene>(
                    container
                )

                waitForButton(
                    Strings.onlineCreate
                ).simulateClick()

                waitForText(
                    Strings.onlineCreateFailedTitle
                )

                waitForButton(
                    Strings.ok
                )

                assertTrue(
                    container.currentScene
                        is OnlineConnectionModeScene
                )

                /*
                 * Die Anfrage wurde erfolgreich an den Server gesendet,
                 * aber vom Server mit HTTP 503 abgelehnt.
                 */
                val request = assertNotNull(
                    server.lastWorldCreationRequest,
                    "The server should have received the creation request."
                )

                assertEquals(
                    "2",
                    request["columns"]?.toString()
                )

                assertEquals(
                    "2",
                    request["rows"]?.toString()
                )

                /*
                 * Weil die Erstellung fehlgeschlagen ist,
                 * darf der Client keine Welt übernommen haben.
                 */
                assertNull(
                    client.getCurrentWorldId()
                )

                assertNull(
                    client.getConnectedFieldId()
                )
            } finally {
                cleanupConnection()
                server.stop()
            }
        }
    @Test
    fun createWorldSuccessOpensSelectionAndRendersMatrix() =
        viewsTest {
            cleanupConnection()

            val server = TrafficServerFixture()
            server.start()

            val client = ServerConnectionClient(
                httpBaseUrl = server.baseUrl,
                trustManagerProvider = null
            )

            ServerConnectionService.client = client

            try {
                val container = sceneContainer()

                container.changeTo {
                    OnlineConnectionModeScene()
                }

                waitForScene<OnlineConnectionModeScene>(
                    container
                )

                waitForButton(
                    Strings.onlineCreate
                ).simulateClick()

                waitUntil(
                    "World creation request was not received."
                ) {
                    server.lastWorldCreationRequest != null
                }

                waitForScene<CreateWorldFieldSelectionScene>(
                    container
                )

                waitForText(
                    Strings.onlineCreatedWorldTitle(
                        "world-1"
                    )
                )

                waitForText("0,0")
                waitForText("1,0")
                waitForText("0,1")
                waitForText("1,1")

                waitForButton(
                    Strings.onlineContinue
                )

                assertEquals(
                    "2",
                    server.lastWorldCreationRequest
                        ?.get("columns")
                        ?.toString()
                )

                assertEquals(
                    "2",
                    server.lastWorldCreationRequest
                        ?.get("rows")
                        ?.toString()
                )

                assertEquals(
                    "world-1",
                    client.getCurrentWorldId()
                )

                assertNull(
                    client.getConnectedFieldId()
                )

                /*
                 * Change the local field selection.
                 * This executes the matrix callback and
                 * re-renders the selection screen.
                 */
                waitForCellButton(
                    "0,1"
                ).simulateClick()

                waitForText("0,1")

                assertTrue(
                    container.currentScene
                        is CreateWorldFieldSelectionScene
                )
            } finally {
                cleanupConnection()
                server.stop()
            }
        }

    @Test
    fun allOccupiedFieldsRenderDisabledContinueButton() =
        viewsTest {
            cleanupConnection()

            val server = TrafficServerFixture(
                fieldsJson =
                    allOccupiedFieldsJson()
            )

            server.start()

            val client = ServerConnectionClient(
                httpBaseUrl = server.baseUrl,
                trustManagerProvider = null
            )

            try {
                client.prepareCreatedWorld(
                    worldId = "world-1",
                    columns = 2,
                    rows = 2
                )

                ServerConnectionService.client = client

                val container = sceneContainer()

                container.changeTo {
                    CreateWorldFieldSelectionScene(
                        "world-1"
                    )
                }

                waitForScene<CreateWorldFieldSelectionScene>(
                    container
                )

                waitForText(
                    Strings.onlineCreatedWorldTitle(
                        "world-1"
                    )
                )

                waitForText(
                    Strings.onlineContinue
                )

                /*
                 * The visual label exists, but actionButton
                 * creates no UIButton when enabled=false.
                 */
                assertTrue(
                    views.stage
                        .findButtonsWithText(
                            Strings.onlineContinue
                        )
                        .isEmpty()
                )

                assertTrue(
                    views.stage
                        .findCellButton("0,0") == null
                )

                assertNull(
                    client.getConnectedFieldId()
                )
            } finally {
                cleanupConnection()
                server.stop()
            }
        }

    @Test
    fun fieldBecomingOccupiedShowsInlineError() =
        viewsTest {
            cleanupConnection()

            val server = TrafficServerFixture(
                fieldResponsesByWorldId = mapOf(
                    "world-1" to listOf(
                        TrafficServerFixture.DEFAULT_FIELDS_JSON,
                        allOccupiedFieldsJson()
                    )
                )
            )

            server.start()

            val client = ServerConnectionClient(
                httpBaseUrl = server.baseUrl,
                trustManagerProvider = null
            )

            val previousOnlinePlay =
                Constants.onlinePlay

            try {
                Constants.onlinePlay = false

                client.prepareCreatedWorld(
                    worldId = "world-1",
                    columns = 2,
                    rows = 2
                )

                ServerConnectionService.client =
                    client

                val container =
                    sceneContainer()

                container.changeTo {
                    CreateWorldFieldSelectionScene(
                        "world-1"
                    )
                }

                waitForScene<CreateWorldFieldSelectionScene>(
                    container
                )

                val continueButton =
                    waitForButton(
                        Strings.onlineContinue
                    )

                invokeButton(continueButton)

                waitForText(
                    Strings.onlineFieldOccupiedInline
                )

                waitForNoButton(
                    Strings.onlineContinue
                )

                assertTrue(
                    container.currentScene
                        is CreateWorldFieldSelectionScene
                )

                assertFalse(
                    Constants.onlinePlay
                )

                assertNull(
                    client.getConnectedFieldId()
                )
            } finally {
                Constants.onlinePlay =
                    previousOnlinePlay

                cleanupConnection()
                server.stop()
            }
        }
    @Test
    fun rejectedWebSocketConnectionDisplaysPopup() =
        viewsTest {
            cleanupConnection()

            val server =
                TrafficServerFixture(
                    webSocketResponse = """
                    {
                      "type":"ERROR",
                      "errorCode":"FIELD_OCCUPIED",
                      "message":"Selected field is occupied"
                    }
                """.trimIndent()
                )

            server.start()

            val client =
                ServerConnectionClient(
                    httpBaseUrl =
                        server.baseUrl,
                    trustManagerProvider =
                        null
                )

            val previousOnlinePlay =
                Constants.onlinePlay

            try {
                Constants.onlinePlay =
                    false

                client.prepareCreatedWorld(
                    worldId = "world-1",
                    columns = 2,
                    rows = 2
                )

                ServerConnectionService.client =
                    client

                server.releaseWebSocketResponse
                    .complete(Unit)

                val container =
                    sceneContainer()

                container.changeTo {
                    CreateWorldFieldSelectionScene(
                        "world-1"
                    )
                }

                waitForScene<CreateWorldFieldSelectionScene>(
                    container
                )

                invokeButton(
                    waitForButton(
                        Strings.onlineContinue
                    )
                )

                waitForText(
                    Strings.onlineWebSocketFailedTitle
                )

                waitForButton(
                    Strings.ok
                )

                val message =
                    server.receiveJson()

                assertEquals(
                    "\"FIELD_CONNECT\"",
                    message["type"]
                        ?.toString()
                )

                assertEquals(
                    "\"field-0-0\"",
                    message["fieldId"]
                        ?.toString()
                )

                assertFalse(
                    Constants.onlinePlay
                )

                assertNull(
                    client.getConnectedFieldId()
                )

                assertTrue(
                    container.currentScene
                        is CreateWorldFieldSelectionScene
                )
            } finally {
                if (
                    !server.releaseWebSocketResponse
                        .isCompleted
                ) {
                    server.releaseWebSocketResponse
                        .complete(Unit)
                }

                Constants.onlinePlay =
                    previousOnlinePlay

                cleanupConnection()
                server.stop()
            }
        }
    @Test
    fun joinButtonOpensJoinWorldSelectionScene() =
        viewsTest {
            cleanupConnection()

            val server =
                TrafficServerFixture()

            server.start()

            val client =
                ServerConnectionClient(
                    httpBaseUrl =
                        server.baseUrl,
                    trustManagerProvider =
                        null
                )

            ServerConnectionService.client =
                client

            try {
                val container =
                    sceneContainer()

                container.changeTo {
                    OnlineConnectionModeScene()
                }

                waitForScene<OnlineConnectionModeScene>(
                    container
                )

                invokeButton(
                    waitForButton(
                        Strings.onlineJoin
                    )
                )

                waitForScene<JoinWorldFieldSelectionScene>(
                    container
                )

                assertTrue(
                    container.currentScene
                        is JoinWorldFieldSelectionScene
                )
            } finally {
                cleanupConnection()
                server.stop()
            }
        }
    @Test
    fun joinSceneWithoutWorldsShowsEmptyState() =
        viewsTest {
            cleanupConnection()

            val server =
                TrafficServerFixture(
                    worldsJson = "[]"
                )

            server.start()

            val client =
                ServerConnectionClient(
                    httpBaseUrl = server.baseUrl,
                    trustManagerProvider = null
                )

            ServerConnectionService.client =
                client

            try {
                val container =
                    sceneContainer()

                container.changeTo {
                    JoinWorldFieldSelectionScene()
                }

                waitForScene<JoinWorldFieldSelectionScene>(
                    container
                )

                waitForText(
                    Strings.onlineJoin
                )

                waitForText(
                    Strings.onlineNoWorldsAvailable
                )

                assertTrue(
                    views.stage
                        .findButtonsWithText(
                            Strings.onlineContinue
                        )
                        .isEmpty()
                )
            } finally {
                cleanupConnection()
                server.stop()
            }
        }

    @Test
    fun joinSceneSupportsWorldPagination() =
        viewsTest {
            cleanupConnection()

            val server =
                TrafficServerFixture(
                    worldsJson = worldsJson(6)
                )

            server.start()

            val client =
                ServerConnectionClient(
                    httpBaseUrl = server.baseUrl,
                    trustManagerProvider = null
                )

            ServerConnectionService.client =
                client

            try {
                val container =
                    sceneContainer()

                container.changeTo {
                    JoinWorldFieldSelectionScene()
                }

                waitForScene<JoinWorldFieldSelectionScene>(
                    container
                )

                waitForText("world-1")
                waitForText("world-5")
                waitForNoText("world-6")

                waitForButton(
                    Strings.nextPage
                ).simulateClick()

                waitForText("world-6")
                waitForNoText("world-1")

                waitForButton(
                    Strings.previousPage
                ).simulateClick()

                waitForText("world-1")
                waitForText("world-5")
                waitForNoText("world-6")
            } finally {
                cleanupConnection()
                server.stop()
            }
        }

    @Test
    fun failedFieldLoadingDisplaysInlineError() =
        viewsTest {
            cleanupConnection()

            val server =
                TrafficServerFixture(
                    worldsJson = worldsJson(2),
                    fieldResponsesByWorldId = mapOf(
                        "world-1" to listOf(
                            TrafficServerFixture
                                .DEFAULT_FIELDS_JSON
                        ),
                        "world-2" to listOf(
                            "{"
                        )
                    )
                )

            server.start()

            val client =
                ServerConnectionClient(
                    httpBaseUrl = server.baseUrl,
                    trustManagerProvider = null
                )

            ServerConnectionService.client =
                client

            try {
                val container =
                    sceneContainer()

                container.changeTo {
                    JoinWorldFieldSelectionScene()
                }

                waitForScene<JoinWorldFieldSelectionScene>(
                    container
                )

                waitForButton(
                    "world-2"
                ).simulateClick()

                waitForText(
                    Strings.onlineFieldsLoadFailed
                )

                assertTrue(
                    container.currentScene
                        is JoinWorldFieldSelectionScene
                )
            } finally {
                cleanupConnection()
                server.stop()
            }
        }
    @Test
    fun successfulJoinConnectionOpensOverview() =
        viewsTest {
            cleanupConnection()

            val server =
                TrafficServerFixture()

            server.start()

            val client =
                ServerConnectionClient(
                    httpBaseUrl = server.baseUrl,
                    trustManagerProvider = null
                )

            val previousOnlinePlay =
                Constants.onlinePlay

            ServerConnectionService.client =
                client

            try {
                Constants.onlinePlay = false

                val container =
                    sceneContainer()

                container.changeTo {
                    JoinWorldFieldSelectionScene()
                }

                waitForScene<JoinWorldFieldSelectionScene>(
                    container
                )

                waitForButton(
                    Strings.onlineContinue
                ).simulateClick()

                val connectMessage =
                    server.receiveJson()

                assertEquals(
                    "\"FIELD_CONNECT\"",
                    connectMessage["type"]
                        ?.toString()
                )

                assertEquals(
                    "\"field-0-0\"",
                    connectMessage["fieldId"]
                        ?.toString()
                )

                server.releaseWebSocketResponse
                    .complete(Unit)

                waitForScene<LevelOverviewScene>(
                    container,
                    frames = 1200
                )

                assertTrue(
                    Constants.onlinePlay
                )

                assertEquals(
                    "world-1",
                    client.getCurrentWorldId()
                )

                assertEquals(
                    "field-0-0",
                    client.getConnectedFieldId()
                )
            } finally {
                if (
                    !server.releaseWebSocketResponse
                        .isCompleted
                ) {
                    server.releaseWebSocketResponse
                        .complete(Unit)
                }

                Constants.onlinePlay =
                    previousOnlinePlay

                cleanupConnection()
                server.stop()
            }
        }

    @Test
    fun onlineModeSceneShowsJoinAndCreateButtons() =
        viewsTest {
            cleanupConnection()

            val client =
                ServerConnectionClient(
                    trustManagerProvider = null
                )

            ServerConnectionService.client =
                client

            try {
                val container =
                    sceneContainer()

                container.changeTo {
                    OnlineConnectionModeScene()
                }

                waitForScene<OnlineConnectionModeScene>(
                    container
                )

                waitForText(
                    Strings.onlineSelectionTitle
                )

                waitForButton(
                    Strings.onlineJoin
                )

                waitForButton(
                    Strings.onlineCreate
                )

                assertTrue(
                    container.currentScene
                        is OnlineConnectionModeScene
                )
            } finally {
                cleanupConnection()
            }
        }
    @Test
    fun onlineModeSceneShowsBothDimensionControls() =
        viewsTest {
            cleanupConnection()

            val client =
                ServerConnectionClient(
                    trustManagerProvider = null
                )

            ServerConnectionService.client =
                client

            try {
                val container =
                    sceneContainer()

                container.changeTo {
                    OnlineConnectionModeScene()
                }

                waitForScene<OnlineConnectionModeScene>(
                    container
                )

                waitForText(
                    Strings.onlineColumns
                )

                waitForText(
                    Strings.onlineRows
                )

                val minusButtons =
                    waitForButtons(
                        "-",
                        2
                    )

                val plusButtons =
                    waitForButtons(
                        "+",
                        2
                    )

                assertTrue(
                    minusButtons.size >= 2
                )

                assertTrue(
                    plusButtons.size >= 2
                )

                assertTrue(
                    currentTexts().count {
                        it == "2"
                    } >= 2
                )
            } finally {
                cleanupConnection()
            }
        }

    @Test
    fun dimensionStepperChangesValueAndRespectsLowerLimit() =
        viewsTest {
            cleanupConnection()

            val client =
                ServerConnectionClient(
                    trustManagerProvider = null
                )

            ServerConnectionService.client =
                client

            try {
                val container =
                    sceneContainer()

                container.changeTo {
                    OnlineConnectionModeScene()
                }

                waitForScene<OnlineConnectionModeScene>(
                    container
                )

                waitForButtons(
                    "-",
                    2
                ).first().simulateClick()

                views.stage.delay(
                    32.milliseconds
                )

                assertFalse(
                    "1" in currentTexts()
                )

                waitForButtons(
                    "+",
                    2
                ).first().simulateClick()

                waitForText(
                    "3"
                )

                waitForButtons(
                    "-",
                    2
                ).first().simulateClick()

                waitForText(
                    "2"
                )

                assertTrue(
                    container.currentScene
                        is OnlineConnectionModeScene
                )
            } finally {
                cleanupConnection()
            }
        }
}
