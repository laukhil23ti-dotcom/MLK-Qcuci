package com.example.mlk_pocari

import android.Manifest
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Bundle
import android.view.MenuItem
import android.view.View
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import com.example.mlk_pocari.databinding.ActivityCameraQrBinding
import com.google.zxing.BarcodeFormat
import com.journeyapps.barcodescanner.BarcodeEncoder
import com.journeyapps.barcodescanner.ScanContract
import com.journeyapps.barcodescanner.ScanOptions
import java.io.File

class CameraQrActivity : AppCompatActivity() {

    private lateinit var binding: ActivityCameraQrBinding

    private var currentPhotoUri: Uri? = null
    private var photoFile: File? = null

    // 1. Activity Result Launcher for Camera Capture
    private val takePictureLauncher =
        registerForActivityResult(ActivityResultContracts.TakePicture()) { success ->
            if (success && (currentPhotoUri != null)) {
                binding.imgCapturedPhoto.setImageURI(currentPhotoUri)
                binding.tvPhotoPath.text = getString(R.string.photo_uri_format, currentPhotoUri.toString())
                Toast.makeText(this, getString(R.string.camera_photo_saved), Toast.LENGTH_SHORT).show()
            } else {
                Toast.makeText(this, "Pengambilan foto dibatalkan", Toast.LENGTH_SHORT).show()
            }
        }

    // 2. Camera Permission Launcher for Taking Photo
    private val requestCameraPermissionForPhoto =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { isGranted ->
            if (isGranted) {
                launchCameraForPhoto()
            } else {
                Toast.makeText(this, getString(R.string.camera_perm_denied), Toast.LENGTH_LONG).show()
            }
        }

    // 3. Camera Permission Launcher for QR Scanner
    private val requestCameraPermissionForScan =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { isGranted ->
            if (isGranted) {
                launchQrScanner()
            } else {
                Toast.makeText(this, getString(R.string.camera_perm_denied), Toast.LENGTH_LONG).show()
            }
        }

    // 4. Activity Result Launcher for QR Code Scanner
    private val qrScanLauncher =
        registerForActivityResult(ScanContract()) { result ->
            if (result.contents == null) {
                Toast.makeText(this, "Pemindaian QR dibatalkan", Toast.LENGTH_SHORT).show()
            } else {
                val payload = result.contents
                binding.tvScanResult.text = payload
                Toast.makeText(this, "Berhasil Scan QR: $payload", Toast.LENGTH_LONG).show()
            }
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityCameraQrBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setSupportActionBar(binding.toolbarCameraQr)
        supportActionBar?.setDisplayHomeAsUpEnabled(true)
        supportActionBar?.setDisplayShowHomeEnabled(true)

        binding.toolbarCameraQr.setNavigationOnClickListener { finish() }

        // --- 1. Camera Capture Button ---
        binding.btnTakePhoto.setOnClickListener {
            checkCameraPermissionAndTakePhoto()
        }

        // --- 2. QR Code Generator ---
        binding.btnGenerateQr.setOnClickListener {
            val inputText = binding.etQrInput.text.toString().trim()
            generateQrCode(inputText)
        }

        binding.btnPreset1.setOnClickListener {
            val preset = getString(R.string.preset_nota)
            binding.etQrInput.setText(preset)
            generateQrCode(preset)
        }

        binding.btnPreset2.setOnClickListener {
            val preset = getString(R.string.preset_user)
            binding.etQrInput.setText(preset)
            generateQrCode(preset)
        }

        // --- 3. Camera Scan QR Code ---
        binding.btnScanQr.setOnClickListener {
            checkCameraPermissionAndScan()
        }
    }

    // --- Camera Capture Methods ---
    private fun checkCameraPermissionAndTakePhoto() {
        val hasPermission = ContextCompat.checkSelfPermission(
            this,
            Manifest.permission.CAMERA,
        ) == PackageManager.PERMISSION_GRANTED

        if (hasPermission) {
            launchCameraForPhoto()
        } else {
            requestCameraPermissionForPhoto.launch(Manifest.permission.CAMERA)
        }
    }

    private fun launchCameraForPhoto() {
        try {
            val file = File.createTempFile(
                "QCUCI_${System.currentTimeMillis()}_",
                ".jpg",
                getExternalFilesDir(android.os.Environment.DIRECTORY_PICTURES),
            )
            photoFile = file
            val uri = FileProvider.getUriForFile(
                this,
                "${applicationContext.packageName}.fileprovider",
                file,
            )
            currentPhotoUri = uri
            takePictureLauncher.launch(uri)
        } catch (e: Exception) {
            e.printStackTrace()
            Toast.makeText(this, "Gagal menyiapkan file foto: ${e.localizedMessage}", Toast.LENGTH_SHORT).show()
        }
    }

    // --- QR Generator Method ---
    private fun generateQrCode(text: String) {
        if (text.isEmpty()) {
            Toast.makeText(this, getString(R.string.qr_input_empty), Toast.LENGTH_SHORT).show()
            binding.imgQrCode.visibility = View.GONE
            return
        }

        try {
            val barcodeEncoder = BarcodeEncoder()
            val bitmap = barcodeEncoder.encodeBitmap(text, BarcodeFormat.QR_CODE, 400, 400)
            binding.imgQrCode.setImageBitmap(bitmap)
            binding.imgQrCode.visibility = View.VISIBLE
            Toast.makeText(this, "QR Code berhasil dibuat!", Toast.LENGTH_SHORT).show()
        } catch (e: Exception) {
            e.printStackTrace()
            Toast.makeText(this, "Gagal membuat QR Code: ${e.localizedMessage}", Toast.LENGTH_SHORT).show()
        }
    }

    // --- QR Scanner Methods ---
    private fun checkCameraPermissionAndScan() {
        val hasPermission = ContextCompat.checkSelfPermission(
            this,
            Manifest.permission.CAMERA,
        ) == PackageManager.PERMISSION_GRANTED

        if (hasPermission) {
            launchQrScanner()
        } else {
            requestCameraPermissionForScan.launch(Manifest.permission.CAMERA)
        }
    }

    private fun launchQrScanner() {
        val options = ScanOptions().apply {
            setDesiredBarcodeFormats(ScanOptions.QR_CODE)
            setPrompt("Posisikan QR Code Qcuci di dalam kotak kamera")
            setCameraId(0)
            setBeepEnabled(true)
            setBarcodeImageEnabled(true)
            setOrientationLocked(false)
        }
        qrScanLauncher.launch(options)
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        if (item.itemId == android.R.id.home) {
            finish()
            return true
        }
        return super.onOptionsItemSelected(item)
    }
}