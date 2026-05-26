package model

enum class VehicleType(
    private val vehicleName: String,
    private val speed: Double,
    private val acceleration: Double,
    private val length: Double
) {
    MOTORCYCLE(
        vehicleName = "Motorcycle",
        speed = 100.0,
        acceleration = 10.0,
        length = 2.0
    ),

    TRUCK(
        vehicleName = "Truck",
        speed = 150.0,
        acceleration = 10.0,
        length = 8.0
    ),

    CAR(
        vehicleName = "Car",
        speed = 130.0,
        acceleration = 10.0,
        length = 4.0
    );
    fun getName(): String = vehicleName
    fun getSpeed(): Double = speed
    fun getAcceleration(): Double = acceleration
    fun getLength(): Double = length
}
