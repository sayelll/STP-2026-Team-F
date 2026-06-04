package service

import korlibs.image.color.Colors
import korlibs.image.text.TextAlignment
import korlibs.korge.input.onClick
import korlibs.korge.view.*
import model.Source
import model.VehicleType
import utils.*
import kotlin.collections.*


class SourceConfigService(
    val source: Source,
    val color: String
) : Container() {

    var car = VehicleType("Car", 150.0, 10.0, 4.0, color)
    var bike = VehicleType("Bike", 130.0, 10.0, 2.0, color)
    var truck = VehicleType("Truck", 100.0, 10.0, 8.0, color)

    private var carContainer = VehicleRow(car, source, 10.0)
    private var bikeContainer = VehicleRow(bike, source, 30.0)
    private var truckContainer = VehicleRow(truck, source, 50.0)

    init {
        addChild(carContainer)
        addChild(bikeContainer)
        addChild(truckContainer)
    }

    fun update() {
        carContainer.update()
        bikeContainer.update()
        truckContainer.update()
    }

}

class VehicleRow(
    val type: VehicleType,
    val source: Source,
    posY: Double
) : Container() {

    lateinit var countText: Text

    init {
        container {
            val typeView = createVehicleView(type)
            addChild(typeView)
            typeView.position(25.0, posY + 8)
            countText = text(": " + source.getVehicleSpawnQueue().count { it == type }) {
                x = 45.0
                y = posY
                color = Colors.BLACK
            }

            createButton("+", 70.0, posY).apply {
                onClick {
                    source.addVehicle(type)
                    update()
                }
            }
            createButton("-", 85.0, posY).apply {
                onClick {
                    source.removeVehicle(type)
                    update()
                }
            }
        }
    }


    fun update() {
        countText.text = ": " + source.getVehicleSpawnQueue().count { it == type }
    }
}

private fun Container.createButton(label: String, x: Double, y: Double): Container {
    return container {
        circle(8.0, Colors["#9E9E9E"])
        text(label) {
            xy(4, 2)
            textSize = 16.0
            color = Colors.WHITE
        }
        position(x, y)
    }
}


fun Container.createVehicleView(type: VehicleType): Container {
    val len = type.getLength() * 4.8
    val width = len / 2
    val color = if (UI.colorBlind) Colors.WHITE else type.getColor().toRGBA()

    return container {
        when (type.getName()) {
            "Car" -> {
                solidRect(len, width * 0.8, color).position(-len / 2, -width * 0.4)
                solidRect(len * 0.5, width * 0.7, Colors.BLACK.withAd(0.5)).position(-len * 0.15, -width * 0.35)
            }

            "Bike" -> {
                val bikeWidth = width * 0.3
                solidRect(len, bikeWidth, color).position(-len / 2, -bikeWidth / 2)
                solidRect(len * 0.2, bikeWidth * 0.8, Colors.DARKSLATEGRAY).position(0.0, -bikeWidth / 2.5)
            }

            "Truck" -> {
                solidRect(len * 0.75, width, color).position(-len / 2, -width / 2)
                solidRect(len * 0.2, width * 0.9, Colors.DIMGRAY).position(len / 4, -width * 0.45)
                solidRect(len * 0.05, width * 0.8, Colors.LIGHTCYAN).position(len * 0.4, -width * 0.4)
            }
        }
        if (UI.colorBlind) {
            text(type.getColor().toRGBA().toLetter(), 18, Colors.BLACK, alignment = TextAlignment.MIDDLE_CENTER)
        }
    }
}
