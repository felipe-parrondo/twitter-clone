package com.flock.twitter.tweet;

import com.flock.twitter.common.Cursor;
import com.flock.twitter.common.CursorPage;
import com.flock.twitter.common.NotFoundException;
import com.flock.twitter.user.UserRepository;
import com.flock.twitter.user.UserService;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
class TweetService {

    private final TweetRepository tweets;
    private final UserRepository users;
    private final UserService userService;

    TweetService(TweetRepository tweets, UserRepository users, UserService userService) {
        this.tweets = tweets;
        this.users = users;
        this.userService = userService;
    }

    @Transactional
    TweetResponse create(long authorId, CreateTweetRequest request) {
        return TweetResponse.ofNew(tweets.save(new Tweet(users.getReferenceById(authorId), request.content())));
    }

    @Transactional(readOnly = true)
    CursorPage<TweetResponse> timeline(long viewerId, Cursor cursor) {
        return CursorPage.of(
                tweets.findTimeline(viewerId, cursor, CursorPage.FETCH_LIMIT), TweetResponse::position);
    }

    @Transactional(readOnly = true)
    CursorPage<TweetResponse> byAuthor(String username, long viewerId, Cursor cursor) {
        return CursorPage.of(
                tweets.findByAuthor(userService.idOf(username), viewerId, cursor, CursorPage.FETCH_LIMIT),
                TweetResponse::position);
    }

    @Transactional
    void delete(long userId, long tweetId) {
        Tweet tweet = tweets.findById(tweetId)
                .orElseThrow(() -> new NotFoundException("That tweet no longer exists."));
        if (!tweet.isWrittenBy(userId)) {
            throw new AccessDeniedException("Only the author can delete a tweet");
        }
        tweets.delete(tweet);
    }
}
