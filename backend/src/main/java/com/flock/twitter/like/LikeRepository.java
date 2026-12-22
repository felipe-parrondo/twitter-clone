package com.flock.twitter.like;

import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;

interface LikeRepository extends Repository<TweetLike, TweetLike.Key> {

    /**
     * Returns 1 if this created the like, or 0 if it already existed. Selecting from tweets means a
     * tweet deleted a moment ago is skipped rather than breaking the foreign key.
     */
    @Modifying
    @Query(nativeQuery = true, value = """
            insert into likes (tweet_id, user_id, created_at)
            select id, :userId, now() from tweets where id = :tweetId
            on conflict do nothing
            """)
    int insertIfAbsent(long tweetId, long userId);

    /** Returns 1 if this removed a like, or 0 if there was none. */
    @Modifying
    @Query("delete from TweetLike where tweetId = :tweetId and userId = :userId")
    int delete(long tweetId, long userId);
}
