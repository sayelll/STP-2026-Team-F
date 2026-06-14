package service

import korlibs.image.bitmap.Bitmap
import korlibs.image.color.Colors
import korlibs.image.color.RGBA
import korlibs.image.text.TextAlignment
import korlibs.korge.input.onClick
import korlibs.korge.view.*
import korlibs.korge.view.align.centerOn
import korlibs.math.geom.RectCorners
import korlibs.math.geom.Size2D
import model.Source
import model.VehicleType
import utils.*
import kotlin.collections.*

class SourceConfigService(
    val source: Source,
    private val vehicleBitmaps: VehicleBitmaps = VehicleBitmaps()
) : Container() {

    companion object {
        private var activeInstance: SourceConfigService? = null

        fun closeAll() {
            activeInstance?.visible = false
            activeInstance = null
        }
    }

    val redService = VehicleColorService(source, "red", vehicleBitmaps)
    val blueService = VehicleColorService(source, "blue", vehicleBitmaps)
    val yellowService = VehicleColorService(source, "yellow", vehicleBitmaps)
    val greenService = VehicleColorService(source, "green", vehicleBitmaps)

    init {
        visible = false
        val positions = definePosition(source.getScreenX(), source.getScreenY())
        position(positions.first, positions.second)

        roundRect(Size2D(350.0, 95.0), RectCorners(8.0), Colors.LIGHTGRAY)

        if (UI.colorBlind) {
            val colorBar = container {
                circle(radius = 8.0) {
                    val label = text(redService.color.toRGBA().toLetter(), 12, Colors.BLACK, alignment = TextAlignment.MIDDLE_CENTER)
                    label.position(8.0, 8.5)
                    label.centerOn(this)
                    x = 5.0; y = 5.5; fill = Colors.WHITE
                    onClick { toggleVisibility(redService) }
                }

                circle(radius = 8.0) {
                    val label = text(blueService.color.toRGBA().toLetter(), 12, Colors.BLACK, alignment = TextAlignment.MIDDLE_CENTER)
                    label.position(8.0, 8.5)
                    label.centerOn(this)

                    x = 25.0; y = 5.5; fill = Colors.WHITE
                    onClick { toggleVisibility(blueService) }
                }

                circle(radius = 8.0) {
                    val label = text(greenService.color.toRGBA().toLetter(), 12, Colors.BLACK, alignment = TextAlignment.MIDDLE_CENTER)
                    label.position(8.0, 8.5)
                    label.centerOn(this)

                    x = 45.0; y = 5.5; fill = Colors.WHITE
                    onClick { toggleVisibility(greenService) }
                }
                circle(radius = 8.0) {
                    val label = text(yellowService.color.toRGBA().toLetter(), 12, Colors.BLACK, alignment = TextAlignment.MIDDLE_CENTER)
                    label.position(8.0, 8.5)
                    label.centerOn(this)

                    x = 65.0; y = 5.5; fill = Colors.WHITE

                    onClick { toggleVisibility(yellowService) }
                }
            }
            addChild(colorBar)
        } else {
            val colorBar = container {
                circle(radius = 8.0) {
                    x = 5.0; y = 5.5; fill = Colors.RED
                    onClick { toggleVisibility(redService) }
                }

                circle(radius = 8.0) {
                    x = 25.0; y = 5.5; fill = Colors.BLUE
                    onClick { toggleVisibility(blueService) }
                }
                circle(radius = 8.0) {
                    x = 45.0; y = 5.5; fill = Colors.YELLOW
                    onClick { toggleVisibility(yellowService) }
                }
                circle(radius = 8.0) {
                    x = 65.0; y = 5.5; fill = Colors.GREEN
                    onClick { toggleVisibility(greenService) }
                }
            }
            addChild(colorBar)
        }

        addChild(redService)
        addChild(blueService)
        addChild(greenService)
        addChild(yellowService)
    }

    fun show() {
        closeAll()
        visible = true
        activeInstance = this
    }

    fun toggleVisibility(selected: Container) {
        val newVisibility = !selected.visible

        redService.visible = false
        blueService.visible = false
        yellowService.visible = false
        greenService.visible = false

        selected.visible = newVisibility
    }

    fun definePosition(posX: Double, posY: Double): Pair<Double, Double> {
        val x = if (posX <= 350.0) {
            posX
        } else {
            posX - 360.0
        }

        val y: Double = if (posY <= 110.0) {
            posY
        } else {
            posY - 120.0
        }
        return Pair(x, y)
    }
}

