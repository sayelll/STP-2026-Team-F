import org.jgrapht.alg.drawing.model.Points

class Vehicle(
    private val type: VehicleType,
    private var currentPoint: Point,
    private val color: String,
    private val id: Int,
    initRoadNetwork: RoadNetwork
) : VehicleType(0.0, "Type", 0.0) {

    // Attributes

    // Sync relation with RoadNetwork
    internal var roadNetwork: RoadNetwork = initRoadNetwork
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
    }

    // Getter & Setter

    fun getType(): VehicleType = type

    fun getCurrentPoint(): Point = currentPoint
    fun setCurrentPoint(value: Point) { currentPoint = value }

    fun getColor(): String = color

    fun getId(): Int = id

    fun getRoadNetwork(): RoadNetwork = roadNetwork
    fun setRoadNetwork(value: RoadNetwork) { roadNetwork = value }

    fun getPoint(): Point? = point
    fun setPoint(value: Point?) { point = value }
}
