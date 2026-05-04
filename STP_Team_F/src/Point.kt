open class Point(
    protected val x: Double,
    protected val y: Double,
    protected var hasVehicle: Boolean = false,
    initGraph: Graph
) {
    // Attributes

    // reciprocal relationship Graph
    var graph: Graph = initGraph
        set(value) {
            if (field === value) return

            val old = field
            field = value

            old.removePoint(this)
            value.addPoint(this)
        }
    init {
        initGraph.addPoint(this)
    }

    // reciprocal relationship Vehicle
    var vehicle: Vehicle? = null
        set(value) {
            if (field === value) return

            val old = field
            field = value

            old?.point = null
            value?.point = this
        }

    // reciprocal relationship Edge
    var edge: Edge? = null
        internal set

    // Functions
    fun distanceTo(other: Point): Double {
        return 0.0
    }

    fun interpolateTo(other: Point, t: Double): Point {
        return Point(0.0, 0.0, true, graph)
    }
}
