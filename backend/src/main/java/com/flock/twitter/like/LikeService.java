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
        long authorId = authorOf(tweetId);
        if (likes.insertIfAbsent(tweetId, userId) == 1) {
            events.publishEvent(new TweetLiked(tweetId, authorId, userId));
        }
    }

    @Transactional
    void unlike(long userId, long tweetId) {
        long authorId = authorOf(tweetId);
        if (likes.delete(tweetId, userId) == 1) {
            events.publishEvent(new TweetUnliked(tweetId, authorId, userId));
        }
    }

    private long authorOf(long tweetId) {
        return tweets.findAuthorId(tweetId)
                .orElseThrow(() -> new NotFoundException("That tweet no longer exists."));
    }
}
