package model

enum class VehicleType(
    private val vehicleName: String,
    private val speed: Double,
    private val acceleration: Double,
    private val length: Double,
    private val color: String
) {
    REDMOTORCYCLE("Motorcycle", 100.0, 10.0, 2.0, "red"),
    REDTRUCK("Truck", 150.0, 10.0, 8.0, "red"),
    REDCAR("Car", 130.0, 10.0, 4.0, "red"),

    BLUEMOTORCYCLE("Motorcycle", 100.0, 10.0, 2.0, "blue"),
    BLUETRUCK("Truck", 150.0, 10.0, 8.0, "blue"),
    BLUECAR("Car", 130.0, 10.0, 4.0, "blue"),

    YELLOWMOTORCYCLE("Motorcycle", 100.0, 10.0, 2.0, "yellow"),
    YELLOWTRUCK("Truck", 150.0, 10.0, 8.0, "yellow"),
    YELLOWCAR("Car", 130.0, 10.0, 4.0, "yellow"),

    GREENMOTORCYCLE("Motorcycle", 100.0, 10.0, 2.0, "green"),
    GREENTRUCK("Truck", 150.0, 10.0, 8.0, "green"),
    GREENCAR("Car", 130.0, 10.0, 4.0, "green");

    fun getName(): String = vehicleName
    fun getSpeed(): Double = speed
    fun getAcceleration(): Double = acceleration
    fun getLength(): Double = length
    fun getColor(): String = color
}
