package com.flock.twitter.user;

/** A user as a row in a list. */
public record UserSummary(String username, String displayName, String bio, boolean followedByMe) {
}
