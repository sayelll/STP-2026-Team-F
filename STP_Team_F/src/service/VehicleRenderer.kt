package service

import korlibs.image.color.Colors
import korlibs.image.text.TextAlignment
import korlibs.korge.view.Container
import korlibs.korge.view.container
import korlibs.korge.view.descendantsOfType
import korlibs.korge.view.position
import korlibs.korge.view.solidRect
import korlibs.korge.view.Text
import korlibs.korge.view.text
import korlibs.math.geom.Angle
import model.Vehicle
import utils.Colorization
import utils.Colorization.colorBlind
import utils.Colorization.toLetter
import utils.Colorization.toRGBA
import kotlin.math.cos
import kotlin.math.sin

class VehicleRenderer(
    private val pixelsPerMeter: Double,
    private val transform: GraphScreenTransform
) {
    fun Container.createVehicleView(vehicle: Vehicle): Container {
        val type = vehicle.getType()
        val len = type.getLength() * pixelsPerMeter
        val width = len / 2
        val color = if (colorBlind) Colorization.colorBlindObjective else vehicle.getColor().toRGBA()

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
            if (colorBlind) {
                text(vehicle.getColor().toLetter(), 18, Colorization.text, alignment = TextAlignment.MIDDLE_CENTER)
            }
        }
    }

    fun updateView(view: Container, vehicle: Vehicle) {
        val position = vehicle.getCurrentPosition()
        val angle = vehicle.getCurrentAngle()
        val letterOffset = 15

        view.position(transform.screenX(position.x), transform.screenY(position.y))
        view.rotation = Angle.fromRadians(angle)
        view.descendantsOfType<Text>().forEach { label ->
            label.x = -letterOffset * sin(angle)
            label.y = -letterOffset * cos(angle)
            label.rotation = Angle.fromRadians(-angle)
        }
    }
}
