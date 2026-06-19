package service

import model.Edge
import model.Graph
import model.Point
import org.bytedeco.opencv.global.opencv_core.*
import org.bytedeco.opencv.global.opencv_imgcodecs.IMREAD_COLOR
import org.bytedeco.opencv.global.opencv_imgcodecs.imwrite
import org.bytedeco.opencv.global.opencv_imgproc.*
import org.bytedeco.opencv.global.opencv_highgui.*
import org.bytedeco.opencv.global.opencv_imgcodecs.imread
import org.bytedeco.opencv.global.opencv_imgcodecs.imdecode
import org.bytedeco.opencv.opencv_core.*
import org.bytedeco.opencv.global.opencv_ximgproc.THINNING_ZHANGSUEN
import org.bytedeco.opencv.global.opencv_ximgproc.thinning
import utils.Constants
import java.nio.file.Files
import java.nio.file.Paths
import java.util.Locale
import kotlin.math.abs
import kotlin.math.PI
import kotlin.math.acos
import kotlin.math.cos
import kotlin.math.sqrt

data class RoadPoint(val x: Double, val y: Double, val elevation: Int = 0)

// Represents one active pixel in the one-pixel-wide skeleton image.
// The coordinates are still image-space pixel coordinates, not real-world centimeters.
private data class SkeletonPixel(val x: Int, val y: Int)
private data class RoadEndpoint(
    val segmentIndex: Int,
    val isStart: Boolean,
    val point: RoadPoint,
    val directionX: Double,
    val directionY: Double
)
private data class GapCandidate(
    val first: RoadEndpoint,
    val second: RoadEndpoint,
    val score: Double
)
private data class RoadColorRange(
    val lower: Scalar,
    val upper: Scalar
)

