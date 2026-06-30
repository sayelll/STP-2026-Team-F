package dtoTest

import dto.EdgeDTO
import dto.GraphDTO
import dto.LevelDTO
import dto.PointDTO
import dto.RoadNetworkDTO
import dto.SinkDTO
import dto.SourceDTO
import dto.VehicleDTO
import dto.VehicleTypeDTO
import dto.toDomain
import dto.toDTO
import model.Edge
import model.Graph
import model.Level
import model.Point
import model.RoadNetwork
import model.Sink
import model.Source
import model.Vehicle
import model.VehicleType
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertSame
import kotlin.test.assertTrue

class DtoConversionTest {

    // ── VehicleTypeDTO ────────────────────────────────────────────────────────

    @Test
    fun vehicleTypeDtoRoundTrip() {
        val type = VehicleType("Car", 4.0, "red", 130.0, 15.0, 70.0, 2.0)
        val dto = type.toDTO()

        assertEquals("Car", dto.name)
        assertEquals(4.0, dto.length)
        assertEquals("red", dto.color)
        assertEquals(130.0, dto.speed)
        assertEquals(15.0, dto.acceleration)
        assertEquals(70.0, dto.startSpeed)
        assertEquals(2.0, dto.timeDiff)

        val restored = dto.toDomain()
        assertEquals("Car", restored.getName())
        assertEquals(4.0, restored.getLength())
        assertEquals("red", restored.getColor())
        assertEquals(130.0, restored.getMaxSpeed())
        assertEquals(15.0, restored.getMaxAcceleration())
        assertEquals(70.0, restored.getStartSpeed())
        assertEquals(2.0, restored.getTimeDiff())
    }

    @Test
    fun vehicleTypeDtoPreservesAllVehicleKinds() {
        for (name in listOf("Car", "Bike", "Truck")) {
            val dto = VehicleTypeDTO(
                speed = 100.0, name = name, acceleration = 10.0,
                length = 5.0, timeDiff = 1.5, color = "blue", startSpeed = 60.0
            )
            val restored = dto.toDomain()
            assertEquals(name, restored.getName())
        }
    }

    // ── PointDTO ──────────────────────────────────────────────────────────────

    @Test
    fun pointDtoRoundTrip() {
        val graph = Graph()
        val point = Point(3.5, 7.2, 2, graph)
        val dto = point.toDTO(42)

        assertEquals(42, dto.id)
        assertEquals(3.5, dto.x)
        assertEquals(7.2, dto.y)
        assertEquals(2, dto.elevation)

        val restored = dto.toDomain(graph)
        assertEquals(3.5, restored.getX())
        assertEquals(7.2, restored.getY())
        assertEquals(2, restored.getElevation())
        assertSame(graph, restored.getGraph())
    }

    @Test
    fun pointDtoDefaultElevationIsZero() {
        val graph = Graph()
        val dto = PointDTO(id = 0, x = 1.0, y = 2.0)
        val point = dto.toDomain(graph)
        assertEquals(0, point.getElevation())
    }

    // ── SinkDTO ───────────────────────────────────────────────────────────────

    @Test
    fun sinkDtoRoundTripWithExplicitScreenCoords() {
        val graph = Graph()
        val sink = Sink(10.0, 20.0, 1, "blue", 5, graph, 50.0, 60.0)
        val dto = sink.toDTO()

        assertEquals(10.0, dto.x)
        assertEquals(20.0, dto.y)
        assertEquals(1, dto.elevation)
        assertEquals("blue", dto.color)
        assertEquals(5, dto.receivedCount)
        assertEquals(50.0, dto.screenX)
        assertEquals(60.0, dto.screenY)

        val restored = dto.toDomain(Graph())
        assertEquals(10.0, restored.getX())
        assertEquals("blue", restored.getColor())
        assertEquals(5, restored.getReceivedCount())
        assertEquals(50.0, restored.getScreenX())
        assertEquals(60.0, restored.getScreenY())
    }

    @Test
    fun sinkDtoWithNegativeScreenCoordsFallsBackToXY() {
        val dto = SinkDTO(x = 15.0, y = 25.0, color = "red", receivedCount = 0)
        val restored = dto.toDomain(Graph())
        assertEquals(15.0, restored.getScreenX())
        assertEquals(25.0, restored.getScreenY())
    }

    // ── SourceDTO ─────────────────────────────────────────────────────────────

    @Test
    fun sourceDtoRoundTripWithExplicitScreenCoords() {
        val graph = Graph()
        val source = Source(
            x = 1.0, y = 2.0, elevation = 0, graph = graph,
            direction = 90.0, spawnCount = 3,
            vehicleSpawnQueue = mutableListOf(),
            screenX = 5.0, screenY = 6.0
        )
        val dto = source.toDTO()

        assertEquals(1.0, dto.x)
        assertEquals(2.0, dto.y)
        assertEquals(90.0, dto.direction)
        assertEquals(3, dto.spawnCount)
        assertEquals(5.0, dto.screenX)
        assertEquals(6.0, dto.screenY)

        val restored = dto.toDomain(Graph())
        assertEquals(1.0, restored.getX())
        assertEquals(90.0, restored.getDirection())
        assertEquals(3, restored.getSpawnCount())
        assertEquals(5.0, restored.getScreenX())
        assertEquals(6.0, restored.getScreenY())
    }

