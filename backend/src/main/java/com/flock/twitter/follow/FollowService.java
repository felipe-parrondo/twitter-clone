package com.flock.twitter.follow;

import com.flock.twitter.common.Cursor;
import com.flock.twitter.common.CursorPage;
import com.flock.twitter.user.UserService;
import com.flock.twitter.user.UserSummary;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

/** Following and unfollowing can be repeated safely: the second time changes nothing. */
@Service
class FollowService {

    private final FollowRepository follows;
    private final UserService users;

    FollowService(FollowRepository follows, UserService users) {
        this.follows = follows;
        this.users = users;
    }

    @Transactional
    void follow(long followerId, String username) {
        long followeeId = users.idOf(username);
        if (followeeId == followerId) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "You can't follow yourself.");
        }
        follows.insertIfAbsent(followerId, followeeId);
    }

    @Transactional
    void unfollow(long followerId, String username) {
        follows.delete(followerId, users.idOf(username));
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