class RoadDetection(
    private val debugEnabled: Boolean = true
) {
    private var highGuiAvailable = true
    private val debugOutputDir = Paths.get(System.getProperty("user.dir"), "resources/road-detection-debug")

    private fun formatDurationSince(startNanos: Long): String {
        val millis = (System.nanoTime() - startNanos) / 1_000_000.0
        return String.format(Locale.US, "%.1f ms", millis)
    }

    private fun debugLog(message: () -> String) {
        if (Constants.DEBUG_SIMULATION) {
            println(message())
        }
    }

    /*
    fun addGaussianNoise(source: Mat, sigma: Double): Mat {
        // Select a signed image type so Gaussian noise can be added without clipping intermediate values.
        val signedImageType = when (source.channels()) {
            1 -> CV_16SC1
            3 -> CV_16SC3
            4 -> CV_16SC4
            else -> throw IllegalArgumentException("Unsupported channel count: ${source.channels()}")
        }

        val signedSourceImage = Mat()
        source.convertTo(signedSourceImage, signedImageType)

        val noiseImage = Mat(source.size(), signedImageType)
        val meanValues = Mat(1, source.channels(), CV_64FC1, Scalar(0.0, 0.0, 0.0, 0.0))
        val standardDeviations = Mat(1, source.channels(), CV_64FC1, Scalar(sigma, sigma, sigma, sigma))
        randn(noiseImage, meanValues, standardDeviations)

        val signedNoisyImage = Mat()
        add(signedSourceImage, noiseImage, signedNoisyImage)

        val noisyImage = Mat()
        signedNoisyImage.convertTo(noisyImage, source.type())
        return noisyImage
    }

     */

    /**
     * Shows or stores one intermediate image from the road-detection pipeline.
     *
     * Arguments:
     * - windowName: Human-readable name of the processing step. It is used as an OpenCV window title
     *   and also converted into the output file name.
     * - image: OpenCV matrix that should be visualized.
     *
     * Returns:
     * - Nothing.
     *
     * Behavior:
     * - Tries to display the image with OpenCV HighGUI when this is safe.
     * - Skips HighGUI on Korge/AWT/Java2D render threads because imshow can crash the app there.
     * - Falls back to saving the image as a PNG in road-detection-debug/ and logs the absolute path.
     */
    private fun showProcessingStep(windowName: String, image: Mat) {
        if (!debugEnabled) return

        val threadName = Thread.currentThread().name
        val isKorgeRenderThread = threadName.contains("Java2D") || threadName.contains("AWT")

        // HighGUI is useful during standalone debugging, but unsafe inside the Korge render loop.
        // Once it fails, the method permanently switches to file output for this detector instance.
        if (highGuiAvailable && !isKorgeRenderThread) {
            try {
                imshow(windowName, image)
                waitKey(1)
                return
            } catch (_: RuntimeException) {
                highGuiAvailable = false
            }
        }

        Files.createDirectories(debugOutputDir)
        val fileName = windowName
            .lowercase()
            .replace(Regex("[^a-z0-9]+"), "-")
            .trim('-') + ".png"
        val outputPath = debugOutputDir.resolve(fileName)
        imwrite(outputPath.toString(), image)
        debugLog { "Road detection debug image saved: ${outputPath.toAbsolutePath()}" }
    }

    fun findLargestContourIndex(contours: MatVector): Int {
        // Track the contour with the largest area so the main object can be processed next.
        var largestContourIndex = -1
        var largestContourArea = 0.0

        for (contourIndex in 0 until contours.size().toInt()) {
            val contour = contours[contourIndex.toLong()]
            val currentContourArea = contourArea(contour)
            if (currentContourArea > largestContourArea) {
                largestContourArea = currentContourArea
                largestContourIndex = contourIndex
            }
        }

        return largestContourIndex
    }

    /**
     * Computes one crop rectangle that covers the full simulation table.
     *
     * Arguments:
     * - contours: Contours found in the binary table-mask image.
     * - imageWidth: Width of the source image in pixels.
     * - imageHeight: Height of the source image in pixels.
     *
     * Returns:
     * - A Rect in source-image pixel coordinates that should contain the whole table.
     *
     * Behavior:
     * - Ignores tiny contours that are likely noise.
     * - Combines the bounding boxes of all large table parts instead of using only the largest contour.
     * - This is necessary because dark/red roads can split the white table area into multiple contours.
     * - Falls back to the largest contour if no contour passes the area filter.
     */
    private fun findTableBoundingRect(contours: MatVector, imageWidth: Int, imageHeight: Int): Rect {
        val minimumTablePartArea = imageWidth * imageHeight * Constants.ROAD_DETECTION_MIN_TABLE_PART_AREA_RATIO
        var minX = imageWidth
        var minY = imageHeight
        var maxX = 0
        var maxY = 0
        var foundTablePart = false

        // Merge all sufficiently large white regions into one rectangle. This keeps both halves of the
        // table when a road line divides the thresholded table mask.
        for (contourIndex in 0 until contours.size().toInt()) {
            val contour = contours[contourIndex.toLong()]
            if (contourArea(contour) < minimumTablePartArea) continue

            val rect = boundingRect(contour)
            minX = minOf(minX, rect.x())
            minY = minOf(minY, rect.y())
            maxX = maxOf(maxX, rect.x() + rect.width())
            maxY = maxOf(maxY, rect.y() + rect.height())
            foundTablePart = true
        }

        // The fallback keeps older single-contour behavior for images where the area filter is too strict.
        if (!foundTablePart) {
            val largestContourIndex = findLargestContourIndex(contours)
            if (largestContourIndex < 0) {
                throw IllegalStateException("No table contour found")
            }
            return boundingRect(contours[largestContourIndex.toLong()])
        }

        val paddingX = (imageWidth * Constants.ROAD_DETECTION_TABLE_PADDING_RATIO).toInt()
        val paddingY = (imageHeight * Constants.ROAD_DETECTION_TABLE_PADDING_RATIO).toInt()
        val x = (minX - paddingX).coerceAtLeast(0)
        val y = (minY - paddingY).coerceAtLeast(0)
        val right = (maxX + paddingX).coerceAtMost(imageWidth)
        val bottom = (maxY + paddingY).coerceAtMost(imageHeight)

        return Rect(x, y, right - x, bottom - y)
    }

    // Sorts the polyline points so that they form a continuous ordered path.
    // Starts with the point with the smallest X value, then repeatedly selects
    // the nearest remaining point (nearest‑neighbor heuristic).
    fun sortPolyline(points: MutableList<RoadPoint>): List<RoadPoint> {
        val sorted = mutableListOf<RoadPoint>()

        // 1. Starting point = smallest X-value
        var current = points.minBy { it.x }
        sorted.add(current)
        points.remove(current)

        // 2. Always find the next point
        while (points.isNotEmpty()) {
            val next = points.minBy { p ->
                val dx = p.x - current.x
                val dy = p.y - current.y
                dx * dx + dy * dy
            }
            sorted.add(next)
            points.remove(next)
            current = next
        }

        return sorted
    }

    // Extracts the simulation table from the full image.
    // Steps follow the official guideline:
    // 1. Convert to grayscale because the table is best detected via luminance.
    // 2. Apply Gaussian blur to remove noise and close small gaps caused by colored roads.
    // 3. Apply threshold to obtain a binary image (table = white, background = black).
    // 4. Apply morphological closing to fill remaining holes in the table region.
    // 5. Detect all relevant table contours and combine their bounding boxes.
    // 6. Crop the ORIGINAL color image to the detected table rectangle.
    fun extractTable(image: Mat): Triple<Mat, Double, Double> {
        // Read the image into an OpenCV matrix.
        val sourceImage: Mat = image

        // Stop if the image could not be found or read.
        if (sourceImage.empty()) {
            throw IllegalArgumentException("Image not found: $image or Input image is empty")
        }
        showProcessingStep("01 Original Image", sourceImage)

        // 1.
        // Grayscale
        val gray = Mat()
        cvtColor(sourceImage, gray, COLOR_BGR2GRAY)
        showProcessingStep("02 Gray Image", gray)

        // 2.
        // Smooth: blur to reduce image noise and details
        val blurredImage = Mat()
        GaussianBlur(
            gray,
            blurredImage,
            Size(Constants.ROAD_DETECTION_TABLE_BLUR_KERNEL_SIZE, Constants.ROAD_DETECTION_TABLE_BLUR_KERNEL_SIZE),
            0.0
        )
        showProcessingStep("03 Blurred Image", blurredImage)

        // Calculate the average brightness of the blurred grayscale image and use a lower
        // threshold for dark images.
        val meanBrightness = mean(blurredImage).get(0)
        val tableThreshold = if (meanBrightness < Constants.ROAD_DETECTION_DARK_IMAGE_BRIGHTNESS_LIMIT) {
            Constants.ROAD_DETECTION_TABLE_THRESHOLD_DARK
        } else {
            Constants.ROAD_DETECTION_TABLE_THRESHOLD
        }
        debugLog {
            "[RoadDetection] mean brightness=${String.format(Locale.US, "%.1f", meanBrightness)} " +
                "table threshold=$tableThreshold"
        }

        // Threshold to create binary image
        val binaryImage = Mat()
        threshold(
            blurredImage,
            binaryImage,
            tableThreshold,
            Constants.ROAD_DETECTION_BINARY_MAX_VALUE,
            THRESH_BINARY
        )
        showProcessingStep("04 Binary Image", binaryImage)

        // Closing to fill holes in the table region
        val kernel = getStructuringElement(
            MORPH_RECT,
            Size(Constants.ROAD_DETECTION_TABLE_CLOSE_KERNEL_SIZE, Constants.ROAD_DETECTION_TABLE_CLOSE_KERNEL_SIZE)
        )
        val closedImage = Mat()
        morphologyEx(binaryImage, closedImage, MORPH_CLOSE, kernel)
        showProcessingStep("05 Closed Image", closedImage)

        // 3.
        // Find relevant table contours and combine their bounds. The road can split the white table
        // into multiple contours, so using only the largest contour would crop away other table parts.
        val contourDetectionImage = closedImage.clone()
        val tableContours = MatVector()
        findContours(contourDetectionImage, tableContours, RETR_EXTERNAL, CHAIN_APPROX_SIMPLE)

        // 4.
        // Crop original image to table region
        val tableRect = findTableBoundingRect(tableContours, sourceImage.cols(), sourceImage.rows())
        //a cropped section from sourceImage.
        val tableImage = Mat(sourceImage, tableRect).clone()
        showProcessingStep("06 Extracted Table", tableImage)

        // 5.
        // Compute scaling factor (real size vs pixel size)
        val scaleX = Constants.ROAD_DETECTION_TABLE_WIDTH_CM / tableRect.width()
        val scaleY = Constants.ROAD_DETECTION_TABLE_HEIGHT_CM / tableRect.height()

        return Triple(tableImage, scaleX, scaleY)
    }

    // Draws the approximated polyline onto the image for debugging and visualization.
    fun Draw_polyline_for_visualization(srcImage: Mat, polyline: Mat) {
        val polylineImage = srcImage.clone()
        val polyVec = MatVector(1)
        polyVec.put(0, polyline)

        polylines(
            polylineImage,
            polyVec,
            true,
            Scalar(0.0, 0.0, 255.0, 0.0),
            Constants.ROAD_DETECTION_DEBUG_LINE_THICKNESS,
            Constants.ROAD_DETECTION_DEBUG_LINE_TYPE,
            0
        )

        showProcessingStep("10 Polyline Result", polylineImage)
    }

    /**
     * Draws the graph-ready road segments onto the cropped table image for debugging.
     *
     * Arguments:
     * - srcImage: Cropped table image in pixel coordinates.
     * - segments: Road segments in real-world centimeters. Each inner list is one connected road piece.
     * - scaleX: Conversion factor from table pixels to centimeters on the x-axis.
     * - scaleY: Conversion factor from table pixels to centimeters on the y-axis.
     *
     * Returns:
     * - Nothing.
     *
     * Behavior:
     * - Converts each segment point back from centimeters to image pixels.
     * - Draws each consecutive segment pair as a red line.
     * - Saves or shows the result through showProcessingStep so it can be compared with the generated graph.
     */
    private fun drawSegmentsForVisualization(srcImage: Mat, segments: List<List<RoadPoint>>, scaleX: Double, scaleY: Double) {
        val segmentImage = srcImage.clone()

        // The graph is built from these exact segment-to-segment connections, so this image is the best
        // visual reference when checking whether graph edges match the detected road network.
        for (segment in segments) {
            segment.zipWithNext { startPoint, endPoint ->
                val color = when (startPoint.elevation) {
                    1 -> Scalar(0.0, 255.0, 0.0, 0.0)
                    2 -> Scalar(255.0, 0.0, 0.0, 0.0)
                    else -> Scalar(0.0, 0.0, 255.0, 0.0)
                }
                line(
                    segmentImage,
                    Point((startPoint.x / scaleX).toInt(), (startPoint.y / scaleY).toInt()),
                    Point((endPoint.x / scaleX).toInt(), (endPoint.y / scaleY).toInt()),
                    color,
                    Constants.ROAD_DETECTION_DEBUG_LINE_THICKNESS,
                    Constants.ROAD_DETECTION_DEBUG_LINE_TYPE,
                    0
                )
            }
        }

        showProcessingStep("10 Graph Segment Result", segmentImage)
    }

    /**
     * Builds a binary road mask for one elevation level from a BGR image.
     *
     * Arguments:
     * - srcImage: Source image in BGR color space.
     * - elevation: Road level to extract. Level 0 is red, level 1 is green, and level 2 is blue.
     * - resolutionFactor: Image upscaling factor used before color segmentation.
     *
     * Returns:
     * - One-channel binary mask containing only the requested road level.
     *
     * Behavior:
     * - Converts the image to HSV.
     * - Delegates color thresholding and mask cleanup to [extractRoadMaskFromHsv].
     * - Kept as a public convenience method for callers that only need one road level.
     */
    fun extractRoadMask(
        srcImage: Mat,
        elevation: Int,
        resolutionFactor: Double = Constants.ROAD_DETECTION_RESOLUTION_FACTOR
    ): Mat {
        val hsvImage = convertToHsv(srcImage)
        return extractRoadMaskFromHsv(hsvImage, elevation, resolutionFactor)
    }

    /**
     * Converts one BGR image to HSV exactly once for reuse across elevation masks.
     *
     * Arguments:
     * - srcImage: Source image in BGR color space.
     *
     * Returns:
     * - HSV image with the same dimensions as the source.
     *
     * Behavior:
     * - Uses OpenCV's BGR-to-HSV conversion.
     * - Sends the HSV image to the optional debug output.
     * - Avoids repeated HSV conversion when all elevation levels are processed from the same image.
     */
    private fun convertToHsv(srcImage: Mat): Mat {
        val hsvImage = Mat()
        cvtColor(srcImage, hsvImage, COLOR_BGR2HSV)
        showProcessingStep("07 HSV Image", hsvImage)
        return hsvImage
    }

    /**
     * Builds and cleans a binary road mask for one elevation level from a precomputed HSV image.
     *
     * Arguments:
     * - hsvImage: Source image in HSV color space.
     * - elevation: Road level to extract. Level 0 is red, level 1 is green, and level 2 is blue.
     * - resolutionFactor: Image upscaling factor used before color segmentation.
     *
     * Returns:
     * - Cleaned one-channel binary mask for the requested road level.
     *
     * Behavior:
     * - Applies elevation-specific HSV ranges. Red uses two hue ranges because it wraps around the hue axis.
     * - Applies a small opening for blue roads to suppress isolated blue artifacts.
     * - Applies closing to bridge small gaps in detected road paint.
     * - Removes tiny connected components before skeletonization so noise does not become graph segments.
     */
    private fun extractRoadMaskFromHsv(
        hsvImage: Mat,
        elevation: Int,
        resolutionFactor: Double = Constants.ROAD_DETECTION_RESOLUTION_FACTOR
    ): Mat {
        val colorRanges = when (elevation) {
            0 -> listOf(
                RoadColorRange(
                    Constants.ROAD_DETECTION_RED_HSV_LOW_RANGE,
                    Constants.ROAD_DETECTION_RED_HSV_LOW_RANGE_MAX
                ),
                RoadColorRange(
                    Constants.ROAD_DETECTION_RED_HSV_HIGH_RANGE,
                    Constants.ROAD_DETECTION_RED_HSV_HIGH_RANGE_MAX
                )
            )
            1 -> listOf(
                RoadColorRange(Constants.ROAD_DETECTION_GREEN_HSV_RANGE, Constants.ROAD_DETECTION_GREEN_HSV_RANGE_MAX)
            )
            Constants.ROAD_DETECTION_BLUE_ELEVATION -> listOf(
                RoadColorRange(Constants.ROAD_DETECTION_BLUE_HSV_RANGE, Constants.ROAD_DETECTION_BLUE_HSV_RANGE_MAX)
            )
            else -> throw IllegalArgumentException("Unsupported road elevation: $elevation")
        }

        val roadMask = Mat(hsvImage.rows(), hsvImage.cols(), CV_8UC1, Scalar(0.0, 0.0, 0.0, 0.0))
        for (range in colorRanges) {
            val lowerRange = Mat(hsvImage.size(), hsvImage.type(), range.lower)
            val upperRange = Mat(hsvImage.size(), hsvImage.type(), range.upper)
            val currentMask = Mat()
            inRange(hsvImage, lowerRange, upperRange, currentMask)
            add(roadMask, currentMask, roadMask)
        }

        if (elevation == Constants.ROAD_DETECTION_BLUE_ELEVATION) {
            val noiseKernel = getStructuringElement(
                MORPH_ELLIPSE,
                Size(Constants.ROAD_DETECTION_BLUE_NOISE_KERNEL_SIZE, Constants.ROAD_DETECTION_BLUE_NOISE_KERNEL_SIZE)
            )
            morphologyEx(roadMask, roadMask, MORPH_OPEN, noiseKernel)
        }

        // Used to bridge gaps caused by highlights, shadows, and white chain links in real camera images.
        val scaledKernelSize = (Constants.ROAD_DETECTION_MASK_CLOSE_BASE_KERNEL_SIZE * resolutionFactor)
            .toInt()
            .coerceAtLeast(Constants.ROAD_DETECTION_TABLE_CLOSE_KERNEL_SIZE)
        val kernelSize = if (scaledKernelSize % 2 == 0) scaledKernelSize + 1 else scaledKernelSize
        val roadKernel = getStructuringElement(MORPH_RECT, Size(kernelSize, kernelSize))
        morphologyEx(roadMask, roadMask, MORPH_CLOSE, roadKernel)

        val cleanedMask = removeSmallMaskComponents(
            roadMask,
            minArea = minimumRoadComponentArea(elevation, resolutionFactor)
        )
        showProcessingStep("08 Level $elevation Road Mask", cleanedMask)

        return cleanedMask
    }


    /**
     * Computes the minimum connected-component area that is accepted as a road mask part.
     *
     * Arguments:
     * - elevation: Road level of the currently processed mask.
     * - resolutionFactor: Image upscaling factor used before color segmentation.
     *
     * Returns:
     * - Minimum contour area in mask pixels.
     *
     * Behavior:
     * - Uses a stricter threshold for blue level-2 roads because blue detection is more prone to isolated
     *   artifacts in the current images.
     * - Scales the area threshold with the squared resolution factor so the same physical road size is kept
     *   when the image is processed at a higher resolution.
     */
    private fun minimumRoadComponentArea(elevation: Int, resolutionFactor: Double): Double {
        val baseArea = if (elevation == Constants.ROAD_DETECTION_BLUE_ELEVATION) {
            Constants.ROAD_DETECTION_MIN_COMPONENT_AREA_BLUE
        } else {
            Constants.ROAD_DETECTION_MIN_COMPONENT_AREA_DEFAULT
        }
        return baseArea * resolutionFactor * resolutionFactor
    }

    /**
     * Removes tiny disconnected blobs from a binary road mask before skeletonization.
     *
     * Arguments:
     * - mask: One-channel binary mask where road pixels are white and background pixels are black.
     * - minArea: Minimum contour area that should be preserved.
     *
     * Returns:
     * - A cleaned binary mask containing only connected components whose contour area is at least [minArea].
     *
     * Behavior:
     * - Detects external contours in the mask.
     * - Discards contours below the area threshold because they are usually color noise, reflections, or
     *   isolated pixels that would otherwise become false skeleton segments.
     * - Draws all accepted contours into a fresh mask, preserving only plausible road regions.
     */
    private fun removeSmallMaskComponents(mask: Mat, minArea: Double): Mat {
        val contours = MatVector()
        findContours(mask.clone(), contours, RETR_EXTERNAL, CHAIN_APPROX_SIMPLE)

        val cleanedMask = Mat(mask.rows(), mask.cols(), CV_8UC1, Scalar(0.0, 0.0, 0.0, 0.0))
        for (i in 0 until contours.size().toInt()) {
            val contour = contours[i.toLong()]
            if (contourArea(contour) < minArea) continue

            val acceptedContour = MatVector(1)
            acceptedContour.put(0, contour)
            drawContours(
                cleanedMask,
                acceptedContour,
                -1,
                Scalar(255.0, 255.0, 255.0, 0.0),
                FILLED,
                LINE_8,
                Mat(),
                Int.MAX_VALUE,
                Point(0, 0)
            )
        }

        return cleanedMask
    }

    // Finds all contours in the skeleton image and filters out short fragments.
    // Only long contours (actual road centerlines) are kept and merged into a
    // single continuous contour list.
    fun mergeRoadContours(skel: Mat): Mat {
        // 8.Road contour
        // Find contours of the red line
        val contours = MatVector()
        findContours(skel.clone(), contours, RETR_EXTERNAL, CHAIN_APPROX_NONE)

        // Filter: keep meaningful contour fragments. Real camera images can split a road into several shorter
        // contours, so the threshold must not be fixed to only very long synthetic lines.
        val roadContours = MatVector()

        for (i in 0 until contours.size().toInt()) {
            val c = contours[i.toLong()]

            if (c.rows() > Constants.ROAD_DETECTION_MIN_CONTOUR_ROWS) {
                roadContours.push_back(c)
            }
        }

        // If nothing passed the filter → stop
        if (roadContours.size() == 0L) {
            throw IllegalStateException("No road contour found")
        }

        // Merge all remaining road contours
        val merged = Mat()
        vconcat(roadContours, merged)
        return merged
    }

    // Reduces the road shape to a one‑pixel‑wide centerline using the
    // Zhang‑Suen thinning algorithm (THINNING_ZHANGSUEN).
    fun skeletonize(mask: Mat): Mat {
        val skel = Mat()
        thinning(mask, skel, THINNING_ZHANGSUEN)
        showProcessingStep("09 Skeleton Image", skel)
        return skel
    }

    // Converts the polyline pixel coordinates into real‑world centimeters using
    // the previously computed scaling factors scaleX and scaleY.
    fun convertToWorld(poly: Mat, scaleX: Double, scaleY: Double): List<RoadPoint> {
        val points = mutableListOf<RoadPoint>()

        for (i in 0 until poly.rows()) {
            val ptr = poly.ptr(i)
            val xPixel = ptr.getInt(0)
            val yPixel = ptr.getInt(4)
            points.add(RoadPoint(xPixel * scaleX, yPixel * scaleY))
        }

        return sortPolyline(points.toMutableList())
    }

    /**
     * Checks whether a pixel in the skeleton image belongs to the detected road centerline.
     *
     * Arguments:
     * - skel: One-channel skeleton image produced by thinning the red road mask.
     * - x: Pixel x-coordinate to check.
     * - y: Pixel y-coordinate to check.
     *
     * Returns:
     * - true when the coordinate is inside the image and the skeleton pixel is non-zero.
     * - false for out-of-bounds coordinates or background pixels.
     *
     * Behavior:
     * - Treats any non-zero skeleton value as a road pixel.
     * - Performs bounds checks first so neighbor scanning can safely call this for surrounding pixels.
     */
    private fun isRoadPixel(skel: Mat, x: Int, y: Int): Boolean {
        if (x < 0 || y < 0 || x >= skel.cols() || y >= skel.rows()) return false
        return skel.ptr(y).get(x.toLong()).toInt() and 0xFF > 0
    }

    /**
     * Finds all neighboring road pixels around one skeleton pixel.
     *
     * Arguments:
     * - skel: One-channel skeleton image where road pixels are non-zero.
     * - pixel: Center pixel whose eight surrounding neighbors should be inspected.
     *
     * Returns:
     * - A list of SkeletonPixel values for all connected road pixels in the 8-neighborhood.
     *
     * Behavior:
     * - Checks horizontal, vertical, and diagonal neighbors.
     * - Uses isRoadPixel for bounds handling and non-zero pixel detection.
     * - The returned list size is used as the graph degree of the skeleton pixel.
     */
    private fun roadNeighbors(skel: Mat, pixel: SkeletonPixel): List<SkeletonPixel> {
        val neighbors = mutableListOf<SkeletonPixel>()

        for (dy in -1..1) {
            for (dx in -1..1) {
                if (dx == 0 && dy == 0) continue
                val nextX = pixel.x + dx
                val nextY = pixel.y + dy
                if (isRoadPixel(skel, nextX, nextY)) {
                    neighbors.add(SkeletonPixel(nextX, nextY))
                }
            }
        }

        return neighbors
    }

    /**
     * Creates a direction-independent key for one skeleton edge between two neighboring pixels.
     *
     * Arguments:
     * - first: First endpoint of the pixel-level edge.
     * - second: Second endpoint of the pixel-level edge.
     * - imageWidth: Width of the skeleton image, used to convert x/y pixels into unique linear ids.
     *
     * Returns:
     * - A Long key that is identical for (A, B) and (B, A).
     *
     * Behavior:
     * - Converts both pixels to linear ids.
     * - Stores the smaller id in the upper part and the larger id in the lower part of the key.
     * - This prevents the segment walker from traversing the same skeleton edge twice.
     */
    private fun roadEdgeKey(first: SkeletonPixel, second: SkeletonPixel, imageWidth: Int): Long {
        val firstId = first.y.toLong() * imageWidth + first.x
        val secondId = second.y.toLong() * imageWidth + second.x
        val minId = minOf(firstId, secondId)
        val maxId = maxOf(firstId, secondId)
        return (minId shl 32) or maxId
    }

    /**
     * Simplifies one detected road segment while preserving its visible shape.
     *
     * Arguments:
     * - points: Ordered points of one road segment in real-world centimeters.
     * - epsilon: Maximum allowed distance in centimeters between the original curve and the simplified line.
     *
     * Returns:
     * - A reduced point list for the same segment.
     *
     * Behavior:
     * - Uses a Douglas-Peucker-style recursive simplification.
     * - Keeps endpoints and only adds intermediate points when the segment bends more than epsilon.
     * - This avoids creating hundreds of graph points while still keeping curves recognizable.
     */
    private fun simplifyRoadSegment(
        points: List<RoadPoint>,
        epsilon: Double = Constants.ROAD_DETECTION_SEGMENT_SIMPLIFICATION_EPSILON_CM
    ): List<RoadPoint> {
        if (points.size <= 2) return points

        val start = points.first()
        val end = points.last()
        val dx = end.x - start.x
        val dy = end.y - start.y
        val lengthSquared = dx * dx + dy * dy

        var maxDistance = 0.0
        var maxIndex = 0

        for (i in 1 until points.lastIndex) {
            val point = points[i]
            val distance = if (lengthSquared == 0.0) {
                val pointDx = point.x - start.x
                val pointDy = point.y - start.y
                sqrt(pointDx * pointDx + pointDy * pointDy)
            } else {
                abs(dy * point.x - dx * point.y + end.x * start.y - end.y * start.x) /
                    sqrt(lengthSquared)
            }

            if (distance > maxDistance) {
                maxDistance = distance
                maxIndex = i
            }
        }

        if (maxDistance <= epsilon) return listOf(start, end)

        val left = simplifyRoadSegment(points.subList(0, maxIndex + 1), epsilon)
        val right = simplifyRoadSegment(points.subList(maxIndex, points.size), epsilon)
        return left.dropLast(1) + right
    }

    /**
     * Adds short bridge segments between broken road ends that point toward each other.
     *
     * Arguments:
     * - segments: Detected road segments in world/table coordinates.
     * - maxGapDistance: Maximum bridge length in centimeters.
     * - maxForwardAngleDegrees: Search cone angle at the current endpoint.
     * - maxDirectionMismatchDegrees: Maximum mismatch for the candidate endpoint facing back.
     *
     * Returns:
     * - Original segments plus extra two-point bridge segments for accepted gaps.
     *
     * Behavior:
     * - Only endpoints that occur once are considered. This avoids bridging from real crossings, where several
     *   segments share the same endpoint.
     * - A gap is accepted when both segment ends face each other within the configured angles.
     * - Each endpoint can be used in at most one bridge; the closest and best-aligned candidate wins.
     */
    fun bridgeSegmentGaps(
        segments: List<List<RoadPoint>>,
        maxGapDistance: Double = Constants.ROAD_DETECTION_MAX_GAP_DISTANCE_CM,
        maxForwardAngleDegrees: Double = Constants.ROAD_DETECTION_MAX_FORWARD_ANGLE_DEGREES,
        maxDirectionMismatchDegrees: Double = Constants.ROAD_DETECTION_MAX_DIRECTION_MISMATCH_DEGREES
    ): List<List<RoadPoint>> {
        if (maxGapDistance <= 0.0) return segments
        if (segments.isEmpty()) return segments

        val endpoints = segmentEndpoints(segments)
        val endpointCounts = endpoints
            .groupingBy { endpointKey(it.point) }
            .eachCount()
        val deadEnds = endpoints.filter { endpointCounts[endpointKey(it.point)] == 1 }
        val maxDistanceSquared = maxGapDistance * maxGapDistance
        val minForwardDot = cos(maxForwardAngleDegrees.toRadians())
        val minDirectionDot = cos(maxDirectionMismatchDegrees.toRadians())

        val candidates = mutableListOf<GapCandidate>()
        for (firstIndex in deadEnds.indices) {
            for (secondIndex in firstIndex + 1 until deadEnds.size) {
                val first = deadEnds[firstIndex]
                val second = deadEnds[secondIndex]
                if (first.segmentIndex == second.segmentIndex) continue

                val dx = second.point.x - first.point.x
                val dy = second.point.y - first.point.y
                val distanceSquared = dx * dx + dy * dy
                if (distanceSquared > maxDistanceSquared) continue

                val distance = sqrt(distanceSquared)
                if (distance == 0.0) continue

                val directionToSecondX = dx / distance
                val directionToSecondY = dy / distance
                val firstForwardDot = first.directionX * directionToSecondX + first.directionY * directionToSecondY
                val secondForwardDot = second.directionX * -directionToSecondX + second.directionY * -directionToSecondY

                if (firstForwardDot < minForwardDot || secondForwardDot < minDirectionDot) continue

                val firstAnglePenalty = acos(firstForwardDot.coerceIn(-1.0, 1.0))
                val secondAnglePenalty = acos(secondForwardDot.coerceIn(-1.0, 1.0))
                candidates.add(GapCandidate(first, second, distance + firstAnglePenalty + secondAnglePenalty))
            }
        }

        val usedEndpoints = mutableSetOf<Pair<Int, Boolean>>()
        val bridgeSegments = mutableListOf<List<RoadPoint>>()

        candidates
            .sortedBy { it.score }
            .forEach { candidate ->
                val firstKey = candidate.first.segmentIndex to candidate.first.isStart
                val secondKey = candidate.second.segmentIndex to candidate.second.isStart
                if (firstKey in usedEndpoints || secondKey in usedEndpoints) return@forEach

                usedEndpoints.add(firstKey)
                usedEndpoints.add(secondKey)
                bridgeSegments.add(listOf(candidate.first.point, candidate.second.point))
            }

        return segments + bridgeSegments
    }

    private fun segmentEndpoints(segments: List<List<RoadPoint>>): List<RoadEndpoint> {
        val endpoints = mutableListOf<RoadEndpoint>()

        segments.forEachIndexed { segmentIndex, segment ->
            if (segment.size < 2) return@forEachIndexed

            val start = segment.first()
            val afterStart = segment[1]
            normalizedDirection(afterStart, start)?.let { direction ->
                endpoints.add(RoadEndpoint(segmentIndex, true, start, direction.first, direction.second))
            }

            val end = segment.last()
            val beforeEnd = segment[segment.lastIndex - 1]
            normalizedDirection(beforeEnd, end)?.let { direction ->
                endpoints.add(RoadEndpoint(segmentIndex, false, end, direction.first, direction.second))
            }
        }

        return endpoints
    }

    private fun normalizedDirection(from: RoadPoint, to: RoadPoint): Pair<Double, Double>? {
        val dx = to.x - from.x
        val dy = to.y - from.y
        val length = sqrt(dx * dx + dy * dy)
        if (length == 0.0) return null
        return Pair(dx / length, dy / length)
    }

    private fun endpointKey(point: RoadPoint): Pair<Int, Int> {
        return Pair((point.x * 1000).toInt(), (point.y * 1000).toInt())
    }

    /**
     * Creates a stable grouping key for a road endpoint including its elevation.
     *
     * Arguments:
     * - point: Endpoint in world/table coordinates.
     *
     * Returns:
     * - A quantized x/y/elevation key.
     *
     * Behavior:
     * - Uses millimeter-like x/y quantization to match existing endpoint grouping behavior.
     * - Includes elevation so overlapping roads on different levels are not treated as the same endpoint.
     */
    private fun endpointElevationKey(point: RoadPoint): Triple<Int, Int, Int> {
        return Triple((point.x * 1000).toInt(), (point.y * 1000).toInt(), point.elevation)
    }

    private fun Double.toRadians(): Double {
        return this / 180.0 * PI
    }

    /**
     * Extracts graph-ready road segments for exactly one elevation level.
     *
     * Arguments:
     * - highResTable: Cropped table image in high-resolution BGR coordinates, used for debug visualization.
     * - highResHsvTable: HSV version of [highResTable], precomputed by the caller for reuse.
     * - highResScaleX: Conversion factor from high-resolution image pixels to centimeters on the x-axis.
     * - highResScaleY: Conversion factor from high-resolution image pixels to centimeters on the y-axis.
     * - resolutionFactor: Image upscaling factor used before color segmentation.
     * - elevation: Road level to extract.
     *
     * Returns:
     * - Ordered road segments for the requested elevation. Each point stores the same elevation.
     *
     * Behavior:
     * - Builds the binary mask for the requested level from the shared HSV image.
     * - Skeletonizes the mask and treats skeleton pixels with degree != 2 as graph nodes.
     * - Walks between graph nodes through degree-2 pixels to produce individual road segments.
     * - Simplifies each segment and bridges small same-level gaps before returning.
     */
    private fun detectRoadSegmentsForElevation(
        highResTable: Mat,
        highResHsvTable: Mat,
        highResScaleX: Double,
        highResScaleY: Double,
        resolutionFactor: Double,
        elevation: Int
    ): List<List<RoadPoint>> {
        val roadMask = extractRoadMaskFromHsv(highResHsvTable, elevation, resolutionFactor)
        if (countNonZero(roadMask) == 0) return emptyList()

        val skelImage = skeletonize(roadMask)
        val nodes = mutableSetOf<SkeletonPixel>()
        val visitedEdges = mutableSetOf<Long>()

        // A normal centerline pixel has exactly two neighbors. Anything else is structurally important:
        // a dead end, a crossing, or a branch point that must become a graph node.
        for (y in 0 until skelImage.rows()) {
            for (x in 0 until skelImage.cols()) {
                if (!isRoadPixel(skelImage, x, y)) continue
                val pixel = SkeletonPixel(x, y)
                val degree = roadNeighbors(skelImage, pixel).size
                if (degree != 2) {
                    nodes.add(pixel)
                }
            }
        }

        // Closed loops have no endpoints or branches, therefore every pixel has degree 2.
        // In that rare case, the older polyline extraction is used as a fallback.
        if (nodes.isEmpty()) {
            val mergedAllRoad = mergeRoadContours(skelImage)
            val polyline = Mat()
            approxPolyDP(mergedAllRoad, polyline, Constants.ROAD_DETECTION_LOOP_APPROX_EPSILON, false)
            Draw_polyline_for_visualization(highResTable, polyline)
            return listOf(convertToWorld(polyline, highResScaleX, highResScaleY).map { it.copy(elevation = elevation) })
        }

        val segments = mutableListOf<List<RoadPoint>>()

        // Start at each graph node and follow every unvisited outgoing pixel edge until another graph node
        // is reached. The collected pixel path is one logical road segment.
        for (node in nodes) {
            for (neighbor in roadNeighbors(skelImage, node)) {
                val firstEdgeKey = roadEdgeKey(node, neighbor, skelImage.cols())
                if (!visitedEdges.add(firstEdgeKey)) continue

                val pixelPath = mutableListOf(node, neighbor)
                var previous = node
                var current = neighbor

                while (current !in nodes) {
                    val next = roadNeighbors(skelImage, current).firstOrNull { it != previous } ?: break
                    visitedEdges.add(roadEdgeKey(current, next, skelImage.cols()))
                    pixelPath.add(next)
                    previous = current
                    current = next
                }

                // Convert from image pixels into centimeters before simplification, because the Graph model
                // works in world/table coordinates rather than raw image coordinates.
                if (pixelPath.size >= 2) {
                    val worldPath = pixelPath.map {
                        RoadPoint(it.x * highResScaleX, it.y * highResScaleY, elevation)
                    }
                    val simplified = simplifyRoadSegment(worldPath)
                    segments.add(simplified)
                }
            }
        }

        return bridgeSegmentGaps(segments)
    }

    /**
     * Adds transition segments between matching road ends on neighboring elevation levels.
     *
     * Arguments:
     * - segments: Detected road segments from all supported elevation levels.
     * - maxGapDistance: Maximum allowed transition length in centimeters.
     * - maxForwardAngleDegrees: Search cone angle at the first endpoint.
     * - maxDirectionMismatchDegrees: Maximum mismatch for the second endpoint facing back.
     *
     * Returns:
     * - Original segments plus two-point transition segments between neighboring levels.
     *
     * Behavior:
     * - Considers only endpoints that occur once, so normal crossings and branches are ignored.
     * - Connects only neighboring elevation levels, for example 0 to 1 or 1 to 2.
     * - Scores candidates by distance and angle, then assigns each endpoint to at most one transition.
     */
    fun connectElevationTransitions(
        segments: List<List<RoadPoint>>,
        maxGapDistance: Double = Constants.ROAD_DETECTION_MAX_ELEVATION_TRANSITION_DISTANCE_CM,
        maxForwardAngleDegrees: Double = Constants.ROAD_DETECTION_MAX_ELEVATION_TRANSITION_FORWARD_ANGLE_DEGREES,
        maxDirectionMismatchDegrees: Double = Constants.ROAD_DETECTION_MAX_ELEVATION_TRANSITION_DIRECTION_MISMATCH_DEGREES
    ): List<List<RoadPoint>> {
        if (maxGapDistance <= 0.0 || segments.isEmpty()) return segments

        val endpoints = segmentEndpoints(segments)
        val endpointCounts = endpoints
            .groupingBy { endpointElevationKey(it.point) }
            .eachCount()
        val deadEnds = endpoints.filter { endpointCounts[endpointElevationKey(it.point)] == 1 }
        val maxDistanceSquared = maxGapDistance * maxGapDistance
        val minForwardDot = cos(maxForwardAngleDegrees.toRadians())
        val minDirectionDot = cos(maxDirectionMismatchDegrees.toRadians())

        val candidates = mutableListOf<GapCandidate>()
        for (firstIndex in deadEnds.indices) {
            for (secondIndex in firstIndex + 1 until deadEnds.size) {
                val first = deadEnds[firstIndex]
                val second = deadEnds[secondIndex]
                if (first.segmentIndex == second.segmentIndex) continue
                if (first.point.elevation == second.point.elevation) continue
                if (abs(first.point.elevation - second.point.elevation) != 1) continue

                val dx = second.point.x - first.point.x
                val dy = second.point.y - first.point.y
                val distanceSquared = dx * dx + dy * dy
                if (distanceSquared > maxDistanceSquared) continue

                val distance = sqrt(distanceSquared)
                if (distance == 0.0) {
                    candidates.add(GapCandidate(first, second, 0.0))
                    continue
                }

                val directionToSecondX = dx / distance
                val directionToSecondY = dy / distance
                val firstForwardDot = first.directionX * directionToSecondX + first.directionY * directionToSecondY
                val secondForwardDot = second.directionX * -directionToSecondX + second.directionY * -directionToSecondY

                if (firstForwardDot < minForwardDot || secondForwardDot < minDirectionDot) continue

                val firstAnglePenalty = acos(firstForwardDot.coerceIn(-1.0, 1.0))
                val secondAnglePenalty = acos(secondForwardDot.coerceIn(-1.0, 1.0))
                candidates.add(GapCandidate(first, second, distance + firstAnglePenalty + secondAnglePenalty))
            }
        }

        val usedEndpoints = mutableSetOf<Pair<Int, Boolean>>()
        val transitionSegments = mutableListOf<List<RoadPoint>>()

        candidates
            .sortedBy { it.score }
            .forEach { candidate ->
                val firstKey = candidate.first.segmentIndex to candidate.first.isStart
                val secondKey = candidate.second.segmentIndex to candidate.second.isStart
                if (firstKey in usedEndpoints || secondKey in usedEndpoints) return@forEach

                usedEndpoints.add(firstKey)
                usedEndpoints.add(secondKey)
                transitionSegments.add(listOf(candidate.first.point, candidate.second.point))
            }

        return segments + transitionSegments
    }

    /**
     * Detects a multi-level road network and returns graph-ready road segments.
     *
     * Arguments:
     * - image: Source BGR image loaded with OpenCV.
     *
     * Returns:
     * - A list of road segments. Each segment is an ordered list of RoadPoint values in centimeters.
     *
     * Behavior:
     * - Extracts the table and computes pixel-to-centimeter scaling.
     * - Builds one mask per supported road color and skeletonizes it to a one-pixel-wide centerline.
     * - Treats skeleton pixels with degree != 2 as graph nodes. These are endpoints, crossings, and branches.
     * - Walks from node to node through degree-2 pixels to extract individual road segments.
     * - Simplifies each segment before returning it so RoadViewScene can create clean graph edges.
     * - Adds short transition edges between matching dead ends of neighboring elevation levels.
     */
    fun detectRoadSegments(image: Mat): List<List<RoadPoint>> {
        val totalStart = System.nanoTime()
        debugLog {
            "[RoadDetection] detectRoadSegments start image=${image.cols()}x${image.rows()} " +
                "channels=${image.channels()}"
        }

        val extractStart = System.nanoTime()
        val (table, scaleX, scaleY) = extractTable(image)
        debugLog {
            "[RoadDetection] extractTable took ${formatDurationSince(extractStart)} " +
                "table=${table.cols()}x${table.rows()} scaleX=$scaleX scaleY=$scaleY"
        }

        val resolutionFactor = Constants.ROAD_DETECTION_RESOLUTION_FACTOR
        val highResTable = Mat()
        val resizeStart = System.nanoTime()
        resize(
            table,
            highResTable,
            Size(0, 0),
            resolutionFactor,
            resolutionFactor,
            INTER_CUBIC
        )
        debugLog {
            "[RoadDetection] resize took ${formatDurationSince(resizeStart)} " +
                "highResTable=${highResTable.cols()}x${highResTable.rows()} factor=$resolutionFactor"
        }

        val highResScaleX = scaleX / resolutionFactor
        val highResScaleY = scaleY / resolutionFactor
        val hsvStart = System.nanoTime()
        val highResHsvTable = convertToHsv(highResTable)
        debugLog { "[RoadDetection] convertToHsv took ${formatDurationSince(hsvStart)}" }

        val segments = (0..2).flatMap { elevation ->
            val elevationStart = System.nanoTime()
            val elevationSegments = detectRoadSegmentsForElevation(
                highResTable = highResTable,
                highResHsvTable = highResHsvTable,
                highResScaleX = highResScaleX,
                highResScaleY = highResScaleY,
                resolutionFactor = resolutionFactor,
                elevation = elevation
            )
            debugLog {
                "[RoadDetection] elevation=$elevation segments=${elevationSegments.size} " +
                    "points=${elevationSegments.sumOf { it.size }} took ${formatDurationSince(elevationStart)}"
            }
            elevationSegments
        }

        val transitionStart = System.nanoTime()
        val segmentsWithTransitions = connectElevationTransitions(segments)
        debugLog {
            "[RoadDetection] connectElevationTransitions took ${formatDurationSince(transitionStart)} " +
                "segmentsBefore=${segments.size} segmentsAfter=${segmentsWithTransitions.size}"
        }

        val visualizationStart = System.nanoTime()
        drawSegmentsForVisualization(highResTable, segmentsWithTransitions, highResScaleX, highResScaleY)
        debugLog { "[RoadDetection] drawSegmentsForVisualization took ${formatDurationSince(visualizationStart)}" }
        debugLog {
            "[RoadDetection] detectRoadSegments total took ${formatDurationSince(totalStart)} " +
                "segments=${segmentsWithTransitions.size} points=${segmentsWithTransitions.sumOf { it.size }}"
        }
        return segmentsWithTransitions
    }


    /**
     * Converts detected road segments into the domain Graph structure used by the game view.
     *
     * Arguments:
     * - roadSegments: Segment lists returned by RoadDetection. Each segment is an ordered road piece.
     * - graph: Graph instance that should receive the generated points and edges.
     *
     * Returns:
     * - Nothing. The provided graph is modified in place.
     *
     * Behavior:
     * - Reuses existing graph points when a new segment endpoint is very close to an already-created point.
     * - This merges branch and crossing coordinates that may differ by a fraction because they came from pixels.
     * - Creates one Edge for every consecutive pair of points inside each segment.
     * - Avoids connecting the end of one independent segment to the start of another unrelated segment.
     */
    private fun addRoadSegmentsToGraph(roadSegments: List<List<RoadPoint>>, graph: Graph) {
        val graphPoints = mutableListOf<Point>()
        val addedEdges = mutableSetOf<Set<Point>>()

        /**
         * Finds an existing graph point near the detected road point or creates a new one.
         *
         * Arguments:
         * - roadPoint: Detected road coordinate in centimeters.
         *
         * Returns:
         * - A model.Point that belongs to the target graph.
         *
         * Behavior:
         * - Uses a small distance tolerance to merge nearly identical points at crossings and branches.
         * - Creates and remembers a new Point only when no existing point is close enough.
         */
        fun getOrCreateGraphPoint(roadPoint: RoadPoint): Point {
            val existingPoint = graphPoints.firstOrNull { point ->
                val dx = point.getX() - roadPoint.x
                val dy = point.getY() - roadPoint.y
                point.getElevation() == roadPoint.elevation &&
                    sqrt(dx * dx + dy * dy) <= Constants.ROAD_DETECTION_GRAPH_POINT_MERGE_TOLERANCE_CM
            }

            if (existingPoint != null) return existingPoint

            val graphPoint = Point(roadPoint.x, roadPoint.y, roadPoint.elevation, graph)
            graphPoints.add(graphPoint)
            return graphPoint
        }

        fun distanceBetween(startPoint: Point, endPoint: Point): Double {
            val dx = endPoint.getX() - startPoint.getX()
            val dy = endPoint.getY() - startPoint.getY()
            return sqrt(dx * dx + dy * dy)
        }

        fun undirectedEdgeKey(first: Point, second: Point): Set<Point> {
            return setOf(first, second)
        }

        // Each segment is already ordered from one graph node to another, so zipWithNext can safely create
        // edges within that segment without accidentally connecting independent roads.
        for (segment in roadSegments) {
            segment.zipWithNext { startRoadPoint, endRoadPoint ->
                val startPoint = getOrCreateGraphPoint(startRoadPoint)
                val endPoint = getOrCreateGraphPoint(endRoadPoint)
                if (startPoint !== endPoint) {
                    val edgeKey = undirectedEdgeKey(startPoint, endPoint)
                    if (!addedEdges.add(edgeKey)) return@zipWithNext

                    val weight = distanceBetween(startPoint, endPoint)
                    graph.addEdge(Edge(startPoint, endPoint, weight, graph))
                }
            }
        }
    }

    /**
     * Creates a Graph from one already-loaded OpenCV image matrix.
     */
    fun createRoadDetectionLevelFromMat(image: Mat): Graph {
        if (image.empty()) {
            throw IllegalArgumentException("Camera image is empty")
        }

        val totalStart = System.nanoTime()
        debugLog {
            "[RoadDetection] createRoadDetectionLevelFromMat start image=${image.cols()}x${image.rows()} " +
                "channels=${image.channels()}"
        }

        val graph = Graph()
        val segmentStart = System.nanoTime()
        val roadSegments = detectRoadSegments(image)
        debugLog {
            "[RoadDetection] segment detection took ${formatDurationSince(segmentStart)} " +
                "segments=${roadSegments.size} segmentPoints=${roadSegments.sumOf { it.size }}"
        }

        val graphBuildStart = System.nanoTime()
        addRoadSegmentsToGraph(roadSegments, graph)
        debugLog {
            "[RoadDetection] addRoadSegmentsToGraph took ${formatDurationSince(graphBuildStart)} " +
                "points=${graph.getPoints().size} edges=${graph.getEdges().size}"
        }

        val normalizeStart = System.nanoTime()
        graph.normalizeIntersections()
        debugLog {
            "[RoadDetection] normalizeIntersections took ${formatDurationSince(normalizeStart)} " +
                "points=${graph.getPoints().size} edges=${graph.getEdges().size}"
        }
        debugLog {
            "[RoadDetection] createRoadDetectionLevelFromMat total took ${formatDurationSince(totalStart)} " +
                "points=${graph.getPoints().size} edges=${graph.getEdges().size}"
        }
        return graph
    }

    /**
     * Creates a Graph from one road-detection input image.
     *
     * Arguments:
     * - imagePath: File path or bundled resource path for the image that should be analyzed by RoadDetection.
     *
     * Returns:
     * - A Graph whose points and edges represent the detected road network.
     *
     * Behavior:
     * - Reads the image with OpenCV imread and falls back to bundled resources when needed.
     * - Delegates to [createRoadDetectionLevelFromMat] so static and camera detection share graph construction.
     */

    fun createRoadDetectionLevelFromImage(imagePath: String = Constants.ROAD_DETECTION_DEFAULT_IMAGE_PATH): Graph {
        val readStart = System.nanoTime()
        val image = loadRoadImage(imagePath)
        debugLog {
            "[RoadDetection] image path=$imagePath empty=${image.empty()} " +
                "size=${image.cols()}x${image.rows()} took ${formatDurationSince(readStart)}"
        }
        return createRoadDetectionLevelFromMat(image)
    }

    private fun loadRoadImage(imagePath: String): Mat {
        val fileImage = imread(imagePath)
        if (!fileImage.empty()) {
            return fileImage
        }

        val bundledImage = loadBundledRoadImage(imagePath)
        if (bundledImage != null) {
            return bundledImage
        }

        throw IllegalArgumentException("Image not found or could not be read: $imagePath")
    }

    private fun loadBundledRoadImage(imagePath: String): Mat? {
        val normalizedPath = imagePath.replace('\\', '/').trimStart('/')
        val resourceCandidates = linkedSetOf(
            normalizedPath,
            normalizedPath.removePrefix("resources/")
        ).filter { it.isNotBlank() }

        // Packaged desktop builds ship roadExamples/ as classpath resources, not filesystem files.
        for (resourcePath in resourceCandidates) {
            val bytes = RoadDetection::class.java.classLoader
                .getResourceAsStream(resourcePath)
                ?.use { it.readBytes() }
                ?: continue

            if (bytes.isEmpty()) continue

            val encodedImage = Mat(bytes, false)
            val decodedImage = imdecode(encodedImage, IMREAD_COLOR)
            if (!decodedImage.empty()) {
                debugLog { "[RoadDetection] loaded bundled resource $resourcePath for $imagePath" }
                return decodedImage
            }
        }

        return null
    }

}
