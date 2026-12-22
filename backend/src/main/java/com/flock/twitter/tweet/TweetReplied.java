package com.flock.twitter.tweet;

/** Published when someone replies to a tweet. {@code parentAuthorId} wrote the tweet being answered. */
public record TweetReplied(long replyId, long authorId, long parentAuthorId) {
}
