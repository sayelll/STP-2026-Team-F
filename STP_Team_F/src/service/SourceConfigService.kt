package service

import korlibs.image.color.Colors
import korlibs.image.text.TextAlignment
import korlibs.korge.input.onClick
import korlibs.korge.ui.clicked
import korlibs.korge.ui.uiButton
import korlibs.korge.ui.uiContainer
import korlibs.korge.view.*
import korlibs.math.geom.RectCorners
import korlibs.math.geom.Size2D
import model.Source
import model.VehicleType
import utils.*
import kotlin.collections.*
import utils.Constants.SOURCE_UI_WINDOW_WIDTH
import utils.Constants.SOURCE_UI_WINDOW_HEIGHT
import utils.Constants.SOURCE_UI_COLOR_BUTTON_OUTER_RADIUS
import utils.Constants.SOURCE_UI_COLOR_BUTTON_INNER_RADIUS
import utils.Constants.SOURCE_UI_COLOR_BUTTON_DISTANCE
import utils.Constants.SOURCE_UI_COLOR_BUTTON_PADDING
import utils.Constants.DEFAULT_CAR_LENGTH
import utils.Constants.DEFAULT_CAR_MAX_SPEED
import utils.Constants.DEFAULT_CAR_MAX_ACCELERATION
import utils.Constants.DEFAULT_CAR_STARTING_SPEED
import utils.Constants.DEFAULT_CAR_FREQUENCY
import utils.Constants.DEFAULT_BIKE_LENGTH
import utils.Constants.DEFAULT_BIKE_MAX_SPEED
import utils.Constants.DEFAULT_BIKE_MAX_ACCELERATION
import utils.Constants.DEFAULT_BIKE_STARTING_SPEED
import utils.Constants.DEFAULT_BIKE_FREQUENCY
import utils.Constants.DEFAULT_TRUCK_LENGTH
import utils.Constants.DEFAULT_TRUCK_MAX_SPEED
import utils.Constants.DEFAULT_TRUCK_MAX_ACCELERATION
import utils.Constants.DEFAULT_TRUCK_STARTING_SPEED
import utils.Constants.DEFAULT_TRUCK_FREQUENCY
import utils.Constants.SOURCE_UI_BUTTON_DIST_X
import utils.Constants.SOURCE_UI_COUNTER_X
import utils.Constants.SOURCE_UI_PARAMETER_BUTTON_Y_PADDING
import utils.Constants.SOURCE_UI_PARAMETER_START_X
import utils.Constants.SOURCE_UI_PARAMETER_TEXT_LENGTH
import utils.Constants.SOURCE_UI_PARAMETER_Y_DIST
import utils.Constants.SOURCE_UI_PARAMETER_Y_PADDING
import utils.Constants.SOURCE_UI_TEXT_SIZE
import utils.Constants.SOURCE_UI_VEHICLE_BUTTON_MINUS_X
import utils.Constants.SOURCE_UI_VEHICLE_BUTTON_PLUS_X
import utils.Constants.SOURCE_UI_VERTICAL_BAR_PADDING
import utils.Constants.SOURCE_UI_VERTICAL_BAR_WIDTH
import utils.Constants.SOURCE_UI_VERTICAL_BAR_X
import utils.Constants.SOURCE_UI_WINDOW_MIN_DIST


class SourceConfigService(val source: Source) : Container() {
    companion object {
        private var activeInstance: SourceConfigService? = null

        /**
         * Hides and dereferences all active Source UI windows,
         * when called on class
         *
         * No Input or Output
         */
        fun closeAll() {
            activeInstance?.visible = false
            activeInstance = null
        }
    }

    /**
     * Closes all Source UI windows and makes the current object visible,
     * when called on object of class
     *
     * No Input or Output
     */
    fun show() {
        closeAll()
        visible = true
        activeInstance = this
    }

    val redService = vehicleColorService(source, "red")
    val blueService = vehicleColorService(source, "blue")
    val yellowService = vehicleColorService(source, "yellow")
    val greenService = vehicleColorService(source, "green")

    val services = listOf(Pair(redService, "red"), Pair(blueService, "blue"), Pair(yellowService, "yellow"), Pair(greenService,"green"))

