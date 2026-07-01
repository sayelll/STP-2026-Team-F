package serviceTest

import model.Edge
import model.Graph
import model.Level
import model.Point
import model.Sink
import model.Source
import model.Vehicle
import model.VehicleType
import service.LevelJsonStore
import utils.Constants.DEFAULT_BIKE_FREQUENCY
import utils.Constants.DEFAULT_BIKE_LENGTH
import utils.Constants.DEFAULT_BIKE_MAX_ACCELERATION
import utils.Constants.DEFAULT_BIKE_MAX_SPEED
import utils.Constants.DEFAULT_BIKE_STARTING_SPEED
import utils.Constants.DEFAULT_CAR_FREQUENCY
import utils.Constants.DEFAULT_CAR_LENGTH
import utils.Constants.DEFAULT_CAR_MAX_ACCELERATION
import utils.Constants.DEFAULT_CAR_MAX_SPEED
import utils.Constants.DEFAULT_CAR_STARTING_SPEED
import utils.Constants.DEFAULT_TRUCK_FREQUENCY
import utils.Constants.DEFAULT_TRUCK_LENGTH
import utils.Constants.DEFAULT_TRUCK_MAX_ACCELERATION
import utils.Constants.DEFAULT_TRUCK_MAX_SPEED
import utils.Constants.DEFAULT_TRUCK_STARTING_SPEED
import java.io.File
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

class LevelJsonStoreTest {
    private val savedAtFormat: DateTimeFormatter = DateTimeFormatter.ISO_LOCAL_DATE_TIME

    @Test
    fun saveLevelOnReadOnlyStoreThrowsError() {
        val store = LevelJsonStore.bundled("levels/playableLevels.json")
        val graph = Graph()
        val source = Source(0.0, 0.0, 0, graph, 0.0, 0, mutableListOf())
        val level = Level(99, "read-only test", emptyList(), source)

        var threw = false
        try {
            store.saveLevel(level)
        } catch (e: IllegalStateException) {
            threw = true
        }
        assertTrue(threw, "Expected IllegalStateException when saving to a read-only store")
    }

    @Test
    fun loadLevelsFromBlankFileReturnsEmpty() {
        val blankFile = File("build/tmp/test-blank-levels.json")
        blankFile.parentFile?.mkdirs()
        blankFile.writeText("   ")

        val store = LevelJsonStore(blankFile.path)
        val levels = store.loadLevels()
        assertTrue(levels.isEmpty())
    }

    @Test
    fun loadLevelsWithNoFileAndNoResourceReturnsEmpty() {
        val store = LevelJsonStore(filePath = null, resourcePath = null)
        assertTrue(store.loadLevels().isEmpty())
    }

    @Test
    fun bundledStoreWithNonExistentResourceReturnsEmpty() {
        val store = LevelJsonStore.bundled("nonexistent/path.json")
        assertTrue(store.loadLevels().isEmpty())
    }

    @Test
    fun bundledStoreLoadsJsonFromFileWhenClassloaderMisses() {
        val tmpFile = File("build/tmp/test-resource-fallback.json")
        tmpFile.parentFile?.mkdirs()
        tmpFile.writeText("[]")

        val store = LevelJsonStore.bundled(tmpFile.path)
        val levels = store.loadLevels()
        assertTrue(levels.isEmpty())
    }

    @Test
    fun defaultSavedLevelsFileReturnsValidPath() {
        val file = LevelJsonStore.defaultSavedLevelsFile()
        assertTrue(file.path.isNotBlank())
        assertTrue(file.name.endsWith(".json"))
    }

    @Test
    fun userDataStoreCreatesWritableStore() {
        val saveFile = File("build/tmp/test-user-data-store.json")
        saveFile.delete()
        val store = LevelJsonStore.userDataStore(saveFile.path)
        assertTrue(store.loadLevels().isEmpty())
    }

    @Test
    fun loadsBundledPlayableLevelsFromResources() {
        val store = LevelJsonStore.bundled("levels/playableLevels.json")
        val levels = store.loadLevels()

        assertTrue(levels.isNotEmpty())
        assertTrue(levels.any { it.getId() == 0 })
    }
    @Test
    fun bundledPlayableLevelLoadsInlineGraph() {
        val level = assertNotNull(LevelJsonStore.bundled("levels/playableLevels.json").loadLevelById(0))
        val graph = assertNotNull(level.getRoadNetwork().getGraph())

        assertTrue(graph.getPoints().isNotEmpty())
        assertTrue(graph.getEdges().isNotEmpty())
        graph.getEdges().forEach { edge ->
            assertTrue(edge.getStartPoint() in graph.getPoints())
            assertTrue(edge.getEndPoint() in graph.getPoints())
        }
    }

