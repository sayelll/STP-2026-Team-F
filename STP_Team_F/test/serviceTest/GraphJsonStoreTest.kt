package serviceTest

import dto.toDTO
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import model.Edge
import model.Graph
import model.Point
import service.GraphJsonStore
import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals

class GraphJsonStoreTest {
    @Test
    fun loadsGraphDirectlyFromFileSystem() {
        val graphFile = File("build/tmp/test-direct-graph.json")
        graphFile.parentFile?.mkdirs()
        graphFile.delete()

        val graph = Graph()
        val start = Point(10.0, 20.0, 0, graph)
        val end = Point(60.0, 80.0, 1, graph)
        graph.addEdge(Edge(start, end, 99.0, graph))

        val json = Json { prettyPrint = true }
        graphFile.writeText(json.encodeToString(graph.toDTO()))

        val loadedGraph = GraphJsonStore().loadGraph(graphFile.path)

        assertEquals(2, loadedGraph.getPoints().size)
        assertEquals(1, loadedGraph.getEdges().size)
        assertEquals(99.0, loadedGraph.getEdges().first().getWeight())
        assertEquals(10.0, loadedGraph.getEdges().first().getStartPoint().getX())
        assertEquals(80.0, loadedGraph.getEdges().first().getEndPoint().getY())
        assertEquals(1, loadedGraph.getEdges().first().getEndPoint().getElevation())

        graphFile.delete()
    }
}
