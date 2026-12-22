package com.flock.twitter.tweet;

import java.util.List;

/** A tweet with the conversation that led to it, from the first tweet down to the one it replies to. */
public record ThreadResponse(List<TweetResponse> ancestors, TweetResponse tweet) {
}
