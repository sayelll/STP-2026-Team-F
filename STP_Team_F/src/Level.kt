class Level(
    private val id: String,
    private val name: String,

) {
    // Attributes

    // reciprocal relationship Roadwork
    val roadNetwork: RoadNetwork = RoadNetwork(owner = this)
}
