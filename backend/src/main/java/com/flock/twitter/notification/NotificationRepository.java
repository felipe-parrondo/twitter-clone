package com.flock.twitter.notification;

import com.flock.twitter.common.Cursor;
import org.springframework.data.domain.Limit;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;

import java.util.List;

interface NotificationRepository extends Repository<Notification, Long> {

    @Modifying
    @Query(nativeQuery = true, value = """
            insert into notifications (recipient_id, actor_id, type, created_at)
            values (:followeeId, :followerId, 'FOLLOW', now())
            on conflict do nothing
            """)
    void insertFollow(long followerId, long followeeId);

    @Modifying
    @Query("delete from Notification where type = FOLLOW and recipientId = :followeeId and actor.id = :followerId")
    void deleteFollow(long followerId, long followeeId);

    /** Finds the author itself, and skips people who like their own tweets. */
    @Modifying
    @Query(nativeQuery = true, value = """
            insert into notifications (recipient_id, actor_id, type, tweet_id, created_at)
            select author_id, :userId, 'LIKE', id, now() from tweets where id = :tweetId and author_id <> :userId
            on conflict do nothing
            """)
    void insertLike(long tweetId, long userId);

    @Modifying
    @Query("delete from Notification where type = LIKE and tweet.id = :tweetId and actor.id = :userId")
    void deleteLike(long tweetId, long userId);

    @Query("""
            select new com.flock.twitter.notification.NotificationResponse(
                n.id, n.type, n.createdAt, n.readAt is not null, actor.username, actor.displayName, tweet.content)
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
