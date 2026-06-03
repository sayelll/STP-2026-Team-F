package service

import korlibs.io.lang.CloseableCancellable
import korlibs.io.lang.cancel
import korlibs.korge.view.Container
import korlibs.korge.view.addUpdater
import model.Edge
import model.Graph
import model.Level
import model.Point
import model.Position
import model.Sink
import model.Source
import model.Vehicle
import model.VehicleType
import model.toPosition
import scenes.SimpleSimulationResult
import kotlin.math.min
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
    private val graphSourcesByLevelSource: Map<Source, Source> = emptyMap(),
    private val graphSinks: List<Sink> = emptyList(),
    private val onSimulationFinished: (SimpleSimulationResult) -> Unit = {}) {

    private data class SourceSimulationState(
        val source: Source,
        val graphSource: Source,
        val pathsByColor: Map<String, List<Point>>,
        var spawnTimer: Double,
        var spawnCount: Int,
        val maxSpawnCount: Int,
        val vehicleQueue: MutableList<VehicleType>
    )

    private val activeVehicles = mutableListOf<Vehicle>()
    private val vehicleViews = mutableMapOf<Vehicle, Container>()
    private val renderer = VehicleRenderer(pixelsPerMeter, transform)

    private var updater: CloseableCancellable? = null
    private var nextVehicleId = 1

    private val sourceStates = mutableListOf<SourceSimulationState>()

    private var simulationSpawnTimer = 0.0
    private var simulationElapsedTime = 0.0

    private var congestionOccurred = false
    private var deadlockOccurred = false
    private var totalVehiclesSpawned = 0

    private val vehicleLastPositions = mutableMapOf<Int, Position>()
    private val vehicleStuckTimers = mutableMapOf<Int, Double>()

    private val OCCUPIED_EDGE_WEIGHT = 9999.0
    private val DEADLOCK_THRESHOLD_SECONDS = 5.0
    private val MIN_PROGRESS_PER_SECOND = 0.5

    companion object {
        private const val MIN_FOLLOWING_DISTANCE_IN_METERS = 2.0
        private const val POSITION_TOLERANCE_IN_METERS = 0.01

        private const val INTERSECTION_APPROACH_DISTANCE_IN_METERS = 8.0
        private const val INTERSECTION_STOP_DISTANCE_IN_METERS = 7.5
        private const val INTERSECTION_EXIT_DISTANCE_IN_METERS = 4.0
        private const val INTERSECTION_BRAKING_BUFFER_IN_METERS = 20.0
        private const val INTERSECTION_QUEUE_JOIN_DISTANCE_IN_METERS = 5.0

        private const val GRAVITY = 9.81
        private const val CAR_BRAKING_DECELERATION = 9.0
        private const val MOTORCYCLE_BRAKING_DECELERATION = 8.0
        private const val TRUCK_BRAKING_DECELERATION = 6.5
    }

    fun startSimulation() {
        // end the current simulation
        stopSimulation()

        val roadNetwork = level.getRoadNetwork()

        sourceStates.clear()
        congestionOccurred = false
        deadlockOccurred = false
        totalVehiclesSpawned = 0
        vehicleLastPositions.clear()
        vehicleStuckTimers.clear()

        val configuredSources = level.getSources()

        configuredSources.forEach { source ->
            val graphSource = graphSourcesByLevelSource[source] ?: source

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
                    graphSource = graphSource,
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

                provideSimulationSpawnData(sourceState)?.let { (type, path) ->
                    val vehicle = Vehicle(
                        type = type,
                        currentPoint = path.first(),
                        color = type.getColor(),
                        id = nextVehicleId++,
                        roadNetwork = roadNetwork,
                        path = path.drop(1).toMutableList()
                    )

                    activeVehicles.add(vehicle)
                    roadNetwork.addVehicle(vehicle)
                    totalVehiclesSpawned++

                    vehicleViews[vehicle] =
                        renderer.run { simulationLayer.createVehicleView(vehicle) }

                    println("${type.getName()} spawned with ID ${vehicle.getId()}. actice vehicles. ${activeVehicles.size}")
                }
            }

            // check physical rules and street rules
            val ruleLimits = applyRules(activeVehicles, dtSec)

            val intersectionStopDistance =
                metersToGraphDistance(INTERSECTION_STOP_DISTANCE_IN_METERS)

            val intersectionExitDistance =
                metersToGraphDistance(INTERSECTION_EXIT_DISTANCE_IN_METERS)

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
                    vehicleViews[vehicle]?.let { view ->
                        renderer.updateView(view, vehicle)
                    }
                }
            }

            checkDeadlock(dtSec)

            if (isSimulationFinished()) {
                stopSimulation()
            }
        }
    }

    private fun provideSimulationSpawnData(
        sourceState: SourceSimulationState
    ): Pair<VehicleType, List<Point>>? {
        val nextType = sourceState.vehicleQueue.firstOrNull() ?: return null

        if (
            sourceState.spawnTimer < sourceState.source.getSpawnRate() ||
            sourceState.spawnCount >= sourceState.maxSpawnCount ||
            sourceState.vehicleQueue.isEmpty()
        ) {
            return null
        }

        val nextPath = findBestPathForSpawn(sourceState, nextType)
        if (nextPath.isEmpty()) return null

        if (!hasMinimumSpawnDistance(nextType, nextPath)) {
            congestionOccurred = true
            stopSimulation()
            return null
        }

        sourceState.spawnTimer = 0.0
        sourceState.spawnCount++
        sourceState.source.setSpawnCount(sourceState.spawnCount)

        return sourceState.vehicleQueue.removeAt(0) to nextPath
    }

    private fun findBestPathForSpawn(
        sourceState: SourceSimulationState,
        nextType: VehicleType
    ): List<Point> {
        val matchingSinks = graphSinks.filter { sink ->
            sink.getColor() == nextType.getColor()
        }

        if (matchingSinks.isEmpty()) {
            return sourceState.pathsByColor[nextType.getColor()].orEmpty()
        }

        val occupiedEdges = findOccupiedEdges()
        val oldWeights = occupiedEdges.associateWith { edge -> edge.getWeight() }

        try {
            occupiedEdges.forEach { edge ->
                edge.setWeight(OCCUPIED_EDGE_WEIGHT)
            }

            val dynamicPath = visualGraph.getBestPath(
                source = sourceState.graphSource,
                sinks = matchingSinks
            )

            if (dynamicPath.isNotEmpty()) {
                return dynamicPath
            }
        } finally {
            oldWeights.forEach { (edge, oldWeight) ->
                edge.setWeight(oldWeight)
            }
        }

        return sourceState.pathsByColor[nextType.getColor()].orEmpty()
    }

    private fun findOccupiedEdges(): Set<Edge> {
        return activeVehicles.mapNotNull { vehicle ->
            val currentPoint = vehicle.getCurrentPoint()
            val nextPoint = vehicle.getPath().firstOrNull() ?: return@mapNotNull null

            visualGraph.getEdges().firstOrNull { edge ->
                edge.getStartPoint() === currentPoint &&
                    edge.getEndPoint() === nextPoint
            }
        }.toSet()
    }

    // here all logical checks are applied to the vehicles one after the other.
    private data class RuleLimits(
        val speedLimits: Map<Int, Double>,
        val maxTravelDistances: Map<Int, Double>
    )

    private fun applyRules(
        activeVehicles: List<Vehicle>,
        dtSec: Double
    ): RuleLimits {
        level.getRoadNetwork().resetIntersectionStates()

        val speedLimits =
            calculateFollowingSpeedLimits(activeVehicles, dtSec).toMutableMap()

        val maxTravelDistances =
            calculateFollowingTravelLimits(activeVehicles).toMutableMap()

        val intersectionSpeedLimits =
            calculateIntersectionSpeedLimits(activeVehicles)

        intersectionSpeedLimits.forEach { (vehicleId, intersectionLimit) ->
            speedLimits[vehicleId] =
                min(speedLimits[vehicleId] ?: intersectionLimit, intersectionLimit)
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

    private fun calculateIntersectionSpeedLimits(
        activeVehicles: List<Vehicle>
    ): Map<Int, Double> {
        val roadNetwork = level.getRoadNetwork()
        val stopDistanceBeforeIntersection =
            metersToGraphDistance(INTERSECTION_STOP_DISTANCE_IN_METERS)

        val speedLimits = mutableMapOf<Int, Double>()

        activeVehicles.forEach { vehicle ->
            val upcomingIntersection =
                findUpcomingIntersection(vehicle) ?: return@forEach

            val approachDistance = intersectionApproachDistance(vehicle)

            if (
                upcomingIntersection.distance > approachDistance &&
                !roadNetwork.isVehicleWaitingForIntersection(
                    vehicle,
                    upcomingIntersection.intersection
                )
            ) {
                return@forEach
            }

            if (
                roadNetwork.canEnterIntersection(
                    vehicle,
                    upcomingIntersection.incomingPoint,
                    upcomingIntersection.intersection,
                    simulationElapsedTime
                )
            ) {
                return@forEach
            }

            val availableStoppingDistance =
                upcomingIntersection.distance - stopDistanceBeforeIntersection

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

            if (
                !roadNetwork.isFirstWaitingVehicle(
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

    private fun isAtIntersectionQueueJoinDistance(
        availableStoppingDistance: Double
    ): Boolean {
        return availableStoppingDistance <=
            metersToGraphDistance(INTERSECTION_QUEUE_JOIN_DISTANCE_IN_METERS)
    }

    private fun intersectionApproachDistance(vehicle: Vehicle): Double {
        val brakingDeceleration = brakingDeceleration(vehicle)

        val brakingDistance = if (brakingDeceleration <= 0.0) {
            0.0
        } else {
            vehicle.getCurrentSpeed() *
                vehicle.getCurrentSpeed() /
                (2.0 * brakingDeceleration)
        }

        val minimumApproachDistance =
            metersToGraphDistance(INTERSECTION_APPROACH_DISTANCE_IN_METERS)

        val stopDistanceBeforeIntersection =
            metersToGraphDistance(INTERSECTION_STOP_DISTANCE_IN_METERS)

        val brakingBuffer =
            metersToGraphDistance(INTERSECTION_BRAKING_BUFFER_IN_METERS)

        return maxOf(
            minimumApproachDistance,
            brakingDistance + stopDistanceBeforeIntersection + brakingBuffer
        )
    }

    private fun findUpcomingIntersection(
        vehicle: Vehicle
    ): UpcomingIntersection? {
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
    private fun calculateFollowingSpeedLimits(
        activeVehicles: List<Vehicle>,
        dtSec: Double
    ): Map<Int, Double> {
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

                val edgeDistance =
                    centerDistance -
                        (getVehicleRadius(vehicleA) + getVehicleRadius(vehicleB))

                val availableClosingDistance =
                    edgeDistance - minFollowingDistance()

                val leaderSpeed = vehicleB.getCurrentSpeed()
                val brakingDeceleration = brakingDeceleration(vehicleA)

                val speedLimit = if (availableClosingDistance <= 0.0) {
                    leaderSpeed
                } else {
                    sqrt(
                        leaderSpeed * leaderSpeed +
                            2.0 * brakingDeceleration * availableClosingDistance
                    )
                }

                val currentLimit = speedLimits[vehicleID]
                speedLimits[vehicleID] = min(currentLimit ?: speedLimit, speedLimit)
            }
        }

        return speedLimits
    }

    private fun calculateFollowingTravelLimits(
        activeVehicles: List<Vehicle>
    ): Map<Int, Double> {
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

                val edgeDistance =
                    centerDistance -
                        (getVehicleRadius(vehicleA) + getVehicleRadius(vehicleB))

                val maxTravelDistance =
                    (edgeDistance - minFollowingDistance()).coerceAtLeast(0.0)

                val currentLimit = maxTravelDistances[vehicleID]
                maxTravelDistances[vehicleID] =
                    min(currentLimit ?: maxTravelDistance, maxTravelDistance)
            }
        }

        return maxTravelDistances
    }

    private fun hasMinimumSpawnDistance(
        type: VehicleType,
        path: List<Point>
    ): Boolean {
        val spawnPosition = path.first().toPosition()
        val remainingPath = path.drop(1)
        val spawnRadius = getVehicleRadius(type)

        return activeVehicles.none { vehicle ->
            val centerDistance = distanceAlongPathToPosition(
                startPosition = spawnPosition,
                path = remainingPath,
                targetPosition = vehicle.getCurrentPosition()
            ) ?: return@none false

            val edgeDistance =
                centerDistance - (spawnRadius + getVehicleRadius(vehicle))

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
            val distanceOnSegment =
                distanceFromSegmentStartIfOnSegment(
                    segmentStart,
                    waypoint,
                    targetPosition
                )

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

        val segmentLengthSquared =
            segmentX * segmentX + segmentY * segmentY

        if (segmentLengthSquared == 0.0) return null

        val segmentLength = sqrt(segmentLengthSquared)

        val targetX = targetPosition.x - segmentStart.x
        val targetY = targetPosition.y - segmentStart.y

        val projection =
            (targetX * segmentX + targetY * segmentY) / segmentLengthSquared

        val positionTolerance =
            metersToGraphDistance(POSITION_TOLERANCE_IN_METERS)

        val projectionTolerance =
            positionTolerance / segmentLength

        if (
            projection < -projectionTolerance ||
            projection > 1.0 + projectionTolerance
        ) {
            return null
        }

        val clampedProjection = projection.coerceIn(0.0, 1.0)

        val projectedX =
            segmentStart.x + clampedProjection * segmentX

        val projectedY =
            segmentStart.y + clampedProjection * segmentY

        val perpendicularDistance = sqrt(
            (targetPosition.x - projectedX) *
                (targetPosition.x - projectedX) +
                (targetPosition.y - projectedY) *
                (targetPosition.y - projectedY)
        )

        if (perpendicularDistance > positionTolerance) return null

        return sqrt(
            (projectedX - segmentStart.x) *
                (projectedX - segmentStart.x) +
                (projectedY - segmentStart.y) *
                (projectedY - segmentStart.y)
        )
    }

    private fun checkDeadlock(dtSec: Double) {
        for (vehicle in activeVehicles) {
            val id = vehicle.getId()
            val pos = vehicle.getCurrentPosition()
            val last = vehicleLastPositions[id]

            if (last != null) {
                val dx = pos.x - last.x
                val dy = pos.y - last.y
                val moved = sqrt(dx * dx + dy * dy)

                if (moved < MIN_PROGRESS_PER_SECOND * dtSec) {
                    vehicleStuckTimers[id] =
                        (vehicleStuckTimers[id] ?: 0.0) + dtSec
                } else {
                    vehicleStuckTimers[id] = 0.0
                }

                if (
                    (vehicleStuckTimers[id] ?: 0.0) >=
                    DEADLOCK_THRESHOLD_SECONDS
                ) {
                    deadlockOccurred = true
                    stopSimulation()
                    return
                }
            }

            vehicleLastPositions[id] = pos
        }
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

    private fun isSimulationFinished() =
        sourceStates.all { sourceState ->
            sourceState.spawnCount >= sourceState.maxSpawnCount ||
                sourceState.vehicleQueue.isEmpty()
        } && activeVehicles.isEmpty()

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
        level.getRoadNetwork().resetIntersectionStates()

        vehicleLastPositions.clear()
        vehicleStuckTimers.clear()

        if (wasRunning) {
            onSimulationFinished(
                SimpleSimulationResult(
                    isCongested = congestionOccurred,
                    isDeadlocked = deadlockOccurred,
                    totalVehiclesSpawned = totalVehiclesSpawned
                )
            )
        }
    }

    // removes one vehicle from simulation, when iy enters sink, removes from frontend and backend
    fun removeVehicle(vehicle: Vehicle) {
        activeVehicles.remove(vehicle)

        println("Vehicle removed! ID: ${vehicle.getId()}. Remaining vehicles: ${activeVehicles.size}")

        // removes the vehicle correctly from the RoadNetword.
        level.getRoadNetwork().removeVehicle(vehicle)

        // makes sure that the vehicle is neither rendered nor updated anymore.
        vehicleViews.remove(vehicle)?.removeFromParent()

        vehicleLastPositions.remove(vehicle.getId())
        vehicleStuckTimers.remove(vehicle.getId())
    }

    // Getter & Setter
    fun getActiveVehicles(): List<Vehicle> = activeVehicles

    fun isCongested(): Boolean = congestionOccurred

    fun isDeadlocked(): Boolean = deadlockOccurred

    fun hasCongestionOccurred(): Boolean = congestionOccurred

    fun hasDeadlockOccurred(): Boolean = deadlockOccurred

    fun getTotalVehiclesSpawned(): Int = totalVehiclesSpawned
}
