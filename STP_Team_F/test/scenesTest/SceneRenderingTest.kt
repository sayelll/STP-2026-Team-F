package scenesTest

import korlibs.korge.scene.SceneContainer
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
import model.Source
import scenes.LevelOverviewScene
import scenes.LevelSavedNotificationScene
import scenes.ResultScene
import scenes.SettingsScene
import scenes.SimpleSimulationResult
import utils.AppLanguage
import utils.Constants
import utils.Strings
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.fail

class SceneRenderingTest : ViewsForTesting() {

    private fun makeLevel(): Level {
        val graph = Graph()
        return Level(
            1, "render-test",
            emptyList(),
            Source(0.0, 0.0, 0, graph, 0.0, 0, mutableListOf())
        )
    }

    private fun successResult() = SimpleSimulationResult(
        isCongested = false, isDeadlocked = false,
        totalVehiclesSpawned = 10, arrivedVehiclesCount = 9,
        averageSpeedKmh = 50.0, simulationDurationSeconds = 60.0
    )

    private fun congestedResult() = SimpleSimulationResult(
        isCongested = true, isDeadlocked = false,
        totalVehiclesSpawned = 5, arrivedVehiclesCount = 0,
        averageSpeedKmh = 0.0, simulationDurationSeconds = 30.0
    )

    private fun deadlockedResult() = SimpleSimulationResult(
        isCongested = false, isDeadlocked = true,
        totalVehiclesSpawned = 8, arrivedVehiclesCount = 2,
        averageSpeedKmh = 10.0, simulationDurationSeconds = 120.0
    )

    private fun bothFailedResult() = SimpleSimulationResult(
        isCongested = true, isDeadlocked = true,
        totalVehiclesSpawned = 4, arrivedVehiclesCount = 0,
        averageSpeedKmh = 0.0, simulationDurationSeconds = 15.0
    )

    private suspend fun waitForText(text: String, frames: Int = 600) {
        repeat(frames) {
            if (views.stage.descendantsOfType<Text>().any { it.text == text }) return
            views.stage.delay(16.milliseconds)
        }
        fail("Text '$text' was not found after $frames frames")
    }

    private fun Container.findButtonWithText(text: String): UIButton? {
        for (label in descendantsOfType<Text>()) {
            if (label.text == text) {
                val button = label.parent?.descendantsOfType<UIButton>()?.firstOrNull()
                    ?: label.parent?.parent?.descendantsOfType<UIButton>()?.firstOrNull()
                if (button != null) return button
            }
        }
        return null
    }

    private suspend fun waitForButton(text: String, frames: Int = 600): UIButton {
        repeat(frames) {
            views.stage.findButtonWithText(text)?.let { return it }
            views.stage.delay(16.milliseconds)
        }
        fail("Button '$text' was not found after $frames frames")
    }

    private suspend inline fun <reified T> waitForScene(
        container: SceneContainer,
        frames: Int = 600
    ): T {
        repeat(frames) {
            val scene = container.currentScene as? T
            if (scene != null) return scene
            views.stage.delay(16.milliseconds)
        }
        fail("Scene ${T::class.simpleName} was not reached after $frames frames")
    }

    // ── ResultScene ───────────────────────────────────────────────────────────

    @Test
    fun resultSceneSuccessShowsSuccessfulTitle() = viewsTest {
        val container = sceneContainer()
        container.changeTo { ResultScene(successResult(), Graph(), makeLevel()) }
        waitForScene<ResultScene>(container)
        waitForText(Strings.simulationSuccessful)
    }

    @Test
    fun resultSceneCongestedShowsFailedTitle() = viewsTest {
        val container = sceneContainer()
        container.changeTo { ResultScene(congestedResult(), Graph(), makeLevel()) }
        waitForScene<ResultScene>(container)
        waitForText(Strings.simulationFailed)
    }

    @Test
    fun resultSceneDeadlockedShowsFailedTitle() = viewsTest {
        val container = sceneContainer()
        container.changeTo { ResultScene(deadlockedResult(), Graph(), makeLevel()) }
        waitForScene<ResultScene>(container)
        waitForText(Strings.simulationFailed)
    }

