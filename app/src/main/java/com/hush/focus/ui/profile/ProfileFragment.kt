package com.hush.focus.ui.profile

import android.content.Intent
import android.text.InputType
import android.view.Gravity
import android.view.inputmethod.EditorInfo
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.Toast
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.core.content.ContextCompat
import androidx.core.content.res.ResourcesCompat
import androidx.core.view.isVisible
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.LinearLayoutManager
import com.google.android.material.snackbar.Snackbar
import com.hush.focus.BuildConfig
import com.hush.focus.HushApplication
import com.hush.focus.R
import com.hush.focus.data.local.AppSettings
import com.hush.focus.data.local.Preset
import com.hush.focus.data.repo.AchievementCatalog
import com.hush.focus.data.repo.ClaimResult
import com.hush.focus.data.repo.SpotifyRepository
import com.hush.focus.databinding.FragmentProfileBinding
import com.hush.focus.data.spotify.SpotifyState
import com.hush.focus.share.ShareText
import com.hush.focus.ui.design.Dimensions
import com.hush.focus.ui.design.HushSheets
import com.hush.focus.ui.design.HushSwitch
import com.hush.focus.ui.design.SquircleButton
import com.hush.focus.ui.design.SquircleFrameLayout
import com.hush.focus.ui.design.SpotifySheet
import com.hush.focus.ui.login.LoginActivity
import kotlinx.coroutines.launch

class ProfileFragment : Fragment() {

    private var _binding: FragmentProfileBinding? = null
    private val binding get() = _binding!!

    private val viewModel: ProfileViewModel by viewModels()

    private lateinit var achievementAdapter: AchievementAdapter
    private lateinit var presetAdapter: PresetAdapter
    private lateinit var questRows: List<QuestRowViews>
    private var bindingSettings = false
    private var latestLevel = 1
    private var spotifyState = SpotifyState()

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentProfileBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        setupAchievements()
        setupPresets()
        setupQuestRows()
        setupSettings()