class VehicleColorService(
    val source: Source,
    val color: String,
    private val vehicleBitmaps: VehicleBitmaps
) : Container() {
    private var car =
        source.getVehicleSpawnQueue().find { it.getName() == "Car" && it.getColor() == color } ?: VehicleType(
            "Car",
            4.0,
            color,
            150.0,
            10.0,
            30.0,
            1.0
        )

    private var bike =
        source.getVehicleSpawnQueue().find { it.getName() == "Bike" && it.getColor() == color } ?: VehicleType(
            "Bike",
            2.0,
            color,
            130.0,
            10.0,
            30.0,
            1.0
        )
    private var truck =
        source.getVehicleSpawnQueue().find { it.getName() == "Truck" && it.getColor() == color } ?: VehicleType(
            "Truck",
            8.0,
            color,
            100.0,
            10.0,
            30.0,
            1.0
        )

    fun updateVisibility(value: VehicleRow) {
        val newVal = !value.getTypeValues().visible
        rows.forEach { it.getTypeValues().visible = false }

        value.getTypeValues().visible = newVal
    }

    private val rows = listOf(
        VehicleRow(car, source, 30.0, 30.0, vehicleBitmaps).apply {
            this.view.onClick {
                updateVisibility(this)
            }
        },
        VehicleRow(bike, source, 50.0, 30.0, vehicleBitmaps).apply {
            this.view.onClick {
                updateVisibility(this)
            }
        },
        VehicleRow(truck, source, 70.0, 30.0, vehicleBitmaps).apply {
            this.view.onClick {
                updateVisibility(this)
            }
        }
    )

    init {
        visible = false
        rows.forEach {
            addChild(it)
        }

        solidRect(Size2D(3.0, 60.0), Colors.BLACK).position(105.0, 30.0)
    }
}

class VehicleRow(
    val type: VehicleType,
    val source: Source,
    val posY: Double,
    val configPos: Double,
    private val vehicleBitmaps: VehicleBitmaps
) : Container() {

    val countText: Text = localizedText(
        { ": ${source.getVehicleSpawnQueue().count { it == type }}" },
        14,
        Colors.BLACK,
        alignment = TextAlignment.TOP_LEFT
    ) {
        x = 45.0
        y = posY
    }
    var view: Container = createVehicleView(type, vehicleBitmaps)
    private val typeValues = ValueContainer(type, configPos, vehicleBitmaps)

    init {
        view.position(25.0, posY + 8)
        addChild(view)

        val plus = createButton("+", 70.0, posY)
        val minus = createButton("-", 85.0, posY)

        addChild(plus)
        addChild(minus)

        plus.onClick {
            source.addVehicle(type)
        }

        minus.onClick {
            source.removeVehicle(type)
        }
        addChild(typeValues)
    }

    fun getTypeValues(): ValueContainer = typeValues
}

class ValueContainer(
    private var type: VehicleType,
    private val posY: Double,
    private val vehicleBitmaps: VehicleBitmaps
) : Container() {

    private val maxAccelText: Text = localizedText(
        { "${Strings.sourceConfigAcceleration}: ${type.getMaxAcceleration()} km/h^2" },
        14,
        Colors.BLACK,
        alignment = TextAlignment.TOP_LEFT
    ) {
        x = 15.0
        y = posY
    }
    private val maxSpeedText: Text = localizedText(
        { "${Strings.sourceConfigMaxSpeed}: ${type.getMaxSpeed()} km/h" },
        14,
        Colors.BLACK,
        alignment = TextAlignment.TOP_LEFT
    ) {
        x = 15.0
        y = posY + 15.0
    }
    private val startSpeedText: Text = localizedText(
        { "${Strings.sourceConfigStartSpeed}: ${type.getStartSpeed()} km/h" },
        14,
        Colors.BLACK,
        alignment = TextAlignment.TOP_LEFT
    ) {
        x = 15.0
        y = posY + 30.0
    }
    private val timeDiffText: Text = localizedText(
        { "${Strings.sourceConfigSpawnInterval}: ${type.getTimeDiff()} ${Strings.sourceConfigSecondsUnit}" },
        14,
        Colors.BLACK,
        alignment = TextAlignment.TOP_LEFT
    ) {
        x = 15.0
        y = posY + 45.0
    }

    var view: Container

    init {
        visible = false
        position(100.0, 0.0)

        view = createVehicleView(type, vehicleBitmaps).position(100.0, posY - 20.0)

        val plusAccel = createButton("+", 210.0, posY, 6.0)
        val minusAccel = createButton("-", 225.0, posY, 6.0)

        addChild(plusAccel)
        addChild(minusAccel)

        plusAccel.onClick { type.setMaxAcceleration(type.getMaxAcceleration() + 10.0) }
        minusAccel.onClick { type.setMaxAcceleration((type.getMaxAcceleration() - 10.0).coerceAtLeast(0.0)) }

        val plusMaxSpeed = createButton("+", 210.0, posY + 15.0, 6.0)
        val minusMaxSpeed = createButton("-", 225.0, posY + 15.0, 6.0)

        addChild(plusMaxSpeed)
        addChild(minusMaxSpeed)

        plusMaxSpeed.onClick { type.setMaxSpeed(type.getMaxSpeed() + 10.0) }
        minusMaxSpeed.onClick { type.setMaxSpeed((type.getMaxSpeed() - 10.0).coerceAtLeast(0.0)) }

        val plusStartSpeed = createButton("+", 210.0, posY + 30.0, 6.0)
        val minusStartSpeed = createButton("-", 225.0, posY + 30.0, 6.0)

        addChild(plusStartSpeed)
        addChild(minusStartSpeed)

        plusStartSpeed.onClick { type.setStartSpeed(type.getStartSpeed() + 10.0) }
        minusStartSpeed.onClick { type.setStartSpeed((type.getStartSpeed() - 10.0).coerceAtLeast(0.0)) }

        val plusTimeDiff = createButton("+", 210.0, posY + 45.0, 6.0)
        val minusTimeDiff = createButton("-", 225.0, posY + 45.0, 6.0)

        addChild(plusTimeDiff)
        addChild(minusTimeDiff)

        plusTimeDiff.onClick { type.setTimeDiff(type.getTimeDiff() + 0.5) }
        minusTimeDiff.onClick { type.setTimeDiff((type.getTimeDiff() - 0.5).coerceAtLeast(0.5)) }
    }
}

