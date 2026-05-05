package model

class Level(
    private val id: Int,
    //private val name: String,
    private val description: String,

    ) {
    // Attributes

    // Sync relation with Roadwork
    private val roadNetwork: RoadNetwork = RoadNetwork(owner = this)
        // Will be extended when Saving is implemented

    // Getter & Setter

    fun getId(): Int = id

    //fun getName(): String = name

    fun getDescription(): String = description

    fun getRoadNetwork(): RoadNetwork = roadNetwork
}
