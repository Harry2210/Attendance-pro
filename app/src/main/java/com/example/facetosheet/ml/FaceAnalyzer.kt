package com.example.facetosheet.ml

import android.graphics.*
import android.util.Log
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageProxy
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.face.Face
import com.google.mlkit.vision.face.FaceDetection
import com.google.mlkit.vision.face.FaceDetectorOptions
import java.io.ByteArrayOutputStream
import kotlin.math.abs

class FaceAnalyzer(
    private val onFaceDetected: (Bitmap) -> Unit
) : ImageAnalysis.Analyzer {

    private val options = FaceDetectorOptions.Builder()
        .setPerformanceMode(FaceDetectorOptions.PERFORMANCE_MODE_FAST)
        .setLandmarkMode(FaceDetectorOptions.LANDMARK_MODE_ALL)
        .setClassificationMode(FaceDetectorOptions.CLASSIFICATION_MODE_ALL) // Needed for eye open check
        .setMinFaceSize(0.15f)
        .build()

    private val detector = FaceDetection.getClient(options)
    private var isProcessing = false
    
    // Liveness detection variables
    private var lastBlinkTime = 0L
    private var hasBlinked = false
    private var faceDetectedStartTime = 0L
    private val requiredDuration = 600L

    @androidx.annotation.OptIn(androidx.camera.core.ExperimentalGetImage::class)
    override fun analyze(imageProxy: ImageProxy) {
        if (isProcessing) {
            imageProxy.close()
            return
        }

        val mediaImage = imageProxy.image
        if (mediaImage != null) {
            isProcessing = true
            val rotationDegrees = imageProxy.imageInfo.rotationDegrees
            val image = InputImage.fromMediaImage(mediaImage, rotationDegrees)
            
            detector.process(image)
                .addOnSuccessListener { faces ->
                    val face = faces.maxByOrNull { it.boundingBox.width() * it.boundingBox.height() }
                    
                    if (face != null && isFaceStable(face)) {
                        // Check for liveness: Blinking or small head movements
                        checkLiveness(face)

                        if (faceDetectedStartTime == 0L) {
                            faceDetectedStartTime = System.currentTimeMillis()
                        }
                        
                        val elapsedTime = System.currentTimeMillis() - faceDetectedStartTime
                        // Only capture if duration met AND we've seen a blink or movement (optional, but eye check is safer)
                        if (elapsedTime >= requiredDuration && (hasBlinked || isMoving(face))) {
                            val fullBitmap = imageProxy.toBitmapCorrected()
                            if (fullBitmap != null) {
                                val croppedFace = cropFace(fullBitmap, face)
                                onFaceDetected(croppedFace)
                                faceDetectedStartTime = 0L
                                hasBlinked = false // Reset for next person
                            }
                        }
                    } else {
                        faceDetectedStartTime = 0L 
                        hasBlinked = false
                    }
                }
                .addOnFailureListener {
                    faceDetectedStartTime = 0L
                }
                .addOnCompleteListener {
                    isProcessing = false
                    imageProxy.close()
                }
        } else {
            imageProxy.close()
        }
    }

    private fun checkLiveness(face: Face) {
        val leftEyeOpen = face.leftEyeOpenProbability ?: 1.0f
        val rightEyeOpen = face.rightEyeOpenProbability ?: 1.0f
        
        // If eyes are closed (prob < 0.2), we consider it a potential blink
        if (leftEyeOpen < 0.2f || rightEyeOpen < 0.2f) {
            hasBlinked = true
        }
    }

    private var lastEulerY = 0f
    private fun isMoving(face: Face): Boolean {
        val currentY = face.headEulerAngleY
        val diff = abs(currentY - lastEulerY)
        lastEulerY = currentY
        return diff > 0.5f // Tiny natural micro-movements of a real human
    }

    private fun isFaceStable(face: Face): Boolean {
        return Math.abs(face.headEulerAngleY) < 10 && Math.abs(face.headEulerAngleX) < 10
    }

    private fun cropFace(bitmap: Bitmap, face: Face): Bitmap {
        val box = face.boundingBox
        val paddingWidth = (box.width() * 0.20f).toInt()
        val paddingHeight = (box.height() * 0.20f).toInt()
        
        val left = (box.left - paddingWidth).coerceAtLeast(0)
        val top = (box.top - paddingHeight).coerceAtLeast(0)
        val right = (box.right + paddingWidth).coerceAtMost(bitmap.width)
        val bottom = (box.bottom + paddingHeight).coerceAtMost(bitmap.height)
        
        val width = right - left
        val height = bottom - top
        
        return if (width > 0 && height > 0) {
            Bitmap.createBitmap(bitmap, left, top, width, height)
        } else {
            bitmap
        }
    }

    private fun ImageProxy.toBitmapCorrected(): Bitmap? {
        val nv21 = yuv420888ToNv21(this)
        val yuvImage = YuvImage(nv21, ImageFormat.NV21, width, height, null)
        val out = ByteArrayOutputStream()
        yuvImage.compressToJpeg(Rect(0, 0, width, height), 100, out)
        val imageBytes = out.toByteArray()
        val rawBitmap = BitmapFactory.decodeByteArray(imageBytes, 0, imageBytes.size) ?: return null

        val matrix = Matrix()
        matrix.postRotate(imageInfo.rotationDegrees.toFloat())
        matrix.postScale(-1f, 1f)
        val finalBitmap = Bitmap.createBitmap(rawBitmap, 0, 0, rawBitmap.width, rawBitmap.height, matrix, true)
        
        return finalBitmap
    }

    private fun yuv420888ToNv21(image: ImageProxy): ByteArray {
        val yBuffer = image.planes[0].buffer
        val uBuffer = image.planes[1].buffer
        val vBuffer = image.planes[2].buffer
        val ySize = yBuffer.remaining()
        val uSize = uBuffer.remaining()
        val vSize = vBuffer.remaining()
        val nv21 = ByteArray(ySize + uSize + vSize)
        yBuffer.get(nv21, 0, ySize)
        vBuffer.get(nv21, ySize, vSize)
        uBuffer.get(nv21, ySize + vSize, uSize)
        return nv21
    }
}
