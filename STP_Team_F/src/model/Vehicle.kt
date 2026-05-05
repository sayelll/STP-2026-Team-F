package model

class Vehicle(
    private val type: VehicleType,
    private var currentPoint: Point,
    private val color: String,
    private val id: Int,
    private var roadNetwork: RoadNetwork,
    private var path: MutableList<Point> = mutableListOf()
) {

    // Attributes

    init {
        roadNetwork.addVehicle(this)
        initPath(roadNetwork.getGraph())
    }

    private var point: Point? = null

    // Functions

    fun update(dt: Double) {
        //TODO
    }

    private fun initPath(graph: Graph) {
        val source = currentPoint as? Source ?: throw IllegalArgumentException("currentPoint from vehicle " + id +
            " is not a Source")
        val shortestPath = graph.getBestPath(source)
        path = shortestPath
    }

    // Getter & Setter

    fun getType(): VehicleType = type

    fun getCurrentPoint(): Point = currentPoint
    fun setCurrentPoint(value: Point) {
        currentPoint = value
    }

    fun getColor(): String = color

    fun getId(): Int = id

    // Sync relation with RoadNetwork
    fun getRoadNetwork(): RoadNetwork = roadNetwork
    fun setRoadNetwork(value: RoadNetwork) {
        if (roadNetwork === value) return
        val old = roadNetwork
        roadNetwork = value
        old.removeVehicle(this)
        value.addVehicle(this)
    }

    // Sync relation with Point
    fun getPoint(): Point? = point
    fun setPoint(value: Point?) {
        if (point === value) return
        val old = point
        point = value
        old?.setVehicle(null)
        value?.setVehicle(this)
    }

    fun getPath(): List<Point> = path
}
