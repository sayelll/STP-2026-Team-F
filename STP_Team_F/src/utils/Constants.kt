package utils

import service.LevelJsonStore

object Constants {
    val playableLevels: LevelJsonStore = LevelJsonStore("src/levels/playableLevels.json")
    val savedLevels: LevelJsonStore = LevelJsonStore("src/levels/savedLevels.json")
}
