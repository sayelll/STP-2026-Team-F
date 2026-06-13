package service

import korlibs.image.bitmap.Bitmap
import korlibs.image.color.Colors
import korlibs.image.color.RGBA
import korlibs.image.text.TextAlignment
import korlibs.korge.view.Container
import korlibs.korge.view.Text
import korlibs.korge.view.container
import korlibs.korge.view.descendantsOfType
import korlibs.korge.view.image
import korlibs.korge.view.position
import korlibs.korge.view.size
import korlibs.korge.view.solidRect
import korlibs.korge.view.text
import korlibs.math.geom.Angle
import model.Vehicle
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
) {
    fun Container.createVehicleView(vehicle: Vehicle): Container {
        val type = vehicle.getType()
        val len = type.getLength() * pixelsPerMeter
        val width = len / 2
        val color = if (UI.colorBlind) Colors.WHITE else vehicle.getColor().toRGBA()

        return container {
            when (type.getName()) {
                "Car" -> drawCar(len, width, color, bitmapForCar(vehicle.getColor()))
                "Motorcycle", "Bike" -> drawMotorcycle(len, width, color, bitmapForMotorcycle(vehicle.getColor()))
                "Truck" -> drawTruck(len, width, color, bitmapForTruck(vehicle.getColor()))
                else -> drawCar(len, width, color, greyCarBitmap)
            }

            if (UI.colorBlind) {
                text(
                    vehicle.getColor().toRGBA().toLetter(),
                    18,
                    Colors.BLACK,
                    alignment = TextAlignment.MIDDLE_CENTER
                )
            }
        }
    }

    private fun bitmapForCar(color: String): Bitmap? {
        return when (color.lowercase()) {
            "blue" -> blueCarBitmap
            "red" -> redCarBitmap
            "yellow" -> yellowCarBitmap
            "green" -> greenCarBitmap
            else -> greyCarBitmap
        }
    }

    private fun bitmapForMotorcycle(color: String): Bitmap? {
        return when (color.lowercase()) {
            "blue" -> blueMotorcycleBitmap
            "red" -> redMotorcycleBitmap
            "yellow" -> yellowMotorcycleBitmap
            "green" -> greenMotorcycleBitmap
            else -> greyMotorcycleBitmap
        }
    }

    private fun bitmapForTruck(color: String): Bitmap? {
        return when (color.lowercase()) {
            "blue" -> blueTruckBitmap
            "red" -> redTruckBitmap
            "yellow" -> yellowTruckBitmap
            "green" -> greenTruckBitmap
            else -> greyTruckBitmap
        }
    }

    private fun Container.drawCar(
        len: Double,
        width: Double,
        color: RGBA,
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
            solidRect(len * 0.5, width * 0.7, Colors.BLACK.withAd(0.5))
                .position(-len * 0.15, -width * 0.35)
        }
    }

    private fun Container.drawMotorcycle(
        len: Double,
        width: Double,
        color: RGBA,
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
            solidRect(visLen * 0.4, visWidth * 0.8, Colors.DARKSLATEGRAY)
                .position(-visLen * 0.1, -visWidth * 0.4)
            solidRect(visLen * 0.15, visWidth * 0.6, Colors.LIGHTCYAN)
                .position(visLen * 0.35, -visWidth * 0.3)
        }
    }

    private fun Container.drawTruck(
        len: Double,
        width: Double,
        color: RGBA,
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
            solidRect(len * 0.2, width * 0.9, Colors.DIMGRAY)
                .position(len / 4, -width * 0.45)
            solidRect(len * 0.05, width * 0.8, Colors.LIGHTCYAN)
                .position(len * 0.4, -width * 0.4)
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
