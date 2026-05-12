package model

class VehicleType(
    private val name: String,
    private var speed: Double,
    private var acceleration: Double
) {

    // Getter & Setter

    fun getName(): String = name

    fun getSpeed(): Double = speed
    fun setSpeed(value: Double) { speed = value }

    fun getAcceleration(): Double = acceleration
    fun setAcceleration(value: Double) { acceleration = value }
}
