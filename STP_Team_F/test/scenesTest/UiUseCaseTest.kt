package scenesTest

import io.ktor.http.HttpStatusCode
import korlibs.korge.scene.sceneContainer
import korlibs.korge.scene.SceneContainer
import korlibs.korge.tests.ViewsForTesting
import korlibs.korge.time.delay
import korlibs.korge.ui.UIButton
import korlibs.korge.view.Container
import korlibs.korge.view.Text
import korlibs.korge.view.descendantsOfType
import korlibs.time.milliseconds
import kotlinx.serialization.json.jsonPrimitive
import model.Graph
import model.Level
import model.Source
import scenes.CalibrationExitTarget
import scenes.CharucoCalibrationScene
import scenes.LevelOverviewScene
import scenes.CreateWorldFieldSelectionScene
import scenes.JoinWorldFieldSelectionScene
import scenes.OnlineConnectionModeScene
import scenes.ServerConnectScreen
import scenes.SettingsScene
import service.server.ConnectionLossEvent
import service.server.ServerConnectionClient
import service.server.ServerConnectionService
import testsupport.TrafficServerFixture
import utils.Constants
import utils.Constants.onlinePlay
import utils.Strings
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.test.fail

class UiUseCaseTest : ViewsForTesting() {
    // Returns UIButton with the given string as text
    private fun Container.findButtonWithText(text: String): UIButton? {
        for (label in this.descendantsOfType<Text>()) {
            if (label.text == text) {
                val button = label.parent
                    ?.descendantsOfType<UIButton>()
                    ?.firstOrNull()
                    ?: label.parent
                        ?.parent
                        ?.descendantsOfType<UIButton>()
                        ?.firstOrNull()
                if (button != null) {
                    return button
                }
            }
        }
        return null
    }

    // Checks if a button with a certain text is found in the UI.
    // Has a timeout counter which fails the test after 9,6 seconds. (Acts as an assertion that the button exists)
    private suspend fun waitForButton(container: SceneContainer, text: String, frames: Int = 600): UIButton {
        repeat(frames) {
            views.stage.findButtonWithText(text)?.let { return it }
            views.stage.delay(16.milliseconds)
        }
        val visibleTexts = views.stage.descendantsOfType<Text>()
            .map { it.text }
            .filter { it.isNotBlank() }
            .distinct()
            .joinToString(", ")
        fail("Button '$text' was not found. Visible texts: $visibleTexts")
    }

    private fun Container.findCellButton(coordinate: String): UIButton? {
        val label = descendantsOfType<Text>().firstOrNull { it.text == coordinate } ?: return null
        return label.parent?.descendantsOfType<UIButton>()?.firstOrNull()
    }

    private suspend fun waitForCellButton(coordinate: String, frames: Int = 600): UIButton {
        repeat(frames) {
            views.stage.findCellButton(coordinate)?.let { return it }
            views.stage.delay(16.milliseconds)
        }
        fail("Selectable matrix cell '$coordinate' was not found")
    }

    private suspend fun waitForText(text: String, frames: Int = 600) {
        repeat(frames) {
            if (views.stage.descendantsOfType<Text>().any { it.text == text }) return
            views.stage.delay(16.milliseconds)
        }
        fail("Text '$text' was not found")
    }

    private suspend fun waitForNoText(text: String, frames: Int = 600) {
        repeat(frames) {
            if (views.stage.descendantsOfType<Text>().none { it.text == text }) return
            views.stage.delay(16.milliseconds)
        }
        fail("Text '$text' was still visible")
    }

    private suspend fun waitUntil(
        message: String,
        frames: Int = 600,
        predicate: () -> Boolean
    ) {
        repeat(frames) {
            if (predicate()) return
            views.stage.delay(16.milliseconds)
        }
        fail(message)
    }

    // Checks if a certain scene is rendered.
    // Has a timeout counter which fails the test after 9,6 seconds. (Acts as an assertion that the button exists)
    private suspend inline fun <reified T> waitForScene(
        container: SceneContainer,
        frames: Int = 600,
        noinline predicate: (T) -> Boolean = { true }
    ): T {
        repeat(frames) {
            val scene = container.currentScene as? T
            if (scene != null && predicate(scene)) return scene
            views.stage.delay(16.milliseconds)
        }
        fail("Scene ${T::class.simpleName} was not reached")
    }

