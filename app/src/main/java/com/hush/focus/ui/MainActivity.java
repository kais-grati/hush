package com.hush.focus.ui;

import android.content.Intent;
import android.graphics.Color;
import android.os.Bundle;
import android.view.View;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.constraintlayout.widget.ConstraintLayout;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.navigation.NavController;
import androidx.navigation.NavOptions;
import androidx.navigation.fragment.NavHostFragment;

import com.hush.focus.R;
import com.hush.focus.app.AppContainer;
import com.hush.focus.data.local.AppSettings;
import com.hush.focus.data.local.User;
import com.hush.focus.data.repo.AuthRepository;
import com.hush.focus.databinding.ActivityMainBinding;
import com.hush.focus.session.SessionStore;
import com.hush.focus.ui.design.HushTabBar;
import com.hush.focus.ui.login.LoginActivity;

import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import io.reactivex.rxjava3.android.schedulers.AndroidSchedulers;
import io.reactivex.rxjava3.disposables.Disposable;

/**
 * Activity that hosts the main screen.
 */
public class MainActivity extends AppCompatActivity {

    public static final String EXTRA_NAVIGATE_TO = "navigate_to";
    public static final String EXTRA_SESSION_ID = "session_id";
    public static final String DEST_SUMMARY = "summary";

    private ActivityMainBinding binding;
    private NavController navController;
    private AppContainer container;

    private boolean loginPrompted = false;
    private boolean onboardingShown = false;
    private AppSettings latestSettings;
    private int navBarInset = 0;
    private boolean handledNotificationIntent = false;
    private Disposable sessionSubscription;
    private final Set<Integer> tabIds = new HashSet<>(Arrays.asList(
            R.id.timerFragment,
            R.id.soundsFragment,
            R.id.historyFragment,
            R.id.profileFragment
    ));



    /**
     * Initializes the component and its views.
     *
     * @param savedInstanceState the saved instance state
     */
    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        WindowCompat.setDecorFitsSystemWindows(getWindow(), false);
        getWindow().setStatusBarColor(Color.TRANSPARENT);
        getWindow().setNavigationBarColor(Color.TRANSPARENT);
        WindowCompat.getInsetsController(getWindow(), getWindow().getDecorView())
                .setAppearanceLightStatusBars(false);
        WindowCompat.getInsetsController(getWindow(), getWindow().getDecorView())
                .setAppearanceLightNavigationBars(false);

        binding = ActivityMainBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        container = AppContainer.get(this);
        container.getPlayerRepository().ensureInitialized();
        container.getSoundRepository().lastSyncedAt().thenAccept(lastSynced -> {
            long now = System.currentTimeMillis();
            boolean stale = lastSynced == null
                    || lastSynced <= 0L
                    || now - lastSynced > java.util.concurrent.TimeUnit.HOURS.toMillis(6);
            if (stale) {
                container.getSoundRepository().sync();
            }
        });
        NavHostFragment host = (NavHostFragment) getSupportFragmentManager()
                .findFragmentById(R.id.nav_host_fragment);
        if (host == null) {
            throw new IllegalStateException("Java nav host missing");
        }
        navController = host.getNavController();
        setupTabBar();

        navController.addOnDestinationChangedListener((controller, destination, arguments) -> {
            updateChrome(destination.getId());
            maybePromptLogin();
            if (destination.getId() == R.id.timerFragment) {
                handleNotificationIntent(getIntent());
            }
        });

        ViewCompat.setOnApplyWindowInsetsListener(binding.getRoot(), (view, insets) -> {
            androidx.core.graphics.Insets bars =
                    insets.getInsets(WindowInsetsCompat.Type.systemBars());
            navBarInset = bars.bottom;
            binding.navContainer.setPadding(
                    binding.navContainer.getPaddingLeft(),
                    bars.top,
                    binding.navContainer.getPaddingRight(),
                    binding.navContainer.getPaddingBottom()
            );
            ConstraintLayout.LayoutParams params =
                    (ConstraintLayout.LayoutParams) binding.tabBar.getLayoutParams();
            params.bottomMargin = dp(8f) + bars.bottom;
            binding.tabBar.setLayoutParams(params);
            updateChrome(navController.getCurrentDestination() != null
                    ? navController.getCurrentDestination().getId()
                    : null);
            return insets;
        });

