package com.hush.focus.ui.design;

import android.content.Context;
import android.view.View;
import android.view.inputmethod.InputMethodManager;

/**
 * Static view helper methods.
 */
public final class ViewExtensions {

    private ViewExtensions() {
    }

    public static void show(View view) {
        if (view.getVisibility() != View.VISIBLE) {
            view.setVisibility(View.VISIBLE);
        }
    }

    public static void hide(View view) {
        if (view.getVisibility() != View.GONE) {
            view.setVisibility(View.GONE);
        }
    }

    public static void invisibleIf(View view, boolean condition) {
        view.setVisibility(condition ? View.INVISIBLE : View.VISIBLE);
    }



    /**
     * Hides keyboard.
     *
     * @param view target view
     */
    public static void hideKeyboard(View view) {
        InputMethodManager imm =
                (InputMethodManager) view.getContext().getSystemService(Context.INPUT_METHOD_SERVICE);
        if (imm != null) {
            imm.hideSoftInputFromWindow(view.getWindowToken(), 0);
        }
    }

    public static void fadeIn(View view) {
        fadeIn(view, 220);
    }

    public static void fadeIn(View view, long duration) {
        view.setAlpha(0f);
        show(view);
        view.animate().alpha(1f).setDuration(duration).start();
    }

    public static void fadeOut(View view) {
        fadeOut(view, 180, null);
    }

    public static void fadeOut(View view, long duration) {
        fadeOut(view, duration, null);
    }



    /**
     * Fade out.
     *
     * @param view target view
     * @param duration duration value
     * @param endAction task to execute
     */
    public static void fadeOut(View view, long duration, final Runnable endAction) {
        view.animate().alpha(0f).setDuration(duration).withEndAction(() -> {
            hide(view);
            view.setAlpha(1f);
            if (endAction != null) {
                endAction.run();
            }
        }).start();
    }
}
