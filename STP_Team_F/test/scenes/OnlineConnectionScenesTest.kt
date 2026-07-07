package scenes

import io.ktor.http.HttpStatusCode
import korlibs.korge.scene.sceneContainer
import korlibs.korge.time.delay
import korlibs.time.milliseconds
import kotlinx.coroutines.withTimeout
import kotlinx.serialization.json.jsonPrimitive
import service.server.ServerConnectionClient
import service.server.ServerConnectionService
import testsupport.TrafficServerFixture
import utils.Constants
import utils.Strings
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertSame
import kotlin.test.assertTrue

class OnlineConnectionScenesTest : SceneUiTestBase() {

    private suspend fun cleanConnectionState() {
        val client = ServerConnectionService.client

        try {
            client?.close()
        } catch (_: Throwable) {
            // The test client may never have completed a connection.
        }

        ServerConnectionService.client = null
        ServerConnectionService.clearConnectionLoss()
    }

    @Test
    fun onlineModeReturnsEarlyWithoutClient() = viewsTest {
        cleanConnectionState()

        try {
            val container = sceneContainer()

            container.changeTo {
                OnlineConnectionModeScene()
            }

            waitForScene<OnlineConnectionModeScene>(
                container
            )

            assertFalse(
                Strings.onlineSelectionTitle in currentTexts()
            )

            assertFalse(
                Strings.onlineCreate in currentTexts()
            )

            assertFalse(
                Strings.onlineJoin in currentTexts()
            )
        } finally {
            cleanConnectionState()
        }
    }

    @Test
    fun createAndJoinScenesReturnEarlyWithoutClient() =
        viewsTest {
            cleanConnectionState()

            try {
                val container = sceneContainer()

                container.changeTo {
                    CreateWorldFieldSelectionScene(
                        "missing-client-world"
                    )
                }

                waitForScene<CreateWorldFieldSelectionScene>(
                    container
                )

                assertFalse(
                    Strings.onlineCreatedWorldTitle(
                        "missing-client-world"
                    ) in currentTexts()
                )

                container.changeTo {
                    JoinWorldFieldSelectionScene()
                }

                waitForScene<JoinWorldFieldSelectionScene>(
                    container
                )

                assertFalse(
                    Strings.onlineWorldLabel in currentTexts()
                )
            } finally {
                cleanConnectionState()
            }
        }

    @Test
    fun onlineModeDisplaysCreateJoinAndDimensionControls() =
        viewsTest {
            val server = TrafficServerFixture()
            server.start()

            val client = ServerConnectionClient(
                httpBaseUrl = server.baseUrl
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

                waitForText(Strings.onlineSelectionTitle)
                waitForText(Strings.onlineColumns)
                waitForText(Strings.onlineRows)

                waitForButton(Strings.onlineCreate)
                waitForButton(Strings.onlineJoin)
                waitForButton("+")
                waitForButton("-")

                val texts = currentTexts()

                assertTrue(
                    Strings.onlineSelectionTitle in texts
                )

                assertTrue(Strings.onlineColumns in texts)
                assertTrue(Strings.onlineRows in texts)
                assertTrue(Strings.onlineCreate in texts)
                assertTrue(Strings.onlineJoin in texts)
                assertTrue("2" in texts)
            } finally {
                cleanConnectionState()
                server.stop()
            }
        }

