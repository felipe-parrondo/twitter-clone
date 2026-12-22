package com.flock.twitter.tweet;

/** Published when a tweet joins the timelines of its author's followers. Replies don't. */
public record TweetPosted(long tweetId, long authorId) {
}
