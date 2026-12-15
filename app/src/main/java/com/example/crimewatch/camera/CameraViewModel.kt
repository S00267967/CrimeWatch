package com.example.crimewatch.camera

import android.content.Context
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.Preview
import androidx.camera.core.SurfaceRequest
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.lifecycle.awaitInstance
import androidx.core.content.ContextCompat
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.ViewModel
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.io.File

/*
 * CAMERA VIEWMODEL
 * Follows the pattern in Google's "Use CameraX with Jetpack Compose" guide:
 * the Preview use case publishes each SurfaceRequest to a StateFlow, and the
 * screen hands it to CameraXViewfinder to draw the live camera image.
 * A second use case, ImageCapture, takes the photo and saves it to a file.
 */
class CameraViewModel : ViewModel() {

    // The surface CameraX wants to draw the preview on (null until the camera starts)
    private val _surfaceRequest = MutableStateFlow<SurfaceRequest?>(null)
    val surfaceRequest: StateFlow<SurfaceRequest?> = _surfaceRequest.asStateFlow()

    // True while a photo is being saved, so the button can't be pressed twice
    private val _isCapturing = MutableStateFlow(false)
    val isCapturing: StateFlow<Boolean> = _isCapturing.asStateFlow()

    // Error message to show on screen, or null
    private val _errorMessage = MutableStateFlow<String?>(null)
    val errorMessage: StateFlow<String?> = _errorMessage.asStateFlow()

    // USE CASE 1: live preview
    private val previewUseCase = Preview.Builder().build().apply {
        setSurfaceProvider { newSurfaceRequest ->
            _surfaceRequest.value = newSurfaceRequest
        }
    }

    // USE CASE 2: still photo capture
    private val imageCaptureUseCase = ImageCapture.Builder()
        .setCaptureMode(ImageCapture.CAPTURE_MODE_MINIMIZE_LATENCY)
        .build()

    /*
     * LIGHT SENSOR EFFECT: turns the flash on for low-light photos.
     * (Ignored by CameraX on cameras without a flash unit.)
     */
    fun setLowLightFlash(lowLight: Boolean) {
        imageCaptureUseCase.flashMode =
            if (lowLight) ImageCapture.FLASH_MODE_ON else ImageCapture.FLASH_MODE_OFF
    }

    /*
     * Connects both use cases to the back camera for as long as the screen is
     * visible. awaitCancellation() keeps the camera open until the screen
     * leaves, then the finally block releases it.
     */
    suspend fun bindToCamera(appContext: Context, lifecycleOwner: LifecycleOwner) {
        val cameraProvider = ProcessCameraProvider.awaitInstance(appContext)
        try {
            cameraProvider.bindToLifecycle(
                lifecycleOwner,
                CameraSelector.DEFAULT_BACK_CAMERA,
                previewUseCase,
                imageCaptureUseCase
            )
            _errorMessage.value = null
        } catch (e: Exception) {
            // e.g. the device has no back camera
            _errorMessage.value = "The camera could not be started."
            return
        }

        try {
            awaitCancellation()
        } finally {
            cameraProvider.unbindAll()
            _surfaceRequest.value = null
        }
    }

    /*
     * Takes a photo and saves it as a JPEG in the app's private storage
     * (filesDir/photos), so no storage permission is needed.
     * rotation = the current screen rotation, so landscape photos are saved
     * the right way round.
     */
    fun takePhoto(
        context: Context,
        rotation: Int,
        onSaved: (photoPath: String) -> Unit
    ) {
        if (_isCapturing.value) return
        _isCapturing.value = true

        val photoDir = File(context.filesDir, "photos").apply { mkdirs() }
        val photoFile = File(photoDir, "report_${System.currentTimeMillis()}.jpg")
        val outputOptions = ImageCapture.OutputFileOptions.Builder(photoFile).build()

        imageCaptureUseCase.targetRotation = rotation
        imageCaptureUseCase.takePicture(
            outputOptions,
            ContextCompat.getMainExecutor(context),
            object : ImageCapture.OnImageSavedCallback {
                override fun onImageSaved(output: ImageCapture.OutputFileResults) {
                    _isCapturing.value = false
                    onSaved(photoFile.absolutePath)
                }

                override fun onError(exception: ImageCaptureException) {
                    _isCapturing.value = false
                    photoFile.delete()
                    _errorMessage.value = "Photo could not be saved. Try again."
                }
            }
        )
    }
}
