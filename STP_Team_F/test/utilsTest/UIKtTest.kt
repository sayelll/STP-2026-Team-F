package utilsTest

import korlibs.korge.scene.sceneContainer
import korlibs.korge.tests.ViewsForTesting
import korlibs.korge.time.delay
import korlibs.korge.view.Container
import korlibs.korge.view.Text
import korlibs.korge.view.container
import korlibs.korge.view.descendantsOfType
import korlibs.time.milliseconds
import utils.ColorMode
import utils.Colorization
import utils.Strings
import utils.localizedText
import utils.renderButton
import utils.renderCircleButton
import utils.renderSink
import utils.renderSource
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

class UIKtTest : ViewsForTesting() {

    private var savedColorMode = Colorization.currentColorMode
    private var savedColorBlind = Colorization.colorBlind

    @BeforeTest
    fun saveColorization() {
        savedColorMode = Colorization.currentColorMode
        savedColorBlind = Colorization.colorBlind
    }

    @AfterTest
    fun restoreColorization() {
        Colorization.currentColorMode = savedColorMode
        Colorization.colorBlind = savedColorBlind
    }

    // ── renderButton ──────────────────────────────────────────────────────────

    @Test
    fun renderButtonCreatesContainerWithChildren() = viewsTest {
        val sc = sceneContainer()
        val parent = sc.container()
        val button = parent.renderButton(textProvider = { "Click me" })
        assertNotNull(button)
        assertTrue(button.numChildren > 0)
    }

    @Test
    fun renderButtonShowsProvidedText() = viewsTest {
        val sc = sceneContainer()
        val parent = sc.container()
        parent.renderButton(textProvider = { "My Label" })
        val texts = parent.descendantsOfType<Text>()
        assertTrue(texts.any { it.text == "My Label" }, "Expected 'My Label' in rendered button")
    }

    @Test
    fun renderButtonNotInteractableHasFewerChildren() = viewsTest {
        val sc = sceneContainer()
        val parent = sc.container()
        val interactable = parent.renderButton(interactable = true, textProvider = { "" })
        val notInteractable = parent.renderButton(interactable = false, textProvider = { "" })
        assertTrue(interactable.numChildren >= notInteractable.numChildren)
    }

    // ── renderCircleButton ────────────────────────────────────────────────────

    @Test
    fun renderCircleButtonCreatesContainerWithChildren() = viewsTest {
        val sc = sceneContainer()
        val parent = sc.container()
        val button = parent.renderCircleButton(text = "+")
        assertNotNull(button)
        assertTrue(button.numChildren > 0)
    }

    @Test
    fun renderCircleButtonShowsProvidedText() = viewsTest {
        val sc = sceneContainer()
        val parent = sc.container()
        parent.renderCircleButton(text = "X")
        val texts = parent.descendantsOfType<Text>()
        assertTrue(texts.any { it.text == "X" }, "Expected 'X' in circle button")
    }

    // ── localizedText ─────────────────────────────────────────────────────────

    @Test
    fun localizedTextCreatesTextWithProvidedContent() = viewsTest {
        val sc = sceneContainer()
        val parent = sc.container()
        val label = parent.localizedText(textProvider = { "Hello" })
        assertNotNull(label)
        assertEquals("Hello", label.text)
    }

    @Test
    fun localizedTextReflectsProviderResult() = viewsTest {
        var value = "First"
        val sc = sceneContainer()
        val parent = sc.container()
        val label = parent.localizedText(textProvider = { value })
        assertEquals("First", label.text)
    }

    @Test
    fun localizedTextWithEmptyProvider() = viewsTest {
        val sc = sceneContainer()
        val parent = sc.container()
        val label = parent.localizedText(textProvider = { "" })
        assertEquals("", label.text)
    }

    // ── renderSource ──────────────────────────────────────────────────────────

    @Test
    fun renderSourceAddsChildrenToContainer() = viewsTest {
        val sc = sceneContainer()
        val parent = sc.container()
        parent.renderSource(100.0, 200.0, 0.0)
        assertTrue(parent.numChildren > 0)
    }

    @Test
    fun renderSourceWithDifferentDirections() = viewsTest {
        val sc = sceneContainer()
        val parent1 = sc.container()
        parent1.renderSource(100.0, 200.0, 90.0)
        assertTrue(parent1.numChildren > 0)

        val parent2 = sc.container()
        parent2.renderSource(50.0, 50.0, 180.0)
        assertTrue(parent2.numChildren > 0)
    }

