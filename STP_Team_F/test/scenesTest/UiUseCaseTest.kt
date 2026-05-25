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
import utils.Constants
import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.fail

class UiUseCaseTest : ViewsForTesting() {
    val levelNr = 0

    // Returns UIButton with the given string as text
    private fun Container.findButtonWithText(text: String): UIButton? {
        return this.descendantsOfType<Text>().firstOrNull { it.text == text }
            ?.parent
            ?.descendantsOfType<UIButton>()
            ?.firstOrNull()
    }

    private fun clearFiles() {
        File("test/scenesTest/playableLevels.json").writeText("")
        File("resources/levels/savedLevels.json").writeText("")
    }

    // Checks if a button with a certain text is found in the UI.
    // Has a timeout counter which fails the test after 9,6 seconds. (Acts as an assertion that the button exists)
    private suspend fun waitForButton(text: String, frames: Int = 600): UIButton {
        repeat(frames) {
            views.stage.findButtonWithText(text)?.let { return it }
            views.stage.delay(16.milliseconds)
        }
        fail("Button '$text' was not found")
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
    // 1. A level is selected in the level overview
    // 2. The level is saved
    // 3. The level (now in 'saved levels') is selected
    // The gamestates should be the same from when the level was saved and loaded
    fun saveLoadTest() = viewsTest {
        val container = sceneContainer()
        val levels = List(10) {
            Level(
                it,
                "This is Level $it",
                listOf(Sink(10.0, 10.0, 0, "red", 5, Graph())),
                Source(
                    100.0, 100.0, 0, 0.0, 10.0, "red", 10, 0,
                    vehicleSpawnQueue = mutableListOf<VehicleType>(),
                    graph = Graph()
                )
            )
        }
        container.changeTo { LevelOverviewScene(levels, true) }

        // 1. A level is selected in the level overview
        waitForScene<LevelOverviewScene>(container) { it.isLevelView }
        views.stage.findButtonWithText("Level $levelNr")?.simulateClick()

        // 2. The level is saved
        waitForScene<LevelOverviewScene>(container) { it.isLevelView }
        views.stage.descendantsOfType<Text>().firstOrNull { it.text == "+" }
            ?.parent?.descendantsOfType<UIButton>()?.firstOrNull()?.simulateClick()
        waitForScene<LevelOverviewScene>(container) { it.isLevelView }
        val toSaveLevel = container.currentScene as? LevelOverviewScene

        // 3. The level (now in 'saved levels') is selected
        waitForScene<LevelOverviewScene>(container) { it.isLevelView }
        views.stage.findButtonWithText("Zurück zur Übersicht")?.simulateClick()
        waitForScene<LevelOverviewScene>(container) { it.isLevelView }
        views.stage.findButtonWithText("Level $levelNr")?.simulateClick()

        val savedLevel = container.currentScene as? LevelOverviewScene
        assertEquals(toSaveLevel?.levelList[levelNr]?.getId(), savedLevel?.levelList[levelNr]?.getId())
        assertEquals(toSaveLevel?.levelList[levelNr]?.getDescription(), savedLevel?.levelList[levelNr]?.getDescription())
    }

    @Test
    // 1. A level is selected in the level overview
    // 2. The level is saved
    // 3. Switch back to the level overview
    // 4. The same level (but unedited) is selected
    // The gamestate when the level is loaded again should be the same
    // as the level selectable through the level overview
    fun saveReloadTest() = viewsTest {
        val container = sceneContainer(views)
        val levels = List(10) {
            Level(
                it,
                "Level $it",
                listOf(Sink(10.0, 10.0, 0, "red", 5, Graph())),
                Source(
                    100.0, 100.0, 0, 0.0, 10.0, "red", 10, 0,
                    vehicleSpawnQueue = mutableListOf<VehicleType>(),
                    graph = Graph()
                )
            )
        }
        container.changeTo { LevelOverviewScene(levels, true) }

        // 1. A level is selected in the level overview
        waitForScene<LevelOverviewScene>(container) { it.isLevelView }
        views.stage.findButtonWithText("Level 0")?.simulateClick()

        // 2. The level is saved
        waitForScene<LevelOverviewScene>(container) { it.isLevelView }
        views.stage.descendantsOfType<Text>().firstOrNull { it.text == "+" }
            ?.parent?.descendantsOfType<UIButton>()?.firstOrNull()?.simulateClick()
        waitForScene<LevelOverviewScene>(container) { it.isLevelView }
        views.stage.findButtonWithText("Speichern")?.simulateClick()

        // 3. Switch back to the level overview
        waitForScene<LevelOverviewScene>(container) { it.isLevelView }
        views.stage.findButtonWithText("Zurück zur Übersicht")?.simulateClick()
        waitForScene<LevelOverviewScene>(container) { it.isLevelView }
        // In saved levels, switch back to overview
        views.stage.findButtonWithText("Zur Übersicht")?.simulateClick()

        // 4. The same level (but unedited) is selected
        waitForScene<LevelOverviewScene>(container) { it.isLevelView }
        views.stage.findButtonWithText("Level 0")?.simulateClick()

        val savedLevel = container.currentScene as? LevelOverviewScene
        assertEquals(levels[levelNr].getId(), savedLevel?.levelList[levelNr]?.getId())
        assertEquals(levels[levelNr].getDescription(), savedLevel?.levelList[levelNr]?.getDescription())

        clearFiles()
    }

    @Test
    // 1. Switch to saved levels (should be empty)
    // 2. Switch to level overview
    // 3. A level from the second page is selected
    // 4. Back to level overview
    fun menuTest() = viewsTest {
        val container = sceneContainer(views)
        clearFiles()
        val levels = List(10) {
            Level(
                it,
                "Level $it",
                listOf(Sink(10.0, 10.0, 0, "red", 5, Graph())),
                Source(
                    100.0, 100.0, 0, 0.0, 10.0, "red", 10, 0,
                    vehicleSpawnQueue = mutableListOf<VehicleType>(),
                    graph = Graph()
                )
            )
        }

        for(i in 0 until 10) {
            Constants.savedLevels.saveLevel(levels[i])
        }

        container.changeTo { LevelOverviewScene(levels, true) }

        // 1. Switch to saved levels
        waitForButton("Gespeicherte Level").simulateClick()
        waitForScene<LevelOverviewScene>(container) { !it.isLevelView }

        // Select level
        waitForButton("Level 3").simulateClick()


        // 2. Switch to level overview
        waitForScene<LevelOverviewScene>(container) { !it.isLevelView }
        waitForButton("Zur Übersicht").simulateClick()

        // 3. A level from the second page is selected
        waitForScene<LevelOverviewScene>(container) { it.isLevelView }
        waitForButton("Nächste Seite").simulateClick()

        waitForButton("Level 5")

        clearFiles()
    }

}
