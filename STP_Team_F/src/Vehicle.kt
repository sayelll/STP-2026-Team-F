class Vehicle(
    private val type: VehicleType,
    private var currentPoint: Point,
    private val color: String,
    private val id: Int,
    roadNetwork: RoadNetwork
) {

    // Attributes

    // Sync relation with RoadNetwork
    internal var roadNetwork: RoadNetwork = roadNetwork
        set(value) {
            if (field === value) return

            val old = field
            field = value

            old.removeVehicle(this)
            value.addVehicle(this)
        }

    init {
        roadNetwork.addVehicle(this)
    }

    // Sync relation with Point
    internal var point: Point? = null
        set(value) {
            if (field === value) return

            val old = field
            field = value

            old?.vehicle = null
            value?.vehicle = this
        }

    // Functions

    fun update(dt: Double) {
        //TODO
    }

    // Getter & Setter

    fun getType(): VehicleType = type

    fun getCurrentPoint(): Point = currentPoint
    fun setCurrentPoint(value: Point) {
        currentPoint = value
    }

    fun getColor(): String = color

    fun getId(): Int = id

    fun getRoadNetwork(): RoadNetwork = this@Vehicle.roadNetwork
    fun setRoadNetwork(value: RoadNetwork) {
        this@Vehicle.roadNetwork = value
    }

    fun getPoint(): Point? = point
    fun setPoint(value: Point?) {
        point = value
    }
}
