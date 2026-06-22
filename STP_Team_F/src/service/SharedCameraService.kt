package service

object SharedCameraService {
    val cameraRoadDetectionService = CameraRoadDetectionService(
        detector = RoadDetection(debugEnabled = false)
    )
}
