package dto

import kotlinx.serialization.Serializable
import model.VehicleType

@Serializable
data class VehicleTypeDTO(
    val speed: Double,
    val name: String,
    val acceleration: Double,
    val length: Double
)

// Converts a VehicleType object to a VehicleType DTO.
fun VehicleType.toDTO(): VehicleTypeDTO {
    return VehicleTypeDTO(
        speed = getSpeed(),
        name = getName(),
        acceleration = getAcceleration(),
        length = getLength()
    )
}

// Converts a VehicleType DTO to a VehicleType object.
fun VehicleTypeDTO.toDomain(): VehicleType {
    return VehicleType.entries.first { vehicleType ->
        vehicleType.getName() == name &&
                vehicleType.getSpeed() == speed &&
                vehicleType.getAcceleration() == acceleration &&
                vehicleType.getLength() == length
    }
}
