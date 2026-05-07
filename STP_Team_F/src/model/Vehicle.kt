package model

class Vehicle(
    private val type: VehicleType,
    private var currentPoint: Point,
    private val color: String,
    private val id: Int,
    private var roadNetwork: RoadNetwork,
    private val path: MutableList<Point> = mutableListOf()
) {

    // Attributes

    // Sync relation with domain.RoadNetwork

    init {
        roadNetwork.addVehicle(this)
    }

    // Sync relation with domain.Point
    internal var point: Point? = null

    // Functions

    fun update(dt: Double) {
        if (path.isEmpty()) return

        val speed = type.getSpeed() / 3.6
        var distanceToTravel = speed * dt

        while (distanceToTravel > 0 && path.isNotEmpty()) {
            val nextWaypoint = path.first()
            val distToNext = currentPoint.distanceTo(nextWaypoint)

            if (distanceToTravel >= distToNext) {
                distanceToTravel -= distToNext
                currentPoint = path.removeAt(0)
            } else {
                val t = distanceToTravel / distToNext
                currentPoint = currentPoint.interpolateTo(nextWaypoint, t)
                distanceToTravel = 0.0
            }
        }
    }

    // Getter & Setter

    fun getType(): VehicleType = type

    fun getCurrentPoint(): Point = currentPoint
    fun setCurrentPoint(value: Point) {
        currentPoint = value
    }

    fun getColor(): String = color

    fun getId(): Int = id

    fun getRoadNetwork(): RoadNetwork = roadNetwork
    fun setRoadNetwork(value: RoadNetwork) {
        if (roadNetwork === value) return
        val old = roadNetwork
        roadNetwork = value
        old.removeVehicle(this)
        value.addVehicle(this)
    }

    fun getPoint(): Point? = point
    fun setPoint(value: Point?) {
        if (point === value) return
        val old = point
        point = value
        old?.vehicle = null
        value?.vehicle = this
    }

    fun getPath(): List<Point> = path
}
