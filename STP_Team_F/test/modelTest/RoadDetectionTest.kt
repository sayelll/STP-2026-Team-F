package model.modelTest

import service.RoadDetection
import service.RoadPoint
import kotlin.test.Test
import kotlin.test.assertEquals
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
}
