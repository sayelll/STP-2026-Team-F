package utils

import service.LevelJsonStore

object Constants {

    // car details
    const val CAR_SPEED = 60.0
    const val CAR_ACCELERATION = 10.0
    const val CAR_LENGTH = 4.0


    // motorcycle details
    const val MOTORCYCLE_SPEED = 50.0
    const val MOTORCYCLE_ACCELERATION = 10.0
    const val MOTORCYCLE_LENGTH = 2.0


    // truck details
    const val TRUCK_SPEED = 20.0
    const val TRUCK_ACCELERATION = 10.0
    const val TRUCK_LENGTH = 8.0

    // level storage locations
    val playableLevels: LevelJsonStore = LevelJsonStore("resources/levels/playableLevels.json")
    val savedLevels: LevelJsonStore = LevelJsonStore("resources/levels/savedLevels.json")

}
