package com.flock.twitter.tweet;

import java.time.Instant;

public record TweetResponse(long id, String content, Instant createdAt, Author author) {

    public record Author(String username, String displayName) {
    }

    static TweetResponse ofNew(Tweet tweet) {
        return new TweetResponse(tweet.getId(), tweet.getContent(), tweet.getCreatedAt(),
                new Author(tweet.getAuthor().getUsername(), tweet.getAuthor().getDisplayName()));
    }
}
