package domain

class RoadNetwork(
    private val owner: Level
) {
    // Attributes

    // Sync relation with domain.Graph
    internal var graph: Graph? = null

    // Sync relation with domain.Vehicle
    private val vehicles = mutableListOf<Vehicle>()

    fun addVehicle(v: Vehicle) {
        if (vehicles.contains(v)) return

        vehicles.add(v)

        if (v.getRoadNetwork() !== this) {
            v.setRoadNetwork(this)
        }
    }

    fun removeVehicle(v: Vehicle) {
        if (!vehicles.contains(v)) return

        vehicles.remove(v)
    }

    // Functions

    fun addRoad(point: Point, edge: Edge) {
        //TODO
    }

    fun removeRoad() {
        //TODO
    }

    // Getter & Setter

    fun getOwner(): Level = owner

    fun getVehicles(): List<Vehicle> = vehicles.toList()

    fun setGraph(g: Graph?) {
        if (graph === g) return
        val old = graph
        graph = g
        old?.setRoadNetwork(null)
        g?.setRoadNetwork(this)
    }

    fun getGraph(): Graph? {
        return graph
    }
}
