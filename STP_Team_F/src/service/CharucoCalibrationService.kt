package service

import org.bytedeco.opencv.global.opencv_imgproc.getPerspectiveTransform
import org.bytedeco.opencv.global.opencv_imgproc.warpPerspective
import org.bytedeco.opencv.global.opencv_imgcodecs.imwrite
import org.bytedeco.opencv.global.opencv_objdetect.drawDetectedCornersCharuco
import org.bytedeco.opencv.global.opencv_objdetect.DICT_4X4_50
import org.bytedeco.opencv.global.opencv_objdetect.getPredefinedDictionary
import org.bytedeco.opencv.global.opencv_core.CV_64FC1
import org.bytedeco.opencv.opencv_core.Mat
import org.bytedeco.opencv.opencv_core.Point2f
import org.bytedeco.opencv.opencv_core.Scalar
import org.bytedeco.opencv.opencv_core.Size
import org.bytedeco.opencv.opencv_objdetect.CharucoBoard
import org.bytedeco.opencv.opencv_objdetect.CharucoDetector
import utils.Constants
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.Paths

data class CharucoCalibrationResult(
    val detectedCorners: Int,
    val missingCornerIds: List<Int>
) {
    val success: Boolean get() = missingCornerIds.isEmpty()
}

private data class CharucoImagePoint(val id: Int, val x: Float, val y: Float)

object CharucoCalibrationService {
    private val dictionary = getPredefinedDictionary(DICT_4X4_50)
    private var calibrationTransform: Mat? = null

    fun createBoard(): CharucoBoard {
        return CharucoBoard(
            Size(Constants.CHARUCO_SQUARES_X, Constants.CHARUCO_SQUARES_Y),
            Constants.CHARUCO_SQUARE_LENGTH_CM.toFloat(),
            Constants.CHARUCO_MARKER_LENGTH_CM.toFloat(),
            dictionary
        )
    }

    fun hasCalibration(): Boolean = calibrationTransform != null || loadDefaultCalibration() != null

    fun clearCalibration() {
        calibrationTransform = null
        Files.deleteIfExists(defaultCalibrationPath())
    }

    fun writeProjectionBoard(): Path {
        return writeBoardImage(
            fileName = "charuco-projection.png",
            width = Constants.CHARUCO_PROJECTION_WIDTH,
            height = Constants.CHARUCO_PROJECTION_HEIGHT,
            margin = Constants.CHARUCO_PROJECTION_MARGIN
        )
    }

    fun writePrintableBoard(): Path {
        return writeBoardImage(
            fileName = "charuco-board.png",
            width = Constants.CHARUCO_BOARD_IMAGE_WIDTH,
            height = Constants.CHARUCO_BOARD_IMAGE_HEIGHT,
            margin = Constants.CHARUCO_BOARD_IMAGE_MARGIN
        )
    }

    private fun writeBoardImage(fileName: String, width: Int, height: Int, margin: Int): Path {
        val outputDir = Paths.get(System.getProperty("user.dir"), "resources/charuco")
        Files.createDirectories(outputDir)

        val outputPath = outputDir.resolve(fileName)
        val boardImage = Mat()
        createBoard().generateImage(
            Size(width, height),
            boardImage,
            margin,
            Constants.CHARUCO_BOARD_IMAGE_BORDER_BITS
        )
        imwrite(outputPath.toString(), boardImage)
        return outputPath.toAbsolutePath()
    }

    fun calibrateFromCameraImage(image: Mat): CharucoCalibrationResult {
        if (image.empty()) {
            throw IllegalArgumentException("Camera calibration image is empty")
        }

        val charucoCorners = Mat()
        val charucoIds = Mat()
        CharucoDetector(createBoard()).detectBoard(image, charucoCorners, charucoIds)

        val pointsById = readCharucoImagePoints(charucoCorners, charucoIds).associateBy { it.id }
        val requiredIds = requiredOuterCornerIds()
        val missingIds = requiredIds.filter { it !in pointsById }
        if (missingIds.isNotEmpty()) {
            return CharucoCalibrationResult(pointsById.size, missingIds)
        }

        calibrationTransform = createPerspectiveTransform(pointsById)
        saveDefaultCalibration(calibrationTransform!!)
        return CharucoCalibrationResult(pointsById.size, emptyList())
    }

    fun drawDetectedCalibrationCorners(image: Mat): Mat {
        val charucoCorners = Mat()
        val charucoIds = Mat()
        CharucoDetector(createBoard()).detectBoard(image, charucoCorners, charucoIds)

        val debugImage = image.clone()
        if (!charucoCorners.empty() && !charucoIds.empty()) {
            drawDetectedCornersCharuco(debugImage, charucoCorners, charucoIds, Scalar(0.0, 255.0, 0.0, 0.0))
        }
        return debugImage
    }

