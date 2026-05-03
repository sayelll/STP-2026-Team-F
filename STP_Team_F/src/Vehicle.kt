class Vehicle(
    private val type: VehicleType,
    private val path: List<Point>,
    private var currentPoint: Point,
    private val color: String,
    private val id: Int
) {
    fun update(dt: Double) {
    }
}
