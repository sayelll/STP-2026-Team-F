package dto

import kotlinx.serialization.Serializable
import model.Level

@Serializable
data class LevelDTO(
    val id: Int,
    val description: String,
    val roadNetwork: RoadNetworkDTO
)

// Converts a Level object to a Level DTO.
fun Level.toDTO(): LevelDTO {
    return LevelDTO(
        id = getId(),
        description = getDescription(),
        roadNetwork = getRoadNetwork().toDTO()
    )
}

// Converts a Level DTO to a Level object.
fun LevelDTO.toDomain(): Level {
    // Sets the "basic values" of the Level object.
    val level = Level(
        id = id,
        description = description
    )
    // Creates a RoadNetwork Object from a RoadNetwork DTO.
    val roadNetwork = roadNetwork.toDomain(level)

    // Assigns the correct Graph and Vehicles from the above roadNetwork to the Level's RoadNetwork.
    level.getRoadNetwork().setGraph(roadNetwork.getGraph())
    roadNetwork.getVehicles().forEach { vehicle ->
        level.getRoadNetwork().addVehicle(vehicle)
    }

    return level
}