//
//  Helping Methods
//
private fun Container.createButton(label: String, x: Double, y: Double, size: Double = 8.0): Container {
    return container {
        circle(size, Colors["#9E9E9E"])
        text(label) {
            xy(size / 2.0 + 1, size / 2.0 - 2)
            textSize = 14.0
            color = Colors.WHITE
        }
        position(x, y)
    }
}

fun Container.createVehicleView(
    type: VehicleType,
    vehicleBitmaps: VehicleBitmaps
): Container {
    val len = type.getLength() * 4.8
    val width = len / 2
    val color = if (UI.colorBlind) Colors.WHITE else type.getColor().toRGBA()
    val bitmap = bitmapForVehicle(type, vehicleBitmaps)

    return container {
        if (bitmap != null) {
            image(bitmap) {
                when (type.getName()) {
                    "Bike", "Motorcycle" -> {
                        val visLen = len * 1.8
                        val visWidth = width * 1.2
                        size(visLen, visWidth)
                        position(-visLen / 2, -visWidth / 2)
                    }
                    "Truck" -> {
                        size(len, width)
                        position(-len / 2, -width / 2)
                    }
                    else -> {
                        size(len, width * 0.8)
                        position(-len / 2, -width * 0.4)
                    }
                }
                smoothing = true
            }
        } else {
            when (type.getName()) {
                "Car" -> {
                    solidRect(len, width * 0.8, color).position(-len / 2, -width * 0.4)
                    solidRect(len * 0.5, width * 0.7, Colors.BLACK.withAd(0.5)).position(-len * 0.15, -width * 0.35)
                }

                "Bike", "Motorcycle" -> {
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
        }
        if (UI.colorBlind) {
            text(type.getColor().toRGBA().toLetter(), 12, Colors.BLACK, alignment = TextAlignment.MIDDLE_RIGHT)
        }
    }
}

private fun bitmapForVehicle(
    type: VehicleType,
    vehicleBitmaps: VehicleBitmaps
): Bitmap? {
    return when (type.getName()) {
        "Car" -> bitmapForCar(type.getColor(), vehicleBitmaps)
        "Bike", "Motorcycle" -> bitmapForMotorcycle(type.getColor(), vehicleBitmaps)
        "Truck" -> bitmapForTruck(type.getColor(), vehicleBitmaps)
        else -> null
    }
}

private fun bitmapForCar(color: String, vehicleBitmaps: VehicleBitmaps): Bitmap? {
    if (UI.colorBlind) return vehicleBitmaps.whiteCarBitmap

    return when (color.lowercase()) {
        "blue" -> vehicleBitmaps.blueCarBitmap
        "red" -> vehicleBitmaps.redCarBitmap
        "yellow" -> vehicleBitmaps.yellowCarBitmap
        "green" -> vehicleBitmaps.greenCarBitmap
        else -> vehicleBitmaps.whiteCarBitmap
    }
}

private fun bitmapForMotorcycle(color: String, vehicleBitmaps: VehicleBitmaps): Bitmap? {
    if (UI.colorBlind) return vehicleBitmaps.whiteMotorcycleBitmap

    return when (color.lowercase()) {
        "blue" -> vehicleBitmaps.blueMotorcycleBitmap
        "red" -> vehicleBitmaps.redMotorcycleBitmap
        "yellow" -> vehicleBitmaps.yellowMotorcycleBitmap
        "green" -> vehicleBitmaps.greenMotorcycleBitmap
        else -> vehicleBitmaps.whiteMotorcycleBitmap
    }
}

private fun bitmapForTruck(color: String, vehicleBitmaps: VehicleBitmaps): Bitmap? {
    if (UI.colorBlind) return vehicleBitmaps.whiteTruckBitmap

    return when (color.lowercase()) {
        "blue" -> vehicleBitmaps.blueTruckBitmap
        "red" -> vehicleBitmaps.redTruckBitmap
        "yellow" -> vehicleBitmaps.yellowTruckBitmap
        "green" -> vehicleBitmaps.greenTruckBitmap
        else -> vehicleBitmaps.whiteTruckBitmap
    }
}
