package com.flock.twitter.tweet;

import com.flock.twitter.support.ApiTest;
import com.flock.twitter.user.User;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.assertj.MvcTestResult;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.http.HttpMethod.DELETE;
import static org.springframework.http.HttpMethod.POST;

class TweetApiTest extends ApiTest {

    private User ada;
    private User grace;

    @BeforeEach
    void createUsers() {
        ada = accounts.create("ada", "Ada Lovelace");
        grace = accounts.create("grace");
    }

    @Test
    void createsATweet() {
        assertThat(tweetAs(ada, "  Hello, world  ")).hasStatus(201).bodyJson().isLenientlyEqualTo("""
                {"content": "Hello, world", "author": {"username": "ada", "displayName": "Ada Lovelace"},
                 "likeCount": 0, "likedByMe": false}""");
        assertThat(storedTweets()).isEqualTo(1);
    }

    @Test
    void storesTheLongestTweetOfEmoji() {
        assertThat(tweetAs(ada, "🐦".repeat(280))).hasStatus(201);
    }

    @Test
    void rejectsAnEmptyTweet() {
        assertThat(tweetAs(ada, "   ")).hasStatus(400)
                .bodyJson().extractingPath("$.errors.content").isEqualTo("Write something first");
    }

    @Test
    void rejectsATweetThatIsTooLong() {
        assertThat(tweetAs(ada, "a".repeat(281))).hasStatus(400)
                .bodyJson().extractingPath("$.errors.content").isEqualTo("Use 280 characters or fewer");
        assertThat(storedTweets()).isZero();
    }

    @Test
    void needsALogin() {
        assertThat(send(POST, "/api/tweets", "{\"content\": \"hi\"}")).hasStatus(401);
        assertThat(send(DELETE, "/api/tweets/1", "")).hasStatus(401);
    }

    @Test
    void letsAuthorsDeleteTheirTweets() {
        long id = createdId(tweetAs(ada, "oops"));

        assertThat(sendAs(ada, DELETE, "/api/tweets/" + id, "")).hasStatus(204);
        assertThat(storedTweets()).isZero();
        assertThat(sendAs(ada, DELETE, "/api/tweets/" + id, "")).hasStatus(404);
    }

    @Test
    void stopsAnyoneElseDeletingThem() {
        long id = createdId(tweetAs(ada, "mine"));

        assertThat(sendAs(grace, DELETE, "/api/tweets/" + id, "")).hasStatus(403);
        assertThat(storedTweets()).isEqualTo(1);
    }

    private long createdId(MvcTestResult created) {
        assertThat(created).hasStatus(201);
        return jdbc.queryForObject("select max(id) from tweets", Long.class);
    }

    private int storedTweets() {
        return jdbc.queryForObject("select count(*) from tweets", Integer.class);
    }
}
