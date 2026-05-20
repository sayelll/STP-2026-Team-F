package dto

import kotlinx.serialization.Serializable
import model.Graph
import model.Source

@Serializable
data class SourceDTO(
    val x: Double,
    val y: Double,
    val elevation:Int = 0,
    val direction: Double,
    val spawnRate: Double,
    val color: String,
    val spawnCount: Int,
    val maxSpawnCount: Int = spawnCount,
    val vehicleSpawnQueue: List<VehicleTypeDTO> = emptyList(),
    val spawnTimer: Double = 0.0,
    val screenX: Double = -1.0,
    val screenY: Double = -1.0
)

// Converts a Source object to a Source DTO.
fun Source.toDTO(): SourceDTO {
    return SourceDTO(
        x = getX(),
        y = getY(),
        elevation=getElevation(),
        direction = getDirection(),
        spawnRate = getSpawnRate(),
        color = getColor(),
        spawnCount = getSpawnCount(),
        maxSpawnCount = getMaxSpawnCount(),
        vehicleSpawnQueue = getVehicleSpawnQueue().map { it.toDTO() },
        spawnTimer = getSpawnTimer(),
        screenX = getScreenX(),
        screenY = getScreenY()
    )
}

// Converts a Source DTO to a Source object.
fun SourceDTO.toDomain(graph: Graph): Source {
    return Source(
        x = x,
        y = y,
        elevation=elevation,
        direction = direction,
        spawnRate = spawnRate,
        color = color,
        spawnCount = spawnCount,
        graph = graph,
        maxSpawnCount = maxSpawnCount,
        vehicleSpawnQueue = vehicleSpawnQueue.map { it.toDomain() }.toMutableList(),
        spawnTimer = spawnTimer,
        screenX = if (screenX >= 0.0) screenX else x,
        screenY = if (screenY >= 0.0) screenY else y
    )
}
