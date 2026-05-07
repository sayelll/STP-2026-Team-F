package model

import kotlin.math.sqrt

class Vehicle(
    private val type: VehicleType,
    private var x: Double,
    private var y: Double,
    private var currentPoint: Point,
    private val color: String,
    private val id: Int,
    private var roadNetwork: RoadNetwork,
    private val path: MutableList<Point> = mutableListOf()
) {

    init {
        roadNetwork.addVehicle(this)
        this.x = currentPoint.getX()
        this.y = currentPoint.getY()
    }

    internal var point: Point? = null

    fun update(dt: Double) {
        if (path.isEmpty()) {
            roadNetwork.removeVehicle(this)
            return
        }

        val targetPoint = path.first()
        val targetX = targetPoint.getX()
        val targetY = targetPoint.getY()

        val dx = targetX - x
        val dy = targetY - y
        val distanceToTarget = sqrt(dx * dx + dy * dy)

        val step = type.getSpeed() * dt

        if (distanceToTarget <= step) {
            x = targetX
            y = targetY
            currentPoint = targetPoint
            path.removeAt(0)

            if (currentPoint is Sink) {
                val sink = currentPoint as Sink
                sink.setReceivedCount(sink.getReceivedCount() + 1)
            }
        } else {
            val dirX = dx / distanceToTarget
            val dirY = dy / distanceToTarget

            x += dirX * step
            y += dirY * step
        }
    }

    fun getColor(): String = color

    // Getter & Setter (wie bisher)
    fun getX(): Double = x
    fun getY(): Double = y

    fun getType(): VehicleType = type
    fun getCurrentPoint(): Point = currentPoint
    fun getId(): Int = id

    fun getRoadNetwork(): RoadNetwork = roadNetwork
    fun setRoadNetwork(value: RoadNetwork) {
        if (roadNetwork === value) return
        val old = roadNetwork
        roadNetwork = value
        old.removeVehicle(this)
        value.addVehicle(this)
    }

    fun getPoint(): Point? = point
    fun setPoint(value: Point?) {
        if (point === value) return
        val old = point
        point = value
        old?.vehicle = null
        value?.vehicle = this
    }

    fun getPath(): MutableList<Point> = path
}
