package domain

class VehicleType(
    private val speed: Double,
    private val name: String,
    private val acceleration: Double
) {

    // Getter & Setter

    fun getSpeed(): Double = speed

    fun getName(): String = name

    fun getAcceleration(): Double = acceleration
}
