class Sink(
    x: Double,
    y: Double,
    private val color: String,
    private var receivedCount: Int
) : Point(x, y, false) {
}
