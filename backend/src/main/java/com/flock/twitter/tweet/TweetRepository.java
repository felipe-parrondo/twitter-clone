package com.flock.twitter.tweet;

import com.flock.twitter.common.Cursor;
import org.springframework.data.domain.Limit;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;

public interface TweetRepository extends JpaRepository<Tweet, Long> {

    /** Everything a tweet on screen needs, so a page of tweets is always a single query. */
    String SELECT_RESPONSE = """
            select new com.flock.twitter.tweet.TweetResponse(
                t.id, t.content, t.createdAt, author.username, author.displayName,
                (select count(*) from TweetLike l where l.tweetId = t.id),
                exists(select 1 from TweetLike mine where mine.tweetId = t.id and mine.userId = :viewerId))
            from Tweet t join t.author author
            """;

    String AFTER_CURSOR_NEWEST_FIRST = """
             and (t.createdAt, t.id) < (:#{#cursor.createdAt()}, :#{#cursor.id()})
            order by t.createdAt desc, t.id desc
            """;

    /** The viewer's own tweets and those of everyone they follow, assembled when read. */
    @Query(SELECT_RESPONSE + """
            where (author.id = :viewerId
                or author.id in (select f.followeeId from Follow f where f.followerId = :viewerId))
            """ + AFTER_CURSOR_NEWEST_FIRST)
    List<TweetResponse> findTimeline(long viewerId, Cursor cursor, Limit limit);

    @Query(SELECT_RESPONSE + "where author.id = :authorId" + AFTER_CURSOR_NEWEST_FIRST)
    List<TweetResponse> findByAuthor(long authorId, long viewerId, Cursor cursor, Limit limit);
}
