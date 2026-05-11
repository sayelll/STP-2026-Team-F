package model

class Level(
    private val id: Int,
    private val description: String,
    // Null possible for testing purposes
    private val sink: Sink?,
    private val source: Source?

    ) {
    // Attributes

    // Sync relation with Roadwork
    private val roadNetwork: RoadNetwork = RoadNetwork(owner = this)
        // Will be extended when Saving is implemented

    init {
        val graph = source?.getGraph() ?: sink?.getGraph()
        roadNetwork.setGraph(graph)
    }

    // Getter & Setter

    fun getId(): Int = id

    //fun getName(): String = name

    fun getDescription(): String = description

    fun getSink(): Sink? = sink

    fun getSource(): Source? = source

    fun getRoadNetwork(): RoadNetwork = roadNetwork

    fun getSink(): Sink? = sink

    fun getSource(): Source? = source
}
