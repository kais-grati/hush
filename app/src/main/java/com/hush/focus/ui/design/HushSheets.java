package com.hush.focus.ui.design;

import android.app.Dialog;
import android.content.Context;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.GradientDrawable;
import android.text.InputType;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowManager;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.core.content.ContextCompat;
import androidx.core.content.res.ResourcesCompat;

import com.hush.focus.R;

import java.util.List;

/**
 * A small custom action sheet. Deliberately not Material: a floating squircle card, hairlines
 * between actions, and text actions instead of filled buttons. value/confirm callbacks keep their
 * return shapes.
 */
public final class HushSheets {

    private HushSheets() {
    }



    /**
     * Callback for sheet actions.
     */
    public static final class Action {

        private final CharSequence label;
        private final boolean destructive;
        private final boolean primary;
        private final Runnable onClick;

        public Action(CharSequence label, Runnable onClick) {
            this(label, false, false, onClick);
        }



        /**
         * Creates a new Action instance.
         *
         * @param label the label
         * @param destructive the destructive
         * @param primary the primary
         * @param onClick task to execute
         */
        public Action(
                CharSequence label,
                boolean destructive,
                boolean primary,
                Runnable onClick
        ) {
            this.label = label;
            this.destructive = destructive;
            this.primary = primary;
            this.onClick = onClick;
        }

        public CharSequence getLabel() {
            return label;
        }

        public boolean isDestructive() {
            return destructive;
        }

        public boolean isPrimary() {
            return primary;
        }

        public Runnable getOnClick() {
            return onClick;
        }
    }



    /**
     * Callback for value changes in a sheet.
     */
    public interface ValueListener {



        /**
         * Handles value.
         *
         * @param value value to apply
         */
        void onValue(String value);
    }



    /**
     * Callback for sheet confirmation.
     */
    public interface ConfirmListener {



        /**
         * Handles confirm.
         *
         * @return true when the condition holds
         */
        boolean onConfirm();
    }



    /**
     * Confirm.
     *
     * @param context application context
     * @param title display title
     * @param message the message
     * @param confirmLabel the confirm label
     * @param destructive the destructive
     * @param cancelLabel the cancel label
     * @param onConfirm task to execute
     * @param onCancel task to execute
     */
    public static void confirm(
            Context context,
            CharSequence title,
            CharSequence message,
            CharSequence confirmLabel,
            boolean destructive,
            CharSequence cancelLabel,
            Runnable onConfirm,
            Runnable onCancel
    ) {
        showActions(
                context,
                title,
                message,
                java.util.Collections.singletonList(new Action(
                        confirmLabel,
                        destructive,
                        !destructive,
                        onConfirm
                )),
                cancelLabel,
                onCancel
        );
    }



    /**
     * Confirm.
     *
     * @param context application context
     * @param title display title
     * @param message the message
     * @param confirmLabel the confirm label
     * @param destructive the destructive
     * @param onConfirm task to execute
     */
    public static void confirm(
            Context context,
            CharSequence title,
            CharSequence message,
            CharSequence confirmLabel,
            boolean destructive,
            Runnable onConfirm
    ) {
        confirm(context, title, message, confirmLabel, destructive, null, onConfirm, null);
    }



    /**
     * Shows actions.
     *
     * @param context application context
     * @param title display title
     * @param message the message
     * @param actions the actions collection
     * @param cancelLabel the cancel label
     * @param onCancel task to execute
     */
    public static void showActions(
            Context context,
            CharSequence title,
            CharSequence message,
            List<Action> actions,
            CharSequence cancelLabel,
            Runnable onCancel
    ) {
        final Sheet sheet = new Sheet(context);
        sheet.title(title);
        sheet.message(message);
        for (final Action action : actions) {
            sheet.divider();
            int color;
            if (action.isDestructive()) {
                color = color(context, R.color.alert);
            } else if (action.isPrimary()) {
                color = color(context, R.color.accent);
            } else {
                color = color(context, R.color.textPrimary);
            }
            sheet.actionRow(action.getLabel(), color, () -> {
                sheet.dismiss();
                action.getOnClick().run();
            });
        }
        sheet.divider();
        CharSequence cancel = cancelLabel != null
                ? cancelLabel
                : context.getString(R.string.action_cancel);
        sheet.actionRow(cancel, color(context, R.color.textSecondary), () -> {
            sheet.dismiss();
            if (onCancel != null) {
                onCancel.run();
            }
        });
        sheet.show(null);
    }



