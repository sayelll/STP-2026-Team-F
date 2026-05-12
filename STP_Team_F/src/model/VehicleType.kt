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

class VehicleType(
    private val name: String,
    private val speed: Double,
    private val acceleration: Double,
    private val length: Double
) {

    companion object {
        val CAR = VehicleType(name = "Car", speed = CAR_SPEED, acceleration = CAR_ACCELERATION, length = CAR_LENGTH)
        val MOTORCYCLE = VehicleType(name = "Motorcycle", speed = MOTORCYCLE_SPEED, acceleration = MOTORCYCLE_ACCELERATION, length = MOTORCYCLE_LENGTH)
        val TRUCK = VehicleType(name = "Truck", speed = TRUCK_SPEED, acceleration = TRUCK_ACCELERATION, length = TRUCK_LENGTH)
    }

    // Getter & Setter

    fun getName(): String = name

    fun getSpeed(): Double = speed
    fun setSpeed(value: Double) { speed = value }

    fun getAcceleration(): Double = acceleration

    fun getLength(): Double = length

}
