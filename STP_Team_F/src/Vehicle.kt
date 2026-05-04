class Vehicle(
    private val type: VehicleType,
    private val path: List<Point>,
    private var currentPoint: Point,
    private val color: String,
    private val id: Int,
    initRoadNetwork: RoadNetwork
) {
    // Attribute
    // reciprocal relationship RoadNetwork
    var roadNetwork: RoadNetwork = initRoadNetwork
        set(value) {
            if (field === value) return

            val old = field
            field = value

            old.removeVehicle(this)
            value.addVehicle(this)
        }
    init {
        initRoadNetwork.addVehicle(this)
    }

    // Functions
    fun update(dt: Double) {
    }
}
