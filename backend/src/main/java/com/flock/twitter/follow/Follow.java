package com.flock.twitter.follow;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.IdClass;
import jakarta.persistence.Table;

import java.io.Serializable;
import java.time.Instant;

/**
 * One edge of the follow graph. Mapped so that queries can use it; rows are written only by
 * {@link FollowRepository}, which lets the database ignore duplicates.
 */
@Entity
@Table(name = "follows")
@IdClass(Follow.Key.class)
class Follow {

    @Id
    private Long followerId;

    @Id
    private Long followeeId;

    private Instant createdAt;

    protected Follow() {
        // for JPA
    }

    record Key(Long followerId, Long followeeId) implements Serializable {
    }
}
