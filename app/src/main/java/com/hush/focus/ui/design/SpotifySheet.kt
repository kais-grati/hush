package com.hush.focus.ui.design

import android.app.Activity
import android.app.Dialog
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.ColorDrawable
import android.graphics.drawable.GradientDrawable
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.view.WindowManager
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import androidx.core.content.ContextCompat
import androidx.core.content.res.ResourcesCompat
import androidx.core.view.isVisible
import com.hush.focus.HushApplication
import com.hush.focus.R
import com.hush.focus.data.repo.SpotifyRepository
import com.hush.focus.data.spotify.SpotifyPlaylist
import com.hush.focus.data.spotify.SpotifyState
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

/**
 * The level-12 Spotify unlock. Connection, playlist choice and the session
 * switch live here; the sheet is shared by Profile and the timer screen.
 */
object SpotifySheet {

    fun show(activity: Activity, level: Int) {
        if (activity.isFinishing) return
        val container = (activity.application as HushApplication).container
        SpotifyDialog(activity, container.spotifyRepository, level).show()
    }

    private class SpotifyDialog(
        private val activity: Activity,
        private val repository: SpotifyRepository,
        private val level: Int
    ) {
        private val dialog = Dialog(activity, R.style.Theme_Hush_Sheet)
        private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
        private val content = LinearLayout(activity).apply { orientation = LinearLayout.VERTICAL }
        private val scroll = CappedScrollView(activity).apply {
            isFillViewport = false
            overScrollMode = View.OVER_SCROLL_NEVER
            maxHeight = (activity.resources.displayMetrics.heightPixels * 0.8f).toInt()
            addView(content, ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
        }

        private val unlocked = level >= SpotifyRepository.UNLOCK_LEVEL

        init {
            val root = FrameLayout(activity)
            root.setPadding(dp(12f), 0, dp(12f), dp(20f))
            val card = SquircleFrameLayout(activity).apply {
                fillColor = color(R.color.surface1)
                strokeColor = color(R.color.hairline)
                strokeWidthDp = 1f
                cornerRadiusDp = 28f
                clipToOutline = true
            }
            val column = LinearLayout(activity).apply { orientation = LinearLayout.VERTICAL }
            column.addView(View(activity).apply {
                background = GradientDrawable().apply {
                    shape = GradientDrawable.RECTANGLE
                    cornerRadius = dp(2f).toFloat()
                    setColor(color(R.color.surface3))
                }
            }, LinearLayout.LayoutParams(dp(36f), dp(4f)).apply {
                gravity = Gravity.CENTER_HORIZONTAL
                topMargin = dp(8f)
                bottomMargin = dp(4f)
            })
            scroll.layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            )
            column.addView(scroll)
            card.addView(
                column,
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            )
            root.addView(
                card,
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            )
            dialog.setContentView(root)
            dialog.window?.apply {
                setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))
                setDimAmount(0.55f)
                addFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND)
                setGravity(Gravity.BOTTOM)
            }
            dialog.setOnShowListener {
                dialog.window?.setLayout(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT
                )
            }
            dialog.setOnDismissListener { scope.cancel() }
        }

        fun show() {
            render(repository.state.value)
            dialog.show()
            scope.launch {
                repository.state.collect { render(it) }
            }
            scope.launch {
                val snapshot = repository.state.value
                if (snapshot.connected) {
                    if (snapshot.playlists.isEmpty()) repository.refreshPlaylists()
                    if (snapshot.userName == null || snapshot.premium == null) {
                        repository.refreshAccount()
                    }
                }
            }
        }

        private fun render(state: SpotifyState) {
            content.removeAllViews()
            addTitle()
            if (!state.configured) {
                addBody(activity.getString(R.string.spotify_not_configured))
                addDone()
                return
            }

            if (!unlocked) {
                addBanner(
                    activity.getString(
                        R.string.spotify_locked_banner,
                        SpotifyRepository.UNLOCK_LEVEL,
                        SpotifyRepository.UNLOCK_LEVEL - level
                    )
                )
            }

            if (!state.connected) {
                addBody(activity.getString(R.string.spotify_connect_hint))
                if (state.connecting) {
                    addStatus(activity.getString(R.string.spotify_connecting))
                } else {
                    addButton(activity.getString(R.string.spotify_connect)) {
                        scope.launch { repository.connect(activity) }
                    }
                }
            } else {
                val name = state.userName ?: activity.getString(R.string.spotify_label)
                addStatus(activity.getString(R.string.spotify_connected_as, name))
                if (state.premium == false) {
                    addBody(activity.getString(R.string.spotify_free_warning))
                }
                addSwitchRow(state)
                addPlaylists(state)
                addTextAction(activity.getString(R.string.spotify_open_app)) { openSpotify() }
                addTextAction(
                    activity.getString(R.string.spotify_disconnect),
                    colorRes = R.color.textSecondary
                ) { confirmDisconnect() }
            }

            state.error?.let { addError(it) }
            addDone()
        }

        private fun addTitle() {
            content.addView(TextView(activity).apply {
                text = activity.getString(R.string.spotify_label)
                typeface = font(R.font.inter_semibold)
                textSize = 22f
                setTextColor(color(R.color.textPrimary))
                includeFontPadding = false
                setPadding(dp(20f), dp(10f), dp(20f), 0)
            })
            content.addView(TextView(activity).apply {
                text = activity.getString(R.string.spotify_tagline)
                typeface = font(R.font.inter_regular)
                textSize = 14f
                setTextColor(color(R.color.textSecondary))
                setLineSpacing(dp(3f).toFloat(), 1f)
                setPadding(dp(20f), dp(4f), dp(20f), dp(8f))
            })
        }

        private fun addBanner(text: String) {
            val frame = SquircleFrameLayout(activity).apply {
                fillColor = color(R.color.surface2)
                strokeWidthDp = 0f
                cornerRadiusDp = 16f
                layoutParams = LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT
                ).apply {
                    topMargin = dp(8f)
                    marginStart = dp(20f)
                    marginEnd = dp(20f)
                }
            }
            frame.addView(TextView(activity).apply {
                this.text = text
                typeface = font(R.font.inter_medium)
                textSize = 13f
                setTextColor(color(R.color.textSecondary))
                setPadding(dp(14f), dp(12f), dp(14f), dp(12f))
            })
            content.addView(frame)
        }

        private fun addBody(text: String) {
            content.addView(TextView(activity).apply {
                this.text = text
                typeface = font(R.font.inter_regular)
                textSize = 13f
                setTextColor(color(R.color.textSecondary))
                setLineSpacing(dp(3f).toFloat(), 1f)
                setPadding(dp(20f), dp(6f), dp(20f), dp(10f))
            })
        }

        private fun addStatus(text: String) {
            content.addView(TextView(activity).apply {
                this.text = text
                typeface = font(R.font.inter_medium)
                textSize = 14f
                setTextColor(color(R.color.textPrimary))
                setPadding(dp(20f), dp(8f), dp(20f), dp(4f))
            })
        }

        private fun addButton(label: String, onClick: () -> Unit) {
            val button = SquircleButton(activity).apply {
                text = label
                typeface = font(R.font.inter_semibold)
                textSize = 16f
                setTextColor(color(R.color.onAccent))
                cornerRadiusDp = 26f
                minHeight = dp(52f)
                isAllCaps = false
                setOnClickListener { onClick() }
            }
            content.addView(button, LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                dp(52f)
            ).apply {
                topMargin = dp(12f)
                marginStart = dp(20f)
                marginEnd = dp(20f)
            })
        }

        private fun addSwitchRow(state: SpotifyState) {
            val row = LinearLayout(activity).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                background = ContextCompat.getDrawable(activity, R.drawable.bg_row_press)
                isClickable = true
                isFocusable = true
                setPadding(dp(20f), dp(6f), dp(20f), dp(6f))
                minimumHeight = dp(52f)
            }
            row.addView(TextView(activity).apply {
                text = activity.getString(R.string.spotify_use_in_sessions)
                typeface = font(R.font.inter_medium)
                textSize = 15f
                setTextColor(color(R.color.textPrimary))
            }, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
            val toggle = HushSwitch(activity).apply {
                isChecked = state.enabled
                isEnabled = unlocked
                alpha = if (unlocked) 1f else 0.4f
            }
            toggle.setOnCheckedChangeListener { control, checked ->
                if (!unlocked) {
                    control.isChecked = false
                    return@setOnCheckedChangeListener
                }
                scope.launch { repository.setEnabled(checked) }
            }
            row.addView(toggle)
            row.setOnClickListener {
                if (!unlocked) return@setOnClickListener
                toggle.isChecked = !toggle.isChecked
            }
            content.addView(row)
        }

        private fun addPlaylists(state: SpotifyState) {
            val header = LinearLayout(activity).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                setPadding(dp(20f), dp(12f), dp(20f), dp(4f))
            }
            header.addView(sectionLabel(activity.getString(R.string.spotify_playlists)), LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
            header.addView(TextView(activity).apply {
                text = activity.getString(R.string.spotify_refresh)
                typeface = font(R.font.inter_medium)
                textSize = 12f
                setTextColor(color(R.color.accent))
                isClickable = true
                setPadding(dp(8f), dp(4f), 0, dp(4f))
                setOnClickListener { scope.launch { repository.refreshPlaylists() } }
            })
            content.addView(header)

            if (state.playlists.isEmpty()) {
                addBody(activity.getString(R.string.spotify_no_playlists))
                return
            }
            state.playlists.forEach { playlist ->
                content.addView(playlistRow(playlist, playlist.uri == state.selectedUri))
            }
        }

        private fun playlistRow(playlist: SpotifyPlaylist, selected: Boolean): View {
            val row = LinearLayout(activity).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                background = ContextCompat.getDrawable(activity, R.drawable.bg_row_press)
                isClickable = true
                isFocusable = true
                setPadding(dp(20f), dp(8f), dp(20f), dp(8f))
                minimumHeight = dp(52f)
            }
            val titles = LinearLayout(activity).apply { orientation = LinearLayout.VERTICAL }
            titles.addView(TextView(activity).apply {
                text = playlist.name
                typeface = font(R.font.inter_medium)
                textSize = 15f
                maxLines = 1
                ellipsize = android.text.TextUtils.TruncateAt.END
                setTextColor(color(if (selected) R.color.accent else R.color.textPrimary))
            })
            titles.addView(TextView(activity).apply {
                text = activity.resources.getQuantityString(
                    R.plurals.spotify_track_count,
                    playlist.trackCount,
                    playlist.trackCount
                )
                typeface = font(R.font.inter_regular)
                textSize = 12f
                setTextColor(color(R.color.textSecondary))
            })
            row.addView(titles, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
            if (selected) {
                row.addView(ImageView(activity).apply {
                    setImageResource(R.drawable.ic_check)
                    setColorFilter(color(R.color.accent))
                    importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
                }, LinearLayout.LayoutParams(dp(18f), dp(18f)))
            }
            row.setOnClickListener {
                scope.launch {
                    repository.selectPlaylist(playlist)
                    if (unlocked) repository.setEnabled(true)
                }
            }
            return row
        }

        private fun addTextAction(
            label: String,
            colorRes: Int = R.color.accent,
            onClick: () -> Unit
        ) {
            content.addView(TextView(activity).apply {
                text = label
                typeface = font(R.font.inter_medium)
                textSize = 14f
                gravity = Gravity.CENTER_VERTICAL
                setTextColor(color(colorRes))
                minHeight = dp(48f)
                isClickable = true
                isFocusable = true
                setPadding(dp(20f), 0, dp(20f), 0)
                background = ContextCompat.getDrawable(activity, R.drawable.bg_row_press)
                setOnClickListener { onClick() }
            })
        }

        private fun addError(message: String) {
            content.addView(TextView(activity).apply {
                text = message
                typeface = font(R.font.inter_regular)
                textSize = 13f
                setTextColor(color(R.color.alert))
                setLineSpacing(dp(3f).toFloat(), 1f)
                setPadding(dp(20f), dp(8f), dp(20f), dp(8f))
            })
        }

        private fun addDone() {
            addTextAction(activity.getString(R.string.spotify_done), R.color.textSecondary) {
                dialog.dismiss()
            }
        }

        private fun confirmDisconnect() {
            HushSheets.confirm(
                context = activity,
                title = activity.getString(R.string.spotify_disconnect_title),
                message = activity.getString(R.string.spotify_disconnect_message),
                confirmLabel = activity.getString(R.string.spotify_disconnect),
                destructive = true,
                onConfirm = { scope.launch { repository.disconnect() } }
            )
        }

        private fun openSpotify() {
            val intent = activity.packageManager.getLaunchIntentForPackage("com.spotify.music")
            if (intent != null) {
                activity.startActivity(intent)
            } else {
                content.addView(TextView(activity).apply {
                    text = activity.getString(R.string.spotify_app_missing)
                    typeface = font(R.font.inter_regular)
                    textSize = 13f
                    setTextColor(color(R.color.alert))
                    setPadding(dp(20f), dp(4f), dp(20f), dp(4f))
                })
            }
        }

        private fun sectionLabel(text: String) = TextView(activity).apply {
            this.text = text
            typeface = font(R.font.inter_medium)
            textSize = 11f
            letterSpacing = 0.12f
            isAllCaps = true
            setTextColor(color(R.color.textTertiary))
        }

        private fun color(id: Int) = ContextCompat.getColor(activity, id)

        private fun font(id: Int): Typeface? = ResourcesCompat.getFont(activity, id)

        private fun dp(value: Float) = Dimensions.dp(activity, value).toInt()
    }

    private class CappedScrollView(context: Context) : ScrollView(context) {
        var maxHeight: Int = 0

        override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
            val capped = if (maxHeight > 0) {
                MeasureSpec.makeMeasureSpec(maxHeight, MeasureSpec.AT_MOST)
            } else {
                heightMeasureSpec
            }
            super.onMeasure(widthMeasureSpec, capped)
        }
    }
}
