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
    fun freeMatrixFieldConnectsAndOccupiedFieldIsNotSelectable() = viewsTest {
        val server = TrafficServerFixture()
        server.start()
        val client = ServerConnectionClient(httpBaseUrl = server.baseUrl)
        ServerConnectionService.client = client
        val graph = Graph()
        val level = Level(
            1,
            "Server Matrix Test",
            emptyList(),
            Source(0.0, 0.0, 0, graph, 0.0, 0, mutableListOf())
        )

        try {
            client.prepareWorld()
            val container = sceneContainer()
            container.changeTo { SettingsScene(graph, level, 2) }
            waitForScene<SettingsScene>(container)

            waitForText("1,0")
            assertNull(views.stage.findCellButton("1,0"), "Occupied field must not have a button")

            server.releaseWebSocketResponse.complete(Unit)
            waitForCellButton("0,0").simulateClick()
            waitUntil("Field connection did not become active") { client.checkConnectionStatus() }

            val connectJson = server.receiveJson()
            assertEquals("FIELD_CONNECT", connectJson.getValue("type").jsonPrimitive.content)
            assertEquals("field-0-0", connectJson.getValue("fieldId").jsonPrimitive.content)

            assertTrue(client.checkConnectionStatus())
            assertEquals("field-0-0", client.getConnectedFieldId())
        } finally {
            client.close()
            ServerConnectionService.client = null
            server.stop()
        }
    }

    @Test
    fun occupiedTableServerErrorShowsVisibleDialog() = viewsTest {
        val server = TrafficServerFixture(
            webSocketResponse =
                """{"type":"ERROR","errorCode":"FIELD_REGISTRATION_FAILED","message":"Field is already active"}"""
        )
        server.start()
        val client = ServerConnectionClient(httpBaseUrl = server.baseUrl)
        ServerConnectionService.client = client
        val graph = Graph()
        val level = Level(
            1,
            "Occupied Table Dialog Test",
            emptyList(),
            Source(0.0, 0.0, 0, graph, 0.0, 0, mutableListOf())
        )

        try {
            client.prepareWorld()
            val container = sceneContainer()
            container.changeTo { SettingsScene(graph, level, 2) }
            waitForScene<SettingsScene>(container)

            server.releaseWebSocketResponse.complete(Unit)
            waitForCellButton("0,0").simulateClick()

            waitForText(Strings.tableOccupiedError)
            assertTrue(!client.checkConnectionStatus())

            waitForButton(container, Strings.close).simulateClick()
            waitUntil("Occupied table dialog did not close") {
                views.stage.descendantsOfType<Text>().none { it.text == Strings.tableOccupiedError }
            }
        } finally {
            client.close()
            ServerConnectionService.client = null
            server.stop()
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

            assertTrue(factoryCalled)
            assertNull(ServerConnectionService.client)
            assertTrue(container.currentScene is ServerConnectScreen)
        } finally {
            ServerConnectionService.client?.close()
            ServerConnectionService.client = null
            server.stop()
        }
    }

    @Test
    fun successfulServerConnectionNavigatesToLevelOverview() = viewsTest {
        val server = TrafficServerFixture()
        server.start()
        val previousOnlinePlay = onlinePlay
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

            waitForScene<LevelOverviewScene>(container)
            assertTrue(onlinePlay)
        } finally {
            onlinePlay = previousOnlinePlay
            ServerConnectionService.client?.close()
            ServerConnectionService.client = null
            server.stop()
        }
    }

    @Test
    fun connectionLossOverlayClickContinueOfflineClosesOverlayAndSetsOffline() = viewsTest {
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
            waitForButton(container, Strings.serverConnectionContinueOffline).simulateClick()
            views.stage.delay(64.milliseconds)

            assertTrue(!onlinePlay)
            assertTrue(!ServerConnectionService.connectionLossDialogOpen)
        } finally {
            onlinePlay = previousOnlinePlay
            ServerConnectionService.client = null
            ServerConnectionService.clearConnectionLoss()
        }
    }

    @Test
    fun connectionLossOverlayReconnectWithNullClientShowsReconnectFailedMessage() = viewsTest {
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
            waitForButton(container, Strings.serverConnectionReconnect).simulateClick()
            views.stage.delay(64.milliseconds)

            waitForText(Strings.serverConnectionReconnectFailed)
        } finally {
            onlinePlay = previousOnlinePlay
            ServerConnectionService.client = null
            ServerConnectionService.clearConnectionLoss()
        }
    }

    @Test
    fun connectionLossOverlayReconnectWithNonNullFailingClientShowsReconnectFailedMessage() = viewsTest {
        val previousOnlinePlay = onlinePlay
        val client = ServerConnectionClient(httpBaseUrl = "http://127.0.0.1:1")
        try {
            onlinePlay = true
            ServerConnectionService.client = client
            ServerConnectionService.connectionLossDialogOpen = false
            ServerConnectionService.connectionLossEvent = ConnectionLossEvent(
                previousWorldId = "world-1",
                previousFieldId = "field-0-0"
            )

            val container = sceneContainer()
            container.changeTo { LevelOverviewScene(emptyList(), true) }
            waitForScene<LevelOverviewScene>(container)

            waitForText(Strings.serverConnectionLostTitle)
            waitForButton(container, Strings.serverConnectionReconnect).simulateClick()
            views.stage.delay(64.milliseconds)

            waitForText(Strings.serverConnectionReconnectFailed)
        } finally {
            onlinePlay = previousOnlinePlay
            runCatching { client.close() }
            ServerConnectionService.client = null
            ServerConnectionService.clearConnectionLoss()
        }
    }
}
