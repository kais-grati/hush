package com.hush.focus.ui.design

import android.content.Context
import android.util.AttributeSet
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.appcompat.content.res.AppCompatResources
import androidx.core.content.ContextCompat
import androidx.core.graphics.drawable.DrawableCompat
import com.hush.focus.R

/**
 * A floating, quiet tab bar. Four equal tabs, one accent tint, no Material
 * navigation bar underneath.
 */
class HushTabBar @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null
) : SquircleFrameLayout(context, attrs) {

    data class Tab(
        val destinationId: Int,
        @DrawableRes val iconRes: Int,
        @StringRes val labelRes: Int
    )

    private val row = LinearLayout(context).apply {
        orientation = LinearLayout.HORIZONTAL
        gravity = Gravity.CENTER
        layoutParams = LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT)
        setPadding(d(6f), 0, d(6f), 0)
    }

    private val items = LinkedHashMap<Int, TabItem>()
    private var selectedId: Int? = null
    private var listener: ((Int) -> Unit)? = null

    init {
        clipToOutline = true
        addView(row)
    }

    fun setTabs(tabs: List<Tab>) {
        row.removeAllViews()
        items.clear()
        val active = ContextCompat.getColor(context, R.color.accent)
        val inactive = ContextCompat.getColor(context, R.color.textTertiary)
        tabs.forEach { tab ->
            val item = TabItem(tab, active, inactive)
            val params = LinearLayout.LayoutParams(0, LayoutParams.MATCH_PARENT, 1f)
            row.addView(item, params)
            items[tab.destinationId] = item
            item.setOnClickListener {
                if (selectedId != tab.destinationId) listener?.invoke(tab.destinationId)
            }
        }
        syncTint()
    }

    fun setOnTabSelectedListener(listener: (Int) -> Unit) {
        this.listener = listener
    }

    fun setSelected(destinationId: Int?) {
        selectedId = destinationId
        syncTint()
    }

    fun clearSelection() = setSelected(null)

    private fun syncTint() {
        items.forEach { (id, item) -> item.setActive(id == selectedId) }
    }

    private fun d(value: Float): Int = Dimensions.dp(context, value).toInt()

    private inner class TabItem(
        private val tab: Tab,
        private val activeColor: Int,
        private val inactiveColor: Int
    ) : LinearLayout(context) {
        private val icon = ImageView(context)
        private val label = TextView(context)

        init {
            orientation = VERTICAL
            gravity = Gravity.CENTER
            isClickable = true
            isFocusable = true
            contentDescription = context.getString(tab.labelRes)
            setPadding(0, d(7f), 0, d(5f))
            icon.layoutParams = LayoutParams(d(23f), d(23f))
            icon.scaleType = ImageView.ScaleType.CENTER_INSIDE
            icon.setImageDrawable(
                DrawableCompat.wrap(
                    AppCompatResources.getDrawable(context, tab.iconRes)!!
                ).mutate()
            )
            addView(icon)
            label.text = context.getString(tab.labelRes)
            label.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 10f)
            label.typeface = androidx.core.content.res.ResourcesCompat.getFont(context, R.font.inter_medium)
            label.gravity = Gravity.CENTER
            label.includeFontPadding = false
            label.layoutParams = LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT).apply {
                topMargin = d(4f)
            }
            addView(label)
            Springs.pressScale(this)
        }

        fun setActive(active: Boolean) {
            val color = if (active) activeColor else inactiveColor
            DrawableCompat.setTint(icon.drawable, color)
            label.setTextColor(color)
            isSelected = active
            icon.alpha = if (active) 1f else 0.9f
        }
    }
}
