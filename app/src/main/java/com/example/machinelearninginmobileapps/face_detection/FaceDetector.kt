package com.example.machinelearninginmobileapps.face_detection

import android.graphics.PointF
import android.graphics.RectF
import androidx.camera.core.ExperimentalGetImage
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageProxy
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.face.Face
import com.google.mlkit.vision.face.FaceContour
import com.google.mlkit.vision.face.FaceDetection
import com.google.mlkit.vision.face.FaceDetectorOptions


@OptIn(ExperimentalGetImage::class)
class FaceDetector(
    private val onFaceDetected: (faceInfo:FaceInfo) -> Unit,
    private val onFailureDetected: (throwable: Throwable) -> Unit
) : ImageAnalysis.Analyzer
{
    // Setup Config Face Detector
    private val faceDetectorOption = FaceDetectorOptions.Builder()
        .setPerformanceMode(FaceDetectorOptions.PERFORMANCE_MODE_FAST)
        .setLandmarkMode(FaceDetectorOptions.LANDMARK_MODE_ALL)
        .setContourMode(FaceDetectorOptions.CONTOUR_MODE_ALL)
        .setClassificationMode(FaceDetectorOptions.CLASSIFICATION_MODE_ALL)
        .build()

    private val faceDetector = FaceDetection.getClient(faceDetectorOption)

    override fun analyze(imageProxy: ImageProxy) {
        try {
            val image = imageProxy.image ?: return
            val imageWidth = image.width
            val imageHeight = image.height

            val inputImage = InputImage.fromMediaImage(
                image,
                imageProxy.imageInfo.rotationDegrees
            )

            //run process inference
            faceDetector.process(inputImage)
                .addOnSuccessListener { faces ->
                    for(face in faces) {

                        // Extract the left and right eye bounding box based on contour
                        val leftEyeContour = face.getContour(FaceContour.LEFT_EYE)?.points
                        val rightEyeContour = face.getContour(FaceContour.RIGHT_EYE)?.points

                        val leftEyeRect = getEyeBoundingBox(leftEyeContour)
                        val rightEyeRect = getEyeBoundingBox(rightEyeContour)

                        onFaceDetected(
                            FaceInfo(
                                imageWidth = imageWidth,
                                imageHeight = imageHeight,
                                faceBox = face.boundingBox,
                                mouthBox = getMouthRect(face),
                                isYawning = isYawning(face),
                                leftEyeOpenProbability = leftEyeProbability(face),
                                rightEyeOpenProbability = rightEyeProbability(face),
                                leftEyeRect = leftEyeRect,
                                rightEyeRect = rightEyeRect
                            )
                        )
                    }
                }
                .addOnFailureListener {
                    onFailureDetected(it)
                }
                .addOnCompleteListener {
                    imageProxy.close()
                }
        }catch (throwable: Throwable){
            imageProxy.close()
            onFailureDetected(throwable)
        }
    }

    // Get bounding box around the eye based on contour points
    private fun getEyeBoundingBox(contourPoints: List<PointF>?): RectF? {
        if (contourPoints.isNullOrEmpty()) return null

        var left = Float.MAX_VALUE
        var right = Float.MIN_VALUE
        var top = Float.MAX_VALUE
        var bottom = Float.MIN_VALUE

        contourPoints.forEach {
            if (it.x < left) left = it.x
            if (it.x > right) right = it.x
            if (it.y < top) top = it.y
            if (it.y > bottom) bottom = it.y
        }

        // Return the bounding box around the eye
        return RectF(left, top, right, bottom)
    }

    //check probability left eye closed from classification
    private fun leftEyeProbability(face: Face): Float {
        var probability = 0.0F
        if (face.leftEyeOpenProbability != null) {
            val leftEyeOpenProb = face.leftEyeOpenProbability
            probability = leftEyeOpenProb!!
        }
        return probability
    }

    //check probability right eye closed from classification
    private fun rightEyeProbability(face: Face): Float {
        var probability = 0.0F
        if (face.rightEyeOpenProbability != null) {
            val rightEyeOpenProb = face.rightEyeOpenProbability
            probability = rightEyeOpenProb!!
        }
        return probability
    }

    //    step
    //    get bottom side from upper lip and top side from bottom lip
    //    get middle point each points
    //    find difference between point bottom and top side
    //    if difference larger than threshold, we take that as yawning
    //    Note : this approach not for production because just a simulation for learning purpose
    private fun isYawning(face: Face): Boolean {
        val upperLipBottomPointList = face.getContour(FaceContour.UPPER_LIP_BOTTOM)?.points
        val lowerLipTopPointList = face.getContour(FaceContour.LOWER_LIP_TOP)?.points

        if(upperLipBottomPointList == null || lowerLipTopPointList == null) return false

        val upperLip = upperLipBottomPointList[upperLipBottomPointList.size / 2]
        val lowerLip = lowerLipTopPointList[lowerLipTopPointList.size / 2]
        val diff = lowerLip.y - upperLip.y

        return diff >= 25
    }

    //    step
    //    get top side upper lips and bottom side lower lips points
    //    combine all point
    //    get the most left, top, right, bottom points from combine points
    private fun getMouthRect(face: Face): RectF {
        val upperLipTopPointList = face.getContour(FaceContour.UPPER_LIP_TOP)?.points.orEmpty()
        val lowerLipBottomPointList = face.getContour(FaceContour.LOWER_LIP_BOTTOM)?.points.orEmpty()

        val mouthPoints = upperLipTopPointList + lowerLipBottomPointList

        var left = Float.MAX_VALUE
        var right = Float.MIN_VALUE
        var top = Float.MAX_VALUE
        var bottom = Float.MIN_VALUE

        mouthPoints.forEach {
            if (it.x < left) {
                left = it.x
            }

            if (it.x > right) {
                right = it.x
            }

            if (it.y < top) {
                top = it.y
            }

            if (it.y > bottom) {
                bottom = it.y
            }
        }

        return RectF(
            left,
            top,
            right,
            bottom
        )
    }

    fun close() {
        faceDetector.close()
    }
}