    fun rectifyTable(image: Mat): Mat {
        val transform = calibrationTransform
            ?: loadDefaultCalibration()
            ?: throw IllegalStateException("ChArUco calibration missing. Run calibration from settings first.")
        val tableImage = Mat()
        warpPerspective(
            image,
            tableImage,
            transform,
            Size(Constants.CHARUCO_RECTIFIED_WIDTH_PX, Constants.CHARUCO_RECTIFIED_HEIGHT_PX)
        )
        return tableImage
    }

    fun transformCameraPointToRectifiedTable(x: Double, y: Double): Pair<Double, Double> {
        val transform = calibrationTransform
            ?: loadDefaultCalibration()
            ?: throw IllegalStateException("ChArUco calibration missing. Run calibration from settings first.")

        return applyPerspectiveTransform(transform, x, y)
    }

    fun transformCameraPointToScreen(x: Double, y: Double): Pair<Double, Double> {
        val rectifiedPoint = transformCameraPointToRectifiedTable(x, y)
        return Pair(
            rectifiedPoint.first * Constants.CHARUCO_PROJECTION_WIDTH / Constants.CHARUCO_RECTIFIED_WIDTH_PX,
            rectifiedPoint.second * Constants.CHARUCO_PROJECTION_HEIGHT / Constants.CHARUCO_RECTIFIED_HEIGHT_PX
        )
    }

    private fun createPerspectiveTransform(pointsById: Map<Int, CharucoImagePoint>): Mat {
        val innerCornersX = Constants.CHARUCO_SQUARES_X - 1
        val innerCornersY = Constants.CHARUCO_SQUARES_Y - 1
        val topLeftId = 0
        val topRightId = innerCornersX - 1
        val bottomLeftId = (innerCornersY - 1) * innerCornersX
        val bottomRightId = bottomLeftId + innerCornersX - 1

        val sourcePoints = Point2f(4)
        putPoint(sourcePoints, 0, pointsById.getValue(topLeftId))
        putPoint(sourcePoints, 1, pointsById.getValue(topRightId))
        putPoint(sourcePoints, 2, pointsById.getValue(bottomLeftId))
        putPoint(sourcePoints, 3, pointsById.getValue(bottomRightId))

        val innerBoardPoints = Point2f(4)
        putPoint(innerBoardPoints, 0, 1.0f, 1.0f)
        putPoint(innerBoardPoints, 1, (Constants.CHARUCO_SQUARES_X - 1).toFloat(), 1.0f)
        putPoint(innerBoardPoints, 2, 1.0f, (Constants.CHARUCO_SQUARES_Y - 1).toFloat())
        putPoint(
            innerBoardPoints,
            3,
            (Constants.CHARUCO_SQUARES_X - 1).toFloat(),
            (Constants.CHARUCO_SQUARES_Y - 1).toFloat()
        )

        val boardToImage = getPerspectiveTransform(innerBoardPoints.position(0), sourcePoints.position(0))
        val projectionBounds = projectionBoundsInBoardUnits()
        val outerSourcePoints = Point2f(4)
        putPoint(outerSourcePoints, 0, projectBoardPoint(boardToImage, projectionBounds.left, projectionBounds.top))
        putPoint(outerSourcePoints, 1, projectBoardPoint(boardToImage, projectionBounds.right, projectionBounds.top))
        putPoint(outerSourcePoints, 2, projectBoardPoint(boardToImage, projectionBounds.left, projectionBounds.bottom))
        putPoint(
            outerSourcePoints,
            3,
            projectBoardPoint(
                boardToImage,
                projectionBounds.right,
                projectionBounds.bottom
            )
        )

        val destinationPoints = Point2f(4)
        putPoint(destinationPoints, 0, 0.0f, 0.0f)
        putPoint(destinationPoints, 1, Constants.CHARUCO_RECTIFIED_WIDTH_PX.toFloat(), 0.0f)
        putPoint(destinationPoints, 2, 0.0f, Constants.CHARUCO_RECTIFIED_HEIGHT_PX.toFloat())
        putPoint(destinationPoints, 3, Constants.CHARUCO_RECTIFIED_WIDTH_PX.toFloat(), Constants.CHARUCO_RECTIFIED_HEIGHT_PX.toFloat())

        return getPerspectiveTransform(outerSourcePoints.position(0), destinationPoints.position(0))
    }

    private fun defaultCalibrationPath(): Path {
        return Paths.get(System.getProperty("user.dir"), "resources/charuco/default-calibration-transform.txt")
    }

    private fun saveDefaultCalibration(transform: Mat) {
        val path = defaultCalibrationPath()
        Files.createDirectories(path.parent)
        Files.writeString(path, readTransformValues(transform).joinToString(System.lineSeparator()))
    }