    /**
     * Shows input.
     *
     * @param context application context
     * @param title display title
     * @param message the message
     * @param hint the hint
     * @param initial the initial
     * @param numeric the numeric
     * @param confirmLabel the confirm label
     * @param onValue the on value
     */
    public static void showInput(
            Context context,
            CharSequence title,
            CharSequence message,
            CharSequence hint,
            CharSequence initial,
            boolean numeric,
            CharSequence confirmLabel,
            final ValueListener onValue
    ) {
        final EditText input = new EditText(context);
        input.setBackground(null);
        input.setText(initial);
        input.setHint(hint);
        input.setTextColor(color(context, R.color.textPrimary));
        input.setHintTextColor(color(context, R.color.textTertiary));
        input.setTypeface(ResourcesCompat.getFont(context, R.font.inter_regular));
        input.setTextSize(17f);
        input.setInputType(numeric ? InputType.TYPE_CLASS_NUMBER : InputType.TYPE_CLASS_TEXT);
        input.setPadding(dp(context, 16f), 0, dp(context, 16f), 0);
        input.setSingleLine(true);

        SquircleFrameLayout field = new SquircleFrameLayout(context);
        field.setFillColor(color(context, R.color.surface2));
        field.setCornerRadiusDp(16f);
        field.setStrokeWidthDp(0f);
        LinearLayout.LayoutParams fieldParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                dp(context, 54f)
        );
        fieldParams.topMargin = dp(context, 16f);
        fieldParams.setMarginStart(dp(context, 20f));
        fieldParams.setMarginEnd(dp(context, 20f));
        field.setLayoutParams(fieldParams);
        field.addView(input, new ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
        ));

        final Sheet sheet = new Sheet(context);
        sheet.title(title);
        sheet.message(message);
        sheet.content(field);
        sheet.divider();
        sheet.actionRow(confirmLabel, color(context, R.color.accent), () -> {
            sheet.dismiss();
            onValue.onValue(input.getText() != null ? input.getText().toString() : "");
        });
        sheet.divider();
        sheet.actionRow(
                context.getString(R.string.action_cancel),
                color(context, R.color.textSecondary),
                sheet::dismiss
        );
        sheet.show(input);
    }



    /**
     * Shows custom.
     *
     * @param context application context
     * @param title display title
     * @param message the message
     * @param content the content
     * @param confirmLabel the confirm label
     * @param destructive the destructive
     * @param onConfirm the on confirm
     */
    public static void showCustom(
            Context context,
            CharSequence title,
            CharSequence message,
            View content,
            CharSequence confirmLabel,
            boolean destructive,
            final ConfirmListener onConfirm
    ) {
        final Sheet sheet = new Sheet(context);
        sheet.title(title);
        sheet.message(message);
        sheet.content(content);
        sheet.divider();
        sheet.actionRow(
                confirmLabel,
                color(context, destructive ? R.color.alert : R.color.accent),
                () -> {
                    if (onConfirm.onConfirm()) {
                        sheet.dismiss();
                    }
                }
        );
        sheet.divider();
        sheet.actionRow(
                context.getString(R.string.action_cancel),
                color(context, R.color.textSecondary),
                sheet::dismiss
        );
        sheet.show(null);
    }

    private static int color(Context context, int id) {
        return ContextCompat.getColor(context, id);
    }

    private static int dp(Context context, float value) {
        return (int) Dimensions.dp(context, value);
    }



    /**
     * Bottom sheet for .
     */
    private static final class Sheet {

        private final Context context;
        private final Dialog dialog;
        private final LinearLayout column;
        private final SquircleFrameLayout card;



        /**
         * Creates a new Sheet instance.
         *
         * @param context application context
         */
        private Sheet(Context context) {
            this.context = context;
            this.dialog = new Dialog(context, R.style.Theme_Hush_Sheet);
            this.column = new LinearLayout(context);
            column.setOrientation(LinearLayout.VERTICAL);
            this.card = new SquircleFrameLayout(context);
            card.setFillColor(color(context, R.color.surface1));
            card.setStrokeColor(color(context, R.color.hairline));
            card.setStrokeWidthDp(1f);
            card.setCornerRadiusDp(28f);
            card.setClipToOutline(true);

            FrameLayout root = new FrameLayout(context);
            root.setPadding(dp(context, 12f), 0, dp(context, 12f), dp(context, 20f));
            root.addView(card, new ViewGroup.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT
            ));
            card.addView(column, new ViewGroup.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT
            ));

            View handle = new View(context);
            GradientDrawable handleBackground = new GradientDrawable();
            handleBackground.setShape(GradientDrawable.RECTANGLE);
            handleBackground.setCornerRadius((float) dp(context, 2f));
            handleBackground.setColor(color(context, R.color.surface3));
            handle.setBackground(handleBackground);
            LinearLayout.LayoutParams handleParams =
                    new LinearLayout.LayoutParams(dp(context, 36f), dp(context, 4f));
            handleParams.gravity = Gravity.CENTER_HORIZONTAL;
            handleParams.topMargin = dp(context, 8f);
            handleParams.bottomMargin = dp(context, 8f);
            column.addView(handle, handleParams);

            dialog.setContentView(root);
            dialog.setOnShowListener(d -> {
                if (dialog.getWindow() != null) {
                    dialog.getWindow().setLayout(
                            ViewGroup.LayoutParams.MATCH_PARENT,
                            ViewGroup.LayoutParams.WRAP_CONTENT
                    );
                }
            });
            if (dialog.getWindow() != null) {
                dialog.getWindow().setBackgroundDrawable(
                        new ColorDrawable(Color.TRANSPARENT)
                );
                dialog.getWindow().setDimAmount(0.55f);
                dialog.getWindow().addFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND);
                dialog.getWindow().setGravity(Gravity.BOTTOM);
            }
            dialog.setCanceledOnTouchOutside(true);
        }



        /**
         * Builds the title view for the sheet.
         *
         * @param value value to apply
         */
        private void title(CharSequence value) {
            if (value == null || value.toString().trim().isEmpty()) {
                return;
            }
            TextView view = new TextView(context);
            view.setText(value);
            view.setTypeface(ResourcesCompat.getFont(context, R.font.inter_semibold));
            view.setTextSize(20f);
            view.setTextColor(color(context, R.color.textPrimary));
            view.setIncludeFontPadding(false);
            view.setPadding(dp(context, 20f), dp(context, 10f), dp(context, 20f), 0);
            column.addView(view);
        }



        /**
         * Message.
         *
         * @param value value to apply
         */
        private void message(CharSequence value) {
            if (value == null || value.toString().trim().isEmpty()) {
                return;
            }
            TextView view = new TextView(context);
            view.setText(value);
            view.setTypeface(ResourcesCompat.getFont(context, R.font.inter_regular));
            view.setTextSize(14f);
            view.setTextColor(color(context, R.color.textSecondary));
            view.setLineSpacing((float) dp(context, 3f), 1f);
            view.setPadding(
                    dp(context, 20f),
                    dp(context, 6f),
                    dp(context, 20f),
                    dp(context, 12f)
            );
            column.addView(view);
        }

        private void content(View view) {
            column.addView(view);
        }



        /**
         * Divider.
         */
        private void divider() {
            View view = new View(context);
            view.setBackgroundColor(color(context, R.color.hairline));
            column.addView(view, new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    dp(context, 1f)
            ));
        }



        /**
         * Action row.
         *
         * @param label the label
         * @param color the color
         * @param onClick task to execute
         */
        private void actionRow(CharSequence label, int color, final Runnable onClick) {
            TextView row = new TextView(context);
            row.setText(label);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setTypeface(ResourcesCompat.getFont(context, R.font.inter_medium));
            row.setTextSize(17f);
            row.setTextColor(color);
            row.setMinHeight(dp(context, 56f));
            row.setPadding(dp(context, 20f), 0, dp(context, 20f), 0);
            row.setClickable(true);
            row.setFocusable(true);
            row.setBackground(ContextCompat.getDrawable(context, R.drawable.bg_row_press));
            row.setOnClickListener(v -> onClick.run());
            column.addView(row, new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT
            ));
        }



        /**
         * Shows the component.
         *
         * @param keyboardTarget the keyboard target
         */
        private void show(EditText keyboardTarget) {
            dialog.show();
            if (dialog.getWindow() != null) {
                dialog.getWindow().setLayout(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.WRAP_CONTENT
                );
                if (keyboardTarget != null) {
                    keyboardTarget.requestFocus();
                    dialog.getWindow().setSoftInputMode(
                            WindowManager.LayoutParams.SOFT_INPUT_STATE_ALWAYS_VISIBLE
                                    | WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE
                    );
                }
            }
        }

        private void dismiss() {
            dialog.dismiss();
        }

        private int color(Context context, int id) {
            return ContextCompat.getColor(context, id);
        }

        private int dp(Context context, float value) {
            return (int) Dimensions.dp(context, value);
        }
    }
}
