package model.modelTest

import RoadDetection.JavaCV.RoadDetection
import RoadDetection.JavaCV.RoadPoint
import kotlin.test.Test
import kotlin.test.assertEquals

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
}