    @Test
    fun bundledPlayableLevelSeedsDefaultSourceVehicleConfigs() {
        val level = assertNotNull(LevelJsonStore.bundled("levels/playableLevels.json").loadLevelById(0))
        val source = level.getSource()
        val configs = source.getVehicleTypeParametersList()

        assertEquals(12, configs.size)
        assertEquals(defaultVehicleType("Car", "red"), findVehicleTypeParameter(source, "Car", "red"))
        assertEquals(defaultVehicleType("Bike", "blue"), findVehicleTypeParameter(source, "Bike", "blue"))
        assertEquals(defaultVehicleType("Truck", "green"), findVehicleTypeParameter(source, "Truck", "green"))
        source.getVehicleSpawnQueue().forEach { queuedVehicle ->
            assertEquals(
                findVehicleTypeParameter(source, queuedVehicle.getName(), queuedVehicle.getColor()),
                queuedVehicle
            )
        }
    }
    // Tests saving and loading of an entire Level object, including all nested classes.
    @Test
    fun savesAndLoadsLevelWithNestedClasses() {
        // Defines the path for the saved file and makes sure there is no other save file.
        val saveFile = File("build/tmp/test-levels.json")
        saveFile.delete()

        // Creates both a LevelJsonStore and a Level object.
        val store = LevelJsonStore(saveFile.path)
        val level = createTestLevel()

        val redCarConfig = level.getSource().getVehicleTypeParametersList()
            .first { it.getName() == "Car" && it.getColor() == "red" }
        redCarConfig.setMaxSpeed(155.0)
        redCarConfig.setMaxAcceleration(17.5)
        redCarConfig.setStartSpeed(60.0)
        redCarConfig.setTimeDiff(2.5)

        // Saves the Level to the LevelJsonStore.
        store.saveLevel(level)

        // Creates a new store instance to simulate loading after a restart.
        val reloadedStore = LevelJsonStore(saveFile.path)
        val loadedLevel = assertNotNull(reloadedStore.loadLevelById(level.getId()))

        // Compares Level variables from "level" (saved) to "loadedLevel" (loaded).
        assertEquals(level.getId(), loadedLevel.getId())
        assertEquals(level.getDescription(), loadedLevel.getDescription())

        // Compares Source variables from "level" (saved) to "loadedLevel" (loaded).
        assertEquals(level.getSource().getX(), loadedLevel.getSource().getX())
        assertEquals(level.getSource().getY(), loadedLevel.getSource().getY())
        assertEquals(level.getSource().getDirection(), loadedLevel.getSource().getDirection())
        assertEquals(level.getSource().getSpawnCount(), loadedLevel.getSource().getSpawnCount())

        val loadedRedCarConfig = loadedLevel.getSource().getVehicleTypeParametersList()
            .first { it.getName() == "Car" && it.getColor() == "red" }
        assertEquals(155.0, loadedRedCarConfig.getMaxSpeed())
        assertEquals(17.5, loadedRedCarConfig.getMaxAcceleration())
        assertEquals(60.0, loadedRedCarConfig.getStartSpeed())
        assertEquals(2.5, loadedRedCarConfig.getTimeDiff())
        assertTrue(loadedLevel.getSource().getVehicleSpawnQueue().isEmpty())

        // Compares Sink variables from "level" (saved) to "loadedLevel" (loaded).
        assertEquals(level.getSinks().first().getX(), loadedLevel.getSinks().first().getX())
        assertEquals(level.getSinks().first().getY(), loadedLevel.getSinks().first().getY())
        assertEquals(level.getSinks().first().getColor(), loadedLevel.getSinks().first().getColor())
        assertEquals(level.getSinks().first().getReceivedCount(), loadedLevel.getSinks().first().getReceivedCount())

        // Compares variables from the loaded Graph object to those set in createTestLevel().
        val graph = assertNotNull(loadedLevel.getRoadNetwork().getGraph())
        assertEquals(3, graph.getEdges().size)
        assertContainsPoint(graph, 10.0, 20.0)
        assertContainsPoint(graph, 60.0, 80.0)
        assertContainsPoint(graph, 100.0, 120.0)
        assertContainsEdge(graph, 10.0, 20.0, 60.0, 80.0, 5.0)
        assertContainsEdge(graph, 60.0, 80.0, 100.0, 120.0, 7.0)
        assertContainsEdge(graph, 10.0, 20.0, 100.0, 120.0, 15.0)

        // Checks that only one vehicle was loaded.
        val loadedVehicles = loadedLevel.getRoadNetwork().getVehicles()
        assertEquals(1, loadedVehicles.size)

        // Compares variables from the loaded Vehicle object to those set in createTestLevel().
        val loadedVehicle = loadedVehicles.first()
        assertEquals(1, loadedVehicle.getId())
        assertEquals("blue", loadedVehicle.getColor())
        assertEquals(testType("blue"), loadedVehicle.getType())
        assertEquals(testType("blue").getName(), loadedVehicle.getType().getName())
        assertEquals(testType("blue").getMaxSpeed(), loadedVehicle.getType().getMaxSpeed())
        assertEquals(testType("blue").getMaxAcceleration(), loadedVehicle.getType().getMaxAcceleration())
        assertEquals(testType("blue").getLength(), loadedVehicle.getType().getLength())
        assertEquals(10.0, loadedVehicle.getCurrentPoint().getX())
        assertEquals(20.0, loadedVehicle.getCurrentPoint().getY())
        // Compares variables from the loaded Vehicle path to those set in createTestLevel().
        assertEquals(2, loadedVehicle.getPath().size)
        assertEquals(60.0, loadedVehicle.getPath()[0].getX())
        assertEquals(80.0, loadedVehicle.getPath()[0].getY())
        assertEquals(100.0, loadedVehicle.getPath()[1].getX())
        assertEquals(120.0, loadedVehicle.getPath()[1].getY())
    }

