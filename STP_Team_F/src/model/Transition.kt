package model

class Transition(
    x: Double,
    y: Double,
    graph: Graph,
    val isSending: Boolean,
    val fromField: String,
    val toField: String,
    val nodeId: String
) : Point(x, y, 0, graph) {

    val isReceiving: Boolean
        get() = !isSending

    init {
        require(nodeId.isNotBlank()) {
            "Transition nodeId must not be blank."
        }

        require(fromField.isNotBlank()) {
            "Transition fromField must not be blank."
        }

        require(toField.isNotBlank()) {
            "Transition toField must not be blank."
        }

        require(fromField != toField) {
            "A transition must connect two different fields."
        }
    }
}
