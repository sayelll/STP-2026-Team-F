package domain

import domain.RoadNetwork

class Level(
    private val id: String,
    private val name: String,

    ) {
    // Attributes

    // Sync relation with Roadwork
    private val roadNetwork: RoadNetwork = RoadNetwork(owner = this)
        // Will be extended when Saving is implemented

    // Getter & Setter

    fun getId(): String = id

    fun getName(): String = name

    fun getRoadNetwork(): RoadNetwork = roadNetwork
}
