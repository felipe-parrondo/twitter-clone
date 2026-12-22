package com.flock.twitter.tweet;

import com.flock.twitter.common.Cursor;
import com.flock.twitter.user.User;

import java.time.Instant;

/** {@code replyingTo} is null unless the tweet is a reply. */
public record TweetResponse(long id, String content, Instant createdAt, Author author, ReplyingTo replyingTo,
                            long likeCount, boolean likedByMe, long replyCount) {

    public record Author(String username, String displayName) {
    }

    public record ReplyingTo(long id, String username) {
    }

    /** The shape {@link TweetRepository}'s queries select. */
    public TweetResponse(long id, String content, Instant createdAt, String username, String displayName,
                         Long parentId, String parentUsername, long likeCount, boolean likedByMe, long replyCount) {
        this(id, content, createdAt, new Author(username, displayName),
                parentId == null ? null : new ReplyingTo(parentId, parentUsername), likeCount, likedByMe, replyCount);
    }

    static TweetResponse ofNew(Tweet tweet) {
        User author = tweet.getAuthor();
        Tweet parent = tweet.getParent();
        return new TweetResponse(tweet.getId(), tweet.getContent(), tweet.getCreatedAt(),
                new Author(author.getUsername(), author.getDisplayName()),
                parent == null ? null : new ReplyingTo(parent.getId(), parent.getAuthor().getUsername()),
                0, false, 0);
    }

    Cursor position() {
        return new Cursor(createdAt, id);
    }
}
