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
import scenes.SimpleSimulationResult
import utils.Constants.CAR_LENGTH
import utils.Constants.MOTORCYCLE_LENGTH
import utils.Constants.TRUCK_LENGTH
import kotlin.math.sqrt
import kotlin.time.DurationUnit

class SimulationController(
    private val level: Level,
    private val simulationLayer: Container,
    transform: GraphScreenTransform,
    private val visualGraph: Graph,
    private val pathPoints: List<Point> = emptyList(),
    pixelsPerMeter: Double = 4.8,
    private val sourcePathsByColor: Map<Source, Map<String, List<Point>>> = emptyMap(),
    private val graphSourcesByLevelSource: Map<Source, Source> = emptyMap(),
    private val graphSinks: List<Sink> = emptyList(),
    private val onSimulationFinished: (SimpleSimulationResult) -> Unit = {}
) {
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

    private val waitingTimers = mutableMapOf<Int, Double>()
    private val sourceStates = mutableListOf<SourceSimulationState>()

    private var congestionOccurred = false
    private var deadlockOccurred = false
    private var totalVehiclesSpawned = 0

    private val vehicleLastPositions = mutableMapOf<Int, Position>()
    private val vehicleStuckTimers = mutableMapOf<Int, Double>()

    private val DEADLOCK_THRESHOLD_SECONDS = 5.0
    private val MIN_PROGRESS_PER_SECOND = 0.5
    private val OCCUPIED_EDGE_WEIGHT = 9999.0

    fun startSimulation() {
        stopSimulation()

        val roadNetwork = level.getRoadNetwork()
        sourceStates.clear()
        congestionOccurred = false
        deadlockOccurred = false
        totalVehiclesSpawned = 0
        waitingTimers.clear()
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

        updater = simulationLayer.addUpdater { dt ->
            val dtSec = dt.toDouble(DurationUnit.SECONDS)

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

                    vehicleViews[vehicle] = renderer.run {
                        simulationLayer.createVehicleView(vehicle)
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
                    vehicleViews[vehicle]?.let { view ->
                        renderer.updateView(view, vehicle)
                    }
                }
            }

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

        val spawnPoint = nextPath.first()
        val nextVehicleLength = nextType.getLength()
        val minSpawnDistance = 2.0 + nextVehicleLength / 2.0

        val blocked = activeVehicles.any { vehicle ->
            val pos = vehicle.getCurrentPosition()
            val dx = pos.x - spawnPoint.getX()
            val dy = pos.y - spawnPoint.getY()
            sqrt(dx * dx + dy * dy) < minSpawnDistance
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
        val oldWeights = occupiedEdges.associateWith { edge ->
            edge.getWeight()
        }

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
            val vehicleId = vehicleA.getId()

            if (waitingTimers.containsKey(vehicleId)) continue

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
                } else if (horizonPoints.contains(bCurrentPoint)) {
                    isAheadOnTrack = true
                }

                if (isAheadOnTrack) {
                    val radiusA = getVehicleRadius(vehicleA)
                    val radiusB = getVehicleRadius(vehicleB)

                    val posA = vehicleA.getCurrentPosition()
                    val posB = vehicleB.getCurrentPosition()

                    val dx = posB.x - posA.x
                    val dy = posB.y - posA.y
                    val centerDistance = sqrt(dx * dx + dy * dy)
                    val edgeDistance = centerDistance - (radiusA + radiusB)

                    if (edgeDistance < 3.0) {
                        waitingTimers[vehicleId] = 0.5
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
                    vehicleStuckTimers[id] = (vehicleStuckTimers[id] ?: 0.0) + dtSec
                } else {
                    vehicleStuckTimers[id] = 0.0
                }

                if ((vehicleStuckTimers[id] ?: 0.0) >= DEADLOCK_THRESHOLD_SECONDS) {
                    deadlockOccurred = true
                    stopSimulation()
                    return
                }
            }

            vehicleLastPositions[id] = pos
        }
    }

    private fun isSimulationFinished(): Boolean {
        return sourceStates.all { sourceState ->
            sourceState.spawnCount >= sourceState.maxSpawnCount ||
                sourceState.vehicleQueue.isEmpty()
        } && activeVehicles.isEmpty()
    }

    fun stopSimulation() {
        val wasRunning = updater != null

        updater?.cancel()
        updater = null

        vehicleViews.values.forEach { view ->
            view.removeFromParent()
        }
        vehicleViews.clear()

        activeVehicles.toList().forEach { vehicle ->
            level.getRoadNetwork().removeVehicle(vehicle)
        }
        activeVehicles.clear()

        waitingTimers.clear()
        vehicleLastPositions.clear()
        vehicleStuckTimers.clear()

        if (wasRunning) {
            onSimulationFinished(
                SimpleSimulationResult(
                    totalVehicles = totalVehiclesSpawned,
                    isCongested = congestionOccurred,
                    isDeadlocked = deadlockOccurred
                )
            )
        }
    }

    fun removeVehicle(vehicle: Vehicle) {
        activeVehicles.remove(vehicle)
        level.getRoadNetwork().removeVehicle(vehicle)
        vehicleViews.remove(vehicle)?.removeFromParent()
        waitingTimers.remove(vehicle.getId())
        vehicleStuckTimers.remove(vehicle.getId())
        vehicleLastPositions.remove(vehicle.getId())
    }

    fun getActiveVehicles(): List<Vehicle> = activeVehicles

    fun isCongested(): Boolean = congestionOccurred

    fun isDeadlocked(): Boolean = deadlockOccurred

    fun hasCongestionOccurred(): Boolean = congestionOccurred

    fun hasDeadlockOccurred(): Boolean = deadlockOccurred

    fun getTotalVehiclesSpawned(): Int = totalVehiclesSpawned
}
