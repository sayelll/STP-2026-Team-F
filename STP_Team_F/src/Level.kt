class Level(
    private val id: String,
    private val name: String,

    ) {
    // Attributes

    // Sync relation with Roadwork
    val roadNetwork: RoadNetwork = RoadNetwork(owner = this)
}
