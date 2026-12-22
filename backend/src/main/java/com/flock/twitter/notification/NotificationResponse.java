package com.flock.twitter.notification;

import com.flock.twitter.common.Cursor;

import java.time.Instant;

/** {@code tweetContent} is the liked tweet, or null for a follow. */
record NotificationResponse(long id, Notification.Type type, Instant createdAt, boolean read,
                            Actor actor, String tweetContent) {

    record Actor(String username, String displayName) {
    }

    /** The shape {@link NotificationRepository}'s query selects. */
    public NotificationResponse(long id, Notification.Type type, Instant createdAt, boolean read,
                                String username, String displayName, String tweetContent) {
        this(id, type, createdAt, read, new Actor(username, displayName), tweetContent);
    }

    Cursor position() {
        return new Cursor(createdAt, id);
    }
}