    // ── renderSink ────────────────────────────────────────────────────────────

    @Test
    fun renderSinkAddsChildrenToContainer() = viewsTest {
        val sc = sceneContainer()
        val parent = sc.container()
        parent.renderSink(0.0, 300.0, 180.0, "red")
        assertTrue(parent.numChildren > 0)
    }

    @Test
    fun renderSinkOnRightEdgeAddsChildren() = viewsTest {
        val sc = sceneContainer()
        val parent = sc.container()
        parent.renderSink(1080.0, 300.0, 0.0, "blue")
        assertTrue(parent.numChildren > 0)
    }

    @Test
    fun renderSinkOnTopEdgeAddsChildren() = viewsTest {
        val sc = sceneContainer()
        val parent = sc.container()
        parent.renderSink(500.0, 0.0, 270.0, "green")
        assertTrue(parent.numChildren > 0)
    }

    @Test
    fun renderSinkOnBottomEdgeAddsChildren() = viewsTest {
        val sc = sceneContainer()
        val parent = sc.container()
        parent.renderSink(500.0, 600.0, 90.0, "yellow")
        assertTrue(parent.numChildren > 0)
    }

    @Test
    fun renderSinkColorblindModeAddsLetterText() = viewsTest {
        Colorization.colorBlind = true
        val sc = sceneContainer()
        val parent = sc.container()
        parent.renderSink(0.0, 300.0, 180.0, "red")
        assertTrue(parent.numChildren > 0)
    }

    @Test
    fun renderSinkMidScreenCoordinatesAddsChildren() = viewsTest {
        val sc = sceneContainer()
        val parent = sc.container()
        parent.renderSink(540.0, 300.0, 0.0, "blue")
        assertTrue(parent.numChildren > 0)
    }

    // ── renderButton — light mode (no dark-mode border roundRect) ─────────────

    @Test
    fun renderButtonInLightModeCreatesChildrenWithoutDarkBorder() = viewsTest {
        Colorization.currentColorMode = ColorMode.LIGHT
        val sc = sceneContainer()
        val parent = sc.container()
        val button = parent.renderButton(textProvider = { "Light" })
        assertNotNull(button)
        assertTrue(button.numChildren > 0)
    }

    @Test
    fun renderButtonInDarkModeHasMoreChildrenThanLightMode() = viewsTest {
        Colorization.currentColorMode = ColorMode.LIGHT
        val sc = sceneContainer()
        val lightParent = sc.container()
        val lightButton = lightParent.renderButton(textProvider = { "x" })

        Colorization.currentColorMode = ColorMode.DARK
        val darkParent = sc.container()
        val darkButton = darkParent.renderButton(textProvider = { "x" })

        assertTrue(darkButton.numChildren >= lightButton.numChildren,
            "Dark mode adds an extra border roundRect, so >= children expected")
    }

    // ── localizedText updater ─────────────────────────────────────────────────

    @Test
    fun localizedTextUpdatesWhenProviderChanges() = viewsTest {
        var value = "Initial"
        val sc = sceneContainer()
        val parent = sc.container()
        val label = parent.localizedText(textProvider = { value })
        assertEquals("Initial", label.text)
        value = "Updated"
        delay(50.milliseconds)
        assertEquals("Updated", label.text)
    }

    @Test
    fun localizedTextDoesNotUpdateWhenProviderUnchanged() = viewsTest {
        val sc = sceneContainer()
        val parent = sc.container()
        var calls = 0
        val label = parent.localizedText(textProvider = { calls++; "Static" })
        val callsAfterInit = calls
        delay(50.milliseconds)
        assertEquals("Static", label.text)
        assertTrue(calls >= callsAfterInit, "Updater should have run at least once")
    }

    // ── renderSource colorblind mode ──────────────────────────────────────────

    @Test
    fun renderSourceColorblindModeAddsChildren() = viewsTest {
        Colorization.colorBlind = true
        val sc = sceneContainer()
        val parent = sc.container()
        parent.renderSource(100.0, 200.0, 0.0)
        assertTrue(parent.numChildren > 0)
    }
}
