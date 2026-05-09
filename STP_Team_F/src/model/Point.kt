package model

open class Point(
    private val x: Double,
    private val y: Double,
    private var graph: Graph
) {
    // Attributes

    // Sync relation with domain.Graph

    init {
        graph.addPoint(this)
    }

    // Sync relation with domain.Vehicle
    internal var vehicle: Vehicle? = null

    // Sync relation with domain.Edge
    internal var edge: Edge? = null

    // calculates distance (euklid) between two points
    fun distanceTo(other: Point): Double {
        val dx = other.getX() - this.getX()
        val dy = other.getY() - this.getY()
        return kotlin.math.sqrt(dx * dx + dy * dy)
    }

    // generates new point on road between this and target, and t is current position of vehicle between both points
    fun interpolateTo(target: Point, t: Double): Point {
        val newX = this.getX() + (target.getX() - this.getX()) * t
        val newY = this.getY() + (target.getY() - this.getY()) * t
        return Point(newX, newY, this.getGraph())
    }

    // Getter & Setter

    fun getX(): Double = x

    fun getY(): Double = y

    fun getGraph(): Graph = graph
    fun setGraph(value: Graph) {
        if (graph === value) return
        val old = graph
        graph = value
        old.removePoint(this)
        value.addPoint(this)
    }

    fun getVehicle(): Vehicle? = vehicle
    fun setVehicle(value: Vehicle?) {
        if (vehicle === value) return
        val old = vehicle
        vehicle = value
        old?.point = null
        value?.point = this
    }

    fun getEdge(): Edge? = edge
    fun setEdge(value: Edge?) { edge = value }
}
