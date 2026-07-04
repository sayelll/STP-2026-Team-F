package service.server

import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import model.Graph
import model.Sink
import model.Source
import service.camera.RequiredTransition
import service.camera.TransitionDetector

/**
 * Publishes newly detected table-edge transitions.
 *
 * Deleting transitions that disappear from a re-detected graph intentionally belongs
 * to the graph reconciliation workflow. This coordinator only reuses known server
 * identities or creates transitions that do not have a sufficiently close match.
 */
class ServerTransitionDetectionCoordinator(
    private val client: ServerConnectionClient,
    private val detector: TransitionDetector = TransitionDetector()
) {
    private val synchronizationMutex = Mutex()

    suspend fun synchronizeNewTransitions(
        graph: Graph,
        sources: List<Source>,
        sinks: List<Sink>
    ): List<ServerTransition> = synchronizationMutex.withLock {
        val currentFieldId = client.getConnectedFieldId() ?: return@withLock emptyList()
        val cachedTransitions = client.getWorldFields().flatMap { it.fieldTransitions }
        val fields = client.refreshWorldFields()
        val known = (cachedTransitions + fields.flatMap { it.fieldTransitions })
            .distinctBy { it.nodeId }
            .toMutableList()
        val currentField = fields.firstOrNull { it.fieldId == currentFieldId }
            ?: return@withLock emptyList()
        val required = detector.detectRequiredTransitions(
            graph = graph,
            sources = sources,
            sinks = sinks,
            currentField = currentField,
            worldFields = fields,
            existingTransitions = known
        )

        val resolved = mutableListOf<ServerTransition>()

        required.forEach { candidate ->
            val transition = candidate.reusedTransition ?: candidate.closestMatch(known)
            if (transition != null) {
                resolved += transition
                client.connectTransitionToGraph(transition, graph, candidate.roadEnd)
            } else {
                val created = try {
                    client.createTransition(
                        fromFieldId = candidate.fromFieldId,
                        toFieldId = candidate.toFieldId,
                        coordinate = candidate.coordinate,
                        level = candidate.level,
                        biDirectionalWay = true
                    )
                } catch (creationFailure: Throwable) {
                    val refreshedTransitions = client.refreshWorldFields()
                        .flatMap { it.fieldTransitions }
                        .distinctBy { it.nodeId }
                    candidate.closestMatch(refreshedTransitions) ?: throw creationFailure
                }
                known += created
                resolved += created
                client.connectTransitionToGraph(created, graph, candidate.roadEnd)
            }
        }
        resolved
    }

    private fun RequiredTransition.closestMatch(
        existingTransitions: List<ServerTransition>
    ): ServerTransition? = existingTransitions
        .filter(::matches)
        .minByOrNull(::distanceTo)
}
