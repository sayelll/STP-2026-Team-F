package dto

import kotlinx.serialization.Serializable
import model.Graph
import model.Level
import model.Sink
import model.Source

@Serializable
data class LevelDTO(
    val id: Int,
    val description: String,
    val sink: SinkDTO,
    val source: SourceDTO,
    val roadNetwork: RoadNetworkDTO
)

// Converts a Level object to a Level DTO.
fun Level.toDTO(): LevelDTO {
    return LevelDTO(
        id = getId(),
        description = getDescription(),
        sink = getSink().toDTO(),
        source = getSource().toDTO(),
        roadNetwork = getRoadNetwork().toDTO()
    )
}

// Converts a Level DTO to a Level object.
fun LevelDTO.toDomain(): Level {
    // A temporary Level is needed because RoadNetwork needs an owner before it can be reconstructed.
    // It is initialized with placeholder endpoints because Level requires both a Sink and a Source.
    val placeholderGraph = Graph()
    val tempLevel = Level(
        id = id,
        description = description,
        sink = Sink(0.0, 0.0, "placeholder", 0, placeholderGraph),
        source = Source(0.0, 0.0, 0.0, 0.0, "placeholder", 0, placeholderGraph)
    )

    // Creates a temporary RoadNetwork object from a RoadNetwork DTO.
    val tempRoadNetwork = roadNetwork.toDomain(tempLevel)
    // If the temporary RoadNetwork has no Graph, create one and assign it.
    // "also" returns the newly created Graph after assigning it to the RoadNetwork.
    val reconstructedGraph = tempRoadNetwork.getGraph() ?: Graph().also { graph ->
        tempRoadNetwork.setGraph(graph)
    }

    // Sets the "basic values" and the (optional) Source/Sink of the Level object.
    val level = Level(
        id = id,
        description = description,
        sink = sink.toDomain(reconstructedGraph),
        source = source.toDomain(reconstructedGraph)
    )

    // Copies the reconstructed Graph and Vehicles from the temporary RoadNetwork to the real Level's RoadNetwork.
    level.getRoadNetwork().setGraph(reconstructedGraph)
    tempRoadNetwork.getVehicles().forEach { vehicle ->
        level.getRoadNetwork().addVehicle(vehicle)
    }

    return level
}
