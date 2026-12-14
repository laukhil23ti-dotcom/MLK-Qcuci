package com.example.mlk_pocari

import android.Manifest
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Bundle
import android.view.LayoutInflater
import android.view.MenuItem
import android.view.View
import android.widget.Button
import android.widget.EditText
import android.widget.ImageView
import android.widget.ProgressBar
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.mlk_pocari.data.api.SupabaseClient
import com.example.mlk_pocari.data.model.OrderData
import com.google.android.material.appbar.MaterialToolbar
import com.google.android.material.floatingactionbutton.FloatingActionButton
import com.google.zxing.BarcodeFormat
import com.journeyapps.barcodescanner.BarcodeEncoder
import kotlinx.coroutines.launch
import retrofit2.HttpException
import java.io.File

class OrderHistoryActivity : AppCompatActivity() {

    private lateinit var prefManager: PrefManager
    private lateinit var rvOrderHistory: RecyclerView
    private lateinit var progressBar: ProgressBar
    private lateinit var tvEmpty: TextView
    private lateinit var fabAddOrder: FloatingActionButton

    // Photo Capture state for Order Form
    private var tempPhotoUri: Uri? = null
    private var activeDialogPhotoPreview: ImageView? = null

    // Activity Result Launcher for Camera Capture in Order Form
    private val takePhotoLauncher =
        registerForActivityResult(ActivityResultContracts.TakePicture()) { success ->
            if (success && (tempPhotoUri != null)) {
                activeDialogPhotoPreview?.setImageURI(tempPhotoUri)
                activeDialogPhotoPreview?.visibility = View.VISIBLE
                Toast.makeText(this, "Foto bukti cucian berhasil diambil!", Toast.LENGTH_SHORT).show()
            } else {
                Toast.makeText(this, "Batal mengambil foto", Toast.LENGTH_SHORT).show()
            }
        }

    private val requestCameraPermission =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { isGranted ->
            if (isGranted) {
                launchCameraForProof()
            } else {
                Toast.makeText(this, getString(R.string.camera_perm_denied), Toast.LENGTH_LONG).show()
            }
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_order_history)

        prefManager = PrefManager(this)

        val toolbar = findViewById<MaterialToolbar>(R.id.toolbarHistory)
        setSupportActionBar(toolbar)
        supportActionBar?.setDisplayHomeAsUpEnabled(true)
        supportActionBar?.setDisplayShowHomeEnabled(true)

        toolbar.setNavigationOnClickListener { finish() }

        rvOrderHistory = findViewById(R.id.rvOrderHistory)
        progressBar = findViewById(R.id.progressBarOrders)
        tvEmpty = findViewById(R.id.tvEmptyOrders)
        fabAddOrder = findViewById(R.id.fabAddOrder)

        rvOrderHistory.layoutManager = LinearLayoutManager(this)

        fabAddOrder.setOnClickListener {
            showOrderFormDialog(null)
        }

