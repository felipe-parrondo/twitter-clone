package com.flock.twitter.notification;

import com.flock.twitter.common.Cursor;
import org.springframework.data.domain.Limit;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;

import java.util.List;

interface NotificationRepository extends Repository<Notification, Long> {

    /** Does nothing if the recipient has been told already. */
    @Modifying
    @Query(nativeQuery = true, value = """
            insert into notifications (recipient_id, actor_id, type, tweet_id, created_at)
            values (:recipientId, :actorId, :type, cast(:tweetId as bigint), now())
            on conflict do nothing
            """)
    void insertIfAbsent(long recipientId, long actorId, String type, Long tweetId);

    @Modifying
    @Query(nativeQuery = true, value = """
            delete from notifications
            where recipient_id = :recipientId and actor_id = :actorId and type = :type
                and tweet_id is not distinct from cast(:tweetId as bigint)
            """)
    void delete(long recipientId, long actorId, String type, Long tweetId);

    @Query("""
            select new com.flock.twitter.notification.NotificationResponse(
                n.id, n.type, n.createdAt, n.readAt is not null, actor.username, actor.displayName,
                tweet.id, tweet.content)
            from Notification n join n.actor actor left join n.tweet tweet
            where n.recipientId = :recipientId
             and (n.createdAt, n.id) < (:#{#cursor.createdAt()}, :#{#cursor.id()})
            order by n.createdAt desc, n.id desc
            """)
    List<NotificationResponse> findNewestFirst(long recipientId, Cursor cursor, Limit limit);

    @Query("select count(*) from Notification where recipientId = :recipientId and readAt is null")
    long countUnread(long recipientId);

    @Modifying
    @Query("""
            update Notification set readAt = instant
            where recipientId = :recipientId and readAt is null and id <= :newestSeenId
            """)
    void markRead(long recipientId, long newestSeenId);
}
