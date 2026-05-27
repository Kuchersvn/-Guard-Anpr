package com.example.guardanpr

import android.Manifest
import android.content.ContentValues
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.net.Uri
import android.os.Bundle
import android.provider.MediaStore
import android.util.Log
import android.view.View
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.exifinterface.media.ExifInterface
import androidx.lifecycle.lifecycleScope
import com.example.guardanpr.db.HistoryEntity
import com.example.guardanpr.db.PlateDatabase
import com.google.android.material.button.MaterialButton
import com.google.android.material.floatingactionbutton.FloatingActionButton
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.*
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors

class CameraActivity : AppCompatActivity() {

    private lateinit var previewView: PreviewView
    private lateinit var tvResult: TextView
    private lateinit var tvOwnerInfo: TextView
    private lateinit var tvTimestamp: TextView
    private lateinit var resultStatus: View
    private lateinit var btnCapture: FloatingActionButton
    private lateinit var btnBack: MaterialButton
    private lateinit var btnFlash: MaterialButton
    private lateinit var cameraExecutor: ExecutorService
    private lateinit var imageCapture: ImageCapture
    private lateinit var db: PlateDatabase

    private var flashMode = ImageCapture.FLASH_MODE_OFF
    private var isCameraReady = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_camera)

        previewView = findViewById(R.id.previewView)
        tvResult = findViewById(R.id.tvResult)
        tvOwnerInfo = findViewById(R.id.tvOwnerInfo)
        tvTimestamp = findViewById(R.id.tvTimestamp)
        resultStatus = findViewById(R.id.resultStatus)
        btnCapture = findViewById(R.id.btnCapture)
        btnBack = findViewById(R.id.btnBack)
        btnFlash = findViewById(R.id.btnFlash)

        db = PlateDatabase.getDatabase(this)
        cameraExecutor = Executors.newSingleThreadExecutor()

        btnBack.setOnClickListener { finish() }
        btnFlash.setOnClickListener { toggleFlash() }
        btnCapture.setOnClickListener { takePhoto() }

        flashMode = savedInstanceState?.getInt("flash_mode", ImageCapture.FLASH_MODE_OFF)
            ?: ImageCapture.FLASH_MODE_OFF

        if (allPermissionsGranted()) {
            startCamera()
        } else {
            ActivityCompat.requestPermissions(
                this,
                REQUIRED_PERMISSIONS,
                REQUEST_CODE_PERMISSIONS
            )
        }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putInt("flash_mode", flashMode)
    }

    // 🔦 Гарантированно рабочая вспышка — пересоздаём ImageCapture
    private fun toggleFlash() {
        if (!::imageCapture.isInitialized || !isCameraReady) {
            Toast.makeText(this, "Камера ещё не готова", Toast.LENGTH_SHORT).show()
            return
        }

        flashMode = if (flashMode == ImageCapture.FLASH_MODE_OFF) {
            ImageCapture.FLASH_MODE_ON
        } else {
            ImageCapture.FLASH_MODE_OFF
        }

        // Пересоздаём ImageCapture с новым режимом вспышки
        val newImageCapture = ImageCapture.Builder()
            .setTargetRotation(previewView.display.rotation)
            .setFlashMode(flashMode)
            .build()

        // Перепривязываем к камере — это гарантирует применение настроек
        val cameraProviderFuture = ProcessCameraProvider.getInstance(this)
        cameraProviderFuture.addListener({
            try {
                val cameraProvider = cameraProviderFuture.get()
                val preview = Preview.Builder().build().also {
                    it.setSurfaceProvider(previewView.surfaceProvider)
                }

                cameraProvider.unbindAll()
                cameraProvider.bindToLifecycle(
                    this,
                    CameraSelector.DEFAULT_BACK_CAMERA,
                    preview,
                    newImageCapture
                )
                imageCapture = newImageCapture
                updateFlashUI()
            } catch (e: Exception) {
                Log.e("Camera", "Ошибка переключения вспышки", e)
                Toast.makeText(this, "Не удалось изменить настройки вспышки", Toast.LENGTH_SHORT).show()
            }
        }, ContextCompat.getMainExecutor(this))
    }

    private fun updateFlashUI() {
        if (flashMode == ImageCapture.FLASH_MODE_ON) {
            btnFlash.setIconResource(R.drawable.ic_flash_on)
            btnFlash.strokeColor = ContextCompat.getColorStateList(this, android.R.color.holo_orange_light)
        } else {
            btnFlash.setIconResource(R.drawable.ic_flash)
            btnFlash.strokeColor = ContextCompat.getColorStateList(this, android.R.color.darker_gray)
        }
    }

    private fun startCamera() {
        val cameraProviderFuture = ProcessCameraProvider.getInstance(this)
        cameraProviderFuture.addListener({
            val cameraProvider = cameraProviderFuture.get()
            val preview = Preview.Builder().build().also {
                it.setSurfaceProvider(previewView.surfaceProvider)
            }

            imageCapture = ImageCapture.Builder()
                .setTargetRotation(previewView.display.rotation)
                .setFlashMode(flashMode)
                .build()

            try {
                cameraProvider.unbindAll()
                cameraProvider.bindToLifecycle(
                    this,
                    CameraSelector.DEFAULT_BACK_CAMERA,
                    preview,
                    imageCapture
                )
                isCameraReady = true
                updateFlashUI() // Применяем сохранённое состояние вспышки
            } catch (e: Exception) {
                Log.e("Camera", "Ошибка запуска камеры", e)
                Toast.makeText(this, "Ошибка камеры: ${e.message}", Toast.LENGTH_SHORT).show()
            }
        }, ContextCompat.getMainExecutor(this))
    }

    private fun takePhoto() {
        if (!::imageCapture.isInitialized || !isCameraReady) {
            Toast.makeText(this, "Камера ещё не готова", Toast.LENGTH_SHORT).show()
            return
        }

        val contentValues = ContentValues().apply {
            put(MediaStore.MediaColumns.DISPLAY_NAME, "photo_${System.currentTimeMillis()}")
            put(MediaStore.MediaColumns.MIME_TYPE, "image/jpeg")
            put(MediaStore.Images.Media.RELATIVE_PATH, "Pictures/GuardANPR")
        }

        val outputOptions = ImageCapture.OutputFileOptions.Builder(
            contentResolver,
            MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
            contentValues
        ).build()

        imageCapture.takePicture(
            outputOptions,
            ContextCompat.getMainExecutor(this),
            object : ImageCapture.OnImageSavedCallback {
                override fun onImageSaved(outputFileResults: ImageCapture.OutputFileResults) {
                    outputFileResults.savedUri?.let { uri ->
                        recognizeTextFromUri(uri)
                        Toast.makeText(this@CameraActivity, "Фото сохранено", Toast.LENGTH_SHORT).show()
                    } ?: run {
                        Toast.makeText(this@CameraActivity, "Ошибка сохранения", Toast.LENGTH_SHORT).show()
                    }
                }

                override fun onError(exception: ImageCaptureException) {
                    Log.e("Camera", "Ошибка фото", exception)
                    Toast.makeText(this@CameraActivity, "Ошибка: ${exception.message}", Toast.LENGTH_SHORT).show()
                }
            }
        )
    }

    private fun recognizeTextFromUri(uri: Uri) {
        val bitmap = loadRotatedBitmap(uri) ?: run {
            runOnUiThread {
                updateResultUI("Ошибка", "Не удалось загрузить фото", false, isError = true)
            }
            return
        }

        val image = InputImage.fromBitmap(bitmap, 0)
        val recognizer = TextRecognition.getClient(TextRecognizerOptions.Builder().build())

        runOnUiThread {
            tvTimestamp.text = SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date())
        }

        recognizer.process(image)
            .addOnSuccessListener { visionText ->
                val plate = extractLicensePlate(visionText.text)
                if (plate.isNotEmpty()) {
                    lifecycleScope.launch {
                        val plateEntity = db.plateDao().getByNumber(plate)
                        val ownerName = plateEntity?.ownerName ?: ""
                        val exists = plateEntity != null

                        db.historyDao().insert(
                            HistoryEntity(
                                plateNumber = plate,
                                ownerName = ownerName,
                                isAllowed = exists
                            )
                        )
                        updateResultUI(plate, ownerName, exists)
                    }
                } else {
                    updateResultUI("Номер не найден", "Попробуйте снова", false, isNotFound = true)
                }
            }
            .addOnFailureListener { e ->
                Log.e("OCR", "Ошибка OCR", e)
                updateResultUI("Ошибка", "Не удалось распознать", false, isError = true)
            }
    }

    private fun loadRotatedBitmap(uri: Uri): Bitmap? {
        return contentResolver.openInputStream(uri)?.use { stream ->
            val exif = contentResolver.openInputStream(uri)?.use { ExifInterface(it) }
            val orientation = exif?.getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)
                ?: ExifInterface.ORIENTATION_NORMAL

            val options = BitmapFactory.Options().apply {
                inPreferredConfig = Bitmap.Config.RGB_565
            }
            val bitmap = BitmapFactory.decodeStream(stream, null, options) ?: return null

            rotateBitmap(bitmap, orientation)
        }
    }

    private fun rotateBitmap(bitmap: Bitmap, orientation: Int): Bitmap {
        val matrix = Matrix()
        when (orientation) {
            ExifInterface.ORIENTATION_ROTATE_90 -> matrix.postRotate(90f)
            ExifInterface.ORIENTATION_ROTATE_180 -> matrix.postRotate(180f)
            ExifInterface.ORIENTATION_ROTATE_270 -> matrix.postRotate(270f)
            ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> matrix.postScale(-1f, 1f)
            ExifInterface.ORIENTATION_FLIP_VERTICAL -> matrix.postScale(1f, -1f)
        }
        return if (matrix.isIdentity) {
            bitmap
        } else {
            Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
        }
    }

    private fun updateResultUI(
        plate: String,
        owner: String,
        exists: Boolean,
        isNotFound: Boolean = false,
        isError: Boolean = false
    ) {
        when {
            isError -> {
                resultStatus.setBackgroundColor(0xFFFF3B30.toInt())
            }
            isNotFound -> {
                resultStatus.setBackgroundColor(0xFF6A7286.toInt())
            }
            exists -> {
                resultStatus.setBackgroundColor(0xFF00FFAA.toInt())
            }
            else -> {
                resultStatus.setBackgroundColor(0xFFFF3B30.toInt())
            }
        }
        tvResult.text = plate
        tvOwnerInfo.text = when {
            isError || isNotFound -> owner
            exists && owner.isNotBlank() -> owner
            exists -> "Владелец не указан"
            else -> "Доступ запрещён"
        }
    }

    private fun extractLicensePlate(text: String): String {
        val cleanedText = text.replace("\n", " ").replace("\\s+".toRegex(), " ").trim().uppercase()
        val regex = """[ABEKMHOPCTYX0-9]{6,9}""".toRegex()
        val candidates = regex.findAll(cleanedText).map { it.value }.toList()

        for (candidate in candidates) {
            if (candidate.matches("""[ABEKMHOPCTYX]\d{3}[ABEKMHOPCTYX]{2}\d{2,3}""".toRegex())) {
                return candidate
                    .replace("A", "А").replace("B", "В").replace("E", "Е")
                    .replace("K", "К").replace("M", "М").replace("H", "Н")
                    .replace("O", "О").replace("P", "Р").replace("C", "С")
                    .replace("T", "Т").replace("Y", "У").replace("X", "Х")
            }
        }
        return ""
    }

    private fun allPermissionsGranted() = REQUIRED_PERMISSIONS.all {
        ContextCompat.checkSelfPermission(baseContext, it) == PackageManager.PERMISSION_GRANTED
    }

    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<String>,
        grantResults: IntArray
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == REQUEST_CODE_PERMISSIONS) {
            if (allPermissionsGranted()) {
                startCamera()
            } else {
                Toast.makeText(this, "Требуется доступ к камере", Toast.LENGTH_SHORT).show()
                finish()
            }
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        cameraExecutor.shutdown()
    }

    companion object {
        private const val REQUEST_CODE_PERMISSIONS = 10
        private val REQUIRED_PERMISSIONS = arrayOf(Manifest.permission.CAMERA)
    }
}