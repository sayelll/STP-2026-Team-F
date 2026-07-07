package service.server

import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import model.Graph
import model.Sink
import model.Source
import service.camera.RequiredTransition
import service.camera.TransitionDetector
import utils.Constants.DEBUG_SIMULATION

/** Reconciles the transitions required by a detected graph with the server state. */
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
        val fields = client.refreshWorldFields()
        val existingTransitions = fields
            .flatMap { it.fieldTransitions }
            .distinctBy { it.nodeId }
            .filter { it.fromFieldId == currentFieldId || it.toFieldId == currentFieldId }
        val currentField = fields.firstOrNull { it.fieldId == currentFieldId }
            ?: return@withLock emptyList()
        val required = detector.detectRequiredTransitions(
            graph = graph,
            sources = sources,
            sinks = sinks,
            currentField = currentField,
            worldFields = fields
        )

        val matches = matchOneToOne(required, existingTransitions)
        val reusedNodeIds = matches.values.mapTo(mutableSetOf()) { it.nodeId }
        val removedTransitions = existingTransitions.filterNot { it.nodeId in reusedNodeIds }
        existingTransitions
            .filterNot { it.nodeId in reusedNodeIds }
            .forEach { client.deleteTransition(it.nodeId, fieldId = currentFieldId) }

        val resolved = mutableListOf<ServerTransition>()
        val addedTransitions = mutableListOf<ServerTransition>()
        required.forEach { candidate ->
            val transition = matches[candidate]
            if (transition != null) {
                resolved += transition
                client.connectTransitionToGraph(transition, graph, candidate.roadEnd)
            } else {
                var createdTransition = false
                val created = try {
                    val newTransition = client.createTransition(
                        fromFieldId = candidate.fromFieldId,
                        toFieldId = candidate.toFieldId,
                        coordinate = candidate.coordinate,
                        level = candidate.level,
                        biDirectionalWay = true
                    )
                    createdTransition = true
                    newTransition
                } catch (creationFailure: Throwable) {
                    val refreshedTransitions = client.refreshWorldFields()
                        .flatMap { it.fieldTransitions }
                        .distinctBy { it.nodeId }
                    candidate.closestMatch(refreshedTransitions) ?: throw creationFailure
                }
                if (createdTransition) {
                    addedTransitions += created
                }
                resolved += created
                client.connectTransitionToGraph(created, graph, candidate.roadEnd)
            }
        }
        if (DEBUG_SIMULATION) {
            println(buildString {
                appendLine("Transition redetection for field $currentFieldId")
                appendTransitionSection("Current transitions", resolved, currentFieldId)
                appendTransitionSection("Added transitions", addedTransitions, currentFieldId)
                appendTransitionSection("Removed transitions", removedTransitions, currentFieldId)
            })
        }
        resolved
    }

    /**
     * Assigns every existing transition at most once. Considering closest pairs first
     * prevents two nearby road ends from accidentally reusing the same server node.
     */
    private fun matchOneToOne(
        required: List<RequiredTransition>,
        existing: List<ServerTransition>
    ): Map<RequiredTransition, ServerTransition> {
        val candidates = required.flatMap { requiredTransition ->
            existing
                .filter(requiredTransition::matches)
                .map { existingTransition ->
                    Triple(
                        requiredTransition.distanceTo(existingTransition),
                        requiredTransition,
                        existingTransition
                    )
                }
        }.sortedBy { it.first }

        val matchedRequired = mutableSetOf<RequiredTransition>()
        val matchedExistingIds = mutableSetOf<String>()
        val matches = mutableMapOf<RequiredTransition, ServerTransition>()
        candidates.forEach { (_, requiredTransition, existingTransition) ->
            if (requiredTransition !in matchedRequired && existingTransition.nodeId !in matchedExistingIds) {
                matches[requiredTransition] = existingTransition
                matchedRequired += requiredTransition
                matchedExistingIds += existingTransition.nodeId
            }
        }
        return matches
    }

    private fun RequiredTransition.closestMatch(
        existingTransitions: List<ServerTransition>
    ): ServerTransition? = existingTransitions
        .filter(::matches)
        .minByOrNull(::distanceTo)

    private fun StringBuilder.appendTransitionSection(
        title: String,
        transitions: List<ServerTransition>,
        currentFieldId: String
    ) {
        appendLine("$title (${transitions.size}):")
        if (transitions.isEmpty()) {
            appendLine("  (none)")
            return
        }
        transitions.forEach { transition ->
            appendLine("  - ${transition.describeForDebug(currentFieldId)}")
        }
    }

    private fun ServerTransition.describeForDebug(currentFieldId: String): String {
        val incoming = toFieldId == currentFieldId
        val otherFieldId = if (incoming) fromFieldId else toFieldId
        return buildString {
            append("nodeId=").append(nodeId)
            append(", coordinate=(").append(coordinate.x).append(", ").append(coordinate.y).append(")")
            append(", incoming=").append(incoming)
            append(", otherFieldId=").append(otherFieldId)
            append(", fromFieldId=").append(fromFieldId)
            append(", toFieldId=").append(toFieldId)
            append(", biDirectionalWay=").append(biDirectionalWay)
            append(", level=").append(level)
        }
    }
}
