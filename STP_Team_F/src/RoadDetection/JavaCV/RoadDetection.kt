package RoadDetection.JavaCV


import org.bytedeco.opencv.global.opencv_core
import org.bytedeco.opencv.global.opencv_core.CV_8UC1
import org.bytedeco.opencv.global.opencv_core.add
import org.bytedeco.opencv.global.opencv_highgui.imshow
import org.bytedeco.opencv.global.opencv_imgcodecs.imread
import org.bytedeco.opencv.global.opencv_imgproc.CHAIN_APPROX_SIMPLE
import org.bytedeco.opencv.global.opencv_imgproc.COLOR_BGR2GRAY
import org.bytedeco.opencv.global.opencv_imgproc.COLOR_BGR2HSV
import org.bytedeco.opencv.global.opencv_imgproc.GaussianBlur
import org.bytedeco.opencv.global.opencv_imgproc.MORPH_CLOSE
import org.bytedeco.opencv.global.opencv_imgproc.MORPH_RECT
import org.bytedeco.opencv.global.opencv_imgproc.THRESH_BINARY
import org.bytedeco.opencv.global.opencv_imgproc.boundingRect
import org.bytedeco.opencv.global.opencv_imgproc.cvtColor
import org.bytedeco.opencv.global.opencv_imgproc.findContours
import org.bytedeco.opencv.global.opencv_imgproc.getStructuringElement
import org.bytedeco.opencv.global.opencv_imgproc.morphologyEx
import org.bytedeco.opencv.global.opencv_imgproc.threshold
import org.bytedeco.opencv.opencv_core.Mat
import org.bytedeco.opencv.opencv_core.MatVector
import org.bytedeco.opencv.opencv_core.Scalar
import org.bytedeco.opencv.opencv_core.Size
import org.bytedeco.opencv.global.opencv_core.inRange
import org.bytedeco.opencv.global.opencv_highgui.waitKey
import org.bytedeco.opencv.global.opencv_imgproc.CHAIN_APPROX_NONE
import org.bytedeco.opencv.global.opencv_imgproc.RETR_EXTERNAL
import org.bytedeco.opencv.global.opencv_imgproc.approxPolyDP
import org.bytedeco.opencv.global.opencv_imgproc.polylines
import org.bytedeco.opencv.global.opencv_ximgproc.THINNING_ZHANGSUEN
import org.bytedeco.opencv.global.opencv_ximgproc.thinning

data class P(val x: Double, val y: Double)

