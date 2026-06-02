package model

import kotlin.math.atan2
import kotlin.math.max
import kotlin.math.min

class Vehicle(
    private val type: VehicleType,
    currentPoint: Point,
    private val color: String,
    private val id: Int,
    private var roadNetwork: RoadNetwork,
    private val path: MutableList<Point> = mutableListOf()
) {

    // Attributes

    init {
        roadNetwork.addVehicle(this)
    }

    // Sync relation with domain.Point
    private var point: Point? = null

    private var currentPosition: Position = currentPoint.toPosition()
    private var currentGraphPoint: Point = currentPoint

    private var currentAngle: Double = 0.0
    private var currentSpeed: Double = 0.0

    // Functions

    fun update(dt: Double, speedLimit: Double? = null) {
        if (path.isEmpty()) {
            currentSpeed = 0.0
            return
        }

        updateSpeed(dt, speedLimit)
        moveAlongPath(dt)
        checkArrivalAtDestination()
    }
    /*
    fun drive(parent: Container, pixelsPerMeter: Double = 1.0, transform: GraphScreenTransform): Container {
        val vehicleRenderer = VehicleRenderer(pixelsPerMeter, transform)
        val vehicleView = with(vehicleRenderer) {
            parent.createVehicleView(this@Vehicle)
        }

        vehicleRenderer.updateView(vehicleView, this)
        var updater: CloseableCancellable? = null
        updater = vehicleView.addUpdater { dt: Duration ->
            update(dt.toDouble(DurationUnit.SECONDS))
            vehicleRenderer.updateView(vehicleView, this@Vehicle)

            if (path.isEmpty()) {
                updater?.close()
                vehicleView.removeFromParent()
            }
        }

        return vehicleView
    }
*/
    private fun updateSpeed(dt: Double, speedLimit: Double?) {
        val maxSpeedMs = min(type.getSpeed() / 3.6, speedLimit ?: Double.MAX_VALUE)
        val acceleration = type.getAcceleration()
        currentSpeed = if (currentSpeed > maxSpeedMs) {
            max(maxSpeedMs, currentSpeed - acceleration * dt)
        } else {
            min(maxSpeedMs, currentSpeed + acceleration * dt)
        }
    }

    private fun moveAlongPath(dt: Double) {
        var distanceToTravel = currentSpeed * dt

        while (distanceToTravel > 0 && path.isNotEmpty()) {
            val nextWaypoint = path.first()
            currentAngle = calculateAngleTo(nextWaypoint)
            val distToNext = currentPosition.distanceTo(nextWaypoint)

            if (distanceToTravel >= distToNext) {
                distanceToTravel -= distToNext
                currentGraphPoint = path.removeAt(0)
                currentPosition = currentGraphPoint.toPosition()
            } else {
                val t = distanceToTravel / distToNext
                currentPosition = currentPosition.interpolateTo(nextWaypoint, t)
                distanceToTravel = 0.0
            }
        }
    }

    fun forceStop() {
        currentSpeed = 0.0
    }

    private fun checkArrivalAtDestination() {
        if (path.isEmpty()) {
            val finalPoint = currentGraphPoint
            if (finalPoint is Sink) {
                finalPoint.setReceivedCount(finalPoint.getReceivedCount() + 1)
                roadNetwork.removeVehicle(this)
            }
        }
    }

    private fun calculateAngleTo(target: Point): Double {
        val dx = target.getX() - currentPosition.x
        val dy = target.getY() - currentPosition.y
        return atan2(dy, dx)
    }
    // Getter & Setter

    fun getType(): VehicleType = type

    fun getCurrentPosition(): Position = currentPosition

    fun getCurrentPoint(): Point = currentGraphPoint

    fun setCurrentPoint(value: Point) {
        currentGraphPoint = value
        currentPosition = value.toPosition()
    }

    fun getColor(): String = color

    fun getId(): Int = id

    // Sync relation with RoadNetwork
    fun getRoadNetwork(): RoadNetwork = roadNetwork
    fun setRoadNetwork(value: RoadNetwork) {
        if (roadNetwork === value) return
        val old = roadNetwork
        roadNetwork = value
        old.removeVehicle(this)
        value.addVehicle(this)
    }

    // Sync relation with Point
    fun getPoint(): Point? = point
    fun setPoint(value: Point?) {
        if (point === value) return
        val old = point
        point = value
        old?.setVehicle(null)
        value?.setVehicle(this)
    }

    fun getPath(): List<Point> = path

    fun getCurrentAngle(): Double = currentAngle

    fun getCurrentSpeed(): Double = currentSpeed
}
