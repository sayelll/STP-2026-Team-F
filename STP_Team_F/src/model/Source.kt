package model

class Source(
    x: Double,
    y: Double,
    elevation: Int,
    private val direction: Double,
    private var spawnRate: Double,
    private val color: String,
    private var spawnCount: Int,
    private var maxSpawnCount: Int,
    private var vehicleSpawnQueue: MutableList<VehicleType>,
    private var spawnTimer: Double = 0.0,
    graph: Graph,
    private var screenX: Double = -1.0,
    private var screenY: Double = -1.0,
) : Point(x, y, elevation, graph) {

    // Getter & Setter

    fun getDirection(): Double = direction

    fun getSpawnRate(): Double = spawnRate
    fun setSpawnRate(value: Double) {
        spawnRate = value
    }

    fun getColor(): String = color

    fun getScreenX(): Double = screenX
    fun getScreenY(): Double = screenY

    fun setScreenX(value: Double) {
        screenX = value
    }

    fun setScreenY(value: Double) {
        screenY = value
    }

    fun getSpawnCount(): Int = spawnCount
    fun setSpawnCount(value: Int) {
        spawnCount = value
    }

    fun getMaxSpawnCount(): Int = maxSpawnCount
    fun setMaxSpawnCount(value: Int) {
        maxSpawnCount = value
    }

    fun getVehicleSpawnQueue(): MutableList<VehicleType> = vehicleSpawnQueue
    fun setVehicleSpawnQueue(value: MutableList<VehicleType>) {
        vehicleSpawnQueue = value
    }

    fun getSpawnTimer(): Double = spawnTimer
    fun setSpawnTimer(value: Double) {
        spawnTimer = value
    }

    // Spawn-Logik

    fun addVehicle(type: VehicleType){
        vehicleSpawnQueue.add(type)
    }

    fun removeVehicle(type: VehicleType) {
        val index = vehicleSpawnQueue.indexOfFirst { it == type }
        if (index != -1) {
            vehicleSpawnQueue.removeAt(index)
        }
    }
    // Increases the internal spawn timer by the elapsed delta time.
    fun updateTimer(dt: Double) {
        spawnTimer += dt
    }

    // Checks whether the source is allowed to spawn a vehicle:
    //     - enough time passed?
    //     - spawn limit not reached?
    //     - queue not empty?
    fun canSpawn(): Boolean {
        return spawnTimer >= spawnRate &&
            spawnCount < maxSpawnCount &&
            spawnCount < vehicleSpawnQueue.size
    }

    // Provides the next vehicle type to spawn
    // If spawning is not allowed, return nothing
    // else
    // - timer reset
    // - spawn counter is incremented,
    // - Remove and return the next vehicle type from the queue
    fun provideSpawnData(): VehicleType? {
        if (!canSpawn()) return null
        spawnTimer = 0.0
        val vehicleToSpawn = vehicleSpawnQueue[spawnCount]
        spawnCount++

        return vehicleToSpawn
    }
}
