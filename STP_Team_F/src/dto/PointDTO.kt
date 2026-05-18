package dto

import kotlinx.serialization.Serializable
import model.Graph
import model.Point

@Serializable
data class PointDTO(
    val id: Int,
    val x: Double,
    val y: Double,
    val elevation: Int = 0
)

// Converts a Point object to a Point DTO.
// The ID is typically assigned by a Map<Point, Int> created before in Graph.toDTO().
fun Point.toDTO(id: Int): PointDTO {
    return PointDTO(
        id = id,
        x = getX(),
        y = getY(),
        elevation = getElevation()
    )
}

// Converts a Point DTO to a Point object.
fun PointDTO.toDomain(graph: Graph): Point {
    return Point(
        x = x,
        y = y,
        graph = graph,
        elevation = elevation
    )
}
