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

class RoadDetectionController(
    private val service: CameraRoadDetectionService
) {
    private var elapsed = 0.0
    private var updater: CloseableCancellable? = null
    private var detectionIsRunning = false
    private val scope = CoroutineScope(Dispatchers.Default + SupervisorJob())

    fun start(scene: SContainer, onGraph: (Graph) -> Unit) {
        stop()
        updater = scene.addUpdater { dt ->
            elapsed += dt.seconds

            if (elapsed >= 5.0 && !detectionIsRunning) {
                elapsed = 0.0
                detectionIsRunning = true

                scope.launch {
                    try {
                        val graph = withContext(Dispatchers.IO){
                            service.createGraphFromCameraSnapshot()
                        }

                        onGraph(graph)
                    }catch(e: Exception){
                        println("Detection error: ${e.message}")
                    }finally {
                        detectionIsRunning=false
                    }

                }
            }
        }
    }

    fun stop() {
        updater?.close()
        updater = null
        elapsed = 0.0
        service.close()
        scope.coroutineContext.cancelChildren()
    }
}
