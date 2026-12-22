package com.flock.twitter.tweet;

import com.flock.twitter.common.Cursor;
import com.flock.twitter.common.CursorPage;
import com.flock.twitter.common.NotFoundException;
import com.flock.twitter.user.UserRepository;
import com.flock.twitter.user.UserService;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
class TweetService {

    private final TweetRepository tweets;
    private final UserRepository users;
    private final UserService userService;
    private final ApplicationEventPublisher events;

    TweetService(TweetRepository tweets, UserRepository users, UserService userService,
                 ApplicationEventPublisher events) {
        this.tweets = tweets;
        this.users = users;
        this.userService = userService;
        this.events = events;
    }

    @Transactional
    TweetResponse create(long authorId, CreateTweetRequest request) {
        Tweet parent = request.replyToId() == null ? null
                : tweets.findAndLock(request.replyToId()).orElseThrow(TweetService::missingTweet);
        Tweet tweet = tweets.save(new Tweet(users.getReferenceById(authorId), request.content(), parent));
        if (parent != null) {
            events.publishEvent(new TweetReplied(tweet.getId(), authorId, parent.getAuthor().getId()));
        }
        return TweetResponse.ofNew(tweet);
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

    @Transactional(readOnly = true)
    ThreadResponse thread(long tweetId, long viewerId) {
        List<TweetResponse> conversation = tweets.findInOrder(tweets.findConversationIds(tweetId), viewerId);
        if (conversation.isEmpty()) {
            throw missingTweet();
        }
        return new ThreadResponse(conversation.subList(0, conversation.size() - 1), conversation.getLast());
    }

    @Transactional(readOnly = true)
    CursorPage<TweetResponse> replies(long tweetId, long viewerId, Cursor cursor) {
        return CursorPage.of(
                tweets.findReplies(tweetId, viewerId, cursor, CursorPage.FETCH_LIMIT), TweetResponse::position);
    }

    /** Takes the replies with it, through the foreign key. */
    @Transactional
    void delete(long userId, long tweetId) {
        Tweet tweet = tweets.findById(tweetId).orElseThrow(TweetService::missingTweet);
        if (!tweet.isWrittenBy(userId)) {
            throw new AccessDeniedException("Only the author can delete a tweet");
        }
        tweets.delete(tweet);
    }

    private static NotFoundException missingTweet() {
        return new NotFoundException("That tweet no longer exists.");
    }
}
