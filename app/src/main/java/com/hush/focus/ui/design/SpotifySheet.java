package com.hush.focus.ui.design;

import android.app.Activity;
import android.app.Dialog;
import android.content.Context;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.GradientDrawable;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowManager;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import androidx.core.content.ContextCompat;
import androidx.core.content.res.ResourcesCompat;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.Observer;

import com.hush.focus.R;
import com.hush.focus.app.AppContainer;
import com.hush.focus.data.repo.SpotifyRepository;
import com.hush.focus.data.spotify.SpotifyPlaylist;
import com.hush.focus.data.spotify.SpotifyState;

/**
 * The level-12 Spotify unlock. Connection, playlist choice and the session switch live here; the
 * sheet is shared by Profile and the timer screen.
 */
public final class SpotifySheet {

    private SpotifySheet() {
    }



    /**
     * Shows the component.
     *
     * @param activity the activity
     * @param level player level
     */
    public static void show(Activity activity, int level) {
        if (activity.isFinishing()) {
            return;
        }
        AppContainer container = AppContainer.get(activity);
        SpotifyDialog dialog = new SpotifyDialog(
                activity,
                container.getSpotifyRepository(),
                level
        );
        dialog.show();
    }



    /**
     * Dialog that manages the Spotify connection and playlist list.
     */
    private static final class SpotifyDialog {

        private final Activity activity;
        private final SpotifyRepository repository;
        private final int level;
        private final Dialog dialog;
        private final LinearLayout content;
        private final boolean unlocked;
        private final Observer<SpotifyState> observer;
        private SpotifyState lastState;



        /**
         * Creates a new SpotifyDialog instance.
         *
         * @param activity the activity
         * @param repository the repository
         * @param level player level
         */
        private SpotifyDialog(Activity activity, SpotifyRepository repository, int level) {
            this.activity = activity;
            this.repository = repository;
            this.level = level;
            this.dialog = new Dialog(activity, R.style.Theme_Hush_Sheet);
            this.content = new LinearLayout(activity);
            content.setOrientation(LinearLayout.VERTICAL);
            final CappedScrollView scroll = new CappedScrollView(activity);
            scroll.setFillViewport(false);
            scroll.setOverScrollMode(View.OVER_SCROLL_NEVER);
            scroll.setMaxHeight((int) (activity.getResources().getDisplayMetrics().heightPixels * 0.8f));
            scroll.addView(content, new ViewGroup.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT
            ));

            this.unlocked = level >= SpotifyRepository.UNLOCK_LEVEL;
            this.observer = state -> {
                if (state != null) {
                    render(state);
                }
            };

            FrameLayout root = new FrameLayout(activity);
            root.setPadding(dp(12f), 0, dp(12f), dp(20f));
            SquircleFrameLayout card = new SquircleFrameLayout(activity);
            card.setFillColor(color(R.color.surface1));
            card.setStrokeColor(color(R.color.hairline));
            card.setStrokeWidthDp(1f);
            card.setCornerRadiusDp(28f);
            card.setClipToOutline(true);