    init {
        visible = false
        val positions = definePosition(source)
        position(positions.first, positions.second)

        roundRect(Size2D(SOURCE_UI_WINDOW_WIDTH, SOURCE_UI_WINDOW_HEIGHT), RectCorners(8.0), Colors.WHITE) {
            alpha = 0.4
        }

        // Color bar at the top of the window that holds all of the vehicle color options
        for((index, servicePair) in services.withIndex()) {
            val (service, colorString) = servicePair
            // Colored button
            uiContainer {
                x = SOURCE_UI_COLOR_BUTTON_PADDING + index * SOURCE_UI_COLOR_BUTTON_DISTANCE
                y = SOURCE_UI_COLOR_BUTTON_PADDING

                circle(SOURCE_UI_COLOR_BUTTON_OUTER_RADIUS, Colors.BLACK) {
                    onClick { toggleVisibility(service) }
                }
                circle(SOURCE_UI_COLOR_BUTTON_INNER_RADIUS) {
                    if(UI.colorBlind) {
                        text(colorString.toRGBA().toLetter(), SOURCE_UI_TEXT_SIZE, Colors.BLACK, alignment = TextAlignment.MIDDLE_CENTER) {
                            x = SOURCE_UI_COLOR_BUTTON_OUTER_RADIUS - 1.5
                            y = SOURCE_UI_COLOR_BUTTON_OUTER_RADIUS
                        }

                    }

                    var color = when(service) {
                        redService -> Colors.RED
                        blueService -> Colors.BLUE
                        yellowService -> Colors.YELLOW
                        greenService -> Colors.GREEN
                        else -> Colors.WHITE
                    }

                    fill = if(UI.colorBlind) Colors.WHITE else color

                    val diff = SOURCE_UI_COLOR_BUTTON_OUTER_RADIUS - SOURCE_UI_COLOR_BUTTON_INNER_RADIUS
                    position(diff, diff)
                }
            }
        }

        // Black vertical bar to separate vehicle amount and parameters
        roundRect(
            Size2D(SOURCE_UI_VERTICAL_BAR_WIDTH, SOURCE_UI_WINDOW_HEIGHT - 2 * SOURCE_UI_VERTICAL_BAR_PADDING),
            RectCorners(SOURCE_UI_VERTICAL_BAR_WIDTH / 2),
            Colors.BLACK)
        {
            position(SOURCE_UI_VERTICAL_BAR_X, SOURCE_UI_VERTICAL_BAR_PADDING)
        }
    }

    // Hides all Source UI windows beside the input
    private fun toggleVisibility(selected: Container) {
        val newVisibility = !selected.visible
        val newMouseEnabled = !selected.mouseEnabled

        redService.visible = false
        redService.mouseEnabled = false

        blueService.visible = false
        blueService.mouseEnabled = false

        yellowService.visible = false
        yellowService.mouseEnabled = false

        greenService.visible = false
        greenService.mouseEnabled = false

        selected.visible = newVisibility
        selected.mouseEnabled = newMouseEnabled
    }

    /**
     * Calculates where the UI window should be positioned
     *
     * Input: [source] - the source the UI window belongs to
     * Output: A pair consisting of (x, y) coordinates for the window position
     */
    private fun definePosition(source: Source): Pair<Double, Double> {
        val posX = source.getScreenX()
        val posY = source.getScreenY()

        // x-Axis
        val maxX = (UI.WINDOW_WIDTH - SOURCE_UI_WINDOW_WIDTH).coerceAtLeast(0.0)
        val minX = if (maxX > 2 * SOURCE_UI_WINDOW_MIN_DIST) SOURCE_UI_WINDOW_MIN_DIST else 0.0
        val maxXBound = if (maxX > 2 * SOURCE_UI_WINDOW_MIN_DIST) {
            maxX - SOURCE_UI_WINDOW_MIN_DIST
        } else {
            maxX
        }
        val x = posX.coerceIn(minX, maxXBound)

        // y-Axis
        val maxY = (UI.WINDOW_HEIGHT - SOURCE_UI_WINDOW_HEIGHT).coerceAtLeast(0.0)
        val minY = if (maxY > 2 * SOURCE_UI_WINDOW_MIN_DIST) SOURCE_UI_WINDOW_MIN_DIST else 0.0
        val maxYBound = if (maxY > 2 * SOURCE_UI_WINDOW_MIN_DIST) {
            maxY - SOURCE_UI_WINDOW_MIN_DIST
        } else {
            maxY
        }
        val y = (posY - SOURCE_UI_WINDOW_HEIGHT).coerceIn(minY, maxYBound)

        return Pair(x, y)
    }
}

