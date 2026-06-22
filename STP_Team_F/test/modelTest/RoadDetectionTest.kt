package model.modelTest

import org.bytedeco.opencv.global.opencv_core.CV_8UC1
import org.bytedeco.opencv.global.opencv_core.CV_8UC3
import org.bytedeco.opencv.global.opencv_core.countNonZero
import org.bytedeco.opencv.global.opencv_imgproc.COLOR_GRAY2BGR
import org.bytedeco.opencv.global.opencv_imgproc.LINE_8
import org.bytedeco.opencv.global.opencv_imgproc.cvtColor
import org.bytedeco.opencv.global.opencv_imgproc.line
import org.bytedeco.opencv.opencv_core.Mat
import org.bytedeco.opencv.opencv_core.Point
import org.bytedeco.opencv.opencv_core.Scalar
import org.bytedeco.opencv.opencv_core.Size
import service.CharucoCalibrationService
import service.RoadDetection
import service.RoadPoint
import utils.Constants
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals
import kotlin.test.assertTrue

class RoadDetectionTest {

    @Test
    fun bridgeSegmentGapsAddsBridgeBetweenFacingDeadEnds() {
        val detector = RoadDetection()
        val firstSegment = listOf(RoadPoint(0.0, 0.0), RoadPoint(5.0, 0.0))
        val secondSegment = listOf(RoadPoint(6.0, 0.0), RoadPoint(10.0, 0.0))

        val bridgedSegments = detector.bridgeSegmentGaps(
            segments = listOf(firstSegment, secondSegment),
            maxGapDistance = 1.5
        )

        assertEquals(3, bridgedSegments.size)
        assertEquals(listOf(RoadPoint(5.0, 0.0), RoadPoint(6.0, 0.0)), bridgedSegments.last())
    }

    @Test
    fun bridgeSegmentGapsDoesNotBridgeSidewaysDeadEnds() {
        val detector = RoadDetection()
        val firstSegment = listOf(RoadPoint(0.0, 0.0), RoadPoint(5.0, 0.0))
        val secondSegment = listOf(RoadPoint(5.0, 1.0), RoadPoint(5.0, 5.0))

        val bridgedSegments = detector.bridgeSegmentGaps(
            segments = listOf(firstSegment, secondSegment),
            maxGapDistance = 1.5
        )

        assertEquals(2, bridgedSegments.size)
    }

    @Test
    fun bridgeSegmentGapsDoesNotBridgeDeadEndsBeyondMaxDistance() {
        val detector = RoadDetection()
        val firstSegment = listOf(RoadPoint(0.0, 0.0), RoadPoint(5.0, 0.0))
        val secondSegment = listOf(RoadPoint(9.0, 0.0), RoadPoint(14.0, 0.0))

        val bridgedSegments = detector.bridgeSegmentGaps(
            segments = listOf(firstSegment, secondSegment),
            maxGapDistance = 3.0
        )

        assertEquals(2, bridgedSegments.size)
    }

    @Test
    fun bridgeSegmentGapsUsesEachEndpointOnlyOnce() {
        val detector = RoadDetection()
        val mainSegment = listOf(RoadPoint(0.0, 0.0), RoadPoint(5.0, 0.0))
        val closestSegment = listOf(RoadPoint(6.0, 0.0), RoadPoint(10.0, 0.0))
        val fartherSegment = listOf(RoadPoint(7.0, 0.0), RoadPoint(11.0, 0.0))

        val bridgedSegments = detector.bridgeSegmentGaps(
            segments = listOf(mainSegment, closestSegment, fartherSegment),
            maxGapDistance = 3.0
        )

        assertEquals(4, bridgedSegments.size)
        assertEquals(listOf(RoadPoint(5.0, 0.0), RoadPoint(6.0, 0.0)), bridgedSegments.last())
    }