    private fun loadDefaultCalibration(): Mat? {
        val path = defaultCalibrationPath()
        if (!Files.isRegularFile(path)) return null

        val values = Files.readString(path)
            .lineSequence()
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .map { it.toDouble() }
            .toList()
        if (values.size != 9) return null

        val transform = Mat(3, 3, CV_64FC1)
        for (row in 0 until 3) {
            val rowPtr = transform.ptr(row)
            for (col in 0 until 3) {
                rowPtr.putDouble((col * java.lang.Double.BYTES).toLong(), values[row * 3 + col])
            }
        }

        calibrationTransform = transform
        return transform
    }

    private fun readTransformValues(transform: Mat): List<Double> {
        val values = mutableListOf<Double>()
        for (row in 0 until 3) {
            val rowPtr = transform.ptr(row)
            for (col in 0 until 3) {
                values.add(rowPtr.getDouble((col * java.lang.Double.BYTES).toLong()))
            }
        }
        return values
    }

    private data class BoardBounds(val left: Double, val top: Double, val right: Double, val bottom: Double)

    private fun projectionBoundsInBoardUnits(): BoardBounds {
        val availableWidth = Constants.CHARUCO_PROJECTION_WIDTH - 2.0 * Constants.CHARUCO_PROJECTION_MARGIN
        val availableHeight = Constants.CHARUCO_PROJECTION_HEIGHT - 2.0 * Constants.CHARUCO_PROJECTION_MARGIN
        val squarePixels = minOf(
            availableWidth / Constants.CHARUCO_SQUARES_X,
            availableHeight / Constants.CHARUCO_SQUARES_Y
        )

        val boardWidth = squarePixels * Constants.CHARUCO_SQUARES_X
        val boardHeight = squarePixels * Constants.CHARUCO_SQUARES_Y
        val marginX = (Constants.CHARUCO_PROJECTION_WIDTH - boardWidth) / 2.0
        val marginY = (Constants.CHARUCO_PROJECTION_HEIGHT - boardHeight) / 2.0

        return BoardBounds(
            left = -marginX / squarePixels,
            top = -marginY / squarePixels,
            right = Constants.CHARUCO_SQUARES_X + marginX / squarePixels,
            bottom = Constants.CHARUCO_SQUARES_Y + marginY / squarePixels
        )
    }

    private fun projectBoardPoint(transform: Mat, x: Double, y: Double): Pair<Float, Float> {
        val point = applyPerspectiveTransform(transform, x, y)
        return Pair(point.first.toFloat(), point.second.toFloat())
    }

    private fun applyPerspectiveTransform(transform: Mat, x: Double, y: Double): Pair<Double, Double> {
        val h00 = transform.ptr(0).getDouble(0)
        val h01 = transform.ptr(0).getDouble(8)
        val h02 = transform.ptr(0).getDouble(16)
        val h10 = transform.ptr(1).getDouble(0)
        val h11 = transform.ptr(1).getDouble(8)
        val h12 = transform.ptr(1).getDouble(16)
        val h20 = transform.ptr(2).getDouble(0)
        val h21 = transform.ptr(2).getDouble(8)
        val h22 = transform.ptr(2).getDouble(16)

        val denominator = h20 * x + h21 * y + h22
        val projectedX = (h00 * x + h01 * y + h02) / denominator
        val projectedY = (h10 * x + h11 * y + h12) / denominator
        return Pair(projectedX, projectedY)
    }

    private fun requiredOuterCornerIds(): List<Int> {
        val innerCornersX = Constants.CHARUCO_SQUARES_X - 1
        val innerCornersY = Constants.CHARUCO_SQUARES_Y - 1
        val topLeftId = 0
        val topRightId = innerCornersX - 1
        val bottomLeftId = (innerCornersY - 1) * innerCornersX
        val bottomRightId = bottomLeftId + innerCornersX - 1
        return listOf(topLeftId, topRightId, bottomLeftId, bottomRightId)
    }

    private fun readCharucoImagePoints(charucoCorners: Mat, charucoIds: Mat): List<CharucoImagePoint> {
        if (charucoCorners.empty() || charucoIds.empty()) return emptyList()

        val points = mutableListOf<CharucoImagePoint>()
        for (row in 0 until minOf(charucoCorners.rows(), charucoIds.rows())) {
            val cornerPtr = charucoCorners.ptr(row)
            val idPtr = charucoIds.ptr(row)
            points.add(CharucoImagePoint(idPtr.getInt(0), cornerPtr.getFloat(0), cornerPtr.getFloat(4)))
        }
        return points
    }

    private fun putPoint(points: Point2f, index: Int, point: CharucoImagePoint) {
        putPoint(points, index, point.x, point.y)
    }

    private fun putPoint(points: Point2f, index: Int, point: Pair<Float, Float>) {
        putPoint(points, index, point.first, point.second)
    }

    private fun putPoint(points: Point2f, index: Int, x: Float, y: Float) {
        points.position(index.toLong()).x(x).y(y)
        points.position(0)
    }
}