    @Test
    fun initialCalibrationContinueOpensConnectionScreenWithoutRunningCalibration() = viewsTest {
        val container = sceneContainer()
        container.changeTo {
            CharucoCalibrationScene(exitTarget = CalibrationExitTarget.SERVER_CONNECT)
        }
        waitForScene<CharucoCalibrationScene>(container)

        waitForButton(container, Strings.runCharucoCalibration)
        waitForButton(container, Strings.charucoCalibrationContinue).simulateClick()

        waitForScene<ServerConnectScreen>(container)
        waitForButton(container, Strings.connect)
        waitForButton(container, Strings.playOffline)
    }

    @Test
    fun settingsCalibrationBackReturnsToSettingsPage() = viewsTest {
        val graph = Graph()
        val level = Level(
            1,
            "Settings Calibration Test",
            emptyList(),
            Source(
                0.0,
                0.0,
                0,
                graph,
                0.0,
                0,
                mutableListOf()
            )
        )

        val container = sceneContainer()
        container.changeTo { SettingsScene(graph, level, 2) }
        waitForScene<SettingsScene>(container)

        waitForButton(container, Strings.openCharucoCalibration).simulateClick()
        waitForScene<CharucoCalibrationScene>(container)

        waitForButton(container, Strings.charucoCalibrationBack).simulateClick()
        waitForScene<SettingsScene>(container) { scene -> scene.currentPage == 2 }
    }

    @Test
    fun simulationCameraIntervalButtonsAdjustWithinLimits() = viewsTest {
        val originalSpeed = Constants.SIMULATION_SPEED
        val graph = Graph()
        val level = Level(
            1,
            "Settings Test",
            emptyList(),
            Source(
                0.0,
                0.0,
                0,
                graph,
                0.0,
                0,
                mutableListOf()
            )
        )

        try {
            val container = sceneContainer()
            container.changeTo { SettingsScene(graph, level, 1) }
            waitForScene<SettingsScene>(container)

            waitForButton(container, "-").simulateClick()
            assertEquals(4, Constants.detectionInterval)

            waitForButton(container, "+").simulateClick()
            assertEquals(5, Constants.detectionInterval)
        } finally {
            Constants.SIMULATION_SPEED = originalSpeed
        }
    }

    @Test
    fun connectionLossPopupAppearsOnOnlineScreen() = viewsTest {
        val previousOnlinePlay = onlinePlay
        try {
            onlinePlay = true
            ServerConnectionService.client = null
            ServerConnectionService.connectionLossDialogOpen = false
            ServerConnectionService.connectionLossEvent = ConnectionLossEvent(
                previousWorldId = "world-1",
                previousFieldId = "field-0-0"
            )

            val container = sceneContainer()
            container.changeTo { LevelOverviewScene(emptyList(), true) }
            waitForScene<LevelOverviewScene>(container)

            waitForText(Strings.serverConnectionLostTitle)
            waitForText(Strings.serverConnectionLostMessage)
            waitForButton(container, Strings.serverConnectionReconnect)
            waitForButton(container, Strings.serverConnectionNewConnection)
            waitForButton(container, Strings.serverConnectionContinueOffline)
        } finally {
            onlinePlay = previousOnlinePlay
            ServerConnectionService.client = null
            ServerConnectionService.clearConnectionLoss()
        }
    }

    @Test
    fun offlineButtonStartsApplicationWithoutServer() = viewsTest {
        val previousOnlinePlay = onlinePlay
        ServerConnectionService.client = null
        try {
            onlinePlay = true
            val container = sceneContainer()
            container.changeTo { ServerConnectScreen() }
            waitForScene<ServerConnectScreen>(container)

            waitForButton(container, Strings.playOffline).simulateClick()
            waitForScene<LevelOverviewScene>(container)

            assertTrue(!onlinePlay)
            assertNull(ServerConnectionService.client)
        } finally {
            onlinePlay = previousOnlinePlay
        }
    }

