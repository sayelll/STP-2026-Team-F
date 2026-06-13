package model

class Source(
    x: Double,
    y: Double,
    elevation: Int,
    graph: Graph,
    private val direction: Double,
    private var spawnCount: Int,
    private var vehicleSpawnQueue: MutableList<VehicleType>,
    private var screenX: Double = -1.0,
    private var screenY: Double = -1.0,
) : Point(x, y, elevation, graph) {

    // Getter & Setter

    fun getDirection(): Double = direction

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

    fun getVehicleSpawnQueue(): MutableList<VehicleType> = vehicleSpawnQueue
    fun setVehicleSpawnQueue(value: MutableList<VehicleType>) {
        vehicleSpawnQueue = value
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
}
