package dto

import kotlinx.serialization.Serializable
import model.Graph
import model.Sink

@Serializable
data class SinkDTO(
    val x: Double,
    val y: Double,
    val elevation: Int = 0,
    val color: String,
    val receivedCount: Int
)

// Converts a Sink object to a Sink DTO.
fun Sink.toDTO(): SinkDTO {
    return SinkDTO(
        x = getX(),
        y = getY(),
        elevation = getElevation(),
        color = getColor(),
        receivedCount = getReceivedCount()
    )
}

// Converts a Sink DTO to a Sink object.
fun SinkDTO.toDomain(graph: Graph): Sink {
    return Sink(
        x = x,
        y = y,
        elevation = elevation,
        color = color,
        receivedCount = receivedCount,
        graph = graph
    )
}
