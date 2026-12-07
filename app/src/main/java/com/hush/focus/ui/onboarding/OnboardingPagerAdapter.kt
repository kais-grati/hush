package com.hush.focus.ui.onboarding

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.recyclerview.widget.RecyclerView
import com.hush.focus.R
import com.hush.focus.databinding.ItemOnboardingPageBinding

/**
 * The three onboarding pages. Page three owns the live face-down demo, so the
 * adapter keeps the bound demo holder around for cheap text updates.
 */
class OnboardingPagerAdapter : RecyclerView.Adapter<OnboardingPagerAdapter.PageHolder>() {

    data class Page(
        @StringRes val eyebrow: Int,
        @StringRes val title: Int,
        @StringRes val body: Int,
        @DrawableRes val illustration: Int
    )

    var demoAvailable: Boolean = true
    var demoDetected: Boolean = false
        private set

    private var demoHolder: PageHolder? = null

    private val pages = listOf(
        Page(
            eyebrow = R.string.onboarding_1_eyebrow,
            title = R.string.onboarding_1_title,
            body = R.string.onboarding_1_body,
            illustration = R.drawable.ic_onb_flip
        ),
        Page(
            eyebrow = R.string.onboarding_2_eyebrow,
            title = R.string.onboarding_2_title,
            body = R.string.onboarding_2_body,
            illustration = R.drawable.ic_onb_grace
        ),
        Page(
            eyebrow = R.string.onboarding_3_eyebrow,
            title = R.string.onboarding_3_title,
            body = R.string.onboarding_3_body,
            illustration = R.drawable.ic_onb_habit
        )
    )

    override fun getItemCount(): Int = pages.size

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): PageHolder {
        val inflater = LayoutInflater.from(parent.context)
        return PageHolder(ItemOnboardingPageBinding.inflate(inflater, parent, false))
    }

    override fun onBindViewHolder(holder: PageHolder, position: Int) {
        holder.bind(pages[position], position, demoAvailable, demoDetected)
        if (position == DEMO_PAGE) demoHolder = holder
    }

    override fun onViewRecycled(holder: PageHolder) {
        if (demoHolder === holder) demoHolder = null
        super.onViewRecycled(holder)
    }

    fun setDemoDetected(detected: Boolean) {
        if (demoDetected == detected) return
        demoDetected = detected
        demoHolder?.renderDemo(detected)
    }

    inner class PageHolder(
        private val binding: ItemOnboardingPageBinding
    ) : RecyclerView.ViewHolder(binding.root) {

        fun bind(page: Page, position: Int, demoAvailable: Boolean, demoDetected: Boolean) {
            binding.onboardingEyebrow.setText(page.eyebrow)
            binding.onboardingTitle.setText(page.title)
            binding.onboardingBody.setText(page.body)
            binding.onboardingIllustrationImage.setImageResource(page.illustration)

            val showDemo = position == DEMO_PAGE && demoAvailable
            binding.onboardingDemoCard.visibility = if (showDemo) View.VISIBLE else View.GONE
            if (position == DEMO_PAGE) renderDemo(demoDetected)
        }

        fun renderDemo(detected: Boolean) {
            binding.onboardingDemoText.setText(
                if (detected) R.string.onboarding_demo_done else R.string.onboarding_demo_waiting
            )
        }
    }

    private companion object {
        const val DEMO_PAGE = 2
    }
}
