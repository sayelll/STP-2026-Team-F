package service

import model.Graph
import org.bytedeco.opencv.global.opencv_videoio.CAP_PROP_FRAME_HEIGHT
import org.bytedeco.opencv.global.opencv_videoio.CAP_PROP_FRAME_WIDTH
import org.bytedeco.opencv.opencv_core.Mat
import org.bytedeco.opencv.opencv_videoio.VideoCapture
import utils.Constants
import java.util.Locale

class CameraRoadDetectionService(
    private val detector: RoadDetection = RoadDetection(debugEnabled = false),
    private val cameraIndex: Int = Constants.ROAD_DETECTION_CAMERA_INDEX
) {
    private var capture: VideoCapture? = null

    fun createGraphFromCameraSnapshot(): Graph {
        val totalStart = System.nanoTime()
        debugLog { "[CameraDetection] start cameraIndex=$cameraIndex" }

        val frame = captureFrame()
        debugLog {
            "[CameraDetection] snapshot ready size=${frame.cols()}x${frame.rows()} channels=${frame.channels()}"
        }

        val graphStart = System.nanoTime()
        val graph = detector.createRoadDetectionLevelFromMat(frame)
        debugLog {
            "[CameraDetection] graph detection took ${formatDurationSince(graphStart)} " +
                "points=${graph.getPoints().size} edges=${graph.getEdges().size}"
        }
        debugLog { "[CameraDetection] total took ${formatDurationSince(totalStart)}" }
        return graph
    }

    private fun captureFrame(): Mat {
        val capture = openCapture()

        val frame = Mat()
        val readStart = System.nanoTime()
        val frameRead = capture.read(frame)
        debugLog {
            "[CameraDetection] final frame read=$frameRead empty=${frame.empty()} " +
                "size=${frame.cols()}x${frame.rows()} took ${formatDurationSince(readStart)}"
        }
        if (!frameRead || frame.empty()) {
            throw IllegalStateException("Camera returned an empty frame")
        }

        val cloneStart = System.nanoTime()
        val clonedFrame = frame.clone()
        debugLog { "[CameraDetection] frame clone took ${formatDurationSince(cloneStart)}" }
        return clonedFrame
    }

    private fun openCapture(): VideoCapture {
        val existingCapture = capture
        if (existingCapture != null && existingCapture.isOpened) {
            debugLog { "[CameraDetection] reusing open VideoCapture($cameraIndex)" }
            return existingCapture
        }

        val openStart = System.nanoTime()
        val newCapture = VideoCapture(cameraIndex)
        debugLog {
            "[CameraDetection] VideoCapture($cameraIndex) opened=${newCapture.isOpened} " +
                "in ${formatDurationSince(openStart)}"
        }

        if (!newCapture.isOpened) {
            newCapture.release()
            throw IllegalStateException("Could not open camera with index $cameraIndex")
        }

        capture = newCapture
        configureCapture(newCapture)
        warmUpCapture(newCapture)
        return newCapture
    }

    private fun configureCapture(capture: VideoCapture) {
        val configureStart = System.nanoTime()
        capture.set(CAP_PROP_FRAME_WIDTH, Constants.ROAD_DETECTION_CAMERA_WIDTH)
        capture.set(CAP_PROP_FRAME_HEIGHT, Constants.ROAD_DETECTION_CAMERA_HEIGHT)
        debugLog {
            "[CameraDetection] requested camera size " +
                "${Constants.ROAD_DETECTION_CAMERA_WIDTH.toInt()}x${Constants.ROAD_DETECTION_CAMERA_HEIGHT.toInt()} " +
                "actual=${capture.get(CAP_PROP_FRAME_WIDTH).toInt()}x${capture.get(CAP_PROP_FRAME_HEIGHT).toInt()} " +
                "configure took ${formatDurationSince(configureStart)}"
        }
    }

    private fun warmUpCapture(capture: VideoCapture) {
        val warmupFrame = Mat()
        val warmupStart = System.nanoTime()
        var successfulWarmupReads = 0
        repeat(Constants.ROAD_DETECTION_CAMERA_WARMUP_FRAMES) {
            if (capture.read(warmupFrame) && !warmupFrame.empty()) {
                successfulWarmupReads++
            }
        }
        debugLog {
            "[CameraDetection] warmup frames requested=${Constants.ROAD_DETECTION_CAMERA_WARMUP_FRAMES} " +
                "successful=$successfulWarmupReads took ${formatDurationSince(warmupStart)}"
        }
    }

    fun close() {
        val activeCapture = capture ?: return
        val releaseStart = System.nanoTime()
        activeCapture.release()
        capture = null
        debugLog { "[CameraDetection] camera release took ${formatDurationSince(releaseStart)}" }
    }

    private fun debugLog(message: () -> String) {
        if (Constants.DEBUG_SIMULATION) {
            println(message())
        }
    }

    private fun formatDurationSince(startNanos: Long): String {
        val millis = (System.nanoTime() - startNanos) / 1_000_000.0
        return String.format(Locale.US, "%.1f ms", millis)
    }
}