    @Test
    fun savesAndLoadsMultipleSources() {
        val saveFile = File("build/tmp/test-levels-multiple-sources.json")
        saveFile.delete()

        val graph = Graph()
        val firstSource = Source(
            10.0, 20.0, 0, graph,0.0,  0,
            vehicleSpawnQueue = mutableListOf(testType("blue"))
        )
        val secondSource = Source(
            30.0, 40.0, 0, graph,90.0,  0,
            vehicleSpawnQueue = mutableListOf(testType("red"), testType("red"))
        )
        val sink = Sink(100.0, 120.0, 0, "red", 0, graph)
        val level = Level(2, "Saved multi-source level", listOf(sink), listOf(firstSource, secondSource))

        val store = LevelJsonStore(saveFile.path)
        store.saveLevel(level)

        val loadedLevel = assertNotNull(LevelJsonStore(saveFile.path).loadLevelById(level.getId()))

        assertEquals(2, loadedLevel.getSources().size)
        assertEquals(firstSource.getX(), loadedLevel.getSources()[0].getX())
        assertEquals(secondSource.getX(), loadedLevel.getSources()[1].getX())
        assertEquals(secondSource.getDirection(), loadedLevel.getSources()[1].getDirection())
        assertEquals(secondSource.getVehicleSpawnQueue(), loadedLevel.getSources()[1].getVehicleSpawnQueue())
    }

    @Test
    fun createsMultipleSaveStatesForSameLevel() {
        val saveFile = File("build/tmp/test-level-save-states.json")
        saveFile.delete()

        val store = LevelJsonStore(saveFile.path)
        val firstVariant = createVariantLevel(levelId = 5, firstEdgeWeight = 5.0)
        val secondVariant = createVariantLevel(levelId = 5, firstEdgeWeight = 11.0)

        store.saveLevel(firstVariant)
        val firstSaveStateId = assertNotNull(firstVariant.getSaveStateId())

        store.saveLevel(secondVariant)
        val secondSaveStateId = assertNotNull(secondVariant.getSaveStateId())

        assertTrue(firstSaveStateId != secondSaveStateId)

        val savedStates = LevelJsonStore(saveFile.path)
            .loadLevels()
            .filter { level -> level.getId() == 5 }

        assertEquals(2, savedStates.size)
        assertTrue(savedStates.any { level -> level.getSaveStateId() == firstSaveStateId })
        assertTrue(savedStates.any { level -> level.getSaveStateId() == secondSaveStateId })
    }

    @Test
    fun loadsSelectedSaveStateWithoutLosingOlderVariants() {
        val saveFile = File("build/tmp/test-level-save-state-loading.json")
        saveFile.delete()

        val store = LevelJsonStore(saveFile.path)
        val firstVariant = createVariantLevel(levelId = 6, firstEdgeWeight = 5.0)
        val secondVariant = createVariantLevel(levelId = 6, firstEdgeWeight = 11.0)

        store.saveLevel(firstVariant)
        val firstSaveStateId = assertNotNull(firstVariant.getSaveStateId())

        store.saveLevel(secondVariant)
        val secondSaveStateId = assertNotNull(secondVariant.getSaveStateId())

        val reloadedStore = LevelJsonStore(saveFile.path)
        val loadedFirstVariant = assertNotNull(reloadedStore.loadLevelBySaveStateId(firstSaveStateId))
        val loadedSecondVariant = assertNotNull(reloadedStore.loadLevelBySaveStateId(secondSaveStateId))

        val firstGraph = assertNotNull(loadedFirstVariant.getRoadNetwork().getGraph())
        val secondGraph = assertNotNull(loadedSecondVariant.getRoadNetwork().getGraph())

        assertContainsEdge(firstGraph, 10.0, 20.0, 60.0, 80.0, 5.0)
        assertContainsEdge(secondGraph, 10.0, 20.0, 60.0, 80.0, 11.0)
        assertEquals(2, reloadedStore.loadLevels().filter { level -> level.getId() == 6 }.size)
    }

