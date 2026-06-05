package service

import dto.LevelDTO
import dto.toDTO
import dto.toDomain
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import model.Level
import java.io.File
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.util.UUID

class LevelJsonStore(
    // Default file path if no path is passed to the store.
    filePath: String = "saves/levels.json"
) {
    private companion object {
        val SAVED_AT_FORMAT: DateTimeFormatter = DateTimeFormatter.ofPattern("dd.MM.yyyy 'um' HH:mm 'Uhr'")
    }

    //Creates a file object for the given path and a Json object.
    private val file = File(filePath)
    private val json = Json {
        prettyPrint = true
        ignoreUnknownKeys = true
    }

    /**
     * Input: A Level object to save.
     * Output: None.
     * Saves the level as a new save state and writes the full list to JSON.
     */
    fun saveLevel(level: Level) {
        level.setSavedAt(LocalDateTime.now().format(SAVED_AT_FORMAT))
        level.setSaveStateId(UUID.randomUUID().toString())

        // Loads all saved levels and appends the current level as a new save state.
        val savedLevels = loadLevels() + level

        // Saves all Level objects and writes them into a JSON file.
        writeLevels(savedLevels)
    }

    /**
     * Input: None.
     * Output: A list of saved Level objects.
     * Reads all saved levels from the JSON file and converts them from DTOs to domain objects.
     */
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

    /**
     * Input: A level ID.
     * Output: The matching Level object, or null if no saved level with that ID exists.
     * Searches the saved levels for the first level with the given ID.
     */
    fun loadLevelById(id: Int): Level? {
        return loadLevels().firstOrNull { level -> level.getId() == id }
    }

    /**
     * Input: A save-state ID.
     * Output: The matching Level object, or null if no save-state with that ID exists.
     */
    fun loadLevelBySaveStateId(saveStateId: String): Level? {
        return loadLevels().firstOrNull { level -> level.getSaveStateId() == saveStateId }
    }

    /**
     * Input: The complete list of Level objects that should be stored.
     * Output: None.
     * Converts the levels to DTOs and writes them to the JSON file.
     */
    private fun writeLevels(levels: List<Level>) {
        // Creates the parent folder from filePath, such as "saves", if it does not exist.
        file.parentFile?.mkdirs()
        // Converts all Level objects to Level DTOs.
        val levelDTOs = levels.map { level -> level.toDTO() }
        // Writes all the Level DTOs into a JSON file.
        file.writeText(json.encodeToString(levelDTOs))
    }
}
