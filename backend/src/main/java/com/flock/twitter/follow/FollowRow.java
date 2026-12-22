package com.flock.twitter.follow;

import com.flock.twitter.common.Cursor;
import com.flock.twitter.user.UserSummary;

import java.time.Instant;

/** A user in a followers or following list, with their position in it. */
record FollowRow(UserSummary user, Instant followedAt, long userId) {

    /** The shape {@link FollowRepository}'s queries select. */
    public FollowRow(String username, String displayName, String bio, boolean followedByMe,
                     Instant followedAt, long userId) {
        this(new UserSummary(username, displayName, bio, followedByMe), followedAt, userId);
    }

    Cursor position() {
        return new Cursor(followedAt, userId);
    }
}
