class Source(
    x: Double,
    y: Double,
    private val direction: Double,
    private val spawnRate: Double,
    private val color: String,
    private var spawnCount: Int,
    initGraph: Graph
) : Point(x, y, false, initGraph) {

    // Getter & Setter

    fun getDirection(): Double = direction

    fun getSpawnRate(): Double = spawnRate

    fun getColor(): String = color

    fun getSpawnCount(): Int = spawnCount
    fun setSpawnCount(value: Int) { spawnCount = value }
}
