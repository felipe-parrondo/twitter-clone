package com.flock.twitter.notification;

import com.flock.twitter.tweet.Tweet;
import com.flock.twitter.user.User;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

import java.time.Instant;

/** Mapped so that queries can use it; rows are written only by {@link NotificationRepository}. */
@Entity
@Table(name = "notifications")
class Notification {

    enum Type { FOLLOW, LIKE, REPLY }

    @Id
    private Long id;

    private Long recipientId;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    private User actor;

    @Enumerated(EnumType.STRING)
    private Type type;

    /** The liked tweet, or the reply itself. Null for a follow. */
    @ManyToOne(fetch = FetchType.LAZY)
    private Tweet tweet;

    private Instant createdAt;
    private Instant readAt;

    protected Notification() {
        // for JPA
    }
}
