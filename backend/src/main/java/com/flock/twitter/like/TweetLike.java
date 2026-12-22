package com.flock.twitter.like;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.IdClass;
import jakarta.persistence.Table;

import java.io.Serializable;
import java.time.Instant;

/**
 * Mapped so that tweet queries can count likes; rows are written only by {@link LikeRepository}.
 * "Like" alone is a reserved word in queries.
 */
@Entity
@Table(name = "likes")
@IdClass(TweetLike.Key.class)
class TweetLike {

    @Id
    private Long tweetId;

    @Id
    private Long userId;

    private Instant createdAt;

    protected TweetLike() {
        // for JPA
    }

    record Key(Long tweetId, Long userId) implements Serializable {
    }
}
