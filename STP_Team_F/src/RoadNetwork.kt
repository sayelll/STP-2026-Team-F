class RoadNetwork(
    val owner: Level
) {
    // Attributes

    // Sync relation with Graph
    var graph: Graph? = null
        set(value) {
            if (field === value) return

            val old = field
            field = value

            old?.roadNetwork = null
            value?.roadNetwork = this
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
    }

    fun removeRoad() {
    }
}
