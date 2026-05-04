import korlibs.math.geom.*

data class Vehicle(
    val id: Int,
    var currentPoint: Point,
    val path: List<Point>,
    val speed: Double
)

object ScaleMapper {
    const val SCALE = 50.0
    const val PIXELS_PER_CM = 10.0
    fun toPixels(meters: Double): Double = (meters * 100.0 / SCALE) * PIXELS_PER_CM
}

class VehicleMovementController {
    private val vehicleProgress = mutableMapOf<Int, Int>()

    fun spawnVehicle(id: Int, startPoint: Point, path: List<Point>, speed: Double): Vehicle {
        vehicleProgress[id] = 0
        return Vehicle(id, startPoint, path, speed)
    }

    fun update(vehicle: Vehicle, dt: Double) {
        val currentIndex = vehicleProgress[vehicle.id] ?: 0
        if (currentIndex >= (vehicle.path.size - 1)) return

        val current = vehicle.currentPoint
        val target = vehicle.path[currentIndex + 1]
        val distance = current.distanceTo(target)
        val speedInPixels = ScaleMapper.toPixels(vehicle.speed)
        val step = speedInPixels * dt

        if (step >= distance) {
            vehicle.currentPoint = target
            vehicleProgress[vehicle.id] = currentIndex + 1
        } else {
            val ratio = step / distance
            vehicle.currentPoint = Point(
                current.x + (target.x - current.x) * ratio,
                current.y + (target.y - current.y) * ratio
            )
        }
    }
}
