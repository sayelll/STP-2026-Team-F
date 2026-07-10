package utils

import korlibs.korge.ui.UIButton
import korlibs.korge.ui.clicked
import service.SoundEffects
import service.camera.ProjectionButtonRegistry

fun UIButton.clickedByMouseOrProjection(action: () -> Any?): UIButton {
    return clickedByMouseOrProjection(action, playSound = true)
}

fun UIButton.clickedByMouseOrProjection(
    action: () -> Any?,
    playSound: Boolean
): UIButton {
    val wrappedAction = {
        if (playSound) SoundEffects.playClick()
        action()
    }

    ProjectionButtonRegistry.register(this, wrappedAction)
    clicked { wrappedAction() }
    return this
}
