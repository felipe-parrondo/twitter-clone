package com.flock.twitter.notification;

import com.flock.twitter.common.Cursor;
import com.flock.twitter.common.CursorPage;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
class NotificationService {

    private final NotificationRepository notifications;

    NotificationService(NotificationRepository notifications) {
        this.notifications = notifications;
    }

    @Transactional(readOnly = true)
    CursorPage<NotificationResponse> list(long recipientId, Cursor cursor) {
        return CursorPage.of(
                notifications.findNewestFirst(recipientId, cursor, CursorPage.FETCH_LIMIT),
                NotificationResponse::position);
    }

    @Transactional(readOnly = true)
    long countUnread(long recipientId) {
        return notifications.countUnread(recipientId);
    }

    /** Tells nobody about their own actions. */
    @Transactional
    void add(long recipientId, long actorId, Notification.Type type, Long tweetId) {
        if (recipientId != actorId) {
            notifications.insertIfAbsent(recipientId, actorId, type.name(), tweetId);
        }
    }

    @Transactional
    void remove(long recipientId, long actorId, Notification.Type type, Long tweetId) {
        notifications.delete(recipientId, actorId, type.name(), tweetId);
    }

    @Transactional
    void markRead(long recipientId, long newestSeenId) {
        notifications.markRead(recipientId, newestSeenId);
    }
}
