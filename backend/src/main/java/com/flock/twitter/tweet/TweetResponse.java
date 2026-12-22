package com.flock.twitter.tweet;

import com.flock.twitter.common.Cursor;
import com.flock.twitter.user.User;

import java.time.Instant;

/** {@code replyingTo} is null unless the tweet is a reply. {@code image} may be null too. */
public record TweetResponse(long id, String content, Image image, Instant createdAt, Author author,
                            ReplyingTo replyingTo, long likeCount, boolean likedByMe, long replyCount) {

    /** The size lets a client leave room for the image before it has loaded. */
    public record Image(String url, int width, int height) {
    }

    public record Author(String username, String displayName) {
    }

    public record ReplyingTo(long id, String username) {
    }

    /** The shape {@link TweetRepository}'s queries select. */
    public TweetResponse(long id, String content, Integer imageWidth, Integer imageHeight, Instant createdAt,
                         String username, String displayName, Long parentId, String parentUsername,
                         long likeCount, boolean likedByMe, long replyCount) {
        this(id, content,
                imageWidth == null ? null : new Image("/api/tweets/" + id + "/image", imageWidth, imageHeight),
                createdAt, new Author(username, displayName),
                parentId == null ? null : new ReplyingTo(parentId, parentUsername),
                likeCount, likedByMe, replyCount);
    }

    static TweetResponse ofNew(Tweet tweet) {
        User author = tweet.getAuthor();
        Tweet parent = tweet.getParent();
        return new TweetResponse(tweet.getId(), tweet.getContent(), tweet.getImageWidth(), tweet.getImageHeight(),
                tweet.getCreatedAt(), author.getUsername(), author.getDisplayName(),
                parent == null ? null : parent.getId(), parent == null ? null : parent.getAuthor().getUsername(),
                0, false, 0);
    }

    Cursor position() {
        return new Cursor(createdAt, id);
    }
}
