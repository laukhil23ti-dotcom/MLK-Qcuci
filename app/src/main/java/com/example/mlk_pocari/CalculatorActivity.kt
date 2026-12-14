package com.example.mlk_pocari

import android.os.Bundle
import android.view.MenuItem
import android.view.View
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.example.mlk_pocari.databinding.ActivityCalculatorBinding
import java.text.NumberFormat
import java.util.Locale

class CalculatorActivity : AppCompatActivity() {

    private lateinit var binding: ActivityCalculatorBinding
    private var lastCalculatedService = "Cuci Kiloan Reguler"
    private var lastFormattedTotal = "Rp 0"

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityCalculatorBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setSupportActionBar(binding.toolbarCalc)
        supportActionBar?.setDisplayHomeAsUpEnabled(true)
        supportActionBar?.setDisplayShowHomeEnabled(true)

        binding.toolbarCalc.setNavigationOnClickListener {
            finish()
        }

        binding.btnCalculate.setOnClickListener {
            val amountStr = binding.etAmount.text.toString().trim()
            if (amountStr.isEmpty()) {
                Toast.makeText(this, getString(R.string.calc_empty_warning), Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            val amount = amountStr.toDoubleOrNull()
            if ((amount == null) || (amount <= 0)) {
                Toast.makeText(this, getString(R.string.calc_empty_warning), Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            val (serviceName, unitPrice, unitLabel) = when (binding.rgServices.checkedRadioButtonId) {
                R.id.rbExpress -> Triple("Cuci Kiloan Express", 10000.0, "kg")
                R.id.rbDryClean -> Triple("Dry Cleaning / Satuan", 15000.0, "item")
                R.id.rbBedcover -> Triple("Cuci Bedcover", 25000.0, "item")
                else -> Triple("Cuci Kiloan Reguler", 6000.0, "kg")
            }

            var addonsTotal = 0.0
            val addonList = mutableListOf<String>()

            if (binding.cbParfum.isChecked) {
                addonsTotal += 2000.0
                addonList.add("Extra Parfum (+Rp 2.000)")
            }
            if (binding.cbSoftener.isChecked) {
                addonsTotal += 3000.0
                addonList.add("Softener (+Rp 3.000)")
            }
            if (binding.cbAntiNoda.isChecked) {
                addonsTotal += 5000.0
                addonList.add("Anti Noda (+Rp 5.000)")
            }

            val baseTotal = amount * unitPrice
            val grandTotal = baseTotal + addonsTotal

            val localeID = Locale.Builder().setLanguage("id").setRegion("ID").build()
            val rupiahFormat = NumberFormat.getCurrencyInstance(localeID)
            val formattedTotal = rupiahFormat.format(grandTotal)

            val displayAmount = if ((amount % 1.0) == 0.0) {
                amount.toInt().toString()
            } else {
                amount.toString()
            }

            lastCalculatedService = "$serviceName ($displayAmount $unitLabel)"
            lastFormattedTotal = formattedTotal

            binding.tvResultService.text = getString(R.string.result_service_format, serviceName, displayAmount, unitLabel)

            val addonsText = if (addonList.isNotEmpty()) {
                addonList.joinToString(", ")
            } else {
                getString(R.string.result_addons_none)
            }
            binding.tvResultAddons.text = getString(R.string.result_addons_format, addonsText)

            binding.tvResultTotal.text = formattedTotal
            binding.cardResult.visibility = View.VISIBLE
        }

        binding.btnViewSummarySheet.setOnClickListener {
            val randomNotaId = "#QC-${System.currentTimeMillis().toString().takeLast(5)}"
            val bottomSheet = SummaryBottomSheetDialog(
                orderId = randomNotaId,
                serviceName = lastCalculatedService,
                totalPrice = lastFormattedTotal,
            )
            bottomSheet.show(supportFragmentManager, "SummaryBottomSheetDialog")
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