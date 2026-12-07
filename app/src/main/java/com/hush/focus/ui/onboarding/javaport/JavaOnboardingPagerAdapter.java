package com.hush.focus.ui.onboarding.javaport;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.DrawableRes;
import androidx.annotation.NonNull;
import androidx.annotation.StringRes;
import androidx.recyclerview.widget.RecyclerView;

import com.hush.focus.R;
import com.hush.focus.databinding.ItemOnboardingPageJavaBinding;

/** Java port of OnboardingPagerAdapter. */
public class JavaOnboardingPagerAdapter
        extends RecyclerView.Adapter<JavaOnboardingPagerAdapter.PageHolder> {

    private static final int DEMO_PAGE = 2;

    public static final class Page {

        @StringRes
        private final int eyebrow;
        @StringRes
        private final int title;
        @StringRes
        private final int body;
        @DrawableRes
        private final int illustration;

        private Page(
                @StringRes int eyebrow,
                @StringRes int title,
                @StringRes int body,
                @DrawableRes int illustration
        ) {
            this.eyebrow = eyebrow;
            this.title = title;
            this.body = body;
            this.illustration = illustration;
        }
    }

    private boolean demoAvailable = true;
    private boolean demoDetected = false;
    private PageHolder demoHolder;

    private final Page[] pages = {
            new Page(
                    R.string.onboarding_1_eyebrow,
                    R.string.onboarding_1_title,
                    R.string.onboarding_1_body,
                    R.drawable.ic_onb_flip
            ),
            new Page(
                    R.string.onboarding_2_eyebrow,
                    R.string.onboarding_2_title,
                    R.string.onboarding_2_body,
                    R.drawable.ic_onb_grace
            ),
            new Page(
                    R.string.onboarding_3_eyebrow,
                    R.string.onboarding_3_title,
                    R.string.onboarding_3_body,
                    R.drawable.ic_onb_habit
            )
    };

    public void setDemoAvailable(boolean available) {
        demoAvailable = available;
    }

    public boolean isDemoDetected() {
        return demoDetected;
    }

    @Override
    public int getItemCount() {
        return pages.length;
    }

    @NonNull
    @Override
    public PageHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        ItemOnboardingPageJavaBinding binding = ItemOnboardingPageJavaBinding.inflate(
                LayoutInflater.from(parent.getContext()),
                parent,
                false
        );
        return new PageHolder(binding);
    }

    @Override
    public void onBindViewHolder(@NonNull PageHolder holder, int position) {
        holder.bind(pages[position], position, demoAvailable, demoDetected);
        if (position == DEMO_PAGE) {
            demoHolder = holder;
        }
    }

    @Override
    public void onViewRecycled(@NonNull PageHolder holder) {
        if (demoHolder == holder) {
            demoHolder = null;
        }
        super.onViewRecycled(holder);
    }

    public void setDemoDetected(boolean detected) {
        if (demoDetected == detected) {
            return;
        }
        demoDetected = detected;
        if (demoHolder != null) {
            demoHolder.renderDemo(detected);
        }
    }

    public final class PageHolder extends RecyclerView.ViewHolder {

        private final ItemOnboardingPageJavaBinding binding;

        private PageHolder(ItemOnboardingPageJavaBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }

        private void bind(Page page, int position, boolean available, boolean detected) {
            binding.onboardingEyebrow.setText(page.eyebrow);
            binding.onboardingTitle.setText(page.title);
            binding.onboardingBody.setText(page.body);
            binding.onboardingIllustrationImage.setImageResource(page.illustration);

            boolean showDemo = position == DEMO_PAGE && available;
            binding.onboardingDemoCard.setVisibility(showDemo ? View.VISIBLE : View.GONE);
            if (position == DEMO_PAGE) {
                renderDemo(detected);
            }
        }

        private void renderDemo(boolean detected) {
            binding.onboardingDemoText.setText(detected
                    ? R.string.onboarding_demo_done
                    : R.string.onboarding_demo_waiting);
        }
    }
}
