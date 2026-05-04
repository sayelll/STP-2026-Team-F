class RoadNetwork(
    private val owner: Level
) {
    // Attributes

    // Sync relation with Graph
    internal var graph: Graph? = null
        set(value) {
            if (field === value) return

            val old = field
            field = value

            old?.setRoadNetwork(null)
            value?.setRoadNetwork(this)
        }

    // Sync relation with Vehicle
    private val vehicles = mutableListOf<Vehicle>()

    fun addVehicle(v: Vehicle) {
        if (vehicles.contains(v)) return

        vehicles.add(v)

        if (v.roadNetwork !== this) {
            v.roadNetwork = this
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

    fun setGraph(g: Graph) {
        graph = g
    }

    fun getGraph(): Graph? {
        return graph
    }
}
