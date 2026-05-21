import korlibs.io.lang.CloseableCancellable
import korlibs.io.lang.cancel
import korlibs.korge.view.Container
import korlibs.korge.view.addUpdater
import model.Graph
import model.Point
import model.Level
import model.Sink
import model.Source
import model.Vehicle
import model.VehicleType
import org.jgrapht.alg.drawing.model.Points
import service.GraphScreenTransform
import view.VehicleRenderer
import kotlin.time.DurationUnit

class SimulationController(
    private val level: Level,
    private val simulationLayer: Container,
    transform: GraphScreenTransform,
    private val visualGraph: Graph,
    private val pathPoints: List<Point>,
    pixelsPerMeter: Double = 4.8,
) {
    private val activeVehicles = mutableListOf<Vehicle>()
    private val vehicleViews = mutableMapOf<Vehicle, Container>()
    private val renderer = VehicleRenderer(pixelsPerMeter, transform)
    private var updater: CloseableCancellable? = null
    private var nextVehicleId = 1
    fun startSimulation() {
// end the current simulation
        stopSimulation()
        val source = level.getSource()
        val roadNetwork = level.getRoadNetwork()
// todo: temporary solution to start simulation (source is not spawned yet)
        if (source.getVehicleSpawnQueue().isEmpty()) {
            source.apply {
                setMaxSpawnCount(5)
                setSpawnCount(0)
                setSpawnRate(2.0)
                setVehicleSpawnQueue(
                    mutableListOf(
                        VehicleType.CAR, VehicleType.TRUCK, VehicleType.MOTORCYCLE, VehicleType.CAR, VehicleType.TRUCK
                    )
                )
            }
        }
        // start the simulation
        updater = simulationLayer.addUpdater { dt ->
            val dtSec = dt.toDouble(DurationUnit.SECONDS)
            source.updateTimer(dtSec)
            source.provideSpawnData()?.let { type ->
                pathPoints.takeIf { it.isNotEmpty() }?.let { path ->
                    val vehicle = Vehicle(
                        type = type,
                        currentPoint = path.first(),
                        color = source.getColor(),
                        id = nextVehicleId++,
                        roadNetwork = roadNetwork,
                        path = path.drop(1).toMutableList()
                    )
                    activeVehicles.add(vehicle)
                    roadNetwork.addVehicle(vehicle)
                    vehicleViews[vehicle] = renderer.run { simulationLayer.createVehicleView(vehicle) }

                    println("spawned vehicle ID: ${vehicle.getId()} (${type.getName()}) |actice vehicles. ${activeVehicles.size}")
                }
            }
            val i = activeVehicles.iterator()
            while (i.hasNext()) {
                val vehicle = i.next()
                vehicle.update(dtSec)

                if (vehicle.getPath().isEmpty()) {
                    removeVehicle(vehicle)
                    break
                } else {
                    vehicleViews[vehicle]?.let { view -> renderer.updateView(view, vehicle) }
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

        vehicleViews.values.forEach { it.removeFromParent() }
        vehicleViews.clear()
        activeVehicles.toList().forEach { vehicle ->
            level.getRoadNetwork().removeVehicle(vehicle)
        }
        activeVehicles.clear()
    }

    fun removeVehicle(vehicle: Vehicle) {
        activeVehicles.remove(vehicle)
        println("Vehicle removed! ID: ${vehicle.getId()} | remaining vehicles: ${activeVehicles.size}")

        // removes the vehicle correctly from the RoadNetword.
        level.getRoadNetwork().removeVehicle(vehicle)

        // removes the vehicle from the list of active vehicles.

        // makes sure that the vehicle is neither rendered nor updated anymore.
        vehicleViews.remove(vehicle)?.removeFromParent()
    }

    // todo: paves the way for rules () (add rules)
    // distance rules
    // Getter & Setter
    fun getActiveVehicles(): List<Vehicle> = activeVehicles
}
