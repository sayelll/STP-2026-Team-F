package service.renderer

import korlibs.image.color.Colors
import korlibs.io.lang.CloseableCancellable
import korlibs.io.lang.cancel
import korlibs.korge.view.Container
import korlibs.korge.view.addUpdater
import korlibs.korge.view.circle
import korlibs.korge.view.graphics
import korlibs.korge.view.position
import korlibs.math.geom.vector.StrokeInfo
import utils.Constants
import utils.UI
import kotlin.random.Random
import kotlin.time.DurationUnit

class SimulationWeather(
    private val weatherLayer: Container
) {
    private var rainUpdater: CloseableCancellable? = null
    private var snowUpdater: CloseableCancellable? = null

    fun applyCurrentWeather() {
        when (Constants.mu) {
            Constants.WEATHER_RAIN -> simulateRain()
            Constants.WEATHER_SNOW -> simulateSnow()
            else -> simulateSun()
        }
    }

    fun simulateSun() {
        clearWeather()
    }

    fun simulateRain() {
        clearWeather()

        val random = Random(17)
        val drops = List(70) {
            weatherLayer.graphics {
                stroke(Colors["#7db7ff"].withAd(0.55), StrokeInfo(thickness = 2.0)) {
                    moveTo(0.0, 0.0)
                    lineTo(-8.0, 24.0)
                }
            }.position(
                random.nextDouble(0.0, UI.WINDOW_WIDTH.toDouble()),
                random.nextDouble(-UI.WINDOW_HEIGHT.toDouble(), UI.WINDOW_HEIGHT.toDouble())
            )
        }

        rainUpdater = weatherLayer.addUpdater { dt ->
            val fallDistance = dt.toDouble(DurationUnit.SECONDS) * 420.0
            drops.forEachIndexed { index, drop ->
                drop.y += fallDistance
                drop.x -= fallDistance * 0.25

                if (drop.y > UI.WINDOW_HEIGHT + 30.0) {
                    drop.y = -30.0 - random.nextDouble(0.0, 120.0)
                    drop.x = (index * 37.0 + random.nextDouble(0.0, 80.0)) % UI.WINDOW_WIDTH
                }
                if (drop.x < -30.0) {
                    drop.x += UI.WINDOW_WIDTH + 60.0
                }
            }
        }
    }

    fun simulateSnow() {
        clearWeather()

        val random = Random(29)
        val flakes = List(85) {
            weatherLayer.circle(random.nextDouble(1.5, 3.8), Colors.WHITE.withAd(random.nextDouble(0.65, 0.95))) {
                position(
                    random.nextDouble(0.0, UI.WINDOW_WIDTH.toDouble()),
                    random.nextDouble(-UI.WINDOW_HEIGHT.toDouble(), UI.WINDOW_HEIGHT.toDouble())
                )
            }
        }

        snowUpdater = weatherLayer.addUpdater { dt ->
            val seconds = dt.toDouble(DurationUnit.SECONDS)
            flakes.forEachIndexed { index, flake ->
                flake.y += seconds * random.nextDouble(55.0, 120.0)
                flake.x += seconds * random.nextDouble(-18.0, 18.0)

                if (flake.y > UI.WINDOW_HEIGHT + 20.0) {
                    flake.y = -20.0 - random.nextDouble(0.0, 80.0)
                    flake.x = (index * 41.0 + random.nextDouble(0.0, 100.0)) % UI.WINDOW_WIDTH
                }
                if (flake.x < -20.0) {
                    flake.x += UI.WINDOW_WIDTH + 40.0
                } else if (flake.x > UI.WINDOW_WIDTH + 20.0) {
                    flake.x -= UI.WINDOW_WIDTH + 40.0
                }
            }
        }
    }

    private fun clearWeather() {
        rainUpdater?.cancel()
        rainUpdater = null
        snowUpdater?.cancel()
        snowUpdater = null
        weatherLayer.removeChildren()
    }
}
