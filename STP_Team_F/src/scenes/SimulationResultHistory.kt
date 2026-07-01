package scenes

/** Keeps simulation results for the current application session, grouped by level. */
object SimulationResultHistory {
    private val resultsByLevel = mutableMapOf<Int, MutableList<SimpleSimulationResult>>()

    fun record(levelId: Int, result: SimpleSimulationResult): List<SimpleSimulationResult> {
        val results = resultsByLevel.getOrPut(levelId) { mutableListOf() }
        results.add(result)
        return results.toList()
    }

    fun resultsForLevel(levelId: Int): List<SimpleSimulationResult> =
        resultsByLevel[levelId]?.toList().orEmpty()

    fun clear() {
        resultsByLevel.clear()
    }
}
