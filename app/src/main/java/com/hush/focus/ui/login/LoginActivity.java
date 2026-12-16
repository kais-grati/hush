package com.hush.focus.ui.login;

import android.os.Bundle;
import android.view.inputmethod.EditorInfo;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;

import com.hush.focus.R;
import com.hush.focus.app.AppContainer;
import com.hush.focus.data.repo.AuthError;
import com.hush.focus.data.repo.AuthRepository;
import com.hush.focus.data.repo.AuthResult;
import com.hush.focus.databinding.ActivityLoginBinding;

/**
 * Local-only profile sign-in. Nothing here touches the network; the repository stores salted
 * password hashes in Room and the keep-signed-in flag in DataStore.
 */
public class LoginActivity extends AppCompatActivity {



    /**
     * Operating mode for the enclosing screen.
     */
    private enum Mode {
        SIGN_IN,
        REGISTER
    }

    private ActivityLoginBinding binding;
    private AuthRepository authRepository;

    private Mode mode = Mode.SIGN_IN;
    private boolean working = false;



    /**
     * Initializes the component and its views.
     *
     * @param savedInstanceState the saved instance state
     */
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        WindowCompat.setDecorFitsSystemWindows(getWindow(), false);
        WindowCompat.getInsetsController(getWindow(), getWindow().getDecorView())
                .setAppearanceLightStatusBars(false);
        WindowCompat.getInsetsController(getWindow(), getWindow().getDecorView())
                .setAppearanceLightNavigationBars(false);

        binding = ActivityLoginBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        authRepository = AppContainer.get(this).getAuthRepository();
        applyWindowInsets();
        bindViews();
        renderMode();
    }



    /**
     * Applies window insets.
     */
    private void applyWindowInsets() {
        ViewCompat.setOnApplyWindowInsetsListener(binding.getRoot(), (view, insets) -> {
            androidx.core.graphics.Insets bars =
                    insets.getInsets(WindowInsetsCompat.Type.systemBars());
            androidx.core.graphics.Insets ime =
                    insets.getInsets(WindowInsetsCompat.Type.ime());
            view.setPadding(
                    bars.left,
                    bars.top,
                    bars.right,
                    Math.max(bars.bottom, ime.bottom)
            );
            return insets;
        });
        ViewCompat.requestApplyInsets(binding.getRoot());
    }



    /**
     * Binds views.
     */
    private void bindViews() {
        binding.loginKeepRow.setOnClickListener(v -> binding.loginKeep.toggle());
        binding.loginPrimary.setOnClickListener(v -> submit());

        binding.loginModeToggle.setOnClickListener(v -> {
            if (working) {
                return;
            }
            mode = mode == Mode.SIGN_IN ? Mode.REGISTER : Mode.SIGN_IN;
            renderMode();
        });

        binding.loginSkip.setOnClickListener(v -> {
            if (working) {
                return;
            }
            setResult(RESULT_OK);
            finish();
        });

        binding.loginNameInput.setOnEditorActionListener((view, actionId, event) -> {
            if (actionId == EditorInfo.IME_ACTION_NEXT) {
                binding.loginPasswordInput.requestFocus();
                return true;
            }
            return false;
        });

        binding.loginPasswordInput.setOnEditorActionListener((view, actionId, event) -> {
            if (actionId == EditorInfo.IME_ACTION_DONE) {
                submit();
                return true;
            }
            return false;
        });
    }



    /**
     * Renders mode.
     */
    private void renderMode() {
        binding.loginPrimary.setText(
                mode == Mode.SIGN_IN ? R.string.login_sign_in : R.string.login_register
        );
        binding.loginModeToggle.setText(
                mode == Mode.SIGN_IN
                        ? R.string.login_switch_to_register
                        : R.string.login_switch_to_sign_in
        );
        setErrorText(null);
    }



    /**
     * Submits the form.
     */
    private void submit() {
        if (working) {
            return;
        }

        String name = binding.loginNameInput.getText() != null
                ? binding.loginNameInput.getText().toString()
                : "";
        String password = binding.loginPasswordInput.getText() != null
                ? binding.loginPasswordInput.getText().toString()
                : "";
        boolean keepSignedIn = binding.loginKeep.isChecked();
        final Mode submitting = mode;

        setErrorText(null);
        setWorking(true);

        java.util.concurrent.CompletableFuture<AuthResult> future =
                submitting == Mode.SIGN_IN
                        ? authRepository.login(name, password, keepSignedIn)
                        : authRepository.register(name, password, keepSignedIn);

        future.whenComplete((result, error) -> runOnUiThread(() -> {
            if (isFinishing() || isDestroyed()) {
                return;
            }
            if (result == null) {
                binding.loginError.setText(R.string.error_generic);
                binding.loginError.setVisibility(android.view.View.VISIBLE);
                setWorking(false);
                return;
            }
            if (result.isSuccess()) {
                String displayName = result.getUser() != null
                        ? result.getUser().displayName
                        : name.trim();
                Toast.makeText(
                        LoginActivity.this,
                        getString(R.string.login_welcome, displayName),
                        Toast.LENGTH_SHORT
                ).show();
                setResult(RESULT_OK);
                finish();
            } else {
                showError(result);
                setWorking(false);
            }
        }));
    }



    /**
     * Shows error.
     *
     * @param result operation result
     */
    private void showError(AuthResult result) {
        AuthError error = result.getError() != null ? result.getError() : AuthError.EMPTY;
        int message;
        switch (error) {
            case SHORT_PASSWORD:
                message = R.string.login_error_short_password;
                break;
            case NAME_TAKEN:
                message = R.string.login_error_exists;
                break;
            case WRONG_CREDENTIALS:
                message = R.string.login_error_wrong;
                break;
            case EMPTY:
            default:
                message = R.string.login_error_empty;
                break;
        }
        binding.loginError.setText(message);
        binding.loginError.setVisibility(android.view.View.VISIBLE);
    }



    /**
     * Sets error text.
     *
     * @param message the message
     */
    private void setErrorText(Integer message) {
        if (message == null) {
            binding.loginError.setVisibility(android.view.View.GONE);
        } else {
            binding.loginError.setText(message);
            binding.loginError.setVisibility(android.view.View.VISIBLE);
        }
    }



    /**
     * Sets working.
     *
     * @param value value to apply
     */
    private void setWorking(boolean value) {
        working = value;
        binding.loginPrimary.setEnabled(!value);
        binding.loginPrimary.setAlpha(value ? 0.6f : 1f);
        binding.loginNameInput.setEnabled(!value);
        binding.loginPasswordInput.setEnabled(!value);
        binding.loginKeep.setEnabled(!value);
        binding.loginModeToggle.setEnabled(!value);
        binding.loginSkip.setEnabled(!value);
    }
}
