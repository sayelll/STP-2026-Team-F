package service

import korlibs.image.bitmap.Bitmap
import korlibs.image.color.Colors
import korlibs.image.text.TextAlignment
import korlibs.korge.view.Container
import korlibs.korge.view.container
import korlibs.korge.view.descendantsOfType
import korlibs.korge.view.position
import korlibs.korge.view.solidRect
import korlibs.korge.view.Text
import korlibs.korge.view.image
import korlibs.korge.view.size
import korlibs.korge.view.text
import korlibs.math.geom.Angle
import model.Vehicle
import model.VehicleType
import utils.UI
import utils.toLetter
import utils.toRGBA
import kotlin.math.cos
import kotlin.math.sin

class VehicleRenderer(
    private val pixelsPerMeter: Double,
    private val transform: GraphScreenTransform,

    private val blueMotorcycleBitmap: Bitmap? = null,
    private val redMotorcycleBitmap: Bitmap? = null,
    private val yellowMotorcycleBitmap: Bitmap? = null,
    private val greenMotorcycleBitmap: Bitmap? = null,
    private val greyMotorcycleBitmap: Bitmap? = null,

    private val blueCarBitmap: Bitmap? = null,
    private val redCarBitmap: Bitmap? = null,
    private val yellowCarBitmap: Bitmap? = null,
    private val greenCarBitmap: Bitmap? = null,
    private val greyCarBitmap: Bitmap? = null,

    private val blueTruckBitmap: Bitmap? = null,
    private val redTruckBitmap: Bitmap? = null,
    private val yellowTruckBitmap: Bitmap? = null,
    private val greenTruckBitmap: Bitmap? = null,
    private val greyTruckBitmap: Bitmap? = null
){
    fun Container.createVehicleView(vehicle: Vehicle): Container {
        val type = vehicle.getType()
        val len = type.getLength() * pixelsPerMeter
        val width = len / 2
        val color = if (UI.colorBlind) Colors.WHITE else vehicle.getColor().toRGBA()

        return container {
            when (type) {
                VehicleType.REDCAR -> drawCar(len, width, color, redCarBitmap)
                VehicleType.BLUECAR -> drawCar(len, width, color, blueCarBitmap)
                VehicleType.YELLOWCAR -> drawCar(len, width, color, yellowCarBitmap)
                VehicleType.GREENCAR -> drawCar(len, width, color, greenCarBitmap)

                VehicleType.REDMOTORCYCLE -> drawMotorcycle(len, width, color, redMotorcycleBitmap)
                VehicleType.BLUEMOTORCYCLE -> drawMotorcycle(len, width, color, blueMotorcycleBitmap)
                VehicleType.YELLOWMOTORCYCLE -> drawMotorcycle(len, width, color, yellowMotorcycleBitmap)
                VehicleType.GREENMOTORCYCLE -> drawMotorcycle(len, width, color, greenMotorcycleBitmap)

                VehicleType.REDTRUCK -> drawTruck(len, width, color, redTruckBitmap)
                VehicleType.BLUETRUCK -> drawTruck(len, width, color, blueTruckBitmap)
                VehicleType.YELLOWTRUCK -> drawTruck(len, width, color, yellowTruckBitmap)
                VehicleType.GREENTRUCK -> drawTruck(len, width, color, greenTruckBitmap)
            }

            if (UI.colorBlind) {
                text(vehicle.getColor().toRGBA().toLetter(), 18, Colors.BLACK, alignment = TextAlignment.MIDDLE_CENTER)
            }
        }
    }

    private fun Container.drawCar(
        len: Double,
        width: Double,
        color: korlibs.image.color.RGBA,
        bitmap: Bitmap?
    ) {
        if (bitmap != null) {
            image(bitmap) {
                size(len, width * 0.8)
                position(-len / 2, -width * 0.4)
                smoothing = true
            }
        } else {
            solidRect(len, width * 0.8, color).position(-len / 2, -width * 0.4)
            solidRect(len * 0.5, width * 0.7, Colors.BLACK.withAd(0.5)).position(-len * 0.15, -width * 0.35)
        }
    }

    private fun Container.drawMotorcycle(
        len: Double,
        width: Double,
        color: korlibs.image.color.RGBA,
        bitmap: Bitmap?
    ) {
        val visLen = len * 1.8
        val visWidth = width * 1.2

        if (bitmap != null) {
            image(bitmap) {
                size(visLen, visWidth)
                position(-visLen / 2, -visWidth / 2)
                smoothing = true
            }
        } else {
            solidRect(visLen, visWidth, color).position(-visLen / 2, -visWidth / 2)
            solidRect(visLen * 0.4, visWidth * 0.8, Colors.DARKSLATEGRAY).position(-visLen * 0.1, -visWidth * 0.4)
            solidRect(visLen * 0.15, visWidth * 0.6, Colors.LIGHTCYAN).position(visLen * 0.35, -visWidth * 0.3)
        }
    }

    private fun Container.drawTruck(
        len: Double,
        width: Double,
        color: korlibs.image.color.RGBA,
        bitmap: Bitmap?
    ) {
        if (bitmap != null) {
            image(bitmap) {
                size(len, width)
                position(-len / 2, -width / 2)
                smoothing = true
            }
        } else {
            solidRect(len * 0.75, width, color).position(-len / 2, -width / 2)
            solidRect(len * 0.2, width * 0.9, Colors.DIMGRAY).position(len / 4, -width * 0.45)
            solidRect(len * 0.05, width * 0.8, Colors.LIGHTCYAN).position(len * 0.4, -width * 0.4)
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
