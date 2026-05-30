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
import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

class LevelJsonStoreTest {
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
        assertEquals(level.getSource().getSpawnRate(), loadedLevel.getSource().getSpawnRate())
        assertEquals(level.getSource().getColor(), loadedLevel.getSource().getColor())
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
        assertEquals(VehicleType.BLUECAR, loadedVehicle.getType())
        assertEquals(VehicleType.BLUECAR.getName(), loadedVehicle.getType().getName())
        assertEquals(VehicleType.BLUECAR.getSpeed(), loadedVehicle.getType().getSpeed())
        assertEquals(VehicleType.BLUECAR.getAcceleration(), loadedVehicle.getType().getAcceleration())
        assertEquals(VehicleType.BLUECAR.getLength(), loadedVehicle.getType().getLength())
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
            10.0, 20.0, 0, 0.0, 1.0, "red", 0, 1,
            vehicleSpawnQueue = mutableListOf(VehicleType.BLUECAR),
            graph = graph
        )
        val secondSource = Source(
            30.0, 40.0, 0, 90.0, 2.0, "blue", 0, 2,
            vehicleSpawnQueue = mutableListOf(VehicleType.REDCAR, VehicleType.REDCAR),
            graph = graph
        )
        val sink = Sink(100.0, 120.0, 0, "red", 0, graph)
        val level = Level(2, "Saved multi-source level", listOf(sink), listOf(firstSource, secondSource))

        val store = LevelJsonStore(saveFile.path)
        store.saveLevel(level)

        val loadedLevel = assertNotNull(LevelJsonStore(saveFile.path).loadLevelById(level.getId()))

        assertEquals(2, loadedLevel.getSources().size)
        assertEquals(firstSource.getX(), loadedLevel.getSources()[0].getX())
        assertEquals(firstSource.getColor(), loadedLevel.getSources()[0].getColor())
        assertEquals(secondSource.getX(), loadedLevel.getSources()[1].getX())
        assertEquals(secondSource.getDirection(), loadedLevel.getSources()[1].getDirection())
        assertEquals(secondSource.getVehicleSpawnQueue(), loadedLevel.getSources()[1].getVehicleSpawnQueue())
    }

    // Creates an example Level object, makes test more readable.
    private fun createTestLevel(): Level {
        val graph = Graph()
        val source = Source(
            10.0, 20.0, 0, 0.0, 1.0, "red", 0, 0,
            vehicleSpawnQueue = mutableListOf<VehicleType>(),
            graph = graph
        )
        val middle = Point(60.0, 80.0, 0, graph)
        val sink = Sink(100.0, 120.0, 0, "red", 0, graph)
        val level = Level(1, "Saved test level", listOf(sink), source)

        graph.addEdge(Edge(source, middle, 5.0, graph))
        graph.addEdge(Edge(middle, sink, 7.0, graph))
        graph.addEdge(Edge(source, sink, 15.0, graph))

        Vehicle(
            type = VehicleType.BLUECAR,
            currentPoint = source,
            color = "blue",
            id = 1,
            roadNetwork = level.getRoadNetwork(),
            path = mutableListOf(middle, sink)
        )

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
