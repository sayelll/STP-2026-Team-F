class Level(
    private val id: String,
    private val name: String,

) {
    // Attribute
    val roadNetwork: RoadNetwork = RoadNetwork(owner = this)
}
