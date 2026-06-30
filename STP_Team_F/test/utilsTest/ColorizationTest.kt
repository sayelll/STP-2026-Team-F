package utilsTest

import korlibs.image.color.Colors
import utils.ColorMode
import utils.Colorization
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotEquals
import kotlin.test.assertTrue

class ColorizationTest {

    private var savedColorMode = Colorization.currentColorMode
    private var savedColorBlind = Colorization.colorBlind
    private var savedSimulationRoadColorsActive = Colorization.simulationRoadColorsActive

    @BeforeTest
    fun saveState() {
        savedColorMode = Colorization.currentColorMode
        savedColorBlind = Colorization.colorBlind
        savedSimulationRoadColorsActive = Colorization.simulationRoadColorsActive
    }

    @AfterTest
    fun restoreState() {
        Colorization.simulationRoadColorsActive = savedSimulationRoadColorsActive
        Colorization.currentColorMode = savedColorMode
        Colorization.colorBlind = savedColorBlind
        Colorization.setThemeChangeListener(null)
    }

    // ── String.toRGBA ─────────────────────────────────────────────────────────

    @Test
    fun toRGBARedMapsToObjectiveRed() = with(Colorization) {
        assertEquals(Colorization.ObjectiveColors.RED, "red".toRGBA())
    }

    @Test
    fun toRGBABlueMapsToObjectiveBlue() = with(Colorization) {
        assertEquals(Colorization.ObjectiveColors.BLUE, "blue".toRGBA())
    }

    @Test
    fun toRGBAGreenMapsToObjectiveGreen() = with(Colorization) {
        assertEquals(Colorization.ObjectiveColors.GREEN, "green".toRGBA())
    }

    @Test
    fun toRGBAYellowMapsToObjectiveYellow() = with(Colorization) {
        assertEquals(Colorization.ObjectiveColors.YELLOW, "yellow".toRGBA())
    }

    @Test
    fun toRGBACaseInsensitive() = with(Colorization) {
        assertEquals(Colorization.ObjectiveColors.RED, "RED".toRGBA())
        assertEquals(Colorization.ObjectiveColors.BLUE, "BLUE".toRGBA())
    }

    @Test
    fun toRGBAUnknownStringUsesColorsLookup() = with(Colorization) {
        assertEquals(Colors["#ff8800"], "#ff8800".toRGBA())
    }

    // ── RGBA.toLetter ─────────────────────────────────────────────────────────

    @Test
    fun rgbaToLetterRedIsA() = with(Colorization) {
        assertEquals("A", Colorization.ObjectiveColors.RED.toLetter())
    }

    @Test
    fun rgbaToLetterBlueIsB() = with(Colorization) {
        assertEquals("B", Colorization.ObjectiveColors.BLUE.toLetter())
    }

    @Test
    fun rgbaToLetterGreenIsC() = with(Colorization) {
        assertEquals("C", Colorization.ObjectiveColors.GREEN.toLetter())
    }

    @Test
    fun rgbaToLetterYellowIsD() = with(Colorization) {
        assertEquals("D", Colorization.ObjectiveColors.YELLOW.toLetter())
    }

    @Test
    fun rgbaToLetterUnknownReturnsToString() = with(Colorization) {
        val gray = Colors.DARKGRAY
        assertEquals(gray.toString(), gray.toLetter())
    }

    // ── String.toLetter ───────────────────────────────────────────────────────

    @Test
    fun stringToLetterRedIsA() = with(Colorization) {
        assertEquals("A", "red".toLetter())
    }

    @Test
    fun stringToLetterBlueIsB() = with(Colorization) {
        assertEquals("B", "blue".toLetter())
    }

    @Test
    fun stringToLetterGreenIsC() = with(Colorization) {
        assertEquals("C", "green".toLetter())
    }

    @Test
    fun stringToLetterYellowIsD() = with(Colorization) {
        assertEquals("D", "yellow".toLetter())
    }

    @Test
    fun stringToLetterCaseInsensitive() = with(Colorization) {
        assertEquals("A", "RED".toLetter())
        assertEquals("B", "BLUE".toLetter())
    }

    @Test
    fun stringToLetterUnknownReturnsItself() = with(Colorization) {
        assertEquals("purple", "purple".toLetter())
    }

    // ── roadColorForElevation ─────────────────────────────────────────────────

    @Test
    fun roadColorDarkDefaultElevation0ReturnsRoadLevel0() {
        Colorization.currentColorMode = ColorMode.DARK
        Colorization.simulationRoadColorsActive = false
        Colorization.colorBlind = false
        assertEquals(Colorization.roadLevel0, Colorization.roadColorForElevation(0))
    }

