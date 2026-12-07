package com.example.mlk_pocari

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import com.example.mlk_pocari.databinding.FragmentSubTrackingBinding
import com.journeyapps.barcodescanner.ScanContract
import com.journeyapps.barcodescanner.ScanOptions

class SubTrackingFragment : Fragment() {

    private var _binding: FragmentSubTrackingBinding? = null
    private val binding get() = _binding!!

    // QR Scan Launcher
    private val qrScanLauncher =
        registerForActivityResult(ScanContract()) { result ->
            if (result.contents == null) {
                Toast.makeText(requireContext(), "Pemindaian QR nota dibatalkan", Toast.LENGTH_SHORT).show()
            } else {
                val scannedPayload = result.contents
                binding.tvTrackingOrderId.text = getString(R.string.scanned_nota_format, scannedPayload)
                binding.tvTrackingTimeline.text = getString(R.string.tracking_timeline)
                Toast.makeText(requireContext(), "Nota terdeteksi: $scannedPayload", Toast.LENGTH_LONG).show()
            }
        }

    // Camera Permission Launcher
    private val requestCameraPermission =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { isGranted ->
            if (isGranted) {
                launchQrScanner()
            } else {
                Toast.makeText(requireContext(), getString(R.string.camera_perm_denied), Toast.LENGTH_LONG).show()
            }
        }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?,
    ): View {
        _binding = FragmentSubTrackingBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        binding.btnScanQrTracking.setOnClickListener {
            checkCameraPermissionAndScan()
        }

        binding.btnTrackingRating.setOnClickListener {
            val intent = Intent(requireContext(), RatingActivity::class.java)
            startActivity(intent)
        }
    }

    private fun checkCameraPermissionAndScan() {
        val hasPermission = ContextCompat.checkSelfPermission(
            requireContext(),
            Manifest.permission.CAMERA,
        ) == PackageManager.PERMISSION_GRANTED

        if (hasPermission) {
            launchQrScanner()
        } else {
            requestCameraPermission.launch(Manifest.permission.CAMERA)
        }
    }

    private fun launchQrScanner() {
        val options = ScanOptions().apply {
            setDesiredBarcodeFormats(ScanOptions.QR_CODE)
            setPrompt("Posisikan QR Nota Qcuci di dalam kotak kamera")
            setCameraId(0)
            setBeepEnabled(true)
            setBarcodeImageEnabled(true)
            setOrientationLocked(false)
        }
        qrScanLauncher.launch(options)
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}