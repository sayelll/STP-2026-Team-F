package scenesTest

import korlibs.korge.scene.sceneContainer
import korlibs.korge.scene.SceneContainer
import korlibs.korge.tests.ViewsForTesting
import korlibs.korge.time.delay
import korlibs.korge.ui.UIButton
import korlibs.korge.view.Container
import korlibs.korge.view.Text
import korlibs.korge.view.descendantsOfType
import korlibs.time.milliseconds
import model.Graph
import model.Level
import model.Sink
import model.Source
import model.VehicleType
import scenes.LevelOverviewScene
import scenes.LevelSavedNotificationScene
import scenes.RoadViewScene
import scenes.SettingsScene
import service.LevelJsonStore
import utils.Constants
import utils.Strings
import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.fail

class UiUseCaseTest : ViewsForTesting() {
    val levelNr = 0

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
        fail("Button '$text' was not found")
    }

    private fun Container.findButtonInRow(rowText: String, buttonText: String): UIButton? {
        val row = descendantsOfType<Text>()
            .firstOrNull { it.text == rowText }
            ?.parent
            ?: return null
        return row.findButtonWithText(buttonText)
    }

    private suspend fun waitForButtonInRow(rowText: String, buttonText: String, frames: Int = 600): UIButton {
        repeat(frames) {
            views.stage.findButtonInRow(rowText, buttonText)?.let { return it }
            views.stage.delay(16.milliseconds)
        }
        fail("Button '$buttonText' was not found in row '$rowText'")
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

    private fun RoadViewScene.extractLevel(): Level {
        val levelField = this.javaClass.declaredFields.firstOrNull { Level::class.java.isAssignableFrom(it.type) }
            ?: error("RoadViewScene level field was not found")
        levelField.isAccessible = true
        return levelField.get(this) as? Level
            ?: error("RoadViewScene level field was null")
    }

    @Test
    fun simulationSpeedButtonsAdjustWithinLimits() = viewsTest {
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
            Constants.SIMULATION_SPEED = Constants.MIN_SIMULATION_SPEED
            val container = sceneContainer()
            container.changeTo { SettingsScene(graph, level) }
            waitForScene<SettingsScene>(container)
            waitForButton(container, Strings.nextPage).simulateClick()
            waitForScene<SettingsScene>(container) { it.currentPage == 1 }

            waitForButtonInRow(Strings.simulationSpeed, "-").simulateClick()
            assertEquals(Constants.MIN_SIMULATION_SPEED, Constants.SIMULATION_SPEED)

            waitForButtonInRow(Strings.simulationSpeed, "+").simulateClick()
            assertEquals(Constants.MIN_SIMULATION_SPEED + 1, Constants.SIMULATION_SPEED)

            Constants.SIMULATION_SPEED = Constants.MAX_SIMULATION_SPEED
            waitForButtonInRow(Strings.simulationSpeed, "+").simulateClick()
            assertEquals(Constants.MAX_SIMULATION_SPEED, Constants.SIMULATION_SPEED)

            waitForButtonInRow(Strings.simulationSpeed, "-").simulateClick()
            assertEquals(Constants.MAX_SIMULATION_SPEED - 1, Constants.SIMULATION_SPEED)
        } finally {
            Constants.SIMULATION_SPEED = originalSpeed
        }
    }

    @Test
    // 1. A level is selected in the level overview
    // 2. The level is saved
    // 3. The saved level is opened from the saved levels overview
    // The saved entry should match the original level metadata
    fun saveLoadTest() = viewsTest {
        val saveFile = File("build/tmp/ui-save-load-test.json")
        saveFile.parentFile?.mkdirs()
        saveFile.delete()
        val originalSavedLevels = Constants.savedLevels
        Constants.savedLevels = LevelJsonStore(saveFile.path)

        try {
            val container = sceneContainer()
            val levels = List(10) {
                Level(
                    it,
                    "This is Level $it",
                    listOf(Sink(10.0, 10.0, 0, "red", 5, Graph())),
                    Source(
                        100.0, 100.0, 0, Graph(), 0.0, 10,
                        vehicleSpawnQueue = mutableListOf<VehicleType>()
                    )
                )
            }
            container.changeTo { LevelOverviewScene(levels, true) }

            // 1. A level is selected in the level overview
            waitForScene<LevelOverviewScene>(container) { it.isLevelView }
            waitForButton(container, Strings.levelLabel(levelNr)).simulateClick()

            // 2. The level is saved
            val roadViewScene = waitForScene<RoadViewScene>(container)
            val roadViewLevel = roadViewScene.extractLevel()
            Constants.savedLevels.saveLevel(roadViewLevel)
            container.changeTo { LevelSavedNotificationScene() }
            waitForScene<LevelSavedNotificationScene>(container)

            // 3. The level (now in 'saved levels') is selected
            waitForButton(container, Strings.backToSavedLevels).simulateClick()
            val savedLevelOverview = waitForScene<LevelOverviewScene>(container) { !it.isLevelView }

            assertEquals(roadViewLevel.getId(), savedLevelOverview.levelList[levelNr].getId())
            assertEquals(roadViewLevel.getDescription(), savedLevelOverview.levelList[levelNr].getDescription())

            waitForButton(container, Strings.levelLabel(levelNr)).simulateClick()
            waitForScene<RoadViewScene>(container)
        } finally {
            Constants.savedLevels = originalSavedLevels
            saveFile.delete()
        }
    }

    @Test
    // 1. A level is selected in the level overview
    // 2. The level is saved
    // 3. Switch back to the playable overview
    // 4. The same level can be opened again
    // The overview should still expose the original playable level metadata
    fun saveReloadTest() = viewsTest {
        val saveFile = File("build/tmp/ui-save-reload-test.json")
        saveFile.parentFile?.mkdirs()
        saveFile.delete()
        val originalSavedLevels = Constants.savedLevels
        Constants.savedLevels = LevelJsonStore(saveFile.path)

        try {
            val container = sceneContainer(views)
            val levels = List(10) {
                Level(
                    it,
                    "Level $it",
                    listOf(Sink(10.0, 10.0, 0, "red", 5, Graph())),
                    Source(
                        100.0, 100.0, 0, Graph(), 0.0, 10,
                        vehicleSpawnQueue = mutableListOf<VehicleType>()
                    )
                )
            }
            container.changeTo { LevelOverviewScene(levels, true) }

            // 1. A level is selected in the level overview
            waitForScene<LevelOverviewScene>(container) { it.isLevelView }
            waitForButton(container, Strings.levelLabel(levelNr)).simulateClick()
            delay(16.milliseconds)

            // 2. The level is saved
            val roadViewScene = waitForScene<RoadViewScene>(container)
            val roadViewLevel = roadViewScene.extractLevel()
            Constants.savedLevels.saveLevel(roadViewLevel)
            container.changeTo { LevelSavedNotificationScene() }
            waitForScene<LevelSavedNotificationScene>(container)
            delay(16.milliseconds)

            // 3. Switch back to the level overview
            waitForButton(container, Strings.backToSavedLevels).simulateClick()
            delay(16.milliseconds)
            val savedLevelOverview = waitForScene<LevelOverviewScene>(container) { !it.isLevelView }
            assertEquals(roadViewLevel.getId(), savedLevelOverview.levelList[levelNr].getId())
            assertEquals(roadViewLevel.getDescription(), savedLevelOverview.levelList[levelNr].getDescription())
            waitForButton(container, Strings.backToOverview).simulateClick()
            delay(16.milliseconds)

            // 4. The same level (but unedited) is selected
            val playableLevelOverview = waitForScene<LevelOverviewScene>(container) { it.isLevelView }
            assertEquals(roadViewLevel.getId(), playableLevelOverview.levelList[levelNr].getId())
            assertEquals(roadViewLevel.getDescription(), playableLevelOverview.levelList[levelNr].getDescription())
            waitForButton(container, Strings.levelLabel(levelNr)).simulateClick()
            delay(16.milliseconds)
            waitForScene<RoadViewScene>(container)

        } finally {
            Constants.savedLevels = originalSavedLevels
            saveFile.delete()
        }
    }



}
