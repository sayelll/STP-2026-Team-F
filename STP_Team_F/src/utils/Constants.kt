package utils

import service.LevelJsonStore

object Constants {
    val playableLevels: LevelJsonStore = LevelJsonStore("levels/playableLevels.json")
    val savedLevels: LevelJsonStore = LevelJsonStore("levels/savedLevels.json")
}
