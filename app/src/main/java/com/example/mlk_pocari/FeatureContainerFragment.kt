package com.example.mlk_pocari

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import com.example.mlk_pocari.databinding.FragmentFeatureContainerBinding
import com.google.android.material.button.MaterialButton

class FeatureContainerFragment : Fragment() {

    private var _binding: FragmentFeatureContainerBinding? = null
    private val binding get() = _binding!!

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?,
    ): View {
        _binding = FragmentFeatureContainerBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        // Default sub-fragment on start
        loadSubFragment(SubKiloanFragment())
        highlightActiveButton(binding.btnSubKiloan)

        binding.btnSubKiloan.setOnClickListener {
            loadSubFragment(SubKiloanFragment())
            highlightActiveButton(binding.btnSubKiloan)
        }

        binding.btnSubSatuan.setOnClickListener {
            loadSubFragment(SubSatuanFragment())
            highlightActiveButton(binding.btnSubSatuan)
        }

        binding.btnSubTracking.setOnClickListener {
            loadSubFragment(SubTrackingFragment())
            highlightActiveButton(binding.btnSubTracking)
        }
    }

    private fun loadSubFragment(fragment: Fragment) {
        childFragmentManager.beginTransaction()
            .replace(R.id.sub_fragment_container, fragment)
            .commit()
    }

    private fun highlightActiveButton(activeBtn: MaterialButton) {
        val context = context ?: return
        val tealPrimary = ContextCompat.getColor(context, R.color.qcuci_teal_primary)
        val white = ContextCompat.getColor(context, R.color.white)

        val allButtons = listOf(binding.btnSubKiloan, binding.btnSubSatuan, binding.btnSubTracking)

        allButtons.forEach { btn ->
            if (btn == activeBtn) {
                btn.setBackgroundColor(tealPrimary)
                btn.setTextColor(white)
            } else {
                btn.setBackgroundColor(white)
                btn.setTextColor(tealPrimary)
            }
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}