package service

import dto.LevelDTO
import dto.toDTO
import dto.toDomain
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import model.Level
import java.io.File

class LevelJsonStore(
    // Default file path if no path is passed to the store.
    filePath: String = "saves/levels.json"
) {
    //Creates a file object for the given path and a Json object.
    private val file = File(filePath)
    private val json = Json {
        prettyPrint = true
        ignoreUnknownKeys = true
    }

    fun saveLevel(level: Level) {
        // Loads all saved levels, removes any old entry with the same ID,
        // and adds the current level as the updated version.
        val savedLevels = loadLevels()
            .filterNot { savedLevel -> savedLevel.getId() == level.getId() } + level

        // Saves all Level objects and writes them into a JSON file.
        writeLevels(savedLevels)
    }

    fun loadLevels(): List<Level> {
        // If there is no file containing the levels or the file is blank, returns an emptyList.
        if (!file.exists() || file.readText().isBlank()) {
            return emptyList()
        }

        // Reads the JSON-file as a List<LevelDTO>.
        // Then converts every element into a Level object, yielding a List<Level>.
        return json.decodeFromString<List<LevelDTO>>(file.readText())
            .map { levelDTO -> levelDTO.toDomain() }
    }

    // Loads the first saved Level with the given ID, or null if none exists.
    fun loadLevelById(id: Int): Level? {
        return loadLevels().firstOrNull { level -> level.getId() == id }
    }

    // Writes the complete level list to the JSON file.
    private fun writeLevels(levels: List<Level>) {
        // Creates the parent folder from filePath, such as "saves", if it does not exist.
        file.parentFile?.mkdirs()
        // Converts all Level objects to Level DTOs.
        val levelDTOs = levels.map { level -> level.toDTO() }
        // Writes all the Level DTOs into a JSON file.
        file.writeText(json.encodeToString(levelDTOs))
    }
}