        observeSession();
        observeStartup();
        handleNotificationIntent(getIntent());
    }



    /**
     * Handles a new intent delivered to the activity.
     *
     * @param intent the intent
     */
    @Override
    protected void onNewIntent(@NonNull Intent intent) {
        super.onNewIntent(intent);
        setIntent(intent);
        handledNotificationIntent = false;
        handleNotificationIntent(intent);
    }



    /**
     * Sets up tab bar.
     */
    private void setupTabBar() {
        List<HushTabBar.Tab> tabs = Arrays.asList(
                new HushTabBar.Tab(R.id.timerFragment, R.drawable.ic_timer, R.string.nav_timer),
                new HushTabBar.Tab(R.id.soundsFragment, R.drawable.ic_sounds, R.string.nav_sounds),
                new HushTabBar.Tab(R.id.historyFragment, R.drawable.ic_history, R.string.nav_history),
                new HushTabBar.Tab(R.id.profileFragment, R.drawable.ic_profile, R.string.nav_profile)
        );
        binding.tabBar.setTabs(tabs);
        binding.tabBar.setOnTabSelectedListener(destinationId -> {
            if (navController.getCurrentDestination() != null
                    && navController.getCurrentDestination().getId() == destinationId) {
                return;
            }
            NavOptions options = new NavOptions.Builder()
                    .setLaunchSingleTop(true)
                    .setPopUpTo(R.id.timerFragment, false)
                    .build();
            navController.navigate(destinationId, null, options);
        });
    }



    /**
     * Observe session.
     */
    private void observeSession() {
        sessionSubscription = SessionStore.get().getState()
                .observeOn(AndroidSchedulers.mainThread())
                .subscribe(state -> updateChrome(navController.getCurrentDestination() != null
                        ? navController.getCurrentDestination().getId()
                        : null));
    }



    /**
     * Observe startup.
     */
    private void observeStartup() {
        container.getSettingsRepository().getSettings().observe(this, settings -> {
            if (settings == null) {
                return;
            }
            latestSettings = settings;
            if (!settings.isOnboardingDone() && !onboardingShown) {
                onboardingShown = true;
                if (navController.getCurrentDestination() == null
                        || navController.getCurrentDestination().getId() != R.id.onboardingFragment) {
                    navController.navigate(R.id.onboardingFragment);
                }
            }
            maybePromptLogin();
        });
        AuthRepository auth = container.getAuthRepository();
        auth.getReady().observe(this, ready -> maybePromptLogin());
        auth.getUser().observe(this, user -> maybePromptLogin());
    }



    /**
     * Maybe prompt login.
     */
    private void maybePromptLogin() {
        AppSettings settings = latestSettings;
        if (settings == null || !settings.isOnboardingDone()) {
            return;
        }
        AuthRepository auth = container.getAuthRepository();
        if (!Boolean.TRUE.equals(auth.getReady().getValue())) {
            return;
        }
        if (navController.getCurrentDestination() != null
                && navController.getCurrentDestination().getId() == R.id.onboardingFragment) {
            return;
        }
        User user = auth.getUser().getValue();
        if (user != null) {
            loginPrompted = true;
            return;
        }
        if (loginPrompted || isFinishing() || isDestroyed()) {
            return;
        }
        loginPrompted = true;
        startActivity(new Intent(this, LoginActivity.class));
    }



    /**
     * Updates chrome.
     *
     * @param destinationId the destination id
     */
    private void updateChrome(@Nullable Integer destinationId) {
        if (destinationId == null) {
            return;
        }
        boolean hiddenDestination = destinationId == R.id.onboardingFragment
                || destinationId == R.id.soundDetailFragment
                || destinationId == R.id.sessionSummaryFragment;
        boolean sessionActive = SessionStore.get().isActive();
        boolean hideBar = hiddenDestination || sessionActive;
        binding.tabBar.setVisibility(hideBar ? View.GONE : View.VISIBLE);
        if (hideBar) {
            binding.tabBar.clearSelection();
        } else if (tabIds.contains(destinationId)) {
            binding.tabBar.setSelected(destinationId);
        } else {
            binding.tabBar.clearSelection();
        }

        ConstraintLayout.LayoutParams params =
                (ConstraintLayout.LayoutParams) binding.navContainer.getLayoutParams();
        if (hideBar) {
            params.bottomToTop = ConstraintLayout.LayoutParams.UNSET;
            params.bottomToBottom = ConstraintLayout.LayoutParams.PARENT_ID;
            binding.navContainer.setPadding(
                    binding.navContainer.getPaddingLeft(),
                    binding.navContainer.getPaddingTop(),
                    binding.navContainer.getPaddingRight(),
                    navBarInset
            );
        } else {
            params.bottomToBottom = ConstraintLayout.LayoutParams.UNSET;
            params.bottomToTop = R.id.tab_bar;
            binding.navContainer.setPadding(
                    binding.navContainer.getPaddingLeft(),
                    binding.navContainer.getPaddingTop(),
                    binding.navContainer.getPaddingRight(),
                    0
            );
        }
        binding.navContainer.setLayoutParams(params);
    }



    /**
     * Handles notification intent.
     *
     * @param intent the intent
     */
    private void handleNotificationIntent(@Nullable Intent intent) {
        if (handledNotificationIntent || intent == null) {
            return;
        }
        String target = intent.getStringExtra(EXTRA_NAVIGATE_TO);
        if (target == null || !DEST_SUMMARY.equals(target)) {
            return;
        }
        long sessionId = intent.getLongExtra(EXTRA_SESSION_ID, -1L);
        if (sessionId <= 0L) {
            return;
        }
        if (latestSettings != null && !latestSettings.isOnboardingDone()) {
            return;
        }
        handledNotificationIntent = true;
        NavOptions options = new NavOptions.Builder()
                .setLaunchSingleTop(true)
                .setPopUpTo(R.id.timerFragment, false)
                .build();
        Bundle args = new Bundle();
        args.putLong("sessionId", sessionId);
        try {
            navController.navigate(R.id.sessionSummaryFragment, args, options);
        } catch (RuntimeException ignored) {

        }
        intent.removeExtra(EXTRA_NAVIGATE_TO);
    }

    private int dp(float value) {
        return (int) (value * getResources().getDisplayMetrics().density);
    }



    /**
     * Releases resources when the component is destroyed.
     */
    @Override
    protected void onDestroy() {
        if (sessionSubscription != null) {
            sessionSubscription.dispose();
            sessionSubscription = null;
        }
        super.onDestroy();
    }
}
