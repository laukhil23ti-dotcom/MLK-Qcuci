package com.example.mlk_pocari

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import com.example.mlk_pocari.databinding.DialogSummaryBottomSheetBinding
import com.google.android.material.bottomsheet.BottomSheetDialogFragment

class SummaryBottomSheetDialog(
    private val orderId: String = "#QC-88921",
    private val serviceName: String = "Cuci Kiloan Express (4.5 kg)",
    private val totalPrice: String = "Rp 47.000",
) : BottomSheetDialogFragment() {

    private var _binding: DialogSummaryBottomSheetBinding? = null
    private val binding get() = _binding!!

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?,
    ): View {
        _binding = DialogSummaryBottomSheetBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        binding.tvSheetNotaId.text = getString(R.string.tracking_order_id)
        binding.tvSheetCustomer.text = getString(R.string.dev_name_val)
        binding.tvSheetService.text = serviceName
        binding.tvSheetTotalPrice.text = totalPrice

        binding.btnConfirmPrint.setOnClickListener {
            Toast.makeText(requireContext(), "Nota $orderId berhasil dikonfirmasi!", Toast.LENGTH_SHORT).show()
            dismiss()
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}