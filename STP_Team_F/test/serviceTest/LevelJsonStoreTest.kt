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
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import dto.LevelDTO
import dto.RoadNetworkDTO
import dto.toDTO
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
    fun loadsBundledPlayableLevelsFromResources() {
        val store = LevelJsonStore.bundled("levels/playableLevels.json")
        val levels = store.loadLevels()

        assertTrue(levels.isNotEmpty())
        assertTrue(levels.any { it.getId() == 0 })
    }

    @Test
    fun loadsLevelGraphFromReferencedGraphFile() {
        val graphFile = File("build/tmp/referenced-graph.json")
        val levelFile = File("build/tmp/level-with-referenced-graph.json")
        graphFile.parentFile?.mkdirs()
        graphFile.delete()
        levelFile.delete()

        val graph = Graph()
        val start = Point(10.0, 20.0, 0, graph)
        val end = Point(60.0, 80.0, 0, graph)
        graph.addEdge(Edge(start, end, 12.0, graph))

        val source = Source(10.0, 20.0, 0, Graph(), 0.0, 0, mutableListOf())
        val sink = Sink(60.0, 80.0, 0, "red", 1, Graph())
        val levelDTO = LevelDTO(
            id = 99,
            description = "Level with referenced graph",
            sinks = listOf(sink.toDTO()),
            sources = listOf(source.toDTO()),
            roadNetwork = RoadNetworkDTO(
                graph = null,
                graphPath = graphFile.path,
                vehicles = emptyList()
            )
        )
        val json = Json {
            prettyPrint = true
            ignoreUnknownKeys = true
        }

        graphFile.writeText(json.encodeToString(graph.toDTO()))
        levelFile.writeText(json.encodeToString(listOf(levelDTO)))

        val loadedLevel = assertNotNull(LevelJsonStore(levelFile.path).loadLevelById(99))
        val loadedGraph = assertNotNull(loadedLevel.getRoadNetwork().getGraph())

        assertContainsPoint(loadedGraph, 10.0, 20.0)
        assertContainsPoint(loadedGraph, 60.0, 80.0)
        assertContainsEdge(loadedGraph, 10.0, 20.0, 60.0, 80.0, 12.0)

        graphFile.delete()
        levelFile.delete()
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
