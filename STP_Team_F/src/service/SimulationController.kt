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
import kotlin.math.min
import kotlin.math.sqrt
import kotlin.time.DurationUnit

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

    private data class PointKey(
        val x: Double,
        val y: Double,
        val elevation: Int
    ) : Comparable<PointKey> {
        override fun compareTo(other: PointKey): Int {
            compareValuesBy(this, other, PointKey::elevation, PointKey::x, PointKey::y).let { result ->
                if (result != 0) return result
            }
            return 0
        }
    }

    private data class DirectedEdgeKey(
        val start: PointKey,
        val end: PointKey
    )

    private data class UndirectedEdgeKey(
        val first: PointKey,
        val second: PointKey
    )

    private val activeVehicles = mutableListOf<Vehicle>()
    private val vehicleViews = mutableMapOf<Vehicle, Container>()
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
    private var intersectionQueueJoinDistancesByType: Map<VehicleType, Double> = emptyMap()

    companion object {
        private const val MIN_FOLLOWING_DISTANCE_IN_METERS = 2.0
        private const val POSITION_TOLERANCE_IN_METERS = 0.01
        private const val INTERSECTION_APPROACH_DISTANCE_IN_METERS = 8.0
        private const val INTERSECTION_STOP_DISTANCE_IN_METERS = 7.5
        private const val INTERSECTION_EXIT_DISTANCE_IN_METERS = 4.0
        private const val INTERSECTION_BRAKING_BUFFER_IN_METERS = 20.0
        private const val INTERSECTION_QUEUE_JOIN_LOOKAHEAD_SECONDS = 1.0
        private const val FREE_INTERSECTION_BRAKING_FACTOR = 1.1
    }


    fun startSimulation() {
        // end the current simulation
        stopSimulation()
        val source = level.getSource()
        val roadNetwork = level.getRoadNetwork()
        sourceStates.clear()
        intersectionQueueJoinDistancesByType = calculateIntersectionQueueJoinDistancesByType()
        printGraphDebugAnalysis(roadNetwork.getGraph() ?: visualGraph, roadNetwork)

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
                    ruleLimits.maxTravelDistances[vehicle.getId()]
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

    private fun printGraphDebugAnalysis(graph: Graph, roadNetwork: model.RoadNetwork) {
        val points = graph.getPoints()
        val edges = graph.getEdges()
        val intersections = points
            .filter { roadNetwork.isIntersection(it) }
            .sortedWith(compareBy<Point> { it.getElevation() }.thenBy { it.getX() }.thenBy { it.getY() })

        println("Graph analysis: ${points.size} points, ${edges.size} edges")
        println("Found ${intersections.size} intersections:")
        intersections.forEachIndexed { index, intersection ->
            println(
                "  #${index + 1} ${formatPoint(intersection)} degree=${degreeOf(graph, intersection)}"
            )
        }

        printDuplicateDirectedEdges(edges)
        printDuplicateUndirectedEdges(edges)
    }

    private fun printDuplicateDirectedEdges(edges: List<model.Edge>) {
        val duplicates = edges
            .groupBy { DirectedEdgeKey(it.getStartPoint().toPointKey(), it.getEndPoint().toPointKey()) }
            .filterValues { it.size > 1 }

        println("Duplicate directed edge groups: ${duplicates.size}")
        duplicates.forEach { (key, duplicateEdges) ->
            println("  ${formatPointKey(key.start)} -> ${formatPointKey(key.end)} count=${duplicateEdges.size}")
        }
    }

    private fun printDuplicateUndirectedEdges(edges: List<model.Edge>) {
        val duplicates = edges
            .groupBy { edge ->
                val start = edge.getStartPoint().toPointKey()
                val end = edge.getEndPoint().toPointKey()
                if (start <= end) {
                    UndirectedEdgeKey(start, end)
                } else {
                    UndirectedEdgeKey(end, start)
                }
            }
            .filterValues { it.size > 1 }

        println("Duplicate undirected edge groups: ${duplicates.size}")
        duplicates.forEach { (key, duplicateEdges) ->
            println("  ${formatPointKey(key.first)} <-> ${formatPointKey(key.second)} count=${duplicateEdges.size}")
        }
    }

    private fun degreeOf(graph: Graph, point: Point): Int {
        return graph.getEdges()
            .count { it.getStartPoint() === point || it.getEndPoint() === point }
    }

    private fun Point.toPointKey(): PointKey {
        return PointKey(getX(), getY(), getElevation())
    }

    private fun formatPoint(point: Point): String {
        return formatPointKey(point.toPointKey())
    }

    private fun formatPointKey(point: PointKey): String {
        return "(x=${formatDouble(point.x)}, y=${formatDouble(point.y)}, elevation=${point.elevation})"
    }

    private fun formatDouble(value: Double): String {
        return "%.3f".format(value)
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
        // TODO: checkRightBeforeLeftRules(activeVehicles)
        // TODO: checkTrafficRules(activeVehicles)
        return RuleLimits(speedLimits, maxTravelDistances)
    }

    private data class UpcomingIntersection(
        val intersection: Point,
        val incomingPoint: Point,
        val distance: Double
    )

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

            val availableStoppingDistance = upcomingIntersection.distance - stopDistanceBeforeIntersection
            val brakingDeceleration = vehicle.getType().getAcceleration()
            if (roadNetwork.canEnterIntersection(
                    vehicle,
                    upcomingIntersection.incomingPoint,
                    upcomingIntersection.intersection,
                    simulationElapsedTime
                )
            ) {
                calculateIntersectionBrakingSpeedLimit(
                    availableStoppingDistance,
                    brakingDeceleration * FREE_INTERSECTION_BRAKING_FACTOR,
                    stopAtIntersection = false
                )?.let { freeIntersectionLimit ->
                    speedLimits[vehicle.getId()] = freeIntersectionLimit
                }
                return@forEach
            }

            speedLimits[vehicle.getId()] = calculateIntersectionBrakingSpeedLimit(
                availableStoppingDistance,
                brakingDeceleration,
                stopAtIntersection = true
            ) ?: 0.0

            if (!isAtIntersectionQueueJoinDistance(vehicle.getType(), availableStoppingDistance)) {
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

    private fun calculateIntersectionBrakingSpeedLimit(
        availableStoppingDistance: Double,
        brakingDeceleration: Double,
        stopAtIntersection: Boolean
    ): Double? {
        if (brakingDeceleration <= 0.0) return null
        if (availableStoppingDistance <= 0.0) {
            return if (stopAtIntersection) 0.0 else null
        }

        return sqrt(2.0 * brakingDeceleration * availableStoppingDistance)
    }

    private fun isAtIntersectionQueueJoinDistance(type: VehicleType, availableStoppingDistance: Double): Boolean {
        val queueJoinDistance = intersectionQueueJoinDistancesByType[type]
            ?: calculateIntersectionQueueJoinDistance(type)
        return availableStoppingDistance <= queueJoinDistance
    }

    private fun calculateIntersectionQueueJoinDistancesByType(): Map<VehicleType, Double> {
        return VehicleType.values().associateWith(::calculateIntersectionQueueJoinDistance)
    }

    private fun calculateIntersectionQueueJoinDistance(type: VehicleType): Double {
        val maxSpeedMetersPerSecond = type.getSpeed() / 3.6
        return metersToGraphDistance(maxSpeedMetersPerSecond * INTERSECTION_QUEUE_JOIN_LOOKAHEAD_SECONDS)
    }

    private fun intersectionApproachDistance(vehicle: Vehicle): Double {
        val brakingDeceleration = vehicle.getType().getAcceleration()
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
                val brakingDeceleration = vehicleA.getType().getAcceleration()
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
        level.getRoadNetwork().resetIntersectionStates()

        if (wasRunning) {
            onSimulationFinished()
        }
    }

    // removes one vehicle from simulation, when iy enters sink, removes from frontend and backend
    fun removeVehicle(vehicle: Vehicle) {
        activeVehicles.remove(vehicle)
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
