package service

import dto.GraphDTO
import dto.toDomain
import kotlinx.serialization.json.Json
import model.Graph
import java.io.File

class GraphJsonStore {
    private val json = Json {
        prettyPrint = true
        ignoreUnknownKeys = true
    }
    //Input: A filesystem path or bundled resource path to a GraphDTO JSON file.
    // Output: The loaded Graph object.
    fun loadGraph(graphPath: String): Graph {
        val graphData = readGraphData(graphPath)
            ?: throw IllegalArgumentException("Graph file not found: $graphPath")

        if (graphData.isBlank()) {
            throw IllegalArgumentException("Graph file is empty: $graphPath")
        }
        // JSON file -> GraphDTO -> Graph
        return json.decodeFromString<GraphDTO>(graphData).toDomain()
    }

    fun loadGraphOrNull(graphPath: String?): Graph? {
        if (graphPath.isNullOrBlank()) return null

        return runCatching { loadGraph(graphPath) }
            .onFailure { error -> println("Graph could not be loaded from $graphPath: ${error.message}") }
            .getOrNull()
    }

    private fun readGraphData(graphPath: String): String? {
        val fileCandidate = File(graphPath)
        if (fileCandidate.exists()) {
            return fileCandidate.readText()
        }

        val normalizedPath = graphPath.replace('\\', '/').trimStart('/')
        val resourceCandidates = linkedSetOf(
            normalizedPath,
            normalizedPath.removePrefix("resources/")
        ).filter { it.isNotBlank() }

        //Here, we attempt to read a file from the bundled resources.
        //This is important for built, where files are no longer located directly in the standard folder.
        for (resourcePath in resourceCandidates) {
            GraphJsonStore::class.java.classLoader.getResourceAsStream(resourcePath)?.use { input ->
                return input.bufferedReader(Charsets.UTF_8).use { it.readText() }
            }
        }

        return null
    }
}
