package utils

import korlibs.korge.ui.UIButton
import korlibs.korge.ui.clicked
import service.ProjectionButtonRegistry

fun UIButton.clickedByMouseOrProjection(action: () -> Any?): UIButton {
    ProjectionButtonRegistry.register(this, action)
    clicked { action() }
    return this
}
