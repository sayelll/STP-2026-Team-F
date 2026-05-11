import korlibs.event.MouseEvent
import korlibs.korge.scene.*
import korlibs.korge.tests.ViewsForTesting
import korlibs.korge.ui.UIButton
import korlibs.korge.view.*
import korlibs.time.milliseconds
import kotlinx.coroutines.delay
import model.Level
import scenes.LevelOverviewScene
import kotlin.test.Test


class UiUseCaseTest : ViewsForTesting() {

    private fun View.performClick() {
        this.dispatch(MouseEvent(type = MouseEvent.Type.CLICK))
    }

    private fun Container.findButtonWithText(text: String): UIButton? {
        return this.descendantsOfType<Text>().firstOrNull { it.text == text }
            ?.parent
            ?.descendantsOfType<UIButton>()
            ?.firstOrNull()
    }

    @Test
    // 1. A level is selected in the level overview
    // 2. The level state is saved
    // 3. The same level is loaded from the second page of the saved levels
    fun saveLoadTest() = viewsTest {
        val container = sceneContainer(views)
        val levels = List(10) { Level(it, "Level $it", null, null) }
        container.changeTo { LevelOverviewScene(levels, true) }

        // 1. A level is selected in the level overview
        // Wait for scene to load
        delay(200.milliseconds)
        views.stage.findButtonWithText("Level 0")?.performClick()

        // 2. The level state is saved
        delay(200.milliseconds)
        // Expand menu
        views.stage.descendantsOfType<Text>().firstOrNull { it.text == "+" }
            ?.parent?.descendantsOfType<UIButton>()?.firstOrNull()?.performClick()
        
        delay(100.milliseconds)
        // Click Save
        views.stage.findButtonWithText("Speichern")?.performClick()

        // 3. The same level is loaded from the second page of the saved levels
        delay(200.milliseconds)
        views.stage.findButtonWithText("Zurück zur Übersicht")?.performClick()

        delay(200.milliseconds)
        // Now in LevelOverviewScene (saved levels). Go to next page.
        views.stage.findButtonWithText("Nächste Seite")?.performClick()
        
        delay(100.milliseconds)
        // Select the level (it should be on the second page if there are many)
        views.stage.findButtonWithText("Level 0")?.performClick()
    }

    @Test
    // 1. A level is selected in the level overview
    // 2. The level is saved
    // 3. Switch back to the level overview
    // 4. The same level (but unedited) is selected
    fun saveReloadTest() = viewsTest {
        val container = sceneContainer(views)
        val levels = List(5) { Level(it, "Level $it", null, null) }
        container.changeTo { LevelOverviewScene(levels, true) }

        // 1. A level is selected in the level overview
        delay(200.milliseconds)
        views.stage.findButtonWithText("Level 0")?.performClick()

        // 2. The level is saved
        delay(200.milliseconds)
        views.stage.descendantsOfType<Text>().firstOrNull { it.text == "+" }
            ?.parent?.descendantsOfType<UIButton>()?.firstOrNull()?.performClick()
        delay(100.milliseconds)
        views.stage.findButtonWithText("Speichern")?.performClick()

        // 3. Switch back to the level overview
        delay(200.milliseconds)
        views.stage.findButtonWithText("Zurück zur Übersicht")?.performClick()
        delay(200.milliseconds)
        // In saved levels, switch back to overview
        views.stage.findButtonWithText("Zur Übersicht")?.performClick()

        // 4. The same level (but unedited) is selected
        delay(200.milliseconds)
        views.stage.findButtonWithText("Level 0")?.performClick()
    }

    @Test
    // 1. Switch to saved levels (should be empty)
    // 2. Switch to level overview
    // 3. A level from the second page is selected
    // 4. Back to level overview
    fun menuTest() = viewsTest {
        val container = sceneContainer(views)
        val levels = List(10) { Level(it, "Level $it", null, null) }
        container.changeTo { LevelOverviewScene(levels, true) }

        // 1. Switch to saved levels (should be empty)
        delay(200.milliseconds)
        views.stage.findButtonWithText("Gespeicherte Level")?.performClick()

        // 2. Switch to level overview
        delay(200.milliseconds)
        views.stage.findButtonWithText("Zur Übersicht")?.performClick()

        // 3. A level from the second page is selected
        delay(200.milliseconds)
        views.stage.findButtonWithText("Nächste Seite")?.performClick()
        delay(100.milliseconds)
        views.stage.findButtonWithText("Level 4")?.performClick()

        // 4. Back to level overview
        delay(200.milliseconds)
        views.stage.descendantsOfType<Text>().firstOrNull { it.text == "+" }
            ?.parent?.descendantsOfType<UIButton>()?.firstOrNull()?.performClick()
        delay(100.milliseconds)
        views.stage.findButtonWithText("Zurück zur Übersicht")?.performClick()
    }
}
