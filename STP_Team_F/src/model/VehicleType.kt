package model

data class VehicleType(
    private val name: String,
    private val length: Double,
    private val color: String,
    private var maxSpeed: Double,
    private var maxAcceleration: Double,
    private var startSpeed: Double,
    private var timeDiff: Double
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

    fun getStartSpeed(): Double = startSpeed
    fun setStartSpeed(startSpeed: Double) {
        this.startSpeed = startSpeed
    }

    fun getTimeDiff(): Double = timeDiff
    fun setTimeDiff(timeDiff: Double) {
        this.timeDiff = timeDiff
    }

    fun getLength(): Double = length

    fun getColor(): String = color

}
