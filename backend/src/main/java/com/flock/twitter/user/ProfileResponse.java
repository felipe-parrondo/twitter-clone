package com.flock.twitter.user;

import java.time.Instant;

/** A user as everyone else sees them. */
public record ProfileResponse(String username, String displayName, String bio, Instant joinedAt,
                              long followerCount, long followingCount, boolean followedByMe) {
}
