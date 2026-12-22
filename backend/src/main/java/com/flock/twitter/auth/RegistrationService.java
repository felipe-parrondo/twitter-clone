package com.flock.twitter.auth;

import com.flock.twitter.common.ConflictException;
import com.flock.twitter.user.User;
import com.flock.twitter.user.UserRepository;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.util.Map;
import java.util.TreeMap;

@Service
class RegistrationService {

    private final UserRepository users;
    private final PasswordEncoder passwordEncoder;

    RegistrationService(UserRepository users, PasswordEncoder passwordEncoder) {
        this.users = users;
        this.passwordEncoder = passwordEncoder;
    }

    User register(RegisterRequest request) {
        Map<String, String> taken = new TreeMap<>();
        if (users.existsByEmail(request.email())) {
            taken.put("email", "This email already has an account");
        }
        if (users.existsByUsername(request.username())) {
            taken.put("username", "This username is taken");
        }
        if (!taken.isEmpty()) {
            throw new ConflictException("That account already exists.", taken);
        }

        User user = new User(request.email(), request.username(), request.displayName(),
                passwordEncoder.encode(request.password()));
        try {
            return users.saveAndFlush(user);
        } catch (DataIntegrityViolationException ex) {
            // Someone registered the same email or username between the check and the insert.
            throw new ConflictException("That email or username has just been taken.", Map.of());
        }
    }
}
