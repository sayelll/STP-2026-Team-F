class RoadNetwork(
    private val vehicles: MutableList<Vehicle> = mutableListOf(),
    initGraph: Graph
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

    //Funktionen
    fun addRoad(point: Point, edge: Edge) {
    }

    fun removeRoad() {
    }
}
