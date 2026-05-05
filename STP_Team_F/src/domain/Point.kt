package domain

open class Point(
    private val x: Double,
    private val y: Double,
    graph: Graph
) {
    // Attributes

    // Sync relation with domain.Graph
    internal var graph: Graph = graph

    init {
        graph.addPoint(this)
    }

    // Sync relation with domain.Vehicle
    internal var vehicle: Vehicle? = null

    // Sync relation with domain.Edge
    internal var edge: Edge? = null

    // Functions

    fun distanceTo(other: Point): Double {

        return TODO()
    }

    fun interpolateTo(other: Point, t: Double): Point {

        return TODO()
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
