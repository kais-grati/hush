package com.hush.focus.ui.onboarding;

import android.content.res.ColorStateList;
import android.hardware.Sensor;
import android.hardware.SensorEvent;
import android.hardware.SensorEventListener;
import android.hardware.SensorManager;
import android.os.Bundle;
import android.os.SystemClock;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import androidx.navigation.NavOptions;
import androidx.navigation.fragment.NavHostFragment;
import androidx.viewpager2.widget.ViewPager2;

import com.hush.focus.R;
import com.hush.focus.app.AppContainer;
import com.hush.focus.databinding.FragmentOnboardingBinding;
import com.hush.focus.domain.FaceDownDetector;
import com.hush.focus.domain.Transition;
import com.hush.focus.session.Haptics;

/**
 * Fragment that presents the onboarding screen.
 */
public class OnboardingFragment extends Fragment {

    private static final int PAGE_DEMO = 2;

    private FragmentOnboardingBinding binding;
    private OnboardingPagerAdapter pagerAdapter;

    private final FaceDownDetector faceDownDetector =
            new FaceDownDetector(SystemClock::elapsedRealtime);

    private SensorManager sensorManager;
    private Sensor accelerometer;
    private boolean sensorRegistered = false;
    private boolean completing = false;

    private final SensorEventListener sensorListener = new SensorEventListener() {
        @Override
        public void onSensorChanged(SensorEvent event) {
            float[] values = event.values;
            if (values.length < 3) {
                return;
            }
            Transition transition = faceDownDetector.onSample(values[0], values[1], values[2]);
            if (transition == Transition.ENTERED_FACE_DOWN) {
                if (pagerAdapter != null) {
                    pagerAdapter.setDemoDetected(true);
                }
                if (getContext() != null) {
                    Haptics.tick(getContext(), true);
                }
            } else if (transition == Transition.EXITED_FACE_DOWN) {
                if (pagerAdapter != null) {
                    pagerAdapter.setDemoDetected(false);
                }
            }
        }

        @Override
        public void onAccuracyChanged(Sensor sensor, int accuracy) {
        }
    };

    private final ViewPager2.OnPageChangeCallback pageChangeCallback =
            new ViewPager2.OnPageChangeCallback() {
                @Override
                public void onPageSelected(int position) {
                    renderPage(position);
                    updateSensorRegistration();
                }
            };



    /**
     * Creates and returns the fragment view.
     *
     * @param inflater layout inflater
     * @param container parent container
     * @param savedInstanceState the saved instance state
     * @return the resulting value
     */
    @Nullable
    @Override
    public View onCreateView(
            @NonNull LayoutInflater inflater,
            @Nullable ViewGroup container,
            @Nullable Bundle savedInstanceState
    ) {
        binding = FragmentOnboardingBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }



    /**
     * Binds views and observers after the view is created.
     *
     * @param view target view
     * @param savedInstanceState the saved instance state
     */
    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        android.content.Context context = requireContext();
        sensorManager = (SensorManager) context.getSystemService(android.content.Context.SENSOR_SERVICE);
        accelerometer = sensorManager != null
                ? sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
                : null;

        pagerAdapter = new OnboardingPagerAdapter();
        pagerAdapter.setDemoAvailable(accelerometer != null);
        binding.onboardingPager.setAdapter(pagerAdapter);
        binding.onboardingPager.setOffscreenPageLimit(1);
        binding.onboardingPager.registerOnPageChangeCallback(pageChangeCallback);
        binding.onboardingPager.setPageTransformer((page, position) -> {
            float distance = Math.min(Math.abs(position), 1f);
            page.setAlpha(0.45f + (1f - distance) * 0.55f);
            page.setTranslationX(-position * page.getWidth() * 0.05f);
        });

        binding.onboardingSkip.setOnClickListener(v -> completeOnboarding());
        binding.onboardingNextButton.setOnClickListener(v -> {
            int current = binding.onboardingPager.getCurrentItem();
            if (current < pagerAdapter.getItemCount() - 1) {
                binding.onboardingPager.setCurrentItem(current + 1, true);
            } else {
                completeOnboarding();
            }
        });

