package com.flock.twitter.user;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** The logged-in user's own account. */
@Service
public class AccountService {

    private final UserRepository users;

    AccountService(UserRepository users) {
        this.users = users;
    }

    @Transactional(readOnly = true)
    public AccountResponse get(long userId) {
        return AccountResponse.of(users.findById(userId).orElseThrow());
    }
}
