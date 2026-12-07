package com.hush.focus.app

import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.view.View
import androidx.appcompat.app.AppCompatActivity
import androidx.constraintlayout.widget.ConstraintLayout
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.updateLayoutParams
import androidx.core.view.updatePadding
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.navigation.NavController
import androidx.navigation.NavOptions
import androidx.navigation.fragment.NavHostFragment
import com.hush.focus.HushApplication
import com.hush.focus.R
import com.hush.focus.data.local.AppSettings
import com.hush.focus.databinding.ActivityMainBinding
import com.hush.focus.session.SessionStore
import com.hush.focus.session.isSessionActive
import com.hush.focus.ui.design.HushTabBar
import com.hush.focus.ui.design.HushTabBar.Tab
import com.hush.focus.ui.login.LoginActivity
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

class MainActivity : AppCompatActivity() {

    companion object {
        const val EXTRA_NAVIGATE_TO = "navigate_to"
        const val EXTRA_SESSION_ID = "session_id"
        const val DEST_SUMMARY = "summary"
    }

    private lateinit var binding: ActivityMainBinding
    private lateinit var navController: NavController
    private lateinit var container: AppContainer

    private var loginPrompted = false
    private var onboardingShown = false
    private var latestSettings: AppSettings? = null
    private var navBarInset = 0
    private var handledNotificationIntent = false
    private val tabIds = setOf(
        R.id.timerFragment,
        R.id.soundsFragment,
        R.id.historyFragment,
        R.id.profileFragment
    )

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        WindowCompat.setDecorFitsSystemWindows(window, false)
        window.statusBarColor = Color.TRANSPARENT
        window.navigationBarColor = Color.TRANSPARENT
        WindowCompat.getInsetsController(window, window.decorView).apply {
            isAppearanceLightStatusBars = false
            isAppearanceLightNavigationBars = false
        }

        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        container = (application as HushApplication).container
        val host = supportFragmentManager.findFragmentById(R.id.nav_host_fragment) as NavHostFragment
        navController = host.navController
        setupTabBar()

        navController.addOnDestinationChangedListener { _, destination, _ ->
            updateChrome(destination.id)
            maybePromptLogin()
            if (destination.id == R.id.timerFragment) {
                handleNotificationIntent(intent)
            }
        }

        ViewCompat.setOnApplyWindowInsetsListener(binding.root) { _, insets ->
            val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            navBarInset = bars.bottom
            binding.navContainer.updatePadding(top = bars.top)
            binding.tabBar.updateLayoutParams<ConstraintLayout.LayoutParams> {
                bottomMargin = dp(8f) + bars.bottom
            }
            updateChrome(navController.currentDestination?.id)
            insets
        }

        observeSession()
        observeStartup()
        handleNotificationIntent(intent)
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handledNotificationIntent = false
        handleNotificationIntent(intent)
    }

    private fun setupTabBar() {
        binding.tabBar.setTabs(
            listOf(
                Tab(R.id.timerFragment, R.drawable.ic_timer, R.string.nav_timer),
                Tab(R.id.soundsFragment, R.drawable.ic_sounds, R.string.nav_sounds),
                Tab(R.id.historyFragment, R.drawable.ic_history, R.string.nav_history),
                Tab(R.id.profileFragment, R.drawable.ic_profile, R.string.nav_profile)
            )
        )
        binding.tabBar.setOnTabSelectedListener { destinationId ->
            if (navController.currentDestination?.id == destinationId) return@setOnTabSelectedListener
            val options = NavOptions.Builder()
                .setLaunchSingleTop(true)
                .setPopUpTo(R.id.timerFragment, false)
                .build()
            navController.navigate(destinationId, null, options)
        }
    }

    private fun observeSession() {
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                SessionStore.state.collect { updateChrome(navController.currentDestination?.id) }
            }
        }
    }

    private fun observeStartup() {
        lifecycleScope.launch {
            val settingsFlow = container.settingsStore.settings
            launch {
                settingsFlow.map { it.onboardingDone }.distinctUntilChanged().collect { done ->
                    if (!done && !onboardingShown) {
                        onboardingShown = true
                        if (navController.currentDestination?.id != R.id.onboardingFragment) {
                            navController.navigate(R.id.onboardingFragment)
                        }
                    }
                    maybePromptLogin()
                }
            }
            launch {
                settingsFlow.collect {
                    latestSettings = it
                    maybePromptLogin()
                }
            }
            launch {
                container.authRepository.ready.collect { maybePromptLogin() }
            }
            launch {
                container.authRepository.user.collect { maybePromptLogin() }
            }
        }
    }

    private fun maybePromptLogin() {
        val settings = latestSettings ?: return
        if (!settings.onboardingDone) return
        if (!container.authRepository.ready.value) return
        if (navController.currentDestination?.id == R.id.onboardingFragment) return
        if (container.authRepository.user.value != null) {
            loginPrompted = true
            return
        }
        if (loginPrompted) return
        if (isFinishing || isDestroyed) return
        loginPrompted = true
        startActivity(Intent(this, LoginActivity::class.java))
    }

    private fun updateChrome(destinationId: Int?) {
        if (destinationId == null) return
        val hiddenDestination = destinationId in setOf(
            R.id.onboardingFragment,
            R.id.soundDetailFragment,
            R.id.sessionSummaryFragment
        )
        val sessionActive = SessionStore.state.value.isSessionActive()
        val hideBar = hiddenDestination || sessionActive
        binding.tabBar.visibility = if (hideBar) View.GONE else View.VISIBLE
        if (hideBar) {
            binding.tabBar.clearSelection()
        } else if (destinationId in tabIds) {
            binding.tabBar.setSelected(destinationId)
        } else {
            binding.tabBar.clearSelection()
        }

        val params = binding.navContainer.layoutParams as ConstraintLayout.LayoutParams
        if (hideBar) {
            params.bottomToTop = ConstraintLayout.LayoutParams.UNSET
            params.bottomToBottom = ConstraintLayout.LayoutParams.PARENT_ID
            binding.navContainer.updatePadding(bottom = navBarInset)
        } else {
            params.bottomToBottom = ConstraintLayout.LayoutParams.UNSET
            params.bottomToTop = R.id.tab_bar
            binding.navContainer.updatePadding(bottom = 0)
        }
        binding.navContainer.layoutParams = params
    }

    private fun handleNotificationIntent(intent: Intent?) {
        if (handledNotificationIntent) return
        val target = intent?.getStringExtra(EXTRA_NAVIGATE_TO) ?: return
        if (target != DEST_SUMMARY) return
        val sessionId = intent.getLongExtra(EXTRA_SESSION_ID, -1L)
        if (sessionId <= 0L) return
        if (latestSettings?.onboardingDone == false) return
        handledNotificationIntent = true
        val options = NavOptions.Builder()
            .setLaunchSingleTop(true)
            .setPopUpTo(R.id.timerFragment, false)
            .build()
        runCatching {
            navController.navigate(
                R.id.sessionSummaryFragment,
                Bundle().apply { putLong("sessionId", sessionId) },
                options
            )
        }
        intent.removeExtra(EXTRA_NAVIGATE_TO)
    }

    private fun dp(value: Float): Int = (value * resources.displayMetrics.density).toInt()
}
