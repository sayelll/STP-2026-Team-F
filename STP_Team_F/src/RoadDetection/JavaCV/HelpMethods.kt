package RoadDetection.JavaCV

import org.bytedeco.opencv.global.opencv_core.CV_16SC1
import org.bytedeco.opencv.global.opencv_core.CV_16SC3
import org.bytedeco.opencv.global.opencv_core.CV_16SC4
import org.bytedeco.opencv.global.opencv_core.CV_64FC1
import org.bytedeco.opencv.global.opencv_core.add
import org.bytedeco.opencv.global.opencv_core.randn
import org.bytedeco.opencv.global.opencv_imgproc.contourArea
import org.bytedeco.opencv.opencv_core.Mat
import org.bytedeco.opencv.opencv_core.MatVector
import org.bytedeco.opencv.opencv_core.Scalar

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
