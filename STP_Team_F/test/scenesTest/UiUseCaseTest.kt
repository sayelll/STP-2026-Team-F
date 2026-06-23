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
import model.Source
import scenes.SettingsScene
import utils.Constants
import kotlin.test.Test
import kotlin.test.assertEquals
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
}
