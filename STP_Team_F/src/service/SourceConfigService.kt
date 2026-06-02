package service

import korlibs.image.color.Colors
import korlibs.image.text.TextAlignment
import korlibs.korge.input.onClick
import korlibs.korge.view.Container
import korlibs.korge.view.Text
import korlibs.korge.view.container
import korlibs.korge.view.position
import korlibs.korge.view.solidRect
import korlibs.korge.view.text
import korlibs.korge.view.xy
import model.Source
import model.VehicleType
import utils.UI
import utils.toLetter
import utils.toRGBA
import kotlin.collections.*


class SourceConfigService(
    val source: Source,
    val color: String
) : Container() {

    var carText: Text
    var bikeText: Text
    var truckText: Text

    val car = defineColor(color, 1)
    val bike = defineColor(color, 2)
    val truck = defineColor(color, 3)

    init {

        //Background of the Container
        /*
        roundRect(
            Size(300.0, 250.0),
            RectCorners(8.0, 8.0, 8.0, 8.0),
            Colors.LIGHTGRAY
        )

         */

        // Render Car Setting

        val carView = createVehicleView(car).apply { x = 25.0; y = 10.0 }

        carText = text(":   " + source.getVehicleSpawnQueue().count { it == car }.toString(), 18).apply {
            xy(45, 3)
            color = Colors.BLACK
        }

        text("+", 18) {
            x = 80.0
            y = 3.0
            color = Colors.BLACK
            onClick {
                source.addVehicle(car)
                update()
            }
        }

        text("-", 18) {
            x = 100.0
            y = 3.0
            color = Colors.BLACK
            onClick {
                source.removeVehicle(car)
                update()
            }
        }

        // Render Bike Setting

        val bikeView = createVehicleView(bike).apply { x = 25.0; y = 30.0 }

        bikeText = text(":   " + source.getVehicleSpawnQueue().count { it == bike }.toString(), 18).apply {
            xy(45, 22)
            color = Colors.BLACK
        }

        text("+", 18) {
            x = 80.0
            y = 22.0
            color = Colors.BLACK
            onClick {
                source.addVehicle(bike)
                update()
            }
        }

        text("-", 18) {
            x = 100.0
            y = 22.0
            color = Colors.BLACK
            onClick {
                source.removeVehicle(bike)
                update()
            }
        }

        // Render Truck Setting

        val truckView = createVehicleView(truck).apply { x = 25.0; y = 50.0 }
        truckText = text(":   " + source.getVehicleSpawnQueue().count { it == truck }.toString(), 18).apply {
            xy(45, 42)
            color = Colors.BLACK
        }

        text("+", 18) {
            x = 80.0
            y = 42.0
            color = Colors.BLACK
            onClick {
                source.addVehicle(truck)
                update()
            }
        }

        text("-", 18) {
            x = 100.0
            y = 42.0
            color = Colors.BLACK
            onClick {
                source.removeVehicle(truck)
                update()
            }
        }


    }

    fun update() {
        carText.text = ":   " + source.getVehicleSpawnQueue().count { it == car }.toString()
        bikeText.text = ":   " + source.getVehicleSpawnQueue().count { it == bike }.toString()
        truckText.text = ":   " + source.getVehicleSpawnQueue().count { it == truck }.toString()
    }
}

fun defineColor(
    color: String,
    code: Number
): VehicleType {
    var vehicleType: VehicleType
    when (color) {
        "red" -> {
            when (code) {
                1 -> vehicleType = VehicleType.REDCAR
                2 -> vehicleType = VehicleType.REDMOTORCYCLE
                else -> vehicleType = VehicleType.REDTRUCK
            }
        }

        "blue" -> {
            when (code) {
                1 -> vehicleType = VehicleType.BLUECAR
                2 -> vehicleType = VehicleType.BLUEMOTORCYCLE
                else -> vehicleType = VehicleType.BLUETRUCK
            }
        }

        "yellow" -> {
            when (code) {
                1 -> vehicleType = VehicleType.YELLOWCAR
                2 -> vehicleType = VehicleType.YELLOWMOTORCYCLE
                else -> vehicleType = VehicleType.YELLOWTRUCK
            }
        }

        "green" -> {
            when (code) {
                1 -> vehicleType = VehicleType.GREENCAR
                2 -> vehicleType = VehicleType.GREENMOTORCYCLE
                else -> vehicleType = VehicleType.GREENTRUCK
            }
        }

        else -> {
            when (code) {
                1 -> vehicleType = VehicleType.REDCAR
                2 -> vehicleType = VehicleType.REDMOTORCYCLE
                else -> vehicleType = VehicleType.REDTRUCK
            }
        }
    }
    return vehicleType
}


