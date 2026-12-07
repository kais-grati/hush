package com.hush.focus.ui.design

import android.app.Dialog
import android.content.Context
import android.graphics.Color
import android.graphics.drawable.ColorDrawable
import android.graphics.drawable.GradientDrawable
import android.text.InputType
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.view.WindowManager
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.content.ContextCompat
import androidx.core.content.res.ResourcesCompat
import com.hush.focus.R

/**
 * A small custom action sheet. Deliberately not Material: a floating squircle
 * card, hairlines between actions, and text actions instead of filled buttons.
 */
object HushSheets {

    data class Action(
        val label: CharSequence,
        val destructive: Boolean = false,
        val primary: Boolean = false,
        val onClick: () -> Unit
    )

    fun confirm(
        context: Context,
        title: CharSequence,
        message: CharSequence? = null,
        confirmLabel: CharSequence,
        destructive: Boolean = false,
        cancelLabel: CharSequence? = null,
        onConfirm: () -> Unit,
        onCancel: (() -> Unit)? = null
    ) {
        showActions(
            context = context,
            title = title,
            message = message,
            actions = listOf(
                Action(
                    label = confirmLabel,
                    destructive = destructive,
                    primary = !destructive,
                    onClick = onConfirm
                )
            ),
            cancelLabel = cancelLabel,
            onCancel = onCancel
        )
    }

    fun showActions(
        context: Context,
        title: CharSequence?,
        message: CharSequence? = null,
        actions: List<Action>,
        cancelLabel: CharSequence? = null,
        onCancel: (() -> Unit)? = null
    ) {
        val sheet = Sheet(context)
        sheet.title(title)
        sheet.message(message)
        actions.forEach { action ->
            sheet.divider()
            sheet.actionRow(
                label = action.label,
                color = when {
                    action.destructive -> color(context, R.color.alert)
                    action.primary -> color(context, R.color.accent)
                    else -> color(context, R.color.textPrimary)
                }
            ) {
                sheet.dismiss()
                action.onClick()
            }
        }
        sheet.divider()
        sheet.actionRow(cancelLabel ?: context.getString(R.string.action_cancel), color(context, R.color.textSecondary)) {
            sheet.dismiss()
            onCancel?.invoke()
        }
        sheet.show()
    }

