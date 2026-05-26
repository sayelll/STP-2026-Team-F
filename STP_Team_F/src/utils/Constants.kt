package utils

import service.LevelJsonStore

object Constants {

    // level storage locations
    val playableLevels: LevelJsonStore = LevelJsonStore("resources/levels/playableLevels.json")
    val savedLevels: LevelJsonStore = LevelJsonStore("resources/levels/savedLevels.json")

}
