package model

class Level(
    private val id: Int,
    private val description: String,
    private val sinks: List<Sink>,
    private val source: Source

    ) {
    // Attributes

    // Sync relation with Roadwork
    private val roadNetwork: RoadNetwork = RoadNetwork()
        // Will be extended when Saving is implemented

    private var savedAt: String? = null

    init {
        roadNetwork.setGraph(source.getGraph())
    }

    // Getter & Setter

    fun getId(): Int = id

    //fun getName(): String = name

    fun getDescription(): String = description

    fun getSinks(): List<Sink> = sinks

    fun getSource(): Source = source

    fun getRoadNetwork(): RoadNetwork = roadNetwork

    fun getSavedAt(): String? = savedAt

    fun setSavedAt(value: String?) {
        savedAt = value
    }

    fun attachGraph(graph: Graph) {
        source.setGraph(graph)
        sink.setGraph(graph)
        roadNetwork.setGraph(graph)
    }
}