    @Test
    fun createButtonCreatesDefaultTwoByTwoWorld() =
        viewsTest {
            val server = TrafficServerFixture()
            server.start()

            val client = ServerConnectionClient(
                httpBaseUrl = server.baseUrl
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
                    "World creation request was not recorded."
                ) {
                    server.lastWorldCreationRequest != null
                }

                assertEquals(
                    "2",
                    server.lastWorldCreationRequest
                        ?.get("columns")
                        ?.jsonPrimitive
                        ?.content
                )

                assertEquals(
                    "2",
                    server.lastWorldCreationRequest
                        ?.get("rows")
                        ?.jsonPrimitive
                        ?.content
                )

                waitForScene<CreateWorldFieldSelectionScene>(
                    container
                )

                waitForText(
                    Strings.onlineCreatedWorldTitle("world-1")
                )

                waitForButton(Strings.onlineContinue)
            } finally {
                cleanConnectionState()
                server.stop()
            }
        }

    @Test
    fun dimensionStepperChangesColumnsBeforeCreation() =
        viewsTest {
            val server = TrafficServerFixture()
            server.start()

            val client = ServerConnectionClient(
                httpBaseUrl = server.baseUrl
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

                /*
                 * The first plus button belongs to the columns
                 * stepper because columns are rendered first.
                 */
                waitForButton("+").simulateClick()

                waitUntil(
                    "Updated dimension value was not rendered."
                ) {
                    "3" in currentTexts()
                }

                waitForButton(
                    Strings.onlineCreate
                ).simulateClick()

                waitUntil(
                    "World creation request was not recorded."
                ) {
                    server.lastWorldCreationRequest != null
                }

                assertEquals(
                    "3",
                    server.lastWorldCreationRequest
                        ?.get("columns")
                        ?.jsonPrimitive
                        ?.content
                )

                assertEquals(
                    "2",
                    server.lastWorldCreationRequest
                        ?.get("rows")
                        ?.jsonPrimitive
                        ?.content
                )
            } finally {
                cleanConnectionState()
                server.stop()
            }
        }

    @Test
    fun failedWorldCreationDisplaysErrorPopup() =
        viewsTest {
            val server = TrafficServerFixture(
                worldStatus =
                    HttpStatusCode.ServiceUnavailable
            )

            server.start()

            val client = ServerConnectionClient(
                httpBaseUrl = server.baseUrl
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

                waitForButton(Strings.ok)

                assertTrue(
                    container.currentScene
                        is OnlineConnectionModeScene
                )

                assertSame(
                    client,
                    ServerConnectionService.client
                )
            } finally {
                cleanConnectionState()
                server.stop()
            }
        }

    @Test
    fun joinButtonOpensWorldAndFieldSelection() =
        viewsTest {
            val server = TrafficServerFixture()
            server.start()

            val client = ServerConnectionClient(
                httpBaseUrl = server.baseUrl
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
                    Strings.onlineJoin
                ).simulateClick()

                waitForScene<JoinWorldFieldSelectionScene>(
                    container
                )

                waitForText(Strings.onlineWorldLabel)
                waitForButton("world-1")
                waitForButton(Strings.onlineContinue)

                assertFalse(
                    Strings.onlineNoWorldsAvailable
                        in currentTexts()
                )
            } finally {
                cleanConnectionState()
                server.stop()
            }
        }

    @Test
    fun joinSceneDisplaysNoWorldsMessage() = viewsTest {
        val server = TrafficServerFixture(
            worldsJson = "[]"
        )

        server.start()

        val client = ServerConnectionClient(
            httpBaseUrl = server.baseUrl
        )

        ServerConnectionService.client = client

        try {
            val container = sceneContainer()

            container.changeTo {
                JoinWorldFieldSelectionScene()
            }

            waitForScene<JoinWorldFieldSelectionScene>(
                container
            )

            waitForText(
                Strings.onlineNoWorldsAvailable
            )

            assertTrue(
                Strings.onlineNoWorldsAvailable
                    in currentTexts()
            )

            assertFalse(
                Strings.onlineContinue in currentTexts()
            )
        } finally {
            cleanConnectionState()
            server.stop()
        }
    }

    @Test
    fun joinWorldLoadFailureDisplaysPopup() = viewsTest {
        val server = TrafficServerFixture(
            worldStatus =
                HttpStatusCode.ServiceUnavailable
        )

        server.start()

        val client = ServerConnectionClient(
            httpBaseUrl = server.baseUrl
        )

        ServerConnectionService.client = client

        try {
            val container = sceneContainer()

            container.changeTo {
                JoinWorldFieldSelectionScene()
            }

            waitForScene<JoinWorldFieldSelectionScene>(
                container
            )

            waitForText(
                Strings.onlineWorldsLoadFailedTitle
            )

            waitForButton(Strings.ok)

            assertTrue(
                Strings.onlineNoWorldsAvailable
                    in currentTexts()
            )
        } finally {
            cleanConnectionState()
            server.stop()
        }
    }

    @Test
    fun joinSceneCanNavigateBetweenWorldPages() =
        viewsTest {
            val worldsJson = (1..6).joinToString(
                prefix = "[",
                postfix = "]"
            ) { number ->
                """
                {
                    "worldId":"world-$number",
                    "columns":2,
                    "rows":2,
                    "fieldHeight":100,
                    "fieldWidth":100
                }
                """.trimIndent()
            }

            val server = TrafficServerFixture(
                worldsJson = worldsJson
            )

            server.start()

            val client = ServerConnectionClient(
                httpBaseUrl = server.baseUrl
            )

            ServerConnectionService.client = client

            try {
                val container = sceneContainer()

                container.changeTo {
                    JoinWorldFieldSelectionScene()
                }

                waitForScene<JoinWorldFieldSelectionScene>(
                    container
                )

                waitForButton("world-1")

                assertFalse(
                    "world-6" in currentTexts()
                )

                waitForButton(
                    Strings.nextPage
                ).simulateClick()

                waitForButton("world-6")

                assertTrue("world-6" in currentTexts())
                assertFalse("world-1" in currentTexts())

                waitForButton(
                    Strings.previousPage
                ).simulateClick()

                waitForButton("world-1")

                assertTrue("world-1" in currentTexts())
                assertFalse("world-6" in currentTexts())
            } finally {
                cleanConnectionState()
                server.stop()
            }
        }

    @Test
    fun selectingWorldWithInvalidFieldsDisplaysError() =
        viewsTest {
            val worldsJson = """
                [
                  {
                    "worldId":"world-1",
                    "columns":2,
                    "rows":2,
                    "fieldHeight":100,
                    "fieldWidth":100
                  },
                  {
                    "worldId":"world-2",
                    "columns":2,
                    "rows":2,
                    "fieldHeight":100,
                    "fieldWidth":100
                  }
                ]
            """.trimIndent()

            val server = TrafficServerFixture(
                worldsJson = worldsJson,
                fieldResponsesByWorldId = mapOf(
                    "world-1" to listOf(
                        TrafficServerFixture.DEFAULT_FIELDS_JSON
                    ),
                    "world-2" to listOf(
                        "invalid-json"
                    )
                )
            )

            server.start()

            val client = ServerConnectionClient(
                httpBaseUrl = server.baseUrl
            )

            ServerConnectionService.client = client

            try {
                val container = sceneContainer()

                container.changeTo {
                    JoinWorldFieldSelectionScene()
                }

                waitForScene<JoinWorldFieldSelectionScene>(
                    container
                )

                waitForButton("world-2").simulateClick()

                waitForText(
                    Strings.onlineFieldsLoadFailed
                )

                waitForButton(Strings.ok)
            } finally {
                cleanConnectionState()
                server.stop()
            }
        }

    @Test
    fun settingsModeCancelReturnsToRequestedSettingsPage() =
        viewsTest {
            val server = TrafficServerFixture()
            server.start()

            val client = ServerConnectionClient(
                httpBaseUrl = server.baseUrl
            )

            ServerConnectionService.client = client

            try {
                val (graph, level) = createSceneTestData()
                val container = sceneContainer()

                container.changeTo {
                    JoinWorldFieldSelectionScene(
                        mode = JoinFieldSelectionMode.Settings(
                            roadGraph = graph,
                            roadLevel = level,
                            returnPage = 2
                        )
                    )
                }

                waitForScene<JoinWorldFieldSelectionScene>(
                    container
                )

                waitForButton(
                    Strings.onlineCancel
                ).simulateClick()

                val settingsScene =
                    waitForScene<SettingsScene>(container) {
                        it.currentPage == 2
                    }

                assertEquals(
                    2,
                    settingsScene.currentPage
                )
            } finally {
                cleanConnectionState()
                server.stop()
            }
        }

    @Test
    fun occupiedJoinFieldDisplaysInlineWarning() =
        viewsTest {
            val occupiedFields = """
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
                    "active":false,
                    "coordinate":{"x":0,"y":100},
                    "parentWorldId":"world-1",
                    "fieldQuellen":[],
                    "fieldTransitions":[]
                  },
                  {
                    "fieldId":"field-1-1",
                    "active":false,
                    "coordinate":{"x":100,"y":100},
                    "parentWorldId":"world-1",
                    "fieldQuellen":[],
                    "fieldTransitions":[]
                  }
                ]
            """.trimIndent()

            val server = TrafficServerFixture(
                fieldResponsesByWorldId = mapOf(
                    "world-1" to listOf(
                        TrafficServerFixture.DEFAULT_FIELDS_JSON,
                        occupiedFields
                    )
                )
            )

            server.start()

            val client = ServerConnectionClient(
                httpBaseUrl = server.baseUrl
            )

            ServerConnectionService.client = client

            try {
                val container = sceneContainer()

                container.changeTo {
                    JoinWorldFieldSelectionScene()
                }

                waitForScene<JoinWorldFieldSelectionScene>(
                    container
                )

                waitForButton(
                    Strings.onlineContinue
                ).simulateClick()

                waitForText(
                    Strings.onlineFieldOccupiedInline
                )

                assertFalse(
                    client.checkConnectionStatus()
                )

                assertNull(
                    client.getConnectedFieldId()
                )
            } finally {
                cleanConnectionState()
                server.stop()
            }
        }

    @Test
    fun successfulJoinConnectsFieldAndOpensOverview() =
        viewsTest {
            val previousOnlinePlay = Constants.onlinePlay
            val server = TrafficServerFixture()

            server.start()

            val client = ServerConnectionClient(
                httpBaseUrl = server.baseUrl
            )

            ServerConnectionService.client = client

            try {
                Constants.onlinePlay = false

                val container = sceneContainer()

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
                    "FIELD_CONNECT",
                    connectMessage
                        .getValue("type")
                        .jsonPrimitive
                        .content
                )

                assertEquals(
                    "field-0-0",
                    connectMessage
                        .getValue("fieldId")
                        .jsonPrimitive
                        .content
                )

                server.releaseWebSocketResponse.complete(Unit)

                waitForScene<LevelOverviewScene>(
                    container
                )

                assertTrue(Constants.onlinePlay)
                assertTrue(client.checkConnectionStatus())

                assertEquals(
                    "field-0-0",
                    client.getConnectedFieldId()
                )
            } finally {
                cleanConnectionState()
                server.stop()
                Constants.onlinePlay = previousOnlinePlay
            }
        }

    @Test
    fun createdWorldFieldSelectionDisplaysReturnedWorld() =
        viewsTest {
            val server = TrafficServerFixture()
            server.start()

            val client = ServerConnectionClient(
                httpBaseUrl = server.baseUrl
            )

            ServerConnectionService.client = client

            try {
                client.prepareCreatedWorld(
                    worldId = "world-1",
                    columns = 2,
                    rows = 2
                )

                val container = sceneContainer()

                container.changeTo {
                    CreateWorldFieldSelectionScene(
                        worldId = "world-1"
                    )
                }

                waitForScene<CreateWorldFieldSelectionScene>(
                    container
                )

                waitForText(
                    Strings.onlineCreatedWorldTitle("world-1")
                )

                waitForButton(Strings.onlineContinue)

                assertTrue(
                    Strings.onlineCreatedWorldTitle("world-1")
                        in currentTexts()
                )
            } finally {
                cleanConnectionState()
                server.stop()
            }
        }

    @Test
    fun successfulCreatedWorldConnectionOpensOverview() =
        viewsTest {
            val previousOnlinePlay = Constants.onlinePlay
            val server = TrafficServerFixture()

            server.start()

            val client = ServerConnectionClient(
                httpBaseUrl = server.baseUrl
            )

            ServerConnectionService.client = client

            try {
                Constants.onlinePlay = false

                client.prepareCreatedWorld(
                    worldId = "world-1",
                    columns = 2,
                    rows = 2
                )

                val container = sceneContainer()

                container.changeTo {
                    CreateWorldFieldSelectionScene(
                        worldId = "world-1"
                    )
                }

                waitForScene<CreateWorldFieldSelectionScene>(
                    container
                )

                waitForButton(
                    Strings.onlineContinue
                ).simulateClick()

                val connectMessage =
                    server.receiveJson()

                assertEquals(
                    "FIELD_CONNECT",
                    connectMessage
                        .getValue("type")
                        .jsonPrimitive
                        .content
                )

                assertEquals(
                    "field-0-0",
                    connectMessage
                        .getValue("fieldId")
                        .jsonPrimitive
                        .content
                )

                server.releaseWebSocketResponse.complete(Unit)

                waitForScene<LevelOverviewScene>(
                    container
                )

                assertTrue(Constants.onlinePlay)
                assertTrue(client.checkConnectionStatus())
            } finally {
                cleanConnectionState()
                server.stop()
                Constants.onlinePlay = previousOnlinePlay
            }
        }
}
