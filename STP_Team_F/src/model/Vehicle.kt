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
    companion object {
        private const val INTERSECTION_CLEARANCE_TIME_SECONDS = 0.1
    }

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
    private val occupiedIntersections = mutableSetOf<Point>()

    // Functions

    fun update(
        dt: Double,
        speedLimit: Double? = null,
        simulationTime: Double = 0.0,
        intersectionStopDistance: Double = 0.0,
        intersectionExitDistance: Double = 0.0,
        maxTravelDistance: Double? = null,
        brakingDeceleration: Double = type.getMaxAcceleration(),
        graphUnitsPerMeter: Double = 1.0
    ) {
        releaseOccupiedIntersectionsIfCleared(simulationTime, intersectionExitDistance)

        if (path.isEmpty()) {
            currentSpeed = 0.0
            return
        }

        updateSpeed(dt, speedLimit, brakingDeceleration)
        moveAlongPath(dt, simulationTime, intersectionStopDistance, intersectionExitDistance, maxTravelDistance, graphUnitsPerMeter)
        releaseOccupiedIntersectionsIfCleared(simulationTime, intersectionExitDistance)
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
    private fun updateSpeed(dt: Double, speedLimit: Double?, brakingDeceleration: Double) {
        val maxSpeedMs = min(type.getMaxSpeed() / 3.6, speedLimit ?: Double.MAX_VALUE)
        // BUG: getMaxAcceleration() liefert km/h/s (in der UI als "km/h^2" angezeigt), wird aber
        // direkt als m/s² eingesetzt. currentSpeed + acceleration * dt mischt damit m/s mit km/h,
        // was Fahrzeuge ca. 3,6× zu stark beschleunigen lässt.

        // Fix: durch 3.6 teilen, analog zur Umrechnung von getMaxSpeed().
        val acceleration = type.getMaxAcceleration() / 3.6
        currentSpeed = if (currentSpeed > maxSpeedMs) {
            max(maxSpeedMs, currentSpeed - brakingDeceleration * dt)
        } else {
            min(maxSpeedMs, currentSpeed + acceleration * dt)
        }
    }

    private fun moveAlongPath(
        dt: Double,
        simulationTime: Double,
        intersectionStopDistance: Double,
        intersectionExitDistance: Double,
        maxTravelDistance: Double?,
        graphUnitsPerMeter: Double
    ) {
        // BUG: requestedDistance ist in Metern (currentSpeed [m/s] * dt [s]), aber maxTravelDistance
        // wird aus SimulationController mit Grapheinheiten übergeben (via distanceTo()-Aufrufe auf
        // Graphkoordinaten). Der min()-Vergleich mischt damit Meter mit Grapheinheiten.

        // Fix: requestedDistance in Grapheinheiten umrechnen, z.B. indem Vehicle.kt einen
        // graphUnitsPerMeter-Parameter erhält und requestedDistance mit diesem Faktor skaliert.
        val requestedDistance = currentSpeed * dt * graphUnitsPerMeter
        var distanceToTravel = min(requestedDistance, maxTravelDistance ?: Double.MAX_VALUE)
        if (distanceToTravel < requestedDistance) {
            currentSpeed = if (dt > 0.0) (distanceToTravel / graphUnitsPerMeter) / dt else 0.0
        }

        while (distanceToTravel > 0 && path.isNotEmpty()) {
            val nextWaypoint = path.first()
            currentAngle = calculateAngleTo(nextWaypoint)
            // BUG: distToNext ist in Grapheinheiten (Pixelkoordinaten), distanceToTravel aber in Metern.
            // Der direkte Vergleich (distanceToTravel >= distToNext) und die Interpolation
            // (t = distanceToTravel / distToNext) sind deshalb falsch – 1 Grapheinheit entspricht
            // je nach Transform ca. 2–3 Metern.

            // Fix: distanceToTravel vor der Schleife mit metersToGraphDistance() in Grapheinheiten
            // umrechnen, damit beide Werte dieselbe Einheit haben.
            val distToNext = currentPosition.distanceTo(nextWaypoint)
            if (roadNetwork.isVehicleWaitingForIntersection(this, nextWaypoint) &&
                roadNetwork.isFirstWaitingVehicle(this, currentGraphPoint, nextWaypoint) &&
                !roadNetwork.canEnterIntersection(this, currentGraphPoint, nextWaypoint, simulationTime)
            ) {
                val distanceToStopLine = distToNext - intersectionStopDistance
                if (distanceToTravel >= distanceToStopLine) {
                    if (distanceToStopLine > 0.0 && distToNext > 0.0) {
                        val t = distanceToStopLine / distToNext
                        currentPosition = currentPosition.interpolateTo(nextWaypoint, t)
                    }
                    currentSpeed = 0.0
                    return
                }
            }

            if (distanceToTravel >= distToNext) {
                if (!roadNetwork.requestIntersectionAccess(this, currentGraphPoint, nextWaypoint, simulationTime)) {
                    currentSpeed = 0.0
                    return
                }

                distanceToTravel -= distToNext
                val enteredIntersection = roadNetwork.isIntersection(nextWaypoint)
                currentGraphPoint = path.removeAt(0)
                currentPosition = currentGraphPoint.toPosition()
                if (enteredIntersection) {
                    occupiedIntersections.add(currentGraphPoint)
                }
                releaseOccupiedIntersectionsIfCleared(simulationTime, intersectionExitDistance)
            } else {
                val t = distanceToTravel / distToNext
                currentPosition = currentPosition.interpolateTo(nextWaypoint, t)
                releaseOccupiedIntersectionsIfCleared(simulationTime, intersectionExitDistance)
                distanceToTravel = 0.0
            }
        }
    }

    private fun releaseOccupiedIntersectionsIfCleared(simulationTime: Double, intersectionExitDistance: Double) {
        val clearedIntersections = occupiedIntersections
            .filter { intersection -> currentPosition.distanceTo(intersection) >= intersectionExitDistance }

        clearedIntersections.forEach { intersection ->
            roadNetwork.releaseIntersection(
                this,
                intersection,
                simulationTime,
                INTERSECTION_CLEARANCE_TIME_SECONDS
            )
            occupiedIntersections.remove(intersection)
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
