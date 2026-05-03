open class Point(
    protected val x: Double,
    protected val y: Double,
    protected var hasVehicle: Boolean = false
) {
    fun distanceTo(other: Point): Double {
        return 0.0
    }

    fun interpolateTo(other: Point, t: Double): Point {
        return Point(0.0, 0.0)
    }
}
