package serviceTest

import korlibs.korge.scene.sceneContainer
import korlibs.korge.tests.ViewsForTesting
import korlibs.korge.view.container
import korlibs.korge.view.descendantsOfType
import korlibs.korge.view.View
import service.renderer.SimulationWeather
import utils.Constants
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class SimulationWeatherTest : ViewsForTesting() {

    private var savedMu = Constants.mu

    @BeforeTest
    fun saveMu() {
        savedMu = Constants.mu
    }

    @AfterTest
    fun restoreMu() {
        Constants.mu = savedMu
    }

    @Test
    fun simulateSunLeavesWeatherLayerEmpty() = viewsTest {
        val sc = sceneContainer()
        val weatherLayer = sc.container()
        val weather = SimulationWeather(weatherLayer)
        weather.simulateSun()
        assertEquals(0, weatherLayer.children.size)
    }

    @Test
    fun simulateRainAddsElementsToWeatherLayer() = viewsTest {
        val sc = sceneContainer()
        val weatherLayer = sc.container()
        val weather = SimulationWeather(weatherLayer)
        weather.simulateRain()
        assertTrue(weatherLayer.children.size > 0)
    }

    @Test
    fun simulateSnowAddsElementsToWeatherLayer() = viewsTest {
        val sc = sceneContainer()
        val weatherLayer = sc.container()
        val weather = SimulationWeather(weatherLayer)
        weather.simulateSnow()
        assertTrue(weatherLayer.children.size > 0)
    }

    @Test
    fun simulateSunAfterRainClearsAllElements() = viewsTest {
        val sc = sceneContainer()
        val weatherLayer = sc.container()
        val weather = SimulationWeather(weatherLayer)
        weather.simulateRain()
        assertTrue(weatherLayer.children.size > 0, "Rain should add elements")
        weather.simulateSun()
        assertEquals(0, weatherLayer.children.size)
    }

    @Test
    fun simulateSnowAfterRainClearsRainAndAddsSnow() = viewsTest {
        val sc = sceneContainer()
        val weatherLayer = sc.container()
        val weather = SimulationWeather(weatherLayer)
        weather.simulateRain()
        val rainCount = weatherLayer.children.size
        weather.simulateSnow()
        val snowCount = weatherLayer.children.size
        assertTrue(rainCount > 0, "Rain should add elements")
        assertTrue(snowCount > 0, "Snow should add elements")
    }

    @Test
    fun applyCurrentWeatherSunClearsWeatherLayer() = viewsTest {
        Constants.mu = Constants.WEATHER_SUN
        val sc = sceneContainer()
        val weatherLayer = sc.container()
        val weather = SimulationWeather(weatherLayer)
        weather.simulateRain()
        weather.applyCurrentWeather()
        assertEquals(0, weatherLayer.children.size)
    }

    @Test
    fun applyCurrentWeatherRainAddsElements() = viewsTest {
        Constants.mu = Constants.WEATHER_RAIN
        val sc = sceneContainer()
        val weatherLayer = sc.container()
        val weather = SimulationWeather(weatherLayer)
        weather.applyCurrentWeather()
        assertTrue(weatherLayer.children.size > 0)
    }

    @Test
    fun applyCurrentWeatherSnowAddsElements() = viewsTest {
        Constants.mu = Constants.WEATHER_SNOW
        val sc = sceneContainer()
        val weatherLayer = sc.container()
        val weather = SimulationWeather(weatherLayer)
        weather.applyCurrentWeather()
        assertTrue(weatherLayer.children.size > 0)
    }
}
