package com.flock.twitter.tweet;

import com.flock.twitter.user.User;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

import java.time.Instant;
import java.time.temporal.ChronoUnit;

@Entity
@Table(name = "tweets")
public class Tweet {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    private User author;

    /** The tweet this one replies to, or null if it starts a conversation. */
    @ManyToOne(fetch = FetchType.LAZY)
    private Tweet parent;

    private String content;
    /** Null unless the tweet has an image, which {@link TweetImage} holds. */
    private Integer imageWidth;
    private Integer imageHeight;

    private Instant createdAt;

    protected Tweet() {
        // for JPA
    }

    public Tweet(User author, String content, Tweet parent) {
        this.author = author;
        this.parent = parent;
        this.content = content;
        this.createdAt = Instant.now().truncatedTo(ChronoUnit.MICROS); // the precision PostgreSQL keeps
    }

    void reserveSpaceFor(JpegImage image) {
        this.imageWidth = image.width();
        this.imageHeight = image.height();
    }

    public boolean isWrittenBy(long userId) {
        return author.getId() == userId;
    }

    public Long getId() {
        return id;
    }

    public User getAuthor() {
        return author;
    }

    public Tweet getParent() {
        return parent;
    }

    public String getContent() {
        return content;
    }

    public Integer getImageWidth() {
        return imageWidth;
    }

    public Integer getImageHeight() {
        return imageHeight;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}
