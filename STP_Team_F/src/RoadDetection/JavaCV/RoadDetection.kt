package RoadDetection.JavaCV


import org.bytedeco.opencv.global.opencv_core.*
import org.bytedeco.opencv.global.opencv_imgcodecs.imwrite
import org.bytedeco.opencv.global.opencv_imgproc.*
import org.bytedeco.opencv.global.opencv_highgui.*
import org.bytedeco.opencv.opencv_core.*
import org.bytedeco.opencv.global.opencv_ximgproc.THINNING_ZHANGSUEN
import org.bytedeco.opencv.global.opencv_ximgproc.thinning
import java.nio.file.Files
import java.nio.file.Paths

data class RoadPoint(val x: Double, val y: Double)

class RoadDetection {
    private var highGuiAvailable = true
    private val debugOutputDir = Paths.get(System.getProperty("user.dir"), "road-detection-debug")

    private fun showProcessingStep(windowName: String, image: Mat) {
        val threadName = Thread.currentThread().name
        val isKorgeRenderThread = threadName.contains("Java2D") || threadName.contains("AWT")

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
        println("Road detection debug image saved: ${outputPath.toAbsolutePath()}")
    }

    private fun findTableBoundingRect(contours: MatVector, imageWidth: Int, imageHeight: Int): Rect {
        val minimumTablePartArea = imageWidth * imageHeight * 0.01
        var minX = imageWidth
        var minY = imageHeight
        var maxX = 0
        var maxY = 0
        var foundTablePart = false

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

        if (!foundTablePart) {
            val largestContourIndex = findLargestContourIndex(contours)
            if (largestContourIndex < 0) {
                throw IllegalStateException("No table contour found")
            }
            return boundingRect(contours[largestContourIndex.toLong()])
        }

        val paddingX = (imageWidth * 0.01).toInt()
        val paddingY = (imageHeight * 0.01).toInt()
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
        GaussianBlur(gray, blurredImage, Size(5, 5), 0.0)
        showProcessingStep("03 Blurred Image", blurredImage)

        // Threshold to create binary image
        val binaryImage = Mat()
        threshold(blurredImage, binaryImage, 170.0, 255.0, THRESH_BINARY)
        showProcessingStep("04 Binary Image", binaryImage)

        // Closing to fill holes in the table region
        val kernel = getStructuringElement(MORPH_RECT, Size(3, 3))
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
        val realWidthCm = 90.0
        val realHeightCm = 50.0

        val scaleX = realWidthCm / tableRect.width()
        val scaleY = realHeightCm / tableRect.height()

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
            3,
            8,
            0
        )

        showProcessingStep("10 Polyline Result", polylineImage)
    }

    // 6. Convert to HSV and segment RED line
    // Segments the red roads using HSV color space.
    // Red spans two hue ranges (0–10 and 170–180), so two masks are combined.
    // A morphological closing operation is applied to bridge small gaps in the road.
    fun extractRedMask(srcImage: Mat): Mat {
        val hsvImage = Mat()
        cvtColor(srcImage, hsvImage, COLOR_BGR2HSV)
        showProcessingStep("07 HSV Image", hsvImage)
        // Extract red regions from the HSV image.
        val lowerRedMask = Mat()
        val upperRedMask = Mat()

        val lowerRedRange1 = Mat(hsvImage.size(), hsvImage.type(), Scalar(0.0, 80.0, 80.0, 0.0))
        val upperRedRange1 = Mat(hsvImage.size(), hsvImage.type(), Scalar(10.0, 255.0, 255.0, 0.0))

        val lowerRedRange2 = Mat(hsvImage.size(), hsvImage.type(), Scalar(170.0, 80.0, 80.0, 0.0))
        val upperRedRange2 = Mat(hsvImage.size(), hsvImage.type(), Scalar(180.0, 255.0, 255.0, 0.0))

        inRange(hsvImage, lowerRedRange1, upperRedRange1, lowerRedMask)
        inRange(hsvImage, lowerRedRange2, upperRedRange2, upperRedMask)

        val redMask = Mat(hsvImage.rows(), hsvImage.cols(), CV_8UC1)
        add(lowerRedMask, upperRedMask, redMask)

        // Used to bridge gaps caused by highlights, shadows, and white chain links in real camera images.
        val roadKernel = getStructuringElement(MORPH_RECT, Size(11, 11))
        morphologyEx(redMask, redMask, MORPH_CLOSE, roadKernel)
        showProcessingStep("08 Red Mask", redMask)

        return redMask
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

            if (c.rows() > 20) {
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

    // Full processing pipeline for detecting red roads:
    // 1. Extract table and compute scaling factors.
    // 2. Segment red regions in HSV.
    // 3. Compute the skeleton (centerline).
    // 4. Merge road contours.
    // 5. Approximate the contour into a polyline.
    // 6. Convert polyline points into real‑world coordinates.
    fun detectRoadPolylineRed(image: Mat): List<RoadPoint> {
        // Load the input image.
        val (table, scaleX, scaleY) = extractTable(image)

        val redMask = extractRedMask(table)

        // 7. Skeletonizing for Center line
        val skelImage = skeletonize(redMask)

        val mergedAllRoad = mergeRoadContours(skelImage)
        // 9.
        // Polyline approximation
        val polyline = Mat()
        approxPolyDP(mergedAllRoad, polyline, 20.0, false)
        Draw_polyline_for_visualization(table, polyline)

        //10.
        // Convert polyline points to real-world coordinates and output
        return convertToWorld(polyline, scaleX, scaleY)
    }
}
