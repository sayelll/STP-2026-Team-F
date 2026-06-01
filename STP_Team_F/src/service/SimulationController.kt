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
import model.Source
import model.Vehicle
import model.VehicleType
import utils.Constants.CAR_LENGTH
import utils.Constants.MOTORCYCLE_LENGTH
import utils.Constants.TRUCK_LENGTH
import kotlin.time.DurationUnit

class SimulationController(
    private val level: Level,
    private val simulationLayer: Container,
    transform: GraphScreenTransform,
    private val visualGraph: Graph,
    private val pathPoints: List<Point> = emptyList(),
    pixelsPerMeter: Double = 4.8,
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
    private val waitingTimers = mutableMapOf<Int, Double>()
    private val sourceStates = mutableListOf<SourceSimulationState>()
    private var simulationSpawnTimer = 0.0
    private var simulationSpawnCount = 0
    private var simulationMaxSpawnCount = 0
    private var simulationVehicleQueue = mutableListOf<VehicleType>()
    private var congestionOccurred = false
    private var deadlockOccurred = false
    private var totalVehiclesSpawned = 0
    private val vehicleLastPositions = mutableMapOf<Int, Position>()
    private val vehicleStuckTimers = mutableMapOf<Int, Double>()
    private val DEADLOCK_THRESHOLD_SECONDS = 5.0
    private val MIN_PROGRESS_PER_SECOND = 0.5

    fun startSimulation() {
        stopSimulation()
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

        updater = simulationLayer.addUpdater { dt ->
            val dtSec = dt.toDouble(DurationUnit.SECONDS)
            simulationSpawnTimer += dtSec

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
                    }
                }
            }

            applyRules(activeVehicles, dtSec)
            activeVehicles.toList().forEach { vehicle ->
                if (waitingTimers.containsKey(vehicle.getId())) {
                    vehicle.forceStop()
                } else {
                    vehicle.update(dtSec)
                }

                if (vehicle.getPath().isEmpty()) {
                    removeVehicle(vehicle)
                } else {
                    vehicleViews[vehicle]?.let { view -> renderer.updateView(view, vehicle) }
                }
            }
            if (isSimulationFinished()) stopSimulation()
        }
    }

    private fun provideSimulationSpawnData(sourceState: SourceSimulationState): VehicleType? {
        val nextType = sourceState.vehicleQueue.firstOrNull() ?: return null
        val nextPath = sourceState.pathsByColor[nextType.getColor()]

        if (sourceState.spawnTimer < sourceState.source.getSpawnRate() ||
            sourceState.spawnCount >= sourceState.maxSpawnCount ||
            sourceState.vehicleQueue.isEmpty() ||
            nextPath.isNullOrEmpty()
        ) return null

        val spawnPoint = nextPath.first()
        val nextVehicleLength = sourceState.vehicleQueue.firstOrNull()?.getLength() ?: CAR_LENGTH
        val minSpawnDistance = 2.0 + nextVehicleLength / 2.0

        val blocked = activeVehicles.any { vehicle ->
            val pos = vehicle.getCurrentPosition()
            val dx = pos.x - spawnPoint.getX()
            val dy = pos.y - spawnPoint.getY()
            kotlin.math.sqrt(dx * dx + dy * dy) < minSpawnDistance
        }

        if (blocked) {
            congestionOccurred = true
            stopSimulation()
            return null
        }

        sourceState.spawnTimer = 0.0
        sourceState.spawnCount++
        totalVehiclesSpawned++
        sourceState.source.setSpawnCount(sourceState.spawnCount)
        return sourceState.vehicleQueue.removeAt(0)
    }

    private fun applyRules(activeVehicles: List<Vehicle>, dtSec: Double) {
        updateWaitingTimers(dtSec)
        checkAndAvoidCollisions(activeVehicles)
        checkDeadlock(dtSec)
    }

    private fun updateWaitingTimers(dtSec: Double) {
        val timerIterator = waitingTimers.entries.iterator()
        while (timerIterator.hasNext()) {
            val entry = timerIterator.next()
            val remainingTime = entry.value - dtSec
            if (remainingTime <= 0.0) {
                timerIterator.remove()
            } else {
                entry.setValue(remainingTime)
            }
        }
    }

    private fun checkAndAvoidCollisions(activeVehicles: List<Vehicle>) {
        for (i in activeVehicles.indices) {
            val vehicleA = activeVehicles[i]
            val vehicleID = vehicleA.getId()

            if (waitingTimers.containsKey(vehicleID)) continue

            val aNextPoint = vehicleA.getPath().firstOrNull() ?: continue
            val horizonPoints = vehicleA.getPath().take(3)

            for (j in activeVehicles.indices) {
                if (i == j) continue
                val vehicleB = activeVehicles[j]

                val bNextPoint = vehicleB.getPath().firstOrNull()
                val bCurrentPoint = vehicleB.getCurrentPoint()

                var isAheadOnTrack = false

                if (aNextPoint === bNextPoint) {
                    val posA = vehicleA.getCurrentPosition()
                    val posB = vehicleB.getCurrentPosition()
                    val dxA = aNextPoint.getX() - posA.x
                    val dyA = aNextPoint.getY() - posA.y
                    val distA = dxA * dxA + dyA * dyA
                    val dxB = aNextPoint.getX() - posB.x
                    val dyB = aNextPoint.getY() - posB.y
                    val distB = dxB * dxB + dyB * dyB
                    if (distB < distA) {
                        isAheadOnTrack = true
                    }
                }
                else if (horizonPoints.contains(bCurrentPoint)) {
                    isAheadOnTrack = true
                }

                if (isAheadOnTrack) {
                    val radiusA = getVehicleRadius(vehicleA)
                    val radiusB = getVehicleRadius(vehicleB)

                    val posA = vehicleA.getCurrentPosition()
                    val posB = vehicleB.getCurrentPosition()
                    val dx = posB.x - posA.x
                    val dy = posB.y - posA.y
                    val centerDistance = kotlin.math.sqrt(dx * dx + dy * dy)

                    val edgeDistance = centerDistance - (radiusA + radiusB)

                    if (edgeDistance < 3.0) {
                        if (!waitingTimers.containsKey(vehicleID)) {
                            waitingTimers[vehicleID] = 0.5
                        }
                        break
                    }
                }
            }
        }
    }

    private fun getVehicleRadius(vehicle: Vehicle): Double {
        return when (vehicle.getType().getName().uppercase()) {
            "TRUCK" -> TRUCK_LENGTH / 2
            "CAR" -> CAR_LENGTH / 2
            "MOTORCYCLE" -> MOTORCYCLE_LENGTH / 2
            else -> (TRUCK_LENGTH + CAR_LENGTH + MOTORCYCLE_LENGTH) / 3
        }
    }

    private fun isSimulationFinished() =
        sourceStates.all { sourceState ->
            sourceState.spawnCount >= sourceState.maxSpawnCount || sourceState.vehicleQueue.isEmpty()
        } && activeVehicles.isEmpty()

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

    private fun checkDeadlock(dtSec: Double) {
        for (vehicle in activeVehicles) {
            val id = vehicle.getId()
            val pos = vehicle.getCurrentPosition()
            val last = vehicleLastPositions[id]

            if (last != null) {
                val dx = pos.x - last.x
                val dy = pos.y - last.y
                val moved = kotlin.math.sqrt(dx * dx + dy * dy)

                if (moved < MIN_PROGRESS_PER_SECOND * dtSec) {
                    vehicleStuckTimers[id] = (vehicleStuckTimers[id] ?: 0.0) + dtSec
                } else {
                    vehicleStuckTimers[id] = 0.0
                }

                if ((vehicleStuckTimers[id] ?: 0.0) >= DEADLOCK_THRESHOLD_SECONDS) {
                    val currentPoint = vehicle.getCurrentPoint()
                    val nextPoint = vehicle.getPath().firstOrNull()

                    if (nextPoint != null) {
                        blockRoadSegment(currentPoint, nextPoint)

                        val validSinks = level.getSinks().filter { it.getColor() == vehicle.getColor() }
                        val dummySource = Source(
                            currentPoint.getX(), currentPoint.getY(), currentPoint.getElevation(),
                            0.0, 1.0, 0, 1, mutableListOf(), 0.0, visualGraph
                        )

                        val newPath = visualGraph.getBestPath(dummySource, validSinks)

                        if (newPath.isNotEmpty() && newPath.size > 1 && newPath[1] != nextPoint) {
                            vehicle.setPath(newPath.drop(1).toMutableList())
                            vehicleStuckTimers[id] = 0.0
                            continue
                        }
                    }

                    deadlockOccurred = true
                    stopSimulation()
                    return
                }
            }
            vehicleLastPositions[id] = pos
        }
    }

    fun blockRoadSegment(start: Point, end: Point) {
        val edge = visualGraph.getEdges().find { it.getStartPoint() == start && it.getEndPoint() == end }
        if (edge != null) {
            visualGraph.removeEdge(edge)
            visualGraph.addEdge(Edge(start, end, 999.0, visualGraph))
        }
    }

    fun removeVehicle(vehicle: Vehicle) {
        activeVehicles.remove(vehicle)
        level.getRoadNetwork().removeVehicle(vehicle)
        vehicleViews.remove(vehicle)?.removeFromParent()
        vehicleStuckTimers.remove(vehicle.getId())
        vehicleLastPositions.remove(vehicle.getId())
    }

    fun getActiveVehicles(): List<Vehicle> = activeVehicles

    fun isCongested(): Boolean = congestionOccurred
    fun isDeadlocked(): Boolean = deadlockOccurred
    fun getTotalVehiclesSpawned(): Int = totalVehiclesSpawned
}
