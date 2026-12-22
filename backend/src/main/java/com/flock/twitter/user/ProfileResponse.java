package com.flock.twitter.user;

import java.time.Instant;

/** A user as everyone else sees them. */
public record ProfileResponse(String username, String displayName, String bio, Instant joinedAt) {

    static ProfileResponse of(User user) {
        return new ProfileResponse(user.getUsername(), user.getDisplayName(), user.getBio(), user.getCreatedAt());
    }
}