    @Test
    fun saveStatesIncludeDateAndTime() {
        val saveFile = File("build/tmp/test-level-save-state-date.json")
        saveFile.delete()

        val store = LevelJsonStore(saveFile.path)
        val level = createVariantLevel(levelId = 7, firstEdgeWeight = 5.0)

        store.saveLevel(level)

        val saveStateId = assertNotNull(level.getSaveStateId())
        val loadedLevel = assertNotNull(LevelJsonStore(saveFile.path).loadLevelBySaveStateId(saveStateId))
        val savedAt = assertNotNull(loadedLevel.getSavedAt())

        LocalDateTime.parse(savedAt, savedAtFormat)
    }

    // Creates an example Level object, makes test more readable.
    private fun createTestLevel(): Level {
        val graph = Graph()
        val source = Source(
            10.0, 20.0, 0, graph,0.0,  0,
            vehicleSpawnQueue = mutableListOf<VehicleType>()
        )
        val middle = Point(60.0, 80.0, 0, graph)
        val sink = Sink(100.0, 120.0, 0, "red", 0, graph)
        val level = Level(1, "Saved test level", listOf(sink), source)

        graph.addEdge(Edge(source, middle, 5.0, graph))
        graph.addEdge(Edge(middle, sink, 7.0, graph))
        graph.addEdge(Edge(source, sink, 15.0, graph))

        Vehicle(
            type = testType("blue"),
            currentPoint = source,
            color = "blue",
            id = 1,
            roadNetwork = level.getRoadNetwork(),
            path = mutableListOf(middle, sink)
        )

        return level
    }

    private fun createVariantLevel(levelId: Int, firstEdgeWeight: Double): Level {
        val graph = Graph()
        val source = Source(
            10.0, 20.0, 0, graph,0.0, 0,
            vehicleSpawnQueue = mutableListOf<VehicleType>()
        )
        val middle = Point(60.0, 80.0, 0, graph)
        val sink = Sink(100.0, 120.0, 0, "red", 0, graph)
        val level = Level(levelId, "Saved variant level", listOf(sink), source)

        graph.addEdge(Edge(source, middle, firstEdgeWeight, graph))
        graph.addEdge(Edge(middle, sink, firstEdgeWeight + 1.0, graph))

        return level
    }

    // Asserts that the given Graph contains a point with specific given coordinates.
    private fun assertContainsPoint(graph: Graph, x: Double, y: Double) {
        assertTrue(graph.getPoints().any { point -> point.getX() == x && point.getY() == y })
    }

    // Asserts that the given Graph contains an edge with specific given parameters.
    private fun assertContainsEdge(
        graph: Graph,
        startX: Double,
        startY: Double,
        endX: Double,
        endY: Double,
        weight: Double
    ) {
        assertTrue(
            graph.getEdges().any { edge ->
                edge.getStartPoint().getX() == startX &&
                    edge.getStartPoint().getY() == startY &&
                    edge.getEndPoint().getX() == endX &&
                    edge.getEndPoint().getY() == endY &&
                    edge.getWeight() == weight
            }
        )
    }
}
private fun testType(color: String): VehicleType{
    return VehicleType(
        "Car",
        4.0,
        color,
        100.0,
        10.0,
        30.0,
        1.0
    )
}

private fun defaultVehicleType(name: String, color: String): VehicleType {
    return when (name) {
        "Car" -> VehicleType(
            "Car",
            DEFAULT_CAR_LENGTH,
            color,
            DEFAULT_CAR_MAX_SPEED,
            DEFAULT_CAR_MAX_ACCELERATION,
            DEFAULT_CAR_STARTING_SPEED,
            DEFAULT_CAR_FREQUENCY
        )

        "Bike" -> VehicleType(
            "Bike",
            DEFAULT_BIKE_LENGTH,
            color,
            DEFAULT_BIKE_MAX_SPEED,
            DEFAULT_BIKE_MAX_ACCELERATION,
            DEFAULT_BIKE_STARTING_SPEED,
            DEFAULT_BIKE_FREQUENCY
        )

        "Truck" -> VehicleType(
            "Truck",
            DEFAULT_TRUCK_LENGTH,
            color,
            DEFAULT_TRUCK_MAX_SPEED,
            DEFAULT_TRUCK_MAX_ACCELERATION,
            DEFAULT_TRUCK_STARTING_SPEED,
            DEFAULT_TRUCK_FREQUENCY
        )

        else -> error("Unsupported vehicle type: $name")
    }
}

private fun findVehicleTypeParameter(source: Source, name: String, color: String): VehicleType {
    return source.getVehicleTypeParametersList().first {
        it.getName() == name && it.getColor() == color
    }
}
