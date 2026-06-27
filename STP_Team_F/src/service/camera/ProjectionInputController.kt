package service.camera

import korlibs.io.lang.CloseableCancellable
import korlibs.korge.view.SContainer
import korlibs.korge.view.addUpdater
import korlibs.time.seconds
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancelChildren
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import utils.Constants

object ProjectionInputController {
    private val scope = CoroutineScope(Dispatchers.Default + SupervisorJob())
    private val cameraService = SharedCameraService.cameraRoadDetectionService

    private var updater: CloseableCancellable? = null
    private var elapsedSinceDetection = 0.0
    private var isProcessing = false
    private var heldButtonId: Int? = null
    private var holdSeconds = 0.0
    private var cooldownSeconds = 0.0
    private var latestMarkerPosition: ProjectionMarkerPosition? = null
    private var latestMarkerAgeSeconds = Double.POSITIVE_INFINITY

    fun start(scene: SContainer) {
        updater?.close()
        elapsedSinceDetection = 0.0
        heldButtonId = null
        holdSeconds = 0.0
        latestMarkerPosition = null
        latestMarkerAgeSeconds = Double.POSITIVE_INFINITY

        updater = scene.addUpdater { dt ->
            val deltaSeconds = dt.seconds
            cooldownSeconds = (cooldownSeconds - deltaSeconds).coerceAtLeast(0.0)
            latestMarkerAgeSeconds += deltaSeconds
            elapsedSinceDetection += deltaSeconds

            if (elapsedSinceDetection >= Constants.PROJECTION_CONTROL_DETECTION_INTERVAL_SECONDS && !isProcessing) {
                elapsedSinceDetection = 0.0
                requestMarkerPosition()
            }

            updateHeldButton(deltaSeconds)
        }
    }

    fun stop() {
        updater?.close()
        updater = null
        isProcessing = false
        scope.coroutineContext.cancelChildren()
    }

    private fun requestMarkerPosition() {
        isProcessing = true
        scope.launch {
            val position = runCatching {
                withContext(Dispatchers.IO) {
                    ProjectionMarkerDetectionService.detectScreenPosition(cameraService.captureCameraFrame())
                }
            }.getOrNull()

            latestMarkerPosition = position
            latestMarkerAgeSeconds = 0.0
            isProcessing = false
        }
    }

    private fun updateHeldButton(deltaSeconds: Double) {
        if (cooldownSeconds > 0.0 || latestMarkerAgeSeconds > Constants.PROJECTION_CONTROL_MARKER_STALE_SECONDS) {
            resetHold()
            return
        }

        val position = latestMarkerPosition ?: run {
            resetHold()
            return
        }

        val button = ProjectionButtonRegistry.buttonAt(position.x, position.y) ?: run {
            resetHold()
            return
        }

        if (heldButtonId != button.id) {
            heldButtonId = button.id
            holdSeconds = 0.0
            return
        }

        holdSeconds += deltaSeconds
        if (holdSeconds >= Constants.PROJECTION_CONTROL_HOLD_SECONDS) {
            cooldownSeconds = Constants.PROJECTION_CONTROL_AFTER_PRESS_COOLDOWN_SECONDS
            resetHold()
            button.action()
        }
    }

    private fun resetHold() {
        heldButtonId = null
        holdSeconds = 0.0
    }
}
