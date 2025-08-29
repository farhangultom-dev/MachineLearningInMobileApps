package com.example.machinelearninginmobileapps.face_detection

import android.os.Bundle
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.concurrent.futures.await
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.lifecycle.lifecycleScope
import com.example.machinelearninginmobileapps.R
import com.example.machinelearninginmobileapps.databinding.ActivityFaceDetectionBinding
import com.example.machinelearninginmobileapps.helper.CameraPermissionHelper
import kotlinx.coroutines.launch
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors

class FaceDetectionActivity : AppCompatActivity() {
    private lateinit var binding: ActivityFaceDetectionBinding
    private lateinit var analyzerService: ExecutorService

    private val requestPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ){ isAllowed ->
        if (isAllowed){
            startCamera()
        }else{
            showMessage("Camera permission not granted")
        }
    }

    private val cameraPermissionHelper = CameraPermissionHelper(this@FaceDetectionActivity)

    private val faceDetector = FaceDetector(
        onFaceDetected = { faceInfo ->
            binding.overlay.setFaceInfo(faceInfo)
        },
        onFailureDetected = { throwable ->
            showMessage("Something went wrong when detecting face error: $throwable")
        }
    )

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        binding = ActivityFaceDetectionBinding.inflate(layoutInflater)
        setContentView(binding.root)
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        if (cameraPermissionHelper.allPermissionsGranted()) {
            startCamera()
        } else {
            requestPermissionLauncher.launch(android.Manifest.permission.CAMERA)
        }
    }

    //setup and config cameraX with analyzer
    private fun startCamera(){
        analyzerService = Executors.newSingleThreadExecutor()

        binding.preview.post {
            lifecycleScope.launch {

                val cameraProvider = ProcessCameraProvider.getInstance(this@FaceDetectionActivity).await()

                //setup camera preview
                val preview = Preview.Builder()
                    .build()
                    .also {
                        it.setSurfaceProvider(binding.preview.surfaceProvider)
                    }

                //setup analyzer for face detection
                val imageAnalysis = ImageAnalysis.Builder()
                    .setTargetRotation(binding.preview.display.rotation)
                    .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                    .build()

                imageAnalysis.setAnalyzer(analyzerService, faceDetector)

                //setup camera
                val cameraSelector = CameraSelector.DEFAULT_FRONT_CAMERA

                binding.overlay.isMirror = when (cameraSelector.lensFacing) {
                    CameraSelector.LENS_FACING_BACK -> false
                    else -> true
                }

                try {
                    //unbind use case before rebinding
                    cameraProvider.unbindAll()

                    //bind use case to camera
                    cameraProvider.bindToLifecycle(
                        this@FaceDetectionActivity,
                        cameraSelector,
                        preview,
                        imageAnalysis
                    )

                } catch(throwable: Throwable) {
                    showMessage("Error when starting camera.")
                }
            }
        }
    }

    private fun showMessage(message: String) {
        Toast.makeText(this@FaceDetectionActivity, message, Toast.LENGTH_SHORT).show()
    }

    override fun onDestroy() {
        super.onDestroy()
        analyzerService.shutdown()
        faceDetector.close()
    }
}