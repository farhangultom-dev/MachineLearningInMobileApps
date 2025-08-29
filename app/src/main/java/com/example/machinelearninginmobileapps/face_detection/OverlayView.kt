package com.example.machinelearninginmobileapps.face_detection

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.RectF
import android.util.AttributeSet
import android.view.View
import androidx.core.content.ContextCompat
import com.example.machinelearninginmobileapps.R

class OverlayView @JvmOverloads constructor(
    context: Context,
    attributeSet: AttributeSet? = null,
): View(context, attributeSet) {

    //Resource Bitmap
    private val yawningBitmap = BitmapFactory.decodeResource(context.resources, R.drawable.ic_yawning)
    private val eyeClosedBitmap = BitmapFactory.decodeResource(context.resources, R.drawable.ic_sleep_image)

    //Helper Scaling
    private var scaleX = 1f
    private var scaleY = 1f

    //Bounding Box
    private var boundingBox: Rect? = null
    private var mouthRect: RectF? = null
    private var leftEyeRect: RectF? = null
    private var rightEyeRect: RectF? = null

    //Flagging Eyes Closed
    private var leftEyeClosed: Boolean? = false
    private var rightEyeClosed: Boolean? = false

    //Paint
    private val rectPaint = Paint().apply {
        style = Paint.Style.STROKE
        color = Color.RED
        strokeWidth = 10f
    }

    private val boardPaint = Paint().apply {
        color = ContextCompat.getColor(context, R.color.primaryColor)
    }

    private val backBoardPaint = Paint().apply {
        color = ContextCompat.getColor(context, R.color.secondaryColor)
    }

    private val textPaint = Paint(Paint.FAKE_BOLD_TEXT_FLAG).apply {
        color = Color.WHITE
        textSize = 40f
    }

    //Public flagging and Properties
    var isMirror: Boolean = true

    var text: String = "Bro sedang tertidur"

    //Public Functions
    fun setFaceInfo(faceInfo: FaceInfo) {
        this.boundingBox = faceInfo.faceBox
        this.mouthRect = if (faceInfo.isYawning) faceInfo.mouthBox else null
        this.leftEyeRect = faceInfo.leftEyeRect
        this.rightEyeRect = faceInfo.rightEyeRect

        // Use eye open probabilities to determine if eyes are closed
        this.leftEyeClosed = faceInfo.leftEyeOpenProbability < 0.6f
        this.rightEyeClosed = faceInfo.rightEyeOpenProbability < 0.6f

        scaleX = width / faceInfo.imageHeight.toFloat()
        scaleY = height / faceInfo.imageWidth.toFloat()
        invalidate()
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)

        drawFaceBox(canvas)
        drawIconMouthYawning(canvas)

        // Show the icon if both eyes are closed
        if (leftEyeClosed!! && rightEyeClosed!!) {
            showEyeClosedIcons(canvas)
        }
    }

    private fun drawFaceBox(canvas: Canvas) {
        boundingBox?.getScaledRect()?.apply {
            // Draw Face Box
            canvas.drawRect(
                left,
                top,
                right,
                bottom,
                rectPaint
            )
        }
    }

    private fun drawIconMouthYawning(canvas: Canvas) {
        //Draw Icon Yawning
        mouthRect?.getScaledRect()?.apply {
            val scaledCensored = Bitmap.createScaledBitmap(
                yawningBitmap,
                ((right - left) * 1.2).toInt(),
                ((bottom - top) * 1.2).toInt(),
                false
            )


            canvas.drawBitmap(
                scaledCensored,
                left,
                top,
                null
            )
        }

    }

    private fun showEyeClosedIcons(canvas: Canvas) {
        // Draw eye closed icon if both eyes are closed
        leftEyeRect?.getScaledRect()?.apply {
            val scaledIcon = Bitmap.createScaledBitmap(
                eyeClosedBitmap,
                ((right - left) * 1.2).toInt(),
                ((bottom - top) * 4.0).toInt(),
                false
            )
            canvas.drawBitmap(scaledIcon, left, top, null)
        }

        rightEyeRect?.getScaledRect()?.apply {
            val scaledIcon = Bitmap.createScaledBitmap(
                eyeClosedBitmap,
                ((right - left) * 1.2).toInt(),
                ((bottom - top) * 4.0).toInt(),
                false
            )
            canvas.drawBitmap(scaledIcon, left, top, null)
        }

        // Draw Box message because eyes are closed
        boundingBox?.getScaledRect()?.apply {
            //Draw board
            val topBoard = top - 300
            val bottomBoard = top

            canvas.drawRect(
                left + 15,
                topBoard + 15,
                right + 15,
                bottomBoard + 15,
                backBoardPaint
            )

            canvas.drawRect(
                left,
                topBoard,
                right,
                bottomBoard,
                boardPaint
            )

            //draw text
            val bound = Rect()
            textPaint.getTextBounds(text, 0, text.length, bound)

            val x = left + ((right - left) / 2) - bound.centerX()
            val y = topBoard + ((bottomBoard - topBoard) / 2) - bound.centerY()

            canvas.drawText(
                text,
                x,
                y,
                textPaint,
            )
        }
    }

    //Rescaling coordinate based on width & height of both image & overlay view.
    //if using front camera, we should mirror the coordinate.
    private fun RectF.getScaledRect(): RectF = RectF(
        if (isMirror) width - ((right) * scaleX) else (left) * scaleX,
        (top) * scaleY,
        if (isMirror) width - ((left) * scaleX) else (right) * scaleX,
        (bottom) * scaleY,
    )

    private fun Rect.getScaledRect(): RectF = RectF(this).getScaledRect()
}