/**
 * Creates an initial Container that houses everything behind one of the colored top bar buttons,
 * including the different vehicles and their amount buttons, as well as their extendable parameters
 *
 * Input: [source] - the source this UI is managing
 *        [color] - the color of the top bar button this is managing (one vehicleColorService per color for each source)
 * Output: a uiContainer
 */
private fun Container.vehicleColorService(
    source: Source,
    color: String
): Container {
    return uiContainer {
        visible = false
        val car =
            source.getVehicleSpawnQueue().find {
                it.getName() == "Car" && it.getColor() == color } ?:
            VehicleType("Car", DEFAULT_CAR_LENGTH, color, DEFAULT_CAR_MAX_SPEED, DEFAULT_CAR_MAX_ACCELERATION, DEFAULT_CAR_STARTING_SPEED, DEFAULT_CAR_FREQUENCY)

        val bike =
            source.getVehicleSpawnQueue().find {
                it.getName() == "Bike" && it.getColor() == color } ?:
            VehicleType("Bike", DEFAULT_BIKE_LENGTH, color, DEFAULT_BIKE_MAX_SPEED, DEFAULT_BIKE_MAX_ACCELERATION, DEFAULT_BIKE_STARTING_SPEED, DEFAULT_BIKE_FREQUENCY)

        val truck =
            source.getVehicleSpawnQueue().find {
                it.getName() == "Truck" && it.getColor() == color } ?:
            VehicleType("Truck", DEFAULT_TRUCK_LENGTH, color, DEFAULT_TRUCK_MAX_SPEED, DEFAULT_TRUCK_MAX_ACCELERATION, DEFAULT_TRUCK_STARTING_SPEED, DEFAULT_TRUCK_FREQUENCY)

        val parameters = mutableListOf<Container>()

        /**
         * Creates a button for every vehicleType of this Containers color, with the vehicle being displayed in the correct color.
         * On click, the parameter list to the right is shown, giving the user insight and control over the vehicles stats.
         */
        fun drawVehicle(vehicleType: VehicleType): Container {
            return uiContainer {
                y = when(vehicleType.getName()) {
                    "Car" -> 60.0
                    "Bike" -> 100.0
                    else -> 140.0   // Truck
                }
                uiContainer {
                    x = SOURCE_UI_COLOR_BUTTON_PADDING
                    val width = 45.0
                    val height = 2 * SOURCE_UI_COLOR_BUTTON_INNER_RADIUS
                    renderButton(width, height)
                    val button = uiButton("", Size2D(width, height))
                        .clicked {

                        val typeName = vehicleType.getName()
                        val carContainer = parameters[0]
                        val bikeContainer = parameters[1]
                        val truckContainer = parameters[2]

                        when (typeName) {
                            "Car" -> {
                                carContainer.visible = true
                                carContainer.mouseEnabled = true

                                bikeContainer.visible = false
                                bikeContainer.mouseEnabled = false

                                truckContainer.visible = false
                                truckContainer.mouseEnabled = false
                            }
                            "Bike" -> {
                                carContainer.visible = false
                                carContainer.mouseEnabled = false

                                bikeContainer.visible = true
                                bikeContainer.mouseEnabled = true

                                truckContainer.visible = false
                                truckContainer.mouseEnabled = false
                            }
                            else -> {
                                carContainer.visible = false
                                carContainer.mouseEnabled = false

                                bikeContainer.visible = false
                                bikeContainer.mouseEnabled = false

                                truckContainer.visible = true
                                truckContainer.mouseEnabled = true
                            }
                        }
                    }
                    button.alpha = 0.0
                }
                // Vehicle
                createVehicleRow(vehicleType, source)
            }
        }

        val types = listOf(car, bike, truck)
        for(vehicleType in types) {
            drawVehicle(vehicleType)
            parameters += createParameterList(vehicleType)
        }
    }
}

