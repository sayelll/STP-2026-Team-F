package model

class VehicleType(
    private val name: String,
    private val speed: Double,
    private val acceleration: Double,
    private val length: Double
) {

    // Getter & Setter

    fun getSpeed(): Double = speed

    fun getName(): String = name

    fun getAcceleration(): Double = acceleration

    fun getLength(): Double = length

}
