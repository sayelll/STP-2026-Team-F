package model

import utils.Constants.CAR_ACCELERATION
import utils.Constants.CAR_LENGTH
import utils.Constants.CAR_SPEED
import utils.Constants.MOTORCYCLE_ACCELERATION
import utils.Constants.MOTORCYCLE_LENGTH
import utils.Constants.MOTORCYCLE_SPEED
import utils.Constants.TRUCK_ACCELERATION
import utils.Constants.TRUCK_LENGTH
import utils.Constants.TRUCK_SPEED

enum class VehicleType(
    private val vehicleName: String,
    private val speed: Double,
    private val acceleration: Double,
    private val length: Double
) {

    MOTORCYCLE(
        vehicleName = "Motorcycle",
        speed = 180.0,
        acceleration = 4.5,
        length = 2.2
    ),

    TRUCK(
        vehicleName = "Truck",
        speed = 90.0,
        acceleration = 12.0,
        length = 12.0
    ),

    CAR(
        vehicleName = "Car",
        speed = 220.0,
        acceleration = 6.5,
        length = 4.5
    );

    fun getName(): String = vehicleName
    fun getSpeed(): Double = speed
    fun getAcceleration(): Double = acceleration
    fun getLength(): Double = length
}