/**
 * A vehicleRow is the visual of the vehicle being displayed on top of its button
 * and the amount of that vehicle coming out of the sink, including the buttons to in- and decrease that amount
 */
private fun Container.createVehicleRow(
    vehicleType: VehicleType,
    source: Source,
) : Container {
    return uiContainer {

        // Counter
        val count = text(source.getVehicleSpawnQueue().count { it == vehicleType }.toString(), SOURCE_UI_TEXT_SIZE, Colors.BLACK) {
            x = SOURCE_UI_COUNTER_X
        }

        // Update counter visually
        fun updateCount() {
            count.text = source.getVehicleSpawnQueue().count { it == vehicleType }.toString()
        }
        updateCount()

        // Vehicle
        uiContainer {
            // TODO: replace with image
            val vehicleLength = vehicleType.getLength() * 6
            val vehicleWidth = vehicleLength / 2
            val color = vehicleType.getColor().toRGBA()

            x = 22.0 + SOURCE_UI_COLOR_BUTTON_PADDING
            y = 12.0

            when (vehicleType.getName()) {
                "Car" -> {
                    solidRect(vehicleLength, vehicleWidth * 0.8, color).position(-vehicleLength / 2, -vehicleWidth * 0.4)
                    solidRect(vehicleLength * 0.5, vehicleWidth * 0.7, Colors.BLACK.withAd(0.5)).position(-vehicleLength * 0.15, -vehicleWidth * 0.35)
                }

                "Bike" -> {
                    val bikeWidth = vehicleWidth * 0.5
                    solidRect(vehicleLength, bikeWidth, color).position(-vehicleLength / 2, -bikeWidth / 2)
                    solidRect(vehicleLength * 0.2, bikeWidth * 0.8, Colors.DARKSLATEGRAY).position(0.0, -bikeWidth / 2.5)
                }

                "Truck" -> {
                    solidRect(vehicleLength * 0.75, vehicleWidth, color).position(-vehicleLength / 2, -vehicleWidth / 2)
                    solidRect(vehicleLength * 0.2, vehicleWidth * 0.9, Colors.DIMGRAY).position(vehicleLength / 4, -vehicleWidth * 0.45)
                    solidRect(vehicleLength * 0.05, vehicleWidth * 0.8, Colors.LIGHTCYAN).position(vehicleLength * 0.4, -vehicleWidth * 0.4)
                }
            }
            if (UI.colorBlind) {
                text(color.toLetter(), 12, Colors.BLACK, alignment = TextAlignment.MIDDLE_RIGHT)
            }
        }

        val radius = 13.0

        // Plus button (add vehicle)
        uiContainer(Size2D(2 * radius, 2 * radius)) {
            renderCircleButton(radius, "+")
            x = SOURCE_UI_VEHICLE_BUTTON_PLUS_X
        }.onClick {
            source.addVehicle(vehicleType)
            updateCount()
        }

        // Minus button (remove vehicle)
       uiContainer(Size2D(2 * radius, 2 * radius)) {
            renderCircleButton(radius, "-")
           x = SOURCE_UI_VEHICLE_BUTTON_MINUS_X
       }.onClick {
           source.removeVehicle(vehicleType)
           updateCount()
       }
    }
}

/**
 * A parameterList exists for every vehicleType of every color, for each sink.
 * It displays the current stats of the vehicleType in its color and lets the user change them.
 */
