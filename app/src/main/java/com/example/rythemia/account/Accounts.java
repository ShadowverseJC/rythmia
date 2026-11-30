package com.example.rythemia.account;

import androidx.annotation.NonNull;
import androidx.annotation.WorkerThread;

import com.example.rythemia.data.Session;
import com.example.rythemia.data.User;
import com.example.rythemia.data.UserDao;

/** Creating accounts and checking logins. Call from a background thread. */
public final class Accounts {

    /** What happened when registering. */
    public enum Registration { CREATED, USERNAME_TAKEN, EMAIL_TAKEN }

    /** The outcome of {@link #register}: on success, the new user's id. */
    public static final class RegisterResult {
        @NonNull public final Registration status;
        public final long userId;

        RegisterResult(@NonNull Registration status, long userId) {
            this.status = status;
            this.userId = userId;
        }
    }

    private final UserDao users;

    public Accounts(@NonNull UserDao users) {
        this.users = users;
    }

    /** Creates an account unless the username or email (ignoring case) is already used. */
    @WorkerThread
    @NonNull
    public RegisterResult register(@NonNull String username, @NonNull String email,
                                   @NonNull String password) {
        RegisterResult taken = checkTaken(username, email);
        if (taken != null) {
            return taken;
        }
        byte[] salt = PasswordHasher.newSalt();
        User user = new User();
        user.username = username;
        user.email = email;
        user.passwordSalt = salt;
        user.passwordHash = PasswordHasher.hash(password, salt);
        user.passwordIterations = PasswordHasher.ITERATIONS;
        user.createdAt = System.currentTimeMillis();
        return new RegisterResult(Registration.CREATED, users.insert(user));
    }

    /**
     * @return the user's id, or {@link Session#NO_USER} if the username doesn't exist or the
     * password is wrong (callers shouldn't say which)
     */
    @WorkerThread
    public long logIn(@NonNull String username, @NonNull String password) {
        User user = users.findByUsername(username);
        if (user == null) {
            return Session.NO_USER;
        }
        return PasswordHasher.matches(password, user.passwordSalt, user.passwordHash)
                ? user.id : Session.NO_USER;
    }

    private RegisterResult checkTaken(String username, String email) {
        if (users.isUsernameTaken(username)) {
            return new RegisterResult(Registration.USERNAME_TAKEN, Session.NO_USER);
        }
        if (users.isEmailTaken(email)) {
            return new RegisterResult(Registration.EMAIL_TAKEN, Session.NO_USER);
        }
        return null;
    }
}
