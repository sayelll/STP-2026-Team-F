package service

import korlibs.image.color.Colors
import korlibs.korge.input.onClick
import korlibs.korge.view.Container
import korlibs.korge.view.Text
import korlibs.korge.view.text
import model.Source
import model.VehicleType
import kotlin.collections.*


class SourceConfigService(
    val source: Source,
    val label: String,
    val vehicleType: VehicleType? = null
) : Container() {

    var entryText: Text

    init {

        ///    Spawnrate
        if (vehicleType == null) {
            entryText = text("$label: " + source.getSpawnRate()) {
                x = 10.0
                y = 0.0
                color = Colors.BLACK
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
            entryText = text("$label: " + source.getVehicleSpawnQueue().count { it == vehicleType }) {
                x = 10.0
                y = 0.0
                color = Colors.BLACK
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
        entryText.text = "$label: " + source.getSpawnRate()
    }

    fun update(key: Int) {
        entryText.text = "$label: " + source.getVehicleSpawnQueue().count { it == vehicleType }

        println(vehicleType.toString())
    }

}

