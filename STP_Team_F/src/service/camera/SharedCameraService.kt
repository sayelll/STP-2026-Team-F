package service.camera

object SharedCameraService {
    val cameraRoadDetectionService = CameraRoadDetectionService(
        detector = RoadDetection(debugEnabled = false)
    )
}
