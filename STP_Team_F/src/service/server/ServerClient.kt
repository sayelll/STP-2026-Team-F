package service.server

import io.ktor.client.*
import io.ktor.client.engine.cio.*
import io.ktor.client.call.*
import io.ktor.client.plugins.contentnegotiation.*
import io.ktor.client.request.*
import io.ktor.http.*
import io.ktor.serialization.kotlinx.json.*
import kotlinx.serialization.json.Json
import utils.Constants.baseUrl

class ServerClient {
    private val client = HttpClient(CIO) {
        install(ContentNegotiation) {
            json(
                Json {
                    ignoreUnknownKeys = true
                    prettyPrint = true
                }
            )
        }
    }

    private suspend fun requestWorlds() = client.get("$baseUrl/worlds")


    /**
     * Checks the server connection status by calling 'GET /worlds' and returning its status
     *
     * Input: None
     *
     * Output: Status Code
     */
    suspend fun checkConnectionStatus(): HttpStatusCode {
        return requestWorlds().status
    }

    /**
     * Executes 'GET /worlds'
     *
     * Input: None
     *
     * Output:
     * * Success: Server Response in form of a json schema, including
     *     * worldID
     *     * columns
     *     * rows
     *     * fieldHeight
     *     * fieldWidth
     * * Failure: Server Response Status String
     */
    suspend fun getWorlds(): String {
        val response = requestWorlds()

        if (response.status != HttpStatusCode.OK) {
            println("Server Connection Failure: ${response.status}")
            return(response.status.toString())
        }

        return response.body()
    }

    /**
     * Closes the server connection, no longer allowing any requests
     *
     * Input: None
     *
     * Output: None
     */
    fun close() {
        client.close()
    }
}
