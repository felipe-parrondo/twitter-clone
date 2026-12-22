package com.flock.twitter.like;

public record TweetUnliked(long tweetId, long authorId, long userId) {
}