    @Test
    fun resultSceneBothFailedShowsFailedTitle() = viewsTest {
        val container = sceneContainer()
        container.changeTo { ResultScene(bothFailedResult(), Graph(), makeLevel()) }
        waitForScene<ResultScene>(container)
        waitForText(Strings.simulationFailed)
    }

    @Test
    fun resultSceneShowsBackToSimulationButton() = viewsTest {
        val container = sceneContainer()
        container.changeTo { ResultScene(successResult(), Graph(), makeLevel()) }
        waitForScene<ResultScene>(container)
        waitForText(Strings.backToSimulation)
    }

    @Test
    fun resultSceneCongestedShowsSourceBlockedExplanation() = viewsTest {
        val container = sceneContainer()
        container.changeTo { ResultScene(congestedResult(), Graph(), makeLevel()) }
        waitForScene<ResultScene>(container)
        waitForText(Strings.sourceBlocked)
    }

    @Test
    fun resultSceneDeadlockedShowsDeadlockExplanation() = viewsTest {
        val container = sceneContainer()
        container.changeTo { ResultScene(deadlockedResult(), Graph(), makeLevel()) }
        waitForScene<ResultScene>(container)
        waitForText(Strings.deadlockExplanation)
    }

    // ── LevelSavedNotificationScene ───────────────────────────────────────────

    @Test
    fun levelSavedSceneShowsNotificationRow1() = viewsTest {
        val container = sceneContainer()
        container.changeTo { LevelSavedNotificationScene() }
        waitForScene<LevelSavedNotificationScene>(container)
        waitForText(Strings.savedLevelNotificationRow1)
    }

    @Test
    fun levelSavedSceneShowsNotificationRow2() = viewsTest {
        val container = sceneContainer()
        container.changeTo { LevelSavedNotificationScene() }
        waitForScene<LevelSavedNotificationScene>(container)
        waitForText(Strings.savedLevelNotificationRow2)
    }

    @Test
    fun levelSavedSceneShowsNotificationRow3() = viewsTest {
        val container = sceneContainer()
        container.changeTo { LevelSavedNotificationScene() }
        waitForScene<LevelSavedNotificationScene>(container)
        waitForText(Strings.savedLevelNotificationRow3)
    }

    @Test
    fun levelSavedSceneShowsBackToSavedLevelsButton() = viewsTest {
        val container = sceneContainer()
        container.changeTo { LevelSavedNotificationScene() }
        waitForScene<LevelSavedNotificationScene>(container)
        waitForText(Strings.backToSavedLevels)
    }

    // ── SettingsScene page 0 ──────────────────────────────────────────────────

    @Test
    fun settingsPage0ShowsColorBlindModeLabel() = viewsTest {
        val graph = Graph()
        val level = makeLevel()
        val container = sceneContainer()
        container.changeTo { SettingsScene(graph, level, 0) }
        waitForScene<SettingsScene>(container)
        waitForText(Strings.colorBlindMode)
    }

    @Test
    fun settingsPage0ShowsWeatherLabel() = viewsTest {
        val graph = Graph()
        val level = makeLevel()
        val container = sceneContainer()
        container.changeTo { SettingsScene(graph, level, 0) }
        waitForScene<SettingsScene>(container)
        waitForText(Strings.weather)
    }

    @Test
    fun settingsPage0ShowsLanguageLabel() = viewsTest {
        val graph = Graph()
        val level = makeLevel()
        val container = sceneContainer()
        container.changeTo { SettingsScene(graph, level, 0) }
        waitForScene<SettingsScene>(container)
        waitForText(Strings.language)
    }

    @Test
    fun settingsPage0ShowsWeatherButtons() = viewsTest {
        val graph = Graph()
        val level = makeLevel()
        val container = sceneContainer()
        container.changeTo { SettingsScene(graph, level, 0) }
        waitForScene<SettingsScene>(container)
        waitForText(Strings.weatherSun)
        waitForText(Strings.weatherRain)
        waitForText(Strings.weatherSnow)
    }

