package com.flock.twitter.user;

/** The logged-in user's own account. The email is private, so it appears nowhere else. */
public record AccountResponse(String email, String username, String displayName, String bio) {

    public static AccountResponse of(User user) {
        return new AccountResponse(user.getEmail(), user.getUsername(), user.getDisplayName(), user.getBio());
    }
}
