package com.flock.twitter.tweet;

import com.flock.twitter.common.Cursor;

import java.time.Instant;

public record TweetResponse(long id, String content, Instant createdAt, Author author,
                            long likeCount, boolean likedByMe) {

    public record Author(String username, String displayName) {
    }

    /** The shape {@link TweetRepository}'s queries select. */
    public TweetResponse(long id, String content, Instant createdAt, String username, String displayName,
                         long likeCount, boolean likedByMe) {
        this(id, content, createdAt, new Author(username, displayName), likeCount, likedByMe);
    }

    static TweetResponse ofNew(Tweet tweet) {
        return new TweetResponse(tweet.getId(), tweet.getContent(), tweet.getCreatedAt(),
                tweet.getAuthor().getUsername(), tweet.getAuthor().getDisplayName(), 0, false);
    }

    Cursor position() {
        return new Cursor(createdAt, id);
    }
}