    @Test
    fun roadColorDarkDefaultElevation1ReturnsRoadLevel1() {
        Colorization.currentColorMode = ColorMode.DARK
        Colorization.simulationRoadColorsActive = false
        Colorization.colorBlind = false
        assertEquals(Colorization.roadLevel1, Colorization.roadColorForElevation(1))
    }

    @Test
    fun roadColorDarkDefaultElevation2ReturnsRoadLevel2() {
        Colorization.currentColorMode = ColorMode.DARK
        Colorization.simulationRoadColorsActive = false
        Colorization.colorBlind = false
        assertEquals(Colorization.roadLevel2, Colorization.roadColorForElevation(2))
    }

    @Test
    fun roadColorDarkSimulationActiveElevation0ReturnsWhite() {
        Colorization.currentColorMode = ColorMode.DARK
        Colorization.simulationRoadColorsActive = true
        Colorization.colorBlind = false
        assertEquals(Colors.WHITE, Colorization.roadColorForElevation(0))
    }

    @Test
    fun roadColorDarkSimulationActiveElevation1ReturnsLightGray() {
        Colorization.currentColorMode = ColorMode.DARK
        Colorization.simulationRoadColorsActive = true
        Colorization.colorBlind = false
        assertEquals(Colors.LIGHTGRAY, Colorization.roadColorForElevation(1))
    }

    @Test
    fun roadColorDarkSimulationActiveElevation2ReturnsDimGray() {
        Colorization.currentColorMode = ColorMode.DARK
        Colorization.simulationRoadColorsActive = true
        Colorization.colorBlind = false
        assertEquals(Colors.DIMGRAY, Colorization.roadColorForElevation(2))
    }

    @Test
    fun roadColorColorBlindElevation0ReturnsDarkColor() {
        Colorization.currentColorMode = ColorMode.LIGHT
        Colorization.colorBlind = true
        Colorization.simulationRoadColorsActive = false
        assertEquals(Colors["#202020"], Colorization.roadColorForElevation(0))
    }

    @Test
    fun roadColorColorBlindElevation1ReturnsMidGray() {
        Colorization.currentColorMode = ColorMode.LIGHT
        Colorization.colorBlind = true
        Colorization.simulationRoadColorsActive = false
        assertEquals(Colors["#666666"], Colorization.roadColorForElevation(1))
    }

    @Test
    fun roadColorColorBlindElevation2ReturnsLightGray() {
        Colorization.currentColorMode = ColorMode.LIGHT
        Colorization.colorBlind = true
        Colorization.simulationRoadColorsActive = false
        assertEquals(Colors["#b0b0b0"], Colorization.roadColorForElevation(2))
    }

    @Test
    fun roadColorLightModeDefaultElevation1ReturnsRoadLevel1() {
        Colorization.currentColorMode = ColorMode.LIGHT
        Colorization.colorBlind = false
        Colorization.simulationRoadColorsActive = false
        assertEquals(Colorization.roadLevel1, Colorization.roadColorForElevation(1))
    }

    @Test
    fun roadColorLightModeDefaultElevation2ReturnsRoadLevel2() {
        Colorization.currentColorMode = ColorMode.LIGHT
        Colorization.colorBlind = false
        Colorization.simulationRoadColorsActive = false
        assertEquals(Colorization.roadLevel2, Colorization.roadColorForElevation(2))
    }

    // ── Theme change listener ─────────────────────────────────────────────────

    @Test
    fun themeChangeListenerCalledWhenColorModeChanges() {
        Colorization.currentColorMode = ColorMode.DARK
        var called = false
        Colorization.setThemeChangeListener { called = true }
        Colorization.currentColorMode = ColorMode.LIGHT
        assertTrue(called)
    }

    @Test
    fun themeChangeListenerCalledWhenColorBlindChanges() {
        Colorization.colorBlind = false
        var called = false
        Colorization.setThemeChangeListener { called = true }
        Colorization.colorBlind = true
        assertTrue(called)
    }

    @Test
    fun themeChangeListenerNotCalledWhenSameColorMode() {
        Colorization.currentColorMode = ColorMode.DARK
        var called = false
        Colorization.setThemeChangeListener { called = true }
        Colorization.currentColorMode = ColorMode.DARK
        assertFalse(called)
    }

    @Test
    fun themeChangeListenerNotCalledWhenSameColorBlind() {
        Colorization.colorBlind = false
        var called = false
        Colorization.setThemeChangeListener { called = true }
        Colorization.colorBlind = false
        assertFalse(called)
    }

    @Test
    fun themeChangeListenerCanBeCleared() {
        Colorization.currentColorMode = ColorMode.DARK
        var called = false
        Colorization.setThemeChangeListener { called = true }
        Colorization.setThemeChangeListener(null)
        Colorization.currentColorMode = ColorMode.LIGHT
        assertFalse(called)
    }

    // ── Color mode property accessors ─────────────────────────────────────────