    @Test
    fun sourceDtoWithNegativeScreenCoordsFallsBackToXY() {
        val dto = SourceDTO(x = 8.0, y = 9.0, direction = 0.0, spawnCount = 0)
        val restored = dto.toDomain(Graph())
        assertEquals(8.0, restored.getScreenX())
        assertEquals(9.0, restored.getScreenY())
    }

    @Test
    fun sourceDtoPreservesVehicleSpawnQueue() {
        val graph = Graph()
        val type = VehicleType("Bike", 2.0, "green", 110.0, 30.0, 80.0, 1.0)
        val source = Source(
            x = 0.0, y = 0.0, elevation = 0, graph = graph,
            direction = 0.0, spawnCount = 1,
            vehicleSpawnQueue = mutableListOf(type)
        )
        val dto = source.toDTO()
        assertEquals(1, dto.vehicleSpawnQueue.size)
        assertEquals("Bike", dto.vehicleSpawnQueue.first().name)

        val restored = dto.toDomain(Graph())
        assertEquals(1, restored.getVehicleSpawnQueue().size)
        assertEquals("Bike", restored.getVehicleSpawnQueue().first().getName())
    }

    // ── EdgeDTO ───────────────────────────────────────────────────────────────

    @Test
    fun edgeDtoRoundTrip() {
        val graph = Graph()
        val p0 = Point(0.0, 0.0, 0, graph)
        val p1 = Point(5.0, 0.0, 0, graph)
        val edge = Edge(p0, p1, 7.5, graph)
        val pointIds = mapOf(p0 to 0, p1 to 1)

        val dto = edge.toDTO(pointIds)
        assertEquals(0, dto.startPointId)
        assertEquals(1, dto.endPointId)
        assertEquals(7.5, dto.weight)

        val pointsById = mapOf(0 to p0, 1 to p1)
        val restored = dto.toDomain(pointsById, graph)
        assertSame(p0, restored.getStartPoint())
        assertSame(p1, restored.getEndPoint())
        assertEquals(7.5, restored.getWeight())
    }

    // ── GraphDTO ──────────────────────────────────────────────────────────────

    @Test
    fun graphDtoRoundTripPreservesPointsAndEdge() {
        val graph = Graph()
        val p0 = Point(0.0, 0.0, 0, graph)
        val p1 = Point(10.0, 5.0, 0, graph)
        graph.addEdge(Edge(p0, p1, 11.18, graph))

        val dto = graph.toDTO()
        assertEquals(2, dto.points.size)
        assertEquals(1, dto.edges.size)

        val restored = dto.toDomain()
        assertEquals(2, restored.getPoints().size)
        assertEquals(1, restored.getEdges().size)

        val coordsSet = restored.getPoints().map { it.getX() to it.getY() }.toSet()
        assertTrue(coordsSet.contains(0.0 to 0.0))
        assertTrue(coordsSet.contains(10.0 to 5.0))
    }

    @Test
    fun emptyGraphDtoRoundTrip() {
        val dto = GraphDTO(emptyList(), emptyList())
        val restored = dto.toDomain()
        assertTrue(restored.getPoints().isEmpty())
        assertTrue(restored.getEdges().isEmpty())
    }

    @Test
    fun graphDtoEdgeDirectionIsPreserved() {
        val graph = Graph()
        val start = Point(0.0, 0.0, 0, graph)
        val end = Point(10.0, 0.0, 0, graph)
        graph.addEdge(Edge(start, end, 10.0, graph))

        val restored = graph.toDTO().toDomain()
        val edge = restored.getEdges().single()
        val restoredStart = restored.getPoints().single { it.getX() == 0.0 }
        val restoredEnd = restored.getPoints().single { it.getX() == 10.0 }
        assertSame(restoredStart, edge.getStartPoint())
        assertSame(restoredEnd, edge.getEndPoint())
    }

    // ── RoadNetworkDTO ────────────────────────────────────────────────────────

    @Test
    fun roadNetworkDtoWithGraphRoundTrip() {
        val graph = Graph()
        val p0 = Point(0.0, 0.0, 0, graph)
        val p1 = Point(5.0, 0.0, 0, graph)
        graph.addEdge(Edge(p0, p1, 5.0, graph))

        val roadNetwork = RoadNetwork()
        roadNetwork.setGraph(graph)

        val dto = roadNetwork.toDTO()
        assertNotNull(dto.graph)
        assertEquals(0, dto.vehicles.size)

        val restored = dto.toDomain()
        assertNotNull(restored.getGraph())
        assertEquals(2, restored.getGraph()!!.getPoints().size)
        assertTrue(restored.getVehicles().isEmpty())
    }