        renderPage(0);
    }



    /**
     * Resumes the screen and refreshes its state.
     */
    @Override
    public void onResume() {
        super.onResume();
        updateSensorRegistration();
    }



    /**
     * Pauses the screen.
     */
    @Override
    public void onPause() {
        unregisterSensor();
        super.onPause();
    }



    /**
     * Releases view references when the view is destroyed.
     */
    @Override
    public void onDestroyView() {
        unregisterSensor();
        if (binding != null) {
            binding.onboardingPager.unregisterOnPageChangeCallback(pageChangeCallback);
            binding.onboardingPager.setAdapter(null);
        }
        binding = null;
        super.onDestroyView();
    }



    /**
     * Renders page.
     *
     * @param position item position
     */
    private void renderPage(int position) {
        if (binding == null) {
            return;
        }
        int active = ContextCompat.getColor(requireContext(), R.color.accent);
        int inactive = ContextCompat.getColor(requireContext(), R.color.textTertiary);

        for (int index = 0; index < binding.onboardingDots.getChildCount(); index++) {
            View dot = binding.onboardingDots.getChildAt(index);
            boolean selected = index == position;
            dot.setBackgroundTintList(ColorStateList.valueOf(selected ? active : inactive));
            dot.animate().cancel();
            ViewGroup.LayoutParams params = dot.getLayoutParams();
            params.width = (int) ((selected ? 18 : 6) * getResources().getDisplayMetrics().density);
            params.height = (int) (6 * getResources().getDisplayMetrics().density);
            dot.setLayoutParams(params);
            dot.requestLayout();
        }

        binding.onboardingNextButton.setText(
                position == pagerAdapter.getItemCount() - 1
                        ? R.string.onboarding_start
                        : R.string.onboarding_next
        );
    }



    /**
     * Updates sensor registration.
     */
    private void updateSensorRegistration() {
        if (binding == null) {
            return;
        }
        boolean wanted = isResumed()
                && binding.onboardingPager.getCurrentItem() == PAGE_DEMO
                && accelerometer != null;

        if (wanted) {
            if (!sensorRegistered && sensorManager != null && accelerometer != null) {
                sensorManager.registerListener(
                        sensorListener,
                        accelerometer,
                        SensorManager.SENSOR_DELAY_GAME
                );
                sensorRegistered = true;
            }
        } else {
            unregisterSensor();
        }
    }



    /**
     * Unregisters sensor.
     */
    private void unregisterSensor() {
        if (sensorRegistered && sensorManager != null) {
            sensorManager.unregisterListener(sensorListener);
            sensorRegistered = false;
        }
        faceDownDetector.reset();
        if (pagerAdapter != null && pagerAdapter.isDemoDetected()) {
            pagerAdapter.setDemoDetected(false);
        }
    }



    /**
     * Completes onboarding.
     */
    private void completeOnboarding() {
        if (completing) {
            return;
        }
        if (binding == null) {
            return;
        }

        completing = true;
        binding.onboardingSkip.setEnabled(false);
        binding.onboardingNextButton.setEnabled(false);
        binding.onboardingNextButton.setAlpha(0.6f);

        AppContainer.get(requireContext())
                .getSettingsRepository()
                .setOnboardingDone(true, () -> {
                    if (binding == null) {
                        completing = false;
                        return;
                    }
                    NavOptions options = new NavOptions.Builder()
                            .setPopUpTo(R.id.onboardingFragment, true)
                            .build();
                    try {
                        NavHostFragment.findNavController(this).navigate(
                                R.id.action_onboarding_to_timer,
                                null,
                                options
                        );
                    } catch (RuntimeException ignored) {

                    }
                    completing = false;
                    if (binding != null) {
                        binding.onboardingSkip.setEnabled(true);
                        binding.onboardingNextButton.setEnabled(true);
                        binding.onboardingNextButton.setAlpha(1f);
                    }
                });
    }
}
