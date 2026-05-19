package controller

import korlibs.io.lang.CloseableCancellable
import korlibs.io.lang.cancel
import korlibs.korge.view.Container
import korlibs.korge.view.addUpdater
import model.Graph
import model.Level
import model.Source
import model.Vehicle
import model.VehicleType
import service.GraphScreenTransform
import view.VehicleRenderer
import kotlin.time.DurationUnit

class SimulationController(
    private val level: Level,
    private val simulationLayer: Container,
    transform: GraphScreenTransform,
    private val visualGraph: Graph,
    pixelsPerMeter: Double = 4.8
) {
    private val activeVehicles = mutableListOf<Vehicle>()
    private val vehicleViews = mutableMapOf<Vehicle, Container>()
    private val renderer = VehicleRenderer(pixelsPerMeter, transform)

    private var updater: CloseableCancellable? = null
    private var nextVehicleId = 1

    fun startSimulation() {
        stopSimulation()

        val source = level.getSource()
        val roadNetwork = level.getRoadNetwork()

        // temporary solution to start simulation (source is not spawned yet)
        if (source.getVehicleSpawnQueue().isEmpty()) {
            source.apply {
                setMaxSpawnCount(5)
                setSpawnCount(0)
                setVehicleSpawnQueue(mutableListOf(
                    VehicleType.CAR, VehicleType.TRUCK, VehicleType.MOTORCYCLE, VehicleType.CAR, VehicleType.TRUCK
                ))
            }
        }

        updater = simulationLayer.addUpdater { dt ->
            val dtSec = dt.toDouble(DurationUnit.SECONDS)

            source.updateTimer(dtSec)
            source.provideSpawnData()?.let { type ->
                visualGraph.getPoints().takeIf { it.isNotEmpty() }?.let { path ->
                    val vehicle = Vehicle(
                        type = type,
                        currentPoint = path.first(),
                        color = source.getColor(),
                        id = nextVehicleId++,
                        roadNetwork = roadNetwork,
                        path = path.drop(1).toMutableList()
                    )

                    activeVehicles.add(vehicle)
                    vehicleViews[vehicle] = renderer.run { simulationLayer.createVehicleView(vehicle) }
                }
            }

            activeVehicles.removeAll { vehicle ->
                vehicle.update(dtSec)

                if (vehicle.getPath().isEmpty()) {
                    vehicleViews.remove(vehicle)?.removeFromParent()
                    true
                } else {
                    vehicleViews[vehicle]?.let { view -> renderer.updateView(view, vehicle) }
                    false
                }
            }

            if (isSimulationFinished(source)) stopSimulation()
        }
    }

    private fun isSimulationFinished(source: Source) =
        source.getSpawnCount() >= source.getMaxSpawnCount() &&
            source.getVehicleSpawnQueue().isEmpty() &&
            activeVehicles.isEmpty()

    fun stopSimulation() {
        updater?.cancel()
        updater = null

        // Clean up remaining visual containers
        vehicleViews.values.forEach { it.removeFromParent() }
        vehicleViews.clear()

        // Remove active physics references from logical network
        activeVehicles.forEach { level.getRoadNetwork().removeVehicle(it) }
        activeVehicles.clear()
    }

    // Getter & Setter

    fun getActiveVehicles(): List<Vehicle> = activeVehicles

}
