package service

import korlibs.image.color.Colors
import korlibs.image.text.TextAlignment
import korlibs.korge.input.onClick
import korlibs.korge.view.*
import korlibs.math.geom.RectCorners
import korlibs.math.geom.Size2D
import model.Source
import model.VehicleType
import utils.*
import kotlin.collections.*


class SourceConfigService(
    val source: Source
) : Container() {


    val redService = VehicleColorService(source, "red")
    val blueService = VehicleColorService(source, "blue")
    val yellowService = VehicleColorService(source, "yellow")
    val greenService = VehicleColorService(source, "green")

    init {
        visible = false
        position(source.getScreenX(), source.getScreenY() - 110.0)

        roundRect(Size2D(350.0, 95.0), RectCorners(8.0), Colors.LIGHTGRAY)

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

        addChild(redService)
        addChild(blueService)
        addChild(yellowService)
        addChild(greenService)
    }

    fun toggleVisibility(selected: Container) {
        val newVisibility = !selected.visible

        redService.visible = false
        blueService.visible = false
        yellowService.visible = false
        greenService.visible = false

        selected.visible = newVisibility
    }

    fun update() {
        redService.update()
        blueService.update()
        yellowService.update()
        greenService.update()
    }

    fun definePosition(posX: Double, posY: Double): Pair<Double, Double> {


        return Pair(0.0, 0.0)
    }
}

class VehicleColorService(
    val source: Source,
    val color: String
) : Container() {
    private var car = VehicleType("Car", 4.0, color, 150.0, 10.0, 30.0, 1.0)
    private var bike = VehicleType("Bike", 2.0, color, 130.0, 10.0, 30.0, 1.0)
    private var truck = VehicleType("Truck", 8.0, color, 100.0, 10.0, 30.0, 1.0)



    fun updateVisibility(value: VehicleRow){
        val newVal=!value.getTypeValues().visible
        rows.forEach { it.getTypeValues().visible=false }

        value.getTypeValues().visible=newVal
    }
    private val rows = listOf(
        VehicleRow(car, source, 30.0).apply {
            this.view.onClick {
                updateVisibility(this)
            }
        },
        VehicleRow(bike, source, 50.0).apply {
            this.view.onClick {
                updateVisibility(this)
            }
        },
        VehicleRow(truck, source, 70.0).apply {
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

    fun update() = rows.forEach { it.update() }
}

class VehicleRow(
    val type: VehicleType,
    val source: Source,
    val posY: Double
) : Container() {

    lateinit var countText: Text
    lateinit var view: Container
    private val typeValues = ValueContainer(type, source.getScreenY() - 210.0)

    init {
        view = createVehicleView(type)
        view.position(25.0, posY + 8)
        addChild(view)

        countText = text(": " + source.getVehicleSpawnQueue().count { it == type }) {
            x = 45.0
            y = posY
            color = Colors.BLACK
        }
        addChild(countText)

        val plus = createButton("+", 70.0, posY)
        val minus = createButton("-", 85.0, posY)

        addChild(plus)
        addChild(minus)

        plus.onClick {
            source.addVehicle(type)
            update()
        }

        minus.onClick {
            source.removeVehicle(type)
            update()
        }
        addChild(typeValues)
    }

    fun update() {
        countText.text = ": " + source.getVehicleSpawnQueue().count { it == type }
    }

    fun getTypeValues(): ValueContainer = typeValues
}

class ValueContainer(
    private var type: VehicleType,
    private val posY: Double
) : Container() {

    private var maxAccelText: Text = text("Beschleunigung: " + type.getMaxAcceleration() + "km/h^2", textSize = 14) {
        x = 15.0
        y = posY - 20.0
        color = Colors.BLACK
    }
    private var maxSpeedText: Text =
        text("Höchstgeschwindigkeit: " + type.getMaxAcceleration() + "km/h", textSize = 14) {
            x = 15.0
            y = posY - 5.0
            color = Colors.BLACK
        }
    private var startSpeedText: Text =
        text("Startgeschwindigkeit: " + type.getMaxAcceleration() + "km/h", textSize = 14) {
            x = 15.0
            y = posY + 10.0
            color = Colors.BLACK
        }
    private var timeDiffText: Text = text("Zeitlicher Abstand: " + type.getMaxAcceleration() + "km/h", textSize = 14) {
        x = 15.0
        y = posY + 25.0
        color = Colors.BLACK
    }

    lateinit var view: Container

    init {
        visible=false
        position(100.0, 0.0)

        update()

        view = createVehicleView(type).position(100.0, posY - 35.0)

        addChild(maxAccelText)

        val plusAccel = createButton("+", 210.0, posY - 20.0, 6.0)
        val minusAccel = createButton("-", 225.0, posY - 20.0, 6.0)

        addChild(plusAccel)
        addChild(minusAccel)

        plusAccel.onClick { type.setMaxAcceleration(type.getMaxAcceleration() + 10.0); update() }
        minusAccel.onClick { type.setMaxAcceleration((type.getMaxAcceleration() - 10.0).coerceAtLeast(0.0)); update() }

        addChild(maxSpeedText)

        val plusMaxSpeed = createButton("+", 210.0, posY - 5.0, 6.0)
        val minusMaxSpeed = createButton("-", 225.0, posY - 5.0, 6.0)

        addChild(plusMaxSpeed)
        addChild(minusMaxSpeed)

        plusMaxSpeed.onClick { type.setMaxSpeed(type.getMaxSpeed() + 10.0); update() }
        minusMaxSpeed.onClick { type.setMaxSpeed((type.getMaxSpeed() - 10.0).coerceAtLeast(0.0)); update() }

        addChild(startSpeedText)

        val plusStartSpeed = createButton("+", 210.0, posY + 10.0, 6.0)
        val minusStartSpeed = createButton("-", 225.0, posY + 10.0, 6.0)

        addChild(plusStartSpeed)
        addChild(minusStartSpeed)

        plusStartSpeed.onClick { type.setStartSpeed(type.getStartSpeed() + 10.0); update() }
        minusStartSpeed.onClick { type.setStartSpeed((type.getStartSpeed() - 10.0).coerceAtLeast(0.0)); update() }

        addChild(timeDiffText)

        val plusTimeDiff = createButton("+", 210.0, posY + 25.0, 6.0)
        val minusTimeDiff = createButton("-", 225.0, posY + 25.0, 6.0)

        addChild(plusTimeDiff)
        addChild(minusTimeDiff)

        plusTimeDiff.onClick { type.setTimeDiff(type.getTimeDiff() + 10.0); update() }
        minusTimeDiff.onClick { type.setTimeDiff((type.getTimeDiff() - 10.0).coerceAtLeast(0.0)); update() }
    }

    fun update() {
        maxAccelText.text = "Beschleunigung: " + type.getMaxAcceleration() + "km/h^2"
        maxSpeedText.text = "Höchstgeschwindigkeit: " + type.getMaxSpeed() + "km/h"
        startSpeedText.text = "Startgeschwindigkeit: " + type.getStartSpeed() + "km/h"
        timeDiffText.text = "Zeitlicher Abstand: " + type.getTimeDiff() + "km/h"
    }
}

//
//  Helping Methods
//
private fun Container.createButton(label: String, x: Double, y: Double, size: Double = 8.0): Container {
    return container {
        circle(size, Colors["#9E9E9E"])
        text(label) {
            xy(2, 0)
            textSize = 14.0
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