    @Test
    fun lightModeApplicationBackgroundDiffersFromDark() {
        Colorization.currentColorMode = ColorMode.DARK
        val darkBg = Colorization.applicationBackground
        Colorization.currentColorMode = ColorMode.LIGHT
        assertNotEquals(darkBg, Colorization.applicationBackground)
    }

    @Test
    fun darkModeTextColorDiffersFromLight() {
        Colorization.currentColorMode = ColorMode.LIGHT
        val lightText = Colorization.text
        Colorization.currentColorMode = ColorMode.DARK
        assertNotEquals(lightText, Colorization.text)
    }

    @Test
    fun darkModeConfigButtonTextDiffersFromLight() {
        Colorization.currentColorMode = ColorMode.LIGHT
        val lightCfg = Colorization.configButtonText
        Colorization.currentColorMode = ColorMode.DARK
        assertNotEquals(lightCfg, Colorization.configButtonText)
    }

    @Test
    fun objectiveColorsAreCorrect() {
        assertEquals(Colors.RED, Colorization.ObjectiveColors.RED)
        assertEquals(Colors.BLUE, Colorization.ObjectiveColors.BLUE)
        assertEquals(Colors.GREEN, Colorization.ObjectiveColors.GREEN)
        assertEquals(Colors.YELLOW, Colorization.ObjectiveColors.YELLOW)
    }

    // ── All color property accessors ──────────────────────────────────────────

    @Test
    fun lightModePopUpColorsHaveExpectedValues() {
        Colorization.currentColorMode = ColorMode.LIGHT
        assertEquals(Colors.WHITE, Colorization.popUpBackground)
        assertEquals(0.7, Colorization.popUpBackgroundAlpha)
        assertEquals(0.5, Colorization.popUpButtonAlpha)
        assertEquals(Colors.BLACK, Colorization.menuBorder)
        assertEquals(Colors.WHITE, Colorization.menuButton)
        assertEquals(Colors.BLACK, Colorization.sinkBackground)
        assertEquals(Colors.BLACK, Colorization.sourceBackground)
        assertEquals(Colors.WHITE, Colorization.colorBlindObjective)
        assertEquals(Colors.RED, Colorization.warning)
    }

    @Test
    fun darkModePopUpColorsHaveExpectedValues() {
        Colorization.currentColorMode = ColorMode.DARK
        assertEquals(Colors.DARKGRAY, Colorization.popUpBackground)
        assertEquals(0.9, Colorization.popUpBackgroundAlpha)
        assertEquals(0.9, Colorization.popUpButtonAlpha)
        assertEquals(Colors.WHITE, Colorization.menuBorder)
        assertEquals(Colors.BLACK, Colorization.menuButton)
        assertEquals(Colors.LIGHTGRAY, Colorization.sinkBackground)
        assertEquals(Colors.LIGHTGRAY, Colorization.sourceBackground)
        assertEquals(Colors.BLACK, Colorization.colorBlindObjective)
        assertEquals(Colors.RED, Colorization.warning)
    }

    @Test
    fun lightAndDarkPopUpBackgroundDiffer() {
        Colorization.currentColorMode = ColorMode.DARK
        val darkBg = Colorization.popUpBackground
        Colorization.currentColorMode = ColorMode.LIGHT
        assertNotEquals(darkBg, Colorization.popUpBackground)
    }

    @Test
    fun lightAndDarkMenuButtonDiffer() {
        Colorization.currentColorMode = ColorMode.DARK
        val dark = Colorization.menuButton
        Colorization.currentColorMode = ColorMode.LIGHT
        assertNotEquals(dark, Colorization.menuButton)
    }

    @Test
    fun fallbackVehicleColorsAreConsistentAcrossModes() {
        Colorization.currentColorMode = ColorMode.LIGHT
        val lightCarRoof = Colorization.fallbackCarRoof
        val lightBikeSeat = Colorization.fallbackBikeSeat
        val lightTruckCab = Colorization.fallbackTruckCab
        val lightTruckRoof = Colorization.fallbackTruckRoof
        Colorization.currentColorMode = ColorMode.DARK
        assertEquals(lightCarRoof, Colorization.fallbackCarRoof)
        assertEquals(lightBikeSeat, Colorization.fallbackBikeSeat)
        assertEquals(lightTruckCab, Colorization.fallbackTruckCab)
        assertEquals(lightTruckRoof, Colorization.fallbackTruckRoof)
    }

    @Test
    fun roadColorLightModeElevation0ReturnsRoadLevel0() {
        Colorization.currentColorMode = ColorMode.LIGHT
        Colorization.colorBlind = false
        Colorization.simulationRoadColorsActive = false
        assertEquals(Colorization.roadLevel0, Colorization.roadColorForElevation(0))
    }
}
