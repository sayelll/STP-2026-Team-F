class Source(
    x: Double,
    y: Double,
    private val direction: Double,
    private val spawnRate: Double,
    private val color: String,
    private var spawnCount: Int
) : Point(x, y, false) {
}
