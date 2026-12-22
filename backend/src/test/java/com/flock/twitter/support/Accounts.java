package com.flock.twitter.support;

import com.flock.twitter.user.User;
import com.flock.twitter.user.UserRepository;
import org.springframework.boot.test.context.TestComponent;
import org.springframework.security.crypto.password.PasswordEncoder;

/** Creates users directly in the database. All of them have the same password. */
@TestComponent
public class Accounts {

    public static final String PASSWORD = "correct horse";

    private final UserRepository users;
    private final String passwordHash;

    Accounts(UserRepository users, PasswordEncoder passwordEncoder) {
        this.users = users;
        this.passwordHash = passwordEncoder.encode(PASSWORD); // BCrypt is slow, so hash once
    }

    public User create(String username) {
        return create(username, username);
    }

    public User create(String username, String displayName) {
        return users.save(new User(username + "@example.com", username, displayName, passwordHash));
    }
}