fun Container.createParameterList(
    vehicleType: VehicleType
) : Container {
    return uiContainer {
        visible = false

        // Text
        uiContainer {
            x = SOURCE_UI_PARAMETER_START_X
            y = SOURCE_UI_PARAMETER_Y_PADDING

            // Max Acceleration
            uiContainer {
                localizedText(
                    { "${Strings.sourceConfigAcceleration}: ${vehicleType.getMaxAcceleration()} km/h^2" },
                    SOURCE_UI_TEXT_SIZE,
                    Colors.BLACK,
                    TextAlignment.MIDDLE_LEFT
                )
            }

            // Max Speed
            uiContainer {
                y = SOURCE_UI_PARAMETER_Y_DIST
                localizedText(
                    { "${Strings.sourceConfigMaxSpeed}: ${vehicleType.getMaxSpeed()} km/h" },
                    SOURCE_UI_TEXT_SIZE,
                    Colors.BLACK,
                    TextAlignment.MIDDLE_LEFT
                    )
            }

            // Start Speed
            uiContainer {
                y = 2 * SOURCE_UI_PARAMETER_Y_DIST
                localizedText(
                    { "${Strings.sourceConfigStartSpeed}: ${vehicleType.getStartSpeed()} km/h" },
                    SOURCE_UI_TEXT_SIZE,
                    Colors.BLACK,
                    TextAlignment.MIDDLE_LEFT
                )
            }

            // Time Diff
            uiContainer {
                y = 3 * SOURCE_UI_PARAMETER_Y_DIST
                localizedText(
                    { "${Strings.sourceConfigSpawnInterval}: ${vehicleType.getTimeDiff()} ${Strings.sourceConfigSecondsUnit}" },
                    SOURCE_UI_TEXT_SIZE,
                    Colors.BLACK,
                    TextAlignment.MIDDLE_LEFT
                )
            }
        }

        // Minus Buttons
        uiContainer {
            x = SOURCE_UI_PARAMETER_START_X + SOURCE_UI_PARAMETER_TEXT_LENGTH
            y = SOURCE_UI_PARAMETER_BUTTON_Y_PADDING

            val subtractFunctions = listOf(
                { vehicleType.setMaxAcceleration((vehicleType.getMaxAcceleration() - 10.0).coerceAtLeast(0.0)) },
                { vehicleType.setMaxSpeed((vehicleType.getMaxSpeed() - 10.0).coerceAtLeast(0.0)) },
                { vehicleType.setStartSpeed((vehicleType.getStartSpeed() - 10.0).coerceAtLeast(0.0)) },
                { vehicleType.setTimeDiff((vehicleType.getTimeDiff() - 0.5).coerceAtLeast(0.5)) }
            )
            for((index, function) in subtractFunctions.withIndex()) {
                uiContainer {
                    y = index * SOURCE_UI_PARAMETER_Y_DIST
                    renderCircleButton(text = "-")
                    uiButton("", Size2D(SOURCE_UI_COLOR_BUTTON_INNER_RADIUS * 2, SOURCE_UI_COLOR_BUTTON_INNER_RADIUS * 2)).onClick {
                        function()
                    }?.alpha(0.0)
                }
            }
        }

        // Plus Buttons
        uiContainer {
            x = SOURCE_UI_PARAMETER_START_X + SOURCE_UI_PARAMETER_TEXT_LENGTH + SOURCE_UI_BUTTON_DIST_X
            y = SOURCE_UI_PARAMETER_BUTTON_Y_PADDING

            val addFunctions = listOf(
                { vehicleType.setMaxAcceleration(vehicleType.getMaxAcceleration() + 10.0) },
                { vehicleType.setMaxSpeed((vehicleType.getMaxSpeed() + 10.0)) },
                { vehicleType.setStartSpeed((vehicleType.getStartSpeed() + 10.0)) },
                { vehicleType.setTimeDiff((vehicleType.getTimeDiff() + 0.5)) }
            )
            for((index, function) in addFunctions.withIndex()) {
                uiContainer {
                    y = index * SOURCE_UI_PARAMETER_Y_DIST
                    renderCircleButton(text = "+")
                    uiButton("", Size2D(SOURCE_UI_COLOR_BUTTON_INNER_RADIUS * 2, SOURCE_UI_COLOR_BUTTON_INNER_RADIUS * 2)).onClick {
                        function()
                    }?.alpha(0.0)
                }
            }
        }
    }

}
/*
class ValueContainer(
    private var type: VehicleType,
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

        view = createVehicleView(type).position(100.0, posY - 20.0)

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

 */
