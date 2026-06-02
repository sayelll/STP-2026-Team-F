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

    private val activeVehicles = mutableListOf<Vehicle>()
    private val vehicleViews = mutableMapOf<Vehicle, Container>()
    private val renderer = VehicleRenderer(pixelsPerMeter, transform)
    private var updater: CloseableCancellable? = null
    private var nextVehicleId = 1
    private val sourceStates = mutableListOf<SourceSimulationState>()
    private var simulationSpawnTimer = 0.0
    private var simulationSpawnCount = 0
    private var simulationMaxSpawnCount = 0
    private var simulationVehicleQueue = mutableListOf<VehicleType>()
    private var congestionOccurred = false
    private var deadlockOccurred = false

    companion object {
        private const val MIN_FOLLOWING_DISTANCE_IN_METERS = 2.0
        private const val POSITION_TOLERANCE_IN_METERS = 0.01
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
            val speedLimits = applyRules(activeVehicles, dtSec)
            activeVehicles.toList().forEach { vehicle ->
                vehicle.update(dtSec, speedLimits[vehicle.getId()])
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
    private fun applyRules(activeVehicles: List<Vehicle>, dtSec: Double): Map<Int, Double> {
        val speedLimits = calculateFollowingSpeedLimits(activeVehicles, dtSec)
        // TODO: checkRightBeforeLeftRules(activeVehicles)
        // TODO: checkTrafficRules(activeVehicles)
        return speedLimits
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
                val centerDistance = distanceAlongRouteToPosition(vehicleA, vehicleB.getCurrentPosition()) ?: continue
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

    private fun distanceAlongRouteToPosition(vehicle: Vehicle, targetPosition: Position): Double? {
        return distanceAlongPathToPosition(
            startPosition = vehicle.getCurrentPosition(),
            path = vehicle.getPath(),
            targetPosition = targetPosition
        )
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

        vehicleViews.values.forEach { it.removeFromParent() }
        vehicleViews.clear()
        activeVehicles.toList().forEach { vehicle ->
            level.getRoadNetwork().removeVehicle(vehicle)
        }
        activeVehicles.clear()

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
