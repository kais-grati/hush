package com.hush.focus.ui.onboarding

import android.content.res.ColorStateList
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.Bundle
import android.os.SystemClock
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.core.content.getSystemService
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import androidx.navigation.NavOptions
import androidx.navigation.fragment.findNavController
import androidx.viewpager2.widget.ViewPager2
import com.hush.focus.HushApplication
import com.hush.focus.R
import com.hush.focus.databinding.FragmentOnboardingBinding
import com.hush.focus.domain.FaceDownDetector
import com.hush.focus.domain.Transition
import com.hush.focus.session.Haptics
import kotlinx.coroutines.launch
import kotlin.math.abs

/**
 * First-run introduction. The third page includes a small live face-down demo;
 * the accelerometer is only registered while that page is visible and the
 * fragment is resumed.
 */
class OnboardingFragment : Fragment() {

    private var _binding: FragmentOnboardingBinding? = null
    private val binding get() = _binding!!

    private lateinit var pagerAdapter: OnboardingPagerAdapter

    private val appContainer get() = (requireActivity().application as HushApplication).container

    private val faceDownDetector = FaceDownDetector(clock = { SystemClock.elapsedRealtime() })

    private var sensorManager: SensorManager? = null
    private var accelerometer: Sensor? = null
    private var sensorRegistered = false
    private var completing = false

    private val sensorListener = object : SensorEventListener {
        override fun onSensorChanged(event: SensorEvent) {
            val values = event.values
            if (values.size < 3) return
            when (faceDownDetector.onSample(values[0], values[1], values[2])) {
                Transition.ENTERED_FACE_DOWN -> {
                    pagerAdapter.setDemoDetected(true)
                    context?.let { Haptics.tick(it, true) }
                }
                Transition.EXITED_FACE_DOWN -> pagerAdapter.setDemoDetected(false)
                Transition.NONE -> Unit
            }
        }

        override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
    }

    private val pageChangeCallback = object : ViewPager2.OnPageChangeCallback() {
        override fun onPageSelected(position: Int) {
            renderPage(position)
            updateSensorRegistration()
        }
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        val binding = FragmentOnboardingBinding.inflate(inflater, container, false)
        _binding = binding
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        val context = requireContext()
        sensorManager = context.getSystemService<SensorManager>()
        accelerometer = sensorManager?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)

        pagerAdapter = OnboardingPagerAdapter().apply {
            demoAvailable = accelerometer != null
        }
        binding.onboardingPager.adapter = pagerAdapter
        binding.onboardingPager.offscreenPageLimit = 1
        binding.onboardingPager.registerOnPageChangeCallback(pageChangeCallback)
        binding.onboardingPager.setPageTransformer { page, position ->
            val distance = abs(position).coerceAtMost(1f)
            page.alpha = 0.45f + (1f - distance) * 0.55f
            page.translationX = -position * page.width * 0.05f
        }

        binding.onboardingSkip.setOnClickListener { completeOnboarding() }
        binding.onboardingNextButton.setOnClickListener {
            val current = binding.onboardingPager.currentItem
            if (current < pagerAdapter.getItemCount() - 1) {
                binding.onboardingPager.setCurrentItem(current + 1, true)
            } else {
                completeOnboarding()
            }
        }

        renderPage(0)
    }

    override fun onResume() {
        super.onResume()
        updateSensorRegistration()
    }

    override fun onPause() {
        unregisterSensor()
        super.onPause()
    }

    override fun onDestroyView() {
        unregisterSensor()
        binding.onboardingPager.unregisterOnPageChangeCallback(pageChangeCallback)
        binding.onboardingPager.adapter = null
        _binding = null
        super.onDestroyView()
    }

    private fun renderPage(position: Int) {
        val binding = _binding ?: return
        val active = ContextCompat.getColor(requireContext(), R.color.accent)
        val inactive = ContextCompat.getColor(requireContext(), R.color.textTertiary)

        for (index in 0 until binding.onboardingDots.childCount) {
            val dot = binding.onboardingDots.getChildAt(index)
            val selected = index == position
            dot.backgroundTintList = ColorStateList.valueOf(if (selected) active else inactive)
            dot.animate().cancel()
            dot.layoutParams = dot.layoutParams.apply {
                width = ((if (selected) 18 else 6) * resources.displayMetrics.density).toInt()
                height = (6 * resources.displayMetrics.density).toInt()
            }
            dot.requestLayout()
        }

        binding.onboardingNextButton.setText(
            if (position == pagerAdapter.getItemCount() - 1) R.string.onboarding_start
            else R.string.onboarding_next
        )
    }

    private fun updateSensorRegistration() {
        val binding = _binding ?: return
        val wanted = isResumed &&
            binding.onboardingPager.currentItem == PAGE_DEMO &&
            accelerometer != null

        if (wanted) {
            if (!sensorRegistered) {
                val manager = sensorManager ?: return
                val sensor = accelerometer ?: return
                manager.registerListener(sensorListener, sensor, SensorManager.SENSOR_DELAY_GAME)
                sensorRegistered = true
            }
        } else {
            unregisterSensor()
        }
    }

    private fun unregisterSensor() {
        if (sensorRegistered) {
            sensorManager?.unregisterListener(sensorListener)
            sensorRegistered = false
        }
        faceDownDetector.reset()
        if (::pagerAdapter.isInitialized && pagerAdapter.demoDetected) {
            pagerAdapter.setDemoDetected(false)
        }
    }

    private fun completeOnboarding() {
        if (completing) return
        val binding = _binding ?: return

        completing = true
        binding.onboardingSkip.isEnabled = false
        binding.onboardingNextButton.isEnabled = false
        binding.onboardingNextButton.alpha = 0.6f

        viewLifecycleOwner.lifecycleScope.launch {
            runCatching { appContainer.settingsStore.setOnboardingDone(true) }

            val navController = runCatching { findNavController() }.getOrNull()
            if (navController != null) {
                val options = NavOptions.Builder()
                    .setPopUpTo(R.id.onboardingFragment, true)
                    .build()
                runCatching {
                    navController.navigate(R.id.action_onboarding_to_timer, null, options)
                }
            }

            completing = false
            _binding?.let {
                it.onboardingSkip.isEnabled = true
                it.onboardingNextButton.isEnabled = true
                it.onboardingNextButton.alpha = 1f
            }
        }
    }

    private companion object {
        const val PAGE_DEMO = 2
    }
}