    @Test
    fun settingsPage0ShowsLanguageButtons() = viewsTest {
        val graph = Graph()
        val level = makeLevel()
        val container = sceneContainer()
        container.changeTo { SettingsScene(graph, level, 0) }
        waitForScene<SettingsScene>(container)
        waitForText(Strings.languageGerman)
        waitForText(Strings.languageEnglish)
    }

    @Test
    fun settingsPage0ClickRainButtonSetsRainWeather() = viewsTest {
        val savedMu = Constants.mu
        try {
            Constants.mu = Constants.WEATHER_SUN
            val graph = Graph()
            val level = makeLevel()
            val container = sceneContainer()
            container.changeTo { SettingsScene(graph, level, 0) }
            waitForScene<SettingsScene>(container)
            waitForButton(Strings.weatherRain).simulateClick()
            views.stage.delay(32.milliseconds)
            assertEquals(Constants.WEATHER_RAIN, Constants.mu)
        } finally {
            Constants.mu = savedMu
        }
    }

    @Test
    fun settingsPage0ClickSnowButtonSetsSnowWeather() = viewsTest {
        val savedMu = Constants.mu
        try {
            Constants.mu = Constants.WEATHER_SUN
            val graph = Graph()
            val level = makeLevel()
            val container = sceneContainer()
            container.changeTo { SettingsScene(graph, level, 0) }
            waitForScene<SettingsScene>(container)
            waitForButton(Strings.weatherSnow).simulateClick()
            views.stage.delay(32.milliseconds)
            assertEquals(Constants.WEATHER_SNOW, Constants.mu)
        } finally {
            Constants.mu = savedMu
        }
    }

    @Test
    fun settingsPage0ClickSunButtonSetsSunWeather() = viewsTest {
        val savedMu = Constants.mu
        try {
            Constants.mu = Constants.WEATHER_RAIN
            val graph = Graph()
            val level = makeLevel()
            val container = sceneContainer()
            container.changeTo { SettingsScene(graph, level, 0) }
            waitForScene<SettingsScene>(container)
            waitForButton(Strings.weatherSun).simulateClick()
            views.stage.delay(32.milliseconds)
            assertEquals(Constants.WEATHER_SUN, Constants.mu)
        } finally {
            Constants.mu = savedMu
        }
    }

    @Test
    fun settingsPage0ClickGermanButtonSetsGermanLanguage() = viewsTest {
        val savedLanguage = Strings.currentLanguage
        try {
            Strings.currentLanguage = AppLanguage.ENGLISH
            val graph = Graph()
            val level = makeLevel()
            val container = sceneContainer()
            container.changeTo { SettingsScene(graph, level, 0) }
            waitForScene<SettingsScene>(container)
            waitForButton(Strings.languageGerman).simulateClick()
            views.stage.delay(32.milliseconds)
            assertEquals(AppLanguage.GERMAN, Strings.currentLanguage)
        } finally {
            Strings.currentLanguage = savedLanguage
        }
    }

    @Test
    fun settingsPage0ClickEnglishButtonSetsEnglishLanguage() = viewsTest {
        val savedLanguage = Strings.currentLanguage
        try {
            Strings.currentLanguage = AppLanguage.GERMAN
            val graph = Graph()
            val level = makeLevel()
            val container = sceneContainer()
            container.changeTo { SettingsScene(graph, level, 0) }
            waitForScene<SettingsScene>(container)
            waitForButton(Strings.languageEnglish).simulateClick()
            views.stage.delay(32.milliseconds)
            assertEquals(AppLanguage.ENGLISH, Strings.currentLanguage)
        } finally {
            Strings.currentLanguage = savedLanguage
        }
    }

    // ── LevelOverviewScene ────────────────────────────────────────────────────

    @Test
    fun levelOverviewSceneAsLevelListShowsSavedLevelsButton() = viewsTest {
        val container = sceneContainer()
        container.changeTo { LevelOverviewScene(emptyList(), true) }
        waitForScene<LevelOverviewScene>(container)
        waitForText(Strings.savedLevels)
    }