class RoadDetector {
    fun sortPolyline(points: MutableList<P>): List<P> {
        val sorted = mutableListOf<P>()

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

    fun detectRoadPolyline(image: Mat): List<P> {
        // Load the input image.
        // Read the image into an OpenCV matrix.
        val sourceImage: Mat = image

        // Stop if the image could not be found or read.
        if (sourceImage.empty()) {
            throw IllegalArgumentException("Image not found: $image or Input image is empty")
        }

        // Show the original image to inspect the starting point.
        //imshow("Source Image", sourceImage)

        // 1.
        // Grayscale
        val gray = Mat()
        cvtColor(sourceImage, gray, COLOR_BGR2GRAY)
        //imshow("gray Image", gray)

        // 2.
        // Smooth: blur to reduce image noise and details
        val blurredImage = Mat()
        GaussianBlur(gray, blurredImage, Size(5, 5), 0.0)
        //imshow("blurred Image",blurredImage)

        // Threshold to create binary image
        val binaryImage = Mat()
        threshold(blurredImage, binaryImage, 170.0, 255.0, THRESH_BINARY)
        //imshow("Binary Image", binaryImage)

        // Closing to fill holes in the table region
        val kernel = getStructuringElement(MORPH_RECT, Size(3, 3))
        val closedImage = Mat()
        morphologyEx(binaryImage, closedImage, MORPH_CLOSE, kernel)
        //imshow("smooth + binary + Closed Image", closedImage)

        // 3. Find table contour (Largest contour = table)
        // and Table position extracted
        val contourDetectionImage = closedImage.clone()
        val tableContours = MatVector()
        findContours(contourDetectionImage, tableContours, RETR_EXTERNAL, CHAIN_APPROX_SIMPLE)

        val tableIndex = findLargestContourIndex(tableContours)
        if (tableIndex < 0) {
            throw IllegalStateException("No table contour found")
        }
        val tableContour = tableContours[tableIndex.toLong()]

        // 4.
        // Crop original image to table region
        //boundingRect() Calculates the smallest axis-aligned rectangle that completely encloses this contour.
        val tableRect = boundingRect(tableContour)
        //a cropped section from sourceImage.
        val tableImage = Mat(sourceImage, tableRect).clone()

        //imshow("Cropped Table Image", tableImage)

        // 5.
        // Compute scaling factor (real size vs pixel size)
        val realWidthCm = 90.0
        val realHeightCm = 50.0

        val scaleX = realWidthCm / tableRect.width()
        val scaleY = realHeightCm / tableRect.height()

        // 6.
        // Convert to HSV and segment RED line
        val hsvImage = Mat()
        cvtColor(tableImage, hsvImage, COLOR_BGR2HSV)
        //imshow("HSV Image", hsvImage)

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

        //Used to bridge small gaps in the red road mask.
        val roadKernel = getStructuringElement(MORPH_RECT, Size(3, 3))
        morphologyEx(redMask, redMask, MORPH_CLOSE, roadKernel)

        //imshow("Red Mask", redMask)

        // 7. Skeletonizing for Center line
        val skelImage = Mat()
        thinning(redMask, skelImage, THINNING_ZHANGSUEN)
        //imshow("skel image", skelImage)

        // 8.Road contour
        // Find contours of the red line
        val contours = MatVector()
        findContours(skelImage.clone(), contours, RETR_EXTERNAL, CHAIN_APPROX_NONE)
        println("Contours size found: " + contours.size())

        // Filter: keep only contours with many points (the long road)
        val roadContours = MatVector()

        for (i in 0 until contours.size().toInt()) {
            val c = contours[i.toLong()]

            // Only keep contours with many points (e.g. > 150)
            if (c.rows() > 200) {
                roadContours.push_back(c)
            }
        }

        // If nothing passed the filter → stop
        if (roadContours.size() == 0L) {
            throw IllegalStateException("No road contour found")
        }

        // Merge all remaining road contours
        val merged = Mat()
        opencv_core.vconcat(roadContours, merged)

        // 9.
        // Polyline approximation
        val polyline = Mat()
        approxPolyDP(merged, polyline, 5.0, false)

        // Draw polyline for visualization
        val polylineImage = tableImage.clone()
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

        imshow("Polyline Result", polylineImage)

        //10.
        // Convert polyline points to real-world coordinates and output
        val points = mutableListOf<P>()

        for (i in 0 until polyline.rows()) {

            val xPixel: Int
            val yPixel: Int

            // OpenCV approxPolyDP output is typically CV_32SC2 or CV_32FC2
            val point = polyline.ptr(i)

            // safest generic approach for Bytedeco:
            xPixel = point.getInt(0)
            yPixel = point.getInt(4)   // second int (because int = 4 bytes)

            val worldX = xPixel * scaleX
            val worldY = yPixel * scaleY

            points.add(P(worldX, worldY))
        }
        return sortPolyline(points.toMutableList())
    }
}

fun main() {
    val imagePath ="src/RoadDetection/resources/Road.png"
    val img: Mat = imread(imagePath)
    val detector = RoadDetector()
    val polyline = detector.detectRoadPolyline(img)

    polyline.forEachIndexed { i, p ->
        println("${i + 1}: (${p.x} cm, ${p.y} cm)")
    }
    waitKey(0)
}

