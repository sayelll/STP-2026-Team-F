package RoadDetection.JavaCV

import org.bytedeco.opencv.global.opencv_core.CV_8UC1
import org.bytedeco.opencv.global.opencv_core.add
import org.bytedeco.opencv.global.opencv_highgui.imshow
import org.bytedeco.opencv.global.opencv_highgui.waitKey
import org.bytedeco.opencv.global.opencv_imgcodecs.imread
import org.bytedeco.opencv.global.opencv_imgproc.CHAIN_APPROX_SIMPLE
import org.bytedeco.opencv.global.opencv_imgproc.COLOR_BGR2GRAY
import org.bytedeco.opencv.global.opencv_imgproc.COLOR_BGR2HSV
import org.bytedeco.opencv.global.opencv_imgproc.GaussianBlur
import org.bytedeco.opencv.global.opencv_imgproc.MORPH_CLOSE
import org.bytedeco.opencv.global.opencv_imgproc.MORPH_RECT
import org.bytedeco.opencv.global.opencv_imgproc.RETR_LIST
import org.bytedeco.opencv.global.opencv_imgproc.THRESH_BINARY
import org.bytedeco.opencv.global.opencv_imgproc.boundingRect
import org.bytedeco.opencv.global.opencv_imgproc.cvtColor
import org.bytedeco.opencv.global.opencv_imgproc.dilate
import org.bytedeco.opencv.global.opencv_imgproc.findContours
import org.bytedeco.opencv.global.opencv_imgproc.getStructuringElement
import org.bytedeco.opencv.global.opencv_imgproc.morphologyEx
import org.bytedeco.opencv.global.opencv_imgproc.threshold
import org.bytedeco.opencv.opencv_core.Mat
import org.bytedeco.opencv.opencv_core.MatVector
import org.bytedeco.opencv.opencv_core.Scalar
import org.bytedeco.opencv.opencv_core.Size
import org.bytedeco.opencv.global.opencv_core.inRange
import org.bytedeco.opencv.global.opencv_imgproc.RETR_EXTERNAL
import org.bytedeco.opencv.global.opencv_imgproc.approxPolyDP
import org.bytedeco.opencv.global.opencv_imgproc.polylines

fun main() {
    // Load the input image.
    val imagePath = "src/RoadDetection/resources/Road.png"


    // Read the image into an OpenCV matrix.
    val sourceImage: Mat = imread(imagePath)

    // Stop if the image could not be found or read.
    if (sourceImage.empty()) {
        println("Image could not be loaded at: $imagePath")
        return
    }

    // Show the original image to inspect the starting point.
    imshow("Source Image", sourceImage)

    // 1.
    // Grayscale
    val gray = Mat()
    cvtColor(sourceImage,gray,COLOR_BGR2GRAY)
    imshow("gray Image", gray)

    // 2.
    // Smooth: blur to reduce noise
    val blurredImage = Mat()
    GaussianBlur(gray, blurredImage, Size(5,5),0.0)
    //imshow("blurred Image",blurredImage)

    // Threshold to create binary image
    val binaryImage = Mat()
    threshold(blurredImage,binaryImage,137.0,255.0,THRESH_BINARY)
    //imshow("Binary Image", binaryImage)

    // Closing to fill holes in the table region
    val kernel = getStructuringElement(MORPH_RECT, Size(7, 7))
    val closedImage = Mat()
    morphologyEx(binaryImage, closedImage, MORPH_CLOSE, kernel)
    imshow("smooth + binary + Closed Image", closedImage)

    // 3. Find table contour (largest contour)
    val contourDetectionImage = closedImage.clone()
    val tableContours = MatVector()
    findContours(contourDetectionImage,tableContours,RETR_LIST,CHAIN_APPROX_SIMPLE)

    val tableIndex = findLargestContourIndex(tableContours)
    if(tableIndex < 0) {
        println("No table contour found")
        return
    }
    val tableContour = tableContours[tableIndex.toLong()]

    // 4.
    // Crop original image to table region
    val tableRect = boundingRect(tableContour)
    val tableImage = Mat(sourceImage, tableRect).clone()

    imshow("Cropped Table Image", tableImage)

    // 5.
    // Compute scaling factor (real size vs pixel size)
    val realWidthCm = 90.0
    val realHeightCm = 50.0

    val scaleX = realWidthCm / tableRect.width()
    val scaleY = realHeightCm / tableRect.height()

    val modelScale = 1.0 / 250.0

    // 6.
    // Convert to HSV and segment RED line
    val hsvImage = Mat()
    cvtColor(tableImage, hsvImage, COLOR_BGR2HSV)
    imshow("HSV Image", hsvImage)

    // Extract red regions from the HSV image.
    val lowerRedMask = Mat()
    val upperRedMask = Mat()

    val lowerRedRange1 = Mat(hsvImage.size(), hsvImage.type(), Scalar(0.0, 5.0, 5.0, 0.0))
    val upperRedRange1 = Mat(hsvImage.size(), hsvImage.type(), Scalar(10.0, 255.0, 255.0, 0.0))

    val lowerRedRange2 = Mat(hsvImage.size(), hsvImage.type(), Scalar(170.0, 5.0, 5.0, 0.0))
    val upperRedRange2 = Mat(hsvImage.size(), hsvImage.type(), Scalar(180.0, 255.0, 255.0, 0.0))

    inRange(hsvImage, lowerRedRange1, upperRedRange1, lowerRedMask)
    inRange(hsvImage, lowerRedRange2, upperRedRange2, upperRedMask)
    val redMask = Mat(hsvImage.rows(), hsvImage.cols(), CV_8UC1)
    add(lowerRedMask, upperRedMask, redMask)

    // Strengthen the thin red line
    dilate(redMask, redMask, getStructuringElement(MORPH_RECT, Size(3, 3)))

    imshow("Red Mask", redMask)
    // 7.
    // Find contours of the red line
    val contours = MatVector()
    findContours(redMask.clone(), contours, RETR_EXTERNAL, CHAIN_APPROX_SIMPLE)

    val largestContourIndex = findLargestContourIndex(contours)
    if (largestContourIndex < 0) {
        println("No red line contour found.")
        return
    }

    val contour = contours[largestContourIndex.toLong()]
    // 8. Skeletonizing

    // 9.
    // Polyline approximation
    val polyline = Mat()

    approxPolyDP(contour, polyline, 5.0, true)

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
    // Convert polyline points to real-world coordinates in jeson
    // to do


    waitKey(0)

}

