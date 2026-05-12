package dto

import kotlinx.serialization.Serializable
import model.Graph
import model.Source

@Serializable
data class SourceDTO(
    val x: Double,
    val y: Double,
    val direction: Double,
    val spawnRate: Double,
    val color: String,
    val spawnCount: Int
)

// Converts a Source object to a Source DTO.
fun Source.toDTO(): SourceDTO {
    return SourceDTO(
        x = getX(),
        y = getY(),
        direction = getDirection(),
        spawnRate = getSpawnRate(),
        color = getColor(),
        spawnCount = getSpawnCount()
    )
}

// Converts a Source DTO to a Source object.
fun SourceDTO.toDomain(graph: Graph): Source {
    return Source(
        x = x,
        y = y,
        direction = direction,
        spawnRate = spawnRate,
        color = color,
        spawnCount = spawnCount,
        graph = graph
    )
}