    @Test
    fun connectElevationTransitionsAddsTransitionBetweenNeighboringLevels() {
        val detector = RoadDetection()
        val levelZeroSegment = listOf(RoadPoint(0.0, 0.0, 0), RoadPoint(5.0, 0.0, 0))
        val levelOneSegment = listOf(RoadPoint(6.0, 0.0, 1), RoadPoint(10.0, 0.0, 1))

        val connectedSegments = detector.connectElevationTransitions(
            segments = listOf(levelZeroSegment, levelOneSegment),
            maxGapDistance = 1.5
        )

        assertEquals(3, connectedSegments.size)
        assertEquals(listOf(RoadPoint(5.0, 0.0, 0), RoadPoint(6.0, 0.0, 1)), connectedSegments.last())
    }

    @Test
    fun connectElevationTransitionsDoesNotConnectSameLevelDeadEnds() {
        val detector = RoadDetection()
        val firstSegment = listOf(RoadPoint(0.0, 0.0, 1), RoadPoint(5.0, 0.0, 1))
        val secondSegment = listOf(RoadPoint(6.0, 0.0, 1), RoadPoint(10.0, 0.0, 1))

        val connectedSegments = detector.connectElevationTransitions(
            segments = listOf(firstSegment, secondSegment),
            maxGapDistance = 1.5
        )

        assertEquals(2, connectedSegments.size)
        assertTrue(connectedSegments.none { segment ->
            segment.map { it.elevation }.toSet().size > 1
        })
    }

    @Test
    fun connectElevationTransitionsDoesNotConnectSkippedLevels() {
        val detector = RoadDetection()
        val levelZeroSegment = listOf(RoadPoint(0.0, 0.0, 0), RoadPoint(5.0, 0.0, 0))
        val levelTwoSegment = listOf(RoadPoint(6.0, 0.0, 2), RoadPoint(10.0, 0.0, 2))

        val connectedSegments = detector.connectElevationTransitions(
            segments = listOf(levelZeroSegment, levelTwoSegment),
            maxGapDistance = 1.5
        )

        assertEquals(2, connectedSegments.size)
    }

    @Test
    fun connectElevationTransitionsDoesNotConnectBeyondMaxDistance() {
        val detector = RoadDetection()
        val levelZeroSegment = listOf(RoadPoint(0.0, 0.0, 0), RoadPoint(5.0, 0.0, 0))
        val levelOneSegment = listOf(RoadPoint(9.0, 0.0, 1), RoadPoint(14.0, 0.0, 1))

        val connectedSegments = detector.connectElevationTransitions(
            segments = listOf(levelZeroSegment, levelOneSegment),
            maxGapDistance = 3.0
        )

        assertEquals(2, connectedSegments.size)
    }

    @Test
    fun sortPolylineStartsAtSmallestXAndFollowsNearestNeighbor() {
        val detector = RoadDetection()
        val unsortedPoints = mutableListOf(
            RoadPoint(10.0, 0.0),
            RoadPoint(0.0, 0.0),
            RoadPoint(6.0, 0.0),
            RoadPoint(3.0, 0.0)
        )

        val sortedPoints = detector.sortPolyline(unsortedPoints)

        assertEquals(
            listOf(
                RoadPoint(0.0, 0.0),
                RoadPoint(3.0, 0.0),
                RoadPoint(6.0, 0.0),
                RoadPoint(10.0, 0.0)
            ),
            sortedPoints
        )
    }

    @Test
    fun extractRoadMaskDetectsOnlyRequestedElevationColor() {
        val detector = RoadDetection()
        val image = Mat(80, 120, CV_8UC3, Scalar(0.0, 0.0, 0.0, 0.0))
        line(image, Point(10, 20), Point(110, 20), Scalar(0.0, 0.0, 255.0, 0.0), 8, LINE_8, 0)
        line(image, Point(10, 40), Point(110, 40), Scalar(0.0, 255.0, 0.0, 0.0), 8, LINE_8, 0)
        line(image, Point(10, 60), Point(110, 60), Scalar(255.0, 0.0, 0.0, 0.0), 8, LINE_8, 0)

        val redMask = detector.extractRoadMask(image, elevation = 0)
        val greenMask = detector.extractRoadMask(image, elevation = 1)
        val blueMask = detector.extractRoadMask(image, elevation = 2)

        assertTrue(countNonZero(redMask) > 0)
        assertTrue(countNonZero(greenMask) > 0)
        assertTrue(countNonZero(blueMask) > 0)
        assertNotEquals(countNonZero(redMask), countNonZero(greenMask) + countNonZero(blueMask))
    }