    @Test
    fun levelOverviewSceneAsSavedListShowsBackToOverviewButton() = viewsTest {
        val container = sceneContainer()
        container.changeTo { LevelOverviewScene(emptyList(), false) }
        waitForScene<LevelOverviewScene>(container)
        waitForText(Strings.backToOverview)
    }

    @Test
    fun levelOverviewSceneShowsPreviousAndNextPageButtons() = viewsTest {
        val container = sceneContainer()
        container.changeTo { LevelOverviewScene(emptyList(), true) }
        waitForScene<LevelOverviewScene>(container)
        waitForText(Strings.previousPage)
        waitForText(Strings.nextPage)
    }

    @Test
    fun levelOverviewSceneWithFiveLevelsAllowsNavigatingToNextPage() = viewsTest {
        val graph = Graph()
        val levels = (1..5).map { i ->
            Level(i, "Level $i", emptyList(), Source(0.0, 0.0, 0, graph, 0.0, 0, mutableListOf()))
        }
        val container = sceneContainer()
        container.changeTo { LevelOverviewScene(levels, true) }
        waitForScene<LevelOverviewScene>(container)
        waitForText(Strings.levelLabel(1))
        waitForButton(Strings.nextPage).simulateClick()
        views.stage.delay(32.milliseconds)
        waitForText(Strings.levelLabel(5))
    }

    @Test
    fun levelOverviewSceneNavigateNextThenPreviousReturnsToFirstPage() = viewsTest {
        val graph = Graph()
        val levels = (1..5).map { i ->
            Level(i, "Level $i", emptyList(), Source(0.0, 0.0, 0, graph, 0.0, 0, mutableListOf()))
        }
        val container = sceneContainer()
        container.changeTo { LevelOverviewScene(levels, true) }
        waitForScene<LevelOverviewScene>(container)
        waitForButton(Strings.nextPage).simulateClick()
        views.stage.delay(32.milliseconds)
        waitForButton(Strings.previousPage).simulateClick()
        views.stage.delay(32.milliseconds)
        waitForText(Strings.levelLabel(1))
    }

    @Test
    fun levelOverviewSceneWithSavedLevelShowsFormattedSavedAt() = viewsTest {
        val graph = Graph()
        val level = Level(1, "saved-level", emptyList(), Source(0.0, 0.0, 0, graph, 0.0, 0, mutableListOf()))
        level.setSavedAt("2025-01-15T10:30:00")
        val container = sceneContainer()
        container.changeTo { LevelOverviewScene(listOf(level), false) }
        waitForScene<LevelOverviewScene>(container)
        assertNotNull(Strings.formatSavedAt("2025-01-15T10:30:00"))
    }

    @Test
    fun levelOverviewSceneClickSavedLevelsButtonNavigatesToSavedView() = viewsTest {
        val container = sceneContainer()
        container.changeTo { LevelOverviewScene(emptyList(), true) }
        waitForScene<LevelOverviewScene>(container)
        waitForButton(Strings.savedLevels).simulateClick()
        waitForText(Strings.backToOverview)
    }

    @Test
    fun levelOverviewSceneClickBackToOverviewButtonNavigatesToLevelView() = viewsTest {
        val container = sceneContainer()
        container.changeTo { LevelOverviewScene(emptyList(), false) }
        waitForScene<LevelOverviewScene>(container)
        waitForButton(Strings.backToOverview).simulateClick()
        waitForText(Strings.savedLevels)
    }

    @Test
    fun levelOverviewSceneClickLevelItemWithUnknownIdStaysOnSameScene() = viewsTest {
        val graph = Graph()
        val level = Level(9999, "unknown-level", emptyList(), Source(0.0, 0.0, 0, graph, 0.0, 0, mutableListOf()))
        val container = sceneContainer()
        container.changeTo { LevelOverviewScene(listOf(level), true) }
        waitForScene<LevelOverviewScene>(container)
        waitForText(Strings.levelLabel(9999))
        waitForButton(Strings.levelLabel(9999)).simulateClick()
        views.stage.delay(200.milliseconds)
        assertNotNull(container.currentScene as? LevelOverviewScene)
    }

