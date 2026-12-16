package com.hush.focus.data.repo;

import android.util.Base64;

import androidx.annotation.Nullable;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.hush.focus.data.local.AppSettings;
import com.hush.focus.data.local.SettingsStore;
import com.hush.focus.data.local.User;
import com.hush.focus.data.local.UserDao;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;

import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;

/**
 * Local-only profiles. Passwords are stored as PBKDF2WithHmacSHA256 hashes with anywhere.
 */
public final class AuthRepository {



    /**
     * Settings operations needed by the auth repository.
     */
    public interface SettingsPort {
        AppSettings current();

        void setSignedInUserId(@Nullable Long id);

        void setKeepSignedIn(boolean keep);
    }

    private static final int ITERATIONS = 120_000;
    private static final int KEY_LENGTH = 256;

    private final UserDao userDao;
    private final SettingsPort settingsStore;
    private final ExecutorService executor;

    private final MutableLiveData<User> user = new MutableLiveData<User>(null);
    private final MutableLiveData<Boolean> ready = new MutableLiveData<Boolean>(Boolean.FALSE);

    private volatile User currentUser;

    public AuthRepository(UserDao userDao, SettingsStore settingsStore) {
        this(userDao, new StoreSettingsPort(settingsStore));
    }



    /**
     * Creates a new SettingsPort instance.
     *
     * @param userDao the user dao
     * @param settingsStore the settings store
     */
    public AuthRepository(UserDao userDao, SettingsPort settingsStore) {
        this.userDao = userDao;
        this.settingsStore = settingsStore;
        this.executor = RepoExecutors.singleThread();
        executor.execute(this::restoreSession);
    }

    public LiveData<User> getUser() {
        return user;
    }

    public LiveData<Boolean> getReady() {
        return ready;
    }

    public boolean isAuthenticated() {
        return currentUser != null;
    }



    /**
     * Register.
     *
     * @param name display name
     * @param password the password
     * @param keepSignedIn the keep signed in
     * @return a future containing the result
     */
    public CompletableFuture<AuthResult> register(
            String name,
            String password,
            boolean keepSignedIn
    ) {
        return CompletableFuture.supplyAsync(() -> {
            String cleanName = trim(name);
            if (isBlank(cleanName) || isBlank(password)) {
                return new AuthResult(null, AuthError.EMPTY);
            }
            if (password.length() < 4) {
                return new AuthResult(null, AuthError.SHORT_PASSWORD);
            }
            if (userDao.find(cleanName) != null) {
                return new AuthResult(null, AuthError.NAME_TAKEN);
            }

            byte[] salt = new byte[16];
            new SecureRandom().nextBytes(salt);
            String saltText = Base64.encodeToString(salt, Base64.NO_WRAP);
            String hash = hashPassword(password, salt);
            User newUser = new User();
            newUser.displayName = cleanName;
            newUser.passwordHash = hash;
            newUser.salt = saltText;
            long id = userDao.insert(newUser);
            User stored = userDao.getById(id);
            if (stored == null) {
                return new AuthResult(null, AuthError.EMPTY);
            }
            settingsStore.setSignedInUserId(id);
            settingsStore.setKeepSignedIn(keepSignedIn);
            setUser(stored);
            return new AuthResult(stored, null);
        }, executor);
    }



    /**
     * Authenticates an existing local profile.
     *
     * @param name display name
     * @param password the password
     * @param keepSignedIn the keep signed in
     * @return a future containing the result
     */
    public CompletableFuture<AuthResult> login(
            String name,
            String password,
            boolean keepSignedIn
    ) {
        return CompletableFuture.supplyAsync(() -> {
            String cleanName = trim(name);
            if (isBlank(cleanName) || isBlank(password)) {
                return new AuthResult(null, AuthError.EMPTY);
            }
            User stored = userDao.find(cleanName);
            if (stored == null) {
                return new AuthResult(null, AuthError.WRONG_CREDENTIALS);
            }
            byte[] salt;
            try {
                salt = Base64.decode(stored.salt, Base64.NO_WRAP);
            } catch (IllegalArgumentException error) {
                return new AuthResult(null, AuthError.WRONG_CREDENTIALS);
            }
            String computed = hashPassword(password, salt);
            boolean matches = MessageDigest.isEqual(
                    stored.passwordHash.getBytes(StandardCharsets.UTF_8),
                    computed.getBytes(StandardCharsets.UTF_8)
            );
            if (!matches) {
                return new AuthResult(null, AuthError.WRONG_CREDENTIALS);
            }
            settingsStore.setSignedInUserId(stored.id);
            settingsStore.setKeepSignedIn(keepSignedIn);
            setUser(stored);
            return new AuthResult(stored, null);
        }, executor);
    }

    public CompletableFuture<Void> signOut() {
        return CompletableFuture.runAsync(() -> {
            settingsStore.setSignedInUserId(null);
            setUser(null);
        }, executor);
    }



    /**
     * Restores session.
     */
    private void restoreSession() {
        try {
            AppSettings settings = settingsStore.current();
            Long id = settings.getSignedInUserId();
            if (settings.isKeepSignedIn() && id != null) {
                setUser(userDao.getById(id));
            }
        } catch (RuntimeException ignored) {

        } finally {
            ready.postValue(Boolean.TRUE);
        }
    }

    private void setUser(@Nullable User value) {
        currentUser = value;
        user.postValue(value);
    }



    /**
     * Settings operations needed by the auth repository.
     */
    private static final class StoreSettingsPort implements SettingsPort {

        private final SettingsStore store;

        private StoreSettingsPort(SettingsStore store) {
            this.store = store;
        }

        @Override
        public AppSettings current() {
            return store.current();
        }

        @Override
        public void setSignedInUserId(@Nullable Long id) {
            store.setSignedInUserId(id).blockingAwait();
        }

        @Override
        public void setKeepSignedIn(boolean keep) {
            store.setKeepSignedIn(keep).blockingAwait();
        }
    }



    /**
     * Returns whether h password.
     *
     * @param password the password
     * @param salt the salt
     * @return the text value
     */
    private static String hashPassword(String password, byte[] salt) {
        PBEKeySpec spec = new PBEKeySpec(password.toCharArray(), salt, ITERATIONS, KEY_LENGTH);
        try {
            byte[] encoded = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
                    .generateSecret(spec)
                    .getEncoded();
            return Base64.encodeToString(encoded, Base64.NO_WRAP);
        } catch (Exception error) {
            throw new IllegalStateException("PBKDF2WithHmacSHA256 unavailable", error);
        } finally {
            spec.clearPassword();
        }
    }

    private static boolean isWhitespace(char c) {
        return Character.isWhitespace(c) || Character.isSpaceChar(c);
    }



    /**
     * Truncates the text to the requested length.
     *
     * @param value value to apply
     * @return the text value
     */
    private static String trim(String value) {
        int start = 0;
        int end = value.length();
        while (start < end && isWhitespace(value.charAt(start))) {
            start++;
        }
        while (end > start && isWhitespace(value.charAt(end - 1))) {
            end--;
        }
        return value.substring(start, end);
    }



    /**
     * Returns whether blank.
     *
     * @param value value to apply
     * @return true when the condition holds
     */
    private static boolean isBlank(String value) {
        for (int i = 0; i < value.length(); i++) {
            if (!isWhitespace(value.charAt(i))) {
                return false;
            }
        }
        return true;
    }
}
