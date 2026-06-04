package model

data class VehicleType(
    private val name: String,
    private var maxSpeed: Double,
    private var maxAcceleration: Double,
    private val length: Double,
    private var color: String
) {
    fun getName(): String = name

    fun getMaxSpeed(): Double = maxSpeed
    fun setMaxSpeed(speed: Double) {
        this.maxSpeed = speed
    }

    fun getMaxAcceleration(): Double = maxAcceleration
    fun setMaxAcceleration(acceleration: Double) {
        this.maxAcceleration = acceleration
    }

    fun getLength(): Double = length

    fun getColor(): String = color
    fun setColor(color: String) {
        this.color = color
    }
}
