package com.flock.twitter.follow;

import com.flock.twitter.common.Cursor;
import org.springframework.data.domain.Limit;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;

import java.util.Collection;
import java.util.List;

interface FollowRepository extends Repository<Follow, Follow.Key> {

    String SELECT_ROW = """
            select new com.flock.twitter.follow.FollowRow(
                u.username, u.displayName, u.bio,
                exists(select 1 from Follow mine where mine.followerId = :viewerId and mine.followeeId = u.id),
                f.createdAt, u.id)
            from Follow f
            """;

    String AFTER_CURSOR_NEWEST_FIRST = """
             and (f.createdAt, u.id) < (:#{#cursor.createdAt()}, :#{#cursor.id()})
            order by f.createdAt desc, u.id desc
            """;

    /** Returns 1 if this created the follow, or 0 if it already existed. */
    @Modifying
    @Query(nativeQuery = true, value = """
            insert into follows (follower_id, followee_id, created_at) values (:followerId, :followeeId, now())
            on conflict do nothing
            """)
    int insertIfAbsent(long followerId, long followeeId);

    /** Returns 1 if this ended a follow, or 0 if there was none. */
    @Modifying
    @Query("delete from Follow where followerId = :followerId and followeeId = :followeeId")
    int delete(long followerId, long followeeId);

    @Query("select f.followerId from Follow f where f.followeeId = :userId and f.followerId in :candidateIds")
    List<Long> findFollowerIdsAmong(long userId, Collection<Long> candidateIds);

    @Query(SELECT_ROW + "join User u on u.id = f.followerId where f.followeeId = :userId" + AFTER_CURSOR_NEWEST_FIRST)
    List<FollowRow> findFollowers(long userId, long viewerId, Cursor cursor, Limit limit);

    @Query(SELECT_ROW + "join User u on u.id = f.followeeId where f.followerId = :userId" + AFTER_CURSOR_NEWEST_FIRST)
    List<FollowRow> findFollowing(long userId, long viewerId, Cursor cursor, Limit limit);
}
