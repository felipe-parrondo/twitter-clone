package com.flock.twitter.follow;

import com.flock.twitter.common.Cursor;
import com.flock.twitter.common.CursorPage;
import com.flock.twitter.user.UserService;
import com.flock.twitter.user.UserSummary;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.Collection;
import java.util.List;

/** Following and unfollowing can be repeated safely: the second time changes nothing. */
@Service
public class FollowService {

    private final FollowRepository follows;
    private final UserService users;
    private final ApplicationEventPublisher events;

    FollowService(FollowRepository follows, UserService users, ApplicationEventPublisher events) {
        this.follows = follows;
        this.users = users;
        this.events = events;
    }

    @Transactional
    void follow(long followerId, String username) {
        long followeeId = users.idOf(username);
        if (followeeId == followerId) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "You can't follow yourself.");
        }
        if (follows.insertIfAbsent(followerId, followeeId) == 1) {
            events.publishEvent(new UserFollowed(followerId, followeeId));
        }
    }

    @Transactional
    void unfollow(long followerId, String username) {
        long followeeId = users.idOf(username);
        if (follows.delete(followerId, followeeId) == 1) {
            events.publishEvent(new UserUnfollowed(followerId, followeeId));
        }
    }

    /** Which of the candidates follow someone. */
    @Transactional(readOnly = true)
    public List<Long> followersAmong(Collection<Long> candidateIds, long userId) {
        return follows.findFollowerIdsAmong(userId, candidateIds);
    }

    @Transactional(readOnly = true)
    CursorPage<UserSummary> followers(String username, long viewerId, Cursor cursor) {
        return CursorPage.of(
                follows.findFollowers(users.idOf(username), viewerId, cursor, CursorPage.FETCH_LIMIT),
                FollowRow::position).map(FollowRow::user);
    }

    @Transactional(readOnly = true)
    CursorPage<UserSummary> following(String username, long viewerId, Cursor cursor) {
        return CursorPage.of(
                follows.findFollowing(users.idOf(username), viewerId, cursor, CursorPage.FETCH_LIMIT),
                FollowRow::position).map(FollowRow::user);
    }
}
