package model

class Source(
    x: Double,
    y: Double,
    elevation:Int,
    private val direction: Double,
    private var spawnRate: Double,
    private val color: String,
    private var spawnCount: Int,
    graph: Graph
) : Point(x, y, elevation,graph) {

    // Getter & Setter

    fun getDirection(): Double = direction

    fun getSpawnRate(): Double = spawnRate
    fun setSpawnRate(value: Double) { spawnRate = value }

    fun getColor(): String = color

    fun getSpawnCount(): Int = spawnCount
    fun setSpawnCount(value: Int) { spawnCount = value }
}
