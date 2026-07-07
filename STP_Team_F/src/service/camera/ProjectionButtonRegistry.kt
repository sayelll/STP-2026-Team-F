package service.camera

import korlibs.korge.view.View
import utils.Constants

data class ProjectionButton(
    val id: Int,
    val view: View,
    val action: () -> Any?
)

object ProjectionButtonRegistry {
    private val buttons = mutableListOf<ProjectionButton>()
    private var nextId = 1

    fun clear() {
        buttons.clear()
        nextId = 1
    }

    fun register(view: View, action: () -> Any?) {
        buttons += ProjectionButton(nextId++, view, action)
    }

    fun buttonAt(x: Double, y: Double): ProjectionButton? {
        return buttons.asReversed().firstOrNull { button ->
            button.view.isVisibleInTree() && button.view.getGlobalBounds().let { bounds ->
                val buffer = Constants.PROJECTION_BUTTON_HIT_BUFFER_PX
                x >= bounds.x - buffer &&
                    x <= bounds.x + bounds.width + buffer &&
                    y >= bounds.y - buffer &&
                    y <= bounds.y + bounds.height + buffer
            }
        }
    }

    private fun View.isVisibleInTree(): Boolean {
        var current: View? = this
        while (current != null) {
            if (!current.visible) return false
            current = current.parent
        }
        return true
    }
}
