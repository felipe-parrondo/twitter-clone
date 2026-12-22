package com.flock.twitter.like;

import com.flock.twitter.common.NotFoundException;
import com.flock.twitter.tweet.TweetRepository;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Liking and unliking can be repeated safely: the second time changes nothing. */
@Service
class LikeService {

    private final LikeRepository likes;
    private final TweetRepository tweets;
    private final ApplicationEventPublisher events;

    LikeService(LikeRepository likes, TweetRepository tweets, ApplicationEventPublisher events) {
        this.likes = likes;
        this.tweets = tweets;
        this.events = events;
    }

    @Transactional
    void like(long userId, long tweetId) {
        requireTweet(tweetId);
        if (likes.insertIfAbsent(tweetId, userId) == 1) {
            events.publishEvent(new TweetLiked(tweetId, userId));
        }
    }

    @Transactional
    void unlike(long userId, long tweetId) {
        requireTweet(tweetId);
        if (likes.delete(tweetId, userId) == 1) {
            events.publishEvent(new TweetUnliked(tweetId, userId));
        }
    }

    private void requireTweet(long tweetId) {
        if (!tweets.existsById(tweetId)) {
            throw new NotFoundException("That tweet no longer exists.");
        }
    }
}