        loadOrders()
    }

    private fun loadOrders() {
        progressBar.visibility = View.VISIBLE
        tvEmpty.visibility = View.GONE

        lifecycleScope.launch {
            try {
                val orders = SupabaseClient.instance.getOrders()
                progressBar.visibility = View.GONE

                if (orders.isEmpty()) {
                    tvEmpty.visibility = View.VISIBLE
                    rvOrderHistory.adapter = OrderHistoryAdapter(emptyList())
                } else {
                    tvEmpty.visibility = View.GONE
                    val adapter = OrderHistoryAdapter(
                        orders = orders,
                        onItemClick = { order -> showOrderOptionsDialog(order) },
                        onItemLongClick = { order -> showDeleteConfirmDialog(order) },
                    )
                    rvOrderHistory.adapter = adapter
                }
            } catch (e: HttpException) {
                progressBar.visibility = View.GONE
                Toast.makeText(this@OrderHistoryActivity, "Error (${e.code()}): ${e.message()}", Toast.LENGTH_SHORT).show()
            } catch (e: Exception) {
                progressBar.visibility = View.GONE
                Toast.makeText(this@OrderHistoryActivity, "Gagal memuat data: ${e.localizedMessage}", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun showOrderOptionsDialog(order: OrderData) {
        val options = arrayOf(
            "Tampilkan QR Code Nota",
            "Lihat Ringkasan Nota (Bottom Sheet)",
            "Edit Data Pesanan",
            "Hapus Pesanan",
        )
        AlertDialog.Builder(this)
            .setTitle("Pesanan #${order.id}")
            .setItems(options) { _, which ->
                when (which) {
                    0 -> showQrNotaDialog(order)
                    1 -> showSummaryBottomSheet(order)
                    2 -> showOrderFormDialog(order)
                    3 -> showDeleteConfirmDialog(order)
                }
            }
            .setNegativeButton("Tutup", null)
            .show()
    }

    private fun showSummaryBottomSheet(order: OrderData) {
        val bottomSheet = SummaryBottomSheetDialog(
            orderId = "#QC-${order.id}",
            serviceName = "${order.serviceName} (${order.weightQty})",
            totalPrice = "Rp ${order.totalPrice}",
        )
        bottomSheet.show(supportFragmentManager, "SummaryBottomSheetDialog")
    }

    private fun showQrNotaDialog(order: OrderData) {
        val notaPayload = "QCUCI_NOTA:#QC-${order.id}|${order.serviceName}|Rp ${order.totalPrice}"
        val qrImageView = ImageView(this).apply {
            setPadding(32, 32, 32, 32)
        }

        try {
            val barcodeEncoder = BarcodeEncoder()
            val bitmap = barcodeEncoder.encodeBitmap(notaPayload, BarcodeFormat.QR_CODE, 450, 450)
            qrImageView.setImageBitmap(bitmap)

            AlertDialog.Builder(this)
                .setTitle("QR Code Nota #${order.id}")
                .setMessage("Tunjukkan QR Code ini kepada petugas atau pindai untuk memantau status pesanan.")
                .setView(qrImageView)
                .setPositiveButton("Selesai", null)
                .show()
        } catch (e: Exception) {
            Toast.makeText(this, "Gagal membuat QR Code nota: ${e.localizedMessage}", Toast.LENGTH_SHORT).show()
        }
    }

    private fun showOrderFormDialog(orderToEdit: OrderData?) {
        val dialogView = LayoutInflater.from(this).inflate(R.layout.dialog_order_form, null)
        val etServiceName = dialogView.findViewById<EditText>(R.id.etDialogServiceName)
        val etWeightQty = dialogView.findViewById<EditText>(R.id.etDialogWeightQty)
        val etTotalPrice = dialogView.findViewById<EditText>(R.id.etDialogTotalPrice)
        val etStatus = dialogView.findViewById<EditText>(R.id.etDialogStatus)
        val btnTakePhoto = dialogView.findViewById<Button>(R.id.btnDialogTakePhoto)
        val imgPhotoPreview = dialogView.findViewById<ImageView>(R.id.imgDialogPhotoPreview)

        activeDialogPhotoPreview = imgPhotoPreview

        if (orderToEdit != null) {
            etServiceName.setText(orderToEdit.serviceName)
            etWeightQty.setText(orderToEdit.weightQty)
            etTotalPrice.setText(orderToEdit.totalPrice.toString())
            etStatus.setText(orderToEdit.status)
        } else {
            etStatus.setText("Diproses")
        }

        btnTakePhoto.setOnClickListener {
            checkPermissionAndTakePhotoForDialog()
        }

        val dialogTitle = if (orderToEdit == null) "Tambah Pesanan Baru" else "Edit Pesanan #${orderToEdit.id}"

        AlertDialog.Builder(this)
            .setTitle(dialogTitle)
            .setView(dialogView)
            .setPositiveButton("Simpan") { dialog, _ ->
                val serviceName = etServiceName.text.toString().trim()
                val weightQty = etWeightQty.text.toString().trim()
                val priceStr = etTotalPrice.text.toString().trim()
                val status = etStatus.text.toString().trim()

                if (serviceName.isEmpty() || weightQty.isEmpty() || priceStr.isEmpty()) {
                    Toast.makeText(this, "Mohon lengkapi semua data!", Toast.LENGTH_SHORT).show()
                    return@setPositiveButton
                }

                val totalPrice = priceStr.toLongOrNull() ?: 0L
                val currentUserId = if (prefManager.userId > 0) prefManager.userId else 1L

                if (orderToEdit == null) {
                    val newOrder = OrderData(
                        userId = currentUserId,
                        serviceName = serviceName,
                        weightQty = weightQty,
                        totalPrice = totalPrice,
                        status = status.ifEmpty { "Diproses" },
                    )
                    createOrder(newOrder)
                } else {
                    val updatedOrder = OrderData(
                        userId = orderToEdit.userId,
                        serviceName = serviceName,
                        weightQty = weightQty,
                        totalPrice = totalPrice,
                        status = status.ifEmpty { "Diproses" },
                    )
                    updateOrder(orderToEdit.id ?: 0L, updatedOrder)
                }
                dialog.dismiss()
            }
            .setNegativeButton("Batal", null)
            .show()
    }

    private fun checkPermissionAndTakePhotoForDialog() {
        val hasPermission = ContextCompat.checkSelfPermission(
            this,
            Manifest.permission.CAMERA,
        ) == PackageManager.PERMISSION_GRANTED

        if (hasPermission) {
            launchCameraForProof()
        } else {
            requestCameraPermission.launch(Manifest.permission.CAMERA)
        }
    }

    private fun launchCameraForProof() {
        try {
            val file = File.createTempFile(
                "PROOF_${System.currentTimeMillis()}_",
                ".jpg",
                getExternalFilesDir(android.os.Environment.DIRECTORY_PICTURES),
            )
            val uri = FileProvider.getUriForFile(
                this,
                "${applicationContext.packageName}.fileprovider",
                file,
            )
            tempPhotoUri = uri
            takePhotoLauncher.launch(uri)
        } catch (e: Exception) {
            Toast.makeText(this, "Gagal menyiapkan file foto: ${e.localizedMessage}", Toast.LENGTH_SHORT).show()
        }
    }

    private fun createOrder(order: OrderData) {
        lifecycleScope.launch {
            try {
                SupabaseClient.instance.addOrder(order)
                Toast.makeText(this@OrderHistoryActivity, "Pesanan berhasil ditambahkan!", Toast.LENGTH_SHORT).show()
                loadOrders()
            } catch (e: Exception) {
                Toast.makeText(this@OrderHistoryActivity, "Gagal menambah pesanan: ${e.localizedMessage}", Toast.LENGTH_LONG).show()
            }
        }
    }

    private fun updateOrder(id: Long, order: OrderData) {
        lifecycleScope.launch {
            try {
                SupabaseClient.instance.updateOrder("eq.$id", order)
                Toast.makeText(this@OrderHistoryActivity, "Pesanan berhasil diperbarui!", Toast.LENGTH_SHORT).show()
                loadOrders()
            } catch (e: Exception) {
                Toast.makeText(this@OrderHistoryActivity, "Gagal memperbarui pesanan: ${e.localizedMessage}", Toast.LENGTH_LONG).show()
            }
        }
    }

    private fun showDeleteConfirmDialog(order: OrderData) {
        AlertDialog.Builder(this)
            .setTitle("Hapus Pesanan")
            .setMessage("Apakah Anda yakin ingin menghapus pesanan #${order.id}?")
            .setPositiveButton("Hapus") { _, _ ->
                deleteOrder(order.id ?: 0L)
            }
            .setNegativeButton("Batal", null)
            .show()
    }

    private fun deleteOrder(id: Long) {
        lifecycleScope.launch {
            try {
                SupabaseClient.instance.deleteOrder("eq.$id")
                Toast.makeText(this@OrderHistoryActivity, "Pesanan berhasil dihapus!", Toast.LENGTH_SHORT).show()
                loadOrders()
            } catch (e: Exception) {
                Toast.makeText(this@OrderHistoryActivity, "Gagal menghapus pesanan: ${e.localizedMessage}", Toast.LENGTH_LONG).show()
            }
        }
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        if (item.itemId == android.R.id.home) {
            finish()
            return true
        }
        return super.onOptionsItemSelected(item)
    }
}