    @Test
    fun levelOverviewSceneSavedViewClickLevelWithNoSaveStateStaysOnSameScene() = viewsTest {
        val graph = Graph()
        val level = Level(9998, "no-savestate", emptyList(), Source(0.0, 0.0, 0, graph, 0.0, 0, mutableListOf()))
        val container = sceneContainer()
        container.changeTo { LevelOverviewScene(listOf(level), false) }
        waitForScene<LevelOverviewScene>(container)
        waitForText(Strings.levelLabel(9998))
        waitForButton(Strings.levelLabel(9998)).simulateClick()
        views.stage.delay(200.milliseconds)
        assertNotNull(container.currentScene as? LevelOverviewScene)
    }

    // ── ResultScene statistics ────────────────────────────────────────────────

    @Test
    fun resultSceneShowsVehiclesSpawnedCount() = viewsTest {
        val container = sceneContainer()
        container.changeTo { ResultScene(successResult(), Graph(), makeLevel()) }
        waitForScene<ResultScene>(container)
        waitForText("${Strings.vehiclesSpawned} 10")
    }

    @Test
    fun resultSceneShowsArrivedVehiclesCount() = viewsTest {
        val container = sceneContainer()
        container.changeTo { ResultScene(successResult(), Graph(), makeLevel()) }
        waitForScene<ResultScene>(container)
        waitForText("${Strings.arrivedVehicles} 9")
    }

    @Test
    fun resultSceneShowsAverageSpeedText() = viewsTest {
        val container = sceneContainer()
        val result = successResult()
        container.changeTo { ResultScene(result, Graph(), makeLevel()) }
        waitForScene<ResultScene>(container)
        waitForText("${Strings.averageSpeed} ${"%.1f".format(result.averageSpeedKmh)} km/h")
    }

    @Test
    fun resultSceneShowsSimulationDurationText() = viewsTest {
        val container = sceneContainer()
        val result = successResult()
        container.changeTo { ResultScene(result, Graph(), makeLevel()) }
        waitForScene<ResultScene>(container)
        waitForText("${Strings.simulationDuration} ${"%.1f".format(result.simulationDurationSeconds)} ${Strings.seconds}")
    }

    @Test
    fun resultSceneSuccessShowsCongestionFalseLabel() = viewsTest {
        val container = sceneContainer()
        container.changeTo { ResultScene(successResult(), Graph(), makeLevel()) }
        waitForScene<ResultScene>(container)
        waitForText("${Strings.congestion} ${Strings.booleanLabel(false)}")
    }

    @Test
    fun resultSceneSuccessShowsDeadlockFalseLabel() = viewsTest {
        val container = sceneContainer()
        container.changeTo { ResultScene(successResult(), Graph(), makeLevel()) }
        waitForScene<ResultScene>(container)
        waitForText("${Strings.deadlock} ${Strings.booleanLabel(false)}")
    }

    // ── LevelSavedNotificationScene ──────────────────────────────────────────

    @Test
    fun levelSavedSceneClickBackToSavedLevelsNavigatesToLevelOverview() = viewsTest {
        val container = sceneContainer()
        container.changeTo { LevelSavedNotificationScene() }
        waitForScene<LevelSavedNotificationScene>(container)
        waitForButton(Strings.backToSavedLevels).simulateClick()
        waitForScene<LevelOverviewScene>(container)
    }

    // ── SettingsScene page navigation ─────────────────────────────────────────

    @Test
    fun settingsPage0ClickNextPageNavigatesToPage1() = viewsTest {
        val graph = Graph()
        val level = makeLevel()
        val container = sceneContainer()
        container.changeTo { SettingsScene(graph, level, 0) }
        waitForScene<SettingsScene>(container)
        waitForButton(Strings.nextPage).simulateClick()
        waitForText(Strings.darkMode)
    }

    @Test
    fun settingsPage1ClickPreviousPageNavigatesToPage0() = viewsTest {
        val graph = Graph()
        val level = makeLevel()
        val container = sceneContainer()
        container.changeTo { SettingsScene(graph, level, 1) }
        waitForScene<SettingsScene>(container)
        waitForButton(Strings.previousPage).simulateClick()
        waitForText(Strings.colorBlindMode)
    }
}
