package com.flock.twitter.tweet;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/** Mapped so that queries can use it; rows are written only by {@link TweetImageRepository}. */
@Entity
@Table(name = "tweet_images")
class TweetImage {

    @Id
    private Long tweetId;

    private byte[] jpeg;

    protected TweetImage() {
        // for JPA
    }
}
