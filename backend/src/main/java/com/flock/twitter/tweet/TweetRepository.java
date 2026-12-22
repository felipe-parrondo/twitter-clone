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
                t.id, t.content, t.createdAt, author.username, author.displayName)
            from Tweet t join t.author author
            """;

    String AFTER_CURSOR_NEWEST_FIRST = """
             and (t.createdAt, t.id) < (:#{#cursor.createdAt()}, :#{#cursor.id()})
            order by t.createdAt desc, t.id desc
            """;

    @Query(SELECT_RESPONSE + "where author.username = :username" + AFTER_CURSOR_NEWEST_FIRST)
    List<TweetResponse> findByAuthor(String username, Cursor cursor, Limit limit);
}
