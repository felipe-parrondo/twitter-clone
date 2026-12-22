package com.flock.twitter.support;

import com.flock.twitter.user.User;
import org.springframework.boot.test.context.TestComponent;
import org.springframework.jdbc.core.JdbcTemplate;

import java.sql.Timestamp;
import java.time.Instant;

/** Creates tweets directly in the database, at times the test chooses. */
@TestComponent
public class Tweets {

    public static final Instant NOON = Instant.parse("2026-01-01T12:00:00Z");

    private final JdbcTemplate jdbc;

    Tweets(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public long create(User author, String content) {
        return create(author, content, NOON);
    }

    public long create(User author, String content, Instant createdAt) {
        return jdbc.queryForObject(
                "insert into tweets (author_id, content, created_at) values (?, ?, ?) returning id",
                Long.class, author.getId(), content, Timestamp.from(createdAt));
    }

    public long reply(User author, long parentId, String content, Instant createdAt) {
        return jdbc.queryForObject(
                "insert into tweets (author_id, parent_id, content, created_at) values (?, ?, ?, ?) returning id",
                Long.class, author.getId(), parentId, content, Timestamp.from(createdAt));
    }
}
