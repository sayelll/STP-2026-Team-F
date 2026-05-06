package model

class RoadNetwork(
    private val owner: Level
) {

    // Attributes
    // TODO Comment in Graph Class
    private val graph: Graph = Graph(roadNetwork = this)

    private val vehicles = mutableListOf<Vehicle>()

    // Functions

    // Sync relation with Vehicle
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

    fun addRoad(point: Point, edge: Edge) {
        //TODO
    }

    fun removeRoad() {
        //TODO
    }

    // Getter & Setter

    fun getOwner(): Level = owner

    fun getVehicles(): List<Vehicle> = vehicles.toList()

    fun getGraph(): Graph {
        return graph
    }
}
