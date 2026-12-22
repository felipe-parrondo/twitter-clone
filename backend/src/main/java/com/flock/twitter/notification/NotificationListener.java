package com.flock.twitter.notification;

import com.flock.twitter.follow.UserFollowed;
import com.flock.twitter.follow.UserUnfollowed;
import com.flock.twitter.like.TweetLiked;
import com.flock.twitter.like.TweetUnliked;
import com.flock.twitter.tweet.TweetReplied;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

import static com.flock.twitter.notification.Notification.Type.FOLLOW;
import static com.flock.twitter.notification.Notification.Type.LIKE;
import static com.flock.twitter.notification.Notification.Type.REPLY;

/**
 * Turns follows, likes and replies into notifications, inside the transaction that caused them. Undoing
 * the action takes its notification back, so nobody can be spammed by toggling. A deleted reply takes its
 * notification with it through the foreign key.
 */
@Component
class NotificationListener {

    private final NotificationService notifications;

    NotificationListener(NotificationService notifications) {
        this.notifications = notifications;
    }

    @EventListener
    void on(UserFollowed event) {
        notifications.add(event.followeeId(), event.followerId(), FOLLOW, null);
    }

    @EventListener
    void on(UserUnfollowed event) {
        notifications.remove(event.followeeId(), event.followerId(), FOLLOW, null);
    }

    @EventListener
    void on(TweetLiked event) {
        notifications.add(event.authorId(), event.userId(), LIKE, event.tweetId());
    }

    @EventListener
    void on(TweetUnliked event) {
        notifications.remove(event.authorId(), event.userId(), LIKE, event.tweetId());
    }

    @EventListener
    void on(TweetReplied event) {
        notifications.add(event.parentAuthorId(), event.authorId(), REPLY, event.replyId());
    }
}
