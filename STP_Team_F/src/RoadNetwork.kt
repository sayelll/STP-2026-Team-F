class RoadNetwork(
    val owner: Level
) {
    // Attribute

    // reciprocal relationship Graph
    var graph: Graph? = null
        set(value) {
            if (field === value) return

            val old = field
            field = value

            old?.roadNetwork = null
            value?.roadNetwork = this
        }

    // reciprocal relationship Vehicle
    private val vehicles = mutableListOf<Vehicle>()

    fun addVehicle(v: Vehicle) {
        if(vehicles.contains(v)) return

        vehicles.add(v)

        if(v.roadNetwork !== this) {
            v.roadNetwork = this
        }
    }

    fun removeVehicle(v: Vehicle) {
        if(!vehicles.contains(v)) return

        vehicles.remove(v)
    }

    //Funktionen
    fun addRoad(point: Point, edge: Edge) {
    }

    fun removeRoad() {
    }
}
