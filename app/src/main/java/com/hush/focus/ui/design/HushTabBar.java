package com.hush.focus.ui.design;

import android.content.Context;
import android.graphics.drawable.Drawable;
import android.util.AttributeSet;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.DrawableRes;
import androidx.annotation.StringRes;
import androidx.appcompat.content.res.AppCompatResources;
import androidx.core.content.ContextCompat;
import androidx.core.content.res.ResourcesCompat;
import androidx.core.graphics.drawable.DrawableCompat;

import com.hush.focus.R;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * A floating, quiet tab bar. Four equal tabs, one accent tint, no Material navigation bar
 * underneath.
 */
public class HushTabBar extends SquircleFrameLayout {



    /**
     * One tab in the bottom navigation bar.
     */
    public static final class Tab {
        private final int destinationId;
        @DrawableRes
        private final int iconRes;
        @StringRes
        private final int labelRes;



        /**
         * Creates a new Tab instance.
         *
         * @param destinationId the destination id
         * @param iconRes the icon res
         * @param labelRes the label res
         */
        public Tab(int destinationId, int iconRes, int labelRes) {
            this.destinationId = destinationId;
            this.iconRes = iconRes;
            this.labelRes = labelRes;
        }

        public int getDestinationId() {
            return destinationId;
        }

        public int getIconRes() {
            return iconRes;
        }

        public int getLabelRes() {
            return labelRes;
        }

        @Override
        public boolean equals(Object other) {
            if (this == other) {
                return true;
            }
            if (!(other instanceof Tab)) {
                return false;
            }
            Tab that = (Tab) other;
            return destinationId == that.destinationId
                    && iconRes == that.iconRes
                    && labelRes == that.labelRes;
        }

        @Override
        public int hashCode() {
            return Objects.hash(destinationId, iconRes, labelRes);
        }

        @Override
        public String toString() {
            return "Tab(destinationId=" + destinationId + ", iconRes=" + iconRes
                    + ", labelRes=" + labelRes + ")";
        }
    }



    /**
     * Callback for tab selection.
     */
    public interface OnTabSelectedListener {



        /**
         * Handles selection of a tab.
         *
         * @param destinationId the destination id
         */
        void onTabSelected(int destinationId);
    }

    private final LinearLayout row;
    private final Map<Integer, TabItem> items = new LinkedHashMap<>();
    private Integer selectedId = null;
    private OnTabSelectedListener listener = null;

    public HushTabBar(Context context) {
        this(context, null);
    }



    /**
     * Creates a new OnTabSelectedListener instance.
     *
     * @param context application context
     * @param attrs the attrs
     */
    public HushTabBar(Context context, AttributeSet attrs) {
        super(context, attrs);
        row = new LinearLayout(context);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER);
        row.setLayoutParams(new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT));
        row.setPadding(d(6f), 0, d(6f), 0);
        setClipToOutline(true);
        addView(row);
    }



    /**
     * Sets tabs.
     *
     * @param tabs the tabs collection
     */
    public void setTabs(List<Tab> tabs) {
        row.removeAllViews();
        items.clear();
        int active = ContextCompat.getColor(getContext(), R.color.accent);
        int inactive = ContextCompat.getColor(getContext(), R.color.textTertiary);
        for (Tab tab : tabs) {
            TabItem item = new TabItem(getContext(), tab, active, inactive);
            LinearLayout.LayoutParams params =
                    new LinearLayout.LayoutParams(0, LayoutParams.MATCH_PARENT, 1f);
            row.addView(item, params);
            items.put(tab.destinationId, item);
            item.setOnClickListener(v -> {
                if (!Objects.equals(selectedId, tab.destinationId) && listener != null) {
                    listener.onTabSelected(tab.destinationId);
                }
            });
        }
        syncTint();
    }

    public void setOnTabSelectedListener(OnTabSelectedListener listener) {
        this.listener = listener;
    }

    public void setSelected(Integer destinationId) {
        selectedId = destinationId;
        syncTint();
    }

    public void clearSelection() {
        setSelected(null);
    }



    /**
     * Synchronizes tint.
     */
    private void syncTint() {
        for (Map.Entry<Integer, TabItem> entry : items.entrySet()) {
            entry.getValue().setActive(Objects.equals(entry.getKey(), selectedId));
        }
    }

    private int d(float value) {
        return (int) Dimensions.dp(getContext(), value);
    }



    /**
     * Data model that holds tab item values.
     */
    private final class TabItem extends LinearLayout {
        private final ImageView icon;
        private final TextView label;
        private final int activeColor;
        private final int inactiveColor;



        /**
         * Creates a new TabItem instance.
         *
         * @param context application context
         * @param tab the tab
         * @param activeColor the active color
         * @param inactiveColor the inactive color
         */
        TabItem(Context context, Tab tab, int activeColor, int inactiveColor) {
            super(context);
            this.activeColor = activeColor;
            this.inactiveColor = inactiveColor;
            setOrientation(VERTICAL);
            setGravity(Gravity.CENTER);
            setClickable(true);
            setFocusable(true);
            setContentDescription(getContext().getString(tab.labelRes));
            setPadding(0, d(7f), 0, d(5f));

            icon = new ImageView(getContext());
            icon.setLayoutParams(new LinearLayout.LayoutParams(d(23f), d(23f)));
            icon.setScaleType(ImageView.ScaleType.CENTER_INSIDE);
            Drawable drawable = AppCompatResources.getDrawable(getContext(), tab.iconRes);
            if (drawable != null) {
                icon.setImageDrawable(DrawableCompat.wrap(drawable).mutate());
            }
            addView(icon);

            label = new TextView(getContext());
            label.setText(getContext().getString(tab.labelRes));
            label.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 10f);
            label.setTypeface(ResourcesCompat.getFont(getContext(), R.font.inter_medium));
            label.setGravity(Gravity.CENTER);
            label.setIncludeFontPadding(false);
            LinearLayout.LayoutParams labelParams = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT
            );
            labelParams.topMargin = d(4f);
            label.setLayoutParams(labelParams);
            addView(label);
            Springs.pressScale(this);
        }



        /**
         * Sets active.
         *
         * @param active the active
         */
        void setActive(boolean active) {
            int color = active ? activeColor : inactiveColor;
            Drawable drawable = icon.getDrawable();
            if (drawable != null) {
                DrawableCompat.setTint(drawable, color);
            }
            label.setTextColor(color);
            setSelected(active);
            icon.setAlpha(active ? 1f : 0.9f);
        }
    }
}
