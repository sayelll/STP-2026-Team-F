package service

import korlibs.image.color.Colors
import korlibs.korge.input.onClick
import korlibs.korge.view.Container
import korlibs.korge.view.Text
import korlibs.korge.view.text
import model.Source
import model.VehicleType
import kotlin.collections.*


class SourceConfigService(
    val source: Source
) : Container() {


    var spawnText: Text
    var carText: Text
    var bikeText: Text
    var truckText: Text

    init {

        ///    Spawnrate

        spawnText = text("Spawnrate: " + source.getSpawnRate()) {
            x = 10.0
            y = 0.0
            color = Colors.BLACK
        }
        text("+") {
            x = 120.0
            y = 0.0
            color=Colors.BLACK

            onClick {
                source.setSpawnRate(source.getSpawnRate() + 0.5)
                update()
            }
        }

        text("-") {
            x = 140.0
            y = 0.0
            color=Colors.BLACK

            onClick {
                source.setSpawnRate((source.getSpawnRate() - 0.5).coerceAtLeast(0.0))

                update()
            }
        }

        /// Car

        carText = text("Cars: " + source.getVehicleSpawnQueue().filter { it == VehicleType.CAR }) {
            x = 10.0
            y = 20.0
            color = Colors.BLACK
        }

        text("+") {
            x = 120.0
            y = 20.0
            color=Colors.BLACK

            onClick {
                source.addVehicle(VehicleType.CAR)
                update()
            }
        }

        text("-") {
            x = 140.0
            y = 20.0
            color=Colors.BLACK

            onClick {
                source.removeVehicle(VehicleType.CAR)
                update()
            }
        }

        /// Bike

        bikeText = text("Motorcycles: " + source.getVehicleSpawnQueue().filter { it == VehicleType.MOTORCYCLE }) {
            x = 10.0
            y = 40.0
            color = Colors.BLACK
        }

        text("+") {
            x = 120.0
            y = 40.0
            color=Colors.BLACK

            onClick {
                source.addVehicle(VehicleType.MOTORCYCLE)
                update()
            }
        }

        text("-") {
            x = 140.0
            y = 40.0
            color=Colors.BLACK

            onClick {
                source.removeVehicle(VehicleType.MOTORCYCLE)
                update()
            }
        }

        /// Truck

        truckText = text("Trucks: " + source.getVehicleSpawnQueue().filter { it == VehicleType.TRUCK }) {
            x = 10.0
            y = 60.0
            color = Colors.BLACK
        }

        text("+") {
            x = 120.0
            y = 60.0
            color=Colors.BLACK

            onClick {
                source.addVehicle(VehicleType.TRUCK)
                update()
            }
        }

        text("-") {
            x = 140.0
            y = 60.0
            color=Colors.BLACK

            onClick {
                source.removeVehicle(VehicleType.TRUCK)
                update()
            }
        }

    }

    private fun update() {
        spawnText.text = "Spawnrate: " + source.getSpawnRate()
        carText.text = "Cars: " + source.getVehicleSpawnQueue().count { it == VehicleType.CAR }
        bikeText.text = "Motorcycles: " + source.getVehicleSpawnQueue().count { it == VehicleType.MOTORCYCLE }
        truckText.text = "Trucks: " + source.getVehicleSpawnQueue().count { it == VehicleType.TRUCK }

        for(cursor in source.getVehicleSpawnQueue()){
            println(cursor.getName())
        }
    }
}

