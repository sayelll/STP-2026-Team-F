package model

import korlibs.korge.view.Container
import korlibs.korge.view.addUpdater
import korlibs.io.lang.CloseableCancellable
import service.GraphScreenTransform
import view.VehicleRenderer
import kotlin.math.atan2
import kotlin.math.min
import kotlin.time.Duration
import kotlin.time.DurationUnit

class Vehicle(
    private val type: VehicleType,
    private var currentPoint: Point,
    private val color: String,
    private val id: Int,
    private var roadNetwork: RoadNetwork,
    private val path: MutableList<Point> = mutableListOf()
) {

    // Attributes

    private var point: Point? = null

    init {
        roadNetwork.addVehicle(this)
    }

    // Sync relation with domain.Point
    internal var point: Point? = null


    private var currentAngle: Double = 0.0
    private var currentSpeed: Double = 0.0

    // Functions

    fun update(dt: Double) {
        if (path.isEmpty()) {
            currentSpeed = 0.0
            return
        }

        updateSpeed(dt)
        moveAlongPath(dt)
        checkArrivalAtDestination()
    }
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

    private fun updateSpeed(dt: Double) {
        val maxSpeedMs = type.getSpeed() / 3.6
        val acceleration = type.getAcceleration()
        currentSpeed = min(maxSpeedMs, currentSpeed + acceleration * dt)
    }

    private fun moveAlongPath(dt: Double) {
        var distanceToTravel = currentSpeed * dt

        while (distanceToTravel > 0 && path.isNotEmpty()) {
            val nextWaypoint = path.first()
            currentAngle = calculateAngleTo(nextWaypoint)
            val distToNext = currentPoint.distanceTo(nextWaypoint)

            if (distanceToTravel >= distToNext) {
                distanceToTravel -= distToNext
                currentPoint = path.removeAt(0)
            } else {
                val t = distanceToTravel / distToNext
                currentPoint = currentPoint.interpolateTo(nextWaypoint, t)
                distanceToTravel = 0.0
            }
        }
    }

    private fun checkArrivalAtDestination() {
        if (path.isEmpty()) {
            val finalPoint = currentPoint
            if (finalPoint is Sink) {
                finalPoint.setReceivedCount(finalPoint.getReceivedCount() + 1)
                roadNetwork.removeVehicle(this)
            }
        }
    }

    private fun calculateAngleTo(target: Point): Double {
        val dx = target.getX() - currentPoint.getX()
        val dy = target.getY() - currentPoint.getY()
        return atan2(dy, dx)
    }
    // Getter & Setter

    fun getType(): VehicleType = type

    fun getCurrentPoint(): Point = currentPoint
    fun setCurrentPoint(value: Point) {
        currentPoint = value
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
