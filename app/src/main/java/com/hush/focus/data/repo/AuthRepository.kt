package com.hush.focus.data.repo

import android.util.Base64
import com.hush.focus.data.local.SettingsStore
import com.hush.focus.data.local.User
import com.hush.focus.data.local.UserDao
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

enum class AuthError {
    EMPTY,
    SHORT_PASSWORD,
    NAME_TAKEN,
    WRONG_CREDENTIALS
}

data class AuthResult(
    val user: User? = null,
    val error: AuthError? = null
) {
    val success: Boolean get() = user != null && error == null
}

/**
 * Local-only profiles. Passwords are stored as PBKDF2WithHmacSHA256 hashes with
 * a random salt. Nothing is sent anywhere.
 */
class AuthRepository(
    private val userDao: UserDao,
    private val settingsStore: SettingsStore,
    scope: CoroutineScope
) {
    private val _user = MutableStateFlow<User?>(null)
    val user: StateFlow<User?> = _user.asStateFlow()

    private val _ready = MutableStateFlow(false)
    val ready: StateFlow<Boolean> = _ready.asStateFlow()

    init {
        scope.launch {
            runCatching {
                val settings = settingsStore.current()
                if (settings.keepSignedIn) {
                    settings.signedInUserId?.let { id ->
                        _user.value = userDao.getById(id)
                    }
                }
            }
            _ready.value = true
        }
    }

    fun isAuthenticated(): Boolean = _user.value != null

    suspend fun register(name: String, password: String, keepSignedIn: Boolean): AuthResult {
        val cleanName = name.trim()
        if (cleanName.isBlank() || password.isBlank()) return AuthResult(error = AuthError.EMPTY)
        if (password.length < 4) return AuthResult(error = AuthError.SHORT_PASSWORD)
        if (userDao.find(cleanName) != null) return AuthResult(error = AuthError.NAME_TAKEN)

        val salt = ByteArray(16).also { SecureRandom().nextBytes(it) }
        val saltText = Base64.encodeToString(salt, Base64.NO_WRAP)
        val hash = hashPassword(password, salt)
        val id = userDao.insert(
            User(
                displayName = cleanName,
                passwordHash = hash,
                salt = saltText
            )
        )
        val user = userDao.getById(id)
        if (user == null) return AuthResult(error = AuthError.EMPTY)
        settingsStore.setSignedInUserId(id)
        settingsStore.setKeepSignedIn(keepSignedIn)
        _user.value = user
        return AuthResult(user = user)
    }

    suspend fun login(name: String, password: String, keepSignedIn: Boolean): AuthResult {
        val cleanName = name.trim()
        if (cleanName.isBlank() || password.isBlank()) return AuthResult(error = AuthError.EMPTY)
        val user = userDao.find(cleanName) ?: return AuthResult(error = AuthError.WRONG_CREDENTIALS)
        val salt = runCatching { Base64.decode(user.salt, Base64.NO_WRAP) }.getOrNull()
            ?: return AuthResult(error = AuthError.WRONG_CREDENTIALS)
        val computed = hashPassword(password, salt)
        val matches = MessageDigest.isEqual(
            user.passwordHash.toByteArray(Charsets.UTF_8),
            computed.toByteArray(Charsets.UTF_8)
        )
        if (!matches) return AuthResult(error = AuthError.WRONG_CREDENTIALS)
        settingsStore.setSignedInUserId(user.id)
        settingsStore.setKeepSignedIn(keepSignedIn)
        _user.value = user
        return AuthResult(user = user)
    }

    suspend fun signOut() {
        settingsStore.setSignedInUserId(null)
        _user.value = null
    }

    private fun hashPassword(password: String, salt: ByteArray): String {
        val spec = PBEKeySpec(password.toCharArray(), salt, ITERATIONS, KEY_LENGTH)
        val encoded = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
            .generateSecret(spec)
            .encoded
        spec.clearPassword()
        return Base64.encodeToString(encoded, Base64.NO_WRAP)
    }

    companion object {
        private const val ITERATIONS = 120_000
        private const val KEY_LENGTH = 256
    }
}
