package com.pms.service;

import com.pms.dao.ActivityDAO;
import com.pms.dao.UserDAO;
import com.pms.model.User;
import com.pms.util.PasswordUtils;
import com.pms.util.ValidationUtils;

import java.sql.SQLException;
import java.util.Optional;

/**
 * Checks login details against the SQLite user table.
 * Passwords are compared as salted SHA-256 hashes - never as plain text.
 */
public class AuthService {

    private final UserDAO users = new UserDAO();
    private final ActivityDAO activities = new ActivityDAO();

    /** Result of a login attempt - either a user or a message to show. */
    public static class Result {
        private final User user;
        private final String error;

        private Result(User user, String error) {
            this.user = user;
            this.error = error;
        }

        static Result ok(User user) {
            return new Result(user, null);
        }

        static Result fail(String error) {
            return new Result(null, error);
        }

        public boolean success() {
            return user != null;
        }

        public User getUser() {
            return user;
        }

        public String getError() {
            return error;
        }
    }

    public Result login(String username, String password) {
        if (!ValidationUtils.isRequired(username) || !ValidationUtils.isRequired(password)) {
            return Result.fail("Please enter both username and password.");
        }
        try {
            Optional<User> found = users.findByUsername(username.trim());
            if (found.isEmpty()) {
                return Result.fail("Incorrect username or password.");
            }
            User user = found.get();
            if (!PasswordUtils.verify(password, user.getSalt(), user.getPasswordHash())) {
                return Result.fail("Incorrect username or password.");
            }
            activities.log(user.getFullName(), "LOGIN", "USER", user.getId(),
                    user.getFullName() + " logged in");
            return Result.ok(user);
        } catch (SQLException e) {
            return Result.fail("Unable to check the login details. Please try again.");
        }
    }

    public void logout(User user) {
        if (user == null) {
            return;
        }
        activities.log(user.getFullName(), "LOGOUT", "USER", user.getId(),
                user.getFullName() + " logged out");
    }
}
