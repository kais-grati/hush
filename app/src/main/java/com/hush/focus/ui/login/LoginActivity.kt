package com.hush.focus.ui.login

import android.os.Bundle
import android.view.inputmethod.EditorInfo
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.isVisible
import androidx.lifecycle.lifecycleScope
import com.hush.focus.HushApplication
import com.hush.focus.R
import com.hush.focus.app.AppContainer
import com.hush.focus.data.repo.AuthError
import com.hush.focus.data.repo.AuthResult
import com.hush.focus.databinding.ActivityLoginBinding
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Local-only profile sign-in. Nothing here touches the network; the repository
 * stores salted password hashes in Room and the keep-signed-in flag in
 * DataStore.
 */
class LoginActivity : AppCompatActivity() {

    private enum class Mode { SIGN_IN, REGISTER }

    private lateinit var binding: ActivityLoginBinding
    private lateinit var container: AppContainer

    private var mode = Mode.SIGN_IN
    private var working = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        WindowCompat.setDecorFitsSystemWindows(window, false)
        WindowCompat.getInsetsController(window, window.decorView).apply {
            isAppearanceLightStatusBars = false
            isAppearanceLightNavigationBars = false
        }

        binding = ActivityLoginBinding.inflate(layoutInflater)
        setContentView(binding.root)

        container = (application as HushApplication).container
        applyWindowInsets()
        bindViews()
        renderMode()
    }

    private fun applyWindowInsets() {
        ViewCompat.setOnApplyWindowInsetsListener(binding.root) { view, insets ->
            val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            val ime = insets.getInsets(WindowInsetsCompat.Type.ime())
            view.setPadding(
                bars.left,
                bars.top,
                bars.right,
                maxOf(bars.bottom, ime.bottom)
            )
            insets
        }
        ViewCompat.requestApplyInsets(binding.root)
    }

    private fun bindViews() {
        binding.loginKeepRow.setOnClickListener { binding.loginKeep.toggle() }
        binding.loginPrimary.setOnClickListener { submit() }

        binding.loginModeToggle.setOnClickListener {
            if (working) return@setOnClickListener
            mode = if (mode == Mode.SIGN_IN) Mode.REGISTER else Mode.SIGN_IN
            renderMode()
        }

        binding.loginSkip.setOnClickListener {
            if (working) return@setOnClickListener
            setResult(RESULT_OK)
            finish()
        }

        binding.loginNameInput.setOnEditorActionListener { _, actionId, _ ->
            if (actionId == EditorInfo.IME_ACTION_NEXT) {
                binding.loginPasswordInput.requestFocus()
                true
            } else {
                false
            }
        }

        binding.loginPasswordInput.setOnEditorActionListener { _, actionId, _ ->
            if (actionId == EditorInfo.IME_ACTION_DONE) {
                submit()
                true
            } else {
                false
            }
        }
    }

    private fun renderMode() {
        binding.loginPrimary.setText(
            if (mode == Mode.SIGN_IN) R.string.login_sign_in else R.string.login_register
        )
        binding.loginModeToggle.setText(
            if (mode == Mode.SIGN_IN) R.string.login_switch_to_register
            else R.string.login_switch_to_sign_in
        )
        setErrorText(null)
    }

    private fun submit() {
        if (working) return

        val name = binding.loginNameInput.text?.toString().orEmpty()
        val password = binding.loginPasswordInput.text?.toString().orEmpty()
        val keepSignedIn = binding.loginKeep.isChecked
        val submitting = mode

        setErrorText(null)
        setWorking(true)

        lifecycleScope.launch {
            val result = runCatching {
                withContext(Dispatchers.Default) {
                    if (submitting == Mode.SIGN_IN) {
                        container.authRepository.login(name, password, keepSignedIn)
                    } else {
                        container.authRepository.register(name, password, keepSignedIn)
                    }
                }
            }.getOrNull()

            if (isFinishing || isDestroyed) return@launch

            when {
                result == null -> {
                    binding.loginError.setText(R.string.error_generic)
                    binding.loginError.isVisible = true
                    setWorking(false)
                }
                result.success -> {
                    val displayName = result.user?.displayName ?: name.trim()
                    Toast.makeText(
                        this@LoginActivity,
                        getString(R.string.login_welcome, displayName),
                        Toast.LENGTH_SHORT
                    ).show()
                    setResult(RESULT_OK)
                    finish()
                }
                else -> {
                    showError(result)
                    setWorking(false)
                }
            }
        }
    }

    private fun showError(result: AuthResult) {
        val message = when (result.error ?: AuthError.EMPTY) {
            AuthError.EMPTY -> R.string.login_error_empty
            AuthError.SHORT_PASSWORD -> R.string.login_error_short_password
            AuthError.NAME_TAKEN -> R.string.login_error_exists
            AuthError.WRONG_CREDENTIALS -> R.string.login_error_wrong
        }
        binding.loginError.setText(message)
        binding.loginError.isVisible = true
    }

    private fun setErrorText(message: Int?) {
        if (message == null) {
            binding.loginError.isVisible = false
        } else {
            binding.loginError.setText(message)
            binding.loginError.isVisible = true
        }
    }

    private fun setWorking(value: Boolean) {
        working = value
        binding.loginPrimary.isEnabled = !value
        binding.loginPrimary.alpha = if (value) 0.6f else 1f
        binding.loginNameInput.isEnabled = !value
        binding.loginPasswordInput.isEnabled = !value
        binding.loginKeep.isEnabled = !value
        binding.loginModeToggle.isEnabled = !value
        binding.loginSkip.isEnabled = !value
    }
}
