package service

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
import model.Graph
import utils.Constants

class RoadDetectionController(
    private val service: CameraRoadDetectionService
) {
    private var elapsed = 0.0
    private var updater: CloseableCancellable? = null

    private var isRunning = false          // NEW: periodic mode
    private var isProcessing = false       // snapshot guard

    val running: Boolean get() = isRunning
    val processing: Boolean get() = isProcessing

    private val scope = CoroutineScope(Dispatchers.Default + SupervisorJob())


    fun createStaticLevel(detection: RoadDetection): Graph{
        stop()
        return detection.createRoadDetectionLevelFromImage(Constants.ROAD_DETECTION_DEFAULT_IMAGE_PATH)
    }

    // This function starts the Continuous RoadDetection
    fun start(scene: SContainer, onGraph: (Graph) -> Unit) {
        stop() // ensures single active updater

        isRunning = true
        elapsed = 0.0

        updater = scene.addUpdater { dt ->
            if (!isRunning) return@addUpdater

            elapsed += dt.seconds

            if (elapsed < Constants.detectionInterval|| isProcessing) return@addUpdater

            elapsed = 0.0
            isProcessing = true

            scope.launch {
                try {
                    val graph = withContext(Dispatchers.IO) {
                        service.createGraphFromCameraSnapshot()
                    }
                    onGraph(graph)
                } catch (e: Exception) {
                    println("Detection error: ${e.message}")
                } finally {
                    isProcessing = false
                }
            }
        }
    }

    // This function stops the Continuous RoadDetection
    fun stop() {
        isRunning = false
        isProcessing = false

        updater?.close()
        updater = null

        elapsed = 0.0
        service.close()
        scope.coroutineContext.cancelChildren()
    }
    fun pause(){

    }
}
