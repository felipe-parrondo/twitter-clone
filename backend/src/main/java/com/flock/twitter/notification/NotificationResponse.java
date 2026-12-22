package com.flock.twitter.notification;

import com.flock.twitter.common.Cursor;

import java.time.Instant;

/** The tweet is the one that was liked, or the reply itself. A follow has none. */
record NotificationResponse(long id, Notification.Type type, Instant createdAt, boolean read,
                            Actor actor, Long tweetId, String tweetContent) {

    record Actor(String username, String displayName) {
    }

    /** The shape {@link NotificationRepository}'s query selects. */
    public NotificationResponse(long id, Notification.Type type, Instant createdAt, boolean read,
                                String username, String displayName, Long tweetId, String tweetContent) {
        this(id, type, createdAt, read, new Actor(username, displayName), tweetId, tweetContent);
    }

    Cursor position() {
        return new Cursor(createdAt, id);
    }
}