    @Test
    fun connectButtonChecksHttpAndOpensOnlineModeSelection() = viewsTest {
        val server = TrafficServerFixture()
        server.start()
        ServerConnectionService.client = null

        try {
            val container = sceneContainer()
            container.changeTo {
                ServerConnectScreen {
                    ServerConnectionClient(httpBaseUrl = server.baseUrl)
                }
            }
            waitForScene<ServerConnectScreen>(container)
            waitForButton(container, Strings.connect).simulateClick()

            waitForScene<OnlineConnectionModeScene>(container)
            waitForButton(container, Strings.onlineJoin)
            waitForButton(container, Strings.onlineCreate)
            assertTrue(ServerConnectionService.client?.checkConnectionStatus() == false)
            assertNull(server.lastWorldCreationRequest)
        } finally {
            ServerConnectionService.client?.close()
            ServerConnectionService.client = null
            server.stop()
        }
    }

    @Test
    fun settingsShowsConnectOnlineOfflineAndChangeWorldFieldOnline() = viewsTest {
        val previousOnlinePlay = onlinePlay
        val graph = Graph()
        val level = Level(
            1,
            "Settings Online Button Test",
            emptyList(),
            Source(0.0, 0.0, 0, graph, 0.0, 0, mutableListOf())
        )

        try {
            val container = sceneContainer()
            onlinePlay = false
            ServerConnectionService.client = null
            container.changeTo { SettingsScene(graph, level, 2) }
            waitForScene<SettingsScene>(container)
            waitForButton(container, Strings.settingsConnectOnline)
            waitForNoText(Strings.settingsChangeWorldField)

            onlinePlay = true
            container.changeTo { SettingsScene(graph, level, 2) }
            waitForScene<SettingsScene>(container)
            waitForButton(container, Strings.settingsChangeWorldField)
            waitForNoText(Strings.settingsConnectOnline)
        } finally {
            onlinePlay = previousOnlinePlay
            ServerConnectionService.client = null
        }
    }

    @Test
    fun failedSettingsOnlineConnectKeepsOfflineGameAndClearsTemporaryClient() = viewsTest {
        val previousOnlinePlay = onlinePlay
        val server = TrafficServerFixture(worldStatus = HttpStatusCode.ServiceUnavailable)
        server.start()
        val graph = Graph()
        val level = Level(
            1,
            "Settings Failed Connect Test",
            emptyList(),
            Source(0.0, 0.0, 0, graph, 0.0, 0, mutableListOf())
        )

        try {
            onlinePlay = false
            ServerConnectionService.client = null
            val container = sceneContainer()
            container.changeTo {
                SettingsScene(
                    roadGraph = graph,
                    roadLevel = level,
                    currentPage = 2,
                    serverClientFactory = { ServerConnectionClient(httpBaseUrl = server.baseUrl) }
                )
            }
            waitForScene<SettingsScene>(container)
            waitForButton(container, Strings.settingsConnectOnline).simulateClick()

            waitUntil("Temporary client was not cleared after failed settings connect") {
                ServerConnectionService.client == null
            }
            waitForText(Strings.settingsOnlineConnectFailedTitle)
            waitForButton(container, Strings.retry).simulateClick()

            assertTrue(!onlinePlay)
            assertNull(ServerConnectionService.client)
            assertTrue(container.currentScene is SettingsScene)
        } finally {
            onlinePlay = previousOnlinePlay
            ServerConnectionService.client?.close()
            ServerConnectionService.client = null
            server.stop()
        }
    }

    @Test
    fun offlineSettingsJoinOpensJoinSelectionAndKeepsOfflineUntilFieldConnect() = viewsTest {
        val previousOnlinePlay = onlinePlay
        val server = TrafficServerFixture()
        server.start()
        val graph = Graph()
        val level = Level(
            1,
            "Settings Join Test",
            emptyList(),
            Source(0.0, 0.0, 0, graph, 0.0, 0, mutableListOf())
        )

        try {
            onlinePlay = false
            ServerConnectionService.client = null
            val container = sceneContainer()
            container.changeTo {
                SettingsScene(
                    roadGraph = graph,
                    roadLevel = level,
                    currentPage = 2,
                    serverClientFactory = { ServerConnectionClient(httpBaseUrl = server.baseUrl) }
                )
            }
            waitForScene<SettingsScene>(container)
            waitForButton(container, Strings.settingsConnectOnline).simulateClick()
            waitForScene<OnlineConnectionModeScene>(container)

            waitForButton(container, Strings.onlineJoin).simulateClick()
            waitForScene<JoinWorldFieldSelectionScene>(container)
            assertTrue(!onlinePlay)
            assertNull(ServerConnectionService.client?.getConnectedFieldId())
        } finally {
            onlinePlay = previousOnlinePlay
            ServerConnectionService.client?.close()
            ServerConnectionService.client = null
            server.stop()
        }
    }

