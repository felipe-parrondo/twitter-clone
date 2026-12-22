package com.flock.twitter.like;

/** Published when a like is created, but not when an existing one is repeated. */
public record TweetLiked(long tweetId, long authorId, long userId) {
}
