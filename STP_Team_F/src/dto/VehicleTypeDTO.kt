package dto

import kotlinx.serialization.Serializable
import model.VehicleType

@Serializable
data class VehicleTypeDTO(
    val speed: Double,
    val name: String,
    val acceleration: Double,
    val length: Double,
    val color: String
)

// Converts a VehicleType object to a VehicleType DTO.
fun VehicleType.toDTO(): VehicleTypeDTO {
    return VehicleTypeDTO(
        speed = getMaxSpeed(),
        name = getName(),
        acceleration = getMaxAcceleration(),
        length = getLength(),
        color = getColor()
    )
}

// Converts a VehicleType DTO to a VehicleType object.
fun VehicleTypeDTO.toDomain(): VehicleType {

    return VehicleType(
        maxSpeed = speed,
        name = name,
        maxAcceleration = acceleration,
        length = length,
        color = color
    )
}
