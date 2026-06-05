package model

class Level(
    private val id: Int,
    private val description: String,
    private val sinks: List<Sink>,
    private val sources: List<Source>

    ) {
    constructor(
        id: Int,
        description: String,
        sinks: List<Sink>,
        source: Source
    ) : this(id, description, sinks, listOf(source))

    // Attributes

    // Sync relation with Roadwork
    private val roadNetwork: RoadNetwork = RoadNetwork()
        // Will be extended when Saving is implemented

    private var savedAt: String? = null
    private var saveStateId: String? = null

    init {
        if (sources.isEmpty()) {
            throw IllegalArgumentException("Level needs at least one source")
        }
        roadNetwork.setGraph(sources.first().getGraph())
    }

    // Getter & Setter

    fun getId(): Int = id

    //fun getName(): String = name

    fun getDescription(): String = description

    fun getSinks(): List<Sink> = sinks

    fun getSources(): List<Source> = sources

    fun getSource(): Source = sources.first()

    fun getRoadNetwork(): RoadNetwork = roadNetwork

    fun getSavedAt(): String? = savedAt

    fun setSavedAt(value: String?) {
        savedAt = value
    }

    fun getSaveStateId(): String? = saveStateId

    fun setSaveStateId(value: String?) {
        saveStateId = value
    }

    fun attachGraph(graph: Graph) {
        roadNetwork.setGraph(graph)
    }
}
