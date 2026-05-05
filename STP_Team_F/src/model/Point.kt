package model

open class Point(
    private val x: Double,
    private val y: Double,
    private var graph: Graph
) {
    // Attributes

    init {
        graph.addPoint(this)
    }

    private var vehicle: Vehicle? = null

    private var edge: Edge? = null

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

    // Sync relation with Graph
    fun getGraph(): Graph = graph
    fun setGraph(value: Graph) {
        if (graph === value) return
        val old = graph
        graph = value
        old.removePoint(this)
        value.addPoint(this)
    }

    // Sync relation with Vehicle
    fun getVehicle(): Vehicle? = vehicle
    fun setVehicle(value: Vehicle?) {
        if (vehicle === value) return
        val old = vehicle
        vehicle = value
        old?.setPoint(null)
        value?.setPoint(this)
    }

    fun getEdge(): Edge? = edge
    fun setEdge(value: Edge?) { edge = value }
}
