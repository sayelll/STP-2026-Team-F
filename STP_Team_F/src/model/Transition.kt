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

}