    @Test
    fun extractRoadMaskRemovesSmallBlueArtifacts() {
        val detector = RoadDetection()
        val image = Mat(100, 120, CV_8UC3, Scalar(0.0, 0.0, 0.0, 0.0))
        line(image, Point(10, 50), Point(110, 50), Scalar(255.0, 0.0, 0.0, 0.0), 8, LINE_8, 0)
        line(image, Point(20, 20), Point(20, 20), Scalar(255.0, 0.0, 0.0, 0.0), 1, LINE_8, 0)

        val blueMask = detector.extractRoadMask(image, elevation = 2)

        assertTrue(countNonZero(blueMask) > 0)
        assertEquals(0, maskValueAt(blueMask, 20, 20))
    }

    @Test
    fun skeletonizeReducesThickLineToThinnerCenterline() {
        val detector = RoadDetection()
        val mask = Mat(80, 100, CV_8UC1, Scalar(0.0, 0.0, 0.0, 0.0))
        line(mask, Point(10, 40), Point(90, 40), Scalar(255.0, 255.0, 255.0, 0.0), 9, LINE_8, 0)

        val skeleton = detector.skeletonize(mask)

        assertTrue(countNonZero(skeleton) > 0)
        assertTrue(countNonZero(skeleton) < countNonZero(mask))
    }

    @Test
    fun detectRoadSegmentsReturnsSegmentsForMultipleElevations() {
        val detector = RoadDetection()
        val image = createCharucoRoadImage()
        line(image, Point(120, 160), Point(780, 160), Scalar(0.0, 0.0, 255.0, 0.0), 12, LINE_8, 0)
        line(image, Point(120, 250), Point(780, 250), Scalar(0.0, 255.0, 0.0, 0.0), 12, LINE_8, 0)
        line(image, Point(120, 340), Point(780, 340), Scalar(255.0, 0.0, 0.0, 0.0), 12, LINE_8, 0)
        CharucoCalibrationService.calibrateFromCameraImage(image)

        val segments = detector.detectRoadSegments(image)
        val elevations = segments.flatten().map { it.elevation }.toSet()

        assertTrue(segments.isNotEmpty())
        assertTrue(0 in elevations)
        assertTrue(1 in elevations)
        assertTrue(2 in elevations)
    }

    @Test
    fun extractTableRequiresCharucoBoard() {
        CharucoCalibrationService.clearCalibration()
        val detector = RoadDetection(debugEnabled = false)
        val result = runCatching {
            detector.createRoadDetectionLevelFromImage("roadExamples/road_with_curves.png")
        }

        assertTrue(result.isFailure)
    }

    private fun createCharucoRoadImage(): Mat {
        val grayBoard = Mat()
        CharucoCalibrationService.createBoard().generateImage(
            Size(Constants.CHARUCO_RECTIFIED_WIDTH_PX, Constants.CHARUCO_RECTIFIED_HEIGHT_PX),
            grayBoard,
            0,
            Constants.CHARUCO_BOARD_IMAGE_BORDER_BITS
        )
        val colorBoard = Mat()
        cvtColor(grayBoard, colorBoard, COLOR_GRAY2BGR)
        return colorBoard
    }

    private fun maskValueAt(mask: Mat, x: Int, y: Int): Int {
        return mask.ptr(y).get(x.toLong()).toInt() and 0xFF
    }
}
