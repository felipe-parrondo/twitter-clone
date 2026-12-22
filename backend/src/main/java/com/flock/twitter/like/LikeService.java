package com.flock.twitter.like;

import com.flock.twitter.common.NotFoundException;
import com.flock.twitter.tweet.TweetRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Liking and unliking can be repeated safely: the second time changes nothing. */
@Service
class LikeService {

    private final LikeRepository likes;
    private final TweetRepository tweets;

    LikeService(LikeRepository likes, TweetRepository tweets) {
        this.likes = likes;
        this.tweets = tweets;
    }

    @Transactional
    void like(long userId, long tweetId) {
        requireTweet(tweetId);
        likes.insertIfAbsent(tweetId, userId);
    }

    @Transactional
    void unlike(long userId, long tweetId) {
        requireTweet(tweetId);
        likes.delete(tweetId, userId);
    }

    private void requireTweet(long tweetId) {
        if (!tweets.existsById(tweetId)) {
            throw new NotFoundException("That tweet no longer exists.");
        }
    }
}
