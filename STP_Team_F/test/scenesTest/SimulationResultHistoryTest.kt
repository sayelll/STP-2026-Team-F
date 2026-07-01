package scenesTest

import scenes.SimpleSimulationResult
import scenes.SimulationResultHistory
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals

class SimulationResultHistoryTest {
    @AfterTest
    fun cleanUp() {
        SimulationResultHistory.clear()
    }

    @Test
    fun recordsMultipleRunsForTheSameLevel() {
        val first = result(spawned = 10)
        val second = result(spawned = 20)

        SimulationResultHistory.record(1, first)
        SimulationResultHistory.record(1, second)

        assertEquals(listOf(first, second), SimulationResultHistory.resultsForLevel(1))
    }

    @Test
    fun keepsResultsOfDifferentLevelsSeparate() {
        val firstLevelResult = result(spawned = 10)
        val secondLevelResult = result(spawned = 20)

        SimulationResultHistory.record(1, firstLevelResult)
        SimulationResultHistory.record(2, secondLevelResult)

        assertEquals(listOf(firstLevelResult), SimulationResultHistory.resultsForLevel(1))
        assertEquals(listOf(secondLevelResult), SimulationResultHistory.resultsForLevel(2))
    }

    private fun result(spawned: Int) = SimpleSimulationResult(
        isCongested = false,
        isDeadlocked = false,
        totalVehiclesSpawned = spawned,
        arrivedVehiclesCount = spawned,
        averageSpeedKmh = 30.0,
        simulationDurationSeconds = 10.0
    )
}
