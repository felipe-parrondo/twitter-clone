package com.flock.twitter.user;

import com.flock.twitter.common.NotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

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
    ProfileResponse profile(String username) {
        return users.findByUsername(username).map(ProfileResponse::of)
                .orElseThrow(() -> new NotFoundException("Nobody uses that username."));
    }
}
