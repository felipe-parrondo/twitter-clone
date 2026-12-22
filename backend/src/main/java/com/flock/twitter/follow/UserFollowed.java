package com.flock.twitter.follow;

/** Published when a follow is created, but not when an existing one is repeated. */
public record UserFollowed(long followerId, long followeeId) {
}