    @Test
    fun offlineSettingsCreateOpensCreateFieldSelectionAndKeepsOfflineUntilFieldConnect() = viewsTest {
        val previousOnlinePlay = onlinePlay
        val server = TrafficServerFixture()
        server.start()
        val graph = Graph()
        val level = Level(
            1,
            "Settings Create Test",
            emptyList(),
            Source(0.0, 0.0, 0, graph, 0.0, 0, mutableListOf())
        )

        try {
            onlinePlay = false
            ServerConnectionService.client = null
            val container = sceneContainer()
            container.changeTo {
                SettingsScene(
                    roadGraph = graph,
                    roadLevel = level,
                    currentPage = 2,
                    serverClientFactory = { ServerConnectionClient(httpBaseUrl = server.baseUrl) }
                )
            }
            waitForScene<SettingsScene>(container)
            waitForButton(container, Strings.settingsConnectOnline).simulateClick()
            waitForScene<OnlineConnectionModeScene>(container)

            waitForButton(container, Strings.onlineCreate).simulateClick()
            waitForScene<CreateWorldFieldSelectionScene>(container)
            waitForButton(container, Strings.onlineCancel)
            waitForButton(container, Strings.onlineContinue)
            assertTrue(!onlinePlay)
            assertEquals("world-1", ServerConnectionService.client?.getCurrentWorldId())
            assertNull(ServerConnectionService.client?.getConnectedFieldId())
        } finally {
            onlinePlay = previousOnlinePlay
            ServerConnectionService.client?.close()
            ServerConnectionService.client = null
            server.stop()
        }
    }

    @Test
    fun createButtonPostsWorldWithConfiguredDimensions() = viewsTest {
        val server = TrafficServerFixture()
        server.start()
        val client = ServerConnectionClient(httpBaseUrl = server.baseUrl)
        ServerConnectionService.client = client

        try {
            val container = sceneContainer()
            container.changeTo { OnlineConnectionModeScene() }
            waitForScene<OnlineConnectionModeScene>(container)

            waitForButton(container, Strings.onlineCreate).simulateClick()

            waitUntil("World creation request was not recorded") {
                server.lastWorldCreationRequest != null
            }
            assertEquals("2", server.lastWorldCreationRequest?.get("columns")?.jsonPrimitive?.content)
            assertEquals("2", server.lastWorldCreationRequest?.get("rows")?.jsonPrimitive?.content)
        } finally {
            client.close()
            ServerConnectionService.client = null
            server.stop()
        }
    }

    @Test
    fun createFieldSelectionShowsReturnedWorldId() = viewsTest {
        val server = TrafficServerFixture()
        server.start()
        val client = ServerConnectionClient(httpBaseUrl = server.baseUrl)
        ServerConnectionService.client = client

        try {
            client.prepareCreatedWorld("world-1", 2, 2)
            val container = sceneContainer()
            container.changeTo { CreateWorldFieldSelectionScene("world-1") }

            waitForScene<CreateWorldFieldSelectionScene>(container)
            waitForText(Strings.onlineCreatedWorldTitle("world-1"))
            waitForText(Strings.onlineContinue)
        } finally {
            client.close()
            ServerConnectionService.client = null
            server.stop()
        }
    }

    @Test
    fun failedServerPreparationKeepsConnectionScreenUsable() = viewsTest {
        val server = TrafficServerFixture(worldStatus = HttpStatusCode.ServiceUnavailable)
        server.start()
        var factoryCalled = false
        ServerConnectionService.client = null

        try {
            val container = sceneContainer()
            container.changeTo {
                ServerConnectScreen {
                    factoryCalled = true
                    ServerConnectionClient(httpBaseUrl = server.baseUrl)
                }
            }
            waitForScene<ServerConnectScreen>(container)
            waitForButton(container, Strings.connect).simulateClick()

            waitUntil("Failed server preparation did not finish") {
                factoryCalled && ServerConnectionService.client == null
            }

            waitForText(Strings.serverOnlineConnectFailedTitle)
            assertTrue(factoryCalled)
            assertNull(ServerConnectionService.client)
            assertTrue(container.currentScene is ServerConnectScreen)
        } finally {
            ServerConnectionService.client?.close()
            ServerConnectionService.client = null
            server.stop()
        }
    }
}
