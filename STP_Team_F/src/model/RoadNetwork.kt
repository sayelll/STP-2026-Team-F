package model

class RoadNetwork(
    graph: Graph? = null
) {
    // Attributes

    // Sync relation with domain.Graph
    internal var graph: Graph? = null

    init {
        setGraph(graph)
    }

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

    fun getVehicles(): List<Vehicle> = vehicles.toList()

    fun setGraph(g: Graph?) {
        if (graph === g) return
        val old = graph
        graph = g
        if (old?.roadNetwork === this) {
            old.roadNetwork = null
        }
        if (g?.roadNetwork !== this) {
            g?.setRoadNetwork(this)
        }
    }

    fun getGraph(): Graph? {
        return graph
    }
}