            LinearLayout column = new LinearLayout(activity);
            column.setOrientation(LinearLayout.VERTICAL);
            View handle = new View(activity);
            GradientDrawable handleBackground = new GradientDrawable();
            handleBackground.setShape(GradientDrawable.RECTANGLE);
            handleBackground.setCornerRadius((float) dp(2f));
            handleBackground.setColor(color(R.color.surface3));
            handle.setBackground(handleBackground);
            LinearLayout.LayoutParams handleParams =
                    new LinearLayout.LayoutParams(dp(36f), dp(4f));
            handleParams.gravity = Gravity.CENTER_HORIZONTAL;
            handleParams.topMargin = dp(8f);
            handleParams.bottomMargin = dp(4f);
            column.addView(handle, handleParams);
            scroll.setLayoutParams(new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT
            ));
            column.addView(scroll);
            card.addView(column, new ViewGroup.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT
            ));
            root.addView(card, new ViewGroup.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT
            ));
            dialog.setContentView(root);
            if (dialog.getWindow() != null) {
                dialog.getWindow().setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
                dialog.getWindow().setDimAmount(0.55f);
                dialog.getWindow().addFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND);
                dialog.getWindow().setGravity(Gravity.BOTTOM);
                dialog.getWindow().setWindowAnimations(R.style.Animation_Hush_Sheet);
                dialog.getWindow().setLayout(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.WRAP_CONTENT
                );
            }
            dialog.setOnDismissListener(d -> repository.getState().removeObserver(observer));
        }



        /**
         * Shows the component.
         */
        private void show() {
            LiveData<SpotifyState> state = repository.getState();
            SpotifyState snapshot = state.getValue();
            if (snapshot != null) {
                render(snapshot);
            }
            dialog.show();
            state.observeForever(observer);
            SpotifyState current = state.getValue();
            if (current != null && current.isConnected()) {
                if (current.getPlaylists().isEmpty()) {
                    repository.refreshPlaylists();
                }
                if (current.getUserName() == null || current.getPremium() == null) {
                    repository.refreshAccount();
                }
            }
        }



        /**
         * Renders the current state to the view.
         *
         * @param state state to render
         */
        private void render(SpotifyState state) {
            if (state.equals(lastState) && content.getChildCount() > 0) {
                return;
            }
            lastState = state;
            content.removeAllViews();
            addTitle();
            if (!state.isConfigured()) {
                addBody(activity.getString(R.string.spotify_not_configured));
                addDone();
                return;
            }

            if (!unlocked) {
                addBanner(activity.getString(
                        R.string.spotify_locked_banner,
                        SpotifyRepository.UNLOCK_LEVEL,
                        SpotifyRepository.UNLOCK_LEVEL - level
                ));
            }

            if (!state.isConnected()) {
                addBody(activity.getString(R.string.spotify_connect_hint));
                if (state.isConnecting()) {
                    addStatus(activity.getString(R.string.spotify_connecting));
                } else {
                    addButton(activity.getString(R.string.spotify_connect), () ->
                            repository.connect(activity));
                }
            } else {
                String name = state.getUserName() != null
                        ? state.getUserName()
                        : activity.getString(R.string.spotify_label);
                addStatus(activity.getString(R.string.spotify_connected_as, name));
                if (state.getPremium() != null && !state.getPremium()) {
                    addBody(activity.getString(R.string.spotify_free_warning));
                }
                addSwitchRow(state);
                addPlaylists(state);
                addTextAction(activity.getString(R.string.spotify_open_app), R.color.accent,
                        this::openSpotify);
                addTextAction(
                        activity.getString(R.string.spotify_disconnect),
                        R.color.textSecondary,
                        this::confirmDisconnect
                );
            }

            if (state.getError() != null) {
                addError(state.getError());
            }
            addDone();
        }



        /**
         * Adds title.
         */
        private void addTitle() {
            TextView title = new TextView(activity);
            title.setText(activity.getString(R.string.spotify_label));
            title.setTypeface(font(R.font.inter_semibold));
            title.setTextSize(22f);
            title.setTextColor(color(R.color.textPrimary));
            title.setIncludeFontPadding(false);
            title.setPadding(dp(20f), dp(10f), dp(20f), 0);
            content.addView(title);

            TextView tagline = new TextView(activity);
            tagline.setText(activity.getString(R.string.spotify_tagline));
            tagline.setTypeface(font(R.font.inter_regular));
            tagline.setTextSize(14f);
            tagline.setTextColor(color(R.color.textSecondary));
            tagline.setLineSpacing((float) dp(3f), 1f);
            tagline.setPadding(dp(20f), dp(4f), dp(20f), dp(8f));
            content.addView(tagline);
        }



        /**
         * Adds banner.
         *
         * @param text text value
         */
        private void addBanner(String text) {
            SquircleFrameLayout frame = new SquircleFrameLayout(activity);
            frame.setFillColor(color(R.color.surface2));
            frame.setStrokeWidthDp(0f);
            frame.setCornerRadiusDp(16f);
            LinearLayout.LayoutParams frameParams = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT
            );
            frameParams.topMargin = dp(8f);
            frameParams.setMarginStart(dp(20f));
            frameParams.setMarginEnd(dp(20f));
            frame.setLayoutParams(frameParams);

            TextView view = new TextView(activity);
            view.setText(text);
            view.setTypeface(font(R.font.inter_medium));
            view.setTextSize(13f);
            view.setTextColor(color(R.color.textSecondary));
            view.setPadding(dp(14f), dp(12f), dp(14f), dp(12f));
            frame.addView(view);
            content.addView(frame);
        }



        /**
         * Adds body.
         *
         * @param text text value
         */
        private void addBody(String text) {
            TextView view = new TextView(activity);
            view.setText(text);
            view.setTypeface(font(R.font.inter_regular));
            view.setTextSize(13f);
            view.setTextColor(color(R.color.textSecondary));
            view.setLineSpacing((float) dp(3f), 1f);
            view.setPadding(dp(20f), dp(6f), dp(20f), dp(10f));
            content.addView(view);
        }



        /**
         * Adds status.
         *
         * @param text text value
         */
        private void addStatus(String text) {
            TextView view = new TextView(activity);
            view.setText(text);
            view.setTypeface(font(R.font.inter_medium));
            view.setTextSize(14f);
            view.setTextColor(color(R.color.textPrimary));
            view.setPadding(dp(20f), dp(8f), dp(20f), dp(4f));
            content.addView(view);
        }



        /**
         * Adds button.
         *
         * @param label the label
         * @param onClick task to execute
         */
        private void addButton(String label, final Runnable onClick) {
            SquircleButton button = new SquircleButton(activity);
            button.setText(label);
            button.setTypeface(font(R.font.inter_semibold));
            button.setTextSize(16f);
            button.setTextColor(color(R.color.onAccent));
            button.setCornerRadiusDp(26f);
            button.setMinHeight(dp(52f));
            button.setAllCaps(false);
            button.setOnClickListener(v -> onClick.run());
            LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    dp(52f)
            );
            params.topMargin = dp(12f);
            params.setMarginStart(dp(20f));
            params.setMarginEnd(dp(20f));
            content.addView(button, params);
        }



        /**
         * Adds switch row.
         *
         * @param state state to render
         */
        private void addSwitchRow(final SpotifyState state) {
            LinearLayout row = new LinearLayout(activity);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setBackground(ContextCompat.getDrawable(activity, R.drawable.bg_row_press));
            row.setClickable(true);
            row.setFocusable(true);
            row.setPadding(dp(20f), dp(6f), dp(20f), dp(6f));
            row.setMinimumHeight(dp(52f));

            TextView label = new TextView(activity);
            label.setText(activity.getString(R.string.spotify_use_in_sessions));
            label.setTypeface(font(R.font.inter_medium));
            label.setTextSize(15f);
            label.setTextColor(color(R.color.textPrimary));
            row.addView(label, new LinearLayout.LayoutParams(
                    0,
                    ViewGroup.LayoutParams.WRAP_CONTENT,
                    1f
            ));

            final HushSwitch toggle = new HushSwitch(activity);
            toggle.setChecked(state.isEnabled());
            toggle.setEnabled(unlocked);
            toggle.setAlpha(unlocked ? 1f : 0.4f);
            toggle.setOnCheckedChangeListener((control, checked) -> {
                if (!unlocked) {
                    control.setChecked(false);
                    return;
                }
                repository.setEnabled(checked);
            });
            row.addView(toggle);
            row.setOnClickListener(v -> {
                if (!unlocked) {
                    return;
                }
                toggle.setChecked(!toggle.isChecked());
            });
            content.addView(row);
        }



        /**
         * Adds playlists.
         *
         * @param state state to render
         */
        private void addPlaylists(final SpotifyState state) {
            LinearLayout header = new LinearLayout(activity);
            header.setOrientation(LinearLayout.HORIZONTAL);
            header.setGravity(Gravity.CENTER_VERTICAL);
            header.setPadding(dp(20f), dp(12f), dp(20f), dp(4f));
            header.addView(
                    sectionLabel(activity.getString(R.string.spotify_playlists)),
                    new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
            );
            TextView refresh = new TextView(activity);
            refresh.setText(activity.getString(R.string.spotify_refresh));
            refresh.setTypeface(font(R.font.inter_medium));
            refresh.setTextSize(12f);
            refresh.setTextColor(color(R.color.accent));
            refresh.setClickable(true);
            refresh.setPadding(dp(8f), dp(4f), 0, dp(4f));
            refresh.setOnClickListener(v -> repository.refreshPlaylists());
            header.addView(refresh);
            content.addView(header);

            if (state.getPlaylists().isEmpty()) {
                addBody(activity.getString(R.string.spotify_no_playlists));
                return;
            }
            for (SpotifyPlaylist playlist : state.getPlaylists()) {
                content.addView(playlistRow(
                        playlist,
                        playlist.getUri().equals(state.getSelectedUri())
                ));
            }
        }



        /**
         * Plays list row.
         *
         * @param playlist the playlist
         * @param selected the selected
         * @return the resulting value
         */
        private View playlistRow(final SpotifyPlaylist playlist, boolean selected) {
            LinearLayout row = new LinearLayout(activity);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setBackground(ContextCompat.getDrawable(activity, R.drawable.bg_row_press));
            row.setClickable(true);
            row.setFocusable(true);
            row.setPadding(dp(20f), dp(8f), dp(20f), dp(8f));
            row.setMinimumHeight(dp(52f));

            TextView name = new TextView(activity);
            name.setText(playlist.getName());
            name.setTypeface(font(R.font.inter_medium));
            name.setTextSize(15f);
            name.setMaxLines(1);
            name.setEllipsize(TextUtils.TruncateAt.END);
            name.setTextColor(color(selected ? R.color.accent : R.color.textPrimary));
            row.addView(name, new LinearLayout.LayoutParams(
                    0,
                    ViewGroup.LayoutParams.WRAP_CONTENT,
                    1f
            ));
            if (selected) {
                ImageView check = new ImageView(activity);
                check.setImageResource(R.drawable.ic_check);
                check.setColorFilter(color(R.color.accent));
                check.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
                row.addView(check, new LinearLayout.LayoutParams(dp(18f), dp(18f)));
            }
            row.setOnClickListener(v -> {
                repository.selectPlaylist(playlist);
                if (unlocked) {
                    repository.setEnabled(true);
                }
            });
            return row;
        }



        /**
         * Adds text action.
         *
         * @param label the label
         * @param colorRes the color res
         * @param onClick task to execute
         */
        private void addTextAction(String label, int colorRes, final Runnable onClick) {
            TextView view = new TextView(activity);
            view.setText(label);
            view.setTypeface(font(R.font.inter_medium));
            view.setTextSize(14f);
            view.setGravity(Gravity.CENTER_VERTICAL);
            view.setTextColor(color(colorRes));
            view.setMinHeight(dp(48f));
            view.setClickable(true);
            view.setFocusable(true);
            view.setPadding(dp(20f), 0, dp(20f), 0);
            view.setBackground(ContextCompat.getDrawable(activity, R.drawable.bg_row_press));
            view.setOnClickListener(v -> onClick.run());
            content.addView(view);
        }



        /**
         * Adds error.
         *
         * @param message the message
         */
        private void addError(String message) {
            TextView view = new TextView(activity);
            view.setText(message);
            view.setTypeface(font(R.font.inter_regular));
            view.setTextSize(13f);
            view.setTextColor(color(R.color.alert));
            view.setLineSpacing((float) dp(3f), 1f);
            view.setPadding(dp(20f), dp(8f), dp(20f), dp(8f));
            content.addView(view);
        }



        /**
         * Adds done.
         */
        private void addDone() {
            addTextAction(
                    activity.getString(R.string.spotify_done),
                    R.color.textSecondary,
                    dialog::dismiss
            );
        }



        /**
         * Confirm disconnect.
         */
        private void confirmDisconnect() {
            HushSheets.confirm(
                    activity,
                    activity.getString(R.string.spotify_disconnect_title),
                    activity.getString(R.string.spotify_disconnect_message),
                    activity.getString(R.string.spotify_disconnect),
                    true,
                    null,
                    () -> repository.disconnect(),
                    null
            );
        }



        /**
         * Opens spotify.
         */
        private void openSpotify() {
            Intent intent = activity.getPackageManager()
                    .getLaunchIntentForPackage("com.spotify.music");
            if (intent != null) {
                activity.startActivity(intent);
            } else {
                TextView view = new TextView(activity);
                view.setText(activity.getString(R.string.spotify_app_missing));
                view.setTypeface(font(R.font.inter_regular));
                view.setTextSize(13f);
                view.setTextColor(color(R.color.alert));
                view.setPadding(dp(20f), dp(4f), dp(20f), dp(4f));
                content.addView(view);
            }
        }



        /**
         * Section label.
         *
         * @param text text value
         * @return the resulting value
         */
        private TextView sectionLabel(String text) {
            TextView view = new TextView(activity);
            view.setText(text);
            view.setTypeface(font(R.font.inter_medium));
            view.setTextSize(11f);
            view.setLetterSpacing(0.12f);
            view.setAllCaps(true);
            view.setTextColor(color(R.color.textTertiary));
            return view;
        }

        private int color(int id) {
            return ContextCompat.getColor(activity, id);
        }

        private Typeface font(int id) {
            return ResourcesCompat.getFont(activity, id);
        }

        private int dp(float value) {
            return (int) Dimensions.dp(activity, value);
        }
    }



    /**
     * Custom view that draws capped scroll.
     */
    private static final class CappedScrollView extends ScrollView {

        private int maxHeight = 0;

        private CappedScrollView(Context context) {
            super(context);
        }

        private void setMaxHeight(int value) {
            maxHeight = value;
        }



        /**
         * Handles measure.
         *
         * @param widthMeasureSpec the width measure spec
         * @param heightMeasureSpec the height measure spec
         */
        @Override
        protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
            int capped = heightMeasureSpec;
            if (maxHeight > 0) {
                capped = MeasureSpec.makeMeasureSpec(maxHeight, MeasureSpec.AT_MOST);
            }
            super.onMeasure(widthMeasureSpec, capped);
        }
    }
}
