package service

import korlibs.io.lang.CloseableCancellable
import korlibs.io.lang.cancel
import korlibs.korge.view.Container
import korlibs.korge.view.addUpdater
import model.Graph
import model.Level
import model.Point
import model.Position
import model.Source
import model.Vehicle
import model.VehicleType
import model.toPosition
import kotlin.math.abs
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sqrt
import kotlin.time.DurationUnit
import utils.Constants.mu

class SimulationController(
    private val level: Level,
    private val simulationLayer: Container,
    private val transform: GraphScreenTransform,
    private val visualGraph: Graph,
    private val pathPoints: List<Point> = emptyList(),
    private val pixelsPerMeter: Double = 4.8,
    private val sourcePathsByColor: Map<Source, Map<String, List<Point>>> = emptyMap(),
    private val onSimulationFinished: () -> Unit = {}
) {
    private data class SourceSimulationState(
        val source: Source,
        val pathsByColor: Map<String, List<Point>>,
        var spawnTimer: Double,
        var spawnCount: Int,
        val maxSpawnCount: Int,
        val vehicleQueue: MutableList<VehicleType>
    )

    internal data class CurveKey(val previous: Point, val current: Point, val next: Point)

    private data class CurveLimit(
        val point: Point,
        val distanceMeters: Double,
        val speedLimitMetersPerSecond: Double
    )

    private val activeVehicles = mutableListOf<Vehicle>()
    private val vehicleViews = mutableMapOf<Vehicle, Container>()
    private val curveRadiusByKey = mutableMapOf<CurveKey, Double>()
    private val curveKeysByVehicleId = mutableMapOf<Int, List<CurveKey>>()
    private val renderer = VehicleRenderer(pixelsPerMeter, transform)
    private var updater: CloseableCancellable? = null
    private var nextVehicleId = 1
    private val sourceStates = mutableListOf<SourceSimulationState>()
    private var simulationSpawnTimer = 0.0
    private var simulationElapsedTime = 0.0
    private var simulationSpawnCount = 0
    private var simulationMaxSpawnCount = 0
    private var simulationVehicleQueue = mutableListOf<VehicleType>()
    private var congestionOccurred = false
    private var deadlockOccurred = false

    companion object {
        private const val MIN_FOLLOWING_DISTANCE_IN_METERS = 2.0
        private const val POSITION_TOLERANCE_IN_METERS = 0.01
        private const val INTERSECTION_APPROACH_DISTANCE_IN_METERS = 8.0
        private const val INTERSECTION_STOP_DISTANCE_IN_METERS = 7.5
        private const val INTERSECTION_EXIT_DISTANCE_IN_METERS = 4.0
        private const val INTERSECTION_BRAKING_BUFFER_IN_METERS = 20.0
        private const val INTERSECTION_QUEUE_JOIN_DISTANCE_IN_METERS = 5.0
        private const val CURVE_LOOKAHEAD_BUFFER_IN_METERS = 20.0
        private const val GRAVITY = 9.81
        private const val CAR_BRAKING_DECELERATION = 9.0
        private const val MOTORCYCLE_BRAKING_DECELERATION = 8.0
        private const val TRUCK_BRAKING_DECELERATION = 6.5
        private const val CURVE_AREA_EPSILON = 0.000001
    }


    fun startSimulation() {
        // end the current simulation
        stopSimulation()
        val source = level.getSource()
        val roadNetwork = level.getRoadNetwork()
        sourceStates.clear()

        val configuredSources = level.getSources()

        configuredSources.forEach { source ->
            val fallbackPathsByColor = source.getVehicleSpawnQueue()
                .map { it.getColor() }
                .distinct()
                .associateWith { pathPoints }
            val pathsForSource = when {
                sourcePathsByColor.isNotEmpty() -> sourcePathsByColor[source].orEmpty()
                pathPoints.isNotEmpty() -> fallbackPathsByColor
                else -> emptyMap()
            }
            sourceStates.add(
                SourceSimulationState(
                    source = source,
                    pathsByColor = pathsForSource,
                    spawnTimer = 0.0,
                    spawnCount = 0,
                    maxSpawnCount = source.getMaxSpawnCount(),
                    vehicleQueue = source.getVehicleSpawnQueue().toMutableList()
                )
            )
        }

        // start the simulation
        updater = simulationLayer.addUpdater { dt ->
            val dtSec = dt.toDouble(DurationUnit.SECONDS)
            simulationElapsedTime += dtSec
            simulationSpawnTimer += dtSec
            // spawn vehicles, if timer is over
            sourceStates.forEach { sourceState ->
                sourceState.spawnTimer += dtSec
                provideSimulationSpawnData(sourceState)?.let { type ->
                    sourceState.pathsByColor[type.getColor()]?.takeIf { it.isNotEmpty() }?.let { path ->
                        val vehicle = Vehicle(
                            type = type,
                            currentPoint = path.first(),
                            color = type.getColor(),
                            id = nextVehicleId++,
                            roadNetwork = roadNetwork,
                            path = path.drop(1).toMutableList()
                        )
                        assignCurveKeysToVehicle(vehicle, path)
                        activeVehicles.add(vehicle)
                        roadNetwork.addVehicle(vehicle)
                        vehicleViews[vehicle] = renderer.run { simulationLayer.createVehicleView(vehicle) }

                        println("${type.getName()} spawned with ID ${vehicle.getId()}. actice vehicles. ${activeVehicles.size}")
                    }
                }
            }

            // check physical rules and street rules
            val ruleLimits = applyRules(activeVehicles, dtSec)
            val intersectionStopDistance = metersToGraphDistance(INTERSECTION_STOP_DISTANCE_IN_METERS)
            val intersectionExitDistance = metersToGraphDistance(INTERSECTION_EXIT_DISTANCE_IN_METERS)
            activeVehicles.toList().forEach { vehicle ->
                vehicle.update(
                    dtSec,
                    ruleLimits.speedLimits[vehicle.getId()],
                    simulationElapsedTime,
                    intersectionStopDistance,
                    intersectionExitDistance,
                    ruleLimits.maxTravelDistances[vehicle.getId()],
                    brakingDeceleration(vehicle)
                )
                // check, if sink is reached
                if (vehicle.getPath().isEmpty()) {
                    removeVehicle(vehicle)
                } else {
                    vehicleViews[vehicle]?.let { view -> renderer.updateView(view, vehicle) }
                }
            }
            if (isSimulationFinished()) stopSimulation() }
    }

    private fun provideSimulationSpawnData(sourceState: SourceSimulationState): VehicleType? {
        val nextType = sourceState.vehicleQueue.firstOrNull() ?: return null
        val nextPath = sourceState.pathsByColor[nextType.getColor()]

        if (sourceState.spawnTimer < sourceState.source.getSpawnRate() ||
            sourceState.spawnCount >= sourceState.maxSpawnCount ||
            nextPath.isNullOrEmpty() ||
            !hasMinimumSpawnDistance(nextType, nextPath)
        ) {
            return null
        }

        sourceState.spawnTimer = 0.0
        sourceState.spawnCount++
        sourceState.source.setSpawnCount(sourceState.spawnCount)
        return sourceState.vehicleQueue.removeAt(0)
    }

    // here all logical checks are applied to the vehicles one after the other.
    private data class RuleLimits(
        val speedLimits: Map<Int, Double>,
        val maxTravelDistances: Map<Int, Double>
    )

    private fun applyRules(activeVehicles: List<Vehicle>, dtSec: Double): RuleLimits {
        val speedLimits = calculateFollowingSpeedLimits(activeVehicles, dtSec).toMutableMap()
        val maxTravelDistances = calculateFollowingTravelLimits(activeVehicles).toMutableMap()
        val intersectionSpeedLimits = calculateIntersectionSpeedLimits(activeVehicles)
        intersectionSpeedLimits.forEach { (vehicleId, intersectionLimit) ->
            speedLimits[vehicleId] = min(speedLimits[vehicleId] ?: intersectionLimit, intersectionLimit)
        }
        val curveSpeedLimits = calculateCurveSpeedLimits(activeVehicles)
        curveSpeedLimits.forEach { (vehicleId, curveLimit) ->
            speedLimits[vehicleId] = min(speedLimits[vehicleId] ?: curveLimit, curveLimit)
        }
        // TODO: checkRightBeforeLeftRules(activeVehicles)
        // TODO: checkTrafficRules(activeVehicles)
        return RuleLimits(speedLimits, maxTravelDistances)
    }

    private data class UpcomingIntersection(
        val intersection: Point,
        val incomingPoint: Point,
        val distance: Double
    )

    // Calculates the maximum braking deceleration either limited by the VehicleType or the weather
    private fun brakingDeceleration(vehicle: Vehicle): Double {
        return min(vehicleBrakingLimit(vehicle.getType()), mu * GRAVITY)
    }

    // Returns the VehicleType-dependent braking limit
    private fun vehicleBrakingLimit(type: VehicleType): Double {
        return when (type.getName()) {
            "Truck" -> TRUCK_BRAKING_DECELERATION
            "Motorcycle" -> MOTORCYCLE_BRAKING_DECELERATION
            else -> CAR_BRAKING_DECELERATION
        }
    }

    private fun calculateIntersectionSpeedLimits(activeVehicles: List<Vehicle>): Map<Int, Double> {
        val roadNetwork = level.getRoadNetwork()
        val stopDistanceBeforeIntersection = metersToGraphDistance(INTERSECTION_STOP_DISTANCE_IN_METERS)
        val speedLimits = mutableMapOf<Int, Double>()

        activeVehicles.forEach { vehicle ->
            val upcomingIntersection = findUpcomingIntersection(vehicle) ?: return@forEach
            val approachDistance = intersectionApproachDistance(vehicle)
            if (upcomingIntersection.distance > approachDistance &&
                !roadNetwork.isVehicleWaitingForIntersection(vehicle, upcomingIntersection.intersection)
            ) {
                return@forEach
            }

            if (roadNetwork.canEnterIntersection(
                    vehicle,
                    upcomingIntersection.incomingPoint,
                    upcomingIntersection.intersection,
                    simulationElapsedTime
                )
            ) {
                return@forEach
            }

            val availableStoppingDistance = upcomingIntersection.distance - stopDistanceBeforeIntersection
            val brakingDeceleration = brakingDeceleration(vehicle)
            speedLimits[vehicle.getId()] = if (availableStoppingDistance <= 0.0) {
                0.0
            } else {
                sqrt(2.0 * brakingDeceleration * availableStoppingDistance)
            }

            if (!isAtIntersectionQueueJoinDistance(availableStoppingDistance)) {
                return@forEach
            }

            roadNetwork.registerIntersectionWait(
                vehicle,
                upcomingIntersection.incomingPoint,
                upcomingIntersection.intersection
            )
            if (!roadNetwork.isFirstWaitingVehicle(
                    vehicle,
                    upcomingIntersection.incomingPoint,
                    upcomingIntersection.intersection
                )
            ) {
                return@forEach
            }
        }

        return speedLimits
    }

    private fun isAtIntersectionQueueJoinDistance(availableStoppingDistance: Double): Boolean {
        return availableStoppingDistance <= metersToGraphDistance(INTERSECTION_QUEUE_JOIN_DISTANCE_IN_METERS)
    }

    private fun intersectionApproachDistance(vehicle: Vehicle): Double {
        val brakingDeceleration = brakingDeceleration(vehicle)
        val brakingDistance = if (brakingDeceleration <= 0.0) {
            0.0
        } else {
            vehicle.getCurrentSpeed() * vehicle.getCurrentSpeed() / (2.0 * brakingDeceleration)
        }
        val minimumApproachDistance = metersToGraphDistance(INTERSECTION_APPROACH_DISTANCE_IN_METERS)
        val stopDistanceBeforeIntersection = metersToGraphDistance(INTERSECTION_STOP_DISTANCE_IN_METERS)
        val brakingBuffer = metersToGraphDistance(INTERSECTION_BRAKING_BUFFER_IN_METERS)

        return maxOf(minimumApproachDistance, brakingDistance + stopDistanceBeforeIntersection + brakingBuffer)
    }

    private fun findUpcomingIntersection(vehicle: Vehicle): UpcomingIntersection? {
        val roadNetwork = level.getRoadNetwork()
        var traveledDistance = 0.0
        var segmentStart = vehicle.getCurrentPosition()
        var previousGraphPoint = vehicle.getCurrentPoint()

        vehicle.getPath().forEach { waypoint ->
            traveledDistance += segmentStart.distanceTo(waypoint)
            if (roadNetwork.isIntersection(waypoint)) {
                return UpcomingIntersection(
                    intersection = waypoint,
                    incomingPoint = previousGraphPoint,
                    distance = traveledDistance
                )
            }

            previousGraphPoint = waypoint
            segmentStart = waypoint.toPosition()
        }

        return null
    }

    // Checks distances along the route and limits follower speed to keep a 2m gap.
    private fun calculateFollowingSpeedLimits(activeVehicles: List<Vehicle>, dtSec: Double): Map<Int, Double> {
        if (dtSec <= 0.0) return emptyMap()

        val speedLimits = mutableMapOf<Int, Double>()
        for (i in activeVehicles.indices) {
            val vehicleA = activeVehicles[i]
            val vehicleID = vehicleA.getId()

            for (j in activeVehicles.indices) {
                if (i == j) continue
                val vehicleB = activeVehicles[j]
                val centerDistance = distanceAlongPathToPosition(
                    startPosition = vehicleA.getCurrentPosition(),
                    path = vehicleA.getPath(),
                    targetPosition = vehicleB.getCurrentPosition()
                ) ?: continue
                if (centerDistance <= 0.0) continue

                val edgeDistance = centerDistance - (getVehicleRadius(vehicleA) + getVehicleRadius(vehicleB))
                val availableClosingDistance = edgeDistance - minFollowingDistance()
                val leaderSpeed = vehicleB.getCurrentSpeed()
                val brakingDeceleration = brakingDeceleration(vehicleA)
                val speedLimit = if (availableClosingDistance <= 0.0) {
                    leaderSpeed
                } else {
                    sqrt(leaderSpeed * leaderSpeed + 2.0 * brakingDeceleration * availableClosingDistance)
                }

                val currentLimit = speedLimits[vehicleID]
                speedLimits[vehicleID] = min(currentLimit ?: speedLimit, speedLimit)
            }
        }
        return speedLimits
    }

    internal fun curveRadius(previous: Point, current: Point, next: Point): Double? {
        val a = previous.distanceTo(current)
        val b = current.distanceTo(next)
        val c = next.distanceTo(previous)
        if (a <= 0.0 || b <= 0.0 || c <= 0.0) return null

        val area = abs(
            previous.getX() * (current.getY() - next.getY()) +
                current.getX() * (next.getY() - previous.getY()) +
                next.getX() * (previous.getY() - current.getY())
        ) / 2.0
        if (area < CURVE_AREA_EPSILON) return null

        return (a * b * c) / (4.0 * area)
    }

    private fun cachedCurveRadius(previous: Point, current: Point, next: Point): Double? {
        val key = CurveKey(previous, current, next)
        curveRadiusByKey[key]?.let { return it }

        val radius = curveRadius(previous, current, next) ?: return null
        curveRadiusByKey[key] = radius
        return radius
    }

    internal fun curveSpeedLimit(vehicle: Vehicle, radius: Double): Double {
        if (radius <= 0.0) return 0.0

        val vehicleMaximumSpeed = vehicle.getType().getSpeed() / 3.6
        return min(vehicleMaximumSpeed, sqrt(mu * GRAVITY * radius))
    }

    private fun vehicleRoute(vehicle: Vehicle): List<Point> {
        return listOf(vehicle.getCurrentPoint()) + vehicle.getPath()
    }

    internal fun distanceAlongRouteToPoint(vehicle: Vehicle, targetPoint: Point): Double? {
        if (targetPoint === vehicle.getCurrentPoint()) {
            return if (vehicle.getCurrentPosition().distanceTo(targetPoint) <= metersToGraphDistance(POSITION_TOLERANCE_IN_METERS)) {
                0.0
            } else {
                null
            }
        }

        var traveledDistance = 0.0
        var segmentStart = vehicle.getCurrentPosition()
        vehicle.getPath().forEach { waypoint ->
            traveledDistance += segmentStart.distanceTo(waypoint)
            if (waypoint === targetPoint) {
                return traveledDistance
            }
            segmentStart = waypoint.toPosition()
        }

        return null
    }

    internal fun curveKeysForRoute(route: List<Point>): List<CurveKey> {
        if (route.size < 3) return emptyList()

        return route.windowed(3)
            .mapNotNull { (previous, current, next) ->
                cachedCurveRadius(previous, current, next)?.let { CurveKey(previous, current, next) }
            }
    }

    private fun assignCurveKeysToVehicle(vehicle: Vehicle, route: List<Point>) {
        curveKeysByVehicleId[vehicle.getId()] = curveKeysForRoute(route)
    }

    internal fun hasCurveKeysForVehicle(vehicleId: Int): Boolean {
        return curveKeysByVehicleId.containsKey(vehicleId)
    }

    internal fun curveKeyCountForVehicle(vehicleId: Int): Int {
        return curveKeysByVehicleId[vehicleId]?.size ?: 0
    }

    private fun findUpcomingCurveLimits(vehicle: Vehicle): List<CurveLimit> {
        val vehicleMaximumSpeed = vehicle.getType().getSpeed() / 3.6

        return curveKeysByVehicleId[vehicle.getId()]
            .orEmpty()
            .mapNotNull { key ->
                val radiusGraphDistance = curveRadiusByKey[key] ?: return@mapNotNull null
                val distanceGraph = distanceAlongRouteToPoint(vehicle, key.current) ?: return@mapNotNull null
                val radiusMeters = graphDistanceToMeters(radiusGraphDistance)
                val speedLimit = curveSpeedLimit(vehicle, radiusMeters)
                if (speedLimit >= vehicleMaximumSpeed) return@mapNotNull null

                CurveLimit(
                    point = key.current,
                    distanceMeters = graphDistanceToMeters(distanceGraph),
                    speedLimitMetersPerSecond = speedLimit
                )
            }
            .sortedBy { it.distanceMeters }
    }

    private fun calculateCurveSpeedLimits(activeVehicles: List<Vehicle>): Map<Int, Double> {
        val speedLimits = mutableMapOf<Int, Double>()

        activeVehicles.forEach { vehicle ->
            val brakingDeceleration = brakingDeceleration(vehicle)
            if (brakingDeceleration <= 0.0) return@forEach

            val brakingDistance = vehicle.getCurrentSpeed().pow(2.0) / (2.0 * brakingDeceleration)
            val lookaheadDistance = brakingDistance + CURVE_LOOKAHEAD_BUFFER_IN_METERS
            val speedLimit = findUpcomingCurveLimits(vehicle)
                .asSequence()
                .filter { it.distanceMeters <= lookaheadDistance }
                .map { curveLimit ->
                    sqrt(
                        curveLimit.speedLimitMetersPerSecond.pow(2.0) +
                            2.0 * brakingDeceleration * curveLimit.distanceMeters
                    )
                }
                .minOrNull()
                ?: return@forEach

            speedLimits[vehicle.getId()] = speedLimit
        }

        return speedLimits
    }

    private fun calculateFollowingTravelLimits(activeVehicles: List<Vehicle>): Map<Int, Double> {
        val maxTravelDistances = mutableMapOf<Int, Double>()
        for (i in activeVehicles.indices) {
            val vehicleA = activeVehicles[i]
            val vehicleID = vehicleA.getId()

            for (j in activeVehicles.indices) {
                if (i == j) continue
                val vehicleB = activeVehicles[j]
                val centerDistance = distanceAlongPathToPosition(
                    startPosition = vehicleA.getCurrentPosition(),
                    path = vehicleA.getPath(),
                    targetPosition = vehicleB.getCurrentPosition()
                ) ?: continue
                if (centerDistance <= 0.0) continue

                val edgeDistance = centerDistance - (getVehicleRadius(vehicleA) + getVehicleRadius(vehicleB))
                val maxTravelDistance = (edgeDistance - minFollowingDistance()).coerceAtLeast(0.0)
                val currentLimit = maxTravelDistances[vehicleID]
                maxTravelDistances[vehicleID] = min(currentLimit ?: maxTravelDistance, maxTravelDistance)
            }
        }
        return maxTravelDistances
    }

    private fun hasMinimumSpawnDistance(type: VehicleType, path: List<Point>): Boolean {
        val spawnPosition = path.first().toPosition()
        val remainingPath = path.drop(1)
        val spawnRadius = getVehicleRadius(type)

        return activeVehicles.none { vehicle ->
            val centerDistance = distanceAlongPathToPosition(
                startPosition = spawnPosition,
                path = remainingPath,
                targetPosition = vehicle.getCurrentPosition()
            ) ?: return@none false

            val edgeDistance = centerDistance - (spawnRadius + getVehicleRadius(vehicle))
            edgeDistance < minFollowingDistance()
        }
    }

    private fun distanceAlongPathToPosition(
        startPosition: Position,
        path: List<Point>,
        targetPosition: Position
    ): Double? {
        var traveledDistance = 0.0
        var segmentStart = startPosition

        path.forEach { waypoint ->
            val distanceOnSegment = distanceFromSegmentStartIfOnSegment(segmentStart, waypoint, targetPosition)
            if (distanceOnSegment != null) {
                return traveledDistance + distanceOnSegment
            }

            traveledDistance += segmentStart.distanceTo(waypoint)
            segmentStart = waypoint.toPosition()
        }

        return null
    }

    private fun distanceFromSegmentStartIfOnSegment(
        segmentStart: Position,
        segmentEnd: Point,
        targetPosition: Position
    ): Double? {
        val segmentX = segmentEnd.getX() - segmentStart.x
        val segmentY = segmentEnd.getY() - segmentStart.y
        val segmentLengthSquared = segmentX * segmentX + segmentY * segmentY
        if (segmentLengthSquared == 0.0) return null
        val segmentLength = sqrt(segmentLengthSquared)

        val targetX = targetPosition.x - segmentStart.x
        val targetY = targetPosition.y - segmentStart.y
        val projection = (targetX * segmentX + targetY * segmentY) / segmentLengthSquared
        val positionTolerance = metersToGraphDistance(POSITION_TOLERANCE_IN_METERS)
        val projectionTolerance = positionTolerance / segmentLength
        if (projection < -projectionTolerance || projection > 1.0 + projectionTolerance) {
            return null
        }

        val clampedProjection = projection.coerceIn(0.0, 1.0)
        val projectedX = segmentStart.x + clampedProjection * segmentX
        val projectedY = segmentStart.y + clampedProjection * segmentY
        val perpendicularDistance = sqrt(
            (targetPosition.x - projectedX) * (targetPosition.x - projectedX) +
                (targetPosition.y - projectedY) * (targetPosition.y - projectedY)
        )
        if (perpendicularDistance > positionTolerance) return null

        return sqrt(
            (projectedX - segmentStart.x) * (projectedX - segmentStart.x) +
                (projectedY - segmentStart.y) * (projectedY - segmentStart.y)
        )
    }

    // * calculates a vehicle's collision radius based on its type.
    private fun getVehicleRadius(vehicle: Vehicle): Double {
        return getVehicleRadius(vehicle.getType())
    }

    private fun getVehicleRadius(type: VehicleType): Double {
        return metersToGraphDistance(type.getLength()) / 2
    }

    private fun minFollowingDistance(): Double {
        return metersToGraphDistance(MIN_FOLLOWING_DISTANCE_IN_METERS)
    }

    private fun metersToGraphDistance(meters: Double): Double {
        return transform.graphDistance(meters * pixelsPerMeter)
    }

    internal fun graphDistanceToMeters(graphDistance: Double): Double {
        val graphDistancePerMeter = metersToGraphDistance(1.0)
        require(graphDistancePerMeter > 0.0) { "Graph distance scale must be positive." }
        return graphDistance / graphDistancePerMeter
    }

    private fun isSimulationFinished() =
        sourceStates.all { sourceState ->
            sourceState.spawnCount >= sourceState.maxSpawnCount || sourceState.vehicleQueue.isEmpty()
        } &&
            activeVehicles.isEmpty()

    // ends simulation, stops update loop, clears all vehicleViews, and removes Vehicles from RoadNetwork
    fun stopSimulation() {
       val wasRunning = updater != null

        updater?.cancel()
        updater = null
        simulationElapsedTime = 0.0

        vehicleViews.values.forEach { it.removeFromParent() }
        vehicleViews.clear()
        activeVehicles.toList().forEach { vehicle ->
            level.getRoadNetwork().removeVehicle(vehicle)
        }
        activeVehicles.clear()
        curveRadiusByKey.clear()
        curveKeysByVehicleId.clear()
        level.getRoadNetwork().resetIntersectionStates()

        if (wasRunning) {
            onSimulationFinished()
        }
    }

    // removes one vehicle from simulation, when iy enters sink, removes from frontend and backend
    fun removeVehicle(vehicle: Vehicle) {
        activeVehicles.remove(vehicle)
        curveKeysByVehicleId.remove(vehicle.getId())
        println("Vehicle removed! ID: ${vehicle.getId()}. Remaining vehicles: ${activeVehicles.size}")

        // removes the vehicle correctly from the RoadNetword.
        level.getRoadNetwork().removeVehicle(vehicle)

        // removes the vehicle from the list of active vehicles.

        // makes sure that the vehicle is neither rendered nor updated anymore.
        vehicleViews.remove(vehicle)?.removeFromParent()
    }


    // Getter & Setter
    fun getActiveVehicles(): List<Vehicle> = activeVehicles
}