fun Container.createVehicleView(type: VehicleType): Container {
    val len = type.getLength() * 4.8
    val width = len / 2
    val color = if (UI.colorBlind) Colors.WHITE else type.getColor().toRGBA()

    return container {
        when (type) {
            VehicleType.REDCAR -> {
                solidRect(len, width * 0.8, color).position(-len / 2, -width * 0.4)
                solidRect(len * 0.5, width * 0.7, Colors.BLACK.withAd(0.5)).position(-len * 0.15, -width * 0.35)
            }

            VehicleType.REDMOTORCYCLE -> {
                val bikeWidth = width * 0.3
                solidRect(len, bikeWidth, color).position(-len / 2, -bikeWidth / 2)
                solidRect(len * 0.2, bikeWidth * 0.8, Colors.DARKSLATEGRAY).position(0.0, -bikeWidth / 2.5)
            }

            VehicleType.REDTRUCK -> {
                solidRect(len * 0.75, width, color).position(-len / 2, -width / 2)
                solidRect(len * 0.2, width * 0.9, Colors.DIMGRAY).position(len / 4, -width * 0.45)
                solidRect(len * 0.05, width * 0.8, Colors.LIGHTCYAN).position(len * 0.4, -width * 0.4)
            }

            VehicleType.BLUEMOTORCYCLE -> {
                val bikeWidth = width * 0.3
                solidRect(len, bikeWidth, color).position(-len / 2, -bikeWidth / 2)
                solidRect(len * 0.2, bikeWidth * 0.8, Colors.DARKSLATEGRAY).position(0.0, -bikeWidth / 2.5)
            }

            VehicleType.BLUETRUCK -> {
                solidRect(len * 0.75, width, color).position(-len / 2, -width / 2)
                solidRect(len * 0.2, width * 0.9, Colors.DIMGRAY).position(len / 4, -width * 0.45)
                solidRect(len * 0.05, width * 0.8, Colors.LIGHTCYAN).position(len * 0.4, -width * 0.4)
            }

            VehicleType.BLUECAR -> {
                solidRect(len, width * 0.8, color).position(-len / 2, -width * 0.4)
                solidRect(len * 0.5, width * 0.7, Colors.BLACK.withAd(0.5)).position(-len * 0.15, -width * 0.35)
            }

            VehicleType.YELLOWMOTORCYCLE -> {
                val bikeWidth = width * 0.3
                solidRect(len, bikeWidth, color).position(-len / 2, -bikeWidth / 2)
                solidRect(len * 0.2, bikeWidth * 0.8, Colors.DARKSLATEGRAY).position(0.0, -bikeWidth / 2.5)
            }

            VehicleType.YELLOWTRUCK -> {
                solidRect(len * 0.75, width, color).position(-len / 2, -width / 2)
                solidRect(len * 0.2, width * 0.9, Colors.DIMGRAY).position(len / 4, -width * 0.45)
                solidRect(len * 0.05, width * 0.8, Colors.LIGHTCYAN).position(len * 0.4, -width * 0.4)
            }

            VehicleType.YELLOWCAR -> {
                solidRect(len, width * 0.8, color).position(-len / 2, -width * 0.4)
                solidRect(len * 0.5, width * 0.7, Colors.BLACK.withAd(0.5)).position(-len * 0.15, -width * 0.35)
            }

            VehicleType.GREENMOTORCYCLE -> {
                val bikeWidth = width * 0.3
                solidRect(len, bikeWidth, color).position(-len / 2, -bikeWidth / 2)
                solidRect(len * 0.2, bikeWidth * 0.8, Colors.DARKSLATEGRAY).position(0.0, -bikeWidth / 2.5)
            }

            VehicleType.GREENTRUCK -> {
                solidRect(len * 0.75, width, color).position(-len / 2, -width / 2)
                solidRect(len * 0.2, width * 0.9, Colors.DIMGRAY).position(len / 4, -width * 0.45)
                solidRect(len * 0.05, width * 0.8, Colors.LIGHTCYAN).position(len * 0.4, -width * 0.4)
            }

            VehicleType.GREENCAR -> {
                solidRect(len, width * 0.8, color).position(-len / 2, -width * 0.4)
                solidRect(len * 0.5, width * 0.7, Colors.BLACK.withAd(0.5)).position(-len * 0.15, -width * 0.35)
            }
        }
        if (UI.colorBlind) {
            text(
                type.getColor().toRGBA().toLetter(),
                18,
                Colors.BLACK,
                alignment = TextAlignment.MIDDLE_CENTER
            )
        }
    }
}