        binding.profileSignIn.setOnClickListener {
            startActivity(Intent(requireContext(), LoginActivity::class.java))
        }
        binding.presetAdd.setOnClickListener { showPresetDialog(null) }
        binding.levelRing.importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
        binding.appVersion.text =
            getString(R.string.profile_screen_version, BuildConfig.VERSION_NAME)

        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                launch { viewModel.uiState.collect { state -> render(state) } }
                launch { viewModel.events.collect { event -> handleEvent(event) } }
                launch {
                    val container = (requireActivity().application as HushApplication).container
                    container.spotifyRepository.state.collect { state ->
                        spotifyState = state
                        updateSpotifyRow()
                    }
                }
            }
        }
    }

    override fun onDestroyView() {
        binding.achievementsRecycler.adapter = null
        binding.presetsRecycler.adapter = null
        _binding = null
        super.onDestroyView()
    }

    private fun setupAchievements() {
        achievementAdapter = AchievementAdapter { item ->
            val definition = AchievementCatalog.byId(item.id)
            if (definition != null) {
                Snackbar.make(
                    binding.root,
                    getString(definition.descriptionRes),
                    Snackbar.LENGTH_LONG
                ).show()
            }
        }
        binding.achievementsRecycler.apply {
            layoutManager = GridLayoutManager(requireContext(), 3)
            adapter = achievementAdapter
            isNestedScrollingEnabled = false
        }
    }

    private fun setupPresets() {
        presetAdapter = PresetAdapter(
            onEdit = { preset -> showPresetDialog(preset) },
            onDelete = { preset -> confirmDeletePreset(preset) }
        )
        binding.presetsRecycler.apply {
            layoutManager = LinearLayoutManager(requireContext())
            adapter = presetAdapter
            isNestedScrollingEnabled = false
        }
    }

    private fun setupQuestRows() {
        questRows = listOf(
            QuestRowViews(
                row = binding.questRow1,
                title = binding.questTitle1,
                description = binding.questDescription1,
                progress = binding.questProgress1,
                reward = binding.questReward1,
                claim = binding.questClaim1,
                claimed = binding.questClaimed1
            ),
            QuestRowViews(
                row = binding.questRow2,
                title = binding.questTitle2,
                description = binding.questDescription2,
                progress = binding.questProgress2,
                reward = binding.questReward2,
                claim = binding.questClaim2,
                claimed = binding.questClaimed2
            ),
            QuestRowViews(
                row = binding.questRow3,
                title = binding.questTitle3,
                description = binding.questDescription3,
                progress = binding.questProgress3,
                reward = binding.questReward3,
                claim = binding.questClaim3,
                claimed = binding.questClaimed3
            )
        )
    }

    private fun setupSettings() {
        binding.strictSwitch.setOnCheckedChangeListener { _, checked ->
            if (!bindingSettings) viewModel.setStrictDefault(checked)
        }
        binding.hapticsSwitch.setOnCheckedChangeListener { _, checked ->
            if (!bindingSettings) viewModel.setHaptics(checked)
        }
        binding.soundSwitch.setOnCheckedChangeListener { _, checked ->
            if (!bindingSettings) viewModel.setSoundOnStart(checked)
        }
        binding.strictRow.setOnClickListener { binding.strictSwitch.toggle() }
        binding.hapticsRow.setOnClickListener { binding.hapticsSwitch.toggle() }
        binding.soundRow.setOnClickListener { binding.soundSwitch.toggle() }
        binding.spotifyRow.setOnClickListener {
            SpotifySheet.show(requireActivity(), latestLevel)
        }
        binding.graceRow.setOnClickListener { showGraceDialog() }
        binding.shareWeekRow.setOnClickListener { shareWeek() }
        binding.signOutRow.setOnClickListener { confirmSignOut() }
    }

    private fun render(state: ProfileUiState) {
        latestLevel = state.level
        updateSpotifyRow()
        binding.profileDisplayName.text =
            state.displayName ?: getString(R.string.profile_guest)
        binding.profileSignIn.isVisible = state.isGuest

        binding.levelRing.progress = state.levelFraction
        binding.levelTitle.text = getString(R.string.profile_level, state.level)
        binding.xpProgress.text = getString(
            R.string.profile_xp_progress,
            state.xpIntoLevel,
            state.xpForLevel
        )
        binding.xpToNext.text = getString(
            R.string.profile_xp_to_next,
            state.xpToNextLevel,
            state.nextLevel
        )
        binding.statStreak.text = getString(R.string.profile_streak_days, state.streak)
        binding.statFreezes.text = getString(R.string.profile_freezes_value, state.freezes)
        binding.statTokens.text = getString(R.string.profile_tokens_value, state.tokens)
        binding.statSessions.text = getString(R.string.profile_screen_stat_value, state.sessions)

        binding.achievementCount.text = getString(
            R.string.profile_achievements_count,
            state.unlockedAchievements,
            state.totalAchievements
        )
        achievementAdapter.submitList(state.achievements)

        renderQuests(state.quests)

        presetAdapter.submitList(state.presets)
        binding.presetsEmpty.isVisible = state.presets.isEmpty()
        binding.presetsRecycler.isVisible = state.presets.isNotEmpty()

        renderSettings(state.settings)
    }

    private fun renderQuests(quests: List<QuestItem>) {
        binding.questsEmpty.isVisible = quests.isEmpty()
        questRows.forEachIndexed { index, views ->
            val quest = quests.getOrNull(index)
            val copy = quest?.let { questCopy(it.type) }
            if (quest == null || copy == null) {
                views.row.isVisible = false
                return@forEachIndexed
            }

            views.row.isVisible = true
            views.title.setText(copy.first)
            views.description.setText(copy.second)
            views.progress.text = getString(
                R.string.profile_quest_progress,
                quest.progress,
                quest.target
            )
            views.reward.text = getString(R.string.quest_reward, quest.xpReward)
            views.claim.isVisible = quest.claimable
            views.claimed.isVisible = quest.claimed
            views.claim.setOnClickListener { viewModel.claimQuest(quest.id) }
        }
    }

    private fun updateSpotifyRow() {
        if (_binding == null) return
        val locked = latestLevel < SpotifyRepository.UNLOCK_LEVEL
        binding.spotifyValue.text = when {
            locked -> getString(R.string.spotify_value_locked, SpotifyRepository.UNLOCK_LEVEL)
            spotifyState.connected -> getString(R.string.spotify_value_connected)
            else -> getString(R.string.spotify_value_off)
        }
    }

    private fun renderSettings(settings: AppSettings) {
        bindingSettings = true
        binding.strictSwitch.isChecked = settings.defaultStrict
        binding.hapticsSwitch.isChecked = settings.haptics
        binding.soundSwitch.isChecked = settings.soundOnStart
        bindingSettings = false

        binding.graceValue.text =
            getString(R.string.profile_setting_grace_value, settings.graceSec)
    }

    private fun handleEvent(event: ProfileEvent) {
        when (event) {
            is ProfileEvent.QuestClaimed -> showClaimResult(event.result)
            ProfileEvent.SignedOut -> {
                val intent = Intent(requireContext(), LoginActivity::class.java).apply {
                    flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
                }
                startActivity(intent)
            }
        }
    }

    private fun showClaimResult(result: ClaimResult) {
        val message = if (result.leveledUp) {
            getString(
                R.string.profile_screen_claim_level_up,
                result.xp,
                result.newLevel
            )
        } else {
            getString(R.string.quest_reward, result.xp)
        }
        Snackbar.make(binding.root, message, Snackbar.LENGTH_SHORT).show()
    }

    private fun showGraceDialog() {
        val options = intArrayOf(5, 10, 15, 20)
        val current = viewModel.uiState.value.settings.graceSec
        HushSheets.showActions(
            context = requireContext(),
            title = getString(R.string.profile_setting_grace),
            actions = options.map { seconds ->
                HushSheets.Action(
                    label = getString(R.string.profile_setting_grace_value, seconds),
                    primary = seconds == current
                ) { viewModel.setGraceSec(seconds) }
            }
        )
    }

    private fun shareWeek() {
        val state = viewModel.uiState.value
        ShareText.shareWeek(
            requireContext(),
            state.completedSessions,
            state.bestStreak
        )
    }

    private fun showPresetDialog(preset: Preset?) {
        val context = requireContext()
        fun field(hint: String, initial: String, numeric: Boolean): EditText {
            val input = EditText(context).apply {
                background = null
                this.hint = hint
                setText(initial)
                setTextColor(ContextCompat.getColor(context, R.color.textPrimary))
                setHintTextColor(ContextCompat.getColor(context, R.color.textTertiary))
                setPadding(Dimensions.dp(context, 16f).toInt(), 0, Dimensions.dp(context, 16f).toInt(), 0)
                textSize = 17f
                typeface = ResourcesCompat.getFont(context, R.font.inter_regular)
                inputType = if (numeric) InputType.TYPE_CLASS_NUMBER else InputType.TYPE_CLASS_TEXT
                setSingleLine(true)
                imeOptions = if (numeric) EditorInfo.IME_ACTION_DONE else EditorInfo.IME_ACTION_NEXT
            }
            val wrapper = SquircleFrameLayout(context).apply {
                fillColor = ContextCompat.getColor(context, R.color.surface2)
                strokeColor = ContextCompat.getColor(context, R.color.transparent)
                strokeWidthDp = 0f
                cornerRadiusDp = 14f
                addView(input, LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.MATCH_PARENT
                ))
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    Dimensions.dp(context, 54f).toInt()
                )
            }
            input.tag = wrapper
            return input
        }

        val nameInput = field(getString(R.string.profile_preset_name), preset?.name.orEmpty(), false)
        val minutesInput = field(
            getString(R.string.profile_preset_minutes),
            (preset?.minutes ?: 25).toString(),
            true
        )
        val strictSwitch = HushSwitch(context).apply {
            isChecked = preset?.strict ?: false
        }
        val strictRow = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(Dimensions.dp(context, 16f).toInt(), 0, Dimensions.dp(context, 16f).toInt(), 0)
            minimumHeight = Dimensions.dp(context, 52f).toInt()
            addView(TextView(context).apply {
                text = getString(R.string.profile_preset_strict)
                setTextColor(ContextCompat.getColor(context, R.color.textPrimary))
                textSize = 16f
                typeface = ResourcesCompat.getFont(context, R.font.inter_regular)
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
            })
            addView(strictSwitch)
            background = ContextCompat.getDrawable(context, R.drawable.bg_row_press)
            isClickable = true
            setOnClickListener { strictSwitch.toggle() }
        }

        val content = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(Dimensions.dp(context, 20f).toInt(), 0, Dimensions.dp(context, 20f).toInt(), 0)
            addView((nameInput.tag as View), LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                Dimensions.dp(context, 54f).toInt()
            ).apply { topMargin = Dimensions.dp(context, 16f).toInt() })
            addView((minutesInput.tag as View), LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                Dimensions.dp(context, 54f).toInt()
            ).apply { topMargin = Dimensions.dp(context, 8f).toInt() })
            addView(strictRow, LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { topMargin = Dimensions.dp(context, 6f).toInt() })
        }

        HushSheets.showCustom(
            context = context,
            title = getString(if (preset == null) R.string.profile_preset_new else R.string.profile_preset_edit),
            content = content,
            confirmLabel = getString(R.string.action_save)
        ) {
            val name = nameInput.text?.toString()?.trim().orEmpty()
            val minutes = minutesInput.text?.toString()?.trim()?.toIntOrNull()
            if (name.isBlank() || minutes == null || minutes !in 1..180) {
                Toast.makeText(context, R.string.profile_preset_invalid, Toast.LENGTH_SHORT).show()
                false
            } else {
                viewModel.savePreset(
                    Preset(
                        id = preset?.id ?: 0L,
                        name = name,
                        minutes = minutes,
                        soundId = preset?.soundId,
                        strict = strictSwitch.isChecked
                    )
                )
                true
            }
        }
    }

    private fun confirmDeletePreset(preset: Preset) {
        HushSheets.confirm(
            context = requireContext(),
            title = getString(R.string.profile_preset_delete_title),
            message = getString(R.string.profile_preset_delete_message),
            confirmLabel = getString(R.string.action_delete),
            destructive = true,
            onConfirm = { viewModel.deletePreset(preset) }
        )
    }

    private fun confirmSignOut() {
        HushSheets.confirm(
            context = requireContext(),
            title = getString(R.string.profile_sign_out_title),
            message = getString(R.string.profile_sign_out_message),
            confirmLabel = getString(R.string.profile_sign_out_confirm),
            destructive = true,
            onConfirm = { viewModel.signOut() }
        )
    }

    private fun questCopy(type: String): Pair<Int, Int>? = when (type) {
        "complete_sessions" ->
            R.string.quest_complete_sessions_title to R.string.quest_complete_sessions_desc
        "try_new_sound" ->
            R.string.quest_try_new_sound_title to R.string.quest_try_new_sound_desc
        "low_strikes" ->
            R.string.quest_low_strikes_title to R.string.quest_low_strikes_desc
        else -> null
    }

    private data class QuestRowViews(
        val row: View,
        val title: TextView,
        val description: TextView,
        val progress: TextView,
        val reward: TextView,
        val claim: SquircleButton,
        val claimed: View
    )
}
