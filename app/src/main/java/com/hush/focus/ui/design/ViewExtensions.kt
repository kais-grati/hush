package com.hush.focus.ui.design

import android.view.View
import android.view.inputmethod.InputMethodManager
import androidx.core.content.getSystemService

fun View.show() {
    if (visibility != View.VISIBLE) visibility = View.VISIBLE
}

fun View.hide() {
    if (visibility != View.GONE) visibility = View.GONE
}

fun View.invisibleIf(condition: Boolean) {
    visibility = if (condition) View.INVISIBLE else View.VISIBLE
}

fun View.hideKeyboard() {
    context.getSystemService<InputMethodManager>()?.hideSoftInputFromWindow(windowToken, 0)
}

fun View.fadeIn(duration: Long = 220) {
    alpha = 0f
    show()
    animate().alpha(1f).setDuration(duration).start()
}

fun View.fadeOut(duration: Long = 180, endAction: (() -> Unit)? = null) {
    animate().alpha(0f).setDuration(duration).withEndAction {
        hide()
        alpha = 1f
        endAction?.invoke()
    }.start()
}
