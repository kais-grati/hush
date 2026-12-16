package com.hush.focus.ui.onboarding;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.DrawableRes;
import androidx.annotation.NonNull;
import androidx.annotation.StringRes;
import androidx.recyclerview.widget.RecyclerView;

import com.hush.focus.R;
import com.hush.focus.databinding.ItemOnboardingPageBinding;

/**
 * Adapter that binds onboarding pager items to a RecyclerView.
 */
public class OnboardingPagerAdapter
        extends RecyclerView.Adapter<OnboardingPagerAdapter.PageHolder> {

    private static final int DEMO_PAGE = 2;



    /**
     * One page of onboarding content.
     */
    public static final class Page {

        @StringRes
        private final int eyebrow;
        @StringRes
        private final int title;
        @StringRes
        private final int body;
        @DrawableRes
        private final int illustration;



        /**
         * Creates a new Page instance.
         *
         * @param eyebrow the eyebrow
         * @param title display title
         * @param body the body
         * @param illustration the illustration
         */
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



    /**
     * Handles create view holder.
     *
     * @param parent parent view
     * @param viewType the view type
     * @return the resulting value
     */
    @NonNull
    @Override
    public PageHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        ItemOnboardingPageBinding binding = ItemOnboardingPageBinding.inflate(
                LayoutInflater.from(parent.getContext()),
                parent,
                false
        );
        return new PageHolder(binding);
    }



    /**
     * Handles bind view holder.
     *
     * @param holder the holder
     * @param position item position
     */
    @Override
    public void onBindViewHolder(@NonNull PageHolder holder, int position) {
        holder.bind(pages[position], position, demoAvailable, demoDetected);
        if (position == DEMO_PAGE) {
            demoHolder = holder;
        }
    }



    /**
     * Handles view recycled.
     *
     * @param holder the holder
     */
    @Override
    public void onViewRecycled(@NonNull PageHolder holder) {
        if (demoHolder == holder) {
            demoHolder = null;
        }
        super.onViewRecycled(holder);
    }



    /**
     * Sets demo detected.
     *
     * @param detected the detected
     */
    public void setDemoDetected(boolean detected) {
        if (demoDetected == detected) {
            return;
        }
        demoDetected = detected;
        if (demoHolder != null) {
            demoHolder.renderDemo(detected);
        }
    }



    /**
     * ViewHolder for one onboarding page.
     */
    public final class PageHolder extends RecyclerView.ViewHolder {

        private final ItemOnboardingPageBinding binding;

        private PageHolder(ItemOnboardingPageBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }



        /**
         * Binds the data to its view.
         *
         * @param page the page
         * @param position item position
         * @param available the available
         * @param detected the detected
         */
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



        /**
         * Renders demo.
         *
         * @param detected the detected
         */
        private void renderDemo(boolean detected) {
            binding.onboardingDemoText.setText(detected
                    ? R.string.onboarding_demo_done
                    : R.string.onboarding_demo_waiting);
        }
    }
}
