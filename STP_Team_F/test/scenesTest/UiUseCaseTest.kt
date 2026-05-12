package scenesTest

import korlibs.korge.scene.sceneContainer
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
import scenes.LevelOverviewScene
import service.LevelJsonStore
import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull

class UiUseCaseTest : ViewsForTesting() {
    val levelNr = 0
    val playableLevels = LevelJsonStore("test/scenesTest/playableLevels.json")

    // Returns UIButton with the given string as text
    private fun Container.findButtonWithText(text: String): UIButton? {
        return this.descendantsOfType<Text>().firstOrNull { it.text == text }
            ?.parent
            ?.descendantsOfType<UIButton>()
            ?.firstOrNull()
    }

    private fun clearFiles() {
        File("test/scenesTest/playableLevels.json").writeText("")
        File("src/levels/savedLevels.json").writeText("")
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
                Sink(10.0, 10.0, "red", 5, Graph()),
                Source(100.0, 100.0, 0.0, 10.0, "red", 10, Graph())
            )
        }
        container.changeTo { LevelOverviewScene(levels, true) }

        // 1. A level is selected in the level overview
        delay(200.milliseconds)
        views.stage.findButtonWithText("Level $levelNr")?.simulateClick()

        // 2. The level is saved
        delay(200.milliseconds)
        views.stage.descendantsOfType<Text>().firstOrNull { it.text == "+" }
            ?.parent?.descendantsOfType<UIButton>()?.firstOrNull()?.simulateClick()
        delay(100.milliseconds)
        val toSaveLevel = container.currentScene as? LevelOverviewScene
        views.stage.findButtonWithText("Speichern")?.simulateClick()

        // 3. The level (now in 'saved levels') is selected
        delay(200.milliseconds)
        views.stage.findButtonWithText("Zurück zur Übersicht")?.simulateClick()
        delay(200.milliseconds)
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
                Sink(10.0, 10.0, "red", 5, Graph()),
                Source(100.0, 100.0, 0.0, 10.0, "red", 10, Graph())
            )
        }
        container.changeTo { LevelOverviewScene(levels, true) }

        // 1. A level is selected in the level overview
        delay(200.milliseconds)
        views.stage.findButtonWithText("Level 0")?.simulateClick()

        // 2. The level is saved
        delay(200.milliseconds)
        views.stage.descendantsOfType<Text>().firstOrNull { it.text == "+" }
            ?.parent?.descendantsOfType<UIButton>()?.firstOrNull()?.simulateClick()
        delay(100.milliseconds)
        views.stage.findButtonWithText("Speichern")?.simulateClick()

        // 3. Switch back to the level overview
        delay(200.milliseconds)
        views.stage.findButtonWithText("Zurück zur Übersicht")?.simulateClick()
        delay(200.milliseconds)
        // In saved levels, switch back to overview
        views.stage.findButtonWithText("Zur Übersicht")?.simulateClick()

        // 4. The same level (but unedited) is selected
        delay(200.milliseconds)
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
        val levels = List(10) {
            Level(
                it,
                "Level $it",
                Sink(10.0, 10.0, "red", 5, Graph()),
                Source(100.0, 100.0, 0.0, 10.0, "red", 10, Graph())
            )
        }

        for(i in 0 until 10) {
            playableLevels.saveLevel(levels[i])
        }

        container.changeTo { LevelOverviewScene(levels, true) }
        var saved = container.currentScene as? LevelOverviewScene
        println("initial levels: " + saved?.levelList)
        // 1. Switch to saved levels
        delay(1500.milliseconds)
        views.stage.findButtonWithText("Gespeicherte Level")?.simulateClick()
        saved = container.currentScene as? LevelOverviewScene
        println("select saved level list: " + saved?.levelList)
        val button0 = views.stage.findButtonWithText("Level 3")
        assertNotNull(button0)
        button0.simulateClick()
        saved = container.currentScene as? LevelOverviewScene
        println("select level 0: " + saved?.levelList)

        // 2. Switch to level overview
        delay(200.milliseconds)
        views.stage.findButtonWithText("Zur Übersicht")?.simulateClick()

        saved = container.currentScene as? LevelOverviewScene
        println("select level overview: " + saved?.levelList)

        // 3. A level from the second page is selected
        delay(200.milliseconds)
        views.stage.findButtonWithText("Nächste Seite")?.simulateClick()

        delay(100.milliseconds)
        val button1 = views.stage.findButtonWithText("Level 4")
        saved = container.currentScene as? LevelOverviewScene
        println("select level: " + saved?.levelList)
        assertNotNull(button1)
        button1.simulateClick()

        // 4. Back to level overview
        delay(200.milliseconds)
        views.stage.descendantsOfType<Text>().firstOrNull { it.text == "+" }
            ?.parent?.descendantsOfType<UIButton>()?.firstOrNull()?.simulateClick()
        delay(100.milliseconds)
        views.stage.findButtonWithText("Zurück zur Übersicht")?.simulateClick()

        clearFiles()
    }

}
