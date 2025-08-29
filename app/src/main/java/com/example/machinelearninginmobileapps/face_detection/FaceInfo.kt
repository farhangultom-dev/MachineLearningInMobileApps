package com.example.machinelearninginmobileapps.face_detection

import android.graphics.Rect
import android.graphics.RectF

data class FaceInfo (
    val imageWidth: Int,
    val imageHeight: Int,
    val faceBox: Rect,
    val mouthBox: RectF,
    val isYawning: Boolean,
    val leftEyeOpenProbability: Float,
    val rightEyeOpenProbability: Float,
    val leftEyeRect: RectF?,
    val rightEyeRect: RectF?
)