    fun showInput(
        context: Context,
        title: CharSequence,
        message: CharSequence? = null,
        hint: CharSequence,
        initial: CharSequence = "",
        numeric: Boolean = false,
        confirmLabel: CharSequence,
        onValue: (String) -> Unit
    ) {
        val input = EditText(context).apply {
            background = null
            setText(initial)
            this.hint = hint
            setTextColor(color(context, R.color.textPrimary))
            setHintTextColor(color(context, R.color.textTertiary))
            typeface = ResourcesCompat.getFont(context, R.font.inter_regular)
            textSize = 17f
            inputType = if (numeric) InputType.TYPE_CLASS_NUMBER else InputType.TYPE_CLASS_TEXT
            setPadding(dp(context, 16f), 0, dp(context, 16f), 0)
            isSingleLine = true
        }
        val field = SquircleFrameLayout(context).apply {
            fillColor = color(context, R.color.surface2)
            cornerRadiusDp = 16f
            strokeWidthDp = 0f
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                dp(context, 54f)
            ).apply { topMargin = dp(context, 16f); marginStart = dp(context, 20f); marginEnd = dp(context, 20f) }
            addView(input, ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))
        }
        val sheet = Sheet(context)
        sheet.title(title)
        sheet.message(message)
        sheet.content(field)
        sheet.divider()
        sheet.actionRow(confirmLabel, color(context, R.color.accent)) {
            sheet.dismiss()
            onValue(input.text?.toString().orEmpty())
        }
        sheet.divider()
        sheet.actionRow(context.getString(R.string.action_cancel), color(context, R.color.textSecondary)) {
            sheet.dismiss()
        }
        sheet.show(keyboardTarget = input)
    }

    fun showCustom(
        context: Context,
        title: CharSequence,
        message: CharSequence? = null,
        content: View,
        confirmLabel: CharSequence,
        destructive: Boolean = false,
        onConfirm: () -> Boolean
    ) {
        val sheet = Sheet(context)
        sheet.title(title)
        sheet.message(message)
        sheet.content(content)
        sheet.divider()
        sheet.actionRow(
            label = confirmLabel,
            color = color(context, if (destructive) R.color.alert else R.color.accent)
        ) {
            if (onConfirm()) sheet.dismiss()
        }
        sheet.divider()
        sheet.actionRow(context.getString(R.string.action_cancel), color(context, R.color.textSecondary)) {
            sheet.dismiss()
        }
        sheet.show()
    }

    private fun color(context: Context, id: Int): Int = ContextCompat.getColor(context, id)

    private fun dp(context: Context, value: Float): Int = Dimensions.dp(context, value).toInt()

    private class Sheet(private val context: Context) {
        private val dialog = Dialog(context, R.style.Theme_Hush_Sheet)
        private val column = LinearLayout(context).apply { orientation = LinearLayout.VERTICAL }
        private val card = SquircleFrameLayout(context).apply {
            fillColor = color(context, R.color.surface1)
            strokeColor = color(context, R.color.hairline)
            strokeWidthDp = 1f
            cornerRadiusDp = 28f
            clipToOutline = true
        }

        init {
            val root = FrameLayout(context)
            root.setPadding(dp(context, 12f), 0, dp(context, 12f), dp(context, 20f))
            root.addView(card, ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))
            card.addView(column, ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))
            val handle = View(context).apply {
                background = GradientDrawable().apply {
                    shape = GradientDrawable.RECTANGLE
                    cornerRadius = dp(context, 2f).toFloat()
                    setColor(color(context, R.color.surface3))
                }
            }
            column.addView(handle, LinearLayout.LayoutParams(dp(context, 36f), dp(context, 4f)).apply {
                gravity = Gravity.CENTER_HORIZONTAL
                topMargin = dp(context, 8f)
                bottomMargin = dp(context, 8f)
            })
            dialog.setContentView(root)
            dialog.setOnShowListener {
                dialog.window?.setLayout(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
            }
            dialog.window?.apply {
                setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))
                setDimAmount(0.55f)
                addFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND)
                setGravity(Gravity.BOTTOM)
            }
            dialog.setCanceledOnTouchOutside(true)
        }

        fun title(value: CharSequence?) {
            if (value.isNullOrBlank()) return
            column.addView(TextView(context).apply {
                text = value
                typeface = ResourcesCompat.getFont(context, R.font.inter_semibold)
                textSize = 20f
                setTextColor(color(context, R.color.textPrimary))
                includeFontPadding = false
                setPadding(dp(context, 20f), dp(context, 10f), dp(context, 20f), 0)
            })
        }

        fun message(value: CharSequence?) {
            if (value.isNullOrBlank()) return
            column.addView(TextView(context).apply {
                text = value
                typeface = ResourcesCompat.getFont(context, R.font.inter_regular)
                textSize = 14f
                setTextColor(color(context, R.color.textSecondary))
                setLineSpacing(dp(context, 3f).toFloat(), 1f)
                setPadding(dp(context, 20f), dp(context, 6f), dp(context, 20f), dp(context, 12f))
            })
        }

        fun content(view: View) {
            column.addView(view)
        }

        fun divider() {
            column.addView(View(context).apply {
                setBackgroundColor(color(context, R.color.hairline))
            }, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(context, 1f)))
        }

        fun actionRow(label: CharSequence, color: Int, onClick: () -> Unit) {
            val row = TextView(context).apply {
                text = label
                gravity = Gravity.CENTER_VERTICAL
                typeface = ResourcesCompat.getFont(context, R.font.inter_medium)
                textSize = 17f
                setTextColor(color)
                minHeight = dp(context, 56f)
                setPadding(dp(context, 20f), 0, dp(context, 20f), 0)
                isClickable = true
                isFocusable = true
                background = ContextCompat.getDrawable(context, R.drawable.bg_row_press)
                setOnClickListener { onClick() }
            }
            column.addView(row, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))
        }

        fun show(keyboardTarget: EditText? = null) {
            dialog.show()
            dialog.window?.setLayout(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
            if (keyboardTarget != null) {
                keyboardTarget.requestFocus()
                dialog.window?.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_STATE_ALWAYS_VISIBLE or WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE)
            }
        }

        fun dismiss() = dialog.dismiss()

        private fun color(context: Context, id: Int): Int = ContextCompat.getColor(context, id)
        private fun dp(context: Context, value: Float): Int = Dimensions.dp(context, value).toInt()
    }
}
