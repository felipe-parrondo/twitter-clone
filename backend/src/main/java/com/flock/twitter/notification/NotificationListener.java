package com.flock.twitter.notification;

import com.flock.twitter.follow.UserFollowed;
import com.flock.twitter.follow.UserUnfollowed;
import com.flock.twitter.like.TweetLiked;
import com.flock.twitter.like.TweetUnliked;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

/**
 * Turns follows and likes into notifications, inside the transaction that caused them. Undoing the
 * action takes its notification back, so nobody can be spammed by toggling.
 */
@Component
class NotificationListener {

    private final NotificationRepository notifications;

    NotificationListener(NotificationRepository notifications) {
        this.notifications = notifications;
    }

    @EventListener
    void on(UserFollowed event) {
        notifications.insertFollow(event.followerId(), event.followeeId());
    }

    @EventListener
    void on(UserUnfollowed event) {
        notifications.deleteFollow(event.followerId(), event.followeeId());
    }

    @EventListener
    void on(TweetLiked event) {
        notifications.insertLike(event.tweetId(), event.userId());
    }

    @EventListener
    void on(TweetUnliked event) {
        notifications.deleteLike(event.tweetId(), event.userId());
    }
}
