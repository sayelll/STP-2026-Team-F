open class Point(
    protected val x: Double,
    protected val y: Double,
    protected var hasVehicle: Boolean = false,
    graph: Graph
) {
    // Attributes

    // Sync relation with Graph
    internal var graph: Graph = graph
        set(value) {
            if (field === value) return

            val old = field
            field = value

            old.removePoint(this)
            value.addPoint(this)
        }

    init {
        graph.addPoint(this)
    }

    // Sync relation with Vehicle
    internal var vehicle: Vehicle? = null
        set(value) {
            if (field === value) return

            val old = field
            field = value

            old?.point = null
            value?.point = this
        }

    // Sync relation with Edge
    internal var edge: Edge? = null

    // Functions

    fun distanceTo(other: Point): Double {
        //TODO
        return 0.0
    }

    fun interpolateTo(other: Point, t: Double): Point {
        //TODO
        return Point(0.0, 0.0, true, this@Point.graph)
    }

    // Getter & Setter

    fun getX(): Double = x

    fun getY(): Double = y

    fun getHasVehicle(): Boolean = hasVehicle
    fun setHasVehicle(value: Boolean) { hasVehicle = value }

    fun getGraph(): Graph = this@Point.graph
    fun setGraph(value: Graph) { this@Point.graph = value }

    fun getVehicle(): Vehicle? = vehicle
    fun setVehicle(value: Vehicle?) { vehicle = value }

    fun getEdge(): Edge? = edge
    fun setEdge(value: Edge?) { edge = value }
}
