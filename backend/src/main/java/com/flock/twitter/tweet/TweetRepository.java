package com.flock.twitter.tweet;

import com.flock.twitter.common.Cursor;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Limit;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.Optional;

public interface TweetRepository extends JpaRepository<Tweet, Long> {

    /** Everything a tweet on screen needs, so a page of tweets is always a single query. */
    String SELECT_RESPONSE = """
            select new com.flock.twitter.tweet.TweetResponse(
                t.id, t.content, t.imageWidth, t.imageHeight, t.createdAt,
                author.username, author.displayName, parent.id, parentAuthor.username,
                (select count(*) from TweetLike l where l.tweetId = t.id),
                exists(select 1 from TweetLike mine where mine.tweetId = t.id and mine.userId = :viewerId),
                (select count(*) from Tweet reply where reply.parent = t))
            from Tweet t join t.author author left join t.parent parent left join parent.author parentAuthor
            """;

    String AFTER_CURSOR_NEWEST_FIRST = """
             and (t.createdAt, t.id) < (:#{#cursor.createdAt()}, :#{#cursor.id()})
            order by t.createdAt desc, t.id desc
            """;

    /**
     * The viewer's own tweets and those of everyone they follow, assembled when read. Replies are left
     * out, because they make little sense away from their conversation.
     */
    @Query(SELECT_RESPONSE + """
            where (author.id = :viewerId
                or author.id in (select f.followeeId from Follow f where f.followerId = :viewerId))
                and parent is null
            """ + AFTER_CURSOR_NEWEST_FIRST)
    List<TweetResponse> findTimeline(long viewerId, Cursor cursor, Limit limit);

    @Query(SELECT_RESPONSE + "where author.id = :authorId" + AFTER_CURSOR_NEWEST_FIRST)
    List<TweetResponse> findByAuthor(long authorId, long viewerId, Cursor cursor, Limit limit);

    @Query(SELECT_RESPONSE + "where parent.id = :tweetId" + AFTER_CURSOR_NEWEST_FIRST)
    List<TweetResponse> findReplies(long tweetId, long viewerId, Cursor cursor, Limit limit);

    /** The tweet's own id and those of up to 50 tweets above it in the conversation. */
    @Query(nativeQuery = true, value = """
            with recursive conversation (id, parent_id, distance) as (
                select id, parent_id, 0 from tweets where id = :tweetId
                union all
                select above.id, above.parent_id, distance + 1
                from tweets above join conversation on above.id = conversation.parent_id
                where distance < 50
            )
            select id from conversation
            """)
    List<Long> findConversationIds(long tweetId);

    /** Oldest first. A reply always has a higher id than the tweet it answers. */
    @Query(SELECT_RESPONSE + "where t.id in :ids order by t.id")
    List<TweetResponse> findInOrder(List<Long> ids, long viewerId);

    @Query("select t.author.id from Tweet t where t.id = :id")
    Optional<Long> findAuthorId(long id);

    /** Stops the tweet from being deleted until the transaction ends. */
    @Lock(LockModeType.PESSIMISTIC_READ)
    @Query("select t from Tweet t where t.id = :id")
    Optional<Tweet> findAndLock(long id);
}