    @Test
    fun roadNetworkDtoWithNullGraphRoundTrip() {
        val dto = RoadNetworkDTO(graph = null, vehicles = emptyList())
        val restored = dto.toDomain()
        assertNull(restored.getGraph())
        assertTrue(restored.getVehicles().isEmpty())
    }

    // ── VehicleDTO ────────────────────────────────────────────────────────────

    @Test
    fun vehicleDtoRoundTrip() {
        val graph = Graph()
        val p0 = Point(0.0, 0.0, 0, graph)
        val p1 = Point(5.0, 0.0, 0, graph)
        val type = VehicleType("Car", 4.0, "red", 130.0, 15.0, 70.0, 1.0)
        val roadNetwork = RoadNetwork()
        val vehicle = Vehicle(type, p0, "red", 7, roadNetwork, mutableListOf(p1))

        val pointIds = mapOf(p0 to 0, p1 to 1)
        val dto = vehicle.toDTO(pointIds)

        assertEquals(0, dto.currentPointId)
        assertEquals(listOf(1), dto.pathPointIds)
        assertEquals("red", dto.color)
        assertEquals(7, dto.id)
        assertEquals("Car", dto.type.name)

        val pointsById = mapOf(0 to p0, 1 to p1)
        val restored = dto.toDomain(pointsById, roadNetwork)
        assertSame(p0, restored.getCurrentPoint())
        assertEquals(listOf(p1), restored.getPath())
        assertEquals("red", restored.getColor())
        assertEquals(7, restored.getId())
    }

    @Test
    fun vehicleDtoWithEmptyPathRoundTrip() {
        val graph = Graph()
        val p0 = Point(0.0, 0.0, 0, graph)
        val type = VehicleType("Truck", 8.0, "blue", 80.0, 8.0, 50.0, 1.0)
        val roadNetwork = RoadNetwork()
        val vehicle = Vehicle(type, p0, "blue", 3, roadNetwork)

        val pointIds = mapOf(p0 to 0)
        val dto = vehicle.toDTO(pointIds)
        assertEquals(emptyList<Int>(), dto.pathPointIds)

        val restored = dto.toDomain(mapOf(0 to p0), roadNetwork)
        assertTrue(restored.getPath().isEmpty())
    }

    // ── LevelDTO ─────────────────────────────────────────────────────────────

    @Test
    fun levelDtoRoundTrip() {
        val graph = Graph()
        val source = Source(
            x = 0.0, y = 0.0, elevation = 0, graph = graph,
            direction = 0.0, spawnCount = 2, vehicleSpawnQueue = mutableListOf()
        )
        val sink = Sink(10.0, 0.0, 0, "green", 1, graph)
        val level = Level(3, "Round-trip level", listOf(sink), source)

        val dto = level.toDTO()
        assertEquals(3, dto.id)
        assertEquals("Round-trip level", dto.description)
        assertEquals(1, dto.sinks.size)
        assertEquals("green", dto.sinks.first().color)
        assertEquals(1, dto.sources.size)

        val restored = dto.toDomain()
        assertEquals(3, restored.getId())
        assertEquals("Round-trip level", restored.getDescription())
        assertEquals(1, restored.getSinks().size)
        assertEquals("green", restored.getSinks().first().getColor())
        assertNotNull(restored.getRoadNetwork().getGraph())
    }

    @Test
    fun levelDtoPreservesSavedAtAndSaveStateId() {
        val graph = Graph()
        val source = Source(
            x = 0.0, y = 0.0, elevation = 0, graph = graph,
            direction = 0.0, spawnCount = 0, vehicleSpawnQueue = mutableListOf()
        )
        val sink = Sink(5.0, 0.0, 0, "red", 0, graph)
        val level = Level(1, "saved level", listOf(sink), source)
        level.setSavedAt("2024-06-15T12:00:00")
        level.setSaveStateId("uuid-1234")

        val restored = level.toDTO().toDomain()
        assertEquals("2024-06-15T12:00:00", restored.getSavedAt())
        assertEquals("uuid-1234", restored.getSaveStateId())
    }

    @Test
    fun levelDtoWithLegacySingleSinkFieldIsMigrated() {
        // The LevelDTO supports a legacy `sink` field (singular). If `sinks` is empty but `sink` is set,
        // toDomain must still produce a level with one sink.
        val sinkDto = SinkDTO(x = 9.0, y = 0.0, color = "blue", receivedCount = 0)
        val sourceDto = SourceDTO(x = 0.0, y = 0.0, direction = 0.0, spawnCount = 0)
        val dto = LevelDTO(
            id = 9,
            description = "legacy",
            sinks = emptyList(),
            sink = sinkDto,
            sources = emptyList(),
            source = sourceDto,
            roadNetwork = RoadNetworkDTO(null, emptyList())
        )
        val restored = dto.toDomain()
        assertEquals(1, restored.getSinks().size)
        assertEquals("blue", restored.getSinks().first().getColor())
    }
}
