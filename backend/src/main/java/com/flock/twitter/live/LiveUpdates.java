package com.flock.twitter.live;

import com.flock.twitter.follow.FollowService;
import com.flock.twitter.notification.NotificationsChanged;
import com.flock.twitter.tweet.TweetPosted;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionalEventListener;

import java.util.Set;

/**
 * Tells browsers that there is something new, but not what: they ask the API for it, which decides what
 * they may see. Runs once the change is committed, and never delays the person who made it.
 */
@Component
class LiveUpdates {

    private final LiveConnections connections;
    private final FollowService follows;

    LiveUpdates(LiveConnections connections, FollowService follows) {
        this.connections = connections;
        this.follows = follows;
    }

    @Async
    @TransactionalEventListener
    void on(TweetPosted event) {
        Set<Long> listening = connections.userIds();
        if (!listening.isEmpty()) {
            follows.followersAmong(listening, event.authorId())
                    .forEach(followerId -> connections.send(followerId, "tweet", event.tweetId()));
        }
    }

    @Async
    @TransactionalEventListener
    void on(NotificationsChanged event) {
        connections.send(event.recipientId(), "notifications", "changed");
    }
}
