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

    private String content;
    private Instant createdAt;

    protected Tweet() {
        // for JPA
    }

    public Tweet(User author, String content) {
        this.author = author;
        this.content = content;
        this.createdAt = Instant.now().truncatedTo(ChronoUnit.MICROS); // the precision PostgreSQL keeps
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

    public String getContent() {
        return content;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}
