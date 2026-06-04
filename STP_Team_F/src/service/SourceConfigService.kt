package service

import korlibs.image.color.Colors
import korlibs.image.text.TextAlignment
import korlibs.korge.input.onClick
import korlibs.korge.view.Container
import korlibs.korge.view.Text
import korlibs.korge.view.text
import model.Source
import model.VehicleType
import utils.localizedText
import kotlin.collections.*


class SourceConfigService(
    val source: Source,
    private val labelProvider: () -> String,
    val vehicleType: VehicleType? = null
) : Container() {

    var entryText: Text

    init {

        ///    Spawnrate
        if (vehicleType == null) {
            entryText = localizedText(
                { "${labelProvider()}: ${source.getSpawnRate()}" },
                16,
                Colors.BLACK,
                alignment = TextAlignment.BOTTOM_LEFT
            ) {
                x = 10.0
                y = 18.0
            }
            text("+") {
                x = 120.0
                y = 0.0
                color = Colors.BLACK

                onClick {
                    source.setSpawnRate(source.getSpawnRate() + 0.5)
                    update()
                }
            }
            text("-") {
                x = 140.0
                y = 0.0
                color = Colors.BLACK
                onClick {
                    source.setSpawnRate((source.getSpawnRate() - 0.5).coerceAtLeast(0.0))

                    update()
                }
            }
        } else {
            entryText = localizedText({
                "${labelProvider()}: ${source.getVehicleSpawnQueue().count { it == vehicleType }}"
            }, 16, Colors.BLACK, alignment = TextAlignment.BOTTOM_LEFT) {
                x = 10.0
                y = 18.0
            }
            text("+") {
                x = 120.0
                y = 0.0
                color = Colors.BLACK

                onClick {
                    source.addVehicle(vehicleType)
                    update(0)
                }
            }
            text("-") {
                x = 140.0
                y = 0.0
                color = Colors.BLACK
                onClick {
                    source.removeVehicle(vehicleType)
                    update(0)
                }
            }
        }


    }

    fun update() {
        entryText.text = "${labelProvider()}: ${source.getSpawnRate()}"
    }

    fun update(key: Int) {
        entryText.text = "${labelProvider()}: ${source.getVehicleSpawnQueue().count { it == vehicleType }}"
    }

}
