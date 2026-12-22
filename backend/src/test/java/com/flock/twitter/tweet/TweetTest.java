package com.flock.twitter.tweet;

import com.flock.twitter.user.User;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;

class TweetTest {

    @Test
    void knowsWhoWroteIt() {
        User ada = new User("ada@example.com", "ada", "Ada", "hash");
        ReflectionTestUtils.setField(ada, "id", 1000L);
        Tweet tweet = new Tweet(ada, "hello", null);

        assertThat(tweet.isWrittenBy(1000L)).isTrue();
        assertThat(tweet.isWrittenBy(1001L)).isFalse();
    }

    @Test
    void keepsNoMorePrecisionThanTheDatabaseCanReturn() {
        Instant createdAt = new Tweet(null, "hello", null).getCreatedAt();

        assertThat(createdAt.getNano() % 1000).isZero();
    }
}
