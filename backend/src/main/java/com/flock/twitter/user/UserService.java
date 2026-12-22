package com.flock.twitter.user;

import com.flock.twitter.common.NotFoundException;
import com.flock.twitter.common.Text;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Usernames arrive as people type them, in any case. */
@Service
public class UserService {

    private final UserRepository users;

    UserService(UserRepository users) {
        this.users = users;
    }

    @Transactional(readOnly = true)
    public AccountResponse account(long userId) {
        return AccountResponse.of(users.findById(userId).orElseThrow());
    }

    @Transactional
    AccountResponse updateProfile(long userId, UpdateProfileRequest request) {
        User user = users.findById(userId).orElseThrow();
        user.updateProfile(request.displayName(), request.bio());
        return AccountResponse.of(user);
    }

    @Transactional(readOnly = true)
    public long idOf(String username) {
        return users.findIdByUsername(Text.cleanLowerCase(username)).orElseThrow(UserService::unknownUsername);
    }

    @Transactional(readOnly = true)
    ProfileResponse profile(String username, long viewerId) {
        return users.findProfile(Text.cleanLowerCase(username), viewerId).orElseThrow(UserService::unknownUsername);
    }

    private static NotFoundException unknownUsername() {
        return new NotFoundException("Nobody uses that username.");
    }
}
